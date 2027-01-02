package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AnimationProjectEntity
import com.example.data.local.CharacterEntity
import com.example.data.local.CustomSelfCareActivityEntity
import com.example.data.local.GameSettingsEntity
import com.example.data.local.HouseInteriorItemEntity
import com.example.data.local.IslandTileEntity
import com.example.data.local.LifeEventEntity
import com.example.data.local.PaletteColorEntity
import com.example.data.local.PixelAssetEntity
import com.example.data.local.PixelIslandDatabase
import com.example.data.local.PlacedObjectEntity
import com.example.data.local.RelationshipEntity
import com.example.data.local.SelfCareCategoryConfigEntity
import com.example.data.local.SelfCareLogEntity
import com.example.data.local.SerializationHelper
import com.example.data.local.SerializationHelper.toDomain
import com.example.data.local.SerializationHelper.toEntity
import com.example.data.local.UnlockedItemEntity
import com.example.data.model.AnimationProject
import com.example.data.model.AssetCategory
import com.example.data.model.ExportedCharacterBundle
import com.example.data.model.FullBackupBundle
import com.example.data.model.PixelAsset
import com.example.data.model.PixelLayer
import com.example.data.model.TileType
import com.example.data.seed.StarterAssets
import com.example.graphics.PixelBitmapUtils
import com.example.security.SecurityGuards
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class PixelIslandRepository(private val db: PixelIslandDatabase) {

    val assets: Flow<List<PixelAsset>> = db.assetDao().observeAll().map { list ->
        list.map { it.toDomain() }
    }
    val animations: Flow<List<AnimationProject>> = db.animationDao().observeAll().map { list ->
        list.map { it.toDomain() }
    }
    val characters: Flow<List<CharacterEntity>> = db.characterDao().observeAll()
    val relationships: Flow<List<RelationshipEntity>> = db.relationshipDao().observeAllRelationships()
    val lifeEvents: Flow<List<LifeEventEntity>> = db.relationshipDao().observeRecentEvents()
    val tiles: Flow<List<IslandTileEntity>> = db.worldDao().observeTiles()
    val placedObjects: Flow<List<PlacedObjectEntity>> = db.worldDao().observeObjects()
    val interiors: Flow<List<HouseInteriorItemEntity>> = db.worldDao().observeAllInteriors()
    val selfCareLogs: Flow<List<SelfCareLogEntity>> = db.selfCareDao().observeLogs()
    val selfCareConfigs: Flow<List<SelfCareCategoryConfigEntity>> = db.selfCareDao().observeConfigs()
    val customSelfCareActivities: Flow<List<CustomSelfCareActivityEntity>> = db.selfCareDao().observeCustomActivities()
    val unlockedItems: Flow<Set<String>> = db.inventoryDao().observeUnlocked().map { list ->
        list.map { it.itemId }.toSet()
    }
    val palette: Flow<List<PaletteColorEntity>> = db.settingsDao().observePalette()
    val settings: Flow<GameSettingsEntity> = db.settingsDao().observeSettings().map {
        it ?: GameSettingsEntity()
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val existing = db.settingsDao().getSettingsOnce()
        if (existing != null && existing.starterSeeded) {
            // Idempotent upgrade check: add new starter palettes/overlays if missing from older v1 DB
            val existingPalNames = db.settingsDao().getPaletteOnce().map { it.paletteName }.toSet()
            val missingPalettes = StarterAssets.defaultPalette.filter { it.paletteName !in existingPalNames }
            if (missingPalettes.isNotEmpty()) {
                db.settingsDao().upsertPalette(missingPalettes)
            }
            val existingAssetIds = db.assetDao().getAllOnce().map { it.id }.toSet()
            val newOverlayIds = setOf(
                "asset_hair_bob", "asset_hair_sprout", "asset_cloth_scarf", "asset_cloth_apron",
                "asset_furn_easel"
            )
            val missingOverlays = StarterAssets.starterAssets.filter { it.id in newOverlayIds && it.id !in existingAssetIds }
            if (missingOverlays.isNotEmpty()) {
                db.assetDao().upsertAll(missingOverlays.map { it.toEntity() })
            }
            return@withContext
        }

        val starterAssets = StarterAssets.starterAssets
        val initW = 16
        val initH = 12
        db.withTransaction {
            db.assetDao().upsertAll(starterAssets.map { it.toEntity() })
            db.animationDao().upsertAll(StarterAssets.createStarterAnimations(starterAssets).map { it.toEntity() })
            db.characterDao().upsertAll(StarterAssets.starterCharacters)
            db.relationshipDao().upsertAllRelationships(StarterAssets.starterRelationships)
            db.relationshipDao().insertAllEvents(StarterAssets.starterLifeEvents)
            db.worldDao().upsertTiles(StarterAssets.generateIslandTiles(initW, initH))
            db.worldDao().upsertObjects(StarterAssets.starterObjects)
            db.worldDao().upsertAllInteriors(StarterAssets.starterInteriors)
            db.selfCareDao().upsertAllConfigs(StarterAssets.starterSelfCareConfigs)
            db.inventoryDao().unlockAll(StarterAssets.starterUnlockedIds.map { UnlockedItemEntity(it) })
            db.settingsDao().upsertPalette(StarterAssets.defaultPalette)
            db.settingsDao().upsertSettings(
                (existing ?: GameSettingsEntity()).copy(
                    islandWidth = initW,
                    islandHeight = initH,
                    starterSeeded = true
                )
            )
        }
    }

    // Assets
    suspend fun saveAsset(asset: PixelAsset) = withContext(Dispatchers.IO) {
        db.assetDao().upsert(asset.copy(updatedAt = System.currentTimeMillis()).toEntity())
        PixelBitmapUtils.invalidateCache(asset.id)
    }

    suspend fun deleteAsset(id: String) = withContext(Dispatchers.IO) {
        db.assetDao().deleteById(id)
        PixelBitmapUtils.invalidateCache(id)
    }

    // Animations
    suspend fun saveAnimation(project: AnimationProject) = withContext(Dispatchers.IO) {
        db.animationDao().upsert(project.copy(updatedAt = System.currentTimeMillis()).toEntity())
        PixelBitmapUtils.invalidateCache("anim_${project.id}")
    }

    suspend fun deleteAnimation(id: String) = withContext(Dispatchers.IO) {
        db.animationDao().deleteById(id)
        PixelBitmapUtils.invalidateCache("anim_$id")
    }

    // Characters & Relationships
    suspend fun saveCharacter(character: CharacterEntity) = withContext(Dispatchers.IO) {
        db.characterDao().upsert(character)
    }

    suspend fun deleteCharacter(id: String) = withContext(Dispatchers.IO) {
        db.characterDao().deleteById(id)
        db.relationshipDao().deleteForCharacter(id)
    }

    suspend fun upsertRelationship(rel: RelationshipEntity) = withContext(Dispatchers.IO) {
        db.relationshipDao().upsertRelationship(rel)
    }

    suspend fun logLifeEvent(
        summary: String,
        iconType: String,
        participantIds: List<String>,
        eventCategory: String = "SOCIAL"
    ) = withContext(Dispatchers.IO) {
        db.relationshipDao().insertEvent(
            LifeEventEntity(
                id = "ev_${UUID.randomUUID()}",
                summary = summary,
                iconType = iconType,
                participantIdsCsv = participantIds.joinToString(","),
                eventCategory = eventCategory,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    // World
    suspend fun setTile(x: Int, y: Int, type: TileType) = withContext(Dispatchers.IO) {
        db.worldDao().upsertTile(IslandTileEntity("${x}_${y}", x, y, type.name))
    }

    suspend fun upsertTiles(tiles: List<IslandTileEntity>) = withContext(Dispatchers.IO) {
        if (tiles.isNotEmpty()) db.worldDao().upsertTiles(tiles)
    }

    suspend fun replaceAllTiles(tiles: List<IslandTileEntity>) = withContext(Dispatchers.IO) {
        if (tiles.isEmpty()) return@withContext
        db.withTransaction {
            db.worldDao().deleteAllTiles()
            db.worldDao().upsertTiles(tiles)
        }
    }

    suspend fun upsertObjects(objects: List<PlacedObjectEntity>) = withContext(Dispatchers.IO) {
        if (objects.isNotEmpty()) db.worldDao().upsertObjects(objects)
    }

    suspend fun replaceAllObjects(objects: List<PlacedObjectEntity>) = withContext(Dispatchers.IO) {
        db.withTransaction {
            db.worldDao().deleteAllObjects()
            if (objects.isNotEmpty()) db.worldDao().upsertObjects(objects)
        }
    }

    suspend fun applyIslandSlotSnapshot(
        tiles: List<IslandTileEntity>,
        objects: List<PlacedObjectEntity>,
        width: Int,
        height: Int
    ): Boolean = withContext(Dispatchers.IO) {
        if (tiles.isEmpty() ||
            width !in SecurityGuards.MIN_PIXEL_GRID_DIM..SecurityGuards.MAX_PIXEL_GRID_DIM ||
            height !in SecurityGuards.MIN_PIXEL_GRID_DIM..SecurityGuards.MAX_PIXEL_GRID_DIM
        ) return@withContext false
        runCatching {
            db.withTransaction {
                db.worldDao().deleteAllTiles()
                db.worldDao().upsertTiles(tiles)
                db.worldDao().deleteAllObjects()
                if (objects.isNotEmpty()) db.worldDao().upsertObjects(objects)
                val current = db.settingsDao().getSettingsOnce() ?: GameSettingsEntity()
                db.settingsDao().upsertSettings(current.copy(islandWidth = width, islandHeight = height))
            }
            true
        }.getOrDefault(false)
    }

    suspend fun placeObject(obj: PlacedObjectEntity) = withContext(Dispatchers.IO) {
        db.worldDao().upsertObject(obj)
    }

    suspend fun removeObject(id: String) = withContext(Dispatchers.IO) {
        db.worldDao().deleteObjectById(id)
        db.worldDao().deleteInteriorForBuilding(id)
    }

    suspend fun deleteInteriorsForFloorKey(floorStorageKey: String) = withContext(Dispatchers.IO) {
        db.worldDao().deleteInteriorForBuilding(floorStorageKey)
    }

    suspend fun renameObject(id: String, newLabel: String) = withContext(Dispatchers.IO) {
        val obj = db.worldDao().getObjectsOnce().firstOrNull { it.id == id } ?: return@withContext
        val clean = newLabel.trim().ifBlank { obj.name }
        db.worldDao().upsertObject(obj.copy(customLabel = clean, name = clean))
    }

    suspend fun moveObject(id: String, newX: Int, newY: Int) = withContext(Dispatchers.IO) {
        val obj = db.worldDao().getObjectsOnce().firstOrNull { it.id == id } ?: return@withContext
        db.worldDao().upsertObject(obj.copy(tileX = newX, tileY = newY))
    }

    suspend fun updateRoomStyle(
        buildingId: String,
        wallHex: String? = null,
        floorHex: String? = null,
        wallAssetId: String? = null,
        floorAssetId: String? = null,
        clearWallAsset: Boolean = false,
        clearFloorAsset: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val obj = db.worldDao().getObjectsOnce().firstOrNull { it.id == buildingId } ?: return@withContext
        db.worldDao().upsertObject(
            obj.copy(
                roomWallHex = wallHex ?: obj.roomWallHex,
                roomFloorHex = floorHex ?: obj.roomFloorHex,
                roomWallAssetId = if (clearWallAsset) null else (wallAssetId ?: obj.roomWallAssetId),
                roomFloorAssetId = if (clearFloorAsset) null else (floorAssetId ?: obj.roomFloorAssetId)
            )
        )
    }

    suspend fun placeInteriorItem(item: HouseInteriorItemEntity) = withContext(Dispatchers.IO) {
        db.worldDao().upsertInteriorItem(item)
    }

    suspend fun moveInteriorItem(id: String, newX: Int, newY: Int) = withContext(Dispatchers.IO) {
        val item = db.worldDao().getInteriorsOnce().firstOrNull { it.id == id } ?: return@withContext
        db.worldDao().upsertInteriorItem(item.copy(roomX = newX, roomY = newY))
    }

    suspend fun removeInteriorItem(id: String) = withContext(Dispatchers.IO) {
        db.worldDao().deleteInteriorItem(id)
    }

    suspend fun expandIsland() = withContext(Dispatchers.IO) {
        val s = db.settingsDao().getSettingsOnce() ?: GameSettingsEntity()
        val newW = (s.islandWidth + 4).coerceAtMost(36)
        val newH = (s.islandHeight + 3).coerceAtMost(26)
        if (newW == s.islandWidth && newH == s.islandHeight) return@withContext

        val oldTiles = db.worldDao().getTilesOnce().associateBy { "${it.x}_${it.y}" }
        val offsetX = (newW - s.islandWidth) / 2
        val offsetY = (newH - s.islandHeight) / 2

        val newTiles = mutableListOf<IslandTileEntity>()
        for (y in 0 until newH) {
            for (x in 0 until newW) {
                val edgeDist = minOf(x, y, newW - 1 - x, newH - 1 - y)
                val oldKey = "${x - offsetX}_${y - offsetY}"
                val preserved = oldTiles[oldKey]
                val preservedWalkable = preserved != null && preserved.tileType != TileType.WATER.name && preserved.tileType != TileType.DEEP_WATER.name && preserved.tileType != TileType.SAND.name
                val type = when {
                    edgeDist == 0 -> TileType.DEEP_WATER.name
                    edgeDist == 1 -> TileType.WATER.name
                    preservedWalkable -> preserved!!.tileType
                    edgeDist == 2 -> TileType.SAND.name
                    else -> TileType.GRASS.name
                }
                newTiles += IslandTileEntity("${x}_${y}", x, y, type)
            }
        }
        val shiftedObjects = db.worldDao().getObjectsOnce().map {
            it.copy(tileX = it.tileX + offsetX, tileY = it.tileY + offsetY)
        }
        db.withTransaction {
            db.worldDao().deleteAllTiles()
            db.worldDao().upsertTiles(newTiles)
            db.worldDao().upsertObjects(shiftedObjects)
            db.settingsDao().upsertSettings(
                s.copy(
                    islandWidth = newW,
                    islandHeight = newH,
                    expansionLevel = s.expansionLevel + 1
                )
            )
            db.relationshipDao().insertEvent(
                LifeEventEntity(
                    id = "ev_${UUID.randomUUID()}",
                    summary = "The island grew larger! New cozy meadow space is ready.",
                    iconType = "star",
                    participantIdsCsv = "",
                    eventCategory = "SOCIAL",
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun resizeIslandTo(
        newWidth: Int,
        newHeight: Int,
        newTiles: List<IslandTileEntity>,
        relocatedObjects: List<PlacedObjectEntity>,
        label: String
    ) = withContext(Dispatchers.IO) {
        if (newTiles.isEmpty()) return@withContext
        val s = db.settingsDao().getSettingsOnce() ?: GameSettingsEntity()
        db.withTransaction {
            db.worldDao().deleteAllTiles()
            db.worldDao().upsertTiles(newTiles)
            if (relocatedObjects.isNotEmpty()) {
                db.worldDao().upsertObjects(relocatedObjects)
            }
            db.settingsDao().upsertSettings(
                s.copy(
                    islandWidth = newWidth,
                    islandHeight = newHeight,
                    expansionLevel = s.expansionLevel + 1
                )
            )
            db.relationshipDao().insertEvent(
                LifeEventEntity(
                    id = "ev_${UUID.randomUUID()}",
                    summary = "Resized the island to $label (${newWidth}×${newHeight})!",
                    iconType = "star",
                    participantIdsCsv = "",
                    eventCategory = "MILESTONE",
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    // Self-care & Economy
    suspend fun logSelfCare(categoryId: String, note: String, shellsEarned: Int) =
        withContext(Dispatchers.IO) {
            db.selfCareDao().insertLog(
                SelfCareLogEntity(
                    id = "sc_${UUID.randomUUID()}",
                    categoryId = categoryId,
                    note = note,
                    shellsEarned = shellsEarned
                )
            )
            val s = db.settingsDao().getSettingsOnce() ?: GameSettingsEntity()
            db.settingsDao().upsertSettings(s.copy(shells = s.shells + shellsEarned))
        }

    suspend fun deleteSelfCareLog(id: String) = withContext(Dispatchers.IO) {
        db.selfCareDao().deleteLogById(id)
    }

    suspend fun setSelfCareCategoryEnabled(categoryId: String, enabled: Boolean) =
        withContext(Dispatchers.IO) {
            db.selfCareDao().upsertConfig(SelfCareCategoryConfigEntity(categoryId, enabled))
        }

    suspend fun saveCustomSelfCareActivity(activity: CustomSelfCareActivityEntity) =
        withContext(Dispatchers.IO) {
            db.selfCareDao().upsertCustomActivity(activity)
        }

    suspend fun setCustomSelfCareEnabled(id: String, enabled: Boolean) =
        withContext(Dispatchers.IO) {
            val existing = db.selfCareDao().getCustomActivitiesOnce().firstOrNull { it.id == id } ?: return@withContext
            db.selfCareDao().upsertCustomActivity(existing.copy(enabled = enabled))
        }

    suspend fun deleteCustomSelfCareActivity(id: String) =
        withContext(Dispatchers.IO) {
            db.selfCareDao().deleteCustomActivity(id)
        }

    suspend fun unlockShopItem(itemId: String, cost: Int): Boolean = withContext(Dispatchers.IO) {
        val s = db.settingsDao().getSettingsOnce() ?: GameSettingsEntity()
        val isSandbox = s.gameMode == "SANDBOX"
        if (!isSandbox && s.shells < cost) return@withContext false
        if (!isSandbox && cost > 0) {
            db.settingsDao().upsertSettings(s.copy(shells = (s.shells - cost).coerceAtLeast(0)))
        }
        db.inventoryDao().unlock(UnlockedItemEntity(itemId))
        true
    }

    suspend fun addShells(amount: Int) = withContext(Dispatchers.IO) {
        val s = db.settingsDao().getSettingsOnce() ?: GameSettingsEntity()
        db.settingsDao().upsertSettings(s.copy(shells = (s.shells + amount).coerceAtLeast(0)))
    }

    // Palette
    suspend fun addPaletteColor(argb: Int, paletteName: String = "Cozy") = withContext(Dispatchers.IO) {
        val existing = db.settingsDao().getPaletteOnce().filter { it.paletteName == paletteName }
        val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        db.settingsDao().upsertPaletteColor(
            PaletteColorEntity(
                id = "pal_${UUID.randomUUID()}",
                argb = argb,
                sortOrder = nextOrder,
                paletteName = paletteName
            )
        )
    }

    suspend fun addNamedPalette(paletteName: String, colors: List<Int>) = withContext(Dispatchers.IO) {
        val clean = paletteName.trim().ifBlank { return@withContext }
        val entries = colors.mapIndexed { idx, argb ->
            PaletteColorEntity(
                id = "pal_${UUID.randomUUID()}",
                argb = argb,
                sortOrder = idx,
                paletteName = clean
            )
        }
        if (entries.isNotEmpty()) {
            db.settingsDao().upsertPalette(entries)
        }
    }

    suspend fun deletePaletteColor(id: String) = withContext(Dispatchers.IO) {
        db.settingsDao().deletePaletteColor(id)
    }

    suspend fun deletePaletteByName(paletteName: String) = withContext(Dispatchers.IO) {
        db.settingsDao().deletePaletteByName(paletteName)
    }

    // Settings
    suspend fun updateSettings(transform: (GameSettingsEntity) -> GameSettingsEntity) =
        withContext(Dispatchers.IO) {
            val current = db.settingsDao().getSettingsOnce() ?: GameSettingsEntity()
            db.settingsDao().upsertSettings(transform(current))
        }

    // Export / Import Individual Character JSON
    suspend fun exportCharacterJson(character: CharacterEntity): String = withContext(Dispatchers.IO) {
        val allAssets = db.assetDao().getAllOnce().associateBy { it.id }
        val sprite = allAssets[character.spriteAssetId]?.toDomain()
        val portrait = allAssets[character.portraitAssetId]?.toDomain()
        val bundle = ExportedCharacterBundle(
            name = character.name,
            pronouns = character.pronouns,
            personality = character.personality,
            personalityDescription = character.personalityDescription,
            hobbies = character.hobbies,
            likes = character.likes,
            dislikes = character.dislikes,
            dialogueStyle = character.dialogueStyle,
            customLines = character.customLines,
            spriteAssetBase64 = sprite?.let {
                PixelBitmapUtils.encodePixels(PixelBitmapUtils.compositeLayers(it.width, it.height, it.layers))
            },
            spriteWidth = sprite?.width ?: 16,
            spriteHeight = sprite?.height ?: 16,
            portraitAssetBase64 = portrait?.let {
                PixelBitmapUtils.encodePixels(PixelBitmapUtils.compositeLayers(it.width, it.height, it.layers))
            },
            portraitWidth = portrait?.width ?: 16,
            portraitHeight = portrait?.height ?: 16
        )
        SerializationHelper.charExportAdapter.toJson(bundle)
    }

    suspend fun importCharacterJson(json: String): CharacterEntity? = withContext(Dispatchers.IO) {
        val validation = BackupValidator.validateCharacterBundle(json)
        val bundle = (validation as? CharacterBundleValidationResult.Valid)?.bundle ?: return@withContext null
        val newCharId = "char_${UUID.randomUUID().toString().take(8)}"
        var spriteAsset: PixelAsset? = null
        var portraitAsset: PixelAsset? = null
        var spriteId = "asset_char_custom"
        var portraitId = "asset_port_custom"

        if (!bundle.spriteAssetBase64.isNullOrBlank()) {
            val w = bundle.spriteWidth
            val h = bundle.spriteHeight
            val px = PixelBitmapUtils.decodePixelsStrict(bundle.spriteAssetBase64, w * h) ?: return@withContext null
            spriteId = "asset_imp_spr_$newCharId"
            spriteAsset = PixelAsset(spriteId, "${bundle.name} Sprite", AssetCategory.CHARACTER_SPRITE, w, h, listOf(PixelLayer("l1", "Base", true, px)))
        }
        if (!bundle.portraitAssetBase64.isNullOrBlank()) {
            val w = bundle.portraitWidth
            val h = bundle.portraitHeight
            val px = PixelBitmapUtils.decodePixelsStrict(bundle.portraitAssetBase64, w * h) ?: return@withContext null
            portraitId = "asset_imp_prt_$newCharId"
            portraitAsset = PixelAsset(portraitId, "${bundle.name} Portrait", AssetCategory.PORTRAIT, w, h, listOf(PixelLayer("l1", "Base", true, px)))
        }

        val entity = CharacterEntity(
            id = newCharId,
            name = bundle.name,
            pronouns = bundle.pronouns,
            personality = bundle.personality,
            personalityDescription = bundle.personalityDescription,
            hobbies = bundle.hobbies,
            likes = bundle.likes,
            dislikes = bundle.dislikes,
            dialogueStyle = bundle.dialogueStyle,
            customLines = bundle.customLines,
            spriteAssetId = spriteId,
            portraitAssetId = portraitId
        )
        runCatching {
            db.withTransaction {
                spriteAsset?.let { db.assetDao().upsert(it.copy(updatedAt = System.currentTimeMillis()).toEntity()) }
                portraitAsset?.let { db.assetDao().upsert(it.copy(updatedAt = System.currentTimeMillis()).toEntity()) }
                db.characterDao().upsert(entity)
                db.relationshipDao().insertEvent(
                    LifeEventEntity(
                        id = "ev_${UUID.randomUUID()}",
                        summary = "${entity.name} moved to the island via character backup!",
                        iconType = "home",
                        participantIdsCsv = entity.id,
                        eventCategory = "SOCIAL",
                        timestamp = System.currentTimeMillis()
                    )
                )
            }
            spriteAsset?.let { PixelBitmapUtils.invalidateCache(it.id) }
            portraitAsset?.let { PixelBitmapUtils.invalidateCache(it.id) }
            entity
        }.getOrNull()
    }

    // Full Manual Local Backup & Restore
    suspend fun exportFullBackupJson(
        chipLibraryJson: String = "",
        islandExtrasJson: String = ""
    ): String = withContext(Dispatchers.IO) {
        val bundle = FullBackupBundle(
            assetsJson = SerializationHelper.listToJson(db.assetDao().getAllOnce()),
            animationsJson = SerializationHelper.listToJson(db.animationDao().getAllOnce()),
            charactersJson = SerializationHelper.listToJson(db.characterDao().getAllOnce()),
            relationshipsJson = SerializationHelper.listToJson(db.relationshipDao().getAllRelationshipsOnce()),
            lifeEventsJson = SerializationHelper.listToJson(db.relationshipDao().getAllEventsOnce()),
            tilesJson = SerializationHelper.listToJson(db.worldDao().getTilesOnce()),
            placedObjectsJson = SerializationHelper.listToJson(db.worldDao().getObjectsOnce()),
            interiorsJson = SerializationHelper.listToJson(db.worldDao().getInteriorsOnce()),
            selfCareLogsJson = SerializationHelper.listToJson(db.selfCareDao().getLogsOnce()),
            selfCareConfigsJson = SerializationHelper.listToJson(db.selfCareDao().getConfigsOnce()),
            customSelfCareJson = SerializationHelper.listToJson(db.selfCareDao().getCustomActivitiesOnce()),
            unlockedItemsJson = SerializationHelper.listToJson(db.inventoryDao().getUnlockedOnce()),
            settingsJson = SerializationHelper.objToJson(db.settingsDao().getSettingsOnce() ?: GameSettingsEntity()),
            paletteJson = SerializationHelper.listToJson(db.settingsDao().getPaletteOnce()),
            chipLibraryJson = chipLibraryJson,
            islandExtrasJson = islandExtrasJson
        )
        SerializationHelper.backupAdapter.toJson(bundle)
    }

    /**
     * Validates the entire backup before modifying any table, then applies all changes
     * inside a single atomic Room transaction so any failure rolls back completely.
     */
    suspend fun restoreFullBackup(json: String): BackupRestoreResult = withContext(Dispatchers.IO) {
        val validated = when (val result = BackupValidator.validateFullBackup(json)) {
            is BackupValidationResult.Invalid -> return@withContext BackupRestoreResult.Failure(result.reason)
            is BackupValidationResult.Valid -> result.backup
        }

        try {
            db.withTransaction {
                db.assetDao().deleteAll()
                db.animationDao().deleteAll()
                db.characterDao().deleteAll()
                db.relationshipDao().deleteAllRelationships()
                db.relationshipDao().deleteAllEvents()
                db.worldDao().deleteAllTiles()
                db.worldDao().deleteAllObjects()
                db.worldDao().deleteAllInteriors()
                db.selfCareDao().deleteAllLogs()
                db.selfCareDao().deleteAllConfigs()
                db.selfCareDao().deleteAllCustomActivities()
                db.inventoryDao().deleteAll()
                db.settingsDao().deleteAllPalette()

                if (validated.assets.isNotEmpty()) db.assetDao().upsertAll(validated.assets)
                if (validated.animations.isNotEmpty()) db.animationDao().upsertAll(validated.animations)
                if (validated.characters.isNotEmpty()) db.characterDao().upsertAll(validated.characters)
                if (validated.relationships.isNotEmpty()) db.relationshipDao().upsertAllRelationships(validated.relationships)
                if (validated.lifeEvents.isNotEmpty()) db.relationshipDao().insertAllEvents(validated.lifeEvents)
                db.worldDao().upsertTiles(validated.tiles)
                if (validated.placedObjects.isNotEmpty()) db.worldDao().upsertObjects(validated.placedObjects)
                if (validated.interiors.isNotEmpty()) db.worldDao().upsertAllInteriors(validated.interiors)
                if (validated.selfCareLogs.isNotEmpty()) db.selfCareDao().insertAllLogs(validated.selfCareLogs)
                if (validated.selfCareConfigs.isNotEmpty()) db.selfCareDao().upsertAllConfigs(validated.selfCareConfigs)
                if (validated.customSelfCareActivities.isNotEmpty()) {
                    db.selfCareDao().upsertAllCustomActivities(validated.customSelfCareActivities)
                }
                if (validated.unlockedItems.isNotEmpty()) db.inventoryDao().unlockAll(validated.unlockedItems)
                if (validated.palette.isNotEmpty()) db.settingsDao().upsertPalette(validated.palette)
                db.settingsDao().upsertSettings(validated.settings)
            }
            PixelBitmapUtils.invalidateCache()
            BackupRestoreResult.Success(validated.chipLibraryJson, validated.islandExtrasJson)
        } catch (_: Exception) {
            BackupRestoreResult.Failure("Database restore failed. Your existing progress was preserved.")
        }
    }

    suspend fun restoreFullBackupJson(json: String): Pair<String, String>? =
        when (val r = restoreFullBackup(json)) {
            is BackupRestoreResult.Success -> r.chipLibraryJson to r.islandExtrasJson
            is BackupRestoreResult.Failure -> null
        }
}
