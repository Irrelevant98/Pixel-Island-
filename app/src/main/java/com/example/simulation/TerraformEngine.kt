package com.example.simulation

import com.example.data.local.IslandTileEntity
import com.example.data.local.PlacedObjectEntity
import com.example.data.model.IslandShapePreset
import com.example.data.model.TerraformBrush
import com.example.data.model.TileType
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.pow

data class TerraformResult(
    val updatedTiles: List<IslandTileEntity>,
    val tileElevations: Map<String, Int>,
    val bridgeTiles: Set<String>,
    val stairTiles: Set<String>
)

data class ShapePresetResult(
    val tiles: List<IslandTileEntity>,
    val tileElevations: Map<String, Int>,
    val bridgeTiles: Set<String>,
    val stairTiles: Set<String>
)

/**
 * Pure Kotlin island terraforming helper: brush footprints, cliff elevation,
 * river carving, smooth shoreline transitions, wooden bridges, stair ramps,
 * unusual island shape presets, and safe object relocation.
 */
object TerraformEngine {

    fun tileKey(x: Int, y: Int): String = "${x}_${y}"

    fun isWater(tileType: String): Boolean =
        tileType == TileType.WATER.name || tileType == TileType.DEEP_WATER.name

    /** Returns grid cells affected by a square 1x1, 2x2, or 3x3 brush centered near (cx, cy). */
    fun brushCells(cx: Int, cy: Int, brushSize: Int, width: Int, height: Int): List<Pair<Int, Int>> {
        val cells = mutableListOf<Pair<Int, Int>>()
        when (brushSize.coerceIn(1, 3)) {
            1 -> if (cx in 0 until width && cy in 0 until height) cells.add(cx to cy)
            2 -> {
                for (dy in 0..1) {
                    for (dx in 0..1) {
                        val nx = cx + dx
                        val ny = cy + dy
                        if (nx in 0 until width && ny in 0 until height) cells.add(nx to ny)
                    }
                }
            }
            else -> {
                for (dy in -1..1) {
                    for (dx in -1..1) {
                        val nx = cx + dx
                        val ny = cy + dy
                        if (nx in 0 until width && ny in 0 until height) cells.add(nx to ny)
                    }
                }
            }
        }
        return cells
    }

    /**
     * Applies a terraforming brush to the island and gently smooths shorelines around edited cells
     * so deep water transitions through shallow water and sand into grass.
     */
    fun applyBrush(
        cx: Int,
        cy: Int,
        brush: TerraformBrush,
        brushSize: Int,
        currentTiles: List<IslandTileEntity>,
        currentElevations: Map<String, Int>,
        currentBridges: Set<String>,
        currentStairs: Set<String>,
        width: Int,
        height: Int
    ): TerraformResult {
        val tileMap = currentTiles.associateBy { tileKey(it.x, it.y) }.toMutableMap()
        val elevMap = currentElevations.toMutableMap()
        val bridges = currentBridges.toMutableSet()
        val stairs = currentStairs.toMutableSet()
        val touched = brushCells(cx, cy, brushSize, width, height)
        if (touched.isEmpty()) {
            return TerraformResult(emptyList(), currentElevations, currentBridges, currentStairs)
        }

        val changedKeys = mutableSetOf<String>()
        var shouldSmooth = false

        when (brush) {
            TerraformBrush.WATER,
            TerraformBrush.SAND,
            TerraformBrush.GRASS,
            TerraformBrush.PATH_STONE,
            TerraformBrush.PATH_DIRT,
            TerraformBrush.PLAZA -> {
                val targetType = brush.tileType ?: TileType.GRASS
                touched.forEach { (x, y) ->
                    val k = tileKey(x, y)
                    tileMap[k] = IslandTileEntity(k, x, y, targetType.name)
                    changedKeys.add(k)
                    if (isWater(targetType.name)) {
                        elevMap.remove(k)
                        stairs.remove(k)
                    } else {
                        bridges.remove(k)
                    }
                }
                shouldSmooth = targetType == TileType.WATER || targetType == TileType.GRASS || targetType == TileType.SAND
            }
            TerraformBrush.CARVE_RIVER -> {
                touched.forEach { (x, y) ->
                    val k = tileKey(x, y)
                    tileMap[k] = IslandTileEntity(k, x, y, TileType.WATER.name)
                    elevMap.remove(k)
                    stairs.remove(k)
                    bridges.remove(k)
                    changedKeys.add(k)
                }
                shouldSmooth = true
            }
            TerraformBrush.RAISE_CLIFF -> {
                touched.forEach { (x, y) ->
                    val k = tileKey(x, y)
                    val existing = tileMap[k]
                    if (existing == null || isWater(existing.tileType)) {
                        tileMap[k] = IslandTileEntity(k, x, y, TileType.GRASS.name)
                        bridges.remove(k)
                        elevMap[k] = 1
                        shouldSmooth = true
                    } else {
                        val cur = elevMap[k] ?: 0
                        elevMap[k] = (cur + 1).coerceAtMost(2)
                        if (existing.tileType == TileType.SAND.name) {
                            tileMap[k] = IslandTileEntity(k, x, y, TileType.GRASS.name)
                        }
                    }
                    changedKeys.add(k)
                }
            }
            TerraformBrush.LOWER_CLIFF -> {
                touched.forEach { (x, y) ->
                    val k = tileKey(x, y)
                    val cur = elevMap[k] ?: 0
                    if (cur > 1) {
                        elevMap[k] = cur - 1
                        changedKeys.add(k)
                    } else if (cur == 1) {
                        elevMap.remove(k)
                        stairs.remove(k)
                        changedKeys.add(k)
                    }
                }
            }
            TerraformBrush.WOOD_BRIDGE -> {
                val anchorKey = tileKey(cx, cy)
                val turnOff = anchorKey in bridges
                touched.forEach { (x, y) ->
                    val k = tileKey(x, y)
                    val t = tileMap[k] ?: return@forEach
                    if (isWater(t.tileType)) {
                        if (turnOff) bridges.remove(k) else bridges.add(k)
                        stairs.remove(k)
                        elevMap.remove(k)
                        changedKeys.add(k)
                    }
                }
            }
            TerraformBrush.STAIR_RAMP -> {
                val anchorKey = tileKey(cx, cy)
                val turnOff = anchorKey in stairs
                touched.forEach { (x, y) ->
                    val k = tileKey(x, y)
                    val t = tileMap[k] ?: return@forEach
                    if (!isWater(t.tileType)) {
                        if (turnOff) stairs.remove(k) else stairs.add(k)
                        bridges.remove(k)
                        changedKeys.add(k)
                    }
                }
            }
        }

        if (shouldSmooth) {
            val smoothed = smoothShorelines(tileMap, width, height, touched)
            smoothed.forEach { k ->
                changedKeys.add(k)
                if (isWater(tileMap[k]?.tileType ?: TileType.WATER.name)) {
                    elevMap.remove(k)
                    stairs.remove(k)
                } else {
                    bridges.remove(k)
                }
            }
        }

        val updatedEntities = changedKeys.mapNotNull { tileMap[it] }
        return TerraformResult(
            updatedTiles = updatedEntities,
            tileElevations = elevMap,
            bridgeTiles = bridges,
            stairTiles = stairs
        )
    }

    /**
     * Smooths terrain transitions around [centers]:
     * - Water with no land neighbor becomes DEEP_WATER.
     * - Water adjacent to land stays shallow WATER.
     * - GRASS directly bordering water becomes SAND (keeps paths/plazas untouched).
     * - DEEP_WATER directly bordering land becomes shallow WATER.
     */
    fun smoothShorelines(
        tileMap: MutableMap<String, IslandTileEntity>,
        width: Int,
        height: Int,
        centers: List<Pair<Int, Int>>
    ): Set<String> {
        val candidates = mutableSetOf<Pair<Int, Int>>()
        centers.forEach { (cx, cy) ->
            for (dy in -2..2) {
                for (dx in -2..2) {
                    val nx = cx + dx
                    val ny = cy + dy
                    if (nx in 0 until width && ny in 0 until height) {
                        candidates.add(nx to ny)
                    }
                }
            }
        }
        val dirs = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        val pending = mutableMapOf<String, String>()

        candidates.forEach { (x, y) ->
            val k = tileKey(x, y)
            val entity = tileMap[k] ?: return@forEach
            val type = entity.tileType
            val neighborTypes = dirs.mapNotNull { (dx, dy) ->
                val nx = x + dx
                val ny = y + dy
                if (nx !in 0 until width || ny !in 0 until height) TileType.DEEP_WATER.name
                else tileMap[tileKey(nx, ny)]?.tileType
            }
            val touchesLand = neighborTypes.any { !isWater(it) }
            val touchesWater = neighborTypes.any { isWater(it) }
            when (type) {
                TileType.WATER.name -> if (!touchesLand) pending[k] = TileType.DEEP_WATER.name
                TileType.DEEP_WATER.name -> if (touchesLand) pending[k] = TileType.WATER.name
                TileType.GRASS.name -> if (touchesWater) pending[k] = TileType.SAND.name
                TileType.SAND.name -> if (!touchesWater) pending[k] = TileType.GRASS.name
            }
        }
        pending.forEach { (k, newType) ->
            val old = tileMap[k] ?: return@forEach
            tileMap[k] = old.copy(tileType = newType)
        }
        return pending.keys
    }

    /** Generates a complete sculpted island for any of the 4 preset silhouettes. */
    fun generateShapePreset(preset: IslandShapePreset, width: Int, height: Int): ShapePresetResult {
        val landGrid = Array(height) { BooleanArray(width) }
        val elevations = mutableMapOf<String, Int>()
        val bridges = mutableSetOf<String>()
        val stairs = mutableSetOf<String>()

        val cx = (width - 1) / 2.0
        val cy = (height - 1) / 2.0
        val rx = (width - 2) / 2.0
        val ry = (height - 2) / 2.0

        for (y in 0 until height) {
            for (x in 0 until width) {
                if (x == 0 || y == 0 || x == width - 1 || y == height - 1) {
                    landGrid[y][x] = false
                    continue
                }
                val nx = (x - cx) / rx.coerceAtLeast(1.0)
                val ny = (y - cy) / ry.coerceAtLeast(1.0)
                val d = hypot(nx, ny)
                landGrid[y][x] = when (preset) {
                    IslandShapePreset.CRESCENT -> {
                        val inOuter = d <= 0.96
                        val inBite = hypot(nx - 0.36, ny + 0.04) <= 0.56
                        inOuter && !inBite
                    }
                    IslandShapePreset.ATOLL -> {
                        d in 0.34..0.96
                    }
                    IslandShapePreset.TWIN_ISLES -> {
                        val left = hypot((nx + 0.58) / 0.38, ny / 0.80) <= 0.98
                        val right = hypot((nx - 0.58) / 0.38, ny / 0.80) <= 0.98
                        left || right
                    }
                    IslandShapePreset.HEART -> {
                        // Implicit heart curve scaled neatly to the island grid
                        val hx = nx * 1.25
                        val hy = -ny * 1.25 + 0.12
                        val eq = (hx * hx + hy * hy - 1.0).pow(3) - hx * hx * hy * hy * hy
                        eq <= 0.05
                    }
                }
            }
        }

        val tileMap = mutableMapOf<String, IslandTileEntity>()
        val dirs = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val k = tileKey(x, y)
                val isLand = landGrid[y][x]
                val touchesLand = dirs.any { (dx, dy) ->
                    val nx = x + dx
                    val ny = y + dy
                    nx in 0 until width && ny in 0 until height && landGrid[ny][nx]
                }
                val touchesWater = dirs.any { (dx, dy) ->
                    val nx = x + dx
                    val ny = y + dy
                    nx !in 0 until width || ny !in 0 until height || !landGrid[ny][nx]
                }
                val type = when {
                    isLand && touchesWater -> TileType.SAND
                    isLand -> TileType.GRASS
                    touchesLand -> TileType.WATER
                    else -> TileType.DEEP_WATER
                }
                tileMap[k] = IslandTileEntity(k, x, y, type.name)
            }
        }

        // Add charming signature terraforming accents for each preset
        when (preset) {
            IslandShapePreset.CRESCENT -> {
                val midY = height / 2
                for (x in 2 until (width / 2 - 1)) {
                    val k = tileKey(x, midY)
                    if (tileMap[k]?.tileType == TileType.GRASS.name) {
                        elevations[k] = 1
                        if (x == width / 2 - 2) stairs.add(k)
                    }
                }
            }
            IslandShapePreset.ATOLL -> {
                val midY = height / 2
                for (x in (width / 2 - 1)..(width / 2 + 1)) {
                    val k = tileKey(x, midY)
                    if (isWater(tileMap[k]?.tileType ?: TileType.WATER.name)) {
                        bridges.add(k)
                    }
                }
            }
            IslandShapePreset.TWIN_ISLES -> {
                // Wooden bridge spanning the central channel so villagers stroll between both islands
                val midY = height / 2
                for (x in 2 until (width - 2)) {
                    val k = tileKey(x, midY)
                    if (isWater(tileMap[k]?.tileType ?: TileType.WATER.name)) {
                        bridges.add(k)
                    }
                }
                // Small grassy cliff lookout on the east isle
                val eastX = (width * 3) / 4
                for (dy in -1..0) {
                    val k = tileKey(eastX, midY + dy - 1)
                    if (tileMap[k]?.tileType == TileType.GRASS.name) {
                        elevations[k] = 1
                        if (dy == 0) stairs.add(k)
                    }
                }
            }
            IslandShapePreset.HEART -> {
                val topY = (height / 2) - 1
                val leftX = width / 3
                val rightX = width - 1 - leftX
                listOf(leftX to topY, rightX to topY).forEach { (hx, hy) ->
                    val k = tileKey(hx, hy)
                    if (tileMap[k]?.tileType == TileType.GRASS.name) {
                        elevations[k] = 1
                        stairs.add(k)
                    }
                }
            }
        }

        return ShapePresetResult(
            tiles = tileMap.values.toList(),
            tileElevations = elevations,
            bridgeTiles = bridges,
            stairTiles = stairs
        )
    }

    /**
     * Checks if every placed building/object sits cleanly on dry land; if an island shape preset
     * placed water underneath it, gently shifts it onto the closest valid open land footprint.
     */
    fun relocateObjectsSafely(
        objects: List<PlacedObjectEntity>,
        tiles: List<IslandTileEntity>,
        width: Int,
        height: Int
    ): List<PlacedObjectEntity> {
        val drySet = tiles
            .filter { !isWater(it.tileType) && it.x in 1 until (width - 1) && it.y in 1 until (height - 1) }
            .map { it.x to it.y }
            .toSet()
        if (drySet.isEmpty()) return objects

        val occupied = mutableSetOf<Pair<Int, Int>>()
        fun footprintFits(x: Int, y: Int, sx: Int, sy: Int, requireUnoccupied: Boolean): Boolean {
            for (dy in 0 until sy.coerceAtLeast(1)) {
                for (dx in 0 until sx.coerceAtLeast(1)) {
                    val p = (x + dx) to (y + dy)
                    if (p !in drySet) return false
                    if (requireUnoccupied && p in occupied) return false
                }
            }
            return true
        }
        fun markOccupied(x: Int, y: Int, sx: Int, sy: Int) {
            for (dy in 0 until sy.coerceAtLeast(1)) {
                for (dx in 0 until sx.coerceAtLeast(1)) {
                    occupied.add((x + dx) to (y + dy))
                }
            }
        }

        // Process larger buildings first so cottages get priority spots
        val sorted = objects.sortedByDescending { it.spanX * it.spanY }
        val relocated = mutableMapOf<String, PlacedObjectEntity>()
        sorted.forEach { obj ->
            val sx = obj.spanX.coerceAtLeast(1)
            val sy = obj.spanY.coerceAtLeast(1)
            if (footprintFits(obj.tileX, obj.tileY, sx, sy, requireUnoccupied = true)) {
                markOccupied(obj.tileX, obj.tileY, sx, sy)
                relocated[obj.id] = obj
            } else {
                val best = drySet
                    .filter { (x, y) -> footprintFits(x, y, sx, sy, requireUnoccupied = true) }
                    .minByOrNull { (x, y) -> hypot((x - obj.tileX).toDouble(), (y - obj.tileY).toDouble()) }
                    ?: drySet
                        .filter { (x, y) -> footprintFits(x, y, sx, sy, requireUnoccupied = false) }
                        .minByOrNull { (x, y) -> hypot((x - obj.tileX).toDouble(), (y - obj.tileY).toDouble()) }
                    ?: drySet.minByOrNull { (x, y) -> abs(x - obj.tileX) + abs(y - obj.tileY) }
                    ?: (obj.tileX to obj.tileY)
                markOccupied(best.first, best.second, sx, sy)
                relocated[obj.id] = obj.copy(tileX = best.first, tileY = best.second)
            }
        }
        return objects.map { relocated[it.id] ?: it }
    }

    data class ResizeIslandResult(
        val tiles: List<IslandTileEntity>,
        val objects: List<PlacedObjectEntity>,
        val tileElevations: Map<String, Int>,
        val bridgeTiles: Set<String>,
        val stairTiles: Set<String>,
        val offsetX: Int,
        val offsetY: Int
    )

    /**
     * Centers the existing island inside a new [newWidth] × [newHeight] grid, preserving
     * sculpted terrain, cliffs, bridges, and stairs, and safely relocating any buildings
     * or objects onto dry land when shrinking.
     */
    fun resizeIsland(
        oldWidth: Int,
        oldHeight: Int,
        newWidth: Int,
        newHeight: Int,
        currentTiles: List<IslandTileEntity>,
        currentObjects: List<PlacedObjectEntity>,
        currentElevations: Map<String, Int>,
        currentBridges: Set<String>,
        currentStairs: Set<String>
    ): ResizeIslandResult {
        val offsetX = (newWidth - oldWidth) / 2
        val offsetY = (newHeight - oldHeight) / 2
        val oldMap = currentTiles.associateBy { tileKey(it.x, it.y) }

        val newTiles = mutableListOf<IslandTileEntity>()
        for (y in 0 until newHeight) {
            for (x in 0 until newWidth) {
                val edgeDist = minOf(x, y, newWidth - 1 - x, newHeight - 1 - y)
                val oldKey = tileKey(x - offsetX, y - offsetY)
                val preserved = oldMap[oldKey]
                val type = when {
                    edgeDist == 0 -> TileType.DEEP_WATER.name
                    edgeDist == 1 -> TileType.WATER.name
                    preserved != null -> preserved.tileType
                    edgeDist == 2 -> TileType.SAND.name
                    else -> TileType.GRASS.name
                }
                newTiles += IslandTileEntity(tileKey(x, y), x, y, type)
            }
        }

        val dryTileKeys = newTiles.filter { !isWater(it.tileType) }.map { tileKey(it.x, it.y) }.toSet()
        val waterTileKeys = newTiles.filter { isWater(it.tileType) }.map { tileKey(it.x, it.y) }.toSet()

        fun shiftKey(k: String): String? {
            val parts = k.split("_")
            if (parts.size != 2) return null
            val nx = (parts[0].toIntOrNull() ?: return null) + offsetX
            val ny = (parts[1].toIntOrNull() ?: return null) + offsetY
            return if (nx in 1 until (newWidth - 1) && ny in 1 until (newHeight - 1)) tileKey(nx, ny) else null
        }

        val shiftedElevations = currentElevations.mapNotNull { (k, v) ->
            shiftKey(k)?.takeIf { it in dryTileKeys }?.let { it to v.coerceIn(1, 2) }
        }.toMap()
        val shiftedBridges = currentBridges.mapNotNull { k ->
            shiftKey(k)?.takeIf { it in waterTileKeys }
        }.toSet()
        val shiftedStairs = currentStairs.mapNotNull { k ->
            shiftKey(k)?.takeIf { it in dryTileKeys }
        }.toSet()

        val shiftedRawObjects = currentObjects.map { obj ->
            val maxX = (newWidth - obj.spanX.coerceAtLeast(1) - 1).coerceAtLeast(1)
            val maxY = (newHeight - obj.spanY.coerceAtLeast(1) - 1).coerceAtLeast(1)
            obj.copy(
                tileX = (obj.tileX + offsetX).coerceIn(1, maxX),
                tileY = (obj.tileY + offsetY).coerceIn(1, maxY)
            )
        }
        val safeObjects = relocateObjectsSafely(shiftedRawObjects, newTiles, newWidth, newHeight)

        return ResizeIslandResult(
            tiles = newTiles,
            objects = safeObjects,
            tileElevations = shiftedElevations,
            bridgeTiles = shiftedBridges,
            stairTiles = shiftedStairs,
            offsetX = offsetX,
            offsetY = offsetY
        )
    }
}
