package com.example.data.local

import com.example.data.model.GardenPlot
import com.example.data.model.IslandSlotSummary
import java.io.File

data class IslandSlotSnapshot(
    val slotIndex: Int,
    val name: String,
    val width: Int,
    val height: Int,
    val tiles: List<IslandTileEntity>,
    val objects: List<PlacedObjectEntity>,
    val tileElevations: Map<String, Int> = emptyMap(),
    val bridgeTiles: Set<String> = emptySet(),
    val stairTiles: Set<String> = emptySet(),
    val gardenPlots: List<GardenPlot> = emptyList(),
    val savedAtMs: Long = System.currentTimeMillis()
) {
    fun toSummary(): IslandSlotSummary = IslandSlotSummary(
        slotIndex = slotIndex,
        name = name,
        width = width,
        height = height,
        objectCount = objects.size,
        savedAtMs = savedAtMs
    )
}

/**
 * Persists up to 3 independent island save slots as lightweight JSON files inside filesDir/island_slots.
 */
object IslandSlotStore {
    private const val DIR_NAME = "island_slots"
    private val adapter = SerializationHelper.moshi.adapter(IslandSlotSnapshot::class.java)

    private fun slotFile(filesDir: File, slotIndex: Int): File {
        val dir = File(filesDir, DIR_NAME).apply { mkdirs() }
        return File(dir, "slot_${slotIndex.coerceIn(1, 3)}.json")
    }

    fun saveSlot(filesDir: File, snapshot: IslandSlotSnapshot): Boolean = runCatching {
        slotFile(filesDir, snapshot.slotIndex).writeText(adapter.toJson(snapshot))
        true
    }.getOrDefault(false)

    fun loadSlot(filesDir: File, slotIndex: Int): IslandSlotSnapshot? = runCatching {
        val file = slotFile(filesDir, slotIndex)
        if (!file.exists()) return null
        adapter.fromJson(file.readText())
    }.getOrNull()

    fun listSummaries(filesDir: File): List<IslandSlotSummary> =
        (1..3).mapNotNull { idx -> loadSlot(filesDir, idx)?.toSummary() }

    fun renameSlot(filesDir: File, slotIndex: Int, newName: String): IslandSlotSummary? {
        val clean = newName.trim().take(28).ifBlank { return null }
        val existing = loadSlot(filesDir, slotIndex) ?: return null
        val updated = existing.copy(name = clean, savedAtMs = System.currentTimeMillis())
        return if (saveSlot(filesDir, updated)) updated.toSummary() else null
    }
}
