package com.cocwidget.acceptance

import android.appwidget.AppWidgetManager
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.RemoteViews
import com.cocwidget.AccountsWidget
import com.cocwidget.EventsWidget
import com.cocwidget.NextWidget
import com.cocwidget.R
import com.cocwidget.TestData
import com.cocwidget.events.EventDates
import com.cocwidget.events.EventKind
import com.cocwidget.store.Store
import com.cocwidget.widget.WidgetKind
import com.cocwidget.widget.WidgetLayout
import com.cocwidget.widget.WidgetPart
import com.cocwidget.widget.WidgetPartsConfig
import com.cocwidget.widget.WidgetRenderer
import com.cocwidget.widget.WidgetRenderer.NextSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Instant

// The small, Events and Accounts widgets drawn with their parts switched off, and back on. A
// widget redraws on top of what's on screen, so each part is checked coming back as well as going.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SmallerWidgetPartsTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val manager get() = shadowOf(AppWidgetManager.getInstance(app))

    private fun switch(id: Int, kind: WidgetKind, vararg off: WidgetPart) {
        val config = WidgetPartsConfig.of(app, kind)
        Store.setWidgetLayout(app, id, off.fold(WidgetLayout.defaults(config)) { layout, part -> layout.switched(config, part, false) })
    }

    private fun shown(root: View, id: Int): Boolean = Screens.showing(root, id)

    private fun children(root: View, id: Int): Int = root.findViewById<ViewGroup>(id).childCount

    private fun small(): Triple<Int, String, Long> {
        val tag = Store.saveExport(app, TestData.th18ExportJson())
        val id = manager.createWidget(NextWidget::class.java, R.layout.widget_next)
        Store.setWidgetAccount(app, id, tag)
        return Triple(id, tag, Store.village(app, tag)!!.exportedAtMillis + 60_000)
    }

    private fun drawSmall(id: Int, tag: String, now: Long, size: NextSize): RemoteViews =
        WidgetRenderer.buildNext(app, id, tag, Store.village(app, tag), now, size)

    @Test
    fun theSmallWidgetsPartsGoAndComeBack() {
        val (id, tag, now) = small()
        val root = drawSmall(id, tag, now, NextSize.UP_NEXT).apply(app, FrameLayout(app))
        assertTrue(shown(root, R.id.chips))
        assertTrue("the fixture has a potion running", children(root, R.id.boosts) > 0)
        assertEquals(3, children(root, R.id.next_more))
        assertTrue(shown(root, R.id.next_label))

        switch(id, WidgetKind.SMALL, WidgetPart.NEXT_IDLE_CHIPS, WidgetPart.NEXT_BOOSTS, WidgetPart.NEXT_UP_NEXT, WidgetPart.NEXT_FINISH_TIME)
        drawSmall(id, tag, now, NextSize.UP_NEXT).reapply(app, root)
        assertFalse(shown(root, R.id.chips))
        assertFalse(shown(root, R.id.boosts))
        assertFalse(shown(root, R.id.next_more))
        assertEquals(0, children(root, R.id.next_more))
        assertFalse(shown(root, R.id.next_label))
        // The next to finish is still there.
        assertTrue(shown(root, R.id.timer))

        switch(id, WidgetKind.SMALL)
        drawSmall(id, tag, now, NextSize.UP_NEXT).reapply(app, root)
        assertTrue(shown(root, R.id.chips))
        assertTrue(shown(root, R.id.boosts))
        assertTrue(shown(root, R.id.next_more))
        assertTrue(shown(root, R.id.next_label))
    }

    // Glance has the one chip and the boosts, and the one-line size keeps its line.
    @Test
    fun theOtherSmallSizesFollowTheSameSwitches() {
        val (id, tag, now) = small()
        switch(id, WidgetKind.SMALL, WidgetPart.NEXT_IDLE_CHIPS, WidgetPart.NEXT_BOOSTS)
        val glance = drawSmall(id, tag, now, NextSize.GLANCE).apply(app, FrameLayout(app))
        assertFalse(shown(glance, R.id.chip_1))
        assertFalse(shown(glance, R.id.boosts))
        assertTrue(shown(glance, R.id.timer))
        val strip = drawSmall(id, tag, now, NextSize.STRIP).apply(app, FrameLayout(app))
        assertTrue(shown(strip, R.id.status))
    }

    private fun events(): Pair<Int, Long> {
        val id = manager.createWidget(EventsWidget::class.java, R.layout.widget_events)
        return id to Instant.parse("2026-11-20T12:00:00Z").toEpochMilli()
    }

    private fun drawEvents(id: Int, now: Long): RemoteViews = WidgetRenderer.buildEvents(app, id, now, EventDates.current(app))

    @Test
    fun theEventsWidgetsTitleEditAndResetCanGo() {
        val (id, now) = events()
        Store.setHiddenEvents(app, id, setOf(EventKind.entries.first()))
        val root = drawEvents(id, now).apply(app, FrameLayout(app))
        assertTrue(shown(root, R.id.events_title))
        assertTrue(shown(root, R.id.events_edit))
        assertTrue(shown(root, R.id.events_reset))

        // Without the title, Edit keeps its place at the end.
        switch(id, WidgetKind.EVENTS, WidgetPart.EVENTS_TITLE, WidgetPart.EVENTS_RESET)
        drawEvents(id, now).reapply(app, root)
        assertFalse(shown(root, R.id.events_title))
        assertEquals(View.INVISIBLE, root.findViewById<View>(R.id.events_title).visibility)
        assertTrue(shown(root, R.id.events_edit))
        assertFalse(shown(root, R.id.events_reset))

        switch(id, WidgetKind.EVENTS, WidgetPart.EVENTS_TITLE, WidgetPart.EVENTS_EDIT)
        drawEvents(id, now).reapply(app, root)
        assertFalse(shown(root, R.id.events_header))
        assertTrue(shown(root, R.id.events_reset))
        assertTrue(children(root, R.id.event_rows) > 0)

        switch(id, WidgetKind.EVENTS)
        drawEvents(id, now).reapply(app, root)
        assertTrue(shown(root, R.id.events_title))
        assertTrue(shown(root, R.id.events_edit))
    }

    @Test
    fun theAccountsWidgetsTitleAndOpenCanGo() {
        val first = Store.saveExport(app, TestData.th18ExportJson())
        Store.saveExport(app, TestData.th19ExportJson())
        val id = manager.createWidget(AccountsWidget::class.java, R.layout.widget_accounts)
        val now = Store.village(app, first)!!.exportedAtMillis + 60_000
        val root = WidgetRenderer.buildAccounts(app, id, now).apply(app, FrameLayout(app))
        assertTrue(shown(root, R.id.accounts_open))

        switch(id, WidgetKind.ACCOUNTS, WidgetPart.ACCOUNTS_OPEN)
        WidgetRenderer.buildAccounts(app, id, now).reapply(app, root)
        assertFalse(shown(root, R.id.accounts_open))
        assertTrue(shown(root, R.id.accounts_title))

        switch(id, WidgetKind.ACCOUNTS, WidgetPart.ACCOUNTS_OPEN, WidgetPart.ACCOUNTS_TITLE)
        WidgetRenderer.buildAccounts(app, id, now).reapply(app, root)
        assertFalse(shown(root, R.id.accounts_header))
        // A tap on the widget still opens the app.
        assertTrue(root.findViewById<View>(R.id.accounts_root).hasOnClickListeners())

        switch(id, WidgetKind.ACCOUNTS)
        WidgetRenderer.buildAccounts(app, id, now).reapply(app, root)
        assertTrue(shown(root, R.id.accounts_header))
        assertTrue(shown(root, R.id.accounts_title))
        assertTrue(shown(root, R.id.accounts_open))
    }
}
