package com.cocwidget.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import com.cocwidget.AccountsWidget
import com.cocwidget.EventsWidget
import com.cocwidget.NextWidget
import com.cocwidget.R
import com.cocwidget.VillageWidget
import org.json.JSONArray
import org.json.JSONObject

// The kinds of widget the app has, each with its own parts in assets/widget_parts.json. [label]
// names the kind in Settings.
enum class WidgetKind(val key: String, val label: Int, val provider: Class<out AppWidgetProvider>) {
    BIG("big", R.string.widget_kind_big, VillageWidget::class.java),
    SMALL("small", R.string.next_widget_label, NextWidget::class.java),
    EVENTS("events", R.string.events_widget_label, EventsWidget::class.java),
    ACCOUNTS("accounts", R.string.accounts_widget_label, AccountsWidget::class.java);

    // This kind's widgets on the home screen, in the order the launcher gives.
    fun placed(context: Context): List<Int> =
        AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, provider)).toList()

    companion object {
        fun of(key: String?): WidgetKind? = entries.firstOrNull { it.key == key }

        // The kind of the widget [widgetId], or null when it isn't on the home screen.
        fun ofWidget(context: Context, widgetId: Int): WidgetKind? = entries.firstOrNull { widgetId in it.placed(context) }
    }
}

// Where a part of a widget can sit. Header and footer are lines, so their parts sit side by
// side: [gapDp] before each part in the header, after each in the footer. Top and bottom are
// full-width strips above and below the upgrades, [gapDp] above each. Row is a detail on every
// upgrade row, which can only be on or off. Fixed is a part of a smaller widget that has one
// place, so it too can only be on or off.
enum class Slot(val key: String, val gapDp: Int, val label: Int) {
    HEADER("header", 6, R.string.widget_slot_header),
    TOP("top", 6, R.string.widget_slot_top),
    BOTTOM("bottom", 4, R.string.widget_slot_bottom),
    FOOTER("footer", 8, R.string.widget_slot_footer),
    ROW("row", 0, R.string.widget_slot_row),
    FIXED("fixed", 0, R.string.widget_slot_fixed);

    // A part here has no layout of its own and nowhere else to go.
    val onOffOnly: Boolean get() = this == ROW || this == FIXED

    companion object {
        fun of(key: String?): Slot? = entries.firstOrNull { it.key == key }
    }
}

// The parts of each kind of widget the code can draw. Which slots each may go in, where it starts
// and whether it starts on are in assets/widget_parts.json, so a new part's defaults are decided
// there. [layout] is its own layout and [root] the id of that layout's outer view, which takes the
// slot's gap. A row or fixed part has neither: it is drawn in place. [heightDp] is how tall it is
// as a top or bottom strip, without the strip's gap, for a Pages widget's sums. [fills] takes
// whatever width its line leaves, so it gets no gap. [label] and [detail] name it in the widget
// editor. [key] is unique within its [kind].
// Adding a part: an entry here and in widget_parts.json, its layout if it moves, its two strings,
// and what it draws in WidgetRenderer (drawPart for the big widget).
enum class WidgetPart(
    val key: String,
    val layout: Int?,
    val root: Int?,
    val label: Int,
    val detail: Int,
    val heightDp: Float = 0f,
    val fills: Boolean = false,
    val kind: WidgetKind = WidgetKind.BIG,
) {
    IMPORT("import", R.layout.wpart_import, R.id.sync, R.string.widget_part_import, R.string.widget_part_import_detail),
    OPEN("open", R.layout.wpart_open, R.id.open, R.string.widget_part_open, R.string.widget_part_open_detail),
    IDLE_CHIPS("idle_chips", R.layout.wpart_idle_chips, R.id.chips, R.string.widget_part_idle_chips, R.string.widget_part_idle_chips_detail, heightDp = 21f),
    VIEWS("views", R.layout.wpart_views, R.id.views, R.string.widget_part_views, R.string.widget_part_views_detail, heightDp = 21f),
    BOOSTS("boosts", R.layout.wpart_boosts, R.id.boosts, R.string.widget_part_boosts, R.string.widget_part_boosts_detail, heightDp = 20f),
    HELPERS("helpers", R.layout.wpart_helpers, R.id.helpers, R.string.widget_part_helpers, R.string.widget_part_helpers_detail, heightDp = 15f),
    ALL_UPGRADES("all_upgrades", R.layout.wpart_all_upgrades, R.id.all_upgrades, R.string.widget_part_all_upgrades, R.string.widget_part_all_upgrades_detail),
    CLEAR_DONE("clear_done", R.layout.wpart_clear_done, R.id.clear, R.string.widget_part_clear_done, R.string.widget_part_clear_done_detail),
    EXPORT_LINE("export_line", R.layout.wpart_export_line, R.id.footer, R.string.widget_part_export_line, R.string.widget_part_export_line_detail, fills = true),
    FINISH_TIME("finish_time", null, null, R.string.widget_part_finish_time, R.string.widget_part_finish_time_detail),

    NEXT_IDLE_CHIPS("idle_chips", null, null, R.string.widget_part_idle_chips, R.string.widget_part_next_idle_chips_detail, kind = WidgetKind.SMALL),
    NEXT_BOOSTS("boosts", null, null, R.string.widget_part_boosts, R.string.widget_part_next_boosts_detail, kind = WidgetKind.SMALL),
    NEXT_UP_NEXT("up_next", null, null, R.string.widget_part_next_up_next, R.string.widget_part_next_up_next_detail, kind = WidgetKind.SMALL),
    NEXT_FINISH_TIME("finish_time", null, null, R.string.widget_part_finish_time, R.string.widget_part_next_finish_time_detail, kind = WidgetKind.SMALL),

    EVENTS_TITLE("title", null, null, R.string.widget_part_title, R.string.widget_part_events_title_detail, kind = WidgetKind.EVENTS),
    EVENTS_EDIT("edit", null, null, R.string.events_widget_edit, R.string.widget_part_events_edit_detail, kind = WidgetKind.EVENTS),
    EVENTS_RESET("reset", null, null, R.string.widget_part_events_reset, R.string.widget_part_events_reset_detail, kind = WidgetKind.EVENTS),

    ACCOUNTS_TITLE("title", null, null, R.string.widget_part_title, R.string.widget_part_accounts_title_detail, kind = WidgetKind.ACCOUNTS),
    ACCOUNTS_OPEN("open", null, null, R.string.widget_part_open, R.string.widget_part_accounts_open_detail, kind = WidgetKind.ACCOUNTS);

    companion object {
        fun of(kind: WidgetKind, key: String?): WidgetPart? = entries.firstOrNull { it.kind == kind && it.key == key }

        fun of(kind: WidgetKind): List<WidgetPart> = entries.filter { it.kind == kind }
    }
}

// What assets/widget_parts.json says about one kind of widget: every part's slots, where it starts
// and whether it starts on, listed in the order parts start in within a slot. Each group in [oneOf]
// keeps at least one part on, such as the big widget's two ways into the app.
class WidgetPartsConfig(val kind: WidgetKind, val specs: List<Spec>, val oneOf: List<List<WidgetPart>>) {
    class Spec(val part: WidgetPart, val slots: Set<Slot>, val slot: Slot, val on: Boolean)

    fun spec(part: WidgetPart): Spec = specs.first { it.part == part }

    companion object {
        fun of(context: Context, kind: WidgetKind = WidgetKind.BIG): WidgetPartsConfig = WidgetPartsFile.of(context).config(kind)
    }
}

// The whole of assets/widget_parts.json: each kind's parts, and [defaultBar], the bars a big widget
// has before any are picked.
class WidgetPartsFile(private val configs: Map<WidgetKind, WidgetPartsConfig>, val defaultBar: WidgetBar) {
    fun config(kind: WidgetKind): WidgetPartsConfig = configs.getValue(kind)

    companion object {
        const val ASSET = "widget_parts.json"

        @Volatile
        private var loaded: WidgetPartsFile? = null

        fun of(context: Context): WidgetPartsFile =
            loaded ?: parse(context.assets.open(ASSET).bufferedReader().use { it.readText() }).also { loaded = it }

        // The file ships with the code, so anything in it the code doesn't know is a mistake to
        // catch in the tests rather than skip.
        fun parse(json: String): WidgetPartsFile {
            val root = JSONObject(json)
            val widgets = root.getJSONObject("widgets")
            for (key in widgets.keys()) requireNotNull(WidgetKind.of(key)) { "$ASSET: no widget called $key" }
            val configs = WidgetKind.entries.associateWith { kind ->
                val entry = requireNotNull(widgets.optJSONObject(kind.key)) { "$ASSET: no entry for the ${kind.key} widget" }
                kindConfig(kind, entry)
            }
            val barKey = root.optJSONObject("bars")?.optString("default")
            val bar = requireNotNull(WidgetBar.of(barKey ?: WidgetBar.THIN.key)) { "$ASSET: no bars called $barKey" }
            return WidgetPartsFile(configs, bar)
        }

        private fun kindConfig(kind: WidgetKind, entry: JSONObject): WidgetPartsConfig {
            val where = "$ASSET: ${kind.key}"
            val parts = entry.getJSONArray("parts")
            val specs = (0 until parts.length()).map { index ->
                val item = parts.getJSONObject(index)
                val key = item.getString("key")
                val part = requireNotNull(WidgetPart.of(kind, key)) { "$where: no part called $key" }
                val slots = strings(item.getJSONArray("slots")).map { requireNotNull(Slot.of(it)) { "$where: $key: no slot called $it" } }.toSet()
                val slot = requireNotNull(Slot.of(item.getString("slot"))) { "$where: $key: no slot called ${item.getString("slot")}" }
                require(slot in slots) { "$where: $key starts in ${slot.key}, which isn't one of its slots" }
                require(slots.none { it.onOffOnly } || slots.size == 1) { "$where: $key: a row or fixed part can't go anywhere else" }
                // Only the big widget's parts move. The others each have their one place.
                require((kind == WidgetKind.BIG) == (Slot.FIXED !in slots)) { "$where: $key: only the big widget's parts have slots, and they aren't fixed" }
                WidgetPartsConfig.Spec(part, slots, slot, item.getBoolean("on"))
            }
            val listed = specs.map { it.part }
            require(listed.size == listed.toSet().size) { "$where: a part is listed twice" }
            val all = WidgetPart.of(kind).toSet()
            require(listed.toSet() == all) { "$where: no entry for ${all - listed.toSet()}" }
            val groups = entry.optJSONArray("oneOf") ?: JSONArray()
            val oneOf = (0 until groups.length()).map { index ->
                strings(groups.getJSONArray(index)).map { requireNotNull(WidgetPart.of(kind, it)) { "$where: oneOf names no part called $it" } }
            }
            return WidgetPartsConfig(kind, specs, oneOf)
        }

        private fun strings(array: JSONArray): List<String> = (0 until array.length()).map { array.getString(it) }
    }
}

// Where one widget's parts sit, in order within each slot, and which are on. A widget with nothing
// saved has the defaults. A saved layout keeps its order and picks up parts added since at their
// defaults, after the parts already in that slot. A part that can no longer sit where it was saved
// goes back to its default slot, and one the code no longer draws is dropped. Each oneOf group
// keeps at least one part on: if all were off, its first comes back on.
class WidgetLayout private constructor(val placements: List<Placement>) {
    data class Placement(val part: WidgetPart, val slot: Slot, val on: Boolean)

    fun shown(slot: Slot): List<WidgetPart> = placements.filter { it.on && it.slot == slot }.map { it.part }

    fun isOn(part: WidgetPart): Boolean = placements.any { it.part == part && it.on }

    fun slotOf(part: WidgetPart): Slot = placements.first { it.part == part }.slot

    // Every part in [slot], on or off, in order: what the editor lists under that slot.
    fun inSlot(slot: Slot): List<Placement> = placements.filter { it.slot == slot }

    // The changes the editor makes. Each goes back through [of], so its rules still hold.

    fun switched(config: WidgetPartsConfig, part: WidgetPart, on: Boolean): WidgetLayout =
        rebuilt(config, placements.map { if (it.part == part) it.copy(on = on) else it })

    // [part] moves to the end of [slot].
    fun movedTo(config: WidgetPartsConfig, part: WidgetPart, slot: Slot): WidgetLayout {
        val moving = placements.first { it.part == part }
        return rebuilt(config, placements.filter { it.part != part } + moving.copy(slot = slot))
    }

    // [part] swaps with its neighbour in its slot: [step] -1 is up or left, 1 down or right. At the
    // end of its slot it stays.
    fun shifted(config: WidgetPartsConfig, part: WidgetPart, step: Int): WidgetLayout {
        val slot = inSlot(slotOf(part))
        val from = slot.indexOfFirst { it.part == part }
        val to = from + step
        if (to !in slot.indices) return this
        val list = placements.toMutableList()
        list[placements.indexOf(slot[from])] = slot[to]
        list[placements.indexOf(slot[to])] = slot[from]
        return rebuilt(config, list)
    }

    // Whether [part] can go off and leave each of its oneOf groups with another part on.
    fun canSwitchOff(config: WidgetPartsConfig, part: WidgetPart): Boolean =
        config.oneOf.filter { part in it }.all { group -> group.any { it != part && isOn(it) } }

    private fun rebuilt(config: WidgetPartsConfig, list: List<Placement>): WidgetLayout =
        of(config, list.map { Triple(it.part.key, it.slot.key, it.on) })

    fun toJson(): String = JSONObject()
        .put("version", VERSION)
        .put("parts", JSONArray(placements.map { JSONObject().put("key", it.part.key).put("slot", it.slot.key).put("on", it.on) }))
        .toString()

    override fun equals(other: Any?): Boolean = other is WidgetLayout && other.placements == placements

    override fun hashCode(): Int = placements.hashCode()

    override fun toString(): String = placements.joinToString { "${it.part.key}@${it.slot.key}${if (it.on) "" else " off"}" }

    companion object {
        const val VERSION = 1

        fun defaults(config: WidgetPartsConfig): WidgetLayout = of(config, emptyList())

        // [saved] in the widget's order, as keys, so a part from a newer or older version is
        // checked here rather than trusted.
        fun of(config: WidgetPartsConfig, saved: List<Triple<String, String, Boolean>>): WidgetLayout {
            val kept = ArrayList<Placement>()
            for ((key, slotKey, on) in saved) {
                val part = WidgetPart.of(config.kind, key) ?: continue
                if (kept.any { it.part == part }) continue
                val spec = config.spec(part)
                val slot = Slot.of(slotKey)?.takeIf { it in spec.slots } ?: spec.slot
                kept += Placement(part, slot, on)
            }
            for (spec in config.specs) {
                if (kept.none { it.part == spec.part }) kept += Placement(spec.part, spec.slot, spec.on)
            }
            for (group in config.oneOf) {
                if (group.isEmpty() || kept.any { it.part in group && it.on }) continue
                val first = kept.indexOfFirst { it.part == group.first() }
                kept[first] = kept[first].copy(on = true)
            }
            return WidgetLayout(kept)
        }

        // Nothing saved, or something unreadable, gives the defaults.
        fun fromJson(json: String?, config: WidgetPartsConfig): WidgetLayout {
            if (json == null) return defaults(config)
            val parts = runCatching { JSONObject(json).getJSONArray("parts") }.getOrNull() ?: return defaults(config)
            val saved = (0 until parts.length()).mapNotNull { index ->
                val item = parts.optJSONObject(index) ?: return@mapNotNull null
                Triple(item.optString("key"), item.optString("slot"), item.optBoolean("on", true))
            }
            return of(config, saved)
        }
    }
}
