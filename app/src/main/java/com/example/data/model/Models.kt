package com.example.data.model

enum class GameMode(val label: String, val subtitle: String) {
    SANDBOX("Sandbox", "Unlimited freedom, all items open, no self-care needed"),
    SELF_CARE("Self-Care", "Earn cozy shells from optional daily self-care & hobbies"),
    HYBRID("Hybrid", "Enjoy sandbox building alongside optional self-care rewards")
}

enum class AssetCategory(val label: String) {
    CHARACTER_SPRITE("Character"),
    PORTRAIT("Portrait"),
    CLOTHING("Clothing"),
    HAIRSTYLE("Hairstyle"),
    ACCESSORY("Accessory"),
    BUILDING("Building"),
    FURNITURE("Furniture"),
    DECORATION("Decoration"),
    PET("Pet"),
    PLANT("Plant"),
    VEHICLE("Vehicle"),
    ENVIRONMENT("Environment")
}

enum class AnimationCategory(val label: String) {
    IDLE("Idle"),
    WALKING("Walking"),
    TALKING("Talking"),
    SLEEPING("Sleeping"),
    EATING("Eating"),
    DANCING("Dancing"),
    CUSTOM("Custom")
}

enum class TileType(val label: String, val walkable: Boolean) {
    DEEP_WATER("Deep Water", false),
    WATER("Water", false),
    SAND("Sand", true),
    GRASS("Grass", true),
    PATH_STONE("Stone Path", true),
    PATH_DIRT("Dirt Road", true),
    PLAZA("Plaza Tile", true)
}

enum class PersonalityTrait(val label: String, val emoji: String, val description: String) {
    COZY("Cozy", "🍵", "Loves warm tea, quiet rooms, and gentle chats"),
    PLAYFUL("Playful", "🎈", "Always up for games, dancing, and silly jokes"),
    CURIOUS("Curious", "🔍", "Collects shells, explores paths, asks fun questions"),
    GENTLE("Gentle", "🌸", "Kind listener who cheers up friends after arguments"),
    SUNNY("Sunny", "☀️", "Upbeat energy that spreads cheer across the island"),
    SHY("Shy", "🌿", "Prefers small cozy hangouts and thoughtful gifts"),
    BOLD("Bold", "⭐", "Plans community events and builds new ideas"),
    GRUMPY("Grumpy", "☕", "Sweet inside, occasionally needs a calm chat or snack")
}

enum class RelationshipStatus(val label: String, val colorHex: Long) {
    ACQUAINTANCE("Acquaintance", 0xFF7B8C82),
    FRIEND("Friend", 0xFF4F9B66),
    BEST_FRIEND("Best Friend", 0xFF2D8A7B),
    CRUSH("Crush", 0xFFD96C94),
    DATING("Dating", 0xFFE05A7A),
    MARRIED("Married", 0xFFC9445F),
    FAMILY("Family", 0xFFB07834),
    ARGUING("Arguing", 0xFFC95A47)
}

enum class SelfCareCategoryId(
    val label: String,
    val baseReward: Int,
    val gentlePrompt: String,
    val isMedical: Boolean = false
) {
    WALKING("Walking & Movement", 25, "Any gentle movement or stretch counts."),
    WATER("Drinking Water", 10, "A sip or a full glass—staying comfy matters."),
    EATING("Eating a Meal", 15, "Meals, snacks, or a cozy drink all count."),
    MEDICATION("Taking Medication", 15, "Private care note. Never competitive.", isMedical = true),
    HYGIENE("Personal Hygiene", 15, "Washing up, brushing teeth, or resting clean."),
    RESTING("Resting & Breaks", 20, "Naps, quiet breaths, and guilt-free breaks count."),
    HOUSEHOLD("Household Tasks", 20, "Tiny tidies or bigger chores—your pace."),
    APPOINTMENTS("Appointments", 30, "Showing up for yourself deserves kindness."),
    ISLAND_HOBBY("Island Hobby & Art", 20, "Earn shells from drawing, decorating, or chatting!")
}

enum class EditorTool(val label: String) {
    PENCIL("Pencil"),
    ERASER("Eraser"),
    FILL("Fill"),
    LINE("Line"),
    RECTANGLE("Rect"),
    CIRCLE("Circle"),
    EYEDROPPER("Picker"),
    SELECT("Select & Move")
}

enum class MirrorMode(val label: String) {
    OFF("Off"),
    HORIZONTAL("Mirror X"),
    VERTICAL("Mirror Y"),
    BOTH("Mirror XY")
}

enum class DayLightingMode(val id: Int, val label: String) {
    AUTO(0, "Auto"),
    DAY(1, "Day"),
    SUNSET(2, "Sunset"),
    EVENING(3, "Evening")
}

enum class SeasonMode(val id: Int, val label: String, val emoji: String) {
    AUTO(0, "Auto", "🗓️"),
    SPRING(1, "Spring", "🌸"),
    SUMMER(2, "Summer", "☀️"),
    AUTUMN(3, "Autumn", "🍂"),
    WINTER(4, "Winter", "❄️")
}

enum class WeatherMode(val id: Int, val label: String, val emoji: String) {
    AUTO(0, "Auto", "✨"),
    CLEAR(1, "Clear", "☀️"),
    RAIN(2, "Rain", "🌧️"),
    PETALS(3, "Petals", "🌸"),
    SNOW(4, "Snow", "❄️"),
    FIREFLIES(5, "Fireflies", "🪰")
}

enum class CozyGift(
    val id: String,
    val label: String,
    val emoji: String,
    val matchWords: List<String>,
    val friendshipBoost: Int,
    val moodBoost: Int
) {
    WARM_TEA("tea", "Warm Tea", "🍵", listOf("tea", "coffee", "warm", "cozy", "drink"), 10, 12),
    SEA_SHELL("shell", "Sea Shell", "🐚", listOf("shell", "beach", "sea", "ocean", "collect"), 9, 10),
    FLOWER("flower", "Wildflower", "🌼", listOf("flower", "plant", "garden", "bloom", "nature"), 10, 11),
    SWEET_SNACK("snack", "Berry Tart", "🧁", listOf("snack", "cake", "bake", "sweet", "food", "cook"), 11, 13),
    DOODLE("doodle", "Pixel Doodle", "🎨", listOf("art", "draw", "paint", "sketch", "pixel", "doodle"), 12, 12),
    MUSIC_BOX("music", "Melody Card", "🎵", listOf("music", "sing", "dance", "song", "melody"), 10, 11)
}

data class RoomStylePreset(
    val id: String,
    val label: String,
    val hex: String
)

object RoomStylePresets {
    val walls = listOf(
        RoomStylePreset("cream", "Cream", "#F4ECE0"),
        RoomStylePreset("sage", "Sage", "#DCE9DC"),
        RoomStylePreset("blossom", "Blossom", "#F6E2E8"),
        RoomStylePreset("sky", "Cloud Sky", "#DDEBF7"),
        RoomStylePreset("honey", "Honey", "#F5E7C8"),
        RoomStylePreset("dusk", "Twilight", "#3C4663")
    )
    val floors = listOf(
        RoomStylePreset("oak", "Oak Wood", "#C79E73"),
        RoomStylePreset("terracotta", "Terracotta", "#C9856C"),
        RoomStylePreset("tatami", "Tatami", "#C5BE8A"),
        RoomStylePreset("slate", "Soft Slate", "#8A97A6"),
        RoomStylePreset("birch", "Birch", "#DFC6A6"),
        RoomStylePreset("checker", "Cafe Tile", "#B8B2A6")
    )
}

data class IslandFestival(
    val month: Int,
    val day: Int,
    val title: String,
    val emoji: String,
    val description: String
)

object IslandFestivals {
    val all = listOf(
        IslandFestival(3, 21, "Blossom Picnic Day", "🌸", "Share snacks under drifting spring petals."),
        IslandFestival(6, 21, "Midsummer Lantern Night", "🏮", "Warm lights and fireflies along the shore."),
        IslandFestival(9, 22, "Harvest Tea Gathering", "🍂", "Cozy cups of tea beneath golden leaves."),
        IslandFestival(12, 21, "Frost Lights Festival", "❄️", "Snowflakes and glowing cottages after dusk.")
    )
}

data class PixelLayer(
    val id: String,
    val name: String,
    val visible: Boolean = true,
    val pixels: IntArray,
    val opacity: Float = 1.0f
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PixelLayer) return false
        return id == other.id &&
            name == other.name &&
            visible == other.visible &&
            opacity == other.opacity &&
            pixels.contentEquals(other.pixels)
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + name.hashCode()
        result = 31 * result + visible.hashCode()
        result = 31 * result + opacity.hashCode()
        result = 31 * result + pixels.contentHashCode()
        return result
    }
}

data class PixelAsset(
    val id: String,
    val name: String,
    val category: AssetCategory,
    val width: Int,
    val height: Int,
    val layers: List<PixelLayer>,
    val isStarter: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

data class AnimationFrame(
    val id: String,
    val durationMs: Int = 220,
    val pixels: IntArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AnimationFrame) return false
        return id == other.id && durationMs == other.durationMs && pixels.contentEquals(other.pixels)
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + durationMs
        result = 31 * result + pixels.contentHashCode()
        return result
    }
}

data class AnimationProject(
    val id: String,
    val name: String,
    val category: AnimationCategory,
    val width: Int,
    val height: Int,
    val looping: Boolean = true,
    val frames: List<AnimationFrame>,
    val assignedTargetId: String? = null, // characterId or assetId
    val updatedAt: Long = System.currentTimeMillis()
)

data class ShopItem(
    val id: String,
    val assetId: String,
    val name: String,
    val category: AssetCategory,
    val price: Int,
    val description: String
)

data class PlacedObject(
    val id: String,
    val assetId: String,
    val name: String,
    val category: AssetCategory,
    val tileX: Int,
    val tileY: Int,
    val spanX: Int = 1,
    val spanY: Int = 1,
    val isBuilding: Boolean = false,
    val residentIds: List<String> = emptyList(),
    val customLabel: String = ""
)

data class IslandCharacterState(
    val characterId: String,
    val x: Float,
    val y: Float,
    val targetX: Float,
    val targetY: Float,
    val facingLeft: Boolean = false,
    val activity: String = "Strolling",
    val bubbleText: String? = null,
    val bubbleIcon: String? = null, // heart, chat, music, sleep, angry, star, food
    val bubbleUntilMs: Long = 0L,
    val animPhase: Int = 0,
    val isSleeping: Boolean = false,
    val sleepingBedId: String? = null,
    val insideBuildingId: String? = null,
    val insideUntilMs: Long = 0L,
    val pendingEnterBuildingId: String? = null,
    val pathWaypoints: List<PixelPoint> = emptyList()
)

private val BED_WORD_REGEX = Regex("\\b(bed|beds|futon|cot|hammock)\\b", RegexOption.IGNORE_CASE)

fun isBedItem(name: String, assetId: String): Boolean {
    if (assetId == "asset_furn_bed") return true
    val lowerName = name.lowercase()
    if (lowerName.contains("flower bed") || lowerName.contains("flowerbed") || lowerName.contains("bedside")) {
        return false
    }
    if (BED_WORD_REGEX.containsMatchIn(lowerName)) return true
    val lowerId = assetId.lowercase()
    return lowerId.contains("_bed") || lowerId.contains("futon") || lowerId.contains("hammock")
}

private val SEAT_WORD_REGEX = Regex("\\b(chair|chairs|sofa|couch|bench|stool|seat|armchair)\\b", RegexOption.IGNORE_CASE)
private val TABLE_WORD_REGEX = Regex("\\b(table|desk|counter|cafe|bistro|picnic)\\b", RegexOption.IGNORE_CASE)
private val LAMP_WORD_REGEX = Regex("\\b(lamp|lantern|light|torch)\\b", RegexOption.IGNORE_CASE)

fun isSeatItem(name: String, assetId: String): Boolean =
    SEAT_WORD_REGEX.containsMatchIn(name) || SEAT_WORD_REGEX.containsMatchIn(assetId.replace('_', ' '))

fun isTableItem(name: String, assetId: String): Boolean =
    TABLE_WORD_REGEX.containsMatchIn(name) || TABLE_WORD_REGEX.containsMatchIn(assetId.replace('_', ' '))

fun isLampItem(name: String, assetId: String): Boolean =
    LAMP_WORD_REGEX.containsMatchIn(name) || LAMP_WORD_REGEX.containsMatchIn(assetId.replace('_', ' '))

const val ART_STUDIO_BUILDING_ASSET_ID = "asset_bld_studio"
const val ART_STUDIO_SHOP_ID = "shop_studio"
const val PIXEL_EASEL_ASSET_ID = "asset_furn_easel"
const val PIXEL_EASEL_SHOP_ID = "shop_easel"

fun isArtStudioBuilding(assetId: String): Boolean =
    assetId == ART_STUDIO_BUILDING_ASSET_ID

fun isEaselItem(assetId: String): Boolean =
    assetId == PIXEL_EASEL_ASSET_ID

/** Extracts the base building object ID from either a 1F ID or multi-floor key (`id::FLOOR`). */
fun baseBuildingIdFromStorageKey(storageKey: String): String =
    storageKey.substringBefore("::")

fun canPurchaseEasel(isArtStudioUnlocked: Boolean, isSandbox: Boolean): Boolean =
    isSandbox || isArtStudioUnlocked

fun canPlaceEaselOnIsland(assetId: String): Boolean =
    !isEaselItem(assetId)

fun canPlaceEaselInBuilding(
    buildingAssetId: String?,
    isEaselUnlocked: Boolean,
    isSandbox: Boolean
): Boolean = buildingAssetId != null &&
    isArtStudioBuilding(buildingAssetId) &&
    (isSandbox || isEaselUnlocked)

fun canOpenPixelMatchFromEasel(
    buildingAssetId: String?,
    itemAssetId: String,
    isArtStudioUnlocked: Boolean,
    isEaselUnlocked: Boolean,
    isSandbox: Boolean
): Boolean = (isSandbox || (isArtStudioUnlocked && isEaselUnlocked)) &&
    buildingAssetId != null &&
    isArtStudioBuilding(buildingAssetId) &&
    isEaselItem(itemAssetId)

data class PetWanderState(
    val objectId: String,
    val x: Float,
    val y: Float,
    val targetX: Float,
    val targetY: Float,
    val facingLeft: Boolean = false,
    val isNapping: Boolean = false,
    val followingCharId: String? = null
)

data class BeachShell(
    val id: String,
    val tileX: Int,
    val tileY: Int,
    val reward: Int = 5
)

data class DailyTaskDef(
    val id: String,
    val title: String,
    val emoji: String,
    val rewardShells: Int = 10
)

object DailyTasksCatalog {
    val all = listOf(
        DailyTaskDef("collect_shell", "Pick up a shiny beach shell", "🐚", 10),
        DailyTaskDef("chat_or_gift", "Chat, gift, or hang out with an islander", "💬", 10),
        DailyTaskDef("create_studio", "Save art, animation, or 8-bit music", "🎨", 10),
        DailyTaskDef("cozy_rest", "Tuck someone into bed or share a cafe meal", "☕", 10)
    )
}

data class SavedPostcard(
    val id: String,
    val caption: String,
    val season: String,
    val weather: String,
    val lighting: String,
    val fileName: String,
    val createdAt: Long = System.currentTimeMillis()
)

enum class BuildingFloor(val shortLabel: String, val displayLabel: String) {
    BASEMENT("B", "Basement"),
    MAIN_1F("1F", "1F Main"),
    SECOND_2F("2F", "2F Upstairs"),
    LOFT("Loft", "Loft");

    /** Keeps 1F mapped to the bare buildingId for 100% backward compatibility with existing saves. */
    fun storageKey(buildingId: String): String =
        if (this == MAIN_1F) buildingId else "${buildingId}::$name"
}

enum class FloorPlanBrush(val label: String) {
    OPEN("Floor"),
    CUTOUT("Cutout"),
    WALL("Wall")
}

enum class FloorPlanPreset(val label: String, val description: String) {
    RECTANGLE("Open", "Classic full room"),
    L_SHAPE("L-Shape", "Winged L-shaped layout"),
    LOFT_ALCOVE("Alcove", "Cozy divided sleeping nook"),
    CROSS_HALL("Cross", "Clipped-corner cross hall"),
    COURTYARD("Divider", "Central partition wall");

    /** Returns (cutoutCells, wallCells) formatted as "x_y" for the given grid size. */
    fun buildMask(cols: Int, rows: Int): Pair<Set<String>, Set<String>> {
        val cutouts = mutableSetOf<String>()
        val walls = mutableSetOf<String>()
        when (this) {
            RECTANGLE -> Unit
            L_SHAPE -> {
                val cutW = if (cols >= 10) 3 else 2
                for (y in 0..1) {
                    for (x in (cols - cutW) until cols) {
                        cutouts.add("${x}_${y}")
                    }
                }
            }
            LOFT_ALCOVE -> {
                val divX = (cols / 2) - 1
                for (y in 0 until (rows - 2)) {
                    if (y != rows - 3) walls.add("${divX}_${y}")
                }
                cutouts.add("0_0")
                cutouts.add("${cols - 1}_0")
            }
            CROSS_HALL -> {
                cutouts.add("0_0")
                cutouts.add("${cols - 1}_0")
                cutouts.add("0_${rows - 1}")
                cutouts.add("${cols - 1}_${rows - 1}")
                if (cols >= 10) {
                    cutouts.add("1_0")
                    cutouts.add("${cols - 2}_0")
                }
            }
            COURTYARD -> {
                val cx = cols / 2
                walls.add("${cx}_2")
                if (cx - 1 >= 1) walls.add("${cx - 1}_2")
                if (rows >= 7) {
                    walls.add("${cx}_3")
                    if (cx - 1 >= 1) walls.add("${cx - 1}_3")
                }
            }
        }
        return cutouts to walls
    }
}

data class FloorConfig(
    val isExpanded: Boolean = false,
    val wallHex: String? = null,
    val floorHex: String? = null,
    val wallAssetId: String? = null,
    val floorAssetId: String? = null,
    val cutoutCells: Set<String> = emptySet(),
    val wallCells: Set<String> = emptySet()
)

data class BuildingFloorsState(
    val enabledFloors: List<String> = listOf(BuildingFloor.MAIN_1F.name),
    val configs: Map<String, FloorConfig> = emptyMap()
) {
    fun orderedFloors(): List<BuildingFloor> {
        val set = enabledFloors.mapNotNull { runCatching { BuildingFloor.valueOf(it) }.getOrNull() }.toMutableSet()
        set.add(BuildingFloor.MAIN_1F)
        return BuildingFloor.entries.filter { it in set }
    }

    fun configFor(floor: BuildingFloor): FloorConfig = configs[floor.name] ?: FloorConfig()
}

enum class IslandSizePreset(
    val label: String,
    val width: Int,
    val height: Int,
    val emoji: String,
    val subtitle: String
) {
    TINY("Small", 12, 9, "🪨", "Compact small hideaway"),
    COZY("Cozy", 16, 12, "🌿", "Classic starter island"),
    MEDIUM("Medium", 22, 16, "🏡", "Roomy village & gardens"),
    LARGE("Large", 28, 21, "🌴", "Spacious resort island"),
    HUGE("Huge", 36, 26, "🗺️", "Massive town & coastlines");

    val sizeLabel: String get() = "${width}×${height}"
}

enum class IslandShapePreset(val label: String, val emoji: String, val subtitle: String) {
    CRESCENT("Crescent", "🌙", "Curved moon bay wrapped around a calm lagoon"),
    ATOLL("Atoll", "🏝️", "Ring island enclosing a sparkling central pool"),
    TWIN_ISLES("Twin Isles", "🌉", "Two cozy shores linked by a wooden bridge"),
    HEART("Heart", "💗", "Romantic heart-shaped cove with cliff overlooks")
}

enum class TerraformBrush(val label: String, val emoji: String, val tileType: TileType? = null) {
    WATER("Water", "💧", TileType.WATER),
    SAND("Sand", "🏖️", TileType.SAND),
    GRASS("Grass", "🌿", TileType.GRASS),
    PATH_STONE("Stone", "🪨", TileType.PATH_STONE),
    PATH_DIRT("Dirt", "🟫", TileType.PATH_DIRT),
    PLAZA("Plaza", "🧱", TileType.PLAZA),
    RAISE_CLIFF("Raise Cliff", "⛰️"),
    LOWER_CLIFF("Lower Cliff", "↘️"),
    CARVE_RIVER("River", "🌊"),
    STAIR_RAMP("Stair", "🪜"),
    WOOD_BRIDGE("Bridge", "🌉")
}

data class PixelPoint(val x: Int, val y: Int)

data class PixelRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = (right - left + 1).coerceAtLeast(0)
    val height: Int get() = (bottom - top + 1).coerceAtLeast(0)
    fun contains(x: Int, y: Int): Boolean = x in left..right && y in top..bottom
}

data class ExportedCharacterBundle(
    val formatVersion: Int = 1,
    val name: String,
    val pronouns: String,
    val personality: String,
    val personalityDescription: String,
    val hobbies: String,
    val likes: String,
    val dislikes: String,
    val dialogueStyle: String,
    val customLines: String,
    val spriteAssetBase64: String? = null,
    val spriteWidth: Int = 16,
    val spriteHeight: Int = 16,
    val portraitAssetBase64: String? = null,
    val portraitWidth: Int = 16,
    val portraitHeight: Int = 16
)

data class FullBackupBundle(
    val formatVersion: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val appName: String = "Pixel Island",
    val assetsJson: String,
    val animationsJson: String,
    val charactersJson: String,
    val relationshipsJson: String,
    val lifeEventsJson: String,
    val tilesJson: String,
    val placedObjectsJson: String,
    val interiorsJson: String,
    val selfCareLogsJson: String,
    val selfCareConfigsJson: String,
    val unlockedItemsJson: String,
    val settingsJson: String,
    val paletteJson: String,
    val customSelfCareJson: String = "[]",
    val chipLibraryJson: String = "",
    val islandExtrasJson: String = ""
)
