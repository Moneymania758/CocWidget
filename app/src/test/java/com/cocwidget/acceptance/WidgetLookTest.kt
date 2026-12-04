package com.cocwidget.acceptance

import android.appwidget.AppWidgetManager
import android.view.View
import android.view.ViewGroup
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.RemoteViews
import android.widget.TextView
import com.cocwidget.AccountsWidget
import com.cocwidget.EventsWidget
import com.cocwidget.NextWidget
import com.cocwidget.events.EventDates
import com.cocwidget.events.EventKind
import com.cocwidget.R
import com.cocwidget.TestData
import com.cocwidget.VillageWidget
import com.cocwidget.store.Store
import com.cocwidget.widget.WidgetBar
import com.cocwidget.widget.WidgetRenderer
import com.cocwidget.widget.WidgetStyle
import com.cocwidget.widget.WidgetTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.util.TimeZone

// The big widget as a launcher draws it, written down view by view: where each visible view with
// an id sits, how big it is, its text and colour, its bar and whether it takes a tap. Each case is
// compared with a copy kept in src/test/resources/widget_look, so moving the widget's parts into
// slots (or any later change) can't alter how a widget looks without this failing. To accept a
// change on purpose, delete the copy, run this once to write a new one, and read the new one.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WidgetLookTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val manager get() = AppWidgetManager.getInstance(app)
    private val folder = File("src/test/resources/widget_look")
    private var zone: TimeZone? = null

    // Finish times are clock times, so the copies are written in one time zone wherever they run.
    @Before
    fun utc() {
        zone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    @After
    fun restore() {
        TimeZone.setDefault(zone)
    }

    private fun widget(): Int = shadowOf(manager).createWidget(VillageWidget::class.java, R.layout.widget)

    // Laid out 400 by 900 dp at mdpi, as one widget on a phone.
    private fun lookOf(id: Int, tag: String?, laterMs: Long = 60_000, perPage: Int = 4): String {
        val village = tag?.let { Store.village(app, it) }
        val now = (village?.exportedAtMillis ?: 1_700_000_000_000L) + laterMs
        return laidOut(WidgetRenderer.build(app, id, tag, village, now, perPage), 400, 900)
    }

    private fun laidOut(views: RemoteViews, width: Int, height: Int): String {
        val root = views.apply(app, FrameLayout(app))
        root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
        root.layout(0, 0, width, height)
        return buildString { describe(root, 0, 0, this) }
    }

    private fun describe(view: View, parentLeft: Int, parentTop: Int, out: StringBuilder) {
        if (view.visibility != View.VISIBLE) return
        val left = parentLeft + view.left
        val top = parentTop + view.top
        if (view.id != View.NO_ID) {
            val name = app.resources.getResourceEntryName(view.id)
            // Slots only hold parts, so where a part sits is what matters, not what holds it.
            if (!name.startsWith("slot_")) {
                out.append(name).append(' ').append(view.javaClass.simpleName)
                out.append(" @").append(left).append(',').append(top).append(' ').append(view.width).append('x').append(view.height)
                if (view is TextView) {
                    // A countdown's text depends on the clock, so only its colour is kept.
                    if (view !is Chronometer) out.append(" \"").append(view.text).append('"')
                    out.append(" #").append(Integer.toHexString(view.currentTextColor))
                }
                if (view is ProgressBar) out.append(" bar ").append(view.progress).append('/').append(view.max)
                if (view.hasOnClickListeners()) out.append(" tap")
                out.append('\n')
            }
        }
        if (view is ViewGroup) for (i in 0 until view.childCount) describe(view.getChildAt(i), left, top, out)
    }

    private val written = ArrayList<String>()

    private fun check(name: String, look: String) {
        val file = File(folder, "$name.txt")
        if (!file.exists()) {
            folder.mkdirs()
            file.writeText(look)
            written += name
            return
        }
        // Git on Windows may check the copies out with CRLF line ends.
        val kept = file.readText().replace("\r\n", "\n")
        // JUnit shortens a long difference, so what was drawn goes to build/ to compare in full.
        if (kept != look) File("build/widget_look_actual").apply { mkdirs() }.resolve("$name.txt").writeText(look)
        assertEquals(name, kept, look)
    }

    // A copy written this run proves nothing yet, so the run fails until it is read and run again.
    @After
    fun nothingWritten() {
        if (written.isNotEmpty()) fail("wrote ${written.joinToString()} in $folder: read them, then run again")
    }

    private fun account(): Pair<Int, String> {
        val tag = Store.saveExport(app, TestData.th18ExportJson())
        val id = widget()
        Store.setWidgetAccount(app, id, tag)
        return id to tag
    }

    @Test
    fun everyStyleInEveryThemeLooksAsBefore() {
        val (id, tag) = account()
        for (style in WidgetStyle.entries) {
            for (theme in WidgetTheme.entries) {
                Store.setWidgetStyle(app, id, style)
                Store.setWidgetTheme(app, id, theme)
                check("${style.key}_${theme.key}", lookOf(id, tag))
            }
        }
    }

    @Test
    fun thickBarsLookAsBefore() {
        val (id, tag) = account()
        Store.setWidgetBar(app, id, WidgetBar.THICK)
        for (style in listOf(WidgetStyle.SECTIONS, WidgetStyle.PAGES)) {
            for (theme in listOf(WidgetTheme.CLASSIC, WidgetTheme.LIGHT)) {
                Store.setWidgetStyle(app, id, style)
                Store.setWidgetTheme(app, id, theme)
                check("${style.key}_${theme.key}_thick", lookOf(id, tag))
            }
        }
    }

    // Two days on: upgrades have finished, so Clear and Done show and the export line is orange.
    @Test
    fun laterWithFinishedUpgradesLooksAsBefore() {
        val (id, tag) = account()
        for (style in WidgetStyle.entries) {
            Store.setWidgetStyle(app, id, style)
            check("${style.key}_later", lookOf(id, tag, laterMs = 2L * 24 * 3_600_000))
        }
    }

    // With a second account the title is a chip that switches between them.
    @Test
    fun twoAccountsLookAsBefore() {
        val (id, tag) = account()
        Store.saveExport(app, TestData.th19ExportJson())
        check("sections_two_accounts", lookOf(id, tag))
    }

    // Before any import: the header and the empty message.
    @Test
    fun noVillageLooksAsBefore() {
        check("empty", lookOf(widget(), null))
    }

    // The small widget's three sizes, in two themes.
    @Test
    fun theSmallWidgetLooksAsBefore() {
        val tag = Store.saveExport(app, TestData.th18ExportJson())
        val id = shadowOf(manager).createWidget(NextWidget::class.java, R.layout.widget_next)
        Store.setWidgetAccount(app, id, tag)
        val village = Store.village(app, tag)!!
        val sizes = mapOf(WidgetRenderer.NextSize.STRIP to (300 to 60), WidgetRenderer.NextSize.UP_NEXT to (300 to 200), WidgetRenderer.NextSize.GLANCE to (180 to 180))
        for (theme in listOf(WidgetTheme.CLASSIC, WidgetTheme.DARK)) {
            Store.setWidgetTheme(app, id, theme)
            for ((size, box) in sizes) {
                val views = WidgetRenderer.buildNext(app, id, tag, village, village.exportedAtMillis + 60_000, size)
                check("small_${size.name.lowercase()}_${theme.key}", laidOut(views, box.first, box.second))
            }
        }
    }

    // On a Friday with Raid Weekend and Ranked on, with and without a hidden event.
    @Test
    fun theEventsWidgetLooksAsBefore() {
        val id = shadowOf(manager).createWidget(EventsWidget::class.java, R.layout.widget_events)
        val now = java.time.Instant.parse("2026-11-20T12:00:00Z").toEpochMilli()
        check("events", laidOut(WidgetRenderer.buildEvents(app, id, now, EventDates.current(app)), 300, 300))
        Store.setHiddenEvents(app, id, setOf(EventKind.entries.first()))
        check("events_hiding_one", laidOut(WidgetRenderer.buildEvents(app, id, now, EventDates.current(app)), 300, 300))
    }

    @Test
    fun theAccountsWidgetLooksAsBefore() {
        val first = Store.saveExport(app, TestData.th18ExportJson())
        Store.saveExport(app, TestData.th19ExportJson())
        val id = shadowOf(manager).createWidget(AccountsWidget::class.java, R.layout.widget_accounts)
        val now = Store.village(app, first)!!.exportedAtMillis + 60_000
        check("accounts", laidOut(WidgetRenderer.buildAccounts(app, id, now), 300, 300))
    }

    @Test
    fun aShortPageLooksAsBefore() {
        val (id, tag) = account()
        Store.setWidgetStyle(app, id, WidgetStyle.PAGES)
        check("pages_two_rows", lookOf(id, tag, perPage = 2))
    }
}
