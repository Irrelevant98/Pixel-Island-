package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AssetDao {
    @Query("SELECT * FROM pixel_assets ORDER BY isStarter ASC, updatedAt DESC")
    fun observeAll(): Flow<List<PixelAssetEntity>>

    @Query("SELECT * FROM pixel_assets")
    suspend fun getAllOnce(): List<PixelAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(asset: PixelAssetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(assets: List<PixelAssetEntity>)

    @Query("DELETE FROM pixel_assets WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM pixel_assets")
    suspend fun deleteAll()
}

@Dao
interface AnimationDao {
    @Query("SELECT * FROM animation_projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<AnimationProjectEntity>>

    @Query("SELECT * FROM animation_projects")
    suspend fun getAllOnce(): List<AnimationProjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: AnimationProjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(projects: List<AnimationProjectEntity>)

    @Query("DELETE FROM animation_projects WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM animation_projects")
    suspend fun deleteAll()
}

@Dao
interface CharacterDao {
    @Query("SELECT * FROM characters ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<CharacterEntity>>

    @Query("SELECT * FROM characters")
    suspend fun getAllOnce(): List<CharacterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(character: CharacterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(characters: List<CharacterEntity>)

    @Query("DELETE FROM characters WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM characters")
    suspend fun deleteAll()
}

@Dao
interface RelationshipDao {
    @Query("SELECT * FROM relationships ORDER BY updatedAt DESC")
    fun observeAllRelationships(): Flow<List<RelationshipEntity>>

    @Query("SELECT * FROM relationships")
    suspend fun getAllRelationshipsOnce(): List<RelationshipEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRelationship(rel: RelationshipEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllRelationships(rels: List<RelationshipEntity>)

    @Query("DELETE FROM relationships WHERE charAId = :charId OR charBId = :charId")
    suspend fun deleteForCharacter(charId: String)

    @Query("DELETE FROM relationships")
    suspend fun deleteAllRelationships()

    @Query("SELECT * FROM life_events ORDER BY timestamp DESC LIMIT 80")
    fun observeRecentEvents(): Flow<List<LifeEventEntity>>

    @Query("SELECT * FROM life_events ORDER BY timestamp DESC")
    suspend fun getAllEventsOnce(): List<LifeEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: LifeEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllEvents(events: List<LifeEventEntity>)

    @Query("DELETE FROM life_events")
    suspend fun deleteAllEvents()
}

@Dao
interface WorldDao {
    @Query("SELECT * FROM island_tiles")
    fun observeTiles(): Flow<List<IslandTileEntity>>

    @Query("SELECT * FROM island_tiles")
    suspend fun getTilesOnce(): List<IslandTileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTile(tile: IslandTileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTiles(tiles: List<IslandTileEntity>)

    @Query("DELETE FROM island_tiles")
    suspend fun deleteAllTiles()

    @Query("SELECT * FROM placed_objects")
    fun observeObjects(): Flow<List<PlacedObjectEntity>>

    @Query("SELECT * FROM placed_objects")
    suspend fun getObjectsOnce(): List<PlacedObjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertObject(obj: PlacedObjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertObjects(objs: List<PlacedObjectEntity>)

    @Query("DELETE FROM placed_objects WHERE id = :id")
    suspend fun deleteObjectById(id: String)

    @Query("DELETE FROM placed_objects")
    suspend fun deleteAllObjects()

    @Query("SELECT * FROM house_interiors")
    fun observeAllInteriors(): Flow<List<HouseInteriorItemEntity>>

    @Query("SELECT * FROM house_interiors WHERE buildingId = :buildingId")
    fun observeInterior(buildingId: String): Flow<List<HouseInteriorItemEntity>>

    @Query("SELECT * FROM house_interiors")
    suspend fun getInteriorsOnce(): List<HouseInteriorItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInteriorItem(item: HouseInteriorItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllInteriors(items: List<HouseInteriorItemEntity>)

    @Query("DELETE FROM house_interiors WHERE id = :id")
    suspend fun deleteInteriorItem(id: String)

    @Query("DELETE FROM house_interiors WHERE buildingId = :buildingId")
    suspend fun deleteInteriorForBuilding(buildingId: String)

    @Query("DELETE FROM house_interiors")
    suspend fun deleteAllInteriors()
}

@Dao
interface SelfCareDao {
    @Query("SELECT * FROM self_care_logs ORDER BY timestamp DESC LIMIT 100")
    fun observeLogs(): Flow<List<SelfCareLogEntity>>

    @Query("SELECT * FROM self_care_logs ORDER BY timestamp DESC")
    suspend fun getLogsOnce(): List<SelfCareLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: SelfCareLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllLogs(logs: List<SelfCareLogEntity>)

    @Query("DELETE FROM self_care_logs WHERE id = :id")
    suspend fun deleteLogById(id: String)

    @Query("DELETE FROM self_care_logs")
    suspend fun deleteAllLogs()

    @Query("SELECT * FROM self_care_configs")
    fun observeConfigs(): Flow<List<SelfCareCategoryConfigEntity>>

    @Query("SELECT * FROM self_care_configs")
    suspend fun getConfigsOnce(): List<SelfCareCategoryConfigEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(cfg: SelfCareCategoryConfigEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllConfigs(cfgs: List<SelfCareCategoryConfigEntity>)

    @Query("DELETE FROM self_care_configs")
    suspend fun deleteAllConfigs()

    @Query("SELECT * FROM custom_self_care_activities ORDER BY createdAt ASC")
    fun observeCustomActivities(): Flow<List<CustomSelfCareActivityEntity>>

    @Query("SELECT * FROM custom_self_care_activities ORDER BY createdAt ASC")
    suspend fun getCustomActivitiesOnce(): List<CustomSelfCareActivityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomActivity(item: CustomSelfCareActivityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllCustomActivities(items: List<CustomSelfCareActivityEntity>)

    @Query("DELETE FROM custom_self_care_activities WHERE id = :id")
    suspend fun deleteCustomActivity(id: String)

    @Query("DELETE FROM custom_self_care_activities")
    suspend fun deleteAllCustomActivities()
}

@Dao
interface InventoryDao {
    @Query("SELECT * FROM unlocked_items")
    fun observeUnlocked(): Flow<List<UnlockedItemEntity>>

    @Query("SELECT * FROM unlocked_items")
    suspend fun getUnlockedOnce(): List<UnlockedItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun unlock(item: UnlockedItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun unlockAll(items: List<UnlockedItemEntity>)

    @Query("DELETE FROM unlocked_items")
    suspend fun deleteAll()
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM game_settings WHERE id = 1")
    fun observeSettings(): Flow<GameSettingsEntity?>

    @Query("SELECT * FROM game_settings WHERE id = 1")
    suspend fun getSettingsOnce(): GameSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: GameSettingsEntity)

    @Query("SELECT * FROM palette_colors ORDER BY sortOrder ASC")
    fun observePalette(): Flow<List<PaletteColorEntity>>

    @Query("SELECT * FROM palette_colors ORDER BY sortOrder ASC")
    suspend fun getPaletteOnce(): List<PaletteColorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPaletteColor(color: PaletteColorEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPalette(colors: List<PaletteColorEntity>)

    @Query("DELETE FROM palette_colors WHERE id = :id")
    suspend fun deletePaletteColor(id: String)

    @Query("DELETE FROM palette_colors WHERE paletteName = :name")
    suspend fun deletePaletteByName(name: String)

    @Query("DELETE FROM palette_colors")
    suspend fun deleteAllPalette()
}
