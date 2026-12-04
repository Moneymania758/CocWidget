package com.cocwidget.widget

import android.content.Context
import com.cocwidget.R
import org.json.JSONArray
import org.json.JSONObject

// Where a part of the big widget can sit. Header and footer are lines, so their parts sit side by
// side: [gapDp] before each part in the header, after each in the footer. Top and bottom are
// full-width strips above and below the upgrades, [gapDp] above each. Row is a detail on every
// upgrade row, which can only be on or off.
enum class Slot(val key: String, val gapDp: Int) {
    HEADER("header", 6),
    TOP("top", 6),
    BOTTOM("bottom", 4),
    FOOTER("footer", 8),
    ROW("row", 0);

    companion object {
        fun of(key: String?): Slot? = entries.firstOrNull { it.key == key }
    }
}

// The parts of the big widget the code can draw. Which slots each may go in, where it starts and
// whether it starts on are in assets/widget_parts.json, so a new part's defaults are decided there.
// [layout] is its own layout and [root] the id of that layout's outer view, which takes the slot's
// gap. A row part has neither: it is drawn on every upgrade row. [heightDp] is how tall it is as a
// top or bottom strip, without the strip's gap, for a Pages widget's sums. [fills] takes whatever
// width its line leaves, so it gets no gap. Adding a part: an entry here and in widget_parts.json,
// its layout, and what it draws in WidgetRenderer.drawPart.
enum class WidgetPart(val key: String, val layout: Int?, val root: Int?, val heightDp: Float = 0f, val fills: Boolean = false) {
    IMPORT("import", R.layout.wpart_import, R.id.sync),
    OPEN("open", R.layout.wpart_open, R.id.open),
    IDLE_CHIPS("idle_chips", R.layout.wpart_idle_chips, R.id.chips, heightDp = 21f),
    VIEWS("views", R.layout.wpart_views, R.id.views, heightDp = 21f),
    BOOSTS("boosts", R.layout.wpart_boosts, R.id.boosts, heightDp = 20f),
    HELPERS("helpers", R.layout.wpart_helpers, R.id.helpers, heightDp = 15f),
    ALL_UPGRADES("all_upgrades", R.layout.wpart_all_upgrades, R.id.all_upgrades),
    CLEAR_DONE("clear_done", R.layout.wpart_clear_done, R.id.clear),
    EXPORT_LINE("export_line", R.layout.wpart_export_line, R.id.footer, fills = true),
    FINISH_TIME("finish_time", null, null);

    companion object {
        fun of(key: String?): WidgetPart? = entries.firstOrNull { it.key == key }
    }
}

// What assets/widget_parts.json says: every part's slots, where it starts and whether it starts on,
// listed in the order parts start in within a slot. Each group in [oneOf] keeps at least one part
// on, such as the two ways into the app. [defaultBar] is the bars a widget has before any are picked.
class WidgetPartsConfig(val specs: List<Spec>, val oneOf: List<List<WidgetPart>>, val defaultBar: WidgetBar) {
    class Spec(val part: WidgetPart, val slots: Set<Slot>, val slot: Slot, val on: Boolean)

    fun spec(part: WidgetPart): Spec = specs.first { it.part == part }

    companion object {
        const val ASSET = "widget_parts.json"

        @Volatile
        private var loaded: WidgetPartsConfig? = null

        fun of(context: Context): WidgetPartsConfig =
            loaded ?: parse(context.assets.open(ASSET).bufferedReader().use { it.readText() }).also { loaded = it }

        // The file ships with the code, so anything in it the code doesn't know is a mistake to
        // catch in the tests rather than skip.
        fun parse(json: String): WidgetPartsConfig {
            val root = JSONObject(json)
            val parts = root.getJSONArray("parts")
            val specs = (0 until parts.length()).map { index ->
                val item = parts.getJSONObject(index)
                val key = item.getString("key")
                val part = requireNotNull(WidgetPart.of(key)) { "$ASSET: no part called $key" }
                val slots = strings(item.getJSONArray("slots")).map { requireNotNull(Slot.of(it)) { "$ASSET: $key: no slot called $it" } }.toSet()
                val slot = requireNotNull(Slot.of(item.getString("slot"))) { "$ASSET: $key: no slot called ${item.getString("slot")}" }
                require(slot in slots) { "$ASSET: $key starts in ${slot.key}, which isn't one of its slots" }
                require(Slot.ROW !in slots || slots.size == 1) { "$ASSET: $key: a row part can't go anywhere else" }
                Spec(part, slots, slot, item.getBoolean("on"))
            }
            val keys = specs.map { it.part }
            require(keys.size == keys.toSet().size) { "$ASSET: a part is listed twice" }
            require(keys.toSet() == WidgetPart.entries.toSet()) { "$ASSET: no entry for ${WidgetPart.entries - keys.toSet()}" }
            val groups = root.optJSONArray("oneOf") ?: JSONArray()
            val oneOf = (0 until groups.length()).map { index ->
                strings(groups.getJSONArray(index)).map { requireNotNull(WidgetPart.of(it)) { "$ASSET: oneOf names no part called $it" } }
            }
            val barKey = root.optJSONObject("bars")?.optString("default")
            val bar = requireNotNull(WidgetBar.of(barKey ?: WidgetBar.THIN.key)) { "$ASSET: no bars called $barKey" }
            return WidgetPartsConfig(specs, oneOf, bar)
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
                val part = WidgetPart.of(key) ?: continue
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
