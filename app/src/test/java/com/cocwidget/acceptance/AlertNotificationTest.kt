package com.cocwidget.acceptance

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.widget.Switch
import com.cocwidget.R
import com.cocwidget.SettingsActivity
import com.cocwidget.TestData
import com.cocwidget.store.Store
import com.cocwidget.widget.AlertKind
import com.cocwidget.widget.Alerts
import com.cocwidget.widget.Notifier
import com.cocwidget.widget.WidgetRenderer
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

// Helper, Clock Tower, boost and import notifications as the app posts them, from real exports.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AlertNotificationTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val hourMs = 3_600_000L

    // The tests run at any hour of the day.
    @Before
    fun quietNightsOff() = Store.setQuietNights(app, false)

    // [json] as if exported [secondsAgo].
    private fun save(json: String, secondsAgo: Long, tag: String = "#MAIN"): String =
        Store.saveExport(app, JSONObject(json).put("tag", tag).put("timestamp", System.currentTimeMillis() / 1000 - secondsAgo).toString())

    private fun alerts(): List<Notification> =
        shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.filter { it.channelId == "alerts" }

    private val Notification.title get() = extras.getCharSequence(Notification.EXTRA_TITLE).toString()
    private val Notification.text get() = extras.getCharSequence(Notification.EXTRA_TEXT).toString()

    private fun update() = WidgetRenderer.update(app) { null }

    private fun alarmTimes() = shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms.map { it.triggerAtTime }

    // The TH19 export's helpers had 38,933 s to go.
    @Test
    fun helpersReady() {
        save(TestData.th19ExportJson(), 38_933 + 60)
        update()
        val alert = alerts().single()
        assertEquals(app.getString(R.string.helpers_ready), alert.title)
        assertEquals(app.getString(R.string.notify_helpers_ready), alert.text)
    }

    @Test
    fun onlyOnce() {
        save(TestData.th19ExportJson(), 38_933 + 60)
        update()
        app.getSystemService(NotificationManager::class.java).cancelAll()
        update()
        assertTrue(alerts().isEmpty())
    }

    @Test
    fun withTwoAccountsItSaysWhich() {
        val main = save(TestData.th19ExportJson(), 38_933 + 60)
        Store.setDisplayName(app, main, "Ben main")
        save(TestData.superchargingExportJson(), 32_323 + 60, "#SECOND")
        update()
        val texts = alerts().filter { it.title == app.getString(R.string.helpers_ready) }.map { it.text }
        assertEquals(2, texts.size)
        assertTrue(texts.toString(), texts.any { it.startsWith("Ben main (TH19) · ") })
        assertTrue(texts.toString(), texts.any { it.startsWith("#SECOND (TH18) · ") })
    }

    // The TH16 export has upgrades running in the Builder Base and a tower ready in 10,638 s.
    @Test
    fun clockTowerReadyCountsWhatItWouldSpeedUp() {
        save(TestData.exportJson(), 10_638 + 60)
        update()
        val running = Alerts.builderBaseRunning(Store.village(app, "#MAIN")!!, System.currentTimeMillis())
        assertTrue(running > 0)
        val alert = alerts().single { it.title == app.getString(R.string.notify_clock_tower_title) }
        assertEquals(app.resources.getQuantityString(R.plurals.notify_clock_tower, running, running), alert.text)
    }

    @Test
    fun boostsAreOffUntilSwitchedOn() {
        // Its Pet Potion had 533 s to go.
        save(TestData.exportJson(), 533 + 60)
        update()
        assertTrue(alerts().isEmpty())
    }

    @Test
    fun aBoostThatEndsIsNamed() {
        Store.setAlertOn(app, AlertKind.BOOST_ENDED, true, 0)
        save(TestData.exportJson(), 533 + 60)
        update()
        assertEquals("Pet Potion (24x) ended", alerts().single().title)
        assertEquals(app.getString(R.string.notify_boost_pets), alerts().single().text)
    }

    private fun firstFinishSec(json: String): Long {
        val village = TestData.village(json)
        return (village.upgrades.minOf { village.endMillis(it) } - village.exportedAtMillis) / 1000
    }

    private fun importReminders() = alerts().filter { it.title == app.getString(R.string.notify_import_title) }

    @Test
    fun theImportReminderComesADayAfterAFinishAndGoesWithTheNextImport() {
        val json = TestData.exportJson()
        save(json, firstFinishSec(json) + Alerts.IMPORT_AFTER_MS / 1000 + 60)
        update()
        val finished = Alerts.finishedSinceImport(Store.village(app, "#MAIN")!!, System.currentTimeMillis())
        assertEquals(app.resources.getQuantityString(R.plurals.notify_import, finished, finished), importReminders().single().text)

        save(json, 0)
        update()
        assertTrue(importReminders().isEmpty())
    }

    // Clearing Done rows from the widget doesn't make the export any newer.
    @Test
    fun clearingFinishedUpgradesDoesntStopTheImportReminder() {
        val json = TestData.exportJson()
        save(json, firstFinishSec(json) + Alerts.IMPORT_AFTER_MS / 1000 + 60)
        Store.clearFinished(app, "#MAIN", System.currentTimeMillis())
        update()
        assertEquals(1, importReminders().size)
    }

    @Test
    fun thePhoneWakesForAnAlertBeforeAnyUpgradeEnds() {
        val json = JSONObject(TestData.th19ExportJson())
        val exportedAt = System.currentTimeMillis() / 1000
        save(json.toString(), 0)
        val village = Store.village(app, "#MAIN")!!
        val helpersAt = village.helpersReadyMillis()
        assertTrue(village.upgrades.all { village.endMillis(it) > helpersAt })
        update()
        assertTrue(alarmTimes().any { it in exportedAt * 1000 + 38_932_000..exportedAt * 1000 + 38_935_000 })

        Store.setAlertOn(app, AlertKind.HELPERS, false, System.currentTimeMillis())
        update()
        assertFalse(helpersAt in alarmTimes())
    }

    @Test
    fun settingsHasASwitchForEach() {
        val page = Screens.open<SettingsActivity>()
        for (kind in AlertKind.entries) {
            val switch = Screens.views<Switch>(Screens.root(page)).single { it.contentDescription == app.getString(kind.label) }
            assertEquals(kind.name, kind.onByDefault, switch.isChecked)
            switch.performClick()
            assertEquals(kind.name, !kind.onByDefault, Store.alertOn(app, kind))
        }
    }

    @Test
    fun switchingOneOnNotesWhen() {
        Store.setAlertOn(app, AlertKind.BOOST_ENDED, true, 5 * hourMs)
        assertEquals(5 * hourMs, Store.alertSince(app, AlertKind.BOOST_ENDED))
        assertEquals(0, Store.alertSince(app, AlertKind.HELPERS))
    }

    @Test
    fun quietNightsHoldThemBack() {
        Store.setQuietNights(app, true)
        // Asleep all day but for one minute that isn't now.
        val minute = java.time.LocalTime.now().let { it.hour * 60 + it.minute }
        Store.setSleep(app, com.cocwidget.plan.Bedtime.Sleep((minute + 720) % 1440, (minute + 719) % 1440))
        val main = save(TestData.th19ExportJson(), 38_933 + 60)
        Notifier.notifyAlerts(app, main, Store.wholeVillage(app, main)!!, System.currentTimeMillis(), null)
        assertTrue(alerts().isEmpty())
        assertTrue(Store.notifiedAlerts(app, main).isEmpty())
    }
}
