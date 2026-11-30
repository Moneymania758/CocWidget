package com.cocwidget.widget

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.cocwidget.MainActivity
import com.cocwidget.R
import com.cocwidget.events.EventSchedule
import com.cocwidget.game.Section
import com.cocwidget.game.Upgrade
import com.cocwidget.game.Village
import com.cocwidget.plan.Bedtime
import com.cocwidget.store.Store
import com.cocwidget.ui.UpNextLabels
import java.time.ZoneId

object Notifier {
    private const val CHANNEL_FINISHED = "finished"
    private const val CHANNEL_EVENTS = "events"
    private const val CHANNEL_ALERTS = "alerts"
    private const val CLASH_PACKAGE = "com.supercell.clashofclans"
    // Anything that finished longer ago than this (phone off, app just installed) stays quiet.
    private const val MAX_LATENESS_MS = 2 * 60 * 60_000L

    // Posts one notification for each upgrade that has finished since the last check. [account]
    // names the village when there's more than one, so people know which one to log into. With
    // quiet nights on, what finishes while the player sleeps waits for wake-up, as one notification.
    fun notifyFinished(context: Context, tag: String, village: Village, now: Long, account: String?) {
        val decision = decide(village, Store.notifiedUpgrades(context, tag), now, quiet(context))
        if (decision.toNotify.isNotEmpty()) {
            val manager = context.getSystemService(NotificationManager::class.java)
            createChannel(context, manager)
            val overnight = decision.overnight.takeIf { it.size > 1 }.orEmpty()
            if (overnight.isNotEmpty()) manager.notify("$tag:overnight".hashCode(), buildOvernight(context, overnight.map { it.second }, village, account))
            for ((key, upgrade) in decision.toNotify) {
                if (overnight.any { it.first == key }) continue
                manager.notify("$tag:$key".hashCode(), build(context, upgrade, village, account))
            }
        }
        Store.setNotifiedUpgrades(context, tag, decision.notified)
    }

    // Helpers and the Clock Tower ready, boosts over and the import reminder. [village] is the whole
    // export, as clearing a finished upgrade from the widget doesn't make the export any newer.
    // Two refreshes at once can't post the same one, hence the lock.
    @Synchronized
    fun notifyAlerts(context: Context, tag: String, village: Village, now: Long, account: String?) {
        val notified = Store.notifiedAlerts(context, tag)
        val decision = Alerts.decide(village, { Store.alertOn(context, it) }, { Store.alertSince(context, it) }, notified, now, quiet(context))
        val manager = context.getSystemService(NotificationManager::class.java)
        for (slot in decision.gone) manager.cancel(alertId(tag, slot))
        if (decision.due.isNotEmpty()) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ALERTS, context.getString(R.string.channel_alerts), NotificationManager.IMPORTANCE_DEFAULT),
            )
            for (alert in decision.due) manager.notify(alertId(tag, alert.slot), buildAlert(context, alert, village, now, account))
        }
        if (decision.notified != notified) Store.setNotifiedAlerts(context, tag, decision.notified)
    }

    private fun alertId(tag: String, slot: String) = "$tag:alert:$slot".hashCode()

    // The player's sleeping hours, while quiet nights are on.
    class Quiet(val sleep: Bedtime.Sleep, val zone: ZoneId)

    fun quiet(context: Context): Quiet? = if (Store.quietNights(context)) Quiet(Store.sleep(context), ZoneId.systemDefault()) else null

    // [overnight] is the part of [toNotify] that finished while the player slept.
    class Decision(val toNotify: List<Pair<String, Upgrade>>, val notified: Set<String>, val overnight: List<Pair<String, Upgrade>> = emptyList())

    // Which upgrades to announce now, and the keys to remember as already handled. While the
    // player sleeps nothing is announced or remembered, so it all comes at wake-up. Then what
    // finished in the night counts as on time for as long as anything else does after it ends.
    fun decide(village: Village, notified: Set<String>, now: Long, quiet: Quiet? = null): Decision {
        val current = village.upgrades.associateBy { key(village, it) }
        // Only keys still in the export are kept, so the set doesn't grow forever.
        val kept = notified intersect current.keys
        if (asleep(now, quiet)) return Decision(emptyList(), kept)
        val finished = current.filterValues { village.endMillis(it) <= now }
        val toNotify = finished.filter { (key, upgrade) -> key !in notified && onTime(village.endMillis(upgrade), now, quiet) }.toList()
        return Decision(toNotify, kept + finished.keys, toNotify.filter { overnight(village.endMillis(it.second), now, quiet) })
    }

    internal fun asleep(now: Long, quiet: Quiet?): Boolean = quiet != null && Bedtime.asleep(now, quiet.sleep, quiet.zone)

    // Whether it's still worth announcing [end], which has passed.
    internal fun onTime(end: Long, now: Long, quiet: Quiet?): Boolean = now - end <= MAX_LATENESS_MS || overnight(end, now, quiet)

    // Whether [end] fell in the night that has just finished.
    private fun overnight(end: Long, now: Long, quiet: Quiet?): Boolean {
        if (quiet == null || !Bedtime.asleep(end, quiet.sleep, quiet.zone)) return false
        val wake = Bedtime.nextWake(end, quiet.sleep, quiet.zone)
        return wake <= now && now - wake <= MAX_LATENESS_MS
    }

    // When to wake the phone for [end]'s notification: then, or at wake-up if that's in the night.
    fun postAt(end: Long, quiet: Quiet?): Long =
        if (quiet == null) end else Bedtime.startAt(end, quiet.sleep, quiet.zone)

    // "3 upgrades finished overnight", naming them, soonest first.
    private fun buildOvernight(context: Context, upgrades: List<Upgrade>, village: Village, account: String?): Notification {
        val sorted = upgrades.sortedBy { village.endMillis(it) }
        val title = context.resources.getQuantityString(R.plurals.notify_overnight_title, sorted.size, sorted.size)
        val names = sorted.joinToString(", ") { if (it.supercharge > 0) "${it.name} ⚡${it.supercharge}" else "${it.name} → ${it.toLevel}" }
        val text = withAccount(context, village, account, names)
        return Notification.Builder(context, CHANNEL_FINISHED)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setWhen(village.endMillis(sorted.last()))
            .setShowWhen(true)
            .setContentIntent(openGame(context))
            .setAutoCancel(true)
            .build()
    }

    private fun build(context: Context, upgrade: Upgrade, village: Village, account: String?): Notification {
        val title = if (upgrade.supercharge > 0) {
            context.getString(R.string.notify_supercharge_finished_title, upgrade.name, upgrade.supercharge)
        } else {
            context.getString(R.string.notify_finished_title, upgrade.name, upgrade.toLevel)
        }
        // The last one a section had to do says so, rather than that its slot is free.
        val last = !upgrade.extra && upgrade.section in village.nothingToStart
        val freed = context.getString(
            when {
                upgrade.section == Section.BUILDER_BASE -> R.string.notify_builder_base
                last && upgrade.section == Section.BUILDERS -> R.string.notify_last_builder
                last && upgrade.section == Section.LAB -> R.string.notify_last_lab
                last && upgrade.section == Section.PETS -> R.string.notify_last_pets
                upgrade.extra -> R.string.notify_goblin_free
                upgrade.section == Section.BUILDERS -> R.string.notify_builder_free
                upgrade.section == Section.LAB -> R.string.notify_lab_free
                else -> R.string.notify_pet_house_free
            },
        )
        val text = withAccount(context, village, account, freed)
        return Notification.Builder(context, CHANNEL_FINISHED)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setWhen(village.endMillis(upgrade))
            .setShowWhen(true)
            .setContentIntent(openGame(context))
            .setAutoCancel(true)
            .build()
    }

    // In the main text, as sub-text is small and easy to miss. The Town Hall is 0 if the export
    // didn't list one.
    private fun withAccount(context: Context, village: Village, account: String?, text: String): String = when {
        account == null -> text
        village.townHall > 0 -> context.getString(R.string.notify_account, account, village.townHall, text)
        else -> context.getString(R.string.notify_account_no_town_hall, account, text)
    }

    private fun buildAlert(context: Context, alert: Alert, village: Village, now: Long, account: String?): Notification {
        val (title, text) = alertText(context, alert, village, now)
        val full = withAccount(context, village, account, text)
        return Notification.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(full)
            .setStyle(Notification.BigTextStyle().bigText(full))
            .setWhen(alert.atMillis)
            .setShowWhen(true)
            .setContentIntent(openGame(context))
            .setAutoCancel(true)
            .build()
    }

    private fun alertText(context: Context, alert: Alert, village: Village, now: Long): Pair<String, String> = when (alert.kind) {
        AlertKind.HELPERS -> context.getString(R.string.helpers_ready) to context.getString(
            when {
                village.helpers.assistantLevel == 0 -> R.string.notify_apprentice_ready
                village.helpers.apprenticeLevel == 0 -> R.string.notify_assistant_ready
                else -> R.string.notify_helpers_ready
            },
        )
        AlertKind.CLOCK_TOWER -> {
            val running = Alerts.builderBaseRunning(village, now)
            context.getString(R.string.notify_clock_tower_title) to context.resources.getQuantityString(R.plurals.notify_clock_tower, running, running)
        }
        AlertKind.BOOST_ENDED -> {
            val section = requireNotNull(alert.section)
            context.getString(R.string.notify_boost_title, UpNextLabels.boost(context, section, alert.snack, alert.boost.multiplier)) to context.getString(
                when {
                    section == Section.BUILDERS -> R.string.notify_boost_builders
                    section == Section.LAB && alert.snack -> R.string.notify_boost_lab_and_pets
                    section == Section.LAB -> R.string.notify_boost_lab
                    section == Section.PETS -> R.string.notify_boost_pets
                    else -> R.string.notify_boost_builder_base
                },
            )
        }
        AlertKind.IMPORT -> {
            val finished = Alerts.finishedSinceImport(village, now)
            context.getString(R.string.notify_import_title) to context.resources.getQuantityString(R.plurals.notify_import, finished, finished)
        }
    }

    // A game event. The words are the app's own, never from the downloaded dates.
    fun notifyEvent(context: Context, reminder: EventSchedule.Reminder) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_EVENTS, context.getString(R.string.channel_events), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val text = context.getString(reminder.text)
        val notification = Notification.Builder(context, CHANNEL_EVENTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(reminder.title))
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setWhen(reminder.at)
            .setShowWhen(true)
            .setContentIntent(openGame(context))
            .setAutoCancel(true)
            .build()
        manager.notify("event:${reminder.id}".hashCode(), notification)
    }

    private fun openGame(context: Context): PendingIntent {
        val open = context.packageManager.getLaunchIntentForPackage(CLASH_PACKAGE)
            ?: Intent(context, MainActivity::class.java)
        return PendingIntent.getActivity(context, 2, open, PendingIntent.FLAG_IMMUTABLE)
    }

    private fun createChannel(context: Context, manager: NotificationManager) {
        val channel = NotificationChannel(
            CHANNEL_FINISHED,
            context.getString(R.string.channel_finished),
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        manager.createNotificationChannel(channel)
    }

    // workSec tells apart two copies of the same building at the same level.
    private fun key(village: Village, upgrade: Upgrade) =
        "${village.exportedAtMillis}:${upgrade.section}:${upgrade.name}:${upgrade.toLevel}:${upgrade.extra}:${upgrade.workSec}"
}
