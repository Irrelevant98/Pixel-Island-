package com.example.data.local

import com.example.data.model.GardenPlot
import com.example.data.model.IslandSlotSummary
import com.example.security.SecurityGuards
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
    fun isValid(): Boolean =
        slotIndex in 1..3 &&
            width in 8..64 &&
            height in 8..64 &&
            tiles.isNotEmpty() &&
            tiles.size <= SecurityGuards.MAX_BACKUP_ENTITIES_PER_TABLE &&
            objects.size <= SecurityGuards.MAX_BACKUP_ENTITIES_PER_TABLE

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
 * Persists up to 3 independent island save slots as JSON files inside filesDir/island_slots
 * using canonical path confinement, bounded reads, and atomic writes.
 */
object IslandSlotStore {
    private const val DIR_NAME = "island_slots"
    private val adapter = SerializationHelper.moshi.adapter(IslandSlotSnapshot::class.java)

    private fun slotFile(filesDir: File, slotIndex: Int): File? {
        val dir = File(filesDir, DIR_NAME).apply { mkdirs() }
        val fileName = "slot_${slotIndex.coerceIn(1, 3)}.json"
        return SecurityGuards.resolveConfinedFile(dir, fileName)
    }

    fun saveSlot(filesDir: File, snapshot: IslandSlotSnapshot): Boolean {
        if (!snapshot.isValid()) return false
        val target = slotFile(filesDir, snapshot.slotIndex) ?: return false
        val sanitized = snapshot.copy(name = SecurityGuards.clampText(snapshot.name, 28).ifBlank { "Island Slot ${snapshot.slotIndex}" })
        return SecurityGuards.writeTextAtomic(target, adapter.toJson(sanitized))
    }

    fun loadSlot(filesDir: File, slotIndex: Int): IslandSlotSnapshot? {
        val file = slotFile(filesDir, slotIndex) ?: return null
        val text = SecurityGuards.readLocalTextSafely(file, SecurityGuards.MAX_LOCAL_STORE_BYTES) ?: return null
        return runCatching {
            val snap = adapter.fromJson(text) ?: return@runCatching null
            if (snap.isValid()) snap else null
        }.getOrNull()
    }

    fun listSummaries(filesDir: File): List<IslandSlotSummary> =
        (1..3).mapNotNull { idx -> loadSlot(filesDir, idx)?.toSummary() }

    fun renameSlot(filesDir: File, slotIndex: Int, newName: String): IslandSlotSummary? {
        val clean = SecurityGuards.clampText(newName, 28).ifBlank { return null }
        val existing = loadSlot(filesDir, slotIndex) ?: return null
        val updated = existing.copy(name = clean, savedAtMs = System.currentTimeMillis())
        return if (saveSlot(filesDir, updated)) updated.toSummary() else null
    }
}
