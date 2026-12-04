package com.cocwidget.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

// widget_parts.json and the rules for a widget's saved layout.
class WidgetPartsTest {
    private val file = WidgetPartsFile.parse(File("src/main/assets/widget_parts.json").readText())
    private val shipped = file.config(WidgetKind.BIG)

    private fun keys(layout: WidgetLayout, slot: Slot) = layout.shown(slot).map { it.key }

    // The file as shipped: every part the code draws, for every kind of widget, each starting
    // where it fits.
    @Test
    fun theShippedFileCoversEveryPart() {
        for (kind in WidgetKind.entries) {
            val config = file.config(kind)
            assertEquals(kind.key, kind, config.kind)
            assertEquals(kind.key, WidgetPart.of(kind).toSet(), config.specs.map { it.part }.toSet())
            for (spec in config.specs) assertTrue(spec.part.key, spec.slot in spec.slots)
        }
        assertEquals(WidgetPart.entries.toSet(), WidgetKind.entries.flatMap { WidgetPart.of(it) }.toSet())
        assertEquals(WidgetBar.THIN, file.defaultBar)
        assertEquals(listOf(listOf(WidgetPart.OPEN, WidgetPart.ALL_UPGRADES)), shipped.oneOf)
    }

    // Only the big widget's parts move. The others' parts each have one place, no layout of their
    // own, and start on, so a widget already placed looks as it did.
    @Test
    fun theSmallerWidgetsPartsAreFixedAndOn() {
        for (kind in WidgetKind.entries - WidgetKind.BIG) {
            for (spec in file.config(kind).specs) {
                assertEquals(spec.part.key, setOf(Slot.FIXED), spec.slots)
                assertNull(spec.part.key, spec.part.layout)
                assertTrue(spec.part.key, spec.on)
            }
            assertEquals(kind.key, emptyList<List<WidgetPart>>(), file.config(kind).oneOf)
        }
        for (spec in shipped.specs) assertFalse(spec.part.key, Slot.FIXED in spec.slots)
    }

    // A saved layout is read with its own kind's parts: a key another kind uses means that kind's part.
    @Test
    fun aKeyMeansThePartOfItsOwnKind() {
        val small = file.config(WidgetKind.SMALL)
        val layout = WidgetLayout.of(small, listOf(Triple("idle_chips", "fixed", false), Triple("import", "header", true)))
        assertFalse(layout.isOn(WidgetPart.NEXT_IDLE_CHIPS))
        assertEquals(WidgetPart.of(WidgetKind.SMALL).toSet(), layout.placements.map { it.part }.toSet())
        assertEquals(layout, WidgetLayout.fromJson(layout.toJson(), small))
    }

    // A part drawn on rows has no layout of its own and can't move. Every other part of the big
    // widget has a layout and never sits in a row.
    @Test
    fun rowPartsAndSlotPartsDontMix() {
        for (spec in shipped.specs) {
            if (Slot.ROW in spec.slots) {
                assertEquals(spec.part.key, setOf(Slot.ROW), spec.slots)
                assertNull(spec.part.key, spec.part.layout)
            } else {
                assertTrue(spec.part.key, spec.part.layout != null && spec.part.root != null)
            }
        }
    }

    // The defaults are the widget as it was before parts could move, in the same order.
    @Test
    fun theDefaultsAreTheWidgetAsItWas() {
        val layout = WidgetLayout.defaults(shipped)
        assertEquals(listOf("import", "open"), keys(layout, Slot.HEADER))
        assertEquals(listOf("idle_chips", "views"), keys(layout, Slot.TOP))
        assertEquals(listOf("boosts", "helpers"), keys(layout, Slot.BOTTOM))
        assertEquals(listOf("all_upgrades", "clear_done", "export_line"), keys(layout, Slot.FOOTER))
        assertTrue(layout.isOn(WidgetPart.FINISH_TIME))
    }

    @Test
    fun aSavedLayoutComesBackAsItWas() {
        val moved = WidgetLayout.of(shipped, listOf(
            Triple("open", "footer", true),
            Triple("helpers", "top", true),
            Triple("idle_chips", "bottom", false),
            Triple("finish_time", "row", false),
        ))
        val again = WidgetLayout.fromJson(moved.toJson(), shipped)
        assertEquals(moved, again)
        assertEquals(listOf("import"), keys(again, Slot.HEADER))
        assertEquals(listOf("helpers", "views"), keys(again, Slot.TOP))
        assertFalse(again.isOn(WidgetPart.IDLE_CHIPS))
        assertEquals(Slot.BOTTOM, again.slotOf(WidgetPart.IDLE_CHIPS))
        assertFalse(again.isOn(WidgetPart.FINISH_TIME))
        assertEquals("open", keys(again, Slot.FOOTER).first())
    }

    @Test
    fun nothingSavedOrSomethingUnreadableGivesTheDefaults() {
        val defaults = WidgetLayout.defaults(shipped)
        assertEquals(defaults, WidgetLayout.fromJson(null, shipped))
        assertEquals(defaults, WidgetLayout.fromJson("not json", shipped))
        assertEquals(defaults, WidgetLayout.fromJson("""{"version":1}""", shipped))
    }

    // A part added in an update joins a saved layout where the file says, at the end of its slot,
    // on or off as the file says.
    @Test
    fun aNewPartJoinsASavedLayoutAsTheFileSays() {
        val json = File("src/main/assets/widget_parts.json").readText()
            .replace("""{ "key": "helpers", "slots": ["top", "bottom"], "slot": "bottom", "on": true }""", """{ "key": "helpers", "slots": ["top", "bottom"], "slot": "top", "on": false }""")
        val config = WidgetPartsFile.parse(json).config(WidgetKind.BIG)
        // Saved before helpers existed: everything else, in its own order.
        val saved = WidgetLayout.defaults(shipped).placements.filter { it.part != WidgetPart.HELPERS }.reversed()
            .map { Triple(it.part.key, it.slot.key, it.on) }
        val layout = WidgetLayout.of(config, saved)
        assertEquals(Slot.TOP, layout.slotOf(WidgetPart.HELPERS))
        assertFalse(layout.isOn(WidgetPart.HELPERS))
        assertEquals(WidgetPart.HELPERS, layout.placements.last().part)
        // The rest keep the saved order.
        assertEquals(listOf("views", "idle_chips"), keys(layout, Slot.TOP))
    }

    // A part from another version is dropped, a slot a part can't go in sends it back to its own,
    // and a part listed twice counts once.
    @Test
    fun aSavedLayoutIsCheckedNotTrusted() {
        val layout = WidgetLayout.of(shipped, listOf(
            Triple("gone_in_this_version", "header", true),
            Triple("export_line", "header", true),
            Triple("import", "nowhere", true),
            Triple("open", "footer", true),
            Triple("open", "header", false),
        ))
        assertEquals(Slot.FOOTER, layout.slotOf(WidgetPart.EXPORT_LINE))
        assertEquals(Slot.HEADER, layout.slotOf(WidgetPart.IMPORT))
        assertEquals(Slot.FOOTER, layout.slotOf(WidgetPart.OPEN))
        assertTrue(layout.isOn(WidgetPart.OPEN))
        assertEquals(WidgetPart.of(WidgetKind.BIG).size, layout.placements.size)
    }

    // There's always a way into the app: with Open and All upgrades both off, Open comes back.
    @Test
    fun oneWayIntoTheAppStaysOn() {
        val layout = WidgetLayout.of(shipped, listOf(Triple("all_upgrades", "footer", false), Triple("open", "header", false)))
        assertTrue(layout.isOn(WidgetPart.OPEN))
        assertFalse(layout.isOn(WidgetPart.ALL_UPGRADES))
        val other = WidgetLayout.of(shipped, listOf(Triple("open", "header", false)))
        assertFalse(other.isOn(WidgetPart.OPEN))
        assertTrue(other.isOn(WidgetPart.ALL_UPGRADES))
    }

    // The editor's changes: each keeps the rest of the layout as it was.
    @Test
    fun theEditorsChangesTouchOnlyTheirPart() {
        val start = WidgetLayout.defaults(shipped)
        val off = start.switched(shipped, WidgetPart.HELPERS, false)
        assertFalse(off.isOn(WidgetPart.HELPERS))
        assertEquals(start.placements.map { it.part }, off.placements.map { it.part })

        val moved = start.movedTo(shipped, WidgetPart.IDLE_CHIPS, Slot.BOTTOM)
        assertEquals(listOf("views"), keys(moved, Slot.TOP))
        assertEquals(listOf("boosts", "helpers", "idle_chips"), keys(moved, Slot.BOTTOM))
        // A slot the part can't go in sends it back where it starts.
        assertEquals(Slot.TOP, start.movedTo(shipped, WidgetPart.IDLE_CHIPS, Slot.HEADER).slotOf(WidgetPart.IDLE_CHIPS))

        val down = start.shifted(shipped, WidgetPart.ALL_UPGRADES, 1)
        assertEquals(listOf("clear_done", "all_upgrades", "export_line"), keys(down, Slot.FOOTER))
        assertEquals(listOf("all_upgrades", "clear_done", "export_line"), keys(down.shifted(shipped, WidgetPart.ALL_UPGRADES, -1), Slot.FOOTER))
        // At the end of its slot it stays.
        assertEquals(start, start.shifted(shipped, WidgetPart.EXPORT_LINE, 1))
        assertEquals(start, start.shifted(shipped, WidgetPart.IMPORT, -1))
        // A part that's off keeps its place in the order.
        val quiet = start.switched(shipped, WidgetPart.CLEAR_DONE, false).shifted(shipped, WidgetPart.EXPORT_LINE, -1)
        assertEquals(listOf("all_upgrades", "export_line"), keys(quiet, Slot.FOOTER))
        assertEquals(listOf(WidgetPart.ALL_UPGRADES, WidgetPart.EXPORT_LINE, WidgetPart.CLEAR_DONE), quiet.inSlot(Slot.FOOTER).map { it.part })
    }

    @Test
    fun onlyAPartWithAnotherWayIntoTheAppCanGoOff() {
        val start = WidgetLayout.defaults(shipped)
        assertTrue(start.canSwitchOff(shipped, WidgetPart.OPEN))
        assertTrue(start.canSwitchOff(shipped, WidgetPart.IMPORT))
        val oneLeft = start.switched(shipped, WidgetPart.ALL_UPGRADES, false)
        assertFalse(oneLeft.canSwitchOff(shipped, WidgetPart.OPEN))
        // Even if asked, it stays on.
        assertTrue(oneLeft.switched(shipped, WidgetPart.OPEN, false).isOn(WidgetPart.OPEN))
    }

    // The file ships with the code, so a mistake in it fails here instead of being skipped.
    @Test
    fun mistakesInTheFileAreCaught() {
        val good = File("src/main/assets/widget_parts.json").readText()
        val broken = mapOf(
            "an unknown part" to good.replace("\"key\": \"import\"", "\"key\": \"imports\""),
            "an unknown slot" to good.replace(""""key": "import", "slots": ["header"]""", """"key": "import", "slots": ["head", "header"]"""),
            "a start outside its slots" to good.replace("""{ "key": "views", "slots": ["top", "bottom"], "slot": "top"""", """{ "key": "views", "slots": ["top", "bottom"], "slot": "footer""""),
            "a missing part" to good.replace("""    { "key": "finish_time", "slots": ["row"], "slot": "row", "on": true }""", "").replace("""{ "key": "export_line", "slots": ["footer"], "slot": "footer", "on": true },""", """{ "key": "export_line", "slots": ["footer"], "slot": "footer", "on": true }"""),
            "a row part elsewhere too" to good.replace(""""slots": ["row"]""", """"slots": ["row", "top"]"""),
            "unknown bars" to good.replace(""""default": "thin"""", """"default": "chunky""""),
            "oneOf naming no part" to good.replace("""["open", "all_upgrades"]""", """["open", "all_the_upgrades"]"""),
            "an unknown widget" to good.replace(""""accounts": {""", """"tiny": {}, "accounts": {"""),
            "a widget left out" to org.json.JSONObject(good).apply { getJSONObject("widgets").remove("events") }.toString(),
            "another kind's part" to good.replace("""{ "key": "edit", "slots": ["fixed"]""", """{ "key": "import", "slots": ["fixed"]"""),
            "a big part that's fixed" to good.replace("""{ "key": "import", "slots": ["header"], "slot": "header"""", """{ "key": "import", "slots": ["fixed"], "slot": "fixed""""),
            "a small part with a slot" to good.replace("""{ "key": "up_next", "slots": ["fixed"], "slot": "fixed"""", """{ "key": "up_next", "slots": ["top"], "slot": "top""""),
        )
        for ((what, json) in broken) {
            assertTrue("$what: the test's edit didn't apply", json != good)
            val failed = runCatching { WidgetPartsFile.parse(json) }.exceptionOrNull()
            assertTrue("$what parsed", failed is IllegalArgumentException)
        }
    }
}
