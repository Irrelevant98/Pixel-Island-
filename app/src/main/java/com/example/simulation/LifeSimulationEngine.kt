package com.example.simulation

import com.example.data.local.CharacterEntity
import com.example.data.local.IslandTileEntity
import com.example.data.local.PlacedObjectEntity
import com.example.data.local.RelationshipEntity
import com.example.data.model.BeachShell
import com.example.data.model.CozyGift
import com.example.data.model.IslandCharacterState
import com.example.data.model.PersonalityTrait
import com.example.data.model.PetWanderState
import com.example.data.model.PixelPoint
import com.example.data.model.RelationshipStatus
import com.example.data.model.TileType
import com.example.data.model.isBedItem
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

data class SimulationInteractionResult(
    val updatedRelationship: RelationshipEntity,
    val summary: String,
    val iconType: String,
    val bubbleA: String,
    val bubbleB: String,
    val moodDeltaA: Int = 0,
    val moodDeltaB: Int = 0
)

/**
 * Pure conventional Kotlin life simulation engine.
 * Uses deterministic trait compatibility, relationship thresholds, and curated dialogue pools.
 */
object LifeSimulationEngine {

    private val rng = Random(System.currentTimeMillis())

    fun relationshipId(idA: String, idB: String): String =
        if (idA <= idB) "${idA}_${idB}" else "${idB}_${idA}"

    private val traitSynergy: Map<Pair<PersonalityTrait, PersonalityTrait>, Int> = mapOf(
        (PersonalityTrait.COZY to PersonalityTrait.GENTLE) to 12,
        (PersonalityTrait.COZY to PersonalityTrait.CURIOUS) to 8,
        (PersonalityTrait.PLAYFUL to PersonalityTrait.SUNNY) to 12,
        (PersonalityTrait.PLAYFUL to PersonalityTrait.CURIOUS) to 9,
        (PersonalityTrait.SHY to PersonalityTrait.GENTLE) to 14,
        (PersonalityTrait.BOLD to PersonalityTrait.PLAYFUL) to 10,
        (PersonalityTrait.GRUMPY to PersonalityTrait.COZY) to 7,
        (PersonalityTrait.GRUMPY to PersonalityTrait.GENTLE) to 10,
        (PersonalityTrait.SUNNY to PersonalityTrait.SHY) to 8
    )

    private fun synergyBetween(a: String, b: String): Int {
        val ta = runCatching { PersonalityTrait.valueOf(a) }.getOrDefault(PersonalityTrait.COZY)
        val tb = runCatching { PersonalityTrait.valueOf(b) }.getOrDefault(PersonalityTrait.COZY)
        if (ta == tb) return 10
        return traitSynergy[ta to tb] ?: traitSynergy[tb to ta] ?: 4
    }

    fun pickDialogueLine(character: CharacterEntity, isEvening: Boolean = false): String {
        val rawCustom = character.customLines
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val matchingCustom = rawCustom.mapNotNull { line ->
            val lower = line.lowercase()
            when {
                lower.startsWith("[morning]") || lower.startsWith("[day]") ->
                    if (!isEvening) line.substringAfter("]").trim() else null
                lower.startsWith("[night]") || lower.startsWith("[evening]") ->
                    if (isEvening) line.substringAfter("]").trim() else null
                lower.startsWith("[happy]") ->
                    if (character.mood >= 75) line.substringAfter("]").trim() else null
                lower.startsWith("[tired]") || lower.startsWith("[low]") ->
                    if (character.mood <= 45) line.substringAfter("]").trim() else null
                else -> line
            }
        }.filter { it.isNotEmpty() }
        if (matchingCustom.isNotEmpty() && (rawCustom.any { it.startsWith("[") } || rng.nextFloat() < 0.55f)) {
            return matchingCustom.random(rng)
        }
        val hobby = character.hobbies.split(",").map { it.trim() }.filter { it.isNotEmpty() }.firstOrNull() ?: "island strolls"
        val like = character.likes.split(",").map { it.trim() }.filter { it.isNotEmpty() }.firstOrNull() ?: "sunny paths"
        val trait = runCatching { PersonalityTrait.valueOf(character.personality) }.getOrDefault(PersonalityTrait.COZY)
        val pool = when (trait) {
            PersonalityTrait.COZY -> listOf(
                "Nothing beats $like on a calm afternoon.",
                "I was just thinking about $hobby.",
                "Take a breath—there's no rush today!",
                "The cottage feels extra warm right now."
            )
            PersonalityTrait.PLAYFUL -> listOf(
                "Race you to the stone plaza!",
                "Who wants to practice $hobby with me?",
                "I bet I can jump over that puddle!",
                "This island needs more $like!"
            )
            PersonalityTrait.CURIOUS -> listOf(
                "Have you checked the beach for neat shells?",
                "I wonder what we should build next!",
                "Did you know $hobby pairs great with tea?",
                "Every tile on this island has a story."
            )
            PersonalityTrait.GENTLE -> listOf(
                "I hope you're being kind to yourself today.",
                "Want to sit near the $like together?",
                "Even quiet days are lovely here.",
                "I'm glad we get to share this little island."
            )
            PersonalityTrait.SUNNY -> listOf(
                "What a bright and cheerful breeze!",
                "I brought extra $like for everyone!",
                "Today feels perfect for $hobby.",
                "You always make this town feel cozy!"
            )
            PersonalityTrait.SHY -> listOf(
                "Oh! Hi... I was just enjoying $hobby.",
                "It's nice when the paths are quiet.",
                "I made a little doodle of $like.",
                "Thanks for stopping by to say hello."
            )
            PersonalityTrait.BOLD -> listOf(
                "Let's host a plaza hangout soon!",
                "I have big plans for our next island expansion.",
                "Who's up for some $hobby right now?",
                "We're building the coziest town around!"
            )
            PersonalityTrait.GRUMPY -> listOf(
                "Hmph... okay fine, the breeze IS pretty nice.",
                "Don't bother me—unless you brought $like.",
                "Maybe $hobby isn't the worst idea today.",
                "...Glad you're around, I guess."
            )
        }
        return pool.random(rng)
    }

    fun computeStatus(rel: RelationshipEntity, charA: CharacterEntity, charB: CharacterEntity): RelationshipStatus {
        val parentsA = charA.parentIdsCsv.split(",").filter { it.isNotBlank() }
        val parentsB = charB.parentIdsCsv.split(",").filter { it.isNotBlank() }
        if (charA.id in parentsB || charB.id in parentsA) return RelationshipStatus.FAMILY
        if (parentsA.isNotEmpty() && parentsA.intersect(parentsB.toSet()).isNotEmpty()) return RelationshipStatus.FAMILY
        if (rel.isArguing) return RelationshipStatus.ARGUING
        if (rel.status == RelationshipStatus.MARRIED.name) return RelationshipStatus.MARRIED
        return when {
            rel.romance >= 72 -> RelationshipStatus.DATING
            rel.romance >= 38 -> RelationshipStatus.CRUSH
            rel.friendship >= 70 -> RelationshipStatus.BEST_FRIEND
            rel.friendship >= 35 -> RelationshipStatus.FRIEND
            else -> RelationshipStatus.ACQUAINTANCE
        }
    }

    fun triggerAutonomousInteraction(
        charA: CharacterEntity,
        charB: CharacterEntity,
        existing: RelationshipEntity?
    ): SimulationInteractionResult {
        val baseId = relationshipId(charA.id, charB.id)
        val rel = existing ?: RelationshipEntity(
            id = baseId,
            charAId = minOf(charA.id, charB.id),
            charBId = maxOf(charA.id, charB.id),
            friendship = 15,
            romance = 0,
            status = RelationshipStatus.ACQUAINTANCE.name
        )
        val isFamily = computeStatus(rel, charA, charB) == RelationshipStatus.FAMILY
        val synergy = synergyBetween(charA.personality, charB.personality)
        val hobbyA = charA.hobbies.split(",").firstOrNull()?.trim().orEmpty().ifBlank { "walking" }

        // If arguing, lean gently toward reconciliation
        if (rel.isArguing) {
            val reconciled = rng.nextFloat() < 0.7f
            return if (reconciled) {
                val updated = rel.copy(
                    isArguing = false,
                    friendship = (rel.friendship + 10).coerceIn(0, 100),
                    status = RelationshipStatus.FRIEND.name,
                    lastEvent = "${charA.name} and ${charB.name} made up over warm snacks.",
                    updatedAt = System.currentTimeMillis()
                )
                SimulationInteractionResult(
                    updatedRelationship = updated.copy(status = computeStatus(updated, charA, charB).name),
                    summary = "${charA.name} & ${charB.name} reconciled with kind words and shared snacks.",
                    iconType = "star",
                    bubbleA = "Sorry!",
                    bubbleB = "Friends!",
                    moodDeltaA = 8,
                    moodDeltaB = 8
                )
            } else {
                val updated = rel.copy(
                    lastEvent = "${charA.name} and ${charB.name} took quiet space to cool off.",
                    updatedAt = System.currentTimeMillis()
                )
                SimulationInteractionResult(
                    updatedRelationship = updated,
                    summary = "${charA.name} & ${charB.name} are still taking a little breather.",
                    iconType = "argument",
                    bubbleA = "Hmph...",
                    bubbleB = "Later...",
                    moodDeltaA = -2,
                    moodDeltaB = -2
                )
            }
        }

        // Small chance of harmless cozy disagreement (e.g., over burnt toast or pineapple)
        val grudgeChance = if (charA.personality == "GRUMPY" || charB.personality == "GRUMPY") 0.14f else 0.06f
        if (!isFamily && rel.friendship >= 20 && rel.status != RelationshipStatus.MARRIED.name && rng.nextFloat() < grudgeChance) {
            val topics = listOf("who gets the sunny bench", "pineapple on toast", "whether frogs wear hats", "tea vs. cocoa")
            val topic = topics.random(rng)
            val updated = rel.copy(
                friendship = (rel.friendship - 4).coerceIn(0, 100),
                isArguing = true,
                status = RelationshipStatus.ARGUING.name,
                lastEvent = "Friendly debate over $topic.",
                updatedAt = System.currentTimeMillis()
            )
            return SimulationInteractionResult(
                updatedRelationship = updated,
                summary = "${charA.name} and ${charB.name} had a silly disagreement about $topic.",
                iconType = "argument",
                bubbleA = "No way!",
                bubbleB = "Hmph!",
                moodDeltaA = -4,
                moodDeltaB = -4
            )
        }

        // Positive friendly or romantic moment
        val friendGain = (4 + synergy / 3 + rng.nextInt(5)).coerceAtLeast(3)
        val allowRomance = !isFamily && !charA.isChild && !charB.isChild && rel.friendship >= 35
        val romanceGain = if (allowRomance && (rel.romance > 0 || rng.nextFloat() < 0.30f)) {
            3 + synergy / 4 + rng.nextInt(6)
        } else 0

        val newFriend = (rel.friendship + friendGain).coerceIn(0, 100)
        val newRomance = (rel.romance + romanceGain).coerceIn(0, 100)
        val isNowRomantic = newRomance > rel.romance && newRomance >= 35

        val eventPair = when {
            rel.status == RelationshipStatus.MARRIED.name -> Triple(
                "${charA.name} and ${charB.name} enjoyed a cozy anniversary picnic together.",
                "heart",
                "Love you!" to "Best day!"
            )
            isNowRomantic && rel.romance < 38 -> Triple(
                "${charA.name} started blushing around ${charB.name} while talking about $hobbyA!",
                "heart",
                "Oh! ✨" to "Hehe~"
            )
            isNowRomantic && newRomance >= 72 && rel.romance < 72 -> Triple(
                "${charA.name} and ${charB.name} went on their first island date and started dating!",
                "heart",
                "💖" to "💖"
            )
            else -> listOf(
                Triple("${charA.name} and ${charB.name} bonded over $hobbyA by the plaza.", "chat", "Fun!" to "Totally!"),
                Triple("${charA.name} shared a warm drink with ${charB.name} at Breeze Cafe.", "food", "Yum!" to "Thanks!"),
                Triple("${charA.name} and ${charB.name} danced to a breezy melody near the shore.", "music", "♪" to "♫"),
                Triple("${charA.name} gifted ${charB.name} a neat seashell.", "star", "For you!" to "Whoa!")
            ).random(rng)
        }

        val updated = rel.copy(
            friendship = newFriend,
            romance = newRomance,
            lastEvent = eventPair.first,
            updatedAt = System.currentTimeMillis()
        )
        val computedStatus = computeStatus(updated, charA, charB)
        return SimulationInteractionResult(
            updatedRelationship = updated.copy(status = computedStatus.name),
            summary = eventPair.first,
            iconType = eventPair.second,
            bubbleA = eventPair.third.first,
            bubbleB = eventPair.third.second,
            moodDeltaA = 5,
            moodDeltaB = 5
        )
    }

    fun applyManualAction(
        action: String, // "chat", "gift", "reconcile", "date", "marry"
        charA: CharacterEntity,
        charB: CharacterEntity,
        existing: RelationshipEntity?
    ): SimulationInteractionResult {
        val rel = existing ?: RelationshipEntity(
            id = relationshipId(charA.id, charB.id),
            charAId = minOf(charA.id, charB.id),
            charBId = maxOf(charA.id, charB.id)
        )
        return when (action) {
            "gift" -> {
                val updated = rel.copy(
                    friendship = (rel.friendship + 14).coerceIn(0, 100),
                    romance = if (!charA.isChild && !charB.isChild && rel.friendship >= 35) (rel.romance + 6).coerceIn(0, 100) else rel.romance,
                    isArguing = false,
                    lastEvent = "${charA.name} gave ${charB.name} a thoughtful handmade gift!",
                    updatedAt = System.currentTimeMillis()
                )
                SimulationInteractionResult(updated.copy(status = computeStatus(updated, charA, charB).name), updated.lastEvent, "star", "For you!", "I love it!", 10, 12)
            }
            "reconcile" -> {
                val updated = rel.copy(
                    isArguing = false,
                    friendship = (rel.friendship + 12).coerceIn(0, 100),
                    lastEvent = "${charA.name} and ${charB.name} talked it out and hugged.",
                    updatedAt = System.currentTimeMillis()
                )
                SimulationInteractionResult(updated.copy(status = computeStatus(updated, charA, charB).name), updated.lastEvent, "star", "I'm sorry", "All good!", 10, 10)
            }
            "date" -> {
                val updated = rel.copy(
                    friendship = (rel.friendship + 8).coerceIn(0, 100),
                    romance = (rel.romance + 18).coerceIn(0, 100),
                    isArguing = false,
                    lastEvent = "${charA.name} and ${charB.name} went on a sunset stroll date!",
                    updatedAt = System.currentTimeMillis()
                )
                SimulationInteractionResult(updated.copy(status = computeStatus(updated, charA, charB).name), updated.lastEvent, "heart", "Sweet!", "Best night!", 12, 12)
            }
            "marry" -> {
                val updated = rel.copy(
                    friendship = 100,
                    romance = 100,
                    isArguing = false,
                    status = RelationshipStatus.MARRIED.name,
                    lastEvent = "${charA.name} and ${charB.name} got married under the plaza lantern! 💍",
                    updatedAt = System.currentTimeMillis()
                )
                SimulationInteractionResult(updated, updated.lastEvent, "heart", "💍", "Yes!", 20, 20)
            }
            else -> {
                val updated = rel.copy(
                    friendship = (rel.friendship + 10).coerceIn(0, 100),
                    lastEvent = "${charA.name} and ${charB.name} had a cozy catch-up chat.",
                    updatedAt = System.currentTimeMillis()
                )
                SimulationInteractionResult(updated.copy(status = computeStatus(updated, charA, charB).name), updated.lastEvent, "chat", "Hi!", "Hey!", 6, 6)
            }
        }
    }

    fun evaluateGiftReaction(character: CharacterEntity, gift: CozyGift): Triple<String, Int, Int> {
        val likesLower = character.likes.lowercase()
        val dislikesLower = character.dislikes.lowercase()
        val hobbiesLower = character.hobbies.lowercase()
        val isLoved = gift.matchWords.any { likesLower.contains(it) || hobbiesLower.contains(it) }
        val isDisliked = gift.matchWords.any { dislikesLower.contains(it) }
        return when {
            isLoved -> Triple(
                "Ooh, ${gift.label.lowercase()}! That's my favorite! ${gift.emoji}",
                gift.moodBoost + 6,
                gift.friendshipBoost + 6
            )
            isDisliked -> Triple(
                "Oh, thanks for thinking of me... I'm still figuring out ${gift.label.lowercase()}.",
                (gift.moodBoost / 2).coerceAtLeast(3),
                (gift.friendshipBoost / 2).coerceAtLeast(3)
            )
            else -> Triple(
                "What a sweet ${gift.label.lowercase()}! Thank you! ${gift.emoji}",
                gift.moodBoost,
                gift.friendshipBoost
            )
        }
    }

    fun isBirthdayToday(character: CharacterEntity): Boolean {
        if (character.birthdayMonth !in 1..12 || character.birthdayDay !in 1..31) return false
        val cal = Calendar.getInstance()
        return (cal.get(Calendar.MONTH) + 1) == character.birthdayMonth &&
            cal.get(Calendar.DAY_OF_MONTH) == character.birthdayDay
    }

    /** All grid coordinates occupied by placed building footprints. */
    fun blockedBuildingTiles(buildings: List<PlacedObjectEntity>): Set<Pair<Int, Int>> {
        val blocked = mutableSetOf<Pair<Int, Int>>()
        buildings.forEach { b ->
            for (dx in 0 until b.spanX.coerceAtLeast(1)) {
                for (dy in 0 until b.spanY.coerceAtLeast(1)) {
                    blocked.add((b.tileX + dx) to (b.tileY + dy))
                }
            }
        }
        return blocked
    }

    /** Returns the best walkable, unblocked doorway tile directly outside a building. */
    fun buildingDoorTile(
        building: PlacedObjectEntity,
        walkableTiles: List<IslandTileEntity>,
        blocked: Set<Pair<Int, Int>>
    ): IslandTileEntity? {
        if (walkableTiles.isEmpty()) return null
        val walkableSet = walkableTiles.associateBy { it.x to it.y }
        // Prefer tiles right in front of the building's bottom edge
        val frontY = building.tileY + building.spanY
        val candidates = mutableListOf<Pair<Int, Int>>()
        for (dx in 0 until building.spanX.coerceAtLeast(1)) {
            candidates.add((building.tileX + dx) to frontY)
        }
        // Fallback: side and top perimeter tiles
        for (dy in 0 until building.spanY.coerceAtLeast(1)) {
            candidates.add((building.tileX - 1) to (building.tileY + dy))
            candidates.add((building.tileX + building.spanX) to (building.tileY + dy))
        }
        for (dx in 0 until building.spanX.coerceAtLeast(1)) {
            candidates.add((building.tileX + dx) to (building.tileY - 1))
        }
        candidates.firstOrNull { it in walkableSet && it !in blocked }?.let { return walkableSet[it] }

        // Last resort: nearest walkable unblocked tile to the front center
        val cx = building.tileX + building.spanX / 2f
        val cy = frontY.toFloat()
        return walkableTiles
            .filter { (it.x to it.y) !in blocked }
            .minByOrNull { hypot((it.x - cx).toDouble(), (it.y - cy).toDouble()) }
    }

    private fun canCrossElevation(
        from: Pair<Int, Int>,
        to: Pair<Int, Int>,
        tileElevations: Map<String, Int>,
        stairTiles: Set<String>
    ): Boolean {
        if (tileElevations.isEmpty()) return true
        val e1 = tileElevations["${from.first}_${from.second}"] ?: 0
        val e2 = tileElevations["${to.first}_${to.second}"] ?: 0
        if (e1 == e2) return true
        return "${from.first}_${from.second}" in stairTiles || "${to.first}_${to.second}" in stairTiles
    }

    /**
     * 4-directional BFS shortest path around building footprints so villagers walk around
     * placed buildings rather than cutting straight across them. Respects wooden bridges
     * over water and stair ramps between cliff elevations.
     * Returned list excludes the start tile and ends at the goal tile (or empty if unreachable).
     */
    fun findPathAroundBuildings(
        start: PixelPoint,
        goal: PixelPoint,
        walkableSet: Set<Pair<Int, Int>>,
        blocked: Set<Pair<Int, Int>>,
        width: Int,
        height: Int,
        bridgeTiles: Set<String> = emptySet(),
        stairTiles: Set<String> = emptySet(),
        tileElevations: Map<String, Int> = emptyMap()
    ): List<PixelPoint> {
        val effectiveWalkable = if (bridgeTiles.isEmpty()) walkableSet else {
            val out = walkableSet.toMutableSet()
            bridgeTiles.forEach { k ->
                val parts = k.split("_")
                if (parts.size == 2) {
                    val bx = parts[0].toIntOrNull()
                    val by = parts[1].toIntOrNull()
                    if (bx != null && by != null && bx in 0 until width && by in 0 until height) {
                        out.add(bx to by)
                    }
                }
            }
            out
        }
        val s = start.x to start.y
        val g = goal.x to goal.y
        if (s == g) return emptyList()
        if (g !in effectiveWalkable || g in blocked) return emptyList()

        val visited = mutableSetOf<Pair<Int, Int>>(s)
        val parent = mutableMapOf<Pair<Int, Int>, Pair<Int, Int>>()
        val queue = ArrayDeque<Pair<Int, Int>>()
        queue.add(s)

        val dirs = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        var found = false
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            if (cur == g) {
                found = true
                break
            }
            for ((dx, dy) in dirs) {
                val nx = cur.first + dx
                val ny = cur.second + dy
                if (nx !in 0 until width || ny !in 0 until height) continue
                val next = nx to ny
                if (next in visited) continue
                if (next !in effectiveWalkable || next in blocked) continue
                if (!canCrossElevation(cur, next, tileElevations, stairTiles)) continue
                visited.add(next)
                parent[next] = cur
                queue.add(next)
            }
        }
        if (!found) return emptyList()

        val path = mutableListOf<PixelPoint>()
        var node: Pair<Int, Int>? = g
        while (node != null && node != s) {
            path.add(PixelPoint(node.first, node.second))
            node = parent[node]
        }
        path.reverse()
        return path
    }

    fun stepCharacters(
        current: Map<String, IslandCharacterState>,
        characters: List<CharacterEntity>,
        tiles: List<IslandTileEntity>,
        width: Int,
        height: Int,
        speed: Int,
        buildings: List<PlacedObjectEntity> = emptyList(),
        isEvening: Boolean = false,
        sleepingMap: Map<String, String> = emptyMap(),
        outdoorBeds: List<PlacedObjectEntity> = emptyList(),
        bridgeTiles: Set<String> = emptySet(),
        stairTiles: Set<String> = emptySet(),
        tileElevations: Map<String, Int> = emptyMap()
    ): Map<String, IslandCharacterState> {
        val walkable = tiles.filter {
            val t = runCatching { TileType.valueOf(it.tileType) }.getOrDefault(TileType.WATER)
            val isBridge = "${it.x}_${it.y}" in bridgeTiles
            (t.walkable || isBridge) && it.x in 1 until (width - 1) && it.y in 1 until (height - 1)
        }
        if (walkable.isEmpty()) return current
        val blocked = blockedBuildingTiles(buildings)
        val walkableFree = walkable.filter { (it.x to it.y) !in blocked }
        if (walkableFree.isEmpty()) return current
        val walkableSet = walkable.map { it.x to it.y }.toSet()

        val now = System.currentTimeMillis()
        val out = mutableMapOf<String, IslandCharacterState>()
        val stepSize = 0.09f * speed
        val buildingMap = buildings.associateBy { it.id }
        val outdoorBedMap = outdoorBeds.associateBy { it.id }

        fun nearestFreeWalkable(tx: Float, ty: Float): IslandTileEntity =
            walkableFree.minByOrNull { hypot((it.x - tx).toDouble(), (it.y - ty).toDouble()) } ?: walkableFree.first()

        characters.forEachIndexed { idx, ch ->
            val prev = current[ch.id]
            val birthday = isBirthdayToday(ch)
            val sleepBedId = sleepingMap[ch.id]
            if (sleepBedId != null) {
                val outdoorBed = outdoorBedMap[sleepBedId]
                val baseX = outdoorBed?.tileX?.toFloat() ?: prev?.x ?: walkableFree[(idx * 7 + 3) % walkableFree.size].x.toFloat()
                val baseY = outdoorBed?.tileY?.toFloat() ?: prev?.y ?: walkableFree[(idx * 7 + 3) % walkableFree.size].y.toFloat()
                val sleepInsideId = if (outdoorBed == null) ch.homeBuildingId else null
                out[ch.id] = IslandCharacterState(
                    characterId = ch.id,
                    x = baseX,
                    y = baseY,
                    targetX = baseX,
                    targetY = baseY,
                    facingLeft = false,
                    activity = "Sleeping soundly",
                    bubbleText = "Zzz...",
                    bubbleIcon = "sleep",
                    bubbleUntilMs = now + 4000L,
                    animPhase = ((prev?.animPhase ?: 0) + 1) % 60,
                    isSleeping = true,
                    sleepingBedId = sleepBedId,
                    insideBuildingId = sleepInsideId,
                    insideUntilMs = 0L,
                    pendingEnterBuildingId = null,
                    pathWaypoints = emptyList()
                )
            } else if (prev == null) {
                val home = ch.homeBuildingId?.let { buildingMap[it] }
                val spawn = if (home != null) {
                    buildingDoorTile(home, walkable, blocked) ?: nearestFreeWalkable(home.tileX + 1f, (home.tileY + home.spanY).toFloat())
                } else {
                    walkableFree[(idx * 7 + 3) % walkableFree.size]
                }
                out[ch.id] = IslandCharacterState(
                    characterId = ch.id,
                    x = spawn.x.toFloat(),
                    y = spawn.y.toFloat(),
                    targetX = spawn.x.toFloat(),
                    targetY = spawn.y.toFloat(),
                    activity = if (birthday) "Birthday cheer!" else if (isEvening) "Winding down" else "Exploring"
                )
            } else if (prev.insideBuildingId != null && !prev.isSleeping) {
                // Currently visiting inside a building autonomously
                val insideBld = buildingMap[prev.insideBuildingId]
                val shouldExit = insideBld == null || (prev.insideUntilMs in 1..now)
                if (shouldExit) {
                    val door = insideBld?.let { buildingDoorTile(it, walkable, blocked) }
                        ?: nearestFreeWalkable(prev.x, prev.y)
                    val exitMsg = if (insideBld != null) listOf("Nice visit!", "Fresh air!", "So cozy!").random(rng) else null
                    out[ch.id] = prev.copy(
                        x = door.x.toFloat(),
                        y = door.y.toFloat(),
                        targetX = door.x.toFloat(),
                        targetY = door.y.toFloat(),
                        insideBuildingId = null,
                        insideUntilMs = 0L,
                        pendingEnterBuildingId = null,
                        pathWaypoints = emptyList(),
                        activity = if (isEvening) "Evening stroll" else "Stepping outside",
                        bubbleText = exitMsg,
                        bubbleIcon = if (exitMsg != null) "chat" else null,
                        bubbleUntilMs = if (exitMsg != null) now + 3200L else 0L,
                        animPhase = (prev.animPhase + 1) % 60
                    )
                } else {
                    out[ch.id] = prev.copy(
                        animPhase = (prev.animPhase + 1) % 60
                    )
                }
            } else {
                // Waking up or outdoors
                val wokeUp = prev.isSleeping
                val basePrevRaw = if (wokeUp) {
                    val homeDoor = prev.insideBuildingId?.let { buildingMap[it] }?.let { buildingDoorTile(it, walkable, blocked) }
                    val wakeTile = homeDoor ?: if ((prev.x.roundToInt() to prev.y.roundToInt()) in blocked) nearestFreeWalkable(prev.x, prev.y) else null
                    prev.copy(
                        x = wakeTile?.x?.toFloat() ?: prev.x,
                        y = wakeTile?.y?.toFloat() ?: prev.y,
                        targetX = wakeTile?.x?.toFloat() ?: prev.x,
                        targetY = wakeTile?.y?.toFloat() ?: prev.y,
                        isSleeping = false,
                        sleepingBedId = null,
                        insideBuildingId = null,
                        insideUntilMs = 0L,
                        pendingEnterBuildingId = null,
                        pathWaypoints = emptyList(),
                        activity = "Well rested!",
                        bubbleText = if (prev.bubbleIcon == "sleep") null else prev.bubbleText,
                        bubbleIcon = if (prev.bubbleIcon == "sleep") null else prev.bubbleIcon,
                        bubbleUntilMs = if (prev.bubbleIcon == "sleep") 0L else prev.bubbleUntilMs
                    )
                } else prev

                // If player placed a building or carved water right underneath this character, gently move them to dry land
                val curCell = basePrevRaw.x.roundToInt() to basePrevRaw.y.roundToInt()
                val basePrev = if (curCell in blocked || curCell !in walkableSet) {
                    val safe = nearestFreeWalkable(basePrevRaw.x, basePrevRaw.y)
                    val newGoalCell = basePrevRaw.targetX.roundToInt() to basePrevRaw.targetY.roundToInt()
                    val replanned = if (newGoalCell !in blocked && newGoalCell in walkableSet) {
                        findPathAroundBuildings(PixelPoint(safe.x, safe.y), PixelPoint(newGoalCell.first, newGoalCell.second), walkableSet, blocked, width, height, bridgeTiles, stairTiles, tileElevations)
                    } else emptyList()
                    basePrevRaw.copy(
                        x = safe.x.toFloat(),
                        y = safe.y.toFloat(),
                        targetX = if (replanned.isNotEmpty()) basePrevRaw.targetX else safe.x.toFloat(),
                        targetY = if (replanned.isNotEmpty()) basePrevRaw.targetY else safe.y.toFloat(),
                        pathWaypoints = replanned
                    )
                } else {
                    // If a newly placed building or carved river blocks our current planned path, replan around it!
                    val pathBlocked = basePrevRaw.pathWaypoints.any { (it.x to it.y) in blocked || (it.x to it.y) !in walkableSet } ||
                        (basePrevRaw.pathWaypoints.isEmpty() && ((basePrevRaw.targetX.roundToInt() to basePrevRaw.targetY.roundToInt()) in blocked || (basePrevRaw.targetX.roundToInt() to basePrevRaw.targetY.roundToInt()) !in walkableSet))
                    if (pathBlocked) {
                        val goalBld = basePrevRaw.pendingEnterBuildingId?.let { buildingMap[it] }
                        val newGoal = if (goalBld != null) {
                            buildingDoorTile(goalBld, walkable, blocked)
                        } else {
                            val gx = basePrevRaw.targetX.roundToInt()
                            val gy = basePrevRaw.targetY.roundToInt()
                            if ((gx to gy) !in blocked && (gx to gy) in walkableSet) IslandTileEntity("", gx, gy, TileType.GRASS.name)
                            else nearestFreeWalkable(basePrevRaw.targetX, basePrevRaw.targetY)
                        }
                        if (newGoal != null) {
                            val startPt = PixelPoint(basePrevRaw.x.roundToInt().coerceIn(0, width - 1), basePrevRaw.y.roundToInt().coerceIn(0, height - 1))
                            val replanned = findPathAroundBuildings(startPt, PixelPoint(newGoal.x, newGoal.y), walkableSet, blocked, width, height, bridgeTiles, stairTiles, tileElevations)
                            basePrevRaw.copy(
                                targetX = newGoal.x.toFloat(),
                                targetY = newGoal.y.toFloat(),
                                pathWaypoints = replanned
                            )
                        } else {
                            basePrevRaw.copy(
                                targetX = basePrevRaw.x,
                                targetY = basePrevRaw.y,
                                pendingEnterBuildingId = null,
                                pathWaypoints = emptyList()
                            )
                        }
                    } else basePrevRaw
                }

                // Step along next waypoint (or final destination)
                val nextWp = basePrev.pathWaypoints.firstOrNull()
                val stepTargetX = nextWp?.x?.toFloat() ?: basePrev.targetX
                val stepTargetY = nextWp?.y?.toFloat() ?: basePrev.targetY
                val distToStep = hypot((stepTargetX - basePrev.x).toDouble(), (stepTargetY - basePrev.y).toDouble()).toFloat()

                val next = if (nextWp != null && distToStep < 0.14f) {
                    // Reached intermediate waypoint — advance to the next one
                    basePrev.copy(
                        x = nextWp.x.toFloat(),
                        y = nextWp.y.toFloat(),
                        pathWaypoints = basePrev.pathWaypoints.drop(1)
                    )
                } else if (nextWp == null && distToStep < 0.14f) {
                    // Reached final destination!
                    val enterBld = basePrev.pendingEnterBuildingId?.let { buildingMap[it] }
                    if (enterBld != null) {
                        val stayMs = rng.nextLong(12_000L, 26_000L)
                        val bldLabel = enterBld.customLabel.ifBlank { enterBld.name }
                        basePrev.copy(
                            x = basePrev.targetX,
                            y = basePrev.targetY,
                            insideBuildingId = enterBld.id,
                            insideUntilMs = now + stayMs,
                            pendingEnterBuildingId = null,
                            pathWaypoints = emptyList(),
                            activity = "Inside $bldLabel",
                            bubbleText = null,
                            bubbleIcon = null,
                            bubbleUntilMs = 0L
                        )
                    } else if (rng.nextFloat() < 0.18f) {
                        val home = ch.homeBuildingId?.let { buildingMap[it] }
                        val fav = ch.favoriteBuildingId?.let { buildingMap[it] }
                        val anyOther = buildings.filter { it.id != ch.homeBuildingId }.randomOrNull(rng)
                        val pick = rng.nextFloat()
                        val chosenBuilding: PlacedObjectEntity? = when {
                            isEvening && home != null && pick < 0.65f -> home
                            !isEvening && fav != null && pick < 0.30f -> fav
                            !isEvening && home != null && pick < 0.45f -> home
                            !isEvening && anyOther != null && pick < 0.62f -> anyOther
                            else -> null
                        }
                        val (dest, act, pendingId) = if (chosenBuilding != null) {
                            val door = buildingDoorTile(chosenBuilding, walkable, blocked)
                            val bldLabel = chosenBuilding.customLabel.ifBlank { chosenBuilding.name }
                            if (door != null) {
                                val verb = if (chosenBuilding.id == ch.homeBuildingId) "Heading into" else "Visiting"
                                Triple(door, "$verb $bldLabel", chosenBuilding.id)
                            } else {
                                Triple(walkableFree.random(rng), "Strolling", null)
                            }
                        } else {
                            val fallbackAct = if (isEvening) {
                                listOf("Stargazing", "Listening to night breeze", "Sleepy stroll").random(rng)
                            } else {
                                listOf("Strolling", "Daydreaming", "Looking for shells", "Visiting friends", "Sketching").random(rng)
                            }
                            Triple(walkableFree.random(rng), fallbackAct, null)
                        }
                        val startPt = PixelPoint(basePrev.x.roundToInt().coerceIn(0, width - 1), basePrev.y.roundToInt().coerceIn(0, height - 1))
                        val goalPt = PixelPoint(dest.x, dest.y)
                        val path = findPathAroundBuildings(startPt, goalPt, walkableSet, blocked, width, height, bridgeTiles, stairTiles, tileElevations)
                        val finalAct = if (birthday && rng.nextFloat() < 0.45f) "Celebrating birthday! 🎂" else act
                        if (path.isNotEmpty() || startPt == goalPt) {
                            basePrev.copy(
                                targetX = dest.x.toFloat(),
                                targetY = dest.y.toFloat(),
                                pathWaypoints = path,
                                pendingEnterBuildingId = pendingId,
                                activity = finalAct
                            )
                        } else {
                            basePrev
                        }
                    } else {
                        basePrev
                    }
                } else {
                    val nx = basePrev.x + ((stepTargetX - basePrev.x) / distToStep) * minOf(stepSize, distToStep)
                    val ny = basePrev.y + ((stepTargetY - basePrev.y) / distToStep) * minOf(stepSize, distToStep)
                    basePrev.copy(
                        x = nx.coerceIn(1f, (width - 2).toFloat()),
                        y = ny.coerceIn(1f, (height - 2).toFloat()),
                        facingLeft = (stepTargetX - basePrev.x) < -0.01f
                    )
                }
                val clearBubble = next.bubbleUntilMs in 1..now
                val autoSleepBubble = isEvening && next.insideBuildingId == null && next.bubbleText == null && rng.nextFloat() < 0.008f
                out[ch.id] = next.copy(
                    bubbleText = if (clearBubble) null else if (autoSleepBubble) "Zzz..." else next.bubbleText,
                    bubbleIcon = if (clearBubble) null else if (autoSleepBubble) "sleep" else next.bubbleIcon,
                    bubbleUntilMs = if (clearBubble) 0L else if (autoSleepBubble) now + 3500L else next.bubbleUntilMs,
                    animPhase = (prev.animPhase + 1) % 60
                )
            }
        }
        return out
    }

    fun areNear(a: IslandCharacterState, b: IslandCharacterState): Boolean =
        abs(a.x - b.x) < 2.2f && abs(a.y - b.y) < 2.2f

    /**
     * Gentle wandering pet simulation: pets roam walkable tiles near home, occasionally
     * follow an awake outdoor villager, or nap near/on a bed at night.
     */
    fun stepPets(
        current: Map<String, PetWanderState>,
        pets: List<PlacedObjectEntity>,
        characters: List<CharacterEntity>,
        charPositions: Map<String, IslandCharacterState>,
        tiles: List<IslandTileEntity>,
        buildings: List<PlacedObjectEntity>,
        outdoorBeds: List<PlacedObjectEntity>,
        width: Int,
        height: Int,
        isEvening: Boolean,
        bridgeTiles: Set<String> = emptySet()
    ): Map<String, PetWanderState> {
        if (pets.isEmpty()) return emptyMap()
        val blocked = blockedBuildingTiles(buildings)
        val walkableFree = tiles.filter {
            val t = runCatching { TileType.valueOf(it.tileType) }.getOrDefault(TileType.WATER)
            val isBridge = "${it.x}_${it.y}" in bridgeTiles
            (t.walkable || isBridge) && it.x in 1 until (width - 1) && it.y in 1 until (height - 1) && (it.x to it.y) !in blocked
        }
        if (walkableFree.isEmpty()) return current
        val out = mutableMapOf<String, PetWanderState>()
        val stepSize = 0.065f

        pets.forEach { pet ->
            val prev = current[pet.id] ?: PetWanderState(
                objectId = pet.id,
                x = pet.tileX.toFloat(),
                y = pet.tileY.toFloat(),
                targetX = pet.tileX.toFloat(),
                targetY = pet.tileY.toFloat()
            )
            // Nap on or beside a bed at night
            val napBed = if (isEvening) outdoorBeds.firstOrNull() else null
            if (isEvening && napBed != null) {
                val tx = napBed.tileX.toFloat()
                val ty = napBed.tileY.toFloat()
                val d = hypot((tx - prev.x).toDouble(), (ty - prev.y).toDouble()).toFloat()
                out[pet.id] = if (d < 0.25f) {
                    prev.copy(x = tx, y = ty, targetX = tx, targetY = ty, isNapping = true, followingCharId = null)
                } else {
                    prev.copy(
                        x = prev.x + ((tx - prev.x) / d) * minOf(stepSize, d),
                        y = prev.y + ((ty - prev.y) / d) * minOf(stepSize, d),
                        targetX = tx,
                        targetY = ty,
                        facingLeft = (tx - prev.x) < -0.01f,
                        isNapping = false,
                        followingCharId = null
                    )
                }
                return@forEach
            }

            // Occasionally follow a nearby awake outdoor villager
            val awakeOutdoor = characters.mapNotNull { ch ->
                val st = charPositions[ch.id]
                if (st != null && !st.isSleeping && st.insideBuildingId == null) ch to st else null
            }
            val followed = awakeOutdoor.firstOrNull { (ch, st) ->
                ch.id == prev.followingCharId && hypot((st.x - prev.x).toDouble(), (st.y - prev.y).toDouble()) < 6.0
            }
            val targetPair: Pair<Float, Float>? = followed?.let { (_, st) -> (st.x + 0.6f) to st.y }

            val dist = hypot((prev.targetX - prev.x).toDouble(), (prev.targetY - prev.y).toDouble()).toFloat()
            out[pet.id] = when {
                targetPair != null -> {
                    val tx = targetPair.first.coerceIn(1f, (width - 2).toFloat())
                    val ty = targetPair.second.coerceIn(1f, (height - 2).toFloat())
                    val d = hypot((tx - prev.x).toDouble(), (ty - prev.y).toDouble()).toFloat()
                    if (d < 0.45f) {
                        prev.copy(targetX = tx, targetY = ty, isNapping = false)
                    } else {
                        prev.copy(
                            x = prev.x + ((tx - prev.x) / d) * minOf(stepSize * 1.15f, d),
                            y = prev.y + ((ty - prev.y) / d) * minOf(stepSize * 1.15f, d),
                            targetX = tx,
                            targetY = ty,
                            facingLeft = (tx - prev.x) < -0.01f,
                            isNapping = false
                        )
                    }
                }
                dist < 0.14f -> {
                    val roll = rng.nextFloat()
                    when {
                        roll < 0.08f && awakeOutdoor.isNotEmpty() -> {
                            val (ch, st) = awakeOutdoor.random(rng)
                            prev.copy(targetX = st.x, targetY = st.y, followingCharId = ch.id, isNapping = false)
                        }
                        roll < 0.14f && isEvening -> {
                            prev.copy(isNapping = true, followingCharId = null)
                        }
                        roll < 0.22f -> {
                            val nearby = walkableFree.filter {
                                hypot((it.x - pet.tileX).toDouble(), (it.y - pet.tileY).toDouble()) < 5.0
                            }
                            val pick = (if (nearby.isNotEmpty()) nearby else walkableFree).random(rng)
                            prev.copy(targetX = pick.x.toFloat(), targetY = pick.y.toFloat(), followingCharId = null, isNapping = false)
                        }
                        else -> prev.copy(isNapping = isEvening && prev.isNapping)
                    }
                }
                else -> {
                    prev.copy(
                        x = (prev.x + ((prev.targetX - prev.x) / dist) * minOf(stepSize, dist)).coerceIn(1f, (width - 2).toFloat()),
                        y = (prev.y + ((prev.targetY - prev.y) / dist) * minOf(stepSize, dist)).coerceIn(1f, (height - 2).toFloat()),
                        facingLeft = (prev.targetX - prev.x) < -0.01f,
                        isNapping = false
                    )
                }
            }
        }
        return out
    }

    /** Spawns up to [maxCount] collectible shiny shells on open sand beach tiles. */
    fun spawnBeachShells(
        existing: List<BeachShell>,
        tiles: List<IslandTileEntity>,
        objects: List<PlacedObjectEntity>,
        maxCount: Int = 3,
        maxNewPerSpawn: Int = maxCount
    ): List<BeachShell> {
        if (existing.size >= maxCount || maxNewPerSpawn <= 0) return existing
        val occupied = mutableSetOf<Pair<Int, Int>>()
        objects.forEach { obj ->
            for (dx in 0 until obj.spanX.coerceAtLeast(1)) {
                for (dy in 0 until obj.spanY.coerceAtLeast(1)) {
                    occupied.add((obj.tileX + dx) to (obj.tileY + dy))
                }
            }
        }
        existing.forEach { occupied.add(it.tileX to it.tileY) }
        val openSand = tiles.filter {
            it.tileType == TileType.SAND.name && (it.x to it.y) !in occupied
        }.shuffled(rng)
        val out = existing.toMutableList()
        var idx = 0
        var added = 0
        while (out.size < maxCount && added < maxNewPerSpawn && idx < openSand.size) {
            val t = openSand[idx++]
            out.add(BeachShell("shell_${t.x}_${t.y}_${System.currentTimeMillis() % 9999}", t.x, t.y, reward = if (rng.nextFloat() < 0.25f) 10 else 5))
            added++
        }
        return out
    }
}
