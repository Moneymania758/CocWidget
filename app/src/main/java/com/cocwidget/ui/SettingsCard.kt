package com.cocwidget.ui

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.res.ColorStateList
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.text.format.DateUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.Toast
import com.cocwidget.R
import com.cocwidget.VillageWidget
import com.cocwidget.WidgetEditActivity
import com.cocwidget.events.EventKind
import com.cocwidget.events.EventReminders
import com.cocwidget.store.Store
import com.cocwidget.widget.WidgetKind
import com.cocwidget.widget.AlertKind

// The Settings screen's cards. [nameDrafts] holds names typed but not saved, by account, so they
// outlive a rebuild. [redraw] rebuilds the screen after a change that alters it.
class SettingsCard(
    private val activity: Activity,
    private val ui: Ui,
    private val nameDrafts: MutableMap<String, String>,
    private val redraw: () -> Unit,
) {
    // How the app looks, whichever account is selected.
    fun look(): View = ui.card(0).apply { addView(themePicker()) }

    // Each big widget on the home screen, which opens its editor. Numbered when there's more than
    // one, as two can show the same account.
    fun widgets(): View = ui.card(0).apply {
        val placed = WidgetKind.entries.flatMap { kind -> kind.placed(activity).map { kind to it } }
        if (placed.isEmpty()) {
            addView(ui.text(activity.getString(R.string.widgets_none), 14f, ui.skin.dim).apply {
                setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14))
            })
            return@apply
        }
        for ((index, entry) in placed.withIndex()) {
            val (kind, id) = entry
            if (index > 0) addView(ui.divider())
            val ofKind = placed.filter { it.first == kind }
            val name = activity.getString(kind.label)
            val text = if (ofKind.size > 1) {
                activity.getString(R.string.widgets_kind_numbered, name, ofKind.indexOf(entry) + 1, widgetLine(kind, id))
            } else {
                activity.getString(R.string.widgets_kind, name, widgetLine(kind, id))
            }
            addView(LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = ui.dp(52)
                setPadding(ui.dp(16), 0, ui.dp(16), 0)
                addView(ui.text(text, 15f), ui.weighted())
                addView(ui.icon(R.drawable.ic_chevron, ui.skin.dim, 18))
                ui.pressable(this, 0f) {
                    activity.startActivity(Intent(activity, WidgetEditActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                }
            })
        }
    }

    // What sets one widget apart: its account where it has one, a big widget's layout, and its colours.
    private fun widgetLine(kind: WidgetKind, id: Int): String {
        val theme = activity.getString(Store.widgetTheme(activity, id).label)
        val account = { Store.widgetAccount(activity, id)?.let { Store.label(activity, it) } ?: activity.getString(R.string.widgets_no_account) }
        return when (kind) {
            WidgetKind.BIG -> activity.getString(R.string.widgets_row, account(), activity.getString(Store.widgetStyle(activity, id).label), theme)
            WidgetKind.SMALL -> activity.getString(R.string.widgets_pair, account(), theme)
            else -> theme
        }
    }

    // Quiet nights: finish notifications wait for the end of Bedtime's sleeping hours.
    fun quietNights(): View = ui.card(0).apply {
        if (!EventReminders.notificationsAllowed(activity)) addView(notificationsOffRow().apply { setPadding(ui.dp(16), ui.dp(14), ui.dp(16), 0) })
        val sleep = Store.sleep(activity)
        fun clock(minute: Int): String = android.text.format.DateFormat.getTimeFormat(activity).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }.format(java.util.Date(minute * 60_000L))
        addView(switchRow(
            activity.getString(R.string.quiet_nights),
            activity.getString(R.string.quiet_nights_explain, clock(sleep.bedMinute), clock(sleep.wakeMinute)),
            Store.quietNights(activity),
        ) { on ->
            Store.setQuietNights(activity, on)
            VillageWidget.requestRefresh(activity)
        })
    }

    // A switch for each notification besides finished upgrades.
    fun alerts(): View = ui.card(0).apply {
        for ((index, kind) in AlertKind.entries.withIndex()) {
            if (index > 0) addView(ui.divider())
            addView(switchRow(activity.getString(kind.label), activity.getString(kind.detail), Store.alertOn(activity, kind)) { on ->
                Store.setAlertOn(activity, kind, on, System.currentTimeMillis())
                VillageWidget.requestRefresh(activity)
            })
        }
    }

    // A switch for each game event, with when its next reminder is due.
    fun eventReminders(): View = ui.card(0).apply {
        addView(ui.heading(activity.getString(R.string.event_reminders_title), 16f, ui.skin.accent).apply {
            setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(4))
        })
        addView(ui.text(activity.getString(R.string.event_reminders_explain), 13f, ui.skin.dim).apply {
            setPadding(ui.dp(16), 0, ui.dp(16), ui.dp(10))
        })
        if (!EventReminders.notificationsAllowed(activity)) addView(notificationsOffRow())
        val now = System.currentTimeMillis()
        for (kind in EventKind.entries) {
            addView(ui.divider())
            addView(switchRow(activity.getString(kind.label), nextReminder(kind, now), Store.eventReminderOn(activity, kind)) { on ->
                Store.setEventReminderOn(activity, kind, on, System.currentTimeMillis())
                VillageWidget.requestRefresh(activity)
            })
        }
    }

    // Without this, the switches look on and nothing ever arrives. The screen is rebuilt on return,
    // so this goes once they're allowed.
    private fun notificationsOffRow() = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(ui.dp(16), 0, ui.dp(16), ui.dp(14))
        addView(ui.text(activity.getString(R.string.event_notifications_off), 13f, ui.skin.accent))
        addView(ui.button(activity.getString(R.string.event_notifications_open), null, primary = false) {
            activity.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName),
            )
        }, ui.matchWidth(8))
    }

    private fun nextReminder(kind: EventKind, now: Long): String {
        val next = EventReminders.nextFor(activity, kind, now) ?: return activity.getString(R.string.event_no_date)
        val flags = DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_ALL
        return activity.getString(R.string.event_next, DateUtils.formatDateTime(activity, next, flags))
    }

    // The selected account's name and removal. Hidden until there's an account.
    fun account(): View? {
        val tag = Store.selected(activity) ?: return null
        return ui.card(0).apply {
            addView(ui.heading(Store.label(activity, tag), 16f, ui.skin.accent).apply {
                setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(4))
            })
            addView(nameRow(tag))
            addView(ui.divider())
            addView(removeRow(tag))
        }
    }

    private fun themePicker() = ui.row().apply {
        addView(ui.text(activity.getString(R.string.theme_label), 15f))
        addView(LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            // System is stored as its own choice, so it stays picked when the phone switches mode.
            val stored = Store.skin(activity).let { if (it == Skin.SYSTEM) it else Skin.of(it).key }
            val systemSwatch = intArrayOf(Skin.LIGHT.bg, Skin.CLEAN.bg, Skin.CLEAN.accent)
            val choices = listOf(Triple(Skin.SYSTEM, R.string.skin_system, systemSwatch)) +
                Skin.ALL.map { Triple(it.key, it.label, it.swatch) }
            for ((index, choice) in choices.withIndex()) {
                val (key, label, swatch) = choice
                val chosen = key == stored
                addView(LinearLayout(activity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    minimumHeight = ui.dp(64)
                    background = ui.rounded(ui.skin.chip, 10f, if (chosen) ui.skin.accent else ui.skin.divider, if (chosen) 2f else 1f)
                    setPadding(ui.dp(4), ui.dp(8), ui.dp(4), ui.dp(8))
                    isSelected = chosen
                    addView(LinearLayout(activity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        background = ui.rounded(0, 5f)
                        outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
                        clipToOutline = true
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                        for (colour in swatch) {
                            addView(View(activity).apply { setBackgroundColor(colour) }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
                        }
                    }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(18)))
                    addView(ui.text(activity.getString(label), 12f).apply {
                        gravity = Gravity.CENTER
                        maxLines = 1
                    }, ui.matchWidth(6))
                    ui.pressable(this, 10f) {
                        Store.setSkin(activity, key)
                        redraw()
                    }
                }, ui.weighted(if (index == 0) 0 else 6))
            }
        }, ui.matchWidth(10))
    }

    private fun switchRow(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(ui.dp(16), ui.dp(14), ui.dp(12), ui.dp(14))
        addView(LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            addView(ui.text(title, 15f))
            addView(ui.text(detail, 13f, ui.skin.dim), ui.matchWidth(3))
        }, ui.weighted())
        addView(Switch(activity).apply {
            contentDescription = title
            isChecked = checked
            val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
            thumbTintList = ColorStateList(states, intArrayOf(ui.skin.accent, ui.skin.dim))
            trackTintList = ColorStateList(states, intArrayOf(ui.skin.accent, ui.skin.divider))
            setOnCheckedChangeListener { _, on -> onChange(on) }
        }, ui.wrap().apply { marginStart = ui.dp(12) })
    }

    private fun nameRow(tag: String) = ui.row().apply {
        addView(ui.text(activity.getString(R.string.name_title), 15f))
        val name = EditText(activity).apply {
            setText(nameDrafts[tag] ?: Store.displayName(activity, tag))
            hint = activity.getString(R.string.name_hint)
            setTextColor(ui.skin.text)
            setHintTextColor(ui.skin.dim)
            backgroundTintList = ColorStateList.valueOf(ui.skin.dim)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PERSON_NAME
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(text: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(text: Editable?) {
                    nameDrafts[tag] = text.toString()
                }
            })
        }
        addView(LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(name, ui.weighted())
            addView(ui.button(activity.getString(R.string.save_name), null, primary = false) {
                Store.setDisplayName(activity, tag, name.text.toString().trim())
                nameDrafts.remove(tag)
                VillageWidget.requestRefresh(activity)
                Toast.makeText(activity, R.string.name_saved, Toast.LENGTH_SHORT).show()
                redraw()
            }, ui.wrap().apply { marginStart = ui.dp(10) })
        }, ui.matchWidth(4))
    }

    // Asks first: the export is gone until it's synced again.
    private fun removeRow(tag: String) = ui.row().apply {
        minimumHeight = ui.dp(52)
        gravity = Gravity.CENTER_VERTICAL
        addView(ui.text(activity.getString(R.string.account_remove), 15f))
        ui.pressable(this, 0f) {
            AlertDialog.Builder(activity, ui.skin.dialogTheme)
                .setTitle(activity.getString(R.string.account_remove_title, Store.label(activity, tag)))
                .setMessage(R.string.account_remove_message)
                .setPositiveButton(R.string.account_remove_confirm) { _, _ ->
                    Store.removeAccount(activity, tag)
                    nameDrafts.remove(tag)
                    VillageWidget.requestRefresh(activity)
                    redraw()
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }
    }
}
