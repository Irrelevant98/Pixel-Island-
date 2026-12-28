package com.example.simulation

import com.example.data.local.CharacterEntity
import com.example.data.local.IslandTileEntity
import com.example.data.local.PlacedObjectEntity
import com.example.data.model.BoardEventItem
import com.example.data.model.CozyRecipe
import com.example.data.model.FishSpecies
import com.example.data.model.FishWaterKind
import com.example.data.model.GardenPlot
import com.example.data.model.IslandFestivals
import com.example.data.model.PantryLabels
import com.example.data.model.PixelPoint
import com.example.data.model.TileType
import com.example.data.model.VillagerJob
import java.util.Calendar
import kotlin.math.abs
import kotlin.random.Random

object CozyActivitiesEngine {

    private val MONTH_NAMES = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    fun pickFish(
        isOceanEdge: Boolean,
        isEvening: Boolean = false,
        random: Random = Random.Default
    ): FishSpecies {
        val kind = if (isOceanEdge) FishWaterKind.OCEAN else FishWaterKind.RIVER_POND
        val pool = FishSpecies.entries.filter { it.waterKind == kind }
        val roll = random.nextInt(100)
        val commonCutoff = if (isEvening) 45 else 54
        val uncommonCutoff = if (isEvening) 78 else 86
        return when {
            roll < commonCutoff -> pool.filter { it.rarity == "Common" }.randomOrNull(random) ?: pool.first()
            roll < uncommonCutoff -> pool.filter { it.rarity == "Uncommon" }.randomOrNull(random) ?: pool.first()
            else -> pool.filter { it.rarity == "Rare" }.randomOrNull(random) ?: pool.last()
        }
    }

    /** Generates a gentle rounded catch length in cm; perfect catches skew toward larger specimens. */
    fun computeFishLengthCm(
        species: FishSpecies,
        isPerfect: Boolean,
        random: Random = Random.Default
    ): Float {
        val frac = if (isPerfect) 0.55f + random.nextFloat() * 0.45f else random.nextFloat() * 0.85f
        val raw = species.minCm + (species.maxCm - species.minCm) * frac
        return kotlin.math.round(raw * 10f) / 10f
    }

    /** Prefers an interior river/pond tile for cozy fishing; falls back to shallow ocean water if none exist. */
    fun findBestFishingSpot(
        width: Int,
        height: Int,
        tiles: List<IslandTileEntity>,
        tileMap: Map<Pair<Int, Int>, IslandTileEntity>
    ): Pair<Int, Int>? {
        val waterTiles = tiles.filter {
            it.tileType == TileType.WATER.name || it.tileType == TileType.DEEP_WATER.name
        }
        val pondOrRiver = waterTiles.firstOrNull { !isOceanTile(it.x, it.y, width, height, tileMap) }
        if (pondOrRiver != null) return pondOrRiver.x to pondOrRiver.y
        val shallow = waterTiles.firstOrNull { it.tileType == TileType.WATER.name }
        return (shallow ?: waterTiles.firstOrNull())?.let { it.x to it.y }
    }

    /** Ocean water touches map edge or deep water; interior pockets act as river/pond. */
    fun isOceanTile(
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        tileMap: Map<Pair<Int, Int>, IslandTileEntity>
    ): Boolean {
        val t = tileMap[x to y]?.tileType ?: return false
        if (t == TileType.DEEP_WATER.name) return true
        val nearEdge = x <= 1 || y <= 1 || x >= width - 2 || y >= height - 2
        if (nearEdge) return true
        return listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1).any { (dx, dy) ->
            tileMap[(x + dx) to (y + dy)]?.tileType == TileType.DEEP_WATER.name
        }
    }

    /** Returns 0 = seed, 1 = sprout, 2 = ripe. Watered crops grow twice as fast. */
    fun computeCropProgress(plot: GardenPlot, nowMs: Long): Float {
        val elapsed = (nowMs - plot.plantedAtMs).coerceAtLeast(0L)
        val effectiveDuration = if (plot.watered) (plot.cropType.growthMs / 2L).coerceAtLeast(1L) else plot.cropType.growthMs
        return (elapsed.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f)
    }

    fun computeCropStage(plot: GardenPlot, nowMs: Long): Int {
        val p = computeCropProgress(plot, nowMs)
        return when {
            p >= 1f -> 2
            p >= 0.4f -> 1
            else -> 0
        }
    }

    fun canCraft(recipe: CozyRecipe, pantry: Map<String, Int>): Boolean {
        return recipe.ingredients.all { (key, needed) ->
            if (key == "any_fish") {
                totalFishCount(pantry) >= needed
            } else {
                (pantry[key] ?: 0) >= needed
            }
        }
    }

    fun totalFishCount(pantry: Map<String, Int>): Int =
        pantry.entries.filter { PantryLabels.isFishKey(it.key) }.sumOf { it.value.coerceAtLeast(0) }

    /** Consumes ingredients and adds crafted dish to pantry; returns null if missing ingredients. */
    fun craftRecipe(recipe: CozyRecipe, pantry: Map<String, Int>): Map<String, Int>? {
        if (!canCraft(recipe, pantry)) return null
        val next = pantry.toMutableMap()
        recipe.ingredients.forEach { (key, needed) ->
            if (key == "any_fish") {
                var remaining = needed
                val fishKeys = next.keys.filter { PantryLabels.isFishKey(it) && (next[it] ?: 0) > 0 }.sorted()
                for (fk in fishKeys) {
                    if (remaining <= 0) break
                    val have = next[fk] ?: 0
                    val take = minOf(have, remaining)
                    val left = have - take
                    if (left <= 0) next.remove(fk) else next[fk] = left
                    remaining -= take
                }
            } else {
                val left = (next[key] ?: 0) - needed
                if (left <= 0) next.remove(key) else next[key] = left
            }
        }
        next[recipe.outputKey] = (next[recipe.outputKey] ?: 0) + 1
        return next
    }

    /** Deterministic default birthday "M-D" derived from character id so every villager has one immediately. */
    fun defaultBirthdayFor(characterId: String): String {
        val h = abs(characterId.hashCode())
        val month = (h % 12) + 1
        val day = ((h / 12) % 28) + 1
        return "$month-$day"
    }

    fun parseMonthDay(raw: String?): Pair<Int, Int>? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split("-")
        if (parts.size != 2) return null
        val m = parts[0].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
        val d = parts[1].toIntOrNull()?.takeIf { it in 1..28 } ?: return null
        return m to d
    }

    fun formatMonthDay(month: Int, day: Int): String {
        val mName = MONTH_NAMES.getOrElse((month - 1).coerceIn(0, 11)) { "Jan" }
        return "$mName $day"
    }

    fun daysUntil(fromMonth: Int, fromDay: Int, targetMonth: Int, targetDay: Int): Int {
        val fromIdx = ((fromMonth - 1) * 30) + fromDay
        val targetIdx = ((targetMonth - 1) * 30) + targetDay
        val diff = targetIdx - fromIdx
        return if (diff >= 0) diff else diff + 360
    }

    fun buildBulletinEvents(
        characters: List<CharacterEntity>,
        birthdays: Map<String, String>,
        calendar: Calendar = Calendar.getInstance()
    ): List<BoardEventItem> {
        val curMonth = calendar.get(Calendar.MONTH) + 1
        val curDay = calendar.get(Calendar.DAY_OF_MONTH).coerceAtMost(28)
        val items = mutableListOf<BoardEventItem>()

        IslandFestivals.all.forEach { fest ->
            val away = daysUntil(curMonth, curDay, fest.month, fest.day)
            items += BoardEventItem(
                id = "fest_${fest.month}_${fest.day}",
                title = fest.title,
                emoji = fest.emoji,
                dateLabel = formatMonthDay(fest.month, fest.day),
                subtitle = fest.description,
                daysAway = away,
                isBirthday = false
            )
        }

        characters.forEach { ch ->
            val raw = birthdays[ch.id] ?: defaultBirthdayFor(ch.id)
            val (m, d) = parseMonthDay(raw) ?: (1 to 1)
            val away = daysUntil(curMonth, curDay, m, d)
            items += BoardEventItem(
                id = "bday_${ch.id}",
                title = "${ch.name}'s Birthday",
                emoji = "🎂",
                dateLabel = formatMonthDay(m, d),
                subtitle = if (away == 0) "Party today! Say hi or share a sweet gift." else "Celebrate with a bouquet, tea, or berry tart!",
                daysAway = away,
                isBirthday = true
            )
        }

        return items.sortedWith(compareBy<BoardEventItem> { it.daysAway }.thenBy { it.title })
    }

    fun suggestJobSpot(
        job: VillagerJob,
        objects: List<PlacedObjectEntity>,
        tiles: List<IslandTileEntity>,
        gardenPlots: List<GardenPlot>
    ): PixelPoint? {
        return when (job) {
            VillagerJob.NONE -> null
            VillagerJob.GARDENER -> gardenPlots.randomOrNull()?.let { PixelPoint(it.tileX, it.tileY) }
            VillagerJob.FISHER -> {
                val sand = tiles.filter { it.tileType == TileType.SAND.name }
                sand.randomOrNull()?.let { PixelPoint(it.x, it.y) }
            }
            VillagerJob.BAKER, VillagerJob.BARISTA -> {
                val cafe = objects.firstOrNull {
                    it.isBuilding && (it.name.contains("cafe", true) || it.name.contains("bakery", true) || it.customLabel.contains("cafe", true))
                } ?: objects.firstOrNull { it.name.contains("table", true) || it.name.contains("picnic", true) }
                cafe?.let { PixelPoint(it.tileX, it.tileY + it.spanY) }
            }
            VillagerJob.MUSICIAN -> {
                val plaza = tiles.filter { it.tileType == TileType.PLAZA.name }
                plaza.randomOrNull()?.let { PixelPoint(it.x, it.y) }
            }
            VillagerJob.CARPENTER -> {
                val bld = objects.filter { it.isBuilding }.randomOrNull()
                bld?.let { PixelPoint(it.tileX, it.tileY + it.spanY) }
            }
        }
    }
}
