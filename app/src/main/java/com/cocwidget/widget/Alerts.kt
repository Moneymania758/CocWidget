package com.cocwidget.widget

import com.cocwidget.R
import com.cocwidget.game.Boost
import com.cocwidget.game.Section
import com.cocwidget.game.Village

// What gets a notification besides a finished upgrade. [label] and [detail] are its Settings row.
enum class AlertKind(val key: String, val onByDefault: Boolean, val label: Int, val detail: Int) {
    HELPERS("helpers", true, R.string.alert_helpers, R.string.alert_helpers_detail),
    CLOCK_TOWER("clock_tower", true, R.string.alert_clock_tower, R.string.alert_clock_tower_detail),
    // The player started it and knows how long it lasts, so people opt in.
    BOOST_ENDED("boost_ended", false, R.string.alert_boost, R.string.alert_boost_detail),
    IMPORT("import", true, R.string.alert_import, R.string.alert_import_detail),
}

// [boost] is the one that ended, with the section it worked in.
class Alert(val kind: AlertKind, val atMillis: Long, val section: Section? = null, val snack: Boolean = false, val boost: Boost = Boost.NONE) {
    // Names its notification, so a later one like it on the same account takes its place.
    val slot: String = listOfNotNull(kind.key, section?.name, if (snack) "snack" else null).joinToString(":")
}

// Which alerts an export leads to, and which are due. An export knows one ready time each, so
// every alert comes at most once an import. Kept free of Android calls so unit tests can run it.
object Alerts {
    // How long after the first finish to ask for a new export. The finish has its own notification,
    // so this is only for when that didn't lead to an import.
    const val IMPORT_AFTER_MS = 24 * 60 * 60_000L

    fun of(village: Village): List<Alert> = buildList {
        val helpers = village.helpers
        if (helpers.cooldownSec > 0 && (helpers.apprenticeLevel > 0 || helpers.assistantLevel > 0)) {
            add(Alert(AlertKind.HELPERS, village.helpersReadyMillis()))
        }
        if (village.clockTowerCooldownSec > 0) add(Alert(AlertKind.CLOCK_TOWER, village.clockTowerReadyMillis()))
        for (section in Section.entries) {
            addBoost(village, section, village.boostFor(section), snack = false)
            // Study Soup is the lab's and the Pet House's, so it comes once, as the lab's.
            if (section != Section.PETS) addBoost(village, section, village.snackFor(section), snack = true)
        }
        importFinishes(village).minOrNull()?.let { add(Alert(AlertKind.IMPORT, it + IMPORT_AFTER_MS)) }
    }

    private fun MutableList<Alert>.addBoost(village: Village, section: Section, boost: Boost, snack: Boolean) {
        if (boost.seconds > 0) add(Alert(AlertKind.BOOST_ENDED, village.boostEndMillis(boost), section, snack, boost))
    }

    // Where nothing is left to start, a finish leaves nothing new to import.
    private fun importFinishes(village: Village): List<Long> =
        village.upgrades.filter { it.section !in village.nothingToStart }.map { village.endMillis(it) }

    // The upgrades an import reminder is about.
    fun finishedSinceImport(village: Village, now: Long): Int = importFinishes(village).count { it <= now }

    // The Builder Base upgrades a Clock Tower used now would speed up.
    fun builderBaseRunning(village: Village, now: Long): Int = village.busyIn(Section.BUILDER_BASE, now)

    // [notified] is what to remember as handled. [gone] are the slots of alerts from an earlier
    // export, whose notifications a new import makes out of date.
    class Decision(val due: List<Alert>, val notified: Set<String>, val gone: Set<String>)

    // What's switched off, or already past when switched on, counts as handled. While the player
    // sleeps nothing is announced or remembered, as with finishes.
    fun decide(
        village: Village,
        isOn: (AlertKind) -> Boolean,
        since: (AlertKind) -> Long,
        notified: Set<String>,
        now: Long,
        quiet: Notifier.Quiet? = null,
    ): Decision {
        val alerts = of(village).associateBy { key(village, it) }
        val kept = notified intersect alerts.keys
        val gone = (notified - alerts.keys).map { it.substringAfter(':') }.toSet()
        if (Notifier.asleep(now, quiet)) return Decision(emptyList(), kept, gone)
        val passed = alerts.filterValues { it.atMillis <= now }
        val due = passed.filter { (key, alert) ->
            key !in notified && isOn(alert.kind) && alert.atMillis > since(alert.kind) &&
                Notifier.onTime(alert.atMillis, now, quiet) && worthSaying(village, alert, now)
        }
        return Decision(due.values.sortedBy { it.atMillis }, kept + passed.keys, gone)
    }

    // A maxed Builder Base has nothing for the Clock Tower to speed up.
    private fun worthSaying(village: Village, alert: Alert, at: Long): Boolean =
        alert.kind != AlertKind.CLOCK_TOWER || builderBaseRunning(village, at) > 0

    // When the phone should wake for this village's alerts.
    fun wakeTimes(village: Village, isOn: (AlertKind) -> Boolean, quiet: Notifier.Quiet?): List<Long> =
        of(village).filter { isOn(it.kind) }
            .map { it to Notifier.postAt(it.atMillis, quiet) }
            .filter { (alert, at) -> worthSaying(village, alert, at) }
            .map { it.second }

    private fun key(village: Village, alert: Alert) = "${village.exportedAtMillis}:${alert.slot}"
}
