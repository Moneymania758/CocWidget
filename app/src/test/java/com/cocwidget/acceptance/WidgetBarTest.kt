package com.cocwidget.acceptance

import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.graphics.Color
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import android.widget.ProgressBar
import com.cocwidget.R
import com.cocwidget.TestData
import com.cocwidget.VillageWidget
import com.cocwidget.WidgetConfigActivity
import com.cocwidget.store.Store
import com.cocwidget.widget.WidgetBar
import com.cocwidget.widget.WidgetRenderer
import com.cocwidget.widget.WidgetStyle
import com.cocwidget.widget.WidgetTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlertDialog

// Thick bars: the rows as they looked before 3.0, picked per widget.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WidgetBarTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val manager get() = AppWidgetManager.getInstance(app)

    private fun placed(): Pair<Int, String> {
        val tag = Store.saveExport(app, TestData.th18ExportJson())
        val id = shadowOf(manager).createWidget(VillageWidget::class.java, R.layout.widget)
        Store.setWidgetAccount(app, id, tag)
        return id to tag
    }

    // The upgrade rows' bars, laid out at 1000 px wide.
    private fun bars(id: Int, tag: String): List<ProgressBar> {
        val village = Store.village(app, tag)!!
        val root = WidgetRenderer.build(app, id, tag, village, village.exportedAtMillis + 60_000).apply(app, FrameLayout(app))
        root.measure(View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)
        return Screens.views<ProgressBar>(root.findViewById(R.id.rows)).filter { it.id == R.id.bar }
    }

    private fun dp(value: Int) = (value * app.resources.displayMetrics.density).toInt()

    @Test
    fun aWidgetKeepsThinBarsUntilThickArePicked() {
        val (id, tag) = placed()
        assertEquals(WidgetBar.THIN, Store.widgetBar(app, id))
        val thin = bars(id, tag)
        assertTrue("the fixture has rows", thin.isNotEmpty())
        assertTrue(thin.all { it.height <= dp(4) })
    }

    @Test
    fun thickBarsFillTheRowInEveryThemeOnSectionsAndPages() {
        val (id, tag) = placed()
        Store.setWidgetBar(app, id, WidgetBar.THICK)
        val village = Store.village(app, tag)!!
        val now = village.exportedAtMillis + 60_000
        for (style in listOf(WidgetStyle.SECTIONS, WidgetStyle.PAGES)) {
            for (theme in WidgetTheme.entries) {
                Store.setWidgetStyle(app, id, style)
                Store.setWidgetTheme(app, id, theme)
                val thick = bars(id, tag)
                assertTrue("$style $theme has rows", thick.isNotEmpty())
                for (bar in thick) {
                    assertEquals("$style $theme", dp(36), bar.height)
                    assertEquals("$style $theme row", dp(40), (bar.parent as View).height)
                    // The finish time sits on the bar, so it takes the text's colour, not the dim one.
                    val finish = (bar.parent as View).findViewById<android.widget.TextView>(R.id.finish)
                    assertEquals("$style $theme", app.getColor(theme.text), finish.currentTextColor)
                }
                // A tint would flatten Classic's gradient, so only the other themes have one.
                if (theme == WidgetTheme.CLASSIC) assertTrue(thick.all { it.progressTintList == null })
                else assertTrue(thick.all { it.progressTintList != null })
            }
        }
        assertTrue("the fixture has upgrades part done", village.upgrades.any { village.progress(it, now) in 0.01..0.99 })
    }

    // A thick row is as tall as a Pages widget counts a row, so a page still fits.
    @Test
    fun aThickRowIsAsTallAsAPagesRow() {
        val (id, tag) = placed()
        Store.setWidgetBar(app, id, WidgetBar.THICK)
        Store.setWidgetStyle(app, id, WidgetStyle.PAGES)
        val village = Store.village(app, tag)!!
        val sizes = WidgetRenderer.pageSizes(village, village.exportedAtMillis + 60_000, Store.widgetLayout(app, id))
        val rowDp = sizes[1].first - sizes[0].first
        assertEquals(dp(rowDp.toInt()), (bars(id, tag).first().parent as View).height)
    }

    // Outside Classic, every text on a thick row reads against both the bar and the track, by day
    // and in dark mode: 4.5:1. Classic keeps the old look, white shadowed text on the green.
    @Test
    fun thickRowTextReadsOverTheBarAndTrack() {
        fun luminance(colour: Int): Double {
            fun channel(v: Int) = (v / 255.0).let { if (it <= 0.03928) it / 12.92 else Math.pow((it + 0.055) / 1.055, 2.4) }
            return 0.2126 * channel(Color.red(colour)) + 0.7152 * channel(Color.green(colour)) + 0.0722 * channel(Color.blue(colour))
        }
        fun contrast(a: Int, b: Int) = (maxOf(luminance(a), luminance(b)) + 0.05) / (minOf(luminance(a), luminance(b)) + 0.05)
        for (theme in WidgetTheme.entries - WidgetTheme.CLASSIC) {
            val ink = WidgetRenderer.Ink(app, theme, WidgetBar.THICK)
            for ((mode, pick) in listOf<Pair<String, (WidgetRenderer.Tone) -> Int>>("day" to { it.day }, "night" to { it.night })) {
                for ((under, background) in listOf("bar" to ink.thickBar, "track" to ink.thickTrack)) {
                    val ratio = contrast(pick(ink.text), pick(background))
                    assertTrue("$theme $mode text on $under ${"%.2f".format(ratio)}", ratio >= 4.5)
                }
                // The bar has to stand out from its track too, or the progress can't be seen.
                val apart = contrast(pick(ink.thickBar), pick(ink.thickTrack))
                assertTrue("$theme $mode bar against track ${"%.2f".format(apart)}", apart >= 1.8)
            }
        }
    }

    @Test
    fun placingASectionsWidgetAsksForTheBarsBeforeTheColours() {
        val (id, _) = placed()
        val intent = android.content.Intent(app, WidgetConfigActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        Robolectric.buildActivity(WidgetConfigActivity::class.java, intent).setup()
        fun pick(count: Int, index: Int) {
            val list = (ShadowAlertDialog.getLatestAlertDialog() as AlertDialog).listView
            assertEquals(count, list.adapter.count)
            shadowOf(list).performItemClick(index)
            shadowOf(Looper.getMainLooper()).idle()
        }
        pick(WidgetStyle.entries.size, WidgetStyle.PAGES.ordinal)
        pick(WidgetBar.entries.size, WidgetBar.THICK.ordinal)
        pick(WidgetTheme.entries.size, WidgetTheme.DARK.ordinal)
        assertEquals(WidgetStyle.PAGES, Store.widgetStyle(app, id))
        assertEquals(WidgetBar.THICK, Store.widgetBar(app, id))
        assertEquals(WidgetTheme.DARK, Store.widgetTheme(app, id))
    }

    // Timeline's rows already fill behind their text, so it goes straight to the colours.
    @Test
    fun aTimelineIsNotAskedForBars() {
        val (id, _) = placed()
        val intent = android.content.Intent(app, WidgetConfigActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        Robolectric.buildActivity(WidgetConfigActivity::class.java, intent).setup()
        shadowOf((ShadowAlertDialog.getLatestAlertDialog() as AlertDialog).listView).performItemClick(WidgetStyle.TIMELINE.ordinal)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(WidgetTheme.entries.size, (ShadowAlertDialog.getLatestAlertDialog() as AlertDialog).listView.adapter.count)
    }

    @Test
    fun aRemovedWidgetForgetsItsBars() {
        val (id, _) = placed()
        Store.setWidgetBar(app, id, WidgetBar.THICK)
        Store.forgetWidgets(app, intArrayOf(id))
        assertEquals(WidgetBar.THIN, Store.widgetBar(app, id))
    }
}
