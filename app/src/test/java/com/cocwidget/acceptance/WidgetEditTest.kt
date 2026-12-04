package com.cocwidget.acceptance

import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.Switch
import com.cocwidget.EventsWidget
import com.cocwidget.EventsWidgetConfigActivity
import com.cocwidget.NextWidget
import com.cocwidget.R
import com.cocwidget.SettingsActivity
import com.cocwidget.TestData
import com.cocwidget.VillageWidget
import com.cocwidget.WidgetEditActivity
import com.cocwidget.store.Store
import com.cocwidget.widget.Slot
import com.cocwidget.widget.WidgetBar
import com.cocwidget.widget.WidgetKind
import com.cocwidget.widget.WidgetLayout
import com.cocwidget.widget.WidgetPart
import com.cocwidget.widget.WidgetPartsConfig
import com.cocwidget.widget.WidgetStyle
import com.cocwidget.widget.WidgetTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlertDialog

// The widget editor, reached from Settings: each change is saved and shown straight away.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WidgetEditTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val config get() = WidgetPartsConfig.of(app)

    private fun widget(tag: String): Int {
        val id = shadowOf(AppWidgetManager.getInstance(app)).createWidget(VillageWidget::class.java, R.layout.widget)
        Store.setWidgetAccount(app, id, tag)
        return id
    }

    private fun placed(): Int = widget(Store.saveExport(app, TestData.th18ExportJson()))

    private fun editor(id: Int): WidgetEditActivity =
        Screens.open<WidgetEditActivity> { putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id) }

    private fun root(activity: WidgetEditActivity): View = Screens.root(activity).also { Screens.layOut(activity) }

    private fun described(root: View, description: String): View =
        Screens.all(root).first { it.contentDescription?.toString() == description }

    private fun switchFor(root: View, part: WidgetPart): Switch =
        Screens.views<Switch>(root).first { it.contentDescription == app.getString(part.label) }

    private fun layout(id: Int): WidgetLayout = Store.widgetLayout(app, id)

    private fun smallWidget(tag: String): Int {
        val id = shadowOf(AppWidgetManager.getInstance(app)).createWidget(NextWidget::class.java, R.layout.widget_next)
        Store.setWidgetAccount(app, id, tag)
        return id
    }

    private fun eventsWidget(): Int = shadowOf(AppWidgetManager.getInstance(app)).createWidget(EventsWidget::class.java, R.layout.widget_events)

    @Test
    fun settingsListsEachWidgetAndOpensItsEditor() {
        val tag = Store.saveExport(app, TestData.th18ExportJson())
        widget(tag)
        val second = widget(tag)
        smallWidget(tag)
        eventsWidget()
        val settings = Screens.open<SettingsActivity>()
        val texts = Screens.texts(Screens.root(settings))
        val rows = texts.filter { it.startsWith("Upgrades ") && "Sections" in it && "Classic" in it }
        assertEquals(texts.toString(), listOf("Upgrades 1: ", "Upgrades 2: "), rows.map { it.substringBefore(": ") + ": " })
        val label = Store.label(app, tag)
        assertTrue(texts.toString(), "Next to finish: $label · Classic" in texts)
        assertTrue(texts.toString(), "Events: Classic" in texts)
        Screens.tappable(Screens.root(settings), rows[1])!!.performClick()
        val started = shadowOf(app).nextStartedActivity
        assertEquals(WidgetEditActivity::class.java.name, started.component?.className)
        assertEquals(second, started.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1))
    }

    // The small widget has colours and parts, without a big widget's layout, bars or Classic button.
    @Test
    fun theSmallWidgetsEditorSwitchesItsParts() {
        val id = smallWidget(Store.saveExport(app, TestData.th18ExportJson()))
        val activity = editor(id)
        val texts = Screens.texts(root(activity))
        assertFalse(app.getString(R.string.widget_edit_layout) in texts)
        assertNull(Screens.tappable(root(activity), app.getString(WidgetBar.THICK.label)))
        assertNull(Screens.tappable(root(activity), app.getString(R.string.widget_edit_classic)))
        assertTrue(Screens.tappable(root(activity), app.getString(WidgetTheme.DARK.label)) != null)
        // A fixed part has no arrows and nowhere else to go.
        val name = app.getString(WidgetPart.NEXT_UP_NEXT.label)
        assertTrue(Screens.all(root(activity)).none { it.contentDescription?.toString() == app.getString(R.string.widget_edit_move_up, name) })
        assertTrue(Screens.all(root(activity)).none { it.contentDescription?.toString() == app.getString(R.string.widget_edit_where, name) })

        assertTrue(Screens.showing(root(activity), R.id.next_more))
        switchFor(root(activity), WidgetPart.NEXT_UP_NEXT).performClick()
        assertFalse(Store.widgetLayout(app, id, WidgetKind.SMALL).isOn(WidgetPart.NEXT_UP_NEXT))
        assertFalse(Screens.showing(root(activity), R.id.next_more))
    }

    @Test
    fun theEventsWidgetsEditorPicksItsEvents() {
        val id = eventsWidget()
        val activity = editor(id)
        assertTrue(Screens.showing(root(activity), R.id.events_edit))
        switchFor(root(activity), WidgetPart.EVENTS_EDIT).performClick()
        assertFalse(Screens.showing(root(activity), R.id.events_edit))
        Screens.tappable(root(activity), app.getString(R.string.widget_edit_events))!!.performClick()
        val started = shadowOf(app).nextStartedActivity
        assertEquals(EventsWidgetConfigActivity::class.java.name, started.component?.className)
        assertEquals(id, started.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1))
        // Straight to the events: the colours are on the editor already.
        org.robolectric.Robolectric.buildActivity(EventsWidgetConfigActivity::class.java, started).setup()
        val dialog = ShadowAlertDialog.getLatestAlertDialog() as AlertDialog
        assertEquals(com.cocwidget.events.EventKind.entries.size, dialog.listView.adapter.count)
    }

    // Use this look on every widget goes only to widgets of the same kind.
    @Test
    fun theLookGoesOnlyToTheSameKind() {
        val tag = Store.saveExport(app, TestData.th18ExportJson())
        val big = widget(tag)
        val id = smallWidget(tag)
        val other = smallWidget(tag)
        val smallConfig = WidgetPartsConfig.of(app, WidgetKind.SMALL)
        Store.setWidgetTheme(app, id, WidgetTheme.DARK)
        Store.setWidgetLayout(app, id, Store.widgetLayout(app, id, WidgetKind.SMALL).switched(smallConfig, WidgetPart.NEXT_BOOSTS, false))
        val activity = editor(id)
        Screens.tappable(root(activity), app.getString(R.string.widget_edit_all))!!.performClick()
        assertEquals(WidgetTheme.DARK, Store.widgetTheme(app, other))
        assertFalse(Store.widgetLayout(app, other, WidgetKind.SMALL).isOn(WidgetPart.NEXT_BOOSTS))
        assertEquals(WidgetTheme.CLASSIC, Store.widgetTheme(app, big))
        assertEquals(WidgetLayout.defaults(config), layout(big))
    }

    @Test
    fun settingsSaysHowToAddOneWithNone() {
        val settings = Screens.open<SettingsActivity>()
        assertTrue(app.getString(R.string.widgets_none) in Screens.texts(Screens.root(settings)))
    }

    // A list drawn in the app stays empty on a phone, so the preview draws a list's rows without
    // one. Found on an API 37 emulator: Timeline and Accounts previews showed no rows.
    private fun previewRows(id: Int, list: Int, rows: Int): Int {
        val preview = described(root(editor(id)), app.getString(R.string.widget_edit_preview))
        assertFalse("the list isn't drawn", Screens.showing(preview, list))
        assertTrue(Screens.showing(preview, rows))
        return preview.findViewById<android.view.ViewGroup>(rows).childCount
    }

    @Test
    fun theTimelinePreviewShowsItsRows() {
        val id = placed()
        Store.setWidgetStyle(app, id, WidgetStyle.TIMELINE)
        assertTrue(previewRows(id, R.id.timeline_list, R.id.rows) > 1)
    }

    @Test
    fun theAccountsPreviewShowsItsRows() {
        Store.saveExport(app, TestData.th18ExportJson())
        Store.saveExport(app, TestData.th19ExportJson())
        val id = shadowOf(AppWidgetManager.getInstance(app)).createWidget(com.cocwidget.AccountsWidget::class.java, R.layout.widget_accounts)
        assertEquals(2, previewRows(id, R.id.accounts_list, R.id.accounts_rows))
    }

    // The preview is the widget itself, and a tap on it reaches none of its buttons.
    @Test
    fun thePreviewIsTheWidgetAndKeepsItsTapsToItself() {
        val id = placed()
        val activity = editor(id)
        val root = root(activity)
        val preview = described(root, app.getString(R.string.widget_edit_preview))
        val open = preview.findViewById<View>(R.id.open)
        assertTrue(open.isShown)
        // A PendingIntent fired from a widget view isn't recorded here, so the button reports any tap that reaches it.
        var reached = false
        open.setOnClickListener { reached = true }
        val at = IntArray(2).also { open.getLocationInWindow(it) }
        val from = IntArray(2).also { preview.getLocationInWindow(it) }
        val x = (at[0] - from[0] + open.width / 2).toFloat()
        val y = (at[1] - from[1] + open.height / 2).toFloat()
        val time = SystemClock.uptimeMillis()
        preview.dispatchTouchEvent(MotionEvent.obtain(time, time, MotionEvent.ACTION_DOWN, x, y, 0))
        preview.dispatchTouchEvent(MotionEvent.obtain(time, time + 50, MotionEvent.ACTION_UP, x, y, 0))
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(reached)
    }

    @Test
    fun switchingAPartOffSavesItAndRedraws() {
        val id = placed()
        val activity = editor(id)
        assertTrue(Screens.showing(root(activity), R.id.sync))
        switchFor(root(activity), WidgetPart.IMPORT).performClick()
        assertFalse(layout(id).isOn(WidgetPart.IMPORT))
        assertFalse(Screens.showing(root(activity), R.id.sync))
    }

    @Test
    fun theLastWayIntoTheAppCantBeSwitchedOff() {
        val id = placed()
        val activity = editor(id)
        assertTrue(switchFor(root(activity), WidgetPart.OPEN).isEnabled)
        switchFor(root(activity), WidgetPart.ALL_UPGRADES).performClick()
        assertFalse(switchFor(root(activity), WidgetPart.OPEN).isEnabled)
        // It looks locked, not just stuck.
        assertTrue(switchFor(root(activity), WidgetPart.OPEN).alpha < 1f)
        assertEquals(1f, switchFor(root(activity), WidgetPart.ALL_UPGRADES).alpha)
        assertTrue(layout(id).isOn(WidgetPart.OPEN))
    }

    @Test
    fun anArrowMovesAPartWithinItsSlot() {
        val id = placed()
        val activity = editor(id)
        val open = app.getString(WidgetPart.OPEN.label)
        assertFalse(described(root(activity), app.getString(R.string.widget_edit_move_down, open)).isEnabled)
        described(root(activity), app.getString(R.string.widget_edit_move_up, open)).performClick()
        assertEquals(listOf(WidgetPart.OPEN, WidgetPart.IMPORT), layout(id).shown(Slot.HEADER))
        val header = root(activity).findViewById<android.view.ViewGroup>(R.id.slot_header)
        assertEquals(R.id.open, header.getChildAt(0).id)
    }

    @Test
    fun aPartCanMoveToAnotherSlot() {
        val id = placed()
        val activity = editor(id)
        described(root(activity), app.getString(R.string.widget_edit_where, app.getString(WidgetPart.OPEN.label))).performClick()
        val list = (ShadowAlertDialog.getLatestAlertDialog() as AlertDialog).listView
        assertEquals(2, list.adapter.count)
        shadowOf(list).performItemClick(1)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(Slot.FOOTER, layout(id).slotOf(WidgetPart.OPEN))
        assertEquals(R.id.slot_footer, (root(activity).findViewById<View>(R.id.open).parent as View).id)
    }

    @Test
    fun classicWithThickBarsIsOneTap() {
        val id = placed()
        Store.setWidgetStyle(app, id, WidgetStyle.TIMELINE)
        Store.setWidgetTheme(app, id, WidgetTheme.DARK)
        val activity = editor(id)
        Screens.tappable(root(activity), app.getString(R.string.widget_edit_classic))!!.performClick()
        assertEquals(WidgetStyle.SECTIONS, Store.widgetStyle(app, id))
        assertEquals(WidgetTheme.CLASSIC, Store.widgetTheme(app, id))
        assertEquals(WidgetBar.THICK, Store.widgetBar(app, id))
    }

    @Test
    fun resetPutsThePartsBack() {
        val id = placed()
        Store.setWidgetLayout(app, id, layout(id).movedTo(config, WidgetPart.OPEN, Slot.FOOTER).switched(config, WidgetPart.HELPERS, false))
        val activity = editor(id)
        Screens.tappable(root(activity), app.getString(R.string.widget_edit_reset))!!.performClick()
        assertEquals(WidgetLayout.defaults(config), layout(id))
    }

    @Test
    fun theLookCanGoToEveryWidgetEachKeepingItsAccount() {
        val tag = Store.saveExport(app, TestData.th18ExportJson())
        val other = Store.saveExport(app, TestData.th19ExportJson())
        val id = widget(tag)
        val second = widget(other)
        Store.setWidgetStyle(app, id, WidgetStyle.PAGES)
        Store.setWidgetTheme(app, id, WidgetTheme.LIGHT)
        Store.setWidgetBar(app, id, WidgetBar.THICK)
        Store.setWidgetLayout(app, id, layout(id).switched(config, WidgetPart.HELPERS, false))
        val activity = editor(id)
        Screens.tappable(root(activity), app.getString(R.string.widget_edit_all))!!.performClick()
        assertEquals(WidgetStyle.PAGES, Store.widgetStyle(app, second))
        assertEquals(WidgetTheme.LIGHT, Store.widgetTheme(app, second))
        assertEquals(WidgetBar.THICK, Store.widgetBar(app, second))
        assertEquals(layout(id), layout(second))
        assertEquals(other, Store.widgetAccount(app, second))
    }

    // Timeline's rows already fill, so there's no bars choice, and picking a layout saves it.
    @Test
    fun timelineHasNoBarsChoice() {
        val id = placed()
        val activity = editor(id)
        assertTrue(Screens.tappable(root(activity), app.getString(WidgetBar.THICK.label)) != null)
        Screens.tappable(root(activity), app.getString(WidgetStyle.TIMELINE.label))!!.performClick()
        assertEquals(WidgetStyle.TIMELINE, Store.widgetStyle(app, id))
        assertNull(Screens.tappable(root(activity), app.getString(WidgetBar.THICK.label)))
        assertTrue(app.getString(R.string.widget_edit_bars_timeline) in Screens.texts(root(activity)))
    }

    @Test
    fun aWidgetNoLongerPlacedSaysSo() {
        val activity = editor(12345)
        assertTrue(app.getString(R.string.widget_edit_gone) in Screens.texts(root(activity)))
    }
}
