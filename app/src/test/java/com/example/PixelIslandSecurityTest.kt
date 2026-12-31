package com.example

import com.example.data.local.GameSettingsEntity
import com.example.data.local.IslandExtrasState
import com.example.data.local.IslandExtrasStore
import com.example.data.local.IslandSlotSnapshot
import com.example.data.local.IslandSlotStore
import com.example.data.local.IslandTileEntity
import com.example.data.local.SerializationHelper
import com.example.data.model.FullBackupBundle
import com.example.data.model.SavedPostcard
import com.example.data.repository.BackupValidationResult
import com.example.data.repository.BackupValidator
import com.example.data.repository.CharacterBundleValidationResult
import com.example.security.SecurityGuards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File

class PixelIslandSecurityTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun validBackupBundle(
        tilesJson: String = SerializationHelper.listToJson(listOf(IslandTileEntity("0_0", 0, 0, "GRASS"))),
        assetsJson: String = "[]",
        settingsJson: String = SerializationHelper.objToJson(GameSettingsEntity(islandWidth = 16, islandHeight = 12)),
        appName: String = "Pixel Island",
        formatVersion: Int = 2,
        islandExtrasJson: String = ""
    ): FullBackupBundle = FullBackupBundle(
        formatVersion = formatVersion,
        appName = appName,
        assetsJson = assetsJson,
        animationsJson = "[]",
        charactersJson = "[]",
        relationshipsJson = "[]",
        lifeEventsJson = "[]",
        tilesJson = tilesJson,
        placedObjectsJson = "[]",
        interiorsJson = "[]",
        selfCareLogsJson = "[]",
        selfCareConfigsJson = "[]",
        unlockedItemsJson = "[]",
        settingsJson = settingsJson,
        paletteJson = "[]",
        customSelfCareJson = "[]",
        chipLibraryJson = "",
        islandExtrasJson = islandExtrasJson
    )

    @Test
    fun rejectsMaliciousPostcardFilenames() {
        val maliciousNames = listOf(
            null,
            "",
            "   ",
            "../secret.png",
            "../../pixel_island_local.db",
            "/etc/passwd",
            "/data/data/com.example/files/a.png",
            "sub/dir.png",
            "sub\\dir.png",
            "bad\u0000.png",
            ".hidden.png",
            "script.txt",
            "pc_1234.jpg",
            "pc_1234.png.exe",
            "a".repeat(80) + ".png",
            "..",
            "."
        )
        for (name in maliciousNames) {
            assertFalse("Expected unsafe filename to be rejected: $name", SecurityGuards.isSafePostcardFileName(name))
        }
        assertTrue(SecurityGuards.isSafePostcardFileName("pc_12ab34cd.png"))
        assertTrue(SecurityGuards.isSafePostcardFileName("island-card_1.png"))
    }

    @Test
    fun preventsPathTraversalAndUnauthorizedFileAccess() {
        val filesDir = tempFolder.newFolder("files")
        val siblingSecret = File(filesDir, "secret.png").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val postcardsDir = IslandExtrasStore.postcardsDir(filesDir)

        val attacks = listOf(
            "../secret.png",
            "../../outside.png",
            "/etc/passwd",
            "subdir/card.png",
            "subdir\\card.png",
            "card\u0000.png"
        )
        for (attack in attacks) {
            assertNull("Expected resolveConfinedFile to reject: $attack", SecurityGuards.resolveConfinedFile(postcardsDir, attack))
            assertNull("Expected postcardFile to reject: $attack", IslandExtrasStore.postcardFile(filesDir, attack))
            assertFalse("Expected savePostcardPng to reject: $attack", IslandExtrasStore.savePostcardPng(filesDir, attack, byteArrayOf(9, 8, 7)))
            assertFalse("Expected deletePostcardPng to reject: $attack", IslandExtrasStore.deletePostcardPng(filesDir, attack))
        }

        // Verify the sibling file outside postcards/ was never overwritten or deleted
        assertTrue(siblingSecret.exists())
        assertEquals(listOf<Byte>(1, 2, 3), siblingSecret.readBytes().toList())

        // Verify valid save & delete succeed inside postcards/
        assertTrue(IslandExtrasStore.savePostcardPng(filesDir, "pc_safe01.png", byteArrayOf(4, 5, 6)))
        val safeFile = IslandExtrasStore.postcardFile(filesDir, "pc_safe01.png")
        assertNotNull(safeFile)
        assertTrue(safeFile!!.exists())
        assertTrue(IslandExtrasStore.deletePostcardPng(filesDir, "pc_safe01.png"))
        assertFalse(safeFile.exists())
    }

    @Test
    fun sanitizesShareExportFilenames() {
        assertEquals("secret.png", SecurityGuards.sanitizeShareFileName("../../secret.png"))
        assertEquals("bad.json", SecurityGuards.sanitizeShareFileName("C:\\temp\\bad.json"))
        assertEquals("pixel_island_export.bin", SecurityGuards.sanitizeShareFileName("///"))
        assertEquals("pixel_island_export.bin", SecurityGuards.sanitizeShareFileName(null))
        val longResult = SecurityGuards.sanitizeShareFileName("a".repeat(200) + ".png")
        assertTrue(longResult.length <= 80)
        assertFalse(longResult.contains(".."))
        assertFalse(longResult.contains("/"))
    }

    @Test
    fun rejectsCorruptedAndIncompleteBackups() {
        val corrupted = BackupValidator.validateFullBackup("{not valid json!!!")
        assertTrue(corrupted is BackupValidationResult.Invalid)

        val empty = BackupValidator.validateFullBackup("   ")
        assertTrue(empty is BackupValidationResult.Invalid)

        val wrongApp = BackupValidator.validateFullBackup(
            SerializationHelper.backupAdapter.toJson(validBackupBundle(appName = "Other App"))
        )
        assertTrue(wrongApp is BackupValidationResult.Invalid)

        val unsupportedVersion = BackupValidator.validateFullBackup(
            SerializationHelper.backupAdapter.toJson(validBackupBundle(formatVersion = 99))
        )
        assertTrue(unsupportedVersion is BackupValidationResult.Invalid)

        val missingTiles = BackupValidator.validateFullBackup(
            SerializationHelper.backupAdapter.toJson(validBackupBundle(tilesJson = "[]"))
        )
        assertTrue(missingTiles is BackupValidationResult.Invalid)

        val malformedNestedTable = BackupValidator.validateFullBackup(
            SerializationHelper.backupAdapter.toJson(validBackupBundle(assetsJson = "{broken"))
        )
        assertTrue(malformedNestedTable is BackupValidationResult.Invalid)

        val badIslandDims = BackupValidator.validateFullBackup(
            SerializationHelper.backupAdapter.toJson(
                validBackupBundle(settingsJson = SerializationHelper.objToJson(GameSettingsEntity(islandWidth = 999, islandHeight = 12)))
            )
        )
        assertTrue(badIslandDims is BackupValidationResult.Invalid)
    }

    @Test
    fun rejectsBackupContainingMaliciousPostcardFilename() {
        val maliciousExtras = IslandExtrasState(
            postcards = listOf(
                SavedPostcard(
                    id = "pc_evil",
                    fileName = "../pixel_island_local.db",
                    caption = "Evil",
                    season = "SPRING",
                    weather = "SUNNY",
                    lighting = "DAY",
                    createdAt = 1L
                )
            )
        )
        val json = SerializationHelper.backupAdapter.toJson(
            validBackupBundle(islandExtrasJson = IslandExtrasStore.toJson(maliciousExtras))
        )
        val result = BackupValidator.validateFullBackup(json)
        assertTrue("Expected backup with traversal postcard filename to be rejected", result is BackupValidationResult.Invalid)
    }

    @Test
    fun acceptsValidBackupAndStrictJsonHelpersRejectBadInput() {
        val validJson = SerializationHelper.backupAdapter.toJson(validBackupBundle())
        val result = BackupValidator.validateFullBackup(validJson)
        assertTrue(result is BackupValidationResult.Valid)

        var threwList = false
        try {
            SerializationHelper.parseJsonListStrict<IslandTileEntity>("{not array}", "tiles")
        } catch (_: IllegalArgumentException) {
            threwList = true
        }
        assertTrue(threwList)

        var threwObj = false
        try {
            SerializationHelper.parseJsonObjStrict<GameSettingsEntity>("   ", "settings")
        } catch (_: IllegalArgumentException) {
            threwObj = true
        }
        assertTrue(threwObj)
    }

    @Test
    fun rejectsOversizedStreamsAndUnsafeImageDimensions() {
        val payload = ByteArray(1024) { 0x42 }
        var threw = false
        try {
            SecurityGuards.readBytesWithLimit(ByteArrayInputStream(payload), 512L)
        } catch (_: SecurityGuards.FileTooLargeException) {
            threw = true
        }
        assertTrue(threw)

        var textThrew = false
        try {
            SecurityGuards.readTextWithLimit(ByteArrayInputStream(payload), 256L)
        } catch (_: SecurityGuards.FileTooLargeException) {
            textThrew = true
        }
        assertTrue(textThrew)

        assertFalse(SecurityGuards.isSafeImageDimensions(0, 100))
        assertFalse(SecurityGuards.isSafeImageDimensions(-5, 100))
        assertFalse(SecurityGuards.isSafeImageDimensions(20_000, 20_000))
        assertFalse(SecurityGuards.isSafeImageDimensions(4097, 10))
        assertTrue(SecurityGuards.isSafeImageDimensions(1024, 768))
        assertTrue(SecurityGuards.computeSafeInSampleSize(2048, 2048, 128) >= 8)
    }

    @Test
    fun validatesCharacterBundlesAndRejectsOversizedOrBadVersions() {
        assertTrue(BackupValidator.validateCharacterBundle("{bad") is CharacterBundleValidationResult.Invalid)
        assertTrue(
            BackupValidator.validateCharacterBundle("""{"formatVersion":99,"name":"A","pronouns":"they","personality":"COZY","personalityDescription":"","hobbies":"","likes":"","dislikes":"","dialogueStyle":"Warm","customLines":""}""")
                is CharacterBundleValidationResult.Invalid
        )
        assertTrue(
            BackupValidator.validateCharacterBundle("""{"formatVersion":1,"name":"A","pronouns":"they","personality":"COZY","personalityDescription":"","hobbies":"","likes":"","dislikes":"","dialogueStyle":"Warm","customLines":"","spriteAssetBase64":"AAAA","spriteWidth":999,"spriteHeight":16}""")
                is CharacterBundleValidationResult.Invalid
        )
        val ok = BackupValidator.validateCharacterBundle(
            """{"formatVersion":1,"name":"  Pip  ","pronouns":"she/her","personality":"COZY","personalityDescription":"Kind","hobbies":"Tea","likes":"Cake","dislikes":"Rain","dialogueStyle":"Warm","customLines":"Hi!"}"""
        )
        assertTrue(ok is CharacterBundleValidationResult.Valid)
        assertEquals("Pip", (ok as CharacterBundleValidationResult.Valid).bundle.name)
    }

    @Test
    fun atomicWriteSlotValidationExtrasSanitizationAndStalePruning() {
        val dir = tempFolder.newFolder("app_files")
        val target = File(dir, "state.json")
        assertTrue(SecurityGuards.writeTextAtomic(target, "{\"v\":1}"))
        assertEquals("{\"v\":1}", SecurityGuards.readLocalTextSafely(target))
        assertTrue(SecurityGuards.writeTextAtomic(target, "{\"v\":2}"))
        assertEquals("{\"v\":2}", SecurityGuards.readLocalTextSafely(target))
        assertFalse(File(dir, "state.json.tmp").exists())

        // Invalid slot with no tiles is rejected
        val invalidSlot = IslandSlotSnapshot(1, "Empty", 16, 12, emptyList(), emptyList())
        assertFalse(IslandSlotStore.saveSlot(dir, invalidSlot))

        // Valid slot persists cleanly
        val validSlot = IslandSlotSnapshot(
            slotIndex = 2,
            name = "Cozy Cove",
            width = 16,
            height = 12,
            tiles = listOf(IslandTileEntity("0_0", 0, 0, "GRASS")),
            objects = emptyList()
        )
        assertTrue(IslandSlotStore.saveSlot(dir, validSlot))
        assertEquals("Cozy Cove", IslandSlotStore.loadSlot(dir, 2)?.name)

        // IslandExtrasStore.fromJson strips unsafe postcards and clamps volume/slot
        val unsafeExtrasJson = """
            {
              "musicVolume": 9.0,
              "activeSlotIndex": 99,
              "postcards": [
                {"id":"1","fileName":"../escape.png","caption":"Bad","season":"SPRING","weather":"SUNNY","lighting":"DAY","createdAt":1},
                {"id":"2","fileName":"pc_good1.png","caption":"Good","season":"SPRING","weather":"SUNNY","lighting":"DAY","createdAt":2}
              ]
            }
        """.trimIndent()
        val parsed = IslandExtrasStore.fromJson(unsafeExtrasJson)
        assertNotNull(parsed)
        assertEquals(1f, parsed!!.musicVolume)
        assertEquals(3, parsed.activeSlotIndex)
        assertEquals(listOf("pc_good1.png"), parsed.postcards.map { it.fileName })

        // Prune removes only stale files
        val exports = File(dir, "exports").apply { mkdirs() }
        val oldFile = File(exports, "old.png").apply {
            writeBytes(byteArrayOf(1))
            setLastModified(1_000L)
        }
        val freshFile = File(exports, "fresh.png").apply {
            writeBytes(byteArrayOf(2))
            setLastModified(100_000_000L)
        }
        SecurityGuards.pruneStaleFiles(exports, maxAgeMs = 10_000L, nowMs = 100_000_000L)
        assertFalse(oldFile.exists())
        assertTrue(freshFile.exists())
    }
}
