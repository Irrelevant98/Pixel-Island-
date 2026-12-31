package com.example.data.repository

import com.example.audio.ChipTrackStore
import com.example.data.local.AnimationProjectEntity
import com.example.data.local.CharacterEntity
import com.example.data.local.CustomSelfCareActivityEntity
import com.example.data.local.GameSettingsEntity
import com.example.data.local.HouseInteriorItemEntity
import com.example.data.local.IslandExtrasState
import com.example.data.local.IslandTileEntity
import com.example.data.local.LifeEventEntity
import com.example.data.local.PaletteColorEntity
import com.example.data.local.PixelAssetEntity
import com.example.data.local.PlacedObjectEntity
import com.example.data.local.RelationshipEntity
import com.example.data.local.SelfCareCategoryConfigEntity
import com.example.data.local.SelfCareLogEntity
import com.example.data.local.SerializationHelper
import com.example.data.local.UnlockedItemEntity
import com.example.data.model.ExportedCharacterBundle
import com.example.data.model.FullBackupBundle
import com.example.security.SecurityGuards

/** Validated, pre-parsed snapshot of a full backup ready for a single atomic Room transaction. */
data class ValidatedFullBackup(
    val assets: List<PixelAssetEntity>,
    val animations: List<AnimationProjectEntity>,
    val characters: List<CharacterEntity>,
    val relationships: List<RelationshipEntity>,
    val lifeEvents: List<LifeEventEntity>,
    val tiles: List<IslandTileEntity>,
    val placedObjects: List<PlacedObjectEntity>,
    val interiors: List<HouseInteriorItemEntity>,
    val selfCareLogs: List<SelfCareLogEntity>,
    val selfCareConfigs: List<SelfCareCategoryConfigEntity>,
    val customSelfCareActivities: List<CustomSelfCareActivityEntity>,
    val unlockedItems: List<UnlockedItemEntity>,
    val palette: List<PaletteColorEntity>,
    val settings: GameSettingsEntity,
    val chipLibraryJson: String,
    val islandExtrasJson: String
)

sealed class BackupValidationResult {
    data class Valid(val backup: ValidatedFullBackup) : BackupValidationResult()
    data class Invalid(val reason: String) : BackupValidationResult()
}

sealed class BackupRestoreResult {
    data class Success(val chipLibraryJson: String, val islandExtrasJson: String) : BackupRestoreResult()
    data class Failure(val reason: String) : BackupRestoreResult()
}

sealed class CharacterBundleValidationResult {
    data class Valid(val bundle: ExportedCharacterBundle) : CharacterBundleValidationResult()
    data class Invalid(val reason: String) : CharacterBundleValidationResult()
}

/**
 * Validates full island backups and character export bundles before any existing
 * player data or local files are touched.
 */
object BackupValidator {
    private val supportedBackupVersions = 1..2
    private val supportedCharacterVersions = 1..2
    private val rawExtrasAdapter = SerializationHelper.moshi.adapter(IslandExtrasState::class.java)

    fun validateFullBackup(json: String): BackupValidationResult {
        if (json.isBlank()) {
            return BackupValidationResult.Invalid("Backup file is empty.")
        }
        if (json.length.toLong() > SecurityGuards.MAX_BACKUP_JSON_BYTES) {
            return BackupValidationResult.Invalid("Backup file exceeds the maximum allowed size.")
        }
        val bundle: FullBackupBundle = try {
            SerializationHelper.backupAdapter.fromJson(json)
                ?: return BackupValidationResult.Invalid("Backup file could not be read.")
        } catch (_: Exception) {
            return BackupValidationResult.Invalid("Backup file is not valid JSON.")
        }

        if (bundle.formatVersion !in supportedBackupVersions) {
            return BackupValidationResult.Invalid("Unsupported backup format version (${bundle.formatVersion}).")
        }
        if (!bundle.appName.trim().equals("Pixel Island", ignoreCase = true)) {
            return BackupValidationResult.Invalid("This file is not a Pixel Island backup.")
        }

        return try {
            val assets: List<PixelAssetEntity> =
                SerializationHelper.parseJsonListStrict(bundle.assetsJson, "assets")
            val animations: List<AnimationProjectEntity> =
                SerializationHelper.parseJsonListStrict(bundle.animationsJson, "animations")
            val chars: List<CharacterEntity> =
                SerializationHelper.parseJsonListStrict(bundle.charactersJson, "characters")
            val rels: List<RelationshipEntity> =
                SerializationHelper.parseJsonListStrict(bundle.relationshipsJson, "relationships")
            val events: List<LifeEventEntity> =
                SerializationHelper.parseJsonListStrict(bundle.lifeEventsJson, "lifeEvents")
            val tiles: List<IslandTileEntity> =
                SerializationHelper.parseJsonListStrict(bundle.tilesJson, "tiles")
            val objs: List<PlacedObjectEntity> =
                SerializationHelper.parseJsonListStrict(bundle.placedObjectsJson, "placedObjects")
            val interiors: List<HouseInteriorItemEntity> =
                SerializationHelper.parseJsonListStrict(bundle.interiorsJson, "interiors")
            val logs: List<SelfCareLogEntity> =
                SerializationHelper.parseJsonListStrict(bundle.selfCareLogsJson, "selfCareLogs")
            val configs: List<SelfCareCategoryConfigEntity> =
                SerializationHelper.parseJsonListStrict(bundle.selfCareConfigsJson, "selfCareConfigs")
            val customActivities: List<CustomSelfCareActivityEntity> =
                if (bundle.customSelfCareJson.isBlank()) {
                    if (bundle.formatVersion >= 2) {
                        return BackupValidationResult.Invalid("Backup section 'customSelfCare' is missing.")
                    }
                    emptyList()
                } else {
                    SerializationHelper.parseJsonListStrict(bundle.customSelfCareJson, "customSelfCare")
                }
            val unlocked: List<UnlockedItemEntity> =
                SerializationHelper.parseJsonListStrict(bundle.unlockedItemsJson, "unlockedItems")
            val palette: List<PaletteColorEntity> =
                SerializationHelper.parseJsonListStrict(bundle.paletteJson, "palette")
            val settings: GameSettingsEntity =
                SerializationHelper.parseJsonObjStrict(bundle.settingsJson, "settings")

            if (tiles.isEmpty()) {
                return BackupValidationResult.Invalid("Backup is incomplete: island tiles are missing.")
            }
            if (settings.islandWidth !in SecurityGuards.MIN_PIXEL_GRID_DIM..SecurityGuards.MAX_PIXEL_GRID_DIM ||
                settings.islandHeight !in SecurityGuards.MIN_PIXEL_GRID_DIM..SecurityGuards.MAX_PIXEL_GRID_DIM
            ) {
                return BackupValidationResult.Invalid("Backup contains invalid island dimensions.")
            }
            for (asset in assets) {
                if (asset.width !in SecurityGuards.MIN_PIXEL_GRID_DIM..SecurityGuards.MAX_PIXEL_GRID_DIM ||
                    asset.height !in SecurityGuards.MIN_PIXEL_GRID_DIM..SecurityGuards.MAX_PIXEL_GRID_DIM
                ) {
                    return BackupValidationResult.Invalid("Backup contains an asset with invalid dimensions.")
                }
            }
            for (anim in animations) {
                if (anim.width !in SecurityGuards.MIN_PIXEL_GRID_DIM..SecurityGuards.MAX_PIXEL_GRID_DIM ||
                    anim.height !in SecurityGuards.MIN_PIXEL_GRID_DIM..SecurityGuards.MAX_PIXEL_GRID_DIM
                ) {
                    return BackupValidationResult.Invalid("Backup contains an animation with invalid dimensions.")
                }
            }

            if (bundle.chipLibraryJson.isNotBlank()) {
                if (bundle.chipLibraryJson.length.toLong() > SecurityGuards.MAX_LOCAL_STORE_BYTES) {
                    return BackupValidationResult.Invalid("Backup music library exceeds maximum allowed size.")
                }
                if (ChipTrackStore.importJson(bundle.chipLibraryJson) == null) {
                    return BackupValidationResult.Invalid("Backup music library is corrupted.")
                }
            }

            if (bundle.islandExtrasJson.isNotBlank()) {
                if (bundle.islandExtrasJson.length.toLong() > SecurityGuards.MAX_LOCAL_STORE_BYTES) {
                    return BackupValidationResult.Invalid("Backup island extras exceed maximum allowed size.")
                }
                val rawExtras = try {
                    rawExtrasAdapter.fromJson(bundle.islandExtrasJson)
                } catch (_: Exception) {
                    null
                } ?: return BackupValidationResult.Invalid("Backup island extras are corrupted.")

                for (card in rawExtras.postcards) {
                    if (!SecurityGuards.isSafePostcardFileName(card.fileName)) {
                        return BackupValidationResult.Invalid("Backup rejected due to an invalid postcard filename.")
                    }
                }
            }

            val sanitizedChars = chars.map {
                it.copy(
                    name = SecurityGuards.clampText(it.name, SecurityGuards.MAX_NAME_LEN).ifBlank { "Islander" },
                    pronouns = SecurityGuards.clampText(it.pronouns, 32).ifBlank { "they/them" },
                    personalityDescription = SecurityGuards.clampText(it.personalityDescription, SecurityGuards.MAX_TEXT_FIELD_LEN),
                    customLines = SecurityGuards.clampText(it.customLines, SecurityGuards.MAX_TEXT_FIELD_LEN)
                )
            }
            val sanitizedSettings = settings.copy(
                islandName = SecurityGuards.clampText(settings.islandName, SecurityGuards.MAX_NAME_LEN)
                    .ifBlank { "Mossy Breeze Isle" },
                starterSeeded = true
            )

            BackupValidationResult.Valid(
                ValidatedFullBackup(
                    assets = assets,
                    animations = animations,
                    characters = sanitizedChars,
                    relationships = rels,
                    lifeEvents = events,
                    tiles = tiles,
                    placedObjects = objs,
                    interiors = interiors,
                    selfCareLogs = logs,
                    selfCareConfigs = configs,
                    customSelfCareActivities = customActivities,
                    unlockedItems = unlocked,
                    palette = palette,
                    settings = sanitizedSettings,
                    chipLibraryJson = bundle.chipLibraryJson,
                    islandExtrasJson = bundle.islandExtrasJson
                )
            )
        } catch (e: IllegalArgumentException) {
            BackupValidationResult.Invalid(e.message ?: "Backup validation failed.")
        }
    }

    fun validateCharacterBundle(json: String): CharacterBundleValidationResult {
        if (json.isBlank()) {
            return CharacterBundleValidationResult.Invalid("Character file is empty.")
        }
        if (json.length.toLong() > SecurityGuards.MAX_CHAR_JSON_BYTES) {
            return CharacterBundleValidationResult.Invalid("Character file exceeds the maximum allowed size.")
        }
        val bundle = try {
            SerializationHelper.charExportAdapter.fromJson(json)
                ?: return CharacterBundleValidationResult.Invalid("Character file could not be read.")
        } catch (_: Exception) {
            return CharacterBundleValidationResult.Invalid("Character file is not valid JSON.")
        }
        if (bundle.formatVersion !in supportedCharacterVersions) {
            return CharacterBundleValidationResult.Invalid("Unsupported character file version.")
        }
        if (!bundle.spriteAssetBase64.isNullOrBlank()) {
            if (bundle.spriteWidth !in SecurityGuards.MIN_PIXEL_GRID_DIM..SecurityGuards.MAX_PIXEL_GRID_DIM ||
                bundle.spriteHeight !in SecurityGuards.MIN_PIXEL_GRID_DIM..SecurityGuards.MAX_PIXEL_GRID_DIM
            ) {
                return CharacterBundleValidationResult.Invalid("Invalid character sprite dimensions.")
            }
            if (bundle.spriteAssetBase64.length > SecurityGuards.MAX_BASE64_PIXEL_CHARS) {
                return CharacterBundleValidationResult.Invalid("Character sprite data is too large.")
            }
        }
        if (!bundle.portraitAssetBase64.isNullOrBlank()) {
            if (bundle.portraitWidth !in SecurityGuards.MIN_PIXEL_GRID_DIM..SecurityGuards.MAX_PIXEL_GRID_DIM ||
                bundle.portraitHeight !in SecurityGuards.MIN_PIXEL_GRID_DIM..SecurityGuards.MAX_PIXEL_GRID_DIM
            ) {
                return CharacterBundleValidationResult.Invalid("Invalid character portrait dimensions.")
            }
            if (bundle.portraitAssetBase64.length > SecurityGuards.MAX_BASE64_PIXEL_CHARS) {
                return CharacterBundleValidationResult.Invalid("Character portrait data is too large.")
            }
        }
        val sanitized = bundle.copy(
            name = SecurityGuards.clampText(bundle.name, SecurityGuards.MAX_NAME_LEN).ifBlank { "Islander" },
            pronouns = SecurityGuards.clampText(bundle.pronouns, 32).ifBlank { "they/them" },
            personality = SecurityGuards.clampText(bundle.personality, 32).ifBlank { "COZY" },
            personalityDescription = SecurityGuards.clampText(bundle.personalityDescription, 500),
            hobbies = SecurityGuards.clampText(bundle.hobbies, 300),
            likes = SecurityGuards.clampText(bundle.likes, 300),
            dislikes = SecurityGuards.clampText(bundle.dislikes, 300),
            dialogueStyle = SecurityGuards.clampText(bundle.dialogueStyle, 64).ifBlank { "Warm" },
            customLines = SecurityGuards.clampText(bundle.customLines, SecurityGuards.MAX_TEXT_FIELD_LEN)
        )
        return CharacterBundleValidationResult.Valid(sanitized)
    }
}
