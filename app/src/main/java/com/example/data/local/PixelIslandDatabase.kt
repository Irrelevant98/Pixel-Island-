package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PixelAssetEntity::class,
        AnimationProjectEntity::class,
        CharacterEntity::class,
        RelationshipEntity::class,
        LifeEventEntity::class,
        IslandTileEntity::class,
        PlacedObjectEntity::class,
        HouseInteriorItemEntity::class,
        SelfCareLogEntity::class,
        SelfCareCategoryConfigEntity::class,
        CustomSelfCareActivityEntity::class,
        UnlockedItemEntity::class,
        PaletteColorEntity::class,
        GameSettingsEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class PixelIslandDatabase : RoomDatabase() {
    abstract fun assetDao(): AssetDao
    abstract fun animationDao(): AnimationDao
    abstract fun characterDao(): CharacterDao
    abstract fun relationshipDao(): RelationshipDao
    abstract fun worldDao(): WorldDao
    abstract fun selfCareDao(): SelfCareDao
    abstract fun inventoryDao(): InventoryDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        @Volatile
        private var INSTANCE: PixelIslandDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE palette_colors ADD COLUMN paletteName TEXT NOT NULL DEFAULT 'Cozy'"
                )
                db.execSQL(
                    "ALTER TABLE game_settings ADD COLUMN lightingMode INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_self_care_activities (
                        id TEXT NOT NULL PRIMARY KEY,
                        label TEXT NOT NULL,
                        gentlePrompt TEXT NOT NULL,
                        rewardShells INTEGER NOT NULL,
                        enabled INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE characters ADD COLUMN birthdayMonth INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE characters ADD COLUMN birthdayDay INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE characters ADD COLUMN favoriteBuildingId TEXT")
                db.execSQL("ALTER TABLE life_events ADD COLUMN eventCategory TEXT NOT NULL DEFAULT 'SOCIAL'")
                db.execSQL("ALTER TABLE placed_objects ADD COLUMN roomWallHex TEXT NOT NULL DEFAULT '#F4ECE0'")
                db.execSQL("ALTER TABLE placed_objects ADD COLUMN roomFloorHex TEXT NOT NULL DEFAULT '#C79E73'")
                db.execSQL("ALTER TABLE placed_objects ADD COLUMN roomWallAssetId TEXT")
                db.execSQL("ALTER TABLE placed_objects ADD COLUMN roomFloorAssetId TEXT")
                db.execSQL("ALTER TABLE game_settings ADD COLUMN seasonMode INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE game_settings ADD COLUMN weatherMode INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): PixelIslandDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PixelIslandDatabase::class.java,
                    "pixel_island_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
