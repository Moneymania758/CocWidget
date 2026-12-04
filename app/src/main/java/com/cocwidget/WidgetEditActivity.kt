package com.cocwidget

import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.Toast
import com.cocwidget.events.EventDates
import com.cocwidget.store.Store
import com.cocwidget.ui.Screen
import com.cocwidget.widget.Slot
import com.cocwidget.widget.WidgetBar
import com.cocwidget.widget.WidgetKind
import com.cocwidget.widget.WidgetLayout
import com.cocwidget.widget.WidgetPart
import com.cocwidget.widget.WidgetPartsConfig
import com.cocwidget.widget.WidgetRenderer
import com.cocwidget.widget.WidgetStyle
import com.cocwidget.widget.WidgetTheme

// One widget's look, changed in the app, with the widget drawn at the top as it looks now. A big
// widget has its layout, bars, colours and where each of its parts sits. The other kinds have
// their colours and which of their parts are on. Every change is saved straight away and the
// widget on the home screen redrawn, so there's nothing to lose by backing out.
class WidgetEditActivity : Screen() {
    private val widgetId get() = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
    private var kind = WidgetKind.BIG
    private val config get() = WidgetPartsConfig.of(this, kind)

    override fun build() {
        content.addView(backHeader(R.string.widget_edit_title))
        kind = WidgetKind.ofWidget(this, widgetId) ?: run {
            addNote(getString(R.string.widget_edit_gone), 15f)
            return
        }
        content.addView(preview(), ui.matchWidth(12))
        if (kind == WidgetKind.BIG) bigChoices()
        addSection(R.string.widget_edit_colours)
        content.addView(choices(WidgetTheme.entries.map { getString(it.label) }, Store.widgetTheme(this, widgetId).ordinal) {
            Store.setWidgetTheme(this, widgetId, WidgetTheme.entries[it])
            changed()
        }, ui.matchWidth(8))

        addSection(R.string.widget_edit_parts)
        content.addView(partsCard(Store.widgetLayout(this, widgetId, kind)), ui.matchWidth(8))
        addNote(getString(if (kind == WidgetKind.BIG) R.string.widget_edit_parts_note else R.string.widget_edit_parts_note_plain))
        if (kind == WidgetKind.SMALL) addNote(getString(R.string.widget_edit_small_note))

        if (kind == WidgetKind.BIG) {
            content.addView(ui.button(getString(R.string.widget_edit_classic), null, primary = false) {
                Store.setWidgetStyle(this, widgetId, WidgetStyle.SECTIONS)
                Store.setWidgetTheme(this, widgetId, WidgetTheme.CLASSIC)
                Store.setWidgetBar(this, widgetId, WidgetBar.THICK)
                changed()
            }, ui.matchWidth(22))
            addNote(getString(R.string.widget_edit_classic_detail))
        }
        if (kind == WidgetKind.EVENTS) {
            content.addView(ui.button(getString(R.string.widget_edit_events), null, primary = false) {
                startActivity(Intent(this, EventsWidgetConfigActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    .putExtra(EventsWidgetConfigActivity.EXTRA_EVENTS_ONLY, true))
            }, ui.matchWidth(22))
        }
        content.addView(ui.button(getString(R.string.widget_edit_reset), null, primary = false) {
            Store.setWidgetLayout(this, widgetId, WidgetLayout.defaults(config))
            changed()
        }, ui.matchWidth(12))
        if (kind.placed(this).size > 1) {
            content.addView(ui.button(getString(R.string.widget_edit_all), null, primary = false) {
                copyToEveryWidget()
                Toast.makeText(this, R.string.widget_edit_all_done, Toast.LENGTH_SHORT).show()
            }, ui.matchWidth(12))
        }
    }

    // A big widget's layout and bars.
    private fun bigChoices() {
        val style = Store.widgetStyle(this, widgetId)
        addSection(R.string.widget_edit_layout)
        content.addView(choices(WidgetStyle.entries.map { getString(it.label) }, style.ordinal) {
            Store.setWidgetStyle(this, widgetId, WidgetStyle.entries[it])
            changed()
        }, ui.matchWidth(8))
        addSection(R.string.widget_bar_title)
        if (style == WidgetStyle.TIMELINE) {
            addNote(getString(R.string.widget_edit_bars_timeline))
        } else {
            content.addView(choices(WidgetBar.entries.map { getString(it.label) }, Store.widgetBar(this, widgetId).ordinal) {
                Store.setWidgetBar(this, widgetId, WidgetBar.entries[it])
                changed()
            }, ui.matchWidth(8))
        }
    }

    // The widget as the launcher would draw it, a phone's width. A big widget is about two thirds
    // of a phone's height, and the small one at its wide size. A list is drawn as plain rows, as one
    // drawn in the app stays empty. It's a picture only: its taps are kept from reaching its
    // buttons, and a scroll still moves the screen.
    private fun preview(): View {
        val tag = Store.widgetAccount(this, widgetId)
        val village = tag?.let { Store.village(this, it) }
        val now = System.currentTimeMillis()
        val heightDp = when (kind) {
            WidgetKind.BIG -> PREVIEW_HEIGHT_DP
            WidgetKind.SMALL -> SMALL_PREVIEW_HEIGHT_DP
            else -> LIST_PREVIEW_HEIGHT_DP
        }
        val views = when (kind) {
            WidgetKind.BIG -> {
                val perPage = village?.let { v ->
                    WidgetRenderer.pageSizes(v, now, Store.widgetLayout(this, widgetId)).lastOrNull { it.first <= heightDp }?.second
                } ?: 1
                WidgetRenderer.build(this, widgetId, tag, village, now, perPage, inline = true)
            }
            WidgetKind.SMALL -> WidgetRenderer.buildNext(this, widgetId, tag, village, now, WidgetRenderer.NextSize.UP_NEXT)
            WidgetKind.EVENTS -> WidgetRenderer.buildEvents(this, widgetId, now, EventDates.current(this))
            WidgetKind.ACCOUNTS -> WidgetRenderer.buildAccounts(this, widgetId, now, inline = true)
        }
        val widget = views.apply(this, FrameLayout(this))
        widget.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        return object : FrameLayout(this) {
            override fun onInterceptTouchEvent(event: MotionEvent): Boolean = true
        }.apply {
            contentDescription = getString(R.string.widget_edit_preview)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            addView(widget, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(heightDp)))
        }
    }

    // A row of equal buttons, the picked one outlined.
    private fun choices(labels: List<String>, picked: Int, onPick: (Int) -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        for ((index, label) in labels.withIndex()) {
            val chosen = index == picked
            addView(ui.text(label, 13f, if (chosen) ui.skin.text else ui.skin.dim, bold = chosen).apply {
                gravity = Gravity.CENTER
                maxLines = 2
                // At the largest font a long word shrinks to fit rather than split.
                setAutoSizeTextTypeUniformWithConfiguration(9, 13, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
                minimumHeight = ui.dp(48)
                setPadding(ui.dp(4), ui.dp(8), ui.dp(4), ui.dp(8))
                background = ui.rounded(ui.skin.chip, 10f, if (chosen) ui.skin.accent else ui.skin.divider, if (chosen) 2f else 1f)
                isSelected = chosen
                ui.pressable(this, 10f) { if (!chosen) onPick(index) }
            }, ui.weighted(if (index == 0) 0 else 6))
        }
    }

    // Each slot's parts in order, on or off, each with its switch, where it goes and arrows to
    // move it within its slot.
    private fun partsCard(layout: WidgetLayout) = ui.card(0).apply {
        var first = true
        for (slot in Slot.entries) {
            val placements = layout.inSlot(slot)
            if (placements.isEmpty()) continue
            if (!first) addView(ui.divider())
            first = false
            addView(ui.text(getString(slot.label), 12f, ui.skin.dim, bold = true).apply {
                isAllCaps = true
                letterSpacing = 0.06f
                setPadding(ui.dp(16), ui.dp(14), ui.dp(16), 0)
            })
            // A fixed part's place can't change, so it has no arrows.
            for ((index, placement) in placements.withIndex()) {
                addView(partRow(layout, placement.part, placement.on, index, if (slot.onOffOnly) 1 else placements.size))
            }
        }
    }

    private fun partRow(layout: WidgetLayout, part: WidgetPart, on: Boolean, index: Int, count: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(ui.dp(16), ui.dp(10), ui.dp(8), ui.dp(10))
        val name = getString(part.label)
        val spec = config.spec(part)
        addView(LinearLayout(this@WidgetEditActivity).apply {
            orientation = LinearLayout.VERTICAL
            addView(ui.text(name, 15f, if (on) ui.skin.text else ui.skin.dim))
            addView(ui.text(getString(part.detail), 13f, ui.skin.dim), ui.matchWidth(2))
            if (spec.slots.size > 1) {
                addView(ui.chip(getString(layout.slotOf(part).label) + "  ▾").apply {
                    contentDescription = getString(R.string.widget_edit_where, name)
                    ui.pressable(this, 8f) { pickSlot(layout, part, spec.slots) }
                }, ui.wrap(6))
            }
        }, ui.weighted())
        if (count > 1) {
            addView(arrow(R.drawable.ic_page_up, getString(R.string.widget_edit_move_up, name), index > 0) {
                save(layout.shifted(config, part, -1))
            })
            addView(arrow(R.drawable.ic_page_down, getString(R.string.widget_edit_move_down, name), index < count - 1) {
                save(layout.shifted(config, part, 1))
            })
        }
        addView(Switch(this@WidgetEditActivity).apply {
            contentDescription = name
            isChecked = on
            // The last way into the app can't go.
            isEnabled = !on || layout.canSwitchOff(config, part)
            // Its tints have no look for disabled, so it's faded to show it won't move.
            alpha = if (isEnabled) 1f else LOCKED_ALPHA
            val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
            thumbTintList = ColorStateList(states, intArrayOf(ui.skin.accent, ui.skin.dim))
            trackTintList = ColorStateList(states, intArrayOf(ui.skin.accent, ui.skin.divider))
            setOnCheckedChangeListener { _, checked -> save(layout.switched(config, part, checked)) }
        }, ui.wrap().apply { marginStart = ui.dp(6) })
    }

    private fun arrow(icon: Int, description: String, enabled: Boolean, onClick: () -> Unit) = FrameLayout(this).apply {
        contentDescription = description
        isEnabled = enabled
        alpha = if (enabled) 1f else 0.3f
        addView(ui.icon(icon, ui.skin.text, 20), FrameLayout.LayoutParams(ui.dp(20), ui.dp(20), Gravity.CENTER))
        if (enabled) ui.pressable(this, 20f, onClick)
        layoutParams = LinearLayout.LayoutParams(ui.dp(40), ui.dp(40))
    }

    private fun pickSlot(layout: WidgetLayout, part: WidgetPart, slots: Set<Slot>) {
        val choices = Slot.entries.filter { it in slots }
        AlertDialog.Builder(this, ui.skin.dialogTheme)
            .setTitle(getString(R.string.widget_edit_where, getString(part.label)))
            .setSingleChoiceItems(choices.map { getString(it.label) }.toTypedArray(), choices.indexOf(layout.slotOf(part))) { dialog, which ->
                dialog.dismiss()
                if (choices[which] != layout.slotOf(part)) save(layout.movedTo(config, part, choices[which]))
            }
            .show()
    }

    private fun save(layout: WidgetLayout) {
        Store.setWidgetLayout(this, widgetId, layout)
        changed()
    }

    // The widget on the home screen and the screen here both show the change.
    private fun changed() {
        VillageWidget.requestRefresh(this)
        show()
    }

    // Colours and parts go to every other widget of this kind, and a big widget's layout and bars
    // too. Each keeps its own account, and an Events widget its own events.
    private fun copyToEveryWidget() {
        val theme = Store.widgetTheme(this, widgetId)
        val layout = Store.widgetLayout(this, widgetId, kind)
        for (other in kind.placed(this)) {
            if (other == widgetId) continue
            Store.setWidgetTheme(this, other, theme)
            Store.setWidgetLayout(this, other, layout)
            if (kind != WidgetKind.BIG) continue
            Store.setWidgetStyle(this, other, Store.widgetStyle(this, widgetId))
            Store.setWidgetBar(this, other, Store.widgetBar(this, widgetId))
        }
        VillageWidget.requestRefresh(this)
    }

    companion object {
        private const val PREVIEW_HEIGHT_DP = 420
        private const val SMALL_PREVIEW_HEIGHT_DP = 200
        private const val LIST_PREVIEW_HEIGHT_DP = 300
        private const val LOCKED_ALPHA = 0.4f
    }
}
