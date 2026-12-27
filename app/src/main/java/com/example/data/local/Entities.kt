package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pixel_assets")
data class PixelAssetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val width: Int,
    val height: Int,
    val layersJson: String, // JSON array of serialized layers (id, name, visible, encodedPixels)
    val isStarter: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "animation_projects")
data class AnimationProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val width: Int,
    val height: Int,
    val looping: Boolean = true,
    val framesJson: String, // JSON array of serialized frames (id, durationMs, encodedPixels)
    val assignedTargetId: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "characters")
data class CharacterEntity(
    @PrimaryKey val id: String,
    val name: String,
    val pronouns: String,
    val personality: String, // PersonalityTrait name
    val personalityDescription: String,
    val hobbies: String,
    val likes: String,
    val dislikes: String,
    val dialogueStyle: String, // e.g., Warm, Witty, Quiet, Cheerful
    val customLines: String, // newline separated
    val spriteAssetId: String,
    val portraitAssetId: String,
    val hairAssetId: String? = null,
    val outfitAssetId: String? = null,
    val accessoryAssetId: String? = null,
    val idleAnimId: String? = null,
    val walkAnimId: String? = null,
    val talkAnimId: String? = null,
    val homeBuildingId: String? = null,
    val isChild: Boolean = false,
    val parentIdsCsv: String = "",
    val mood: Int = 78, // 0..100
    val birthdayMonth: Int = 0, // 0 unset, 1..12
    val birthdayDay: Int = 0,   // 0 unset, 1..31
    val favoriteBuildingId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "relationships")
data class RelationshipEntity(
    @PrimaryKey val id: String, // sorted "charA_charB"
    val charAId: String,
    val charBId: String,
    val friendship: Int = 15, // 0..100
    val romance: Int = 0, // 0..100
    val status: String = "ACQUAINTANCE", // RelationshipStatus name
    val isArguing: Boolean = false,
    val lastEvent: String = "Just met on the island!",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "life_events")
data class LifeEventEntity(
    @PrimaryKey val id: String,
    val summary: String,
    val iconType: String, // heart, chat, star, home, argument, baby, food, music, gift
    val participantIdsCsv: String,
    val eventCategory: String = "SOCIAL", // SOCIAL, ROMANCE, FAMILY, ARGUMENT, GIFT, MILESTONE
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "island_tiles")
data class IslandTileEntity(
    @PrimaryKey val key: String, // "x_y"
    val x: Int,
    val y: Int,
    val tileType: String // TileType name
)

@Entity(tableName = "placed_objects")
data class PlacedObjectEntity(
    @PrimaryKey val id: String,
    val assetId: String,
    val name: String,
    val category: String,
    val tileX: Int,
    val tileY: Int,
    val spanX: Int = 1,
    val spanY: Int = 1,
    val isBuilding: Boolean = false,
    val customLabel: String = "",
    val roomWallHex: String = "#F4ECE0",
    val roomFloorHex: String = "#C79E73",
    val roomWallAssetId: String? = null,
    val roomFloorAssetId: String? = null
)

@Entity(tableName = "house_interiors")
data class HouseInteriorItemEntity(
    @PrimaryKey val id: String,
    val buildingId: String,
    val assetId: String,
    val name: String,
    val roomX: Int,
    val roomY: Int
)

@Entity(tableName = "self_care_logs")
data class SelfCareLogEntity(
    @PrimaryKey val id: String,
    val categoryId: String, // SelfCareCategoryId name
    val note: String,
    val shellsEarned: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "self_care_configs")
data class SelfCareCategoryConfigEntity(
    @PrimaryKey val categoryId: String,
    val enabled: Boolean = true
)

@Entity(tableName = "custom_self_care_activities")
data class CustomSelfCareActivityEntity(
    @PrimaryKey val id: String,
    val label: String,
    val gentlePrompt: String = "Your pace, your rules.",
    val rewardShells: Int = 15,
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "unlocked_items")
data class UnlockedItemEntity(
    @PrimaryKey val itemId: String,
    val unlockedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "palette_colors")
data class PaletteColorEntity(
    @PrimaryKey val id: String,
    val argb: Int,
    val sortOrder: Int,
    val paletteName: String = "Cozy"
)

@Entity(tableName = "game_settings")
data class GameSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val islandName: String = "Mossy Breeze Isle",
    val gameMode: String = "HYBRID", // SANDBOX, SELF_CARE, HYBRID
    val shells: Int = 180,
    val islandWidth: Int = 16,
    val islandHeight: Int = 12,
    val expansionLevel: Int = 0, // 0..3
    val simulationRunning: Boolean = true,
    val simulationSpeed: Int = 1, // 1 or 2
    val soundEffectsEnabled: Boolean = true,
    val musicEnabled: Boolean = false,
    val reducedMotion: Boolean = false,
    val highContrast: Boolean = false,
    val darkModeSetting: Int = 0, // 0 system, 1 light, 2 dark
    val textScale: Float = 1.0f,
    val starterSeeded: Boolean = false,
    val lightingMode: Int = 0, // 0 auto, 1 day, 2 sunset, 3 evening
    val seasonMode: Int = 0,   // 0 auto, 1 spring, 2 summer, 3 autumn, 4 winter
    val weatherMode: Int = 0   // 0 auto, 1 clear, 2 rain, 3 petals, 4 snow, 5 fireflies
)
