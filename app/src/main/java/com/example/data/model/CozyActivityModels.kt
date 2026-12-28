package com.example.data.model

enum class VillagerJob(
    val label: String,
    val emoji: String,
    val description: String,
    val bubbleText: String
) {
    NONE("No Job", "🌿", "Wanders freely across the island", ""),
    BAKER("Baker", "🥐", "Loves baking warm treats near the café", "Fresh loaves! 🥐"),
    GARDENER("Gardener", "🌻", "Tends flowers, berries, and veggies", "Watering sprouts! 🌻"),
    MUSICIAN("Musician", "🎵", "Plays cozy melodies around the plaza", "Tuning a melody 🎵"),
    FISHER("Fisher", "🎣", "Relaxes by rivers, ponds, and the shore", "Waiting for a bite 🎣"),
    CARPENTER("Carpenter", "🔨", "Fixes bridges, stairs, and cozy homes", "Measuring boards 🔨"),
    BARISTA("Barista", "☕", "Brews warm tea and coffee at tables", "Warm cup ready ☕");

    companion object {
        fun fromName(raw: String?): VillagerJob =
            if (raw.isNullOrBlank()) NONE else entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class FishWaterKind(val label: String) {
    RIVER_POND("River / Pond"),
    OCEAN("Ocean Coast")
}

enum class FishSpecies(
    val id: String,
    val label: String,
    val emoji: String,
    val waterKind: FishWaterKind,
    val rarity: String,
    val shellValue: Int,
    val pantryKey: String,
    val minCm: Float,
    val maxCm: Float
) {
    RIVER_MINNOW("river_minnow", "River Minnow", "🐟", FishWaterKind.RIVER_POND, "Common", 8, "fish_minnow", 5f, 11f),
    SUNFISH("sunfish", "Sunfish", "🐟", FishWaterKind.RIVER_POND, "Common", 10, "fish_sunfish", 10f, 22f),
    MOSS_LOACH("moss_loach", "Moss Loach", "〰️", FishWaterKind.RIVER_POND, "Common", 11, "fish_loach", 12f, 24f),
    KOI("koi", "Island Koi", "🐠", FishWaterKind.RIVER_POND, "Uncommon", 18, "fish_koi", 26f, 52f),
    LOTUS_CARP("lotus_carp", "Lotus Carp", "🪷", FishWaterKind.RIVER_POND, "Uncommon", 20, "fish_lotus_carp", 28f, 56f),
    MOON_TROUT("moon_trout", "Moon Trout", "🌙", FishWaterKind.RIVER_POND, "Rare", 28, "fish_moon_trout", 32f, 64f),
    FIREFLY_PERCH("firefly_perch", "Firefly Perch", "✨", FishWaterKind.RIVER_POND, "Rare", 30, "fish_firefly_perch", 20f, 40f),
    GOLDEN_CARP("golden_carp", "Golden Carp", "🏆", FishWaterKind.RIVER_POND, "Rare", 35, "fish_golden_carp", 42f, 78f),
    BLUE_SARDINE("sardine", "Coast Sardine", "🐟", FishWaterKind.OCEAN, "Common", 10, "fish_sardine", 11f, 21f),
    STARFISH("starfish", "Rosy Starfish", "⭐", FishWaterKind.OCEAN, "Uncommon", 18, "fish_starfish", 9f, 20f),
    SHELL_CRAB("shell_crab", "Shell Crab", "🦀", FishWaterKind.OCEAN, "Uncommon", 20, "fish_crab", 10f, 22f)
}

data class FishCatchResult(
    val species: FishSpecies,
    val sizeCm: Float,
    val isNewRecord: Boolean,
    val isPerfect: Boolean,
    val bonusShells: Int,
    val totalShells: Int
)

enum class CropType(
    val id: String,
    val label: String,
    val seedEmoji: String,
    val sproutEmoji: String,
    val ripeEmoji: String,
    val growthMs: Long,
    val sellValue: Int,
    val pantryKey: String
) {
    WILDFLOWER("wildflower", "Wildflower", "🌱", "🌿", "🌼", 35_000L, 12, "crop_wildflower"),
    BERRY("berry", "Sweet Berry", "🌱", "🪴", "🫐", 45_000L, 16, "crop_berry"),
    CARROT("carrot", "Crisp Carrot", "🌱", "🌿", "🥕", 50_000L, 18, "crop_carrot"),
    STRAWBERRY("strawberry", "Strawberry", "🌱", "🌿", "🍓", 60_000L, 22, "crop_strawberry"),
    SUNFLOWER("sunflower", "Sunflower", "🌱", "🌿", "🌻", 55_000L, 20, "crop_sunflower"),
    PUMPKIN("pumpkin", "Cozy Pumpkin", "🌱", "🪴", "🎃", 75_000L, 28, "crop_pumpkin")
}

data class GardenPlot(
    val id: String,
    val tileX: Int,
    val tileY: Int,
    val cropTypeName: String,
    val plantedAtMs: Long,
    val watered: Boolean = false
) {
    val cropType: CropType
        get() = runCatching { CropType.valueOf(cropTypeName) }.getOrDefault(CropType.WILDFLOWER)
}

enum class CozyRecipe(
    val id: String,
    val label: String,
    val emoji: String,
    val description: String,
    val ingredients: Map<String, Int>,
    val outputKey: String,
    val shellReward: Int,
    val friendshipBoost: Int,
    val moodBoost: Int
) {
    BERRY_TART(
        "berry_tart", "Berry Tart", "🧁", "Sweet island pastry",
        mapOf("crop_berry" to 1, "crop_wildflower" to 1),
        "dish_berry_tart", 25, 14, 15
    ),
    GRILLED_FISH(
        "grilled_fish", "Cozy Grilled Fish", "🍽️", "Warm grilled river or coast catch",
        mapOf("any_fish" to 1),
        "dish_grilled_fish", 22, 12, 14
    ),
    FLOWER_TEA(
        "flower_tea", "Flower Tea", "🍵", "Fragrant cup for calm afternoons",
        mapOf("crop_wildflower" to 1),
        "dish_flower_tea", 18, 10, 12
    ),
    GARDEN_SOUP(
        "garden_soup", "Garden Soup", "🍲", "Hearty carrot and pumpkin bowl",
        mapOf("crop_carrot" to 1, "crop_pumpkin" to 1),
        "dish_garden_soup", 38, 18, 18
    ),
    SUNNY_BOUQUET(
        "sunny_bouquet", "Sunny Bouquet", "💐", "Bright gift wrapped with a shell",
        mapOf("crop_sunflower" to 1, "shell" to 1),
        "craft_bouquet", 32, 16, 15
    ),
    SHELL_CHIME(
        "shell_chime", "Shell Chime", "🎐", "Soft ocean breeze wind chime",
        mapOf("shell" to 2),
        "craft_shell_chime", 28, 14, 14
    ),
    STRAWBERRY_JAM(
        "strawberry_jam", "Strawberry Jam", "🍓", "Sweet jar to share with friends",
        mapOf("crop_strawberry" to 2),
        "dish_jam", 36, 18, 16
    )
}

object PantryLabels {
    val entries: Map<String, Pair<String, String>> = buildMap {
        put("shell", "Sea Shell" to "🐚")
        FishSpecies.entries.forEach { put(it.pantryKey, it.label to it.emoji) }
        CropType.entries.forEach { put(it.pantryKey, it.label to it.ripeEmoji) }
        CozyRecipe.entries.forEach { put(it.outputKey, it.label to it.emoji) }
    }

    fun labelFor(key: String): String = entries[key]?.first ?: key
    fun emojiFor(key: String): String = entries[key]?.second ?: "🎁"
    fun isFishKey(key: String): Boolean = key.startsWith("fish_")
}

data class WallPoster(
    val id: String,
    val floorStorageKey: String,
    val postcardId: String,
    val slotIndex: Int // 0, 1, 2 along the back wall
)

data class IslandSlotSummary(
    val slotIndex: Int,
    val name: String,
    val width: Int,
    val height: Int,
    val objectCount: Int,
    val savedAtMs: Long = System.currentTimeMillis()
)

data class BoardEventItem(
    val id: String,
    val title: String,
    val emoji: String,
    val dateLabel: String,
    val subtitle: String,
    val daysAway: Int,
    val isBirthday: Boolean = false
)
