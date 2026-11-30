package com.cocwidget.widget

import com.cocwidget.TestData
import com.cocwidget.TestData.upgrade
import com.cocwidget.TestData.villageOf
import com.cocwidget.game.BUILDER_POTION_MULTIPLIER
import com.cocwidget.game.Boost
import com.cocwidget.game.Helpers
import com.cocwidget.game.STUDY_SOUP_MULTIPLIER
import com.cocwidget.game.Section
import com.cocwidget.game.Village
import com.cocwidget.plan.Bedtime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

// Which alerts come and when, worked out without Android.
class AlertsTest {
    private val hour = 3_600L
    private val hourMs = 3_600_000L
    private val utc = ZoneId.of("UTC")
    private val quiet = Notifier.Quiet(Bedtime.Sleep(23 * 60, 7 * 60), utc)
    private val exported = at(10, 12)
    private val working = Helpers(apprenticeLevel = 8, assistantLevel = 12, cooldownSec = 2 * hour)

    private fun at(day: Int, hour: Int, minute: Int = 0): Long =
        LocalDateTime.of(2027, 1, day, hour, minute).atZone(utc).toInstant().toEpochMilli()

    private fun decide(
        village: Village,
        now: Long,
        notified: Set<String> = emptySet(),
        on: Set<AlertKind> = AlertKind.entries.toSet(),
        since: Long = 0,
        quiet: Notifier.Quiet? = null,
    ) = Alerts.decide(village, { it in on }, { since }, notified, now, quiet)

    private fun kinds(decision: Alerts.Decision) = decision.due.map { it.kind }

    private fun clockTower(vararg upgrades: com.cocwidget.game.Upgrade, cooldown: Long = 2 * hour, exportedAt: Long = exported) =
        villageOf(exportedAt, *upgrades, clockTowerCooldownSec = cooldown)

    @Test
    fun helpersComeOnceWhenTheirWorkDayEnds() {
        val village = villageOf(exported, helpers = working)
        assertTrue(decide(village, exported + 2 * hourMs - 1).due.isEmpty())
        val first = decide(village, exported + 2 * hourMs)
        assertEquals(listOf(AlertKind.HELPERS), kinds(first))
        assertTrue(decide(village, exported + 2 * hourMs + 60_000, first.notified).due.isEmpty())
    }

    // Ready when exported, or not unlocked: the player has just seen that in the game.
    @Test
    fun helpersAlreadyReadyOrNotUnlockedSayNothing() {
        assertTrue(Alerts.of(villageOf(exported, helpers = Helpers(8, 12, 0))).isEmpty())
        assertTrue(Alerts.of(villageOf(exported, helpers = Helpers(0, 0, hour))).isEmpty())
    }

    @Test
    fun theClockTowerComesWhileSomethingRunsInTheBuilderBase() {
        val village = clockTower(upgrade(9 * hour, Section.BUILDER_BASE))
        assertEquals(listOf(AlertKind.CLOCK_TOWER), kinds(decide(village, exported + 2 * hourMs)))
    }

    @Test
    fun theClockTowerStaysQuietWithNothingForItToSpeedUp() {
        val maxed = clockTower()
        assertTrue(decide(maxed, exported + 2 * hourMs).due.isEmpty())
        // Running at export, but done an hour before the tower is ready. A builder at home doesn't count.
        val done = clockTower(upgrade(hour, Section.BUILDER_BASE), upgrade(9 * hour))
        assertTrue(decide(done, exported + 2 * hourMs).due.isEmpty())
        assertEquals(1, decide(done, exported + 2 * hourMs).notified.size)
    }

    @Test
    fun theClockTowerDoesntWakeThePhoneForNothing() {
        assertTrue(Alerts.wakeTimes(clockTower(), { true }, null).isEmpty())
        val running = clockTower(upgrade(9 * hour, Section.BUILDER_BASE))
        assertTrue(exported + 2 * hourMs in Alerts.wakeTimes(running, { true }, null))
    }

    @Test
    fun everyExportsCooldownsAreRead() {
        val th19 = TestData.village(TestData.th19ExportJson())
        assertEquals(54_187L, th19.clockTowerCooldownSec)
        assertEquals(th19.exportedAtMillis + 54_187_000, th19.clockTowerReadyMillis())
        // Its Builder Base is maxed, so only the helpers and the import reminder are to come.
        val next = Alerts.wakeTimes(th19, { true }, null)
        assertTrue(th19.exportedAtMillis + 38_933_000 in next)
        assertEquals(2, next.size)
    }

    @Test
    fun theCooldownOutlivesTheCopiesOfAVillage() {
        val village = TestData.village()
        assertEquals(10_638L, village.clockTowerCooldownSec)
        assertEquals(10_638L, village.withUpgrades(emptyList()).clockTowerCooldownSec)
        assertEquals(10_638L, village.withNothingToStart(setOf(Section.LAB)).clockTowerCooldownSec)
    }

    @Test
    fun eachBoostEndsOnItsOwnAndSoupOnce() {
        val village = villageOf(
            exported,
            builderBoost = Boost(hour, BUILDER_POTION_MULTIPLIER),
            builderSnack = Boost(2 * hour, 2),
            labSnack = Boost(hour, STUDY_SOUP_MULTIPLIER),
        )
        assertEquals(
            listOf(Section.BUILDERS to false, Section.LAB to true),
            decide(village, exported + hourMs).due.map { it.section to it.snack },
        )
        val later = decide(village, exported + 2 * hourMs, decide(village, exported + hourMs).notified)
        assertEquals(listOf(Section.BUILDERS to true), later.due.map { it.section to it.snack })
    }

    @Test
    fun theImportReminderComesADayAfterTheFirstFinish() {
        val village = villageOf(exported, upgrade(hour), upgrade(100 * hour, name = "X-Bow"))
        val due = exported + hourMs + Alerts.IMPORT_AFTER_MS
        assertTrue(decide(village, due - 1).due.isEmpty())
        assertEquals(listOf(AlertKind.IMPORT), kinds(decide(village, due)))
        assertEquals(1, Alerts.finishedSinceImport(village, due))
    }

    // Days into the same long upgrades, the export is as right as when it was taken.
    @Test
    fun noImportReminderWhileNothingHasFinished() {
        val village = villageOf(exported, upgrade(300 * hour))
        assertTrue(decide(village, exported + 72 * hourMs).due.isEmpty())
        assertTrue(Alerts.of(villageOf(exported)).isEmpty())
    }

    @Test
    fun aMaxedSectionsLastFinishAsksForNothing() {
        val village = villageOf(exported, upgrade(hour, Section.LAB), nothingToStart = setOf(Section.LAB))
        assertTrue(Alerts.of(village).isEmpty())
    }

    @Test
    fun switchedOffSaysNothingThenOrLater() {
        val village = villageOf(exported, helpers = working)
        val off = decide(village, exported + 2 * hourMs, on = emptySet())
        assertTrue(off.due.isEmpty())
        assertTrue(decide(village, exported + 2 * hourMs + 60_000, off.notified).due.isEmpty())
        assertTrue(Alerts.wakeTimes(village, { false }, null).isEmpty())
    }

    // Nothing may have checked while it was off, so there is nothing remembered to go by.
    @Test
    fun switchingOnDoesntAnnounceWhatHasAlreadyHappened() {
        val village = villageOf(exported, helpers = working)
        assertTrue(decide(village, exported + 3 * hourMs, since = exported + 3 * hourMs).due.isEmpty())
    }

    @Test
    fun tooLateStaysQuietButIsRemembered() {
        val late = decide(villageOf(exported, helpers = working), exported + 5 * hourMs)
        assertTrue(late.due.isEmpty())
        assertEquals(1, late.notified.size)
    }

    @Test
    fun aNewImportTakesTheOldOnesDownAndStartsAgain() {
        val old = decide(villageOf(exported, helpers = working), exported + 2 * hourMs)
        val fresh = villageOf(exported + 2 * hourMs + 60_000, helpers = Helpers(8, 12, 23 * hour))
        val next = decide(fresh, exported + 2 * hourMs + 120_000, old.notified)
        assertEquals(setOf("helpers"), next.gone)
        assertTrue(next.notified.isEmpty())
        assertEquals(1, decide(fresh, fresh.exportedAtMillis + 23 * hourMs, next.notified).due.size)
    }

    @Test
    fun aBoostsSlotSurvivesBeingRemembered() {
        val soup = decide(villageOf(exported, labSnack = Boost(hour, STUDY_SOUP_MULTIPLIER)), exported + hourMs)
        val gone = decide(villageOf(exported + 2 * hourMs), exported + 2 * hourMs, soup.notified).gone
        assertEquals(setOf(soup.due.single().slot), gone)
    }

    // Quiet nights, 23:00 to 07:00 UTC, with the helpers ready at 02:00.
    private val night = villageOf(at(10, 22), helpers = Helpers(8, 12, 4 * hour))

    @Test
    fun theNightIsQuietAndItComesAtWakeUp() {
        val asleep = decide(night, at(11, 2, 1), quiet = quiet)
        assertTrue(asleep.due.isEmpty())
        assertTrue(asleep.notified.isEmpty())
        assertEquals(listOf(AlertKind.HELPERS), kinds(decide(night, at(11, 7), asleep.notified, quiet = quiet)))
        assertEquals(listOf(at(11, 7)), Alerts.wakeTimes(night, { true }, quiet))
    }

    // Ready at 02:00 with an upgrade running until 05:00. By wake-up there's nothing to speed up.
    @Test
    fun aClockTowerWaitingForMorningChecksAgain() {
        val village = clockTower(upgrade(7 * hour, Section.BUILDER_BASE), cooldown = 4 * hour, exportedAt = at(10, 22))
        assertTrue(AlertKind.CLOCK_TOWER !in kinds(decide(village, at(11, 7), quiet = quiet)))
        assertTrue(at(11, 7) !in Alerts.wakeTimes(village, { it == AlertKind.CLOCK_TOWER }, quiet))
        assertTrue(AlertKind.CLOCK_TOWER in kinds(decide(village, at(11, 2))))
    }
}
