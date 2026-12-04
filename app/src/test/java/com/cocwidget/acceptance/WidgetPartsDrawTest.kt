package com.cocwidget.acceptance

import android.appwidget.AppWidgetManager
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import com.cocwidget.R
import com.cocwidget.TestData
import com.cocwidget.VillageWidget
import com.cocwidget.store.Store
import com.cocwidget.widget.Slot
import com.cocwidget.widget.WidgetLayout
import com.cocwidget.widget.WidgetPart
import com.cocwidget.widget.WidgetPartsConfig
import com.cocwidget.widget.WidgetRenderer
import com.cocwidget.widget.WidgetStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

// A big widget drawn with its parts moved or switched off.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WidgetPartsDrawTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val config get() = WidgetPartsConfig.of(app)

    private fun placed(): Pair<Int, String> {
        val tag = Store.saveExport(app, TestData.th18ExportJson())
        val id = shadowOf(AppWidgetManager.getInstance(app)).createWidget(VillageWidget::class.java, R.layout.widget)
        Store.setWidgetAccount(app, id, tag)
        return id to tag
    }

    private fun draw(id: Int, tag: String, laterMs: Long = 60_000): View {
        val village = Store.village(app, tag)!!
        return WidgetRenderer.build(app, id, tag, village, village.exportedAtMillis + laterMs).apply(app, FrameLayout(app))
    }

    private fun slotOf(root: View, id: Int): Int = (root.findViewById<View>(id).parent as View).id

    private fun save(id: Int, vararg moves: Triple<String, String, Boolean>) {
        Store.setWidgetLayout(app, id, WidgetLayout.of(config, moves.toList()))
    }

    // Every part with a layout has one called wpart_<key>, whose outer view is the part's root.
    @Test
    fun everyPartsLayoutIsItsOwn() {
        for (part in WidgetPart.entries) {
            val layout = part.layout ?: continue
            assertEquals(part.key, "wpart_${part.key}", app.resources.getResourceEntryName(layout))
            val inflated = LayoutInflater.from(app).inflate(layout, FrameLayout(app), false)
            assertEquals(part.key, part.root, inflated.id)
        }
    }

    @Test
    fun partsSitInTheSlotsTheWidgetSays() {
        val (id, tag) = placed()
        val before = draw(id, tag)
        assertEquals(R.id.slot_header, slotOf(before, R.id.open))
        assertEquals(R.id.slot_top, slotOf(before, R.id.chips))
        assertEquals(R.id.slot_bottom, slotOf(before, R.id.helpers))

        save(id, Triple("open", "footer", true), Triple("idle_chips", "bottom", true), Triple("helpers", "top", true))
        val after = draw(id, tag)
        assertEquals(R.id.slot_footer, slotOf(after, R.id.open))
        assertEquals(R.id.slot_bottom, slotOf(after, R.id.chips))
        assertEquals(R.id.slot_top, slotOf(after, R.id.helpers))
        // Saved first, so first in its slot.
        assertEquals(R.id.helpers, after.findViewById<android.view.ViewGroup>(R.id.slot_top).getChildAt(0).id)
        assertTrue(after.findViewById<View>(R.id.open).performClick())
    }

    @Test
    fun aPartSwitchedOffIsntDrawn() {
        val (id, tag) = placed()
        save(id, Triple("import", "header", false), Triple("helpers", "bottom", false), Triple("idle_chips", "top", false))
        val root = draw(id, tag)
        assertFalse(Screens.showing(root, R.id.sync))
        assertFalse(Screens.showing(root, R.id.helpers))
        assertFalse(Screens.showing(root, R.id.chips))
        assertTrue(Screens.showing(root, R.id.open))
    }

    @Test
    fun finishTimesCanBeLeftOffTheRows() {
        val (id, tag) = placed()
        fun finishes(root: View) = Screens.all(root.findViewById(R.id.rows)).count { it.id == R.id.finish && it.visibility == View.VISIBLE }
        assertTrue(finishes(draw(id, tag)) > 0)
        save(id, Triple("finish_time", "row", false))
        assertEquals(0, finishes(draw(id, tag)))
    }

    // On Sections the potions sit on the section headers, so switching boosts off takes them off there.
    @Test
    fun boostsOffTakesThePotionsOffTheSectionHeaders() {
        val (id, tag) = placed()
        fun badges(root: View) = Screens.all(root).count { (it.id == R.id.badge_chip || it.id == R.id.badge_snack_chip) && it.visibility == View.VISIBLE }
        assertTrue("the fixture has a potion running", badges(draw(id, tag)) > 0)
        save(id, Triple("boosts", "bottom", false))
        assertEquals(0, badges(draw(id, tag)))
    }

    // A Pages widget counts only the strips it shows, each with its slot's gap.
    @Test
    fun pagesCountTheStripsTheWidgetShows() {
        val (id, tag) = placed()
        Store.setWidgetStyle(app, id, WidgetStyle.PAGES)
        val village = Store.village(app, tag)!!
        val now = village.exportedAtMillis + 60_000
        fun chrome() = WidgetRenderer.pageSizes(village, now, Store.widgetLayout(app, id)).first().first - 40f
        val full = chrome()
        save(id, Triple("helpers", "bottom", false))
        assertEquals(full - (WidgetPart.HELPERS.heightDp + Slot.BOTTOM.gapDp), chrome())
        // Under the rows the gap is smaller than under the header.
        save(id, Triple("idle_chips", "bottom", true))
        assertEquals(full - (Slot.TOP.gapDp - Slot.BOTTOM.gapDp), chrome())
        // In the header or footer a part takes no height of its own.
        save(id, Triple("open", "footer", true))
        assertEquals(full, chrome())
    }

    @Test
    fun aRemovedWidgetForgetsItsParts() {
        val (id, _) = placed()
        save(id, Triple("open", "footer", true))
        Store.forgetWidgets(app, intArrayOf(id))
        assertEquals(WidgetLayout.defaults(config), Store.widgetLayout(app, id))
    }
}
