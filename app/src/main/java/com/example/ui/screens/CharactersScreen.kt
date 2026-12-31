package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.CharacterEntity
import com.example.data.model.AssetCategory
import com.example.data.model.IslandFestivals
import com.example.data.model.PersonalityTrait
import com.example.data.model.RelationshipStatus
import com.example.data.model.VillagerJob
import com.example.security.SecurityGuards
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.example.ui.components.AssetThumbnailTile
import com.example.ui.components.CollapsibleAssetSection
import com.example.ui.components.CozyCard
import com.example.ui.components.LayeredCharacterSprite
import com.example.ui.components.MeterBar
import com.example.ui.components.PixelSpriteImage
import com.example.viewmodel.PixelIslandViewModel
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun CharactersScreen(
    vm: PixelIslandViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val characters by vm.characters.collectAsStateWithLifecycle()
    val relationships by vm.relationships.collectAsStateWithLifecycle()
    val events by vm.lifeEvents.collectAsStateWithLifecycle()
    val assets by vm.assets.collectAsStateWithLifecycle()
    val animations by vm.animations.collectAsStateWithLifecycle()
    val objects by vm.placedObjects.collectAsStateWithLifecycle()
    val islandExtras by vm.islandExtras.collectAsStateWithLifecycle()

    val assetMap = remember(assets) { assets.associateBy { it.id } }
    val charMap = remember(characters) { characters.associateBy { it.id } }
    val buildings = remember(objects) { objects.filter { it.isBuilding } }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Islanders, 1 = Relationships, 2 = Chronicle
    var chronicleFilter by remember { mutableStateOf("ALL") }
    var chronicleSearch by remember { mutableStateOf("") }
    var editingCharacter by remember { mutableStateOf<CharacterEntity?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var pendingExportChar by remember { mutableStateOf<CharacterEntity?>(null) }
    var welcomeChildPair by remember { mutableStateOf<Pair<CharacterEntity, CharacterEntity>?>(null) }

    val exportCharLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val ch = pendingExportChar
        if (uri != null && ch != null) {
            scope.launch {
                val json = vm.exportCharacterJson(ch)
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    vm.emitToast("Exported ${ch.name} backup file!")
                }.onFailure {
                    vm.emitToast("Could not save character file.")
                }
            }
        }
        pendingExportChar = null
    }

    val importCharLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            SecurityGuards.readTextWithLimit(stream, SecurityGuards.MAX_CHAR_JSON_BYTES)
                        }
                    }
                }
                result.onSuccess { json ->
                    if (!json.isNullOrBlank()) {
                        vm.importCharacterJson(json)
                    } else {
                        vm.emitToast("Character file was empty.")
                    }
                }.onFailure { err ->
                    if (err is SecurityGuards.FileTooLargeException) {
                        vm.emitToast(err.message ?: "Character file is too large.")
                    } else {
                        vm.emitToast("Could not open character file.")
                    }
                }
            }
        }
    }

    if (editingCharacter != null || isCreatingNew) {
        CharacterEditorSubScreen(
            initial = editingCharacter,
            assets = assets,
            animations = animations,
            buildings = buildings,
            initialJob = editingCharacter?.let { VillagerJob.fromName(islandExtras.villagerJobs[it.id]) } ?: VillagerJob.NONE,
            initialExtraAccessories = editingCharacter?.let { islandExtras.extraAccessories[it.id].orEmpty() } ?: emptyList(),
            onToggleExtraAccessory = { charId, assetId -> vm.toggleLayeredAccessory(charId, assetId) },
            onBack = {
                editingCharacter = null
                isCreatingNew = false
            },
            onSave = { saved, chosenJob ->
                vm.saveCharacter(saved)
                vm.setVillagerJob(saved.id, chosenJob)
                if (saved.birthdayMonth in 1..12 && saved.birthdayDay in 1..31) {
                    vm.setVillagerBirthday(saved.id, saved.birthdayMonth, saved.birthdayDay.coerceAtMost(28))
                }
                editingCharacter = null
                isCreatingNew = false
            },
            modifier = modifier
        )
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Community & Life", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Conventional local simulation • No generative AI",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { importCharLauncher.launch(arrayOf("application/json", "text/*")) },
                            modifier = Modifier.testTag("char_import_btn")
                        ) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = "Import character file")
                        }
                        Button(
                            onClick = { isCreatingNew = true },
                            modifier = Modifier.testTag("char_create_btn")
                        ) {
                            Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Create")
                        }
                    }
                }
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Islanders") }, icon = { Icon(Icons.Rounded.People, null, Modifier.size(18.dp)) })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Bonds") }, icon = { Icon(Icons.Rounded.Favorite, null, Modifier.size(18.dp)) })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Life Feed") }, icon = { Icon(Icons.Rounded.AutoStories, null, Modifier.size(18.dp)) })
                }
            }
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(characters, key = { it.id }) { ch ->
                        val trait = runCatching { PersonalityTrait.valueOf(ch.personality) }.getOrDefault(PersonalityTrait.COZY)
                        val homeName = buildings.firstOrNull { it.id == ch.homeBuildingId }?.customLabel ?: "Unassigned"
                        CozyCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    LayeredCharacterSprite(
                                        baseSprite = assetMap[ch.spriteAssetId],
                                        hairOverlay = ch.hairAssetId?.let { assetMap[it] },
                                        outfitOverlay = ch.outfitAssetId?.let { assetMap[it] },
                                        accessoryOverlay = ch.accessoryAssetId?.let { assetMap[it] },
                                        extraOverlays = islandExtras.extraAccessories[ch.id].orEmpty().mapNotNull { assetMap[it] },
                                        contentDescription = "${ch.name} avatar",
                                        modifier = Modifier.size(62.dp).padding(4.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    val chJob = VillagerJob.fromName(islandExtras.villagerJobs[ch.id])
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(ch.name, style = MaterialTheme.typography.titleMedium)
                                        if (chJob != VillagerJob.NONE) {
                                            Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                                Text("${chJob.emoji} ${chJob.label}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                            }
                                        }
                                        if (ch.isChild) {
                                            Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                                                Text("Child", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                            }
                                        }
                                    }
                                    Text("${ch.pronouns} • ${trait.emoji} ${trait.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    Text("Home: $homeName • Hobbies: ${ch.hobbies.ifBlank { "Relaxing" }}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (ch.personalityDescription.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(ch.personalityDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                IconButton(onClick = {
                                    val line = vm.talkToCharacter(ch)
                                    vm.emitToast("${ch.name}: “$line”")
                                }) { Icon(Icons.Rounded.ChatBubble, "Talk to ${ch.name}") }
                                IconButton(onClick = {
                                    pendingExportChar = ch
                                    exportCharLauncher.launch("${ch.name.lowercase().replace(" ", "_")}.json")
                                }) { Icon(Icons.Rounded.FileDownload, "Export ${ch.name}") }
                                IconButton(onClick = { editingCharacter = ch }) {
                                    Icon(Icons.Rounded.Edit, "Edit ${ch.name}")
                                }
                                IconButton(onClick = { vm.deleteCharacter(ch.id) }) {
                                    Icon(Icons.Rounded.Delete, "Delete ${ch.name}")
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        val friendsCount = relationships.count { it.status == RelationshipStatus.FRIEND.name || it.status == RelationshipStatus.BEST_FRIEND.name }
                        val romanticCount = relationships.count { it.status == RelationshipStatus.CRUSH.name || it.status == RelationshipStatus.DATING.name }
                        val marriedRels = relationships.filter { it.status == RelationshipStatus.MARRIED.name }
                        val arguingCount = relationships.count { it.isArguing }
                        val children = characters.filter { it.isChild && it.parentIdsCsv.isNotBlank() }

                        CozyCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)) {
                            Text("Household & Relationship Summary", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surface) {
                                    Text("Friends: $friendsCount", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surface) {
                                    Text("Romance: $romanticCount", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surface) {
                                    Text("Married: ${marriedRels.size}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                                if (arguingCount > 0) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.errorContainer) {
                                        Text("Arguing: $arguingCount", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                            }
                            if (marriedRels.isNotEmpty() || children.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text("Family Tree", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                marriedRels.forEach { mr ->
                                    val pa = charMap[mr.charAId]?.name ?: "?"
                                    val pb = charMap[mr.charBId]?.name ?: "?"
                                    Text("• $pa ♥ $pb (Married)", style = MaterialTheme.typography.bodySmall)
                                }
                                children.forEach { kid ->
                                    val parents = kid.parentIdsCsv.split(",").mapNotNull { charMap[it]?.name }.joinToString(" & ")
                                    Text("  └ ${kid.name} (child of ${parents.ifBlank { "islanders" }})", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (buildings.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text("Households", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                buildings.forEach { bld ->
                                    val residents = characters.filter { it.homeBuildingId == bld.id }
                                    if (residents.isNotEmpty()) {
                                        Text(
                                            "• ${bld.customLabel.ifBlank { bld.name }}: ${residents.joinToString { it.name }}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        val cal = Calendar.getInstance()
                        val monthNames = listOf("", "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
                        val todayMonth = cal.get(Calendar.MONTH) + 1
                        val todayDay = cal.get(Calendar.DAY_OF_MONTH)
                        val birthdays = characters.filter { it.birthdayMonth in 1..12 && it.birthdayDay in 1..31 }
                        val anniversaries = relationships.filter { it.status == RelationshipStatus.MARRIED.name || it.status == RelationshipStatus.DATING.name }
                        val annFmt = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }

                        CozyCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)) {
                            Text("Cozy Event Calendar", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Today: ${monthNames[todayMonth]} $todayDay",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            Text("Seasonal Festivals", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            IslandFestivals.all.forEach { fest ->
                                val isToday = fest.month == todayMonth && fest.day == todayDay
                                Text(
                                    "${fest.emoji} ${monthNames[fest.month]} ${fest.day}: ${fest.title}" + if (isToday) " (Today!)" else "",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (birthdays.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text("Islander Birthdays", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                birthdays.sortedWith(compareBy({ it.birthdayMonth }, { it.birthdayDay })).forEach { b ->
                                    val isToday = b.birthdayMonth == todayMonth && b.birthdayDay == todayDay
                                    Text(
                                        "🎂 ${monthNames[b.birthdayMonth]} ${b.birthdayDay}: ${b.name}" + if (isToday) " (Today!)" else "",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            if (anniversaries.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text("Anniversaries", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                anniversaries.forEach { rel ->
                                    val pa = charMap[rel.charAId]?.name ?: "?"
                                    val pb = charMap[rel.charBId]?.name ?: "?"
                                    val label = if (rel.status == RelationshipStatus.MARRIED.name) "Wedding" else "Dating"
                                    val savedMd = islandExtras.anniversaries[rel.id]?.split("-")
                                    val dateText = if (savedMd != null && savedMd.size == 2) {
                                        val m = savedMd[0].toIntOrNull() ?: 0
                                        val d = savedMd[1].toIntOrNull() ?: 0
                                        if (m in 1..12 && d in 1..31) {
                                            val isToday = m == todayMonth && d == todayDay
                                            "${monthNames[m]} $d" + if (isToday) " (Today!)" else ""
                                        } else annFmt.format(Date(rel.updatedAt))
                                    } else annFmt.format(Date(rel.updatedAt))
                                    Text(
                                        "💖 $dateText: $pa & $pb ($label)",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = { vm.triggerRandomIslandEvent() },
                            modifier = Modifier.fillMaxWidth().testTag("trigger_social_event_btn")
                        ) {
                            Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Trigger Cozy Social Event")
                        }
                    }
                    items(relationships, key = { it.id }) { rel ->
                        val a = charMap[rel.charAId]
                        val b = charMap[rel.charBId]
                        if (a == null || b == null) return@items
                        val st = runCatching { RelationshipStatus.valueOf(rel.status) }.getOrDefault(RelationshipStatus.ACQUAINTANCE)
                        CozyCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    LayeredCharacterSprite(
                                        baseSprite = assetMap[a.spriteAssetId],
                                        hairOverlay = a.hairAssetId?.let { assetMap[it] },
                                        outfitOverlay = a.outfitAssetId?.let { assetMap[it] },
                                        accessoryOverlay = a.accessoryAssetId?.let { assetMap[it] },
                                        contentDescription = a.name,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text("${a.name} & ${b.name}", style = MaterialTheme.typography.titleSmall)
                                    LayeredCharacterSprite(
                                        baseSprite = assetMap[b.spriteAssetId],
                                        hairOverlay = b.hairAssetId?.let { assetMap[it] },
                                        outfitOverlay = b.outfitAssetId?.let { assetMap[it] },
                                        accessoryOverlay = b.accessoryAssetId?.let { assetMap[it] },
                                        contentDescription = b.name,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                                Surface(shape = RoundedCornerShape(8.dp), color = Color(st.colorHex).copy(alpha = 0.2f)) {
                                    Text(
                                        st.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(st.colorHex),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(rel.lastEvent, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            MeterBar("Friendship", rel.friendship, Color(0xFF4F9B66), Modifier.fillMaxWidth())
                            if (!a.isChild && !b.isChild && st != RelationshipStatus.FAMILY) {
                                Spacer(Modifier.height(4.dp))
                                MeterBar("Romance", rel.romance, Color(0xFFD96C94), Modifier.fillMaxWidth())
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(onClick = { vm.triggerManualSocialAction("chat", a, b) }) {
                                    Icon(Icons.Rounded.ChatBubble, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Hang Out")
                                }
                                OutlinedButton(onClick = { vm.triggerManualSocialAction("gift", a, b) }) {
                                    Icon(Icons.Rounded.CardGiftcard, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Gift")
                                }
                                if (rel.isArguing) {
                                    Button(onClick = { vm.triggerManualSocialAction("reconcile", a, b) }) {
                                        Icon(Icons.Rounded.Handshake, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Reconcile")
                                    }
                                } else if (!a.isChild && !b.isChild && st != RelationshipStatus.FAMILY) {
                                    if (rel.friendship >= 35 && st != RelationshipStatus.MARRIED) {
                                        OutlinedButton(onClick = { vm.triggerManualSocialAction("date", a, b) }) {
                                            Icon(Icons.Rounded.Favorite, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Date")
                                        }
                                    }
                                    if (rel.romance >= 72 && st != RelationshipStatus.MARRIED) {
                                        Button(onClick = { vm.triggerManualSocialAction("marry", a, b) }) {
                                            Text("Marry 💍")
                                        }
                                    }
                                    if (st == RelationshipStatus.MARRIED) {
                                        Button(onClick = { welcomeChildPair = a to b }) {
                                            Icon(Icons.Rounded.ChildCare, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Welcome Child")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                val filteredEvents = remember(events, chronicleFilter, chronicleSearch) {
                    events.filter { ev ->
                        val catOk = chronicleFilter == "ALL" ||
                            ev.eventCategory.equals(chronicleFilter, ignoreCase = true) ||
                            (chronicleFilter == "ROMANCE" && ev.iconType == "heart") ||
                            (chronicleFilter == "ARGUMENT" && ev.iconType == "argument") ||
                            (chronicleFilter == "FAMILY" && ev.iconType == "baby") ||
                            (chronicleFilter == "GIFT" && ev.iconType == "gift")
                        val queryOk = chronicleSearch.isBlank() || ev.summary.contains(chronicleSearch.trim(), ignoreCase = true)
                        catOk && queryOk
                    }
                }
                val dateFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
                Column(modifier = Modifier.fillMaxSize()) {
                    OutlinedTextField(
                        value = chronicleSearch,
                        onValueChange = { chronicleSearch = it },
                        label = { Text("Search chronicle") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("chronicle_search_input")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "ALL" to "All",
                            "SOCIAL" to "Social",
                            "ROMANCE" to "Romance",
                            "FAMILY" to "Family",
                            "GIFT" to "Gifts",
                            "ARGUMENT" to "Arguments",
                            "MILESTONE" to "Milestones"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = chronicleFilter == key,
                                onClick = { chronicleFilter = key },
                                label = { Text(label) }
                            )
                        }
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (filteredEvents.isEmpty()) {
                            item {
                                CozyCard {
                                    Text(
                                        "No chronicle entries match this filter yet.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(filteredEvents, key = { it.id }) { ev ->
                                val badgeEmoji = when (ev.iconType) {
                                    "heart" -> "💖"
                                    "gift" -> "🎁"
                                    "argument" -> "⚡"
                                    "baby" -> "🌱"
                                    "home" -> "🏠"
                                    "music" -> "🎵"
                                    "star" -> "⭐"
                                    else -> "💬"
                                }
                                CozyCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("$badgeEmoji ${ev.eventCategory.lowercase().replaceFirstChar { it.uppercase() }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        Text(dateFmt.format(Date(ev.timestamp)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(ev.summary, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    welcomeChildPair?.let { (pA, pB) ->
        var childName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { welcomeChildPair = null },
            title = { Text("Welcome a Child 🌱") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${pA.name} & ${pB.name} are ready to welcome a new family member!")
                    OutlinedTextField(
                        value = childName,
                        onValueChange = { childName = it },
                        label = { Text("Child's Name") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.welcomeChildForCouple(pA, pB, childName)
                    welcomeChildPair = null
                }) { Text("Welcome Home") }
            },
            dismissButton = {
                TextButton(onClick = { welcomeChildPair = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CharacterEditorSubScreen(
    initial: CharacterEntity?,
    assets: List<com.example.data.model.PixelAsset>,
    animations: List<com.example.data.model.AnimationProject>,
    buildings: List<com.example.data.local.PlacedObjectEntity>,
    initialJob: VillagerJob,
    initialExtraAccessories: List<String>,
    onToggleExtraAccessory: (String, String) -> Unit,
    onBack: () -> Unit,
    onSave: (CharacterEntity, VillagerJob) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val assetMap = remember(assets) { assets.associateBy { it.id } }
    val spriteChoices = remember(assets) { assets.filter { it.category == AssetCategory.CHARACTER_SPRITE || !it.isStarter } }
    val portraitChoices = remember(assets) { assets.filter { it.category == AssetCategory.PORTRAIT || it.category == AssetCategory.CHARACTER_SPRITE || !it.isStarter } }
    val hairChoices = remember(assets) { assets.filter { it.category == AssetCategory.HAIRSTYLE } }
    val clothChoices = remember(assets) { assets.filter { it.category == AssetCategory.CLOTHING } }
    val accessoryChoices = remember(assets) { assets.filter { it.category == AssetCategory.ACCESSORY } }

    var name by remember { mutableStateOf(initial?.name ?: "") }
    var pronouns by remember { mutableStateOf(initial?.pronouns ?: "they/them") }
    var personality by remember { mutableStateOf(runCatching { PersonalityTrait.valueOf(initial?.personality ?: "COZY") }.getOrDefault(PersonalityTrait.COZY)) }
    var description by remember { mutableStateOf(initial?.personalityDescription ?: "") }
    var hobbies by remember { mutableStateOf(initial?.hobbies ?: "") }
    var likes by remember { mutableStateOf(initial?.likes ?: "") }
    var dislikes by remember { mutableStateOf(initial?.dislikes ?: "") }
    var dialogueStyle by remember { mutableStateOf(initial?.dialogueStyle ?: "Warm") }
    var customLines by remember { mutableStateOf(initial?.customLines ?: "") }
    var spriteId by remember { mutableStateOf(initial?.spriteAssetId ?: spriteChoices.firstOrNull()?.id ?: "asset_char_custom") }
    var portraitId by remember { mutableStateOf(initial?.portraitAssetId ?: portraitChoices.firstOrNull()?.id ?: "asset_port_custom") }
    var hairAssetId by remember { mutableStateOf(initial?.hairAssetId) }
    var outfitAssetId by remember { mutableStateOf(initial?.outfitAssetId) }
    var accessoryAssetId by remember { mutableStateOf(initial?.accessoryAssetId) }
    var idleAnimId by remember { mutableStateOf(initial?.idleAnimId) }
    var walkAnimId by remember { mutableStateOf(initial?.walkAnimId) }
    var talkAnimId by remember { mutableStateOf(initial?.talkAnimId) }
    var homeId by remember { mutableStateOf(initial?.homeBuildingId) }
    var favoriteBuildingId by remember { mutableStateOf(initial?.favoriteBuildingId) }
    var birthdayMonth by remember { mutableIntStateOf(initial?.birthdayMonth ?: 0) }
    var birthdayDay by remember { mutableIntStateOf(initial?.birthdayDay ?: 0) }
    var villagerJob by remember { mutableStateOf(initialJob) }
    var extraAccIds by remember { mutableStateOf(initialExtraAccessories) }
    var baseLookExpanded by remember { mutableStateOf(true) }
    var outfitSectionExpanded by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                Text(if (initial == null) "Create Original Islander" else "Edit ${initial.name}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Button(onClick = {
                    onSave(
                        (initial ?: CharacterEntity(
                            id = "char_${UUID.randomUUID().toString().take(8)}",
                            name = "",
                            pronouns = "they/them",
                            personality = "COZY",
                            personalityDescription = "",
                            hobbies = "",
                            likes = "",
                            dislikes = "",
                            dialogueStyle = "Warm",
                            customLines = "",
                            spriteAssetId = spriteId,
                            portraitAssetId = portraitId
                        )).copy(
                            name = name.ifBlank { "Islander" },
                            pronouns = pronouns.ifBlank { "they/them" },
                            personality = personality.name,
                            personalityDescription = description,
                            hobbies = hobbies,
                            likes = likes,
                            dislikes = dislikes,
                            dialogueStyle = dialogueStyle,
                            customLines = customLines,
                            spriteAssetId = spriteId,
                            portraitAssetId = portraitId,
                            hairAssetId = hairAssetId,
                            outfitAssetId = outfitAssetId,
                            accessoryAssetId = accessoryAssetId,
                            idleAnimId = idleAnimId,
                            walkAnimId = walkAnimId,
                            talkAnimId = talkAnimId,
                            homeBuildingId = homeId,
                            favoriteBuildingId = favoriteBuildingId,
                            birthdayMonth = birthdayMonth,
                            birthdayDay = if (birthdayMonth == 0) 0 else birthdayDay.coerceIn(1, 31)
                        ),
                        villagerJob
                    )
                }) { Text("Save") }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Live Layered Character Preview
            CozyCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        LayeredCharacterSprite(
                            baseSprite = assetMap[spriteId],
                            hairOverlay = hairAssetId?.let { assetMap[it] },
                            outfitOverlay = outfitAssetId?.let { assetMap[it] },
                            accessoryOverlay = accessoryAssetId?.let { assetMap[it] },
                            extraOverlays = extraAccIds.mapNotNull { assetMap[it] },
                            contentDescription = "Live layered preview",
                            showCheckerboard = true,
                            modifier = Modifier.size(74.dp).padding(4.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name.ifBlank { "New Islander" }, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Live layered preview (sprite + hair + outfit + ${1 + extraAccIds.size} accessory layers)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = pronouns, onValueChange = { pronouns = it }, label = { Text("Pronouns (e.g. she/her, he/him, they/them)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            val spriteName = assetMap[spriteId]?.name ?: "Default"
            val portraitName = assetMap[portraitId]?.name ?: "Default"
            CollapsibleAssetSection(
                title = "Sprite & Portrait",
                subtitle = "$spriteName • $portraitName",
                count = spriteChoices.size,
                expanded = baseLookExpanded,
                onToggle = { baseLookExpanded = !baseLookExpanded },
                headerTestTag = "char_base_look_section"
            ) {
                Text("Sprite (includes your Pixel Studio creations!)", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(spriteChoices, key = { it.id }) { a ->
                        AssetThumbnailTile(
                            asset = a,
                            selected = spriteId == a.id,
                            onClick = { spriteId = a.id },
                            thumbnailSizeDp = 42,
                            widthDp = 76
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Portrait", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(portraitChoices, key = { it.id }) { a ->
                        AssetThumbnailTile(
                            asset = a,
                            selected = portraitId == a.id,
                            onClick = { portraitId = a.id },
                            thumbnailSizeDp = 42,
                            widthDp = 76
                        )
                    }
                }
            }

            Text("Personality Trait", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(PersonalityTrait.entries) { tr ->
                    FilterChip(
                        selected = personality == tr,
                        onClick = { personality = tr },
                        label = { Text("${tr.emoji} ${tr.label}") }
                    )
                }
            }

            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Personality Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = hobbies, onValueChange = { hobbies = it }, label = { Text("Hobbies & Interests (comma-separated)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = likes, onValueChange = { likes = it }, label = { Text("Likes") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = dislikes, onValueChange = { dislikes = it }, label = { Text("Dislikes") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = dialogueStyle, onValueChange = { dialogueStyle = it }, label = { Text("Dialogue Style (e.g. Warm, Witty, Quiet)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text(
                "Tap a tag to add mood or time-of-day catchphrases:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("[morning]" to "Morning", "[night]" to "Night", "[happy]" to "Happy", "[tired]" to "Tired")) { (tag, label) ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            val sep = if (customLines.isBlank() || customLines.endsWith("\n")) "" else "\n"
                            customLines = "$customLines$sep$tag "
                        },
                        label = { Text(label) },
                        modifier = Modifier.testTag("dialogue_tag_$label")
                    )
                }
            }
            OutlinedTextField(value = customLines, onValueChange = { customLines = it }, label = { Text("Custom Dialogue Lines (one per line)") }, minLines = 3, modifier = Modifier.fillMaxWidth())

            // Layered Pixel Hair, Clothing & Accessory Pickers (collapsible)
            val layerableChoices = remember(clothChoices, accessoryChoices) {
                (accessoryChoices + clothChoices).distinctBy { it.id }
            }
            val equippedCount = listOfNotNull(hairAssetId, outfitAssetId, accessoryAssetId).size + extraAccIds.size
            val outfitSummary = buildList {
                hairAssetId?.let { assetMap[it]?.name }?.let { add(it) }
                outfitAssetId?.let { assetMap[it]?.name }?.let { add(it) }
                accessoryAssetId?.let { assetMap[it]?.name }?.let { add(it) }
                if (extraAccIds.isNotEmpty()) add("+${extraAccIds.size} extra")
            }.joinToString(" • ").ifBlank { "No overlays equipped" }

            CollapsibleAssetSection(
                title = "Hair, Outfit & Accessories",
                subtitle = outfitSummary,
                count = if (equippedCount > 0) equippedCount else null,
                expanded = outfitSectionExpanded,
                onToggle = { outfitSectionExpanded = !outfitSectionExpanded },
                headerTestTag = "char_outfit_section"
            ) {
                Text("Hairstyle Overlay", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    item {
                        FilterChip(selected = hairAssetId == null, onClick = { hairAssetId = null }, label = { Text("None") })
                    }
                    items(hairChoices, key = { it.id }) { a ->
                        AssetThumbnailTile(
                            asset = a,
                            selected = hairAssetId == a.id,
                            onClick = { hairAssetId = a.id },
                            showCheckerboard = true,
                            thumbnailSizeDp = 40,
                            widthDp = 74
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("Clothing Overlay", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    item {
                        FilterChip(selected = outfitAssetId == null, onClick = { outfitAssetId = null }, label = { Text("None") })
                    }
                    items(clothChoices, key = { it.id }) { a ->
                        AssetThumbnailTile(
                            asset = a,
                            selected = outfitAssetId == a.id,
                            onClick = { outfitAssetId = a.id },
                            showCheckerboard = true,
                            thumbnailSizeDp = 40,
                            widthDp = 74
                        )
                    }
                }

                if (accessoryChoices.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Accessory Overlay", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        item {
                            FilterChip(selected = accessoryAssetId == null, onClick = { accessoryAssetId = null }, label = { Text("None") })
                        }
                        items(accessoryChoices, key = { it.id }) { a ->
                            AssetThumbnailTile(
                                asset = a,
                                selected = accessoryAssetId == a.id,
                                onClick = { accessoryAssetId = a.id },
                                showCheckerboard = true,
                                thumbnailSizeDp = 40,
                                widthDp = 74
                            )
                        }
                    }
                }

                // Multi-layer Extra Accessories & Outfits (stack up to 4 on top!)
                if (layerableChoices.isNotEmpty() && initial != null) {
                    Spacer(Modifier.height(10.dp))
                    Text("Extra Layered Accessories & Outfits (stack up to 4)", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(layerableChoices, key = { "xlay_${it.id}" }) { a ->
                            val active = a.id in extraAccIds
                            AssetThumbnailTile(
                                asset = a,
                                selected = active,
                                onClick = {
                                    onToggleExtraAccessory(initial.id, a.id)
                                    extraAccIds = if (active) extraAccIds - a.id else (extraAccIds + a.id).takeLast(4)
                                },
                                showCheckerboard = true,
                                thumbnailSizeDp = 40,
                                widthDp = 74,
                                modifier = Modifier.testTag("extra_layer_${a.id}")
                            )
                        }
                    }
                }
            }

            // Villager Job Selector
            Text("Island Job", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(VillagerJob.entries, key = { "job_${it.name}" }) { job ->
                    FilterChip(
                        selected = villagerJob == job,
                        onClick = { villagerJob = job },
                        label = { Text("${job.emoji} ${job.label}") },
                        modifier = Modifier.testTag("job_chip_${job.name}")
                    )
                }
            }

            if (animations.isNotEmpty()) {
                Text("Assigned Idle Animation", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { FilterChip(selected = idleAnimId == null, onClick = { idleAnimId = null }, label = { Text("Default") }) }
                    items(animations, key = { "idle_${it.id}" }) { an ->
                        FilterChip(selected = idleAnimId == an.id, onClick = { idleAnimId = an.id }, label = { Text(an.name) })
                    }
                }
                Text("Assigned Walk Animation", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { FilterChip(selected = walkAnimId == null, onClick = { walkAnimId = null }, label = { Text("Default") }) }
                    items(animations, key = { "walk_${it.id}" }) { an ->
                        FilterChip(selected = walkAnimId == an.id, onClick = { walkAnimId = an.id }, label = { Text(an.name) })
                    }
                }
                Text("Assigned Talk Animation", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { FilterChip(selected = talkAnimId == null, onClick = { talkAnimId = null }, label = { Text("Default") }) }
                    items(animations, key = { "talk_${it.id}" }) { an ->
                        FilterChip(selected = talkAnimId == an.id, onClick = { talkAnimId = an.id }, label = { Text(an.name) })
                    }
                }
            }

            if (buildings.isNotEmpty()) {
                Text("Home", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(selected = homeId == null, onClick = { homeId = null }, label = { Text("None") })
                    }
                    items(buildings, key = { "home_${it.id}" }) { b ->
                        FilterChip(selected = homeId == b.id, onClick = { homeId = b.id }, label = { Text(b.customLabel.ifBlank { b.name }) })
                    }
                }
                Text("Favorite Island Spot", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(selected = favoriteBuildingId == null, onClick = { favoriteBuildingId = null }, label = { Text("None") })
                    }
                    items(buildings, key = { "fav_${it.id}" }) { b ->
                        FilterChip(selected = favoriteBuildingId == b.id, onClick = { favoriteBuildingId = b.id }, label = { Text(b.customLabel.ifBlank { b.name }) })
                    }
                }
            }
            Text("Birthday (optional)", style = MaterialTheme.typography.titleSmall)
            val monthLabels = listOf("Off", "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items((0..12).toList()) { m ->
                    FilterChip(
                        selected = birthdayMonth == m,
                        onClick = {
                            birthdayMonth = m
                            if (m > 0 && birthdayDay == 0) birthdayDay = 1
                        },
                        label = { Text(monthLabels[m]) }
                    )
                }
            }
            if (birthdayMonth > 0) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items((1..31).toList()) { d ->
                        FilterChip(
                            selected = birthdayDay == d,
                            onClick = { birthdayDay = d },
                            label = { Text("$d") }
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
