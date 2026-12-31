package com.example

import android.content.Context
import android.util.Base64
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CharacterEntity
import com.example.data.local.GameSettingsEntity
import com.example.data.local.IslandTileEntity
import com.example.data.local.PixelIslandDatabase
import com.example.data.local.SerializationHelper
import com.example.data.model.FullBackupBundle
import com.example.data.repository.BackupRestoreResult
import com.example.data.repository.PixelIslandRepository
import com.example.graphics.PixelBitmapUtils
import com.example.security.SecurityGuards
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PixelIslandSecurityRobolectricTest {

    private lateinit var db: PixelIslandDatabase
    private lateinit var repo: PixelIslandRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PixelIslandDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = PixelIslandRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun decodePixelsStrictRejectsDecompressionBombAndCorruptBase64() {
        val expectedPixels = 8 * 8 // max 256 bytes
        val hugePayload = ByteArray(16 * 1024) // expands way past 256 bytes
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        val compressed = try {
            deflater.setInput(hugePayload)
            deflater.finish()
            val out = ByteArrayOutputStream()
            val buf = ByteArray(512)
            while (!deflater.finished()) {
                val n = deflater.deflate(buf)
                out.write(buf, 0, n)
            }
            out.toByteArray()
        } finally {
            deflater.end()
        }
        val bombBase64 = Base64.encodeToString(compressed, Base64.NO_WRAP)
        assertNull(
            "Expected decompression bomb to be rejected",
            PixelBitmapUtils.decodePixelsStrict(bombBase64, expectedPixels)
        )
        assertNull(PixelBitmapUtils.decodePixelsStrict("!!!not-base64!!!", expectedPixels))
        assertNull(PixelBitmapUtils.decodePixelsStrict("A".repeat(SecurityGuards.MAX_BASE64_PIXEL_CHARS + 10), expectedPixels))

        // Valid round-trip succeeds
        val sample = IntArray(expectedPixels) { i -> 0xFF000000.toInt() or (i * 0x010203) }
        val encoded = PixelBitmapUtils.encodePixels(sample)
        val decoded = PixelBitmapUtils.decodePixelsStrict(encoded, expectedPixels)
        assertNotNull(decoded)
        assertTrue(sample.contentEquals(decoded))
    }

    @Test
    fun importPngToGridRejectsEmptyOversizedAndGarbageBytes() {
        assertNull(PixelBitmapUtils.importPngToGrid(ByteArray(0), 16, 16))
        assertNull(PixelBitmapUtils.importPngToGrid(byteArrayOf(1, 2, 3, 4), 16, 16))
        val oversized = ByteArray(SecurityGuards.MAX_IMAGE_IMPORT_BYTES.toInt() + 1)
        assertNull(PixelBitmapUtils.importPngToGrid(oversized, 16, 16))
        assertNull(PixelBitmapUtils.importPngToGrid(byteArrayOf(1, 2, 3, 4), 128, 16))
    }

    @Test
    fun importCharacterJsonRejectsCorruptSpriteWithoutWritingRows() = runBlocking {
        val badCharJson = """
            {
              "formatVersion": 1,
              "name": "Ghost",
              "pronouns": "they/them",
              "personality": "COZY",
              "personalityDescription": "",
              "hobbies": "",
              "likes": "",
              "dislikes": "",
              "dialogueStyle": "Warm",
              "customLines": "",
              "spriteAssetBase64": "%%%CORRUPT%%%",
              "spriteWidth": 16,
              "spriteHeight": 16
            }
        """.trimIndent()
        val imported = repo.importCharacterJson(badCharJson)
        assertNull(imported)
        assertEquals(0, db.characterDao().getAllOnce().size)
        assertEquals(0, db.assetDao().getAllOnce().size)
    }

    @Test
    fun failedDatabaseRestoreRollsBackAndPreservesExistingProgress() = runBlocking {
        // Seed existing player progress
        val originalChar = CharacterEntity(
            id = "char_keep",
            name = "Milo",
            pronouns = "he/him",
            personality = "COZY",
            personalityDescription = "Builder",
            hobbies = "Gardening",
            likes = "Tea",
            dislikes = "Bugs",
            dialogueStyle = "Warm",
            customLines = "Hello!",
            spriteAssetId = "asset_spr",
            portraitAssetId = "asset_prt"
        )
        db.characterDao().upsert(originalChar)
        db.worldDao().upsertTiles(listOf(IslandTileEntity("0_0", 0, 0, "GRASS")))
        db.settingsDao().upsertSettings(GameSettingsEntity(islandName = "Home Isle", islandWidth = 16, islandHeight = 12, starterSeeded = true))

        // Corrupt backup must leave existing data untouched
        val badRestore = repo.restoreFullBackup("{corrupt")
        assertTrue(badRestore is BackupRestoreResult.Failure)
        assertEquals(1, db.characterDao().getAllOnce().size)
        assertEquals("Milo", db.characterDao().getAllOnce().first().name)

        // Force a real mid-transaction failure on game_settings upsert AFTER deleteAll() ran
        db.openHelper.writableDatabase.execSQL(
            """
            CREATE TRIGGER fail_settings_insert
            BEFORE INSERT ON game_settings
            BEGIN
              SELECT RAISE(ABORT, 'simulated failure');
            END;
            """.trimIndent()
        )
        val validReplacement = FullBackupBundle(
            formatVersion = 2,
            appName = "Pixel Island",
            assetsJson = "[]",
            animationsJson = "[]",
            charactersJson = "[]",
            relationshipsJson = "[]",
            lifeEventsJson = "[]",
            tilesJson = SerializationHelper.listToJson(listOf(IslandTileEntity("1_1", 1, 1, "SAND"))),
            placedObjectsJson = "[]",
            interiorsJson = "[]",
            selfCareLogsJson = "[]",
            selfCareConfigsJson = "[]",
            unlockedItemsJson = "[]",
            settingsJson = SerializationHelper.objToJson(GameSettingsEntity(islandName = "New Isle", islandWidth = 16, islandHeight = 12)),
            paletteJson = "[]",
            customSelfCareJson = "[]"
        )
        val failedTx = repo.restoreFullBackup(SerializationHelper.backupAdapter.toJson(validReplacement))
        assertTrue(failedTx is BackupRestoreResult.Failure)

        // Existing player data MUST still be intact thanks to Room transaction rollback
        val remainingChars = db.characterDao().getAllOnce()
        assertEquals(1, remainingChars.size)
        assertEquals("Milo", remainingChars.first().name)
        assertEquals("Home Isle", db.settingsDao().getSettingsOnce()?.islandName)
        assertEquals("GRASS", db.worldDao().getTilesOnce().first().tileType)
    }

    @Test
    fun applyIslandSlotSnapshotIsAtomicAndRejectsEmptyTiles() = runBlocking {
        db.worldDao().upsertTiles(listOf(IslandTileEntity("0_0", 0, 0, "GRASS")))
        db.settingsDao().upsertSettings(GameSettingsEntity(islandWidth = 16, islandHeight = 12, starterSeeded = true))

        val rejected = repo.applyIslandSlotSnapshot(emptyList(), emptyList(), 16, 12)
        assertEquals(false, rejected)
        assertEquals(1, db.worldDao().getTilesOnce().size)
        assertEquals("GRASS", db.worldDao().getTilesOnce().first().tileType)
    }
}
