package com.cocwidget.game

import com.cocwidget.TestData
import com.cocwidget.plan.PlanFormat
import com.cocwidget.plan.Planner.Group
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// A real export from the day TH19 came out, checked against the TH19 game data.
class Th19ExportTest {
    private val json = TestData.th19ExportJson()
    private val village = TestData.village(json)
    private val plan = TestData.plan(json, village.builders)
    private val items = plan.groups.flatMap { it.items }

    @Test
    fun theFirstTh19BuildingsAreGoingUp() {
        assertEquals(19, village.townHall)
        assertEquals(6, village.builders)
        val building = village.upgrades.filter { it.section == Section.BUILDERS }.map { "${it.name} → ${it.toLevel}" }.sorted()
        assertEquals(
            listOf(
                "Firecracker Tower → 1",
                "Firecracker Tower → 1",
                "Hero Hunter Damage → 10",
                "Spiky Tower → 1",
                "Spiky Tower → 1",
                "Squad Barracks → 1",
            ),
            building,
        )
        val squadBarracks = items.single { it.name == "Squad Barracks" }
        assertEquals(listOf(0), squadBarracks.running)
        assertEquals(12, squadBarracks.maxLevel)
    }

    // The Builder Base data comes from a copy that numbers Builder Base troops and the Battle
    // Copter from 1. The game still doesn't: this account is maxed and every one sits on our top level.
    @Test
    fun theGameStillNumbersBuilderBaseLevelsTheOldWay() {
        val root = JSONObject(json)
        for (key in listOf("units2", "heroes2")) {
            val entries = root.getJSONArray(key)
            for (i in 0 until entries.length()) {
                val entry = entries.getJSONObject(i)
                val item = TestData.gameData.getValue(entry.getInt("data"))
                assertEquals(item.name, item.levelCount, entry.getInt("lvl"))
            }
        }
        assertTrue(village.upgrades.none { it.section == Section.BUILDER_BASE })
    }

    // Firecracker Towers take an Archer Tower and a Scattershot each, and Multi-Archer Towers and
    // Ricochet Cannons took the rest, so none of the three is left to plan.
    @Test
    fun mergedBuildingsAreGone() {
        val names = items.map { it.name }
        assertTrue(names.none { it == "Archer Tower" || it == "Cannon" || it == "Scattershot" })
        val firecracker = items.single { it.name == "Firecracker Tower" }
        assertEquals(listOf(0, 0), firecracker.running)
        assertEquals(2, firecracker.maxLevel)
    }

    // Every supercharge this account has is done, and TH19 kept them all at Town Hall 18.
    @Test
    fun finishedSuperchargesLeaveNothing() {
        for (name in listOf("Mortar", "Inferno Tower", "Bomb Tower", "Monolith", "Revenge Tower", "Firespitter", "Super Wizard Tower")) {
            val item = items.single { it.name == name }
            assertEquals(name, 0, item.supercharges)
            assertEquals(name, 0L, item.seconds)
        }
    }

    // Supercell's TH19 notes allow 150 Walls at level 20. This account has 325 at 19, 19 at 11 and 6
    // at 10, so 150 of the 19s go to 20 (10M each) and everything else to 19 (30.5M from 11, 31M
    // from 10). Without the limit all 350 would go to 20, 2 billion more.
    @Test
    fun only150WallsGoToLevel20() {
        val walls = plan.group(Group.WALLS)!!
        assertEquals(mapOf("Gold or Elixir" to 1_500_000_000L + 19 * 30_500_000L + 6 * 31_000_000L), walls.costs)
        assertEquals(6_444f / 6_800, walls.done, 1e-6f)
        assertEquals(20, walls.items.single().maxLevel)
    }

    // With 150 Walls at 20, the other 200 can go no higher, so their level 19 chip is ticked too.
    // Before that, a 19 chip still has Walls to take to 20, so it isn't.
    @Test
    fun wallsAt19AreMaxedOnce150AreAt20() {
        assertEquals(emptySet<Int>(), plan.group(Group.WALLS)!!.items.single().maxedBelow)

        val root = JSONObject(json)
        val buildings = root.getJSONArray("buildings")
        for (i in buildings.length() - 1 downTo 0) if (buildings.getJSONObject(i).getInt("data") == 1000010) buildings.remove(i)
        buildings.put(JSONObject().put("data", 1000010).put("lvl", 20).put("cnt", 150))
        buildings.put(JSONObject().put("data", 1000010).put("lvl", 19).put("cnt", 200))
        val walls = TestData.plan(root.toString(), village.builders).group(Group.WALLS)!!
        assertEquals(emptyMap<String, Long>(), walls.costs)
        assertEquals(1f, walls.done, 0f)
        val item = walls.items.single()
        assertEquals(setOf(19), item.maxedBelow)
        assertTrue(PlanFormat.levelChips(item.levels, item.running, item.maxLevel, item.maxedBelow).all { it.maxed })
    }
}
