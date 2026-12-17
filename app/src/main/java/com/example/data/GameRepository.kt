package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.R
import com.example.game.CraftingRecipeDef
import com.example.game.GameItemCatalog
import com.example.game.HohoQuestDef
import com.example.game.MissionCatalog
import com.example.game.MissionDef
import com.example.game.MissionRewardKind
import com.example.game.ShopCatalog
import com.example.game.ShopOfferDef
import com.example.game.ShopOfferKind
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

data class GatherAwardResult(
    val newLevel: Long,
    val leveledUp: Boolean,
    val newXp: Long,
    val xpNeeded: Long,
)

data class BackpackUpgradeSpec(
    val fromCapacity: Int,
    val toCapacity: Int,
    val coinCost: Long,
    val itemCosts: Map<String, Long>,
)

/**
 * Dual-mode repository:
 * - Default (`cloudSyncEnabled = false`): Pure local SharedPreferences persistence with zero Firebase/Auth calls.
 * - Optional (`cloudSyncEnabled = true`): Ready Firestore + Google Auth sync module for future Settings toggle.
 */
class GameRepository(
    private val appContext: Context,
    private val cloudSyncEnabled: Boolean = false,
) {
    companion object {
        const val LOCAL_USER_ID = "local_explorer"
        const val BASE_BACKPACK_CAPACITY = 10
        const val MAX_BACKPACK_CAPACITY = 25
        private const val PREFS_NAME = "pixel_local_save"
        private const val KEY_DISPLAY_NAME = "display_name"
        private const val KEY_LEVEL = "level"
        private const val KEY_XP = "xp"
        private const val KEY_HP = "hp"
        private const val KEY_MAX_HP = "max_hp"
        private const val KEY_ENERGY = "energy"
        private const val KEY_MAX_ENERGY = "max_energy"
        private const val KEY_OIL = "oil"
        private const val KEY_COINS = "coins"
        private const val KEY_BIOME = "current_biome"
        private const val KEY_WEAPON = "active_weapon"
        private const val KEY_LAMP = "belt_lamp_active"
        private const val KEY_WORKSHOP_REPAIRED = "workshop_repaired"
        private const val KEY_EQUIPPED_WEAPON_ID = "equipped_weapon_id"
        private const val KEY_EQUIPPED_TOOL_ID = "equipped_tool_id"
        private const val KEY_SLOTTED_TOOLS = "slotted_tool_ids"
        private const val KEY_SLOTTED_WEAPONS = "slotted_weapon_slots"
        private const val KEY_BACKPACK_CAPACITY = "backpack_capacity"
        private const val KEY_BACKPACK_V2_MIGRATED = "backpack_v2_10_migrated"
        private const val KEY_PDF_BASELINE_STATS_V1 = "pdf_baseline_stats_v1"
        private const val KEY_REAL_FRESH_STATS_V1 = "real_fresh_stats_v1"
        private const val KEY_STARTER_SEEDED = "starter_club_seeded"
        private const val KEY_PROLOGUE_SEEN = "prologue_seen"
        private const val KEY_BRIDGE_BUILT = "river_bridge_built"
        private const val KEY_PORTALS = "repaired_portals"
        private const val KEY_UNLOCKED_LOGS = "unlocked_logs"
        private const val KEY_CLAIMED_QUESTS = "claimed_quests"
        private const val KEY_TRACKED_MISSION_ID = "tracked_mission_id"
        private const val KEY_TRAPS_PLACED = "traps_placed_count"
        private const val KEY_SMALL_PREY_HUNTED = "small_prey_hunted"
        private const val KEY_PREDATORS_DEFEATED = "predators_defeated"
        private const val KEY_CARCASSES_SKINNED = "carcasses_skinned"
        private const val KEY_ARENA_CLEARED = "arena_last_cleared_ms"
        private const val KEY_VIP_EXPIRY_MS = "vip_expiry_ms"
        private const val KEY_SHOP_DAILY_DATE = "shop_daily_reset_date"
        private const val KEY_SHOP_DAILY_COUNTS = "shop_daily_counts_json"
        private const val KEY_SHOP_ONE_TIME = "shop_one_time_purchases"
        private const val KEY_INVENTORY = "inventory_json"

        private const val KEY_HAPTICS = "ui_haptics_enabled"
        private const val KEY_PARTICLES = "ui_ambient_particles"
        private const val KEY_HUD_OPACITY = "ui_hud_opacity"
        private const val KEY_TEMP_TIME_OVERRIDE = "ui_temp_time_override_hours"

        fun xpNeededForLevel(level: Long): Long = level.coerceAtLeast(1L) * 50L

        fun nextBackpackUpgradeSpec(currentCapacity: Int): BackpackUpgradeSpec? = when (currentCapacity) {
            in 0..10 -> BackpackUpgradeSpec(10, 15, coinCost = 20L, itemCosts = emptyMap())
            in 11..15 -> BackpackUpgradeSpec(15, 20, coinCost = 35L, itemCosts = emptyMap())
            in 16..20 -> BackpackUpgradeSpec(20, 25, coinCost = 50L, itemCosts = emptyMap())
            else -> null
        }
    }

    private val prefs: SharedPreferences by lazy {
        appContext.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(
            appContext.applicationContext.getString(R.string.firestore_database_id)
        )
    }

    private val auth: FirebaseAuth by lazy { Firebase.auth }

    private val localProfileFlow = MutableStateFlow(readLocalProfile())
    private val localInventoryFlow = MutableStateFlow(readLocalInventory())
    private val localStructuresFlow = MutableStateFlow<List<BaseStructureDoc>>(emptyList())
    private val localCraftingJobsFlow = MutableStateFlow<List<CraftingJobDoc>>(emptyList())

    private fun readLocalInventory(): List<InventoryEntryDoc> {
        val raw = prefs.getString(KEY_INVENTORY, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val itemId = obj.optString("itemId", "")
                    if (itemId.isBlank()) continue
                    val entryId = obj.optString("id", itemId).ifBlank { itemId }
                    add(
                        InventoryEntryDoc(
                            id = entryId,
                            itemId = itemId,
                            quantity = obj.optLong("quantity", 0L).coerceIn(0L, 99999L),
                            durability = obj.optLong("durability", 100L).coerceIn(0L, 500L),
                            slotIndex = obj.optInt("slotIndex", -1),
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun slottedSetFor(profile: PlayerProfileDoc): Set<String> =
        (profile.slottedToolIds + profile.slottedWeaponSlots.filter { it.isNotBlank() }).toSet()

    private fun findLowestFreeSlot(
        items: List<InventoryEntryDoc>,
        slotted: Set<String>,
        excludeItemId: String? = null,
    ): Int {
        val used = items
            .filter { it.quantity > 0L && it.itemId != excludeItemId && !slotted.contains(it.itemId) && it.slotIndex >= 0 }
            .map { it.slotIndex }
            .toSet()
        var slot = 0
        while (used.contains(slot)) slot++
        return slot
    }

    private fun normalizeBackpackSlots(
        items: List<InventoryEntryDoc>,
        profile: PlayerProfileDoc = localProfileFlow.value,
    ): List<InventoryEntryDoc> {
        val slotted = slottedSetFor(profile)
        val used = HashSet<Int>()
        val result = items.filter { it.quantity > 0L }.toMutableList()
        for (i in result.indices) {
            val entry = result[i]
            if (slotted.contains(entry.itemId)) {
                if (entry.slotIndex != -1) result[i] = entry.copy(slotIndex = -1)
            } else if (entry.slotIndex >= 0 && used.add(entry.slotIndex)) {
                // Keep valid, non-colliding user-placed slot
            } else {
                result[i] = entry.copy(slotIndex = -2) // needs assignment
            }
        }
        for (i in result.indices) {
            if (result[i].slotIndex == -2) {
                var free = 0
                while (!used.add(free)) free++
                result[i] = result[i].copy(slotIndex = free)
            }
        }
        return result
    }

    private fun writeLocalInventory(items: List<InventoryEntryDoc>) {
        val normalized = normalizeBackpackSlots(items)
        val arr = JSONArray()
        normalized.forEach { item ->
            if (item.itemId.isNotBlank() && item.quantity > 0L) {
                arr.put(
                    JSONObject().apply {
                        put("id", item.id.ifBlank { item.itemId })
                        put("itemId", item.itemId)
                        put("quantity", item.quantity.coerceIn(0L, 99999L))
                        put("durability", item.durability.coerceIn(0L, 500L))
                        put("slotIndex", item.slotIndex)
                    }
                )
            }
        }
        prefs.edit().putString(KEY_INVENTORY, arr.toString()).apply()
        localInventoryFlow.value = normalized
    }

    private fun readLocalProfile(): PlayerProfileDoc {
        val portalsRaw = prefs.getString(KEY_PORTALS, "FOREST") ?: "FOREST"
        val logsRaw = prefs.getString(KEY_UNLOCKED_LOGS, "") ?: ""
        val questsRaw = prefs.getString(KEY_CLAIMED_QUESTS, "") ?: ""
        val rawSlottedTools = prefs.getString(KEY_SLOTTED_TOOLS, "") ?: ""
        val rawSlottedWeapons = prefs.getString(KEY_SLOTTED_WEAPONS, null)
        val parsedSlottedWeapons = if (rawSlottedWeapons == null) {
            listOf("wooden_club", "", "")
        } else {
            val parts = rawSlottedWeapons.split("|")
            List(3) { idx -> parts.getOrNull(idx) ?: "" }
        }
        val migratedV2 = prefs.getBoolean(KEY_BACKPACK_V2_MIGRATED, false)
        val rawCap = prefs.getInt(KEY_BACKPACK_CAPACITY, BASE_BACKPACK_CAPACITY)
        val resolvedCap = if (!migratedV2) {
            prefs.edit()
                .putBoolean(KEY_BACKPACK_V2_MIGRATED, true)
                .putInt(KEY_BACKPACK_CAPACITY, BASE_BACKPACK_CAPACITY)
                .apply()
            BASE_BACKPACK_CAPACITY
        } else {
            rawCap.coerceIn(BASE_BACKPACK_CAPACITY, MAX_BACKPACK_CAPACITY)
        }
        val realFreshMigrated = prefs.getBoolean(KEY_REAL_FRESH_STATS_V1, false)
        if (!realFreshMigrated) {
            val hadLegacyMockBaseline = prefs.getBoolean(KEY_PDF_BASELINE_STATS_V1, false) &&
                prefs.getLong(KEY_LEVEL, 1L) == 5L &&
                prefs.getLong(KEY_XP, 0L) == 140L &&
                prefs.getFloat(KEY_HP, 100f) == 78f &&
                prefs.getLong(KEY_COINS, 0L) == 240L
            val editor = prefs.edit().putBoolean(KEY_REAL_FRESH_STATS_V1, true)
            if (hadLegacyMockBaseline || !prefs.contains(KEY_LEVEL)) {
                editor
                    .putLong(KEY_LEVEL, 1L)
                    .putLong(KEY_XP, 0L)
                    .putFloat(KEY_HP, 100f)
                    .putFloat(KEY_MAX_HP, 100f)
                    .putFloat(KEY_ENERGY, 100f)
                    .putFloat(KEY_MAX_ENERGY, 100f)
                    .putFloat(KEY_OIL, 100f)
                    .putLong(KEY_COINS, 0L)
            }
            editor.apply()
        }
        val dailyCountsRaw = prefs.getString(KEY_SHOP_DAILY_COUNTS, "") ?: ""
        val parsedDailyCounts = buildMap<String, Long> {
            if (dailyCountsRaw.isNotBlank()) {
                runCatching {
                    val obj = JSONObject(dailyCountsRaw)
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        put(k, obj.optLong(k, 0L).coerceAtLeast(0L))
                    }
                }
            }
        }
        val oneTimeRaw = prefs.getString(KEY_SHOP_ONE_TIME, "") ?: ""
        return PlayerProfileDoc(
            id = LOCAL_USER_ID,
            userId = LOCAL_USER_ID,
            displayName = prefs.getString(KEY_DISPLAY_NAME, "پیکسل") ?: "پیکسل",
            level = prefs.getLong(KEY_LEVEL, 1L),
            xp = prefs.getLong(KEY_XP, 0L),
            hp = prefs.getFloat(KEY_HP, 100f).toDouble(),
            maxHp = prefs.getFloat(KEY_MAX_HP, 100f).toDouble(),
            energy = prefs.getFloat(KEY_ENERGY, 100f).toDouble(),
            maxEnergy = prefs.getFloat(KEY_MAX_ENERGY, 100f).toDouble(),
            oil = prefs.getFloat(KEY_OIL, 100f).toDouble(),
            coins = prefs.getLong(KEY_COINS, 0L),
            currentBiome = prefs.getString(KEY_BIOME, "FOREST") ?: "FOREST",
            activeWeapon = prefs.getString(KEY_WEAPON, "FIST") ?: "FIST",
            beltLampActive = prefs.getBoolean(KEY_LAMP, false),
            workshopRepaired = prefs.getBoolean(KEY_WORKSHOP_REPAIRED, false),
            equippedWeaponId = prefs.getString(KEY_EQUIPPED_WEAPON_ID, "wooden_club") ?: "wooden_club",
            equippedToolId = prefs.getString(KEY_EQUIPPED_TOOL_ID, "") ?: "",
            slottedToolIds = rawSlottedTools.split(",").filter { it.isNotBlank() }.distinct(),
            slottedWeaponSlots = parsedSlottedWeapons,
            backpackCapacity = resolvedCap,
            prologueSeen = prefs.getBoolean(KEY_PROLOGUE_SEEN, false),
            riverBridgeBuilt = prefs.getBoolean(KEY_BRIDGE_BUILT, false),
            repairedPortals = portalsRaw.split(",").filter { it.isNotBlank() }.ifEmpty { listOf("FOREST") },
            unlockedLogs = logsRaw.split(",").filter { it.isNotBlank() },
            claimedQuests = questsRaw.split(",").filter { it.isNotBlank() },
            trackedMissionId = prefs.getString(KEY_TRACKED_MISSION_ID, MissionCatalog.DEFAULT_TRACKED_MISSION_ID)
                ?: MissionCatalog.DEFAULT_TRACKED_MISSION_ID,
            trapsPlacedCount = prefs.getLong(KEY_TRAPS_PLACED, 0L),
            smallPreyHunted = prefs.getLong(KEY_SMALL_PREY_HUNTED, 0L),
            predatorsDefeated = prefs.getLong(KEY_PREDATORS_DEFEATED, 0L),
            carcassesSkinned = prefs.getLong(KEY_CARCASSES_SKINNED, 0L),
            arenaLastClearedMs = prefs.getLong(KEY_ARENA_CLEARED, 0L),
            vipExpiryMs = prefs.getLong(KEY_VIP_EXPIRY_MS, 0L),
            shopDailyResetDate = prefs.getString(KEY_SHOP_DAILY_DATE, "") ?: "",
            shopDailyCounts = parsedDailyCounts,
            shopOneTimePurchases = oneTimeRaw.split(",").filter { it.isNotBlank() }.distinct(),
        )
    }

    private fun writeLocalProfile(profile: PlayerProfileDoc) {
        val paddedWeapons = List(3) { idx -> profile.slottedWeaponSlots.getOrNull(idx) ?: "" }
        val normalizedProfile = profile.copy(
            slottedToolIds = profile.slottedToolIds.distinct(),
            slottedWeaponSlots = paddedWeapons,
            backpackCapacity = profile.backpackCapacity.coerceIn(BASE_BACKPACK_CAPACITY, MAX_BACKPACK_CAPACITY),
            shopOneTimePurchases = profile.shopOneTimePurchases.distinct(),
        )
        val dailyCountsJson = JSONObject().apply {
            normalizedProfile.shopDailyCounts.forEach { (k, v) ->
                if (k.isNotBlank() && v > 0L) put(k, v)
            }
        }.toString()
        prefs.edit()
            .putString(KEY_DISPLAY_NAME, normalizedProfile.displayName)
            .putLong(KEY_LEVEL, normalizedProfile.level)
            .putLong(KEY_XP, normalizedProfile.xp)
            .putFloat(KEY_HP, normalizedProfile.hp.toFloat())
            .putFloat(KEY_MAX_HP, normalizedProfile.maxHp.toFloat())
            .putFloat(KEY_ENERGY, normalizedProfile.energy.toFloat())
            .putFloat(KEY_MAX_ENERGY, normalizedProfile.maxEnergy.toFloat())
            .putFloat(KEY_OIL, normalizedProfile.oil.toFloat())
            .putLong(KEY_COINS, normalizedProfile.coins)
            .putString(KEY_BIOME, normalizedProfile.currentBiome)
            .putString(KEY_WEAPON, normalizedProfile.activeWeapon)
            .putBoolean(KEY_LAMP, normalizedProfile.beltLampActive)
            .putBoolean(KEY_WORKSHOP_REPAIRED, normalizedProfile.workshopRepaired)
            .putString(KEY_EQUIPPED_WEAPON_ID, normalizedProfile.equippedWeaponId)
            .putString(KEY_EQUIPPED_TOOL_ID, normalizedProfile.equippedToolId)
            .putString(KEY_SLOTTED_TOOLS, normalizedProfile.slottedToolIds.joinToString(","))
            .putString(KEY_SLOTTED_WEAPONS, paddedWeapons.joinToString("|"))
            .putInt(KEY_BACKPACK_CAPACITY, normalizedProfile.backpackCapacity)
            .putBoolean(KEY_PROLOGUE_SEEN, normalizedProfile.prologueSeen)
            .putBoolean(KEY_BRIDGE_BUILT, normalizedProfile.riverBridgeBuilt)
            .putString(KEY_PORTALS, normalizedProfile.repairedPortals.joinToString(","))
            .putString(KEY_UNLOCKED_LOGS, normalizedProfile.unlockedLogs.joinToString(","))
            .putString(KEY_CLAIMED_QUESTS, normalizedProfile.claimedQuests.joinToString(","))
            .putString(KEY_TRACKED_MISSION_ID, normalizedProfile.trackedMissionId)
            .putLong(KEY_TRAPS_PLACED, normalizedProfile.trapsPlacedCount)
            .putLong(KEY_SMALL_PREY_HUNTED, normalizedProfile.smallPreyHunted)
            .putLong(KEY_PREDATORS_DEFEATED, normalizedProfile.predatorsDefeated)
            .putLong(KEY_CARCASSES_SKINNED, normalizedProfile.carcassesSkinned)
            .putLong(KEY_ARENA_CLEARED, normalizedProfile.arenaLastClearedMs)
            .putLong(KEY_VIP_EXPIRY_MS, normalizedProfile.vipExpiryMs)
            .putString(KEY_SHOP_DAILY_DATE, normalizedProfile.shopDailyResetDate)
            .putString(KEY_SHOP_DAILY_COUNTS, dailyCountsJson)
            .putString(KEY_SHOP_ONE_TIME, normalizedProfile.shopOneTimePurchases.joinToString(","))
            .apply()
        localProfileFlow.value = normalizedProfile
    }

    fun loadHapticsEnabled(): Boolean = prefs.getBoolean(KEY_HAPTICS, true)
    fun loadAmbientParticles(): Boolean = prefs.getBoolean(KEY_PARTICLES, true)
    fun loadHudOpacity(): Float = prefs.getFloat(KEY_HUD_OPACITY, 0.92f).coerceIn(0.45f, 1.0f)
    fun loadTempTimeOverrideHours(): Float? {
        val raw = prefs.getFloat(KEY_TEMP_TIME_OVERRIDE, -1f)
        return if (raw < 0f) null else raw.coerceIn(0f, 23.95f)
    }

    fun saveUiPreferences(
        hapticsEnabled: Boolean,
        ambientParticles: Boolean,
        hudOpacity: Float,
        timeOfDayOverrideHours: Float? = null,
    ) {
        prefs.edit()
            .putBoolean(KEY_HAPTICS, hapticsEnabled)
            .putBoolean(KEY_PARTICLES, ambientParticles)
            .putFloat(KEY_HUD_OPACITY, hudOpacity.coerceIn(0.45f, 1.0f))
            .putFloat(KEY_TEMP_TIME_OVERRIDE, timeOfDayOverrideHours?.coerceIn(0f, 23.95f) ?: -1f)
            .apply()
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<PlayerProfileDoc?> {
        if (!cloudSyncEnabled) {
            return localProfileFlow.asStateFlow()
        }
        return flow {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            emitAll(
                docRef.snapshots()
                    .map { snapshot ->
                        if (!snapshot.exists()) null
                        else snapshot.toObject(
                            PlayerProfileDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val ex = firestoreError ?: (error as? Exception)
                        if (ex != null && auth.currentUser?.uid == uid) {
                            handleFirestoreError(ex, OperationType.GET, docRef.path)
                        }
                        throw error
                    }
            )
        }
    }

    fun observeInventory(userId: String): Flow<List<InventoryEntryDoc>> {
        if (!cloudSyncEnabled) {
            return localInventoryFlow.asStateFlow()
        }
        return flow {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val colRef = db.collection("users").document(uid).collection("inventory")
            emitAll(
                colRef.snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            InventoryEntryDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val ex = firestoreError ?: (error as? Exception)
                        if (ex != null && auth.currentUser?.uid == uid) {
                            handleFirestoreError(ex, OperationType.LIST, colRef.path)
                        }
                        throw error
                    }
            )
        }
    }

    fun observeStructures(userId: String): Flow<List<BaseStructureDoc>> {
        if (!cloudSyncEnabled) {
            return localStructuresFlow.asStateFlow()
        }
        return flow {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val colRef = db.collection("users").document(uid).collection("structures")
            emitAll(
                colRef.snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            BaseStructureDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val ex = firestoreError ?: (error as? Exception)
                        if (ex != null && auth.currentUser?.uid == uid) {
                            handleFirestoreError(ex, OperationType.LIST, colRef.path)
                        }
                        throw error
                    }
            )
        }
    }

    fun observeCraftingJobs(userId: String): Flow<List<CraftingJobDoc>> {
        if (!cloudSyncEnabled) {
            return localCraftingJobsFlow.asStateFlow()
        }
        return flow {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val colRef = db.collection("users").document(uid).collection("craftingJobs")
            emitAll(
                colRef.snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            CraftingJobDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val ex = firestoreError ?: (error as? Exception)
                        if (ex != null && auth.currentUser?.uid == uid) {
                            handleFirestoreError(ex, OperationType.LIST, colRef.path)
                        }
                        throw error
                    }
            )
        }
    }

    suspend fun ensureInitialProfile(displayName: String): Result<PlayerProfileDoc> {
        if (!cloudSyncEnabled) {
            val safeName = displayName.trim().ifBlank { "پیکسل" }.take(60)
            val current = localProfileFlow.value
            val updated = if (current.displayName.isBlank()) current.copy(displayName = safeName) else current
            writeLocalProfile(updated)
            if (!prefs.getBoolean(KEY_STARTER_SEEDED, false)) {
                prefs.edit().putBoolean(KEY_STARTER_SEEDED, true).apply()
                val inv = localInventoryFlow.value.toMutableList()
                if (inv.none { it.itemId == "wooden_club" }) {
                    inv.add(
                        InventoryEntryDoc(
                            id = "wooden_club",
                            itemId = "wooden_club",
                            quantity = 1L,
                            durability = GameItemCatalog.STONE_TOOL_MAX_DURABILITY,
                        )
                    )
                    writeLocalInventory(inv)
                }
            }
            return Result.success(updated)
        }
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                val parsed = existing.toObject(
                    PlayerProfileDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                if (parsed != null) return Result.success(parsed)
            }
            val safeName = displayName.trim().ifBlank { "پیکسل" }.take(60)
            val payload = mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "level" to 1L,
                "xp" to 0L,
                "hp" to 100.0,
                "maxHp" to 100.0,
                "energy" to 100.0,
                "maxEnergy" to 100.0,
                "oil" to 100.0,
                "coins" to 0L,
                "currentBiome" to "FOREST",
                "activeWeapon" to "FIST",
                "beltLampActive" to false,
                "prologueSeen" to false,
                "riverBridgeBuilt" to false,
                "repairedPortals" to listOf("FOREST"),
                "unlockedLogs" to emptyList<String>(),
                "arenaLastClearedMs" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(
                PlayerProfileDoc(
                    id = uid,
                    userId = uid,
                    displayName = safeName,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    @Suppress("UNCHECKED_CAST")
    suspend fun updateProfile(fields: Map<String, Any>): Result<Unit> {
        if (!cloudSyncEnabled) {
            var next = localProfileFlow.value
            fields.forEach { (key, value) ->
                next = when (key) {
                    "displayName" -> next.copy(displayName = (value as? String)?.take(60) ?: next.displayName)
                    "level" -> next.copy(level = (value as? Number)?.toLong() ?: next.level)
                    "xp" -> next.copy(xp = (value as? Number)?.toLong() ?: next.xp)
                    "hp" -> next.copy(hp = (value as? Number)?.toDouble() ?: next.hp)
                    "maxHp" -> next.copy(maxHp = (value as? Number)?.toDouble() ?: next.maxHp)
                    "energy" -> next.copy(energy = (value as? Number)?.toDouble() ?: next.energy)
                    "maxEnergy" -> next.copy(maxEnergy = (value as? Number)?.toDouble() ?: next.maxEnergy)
                    "oil" -> next.copy(oil = (value as? Number)?.toDouble() ?: next.oil)
                    "coins" -> next.copy(coins = (value as? Number)?.toLong() ?: next.coins)
                    "currentBiome" -> next.copy(currentBiome = value as? String ?: next.currentBiome)
                    "activeWeapon" -> next.copy(activeWeapon = value as? String ?: next.activeWeapon)
                    "beltLampActive" -> next.copy(beltLampActive = value as? Boolean ?: next.beltLampActive)
                    "workshopRepaired" -> next.copy(workshopRepaired = value as? Boolean ?: next.workshopRepaired)
                    "equippedWeaponId" -> next.copy(equippedWeaponId = value as? String ?: next.equippedWeaponId)
                    "equippedToolId" -> next.copy(equippedToolId = value as? String ?: next.equippedToolId)
                    "prologueSeen" -> next.copy(prologueSeen = value as? Boolean ?: next.prologueSeen)
                    "riverBridgeBuilt" -> next.copy(riverBridgeBuilt = value as? Boolean ?: next.riverBridgeBuilt)
                    "repairedPortals" -> next.copy(repairedPortals = (value as? List<String>) ?: next.repairedPortals)
                    "unlockedLogs" -> next.copy(unlockedLogs = (value as? List<String>) ?: next.unlockedLogs)
                    "trackedMissionId" -> next.copy(trackedMissionId = (value as? String) ?: next.trackedMissionId)
                    "arenaLastClearedMs" -> next.copy(arenaLastClearedMs = (value as? Number)?.toLong() ?: next.arenaLastClearedMs)
                    else -> next
                }
            }
            writeLocalProfile(next)
            return Result.success(Unit)
        }
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val payload = fields.toMutableMap().apply {
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertInventoryItem(
        itemId: String,
        quantity: Long,
        durability: Long,
    ): Result<Unit> {
        if (!cloudSyncEnabled) {
            val safeQty = quantity.coerceIn(0L, 99999L)
            val safeDur = durability.coerceIn(0L, 500L)
            val current = localInventoryFlow.value.toMutableList()
            val idx = current.indexOfFirst { it.itemId == itemId }
            val entry = InventoryEntryDoc(id = itemId, itemId = itemId, quantity = safeQty, durability = safeDur)
            if (idx >= 0) current[idx] = entry else current.add(entry)
            writeLocalInventory(current)
            return Result.success(Unit)
        }
        var docPath = "users/unknown/inventory/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank()) { "itemId must not be blank" }
            val safeQty = quantity.coerceIn(0L, 99999L)
            val safeDur = durability.coerceIn(0L, 500L)
            val docRef = db.collection("users").document(uid)
                .collection("inventory").document(itemId)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "quantity" to safeQty,
                        "durability" to safeDur,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "itemId" to itemId,
                        "quantity" to safeQty,
                        "durability" to safeDur,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun awardGatherAndXp(
        itemDeltas: Map<String, Long>,
        xpGain: Long,
    ): Result<GatherAwardResult> {
        if (!cloudSyncEnabled) {
            val currentInv = localInventoryFlow.value.toMutableList()
            itemDeltas.forEach { (itemId, delta) ->
                if (itemId.isBlank() || delta <= 0L) return@forEach
                val idx = currentInv.indexOfFirst { it.itemId == itemId }
                val prevQty = if (idx >= 0) currentInv[idx].quantity else 0L
                val prevDur = if (idx >= 0) currentInv[idx].durability else 100L
                val updated = InventoryEntryDoc(
                    id = itemId,
                    itemId = itemId,
                    quantity = (prevQty + delta).coerceIn(0L, 99999L),
                    durability = prevDur,
                )
                if (idx >= 0) currentInv[idx] = updated else currentInv.add(updated)
            }
            writeLocalInventory(currentInv)

            val prev = localProfileFlow.value
            var lvl = prev.level.coerceAtLeast(1L)
            var xp = (prev.xp + xpGain.coerceAtLeast(0L)).coerceAtLeast(0L)
            var maxHp = prev.maxHp
            var hp = prev.hp
            var energy = prev.energy
            var leveledUp = false
            while (xp >= xpNeededForLevel(lvl)) {
                xp -= xpNeededForLevel(lvl)
                lvl += 1L
                maxHp += 15.0
                hp = maxHp
                energy = prev.maxEnergy
                leveledUp = true
            }
            val nextProfile = prev.copy(
                level = lvl,
                xp = xp,
                maxHp = maxHp,
                hp = hp,
                energy = energy,
            )
            writeLocalProfile(nextProfile)
            return Result.success(
                GatherAwardResult(
                    newLevel = lvl,
                    leveledUp = leveledUp,
                    newXp = xp,
                    xpNeeded = xpNeededForLevel(lvl),
                )
            )
        }

        return try {
            val uid = requireUserId()
            val invCol = db.collection("users").document(uid).collection("inventory")
            itemDeltas.forEach { (itemId, delta) ->
                if (itemId.isBlank() || delta <= 0L) return@forEach
                val docRef = invCol.document(itemId)
                val snap = docRef.get().await()
                val prevQty = snap.getLong("quantity") ?: 0L
                val nextQty = (prevQty + delta).coerceIn(0L, 99999L)
                if (snap.exists()) {
                    docRef.update(
                        mapOf(
                            "quantity" to nextQty,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                } else {
                    docRef.set(
                        mapOf(
                            "itemId" to itemId,
                            "quantity" to nextQty,
                            "durability" to 100L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val parsed = snap.toObject(PlayerProfileDoc::class.java) ?: PlayerProfileDoc(id = uid, userId = uid)
            var lvl = parsed.level.coerceAtLeast(1L)
            var xp = (parsed.xp + xpGain.coerceAtLeast(0L)).coerceAtLeast(0L)
            var maxHp = parsed.maxHp
            var hp = parsed.hp
            var energy = parsed.energy
            var leveledUp = false
            while (xp >= xpNeededForLevel(lvl)) {
                xp -= xpNeededForLevel(lvl)
                lvl += 1L
                maxHp += 15.0
                hp = maxHp
                energy = parsed.maxEnergy
                leveledUp = true
            }
            userRef.update(
                mapOf(
                    "level" to lvl,
                    "xp" to xp,
                    "maxHp" to maxHp,
                    "hp" to hp,
                    "energy" to energy,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(
                GatherAwardResult(
                    newLevel = lvl,
                    leveledUp = leveledUp,
                    newXp = xp,
                    xpNeeded = xpNeededForLevel(lvl),
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/inventory")
            Result.failure(e)
        }
    }

    suspend fun craftItem(recipe: CraftingRecipeDef): Result<GatherAwardResult> {
        val currentProfile = localProfileFlow.value
        recipe.lockReasonFor(
            playerLevel = currentProfile.level,
            workshopRepaired = currentProfile.workshopRepaired,
        )?.let { lockReason ->
            return Result.failure(IllegalStateException(lockReason))
        }
        val currentInv = localInventoryFlow.value.toMutableList()
        for ((reqId, reqQty) in recipe.ingredients) {
            val owned = currentInv.filter { it.itemId == reqId }.sumOf { it.quantity }
            if (owned < reqQty) {
                return Result.failure(IllegalStateException("مواد اولیه کافی نیست"))
            }
        }
        recipe.ingredients.forEach { (reqId, reqQty) ->
            var remainingToConsume = reqQty
            var idx = currentInv.lastIndex
            while (idx >= 0 && remainingToConsume > 0L) {
                val entry = currentInv[idx]
                if (entry.itemId == reqId && entry.quantity > 0L) {
                    val take = minOf(entry.quantity, remainingToConsume)
                    val left = entry.quantity - take
                    remainingToConsume -= take
                    if (left <= 0L) {
                        currentInv.removeAt(idx)
                    } else {
                        currentInv[idx] = entry.copy(quantity = left)
                    }
                }
                idx--
            }
        }
        val outDef = GameItemCatalog.getItem(recipe.outputItemId)
        val outIdx = currentInv.indexOfFirst { it.itemId == recipe.outputItemId }
        val maxDur = outDef?.maxDurability ?: 0L
        if (outIdx >= 0) {
            val existing = currentInv[outIdx]
            currentInv[outIdx] = existing.copy(
                quantity = (existing.quantity + recipe.outputQty).coerceIn(0L, 99999L),
                durability = if (maxDur > 0L) maxDur else existing.durability,
            )
        } else {
            currentInv.add(
                InventoryEntryDoc(
                    id = recipe.outputItemId,
                    itemId = recipe.outputItemId,
                    quantity = recipe.outputQty.coerceIn(1L, 99999L),
                    durability = if (maxDur > 0L) maxDur else 100L,
                )
            )
        }
        writeLocalInventory(currentInv)

        // Auto-slot newly crafted Stone Tool or Weapon into Character Panel if vacant
        val prevProfile = localProfileFlow.value
        var nextProfile = prevProfile
        if (outDef != null && outDef.isTool) {
            val nextTools = (prevProfile.slottedToolIds + outDef.id).distinct()
            val eqTool = prevProfile.equippedToolId.ifBlank { outDef.id }
            nextProfile = nextProfile.copy(
                slottedToolIds = nextTools,
                equippedToolId = eqTool,
            )
        } else if (outDef != null && outDef.isWeapon) {
            val weapons = prevProfile.slottedWeaponSlots.toMutableList()
            while (weapons.size < 3) weapons.add("")
            if (!weapons.contains(outDef.id)) {
                val freeIdx = weapons.indexOfFirst { it.isBlank() }
                if (freeIdx >= 0) weapons[freeIdx] = outDef.id
            }
            val eqWeapon = if (outDef.id == "stone_spear" || prevProfile.equippedWeaponId.isBlank()) {
                outDef.id
            } else {
                prevProfile.equippedWeaponId
            }
            nextProfile = nextProfile.copy(
                slottedWeaponSlots = weapons,
                equippedWeaponId = eqWeapon,
            )
        }
        if (nextProfile != prevProfile) {
            writeLocalProfile(nextProfile)
        }

        return awardGatherAndXp(itemDeltas = emptyMap(), xpGain = recipe.xpReward)
    }

    suspend fun slotEquipmentItem(itemId: String, targetWeaponSlot: Int? = null): Result<Unit> {
        val def = GameItemCatalog.getItem(itemId)
            ?: return Result.failure(IllegalArgumentException("آیتم نامعتبر"))
        val currentInv = localInventoryFlow.value.toMutableList()
        val ownedIdx = currentInv.indexOfFirst { it.itemId == itemId && it.quantity > 0L }
        if (ownedIdx < 0) return Result.failure(IllegalStateException("آیتم در کوله‌پشتی موجود نیست"))
        if (!def.isTool && !def.isWeapon) {
            return Result.failure(IllegalArgumentException("فقط ابزار یا سلاح در پنل شخصیت قرار می‌گیرد"))
        }
        val prev = localProfileFlow.value
        val incomingSlotIndex = currentInv[ownedIdx].slotIndex
        var displacedItemId: String? = null
        val next = when {
            def.isTool -> {
                val updatedTools = (prev.slottedToolIds + itemId).distinct()
                prev.copy(
                    slottedToolIds = updatedTools,
                    equippedToolId = itemId,
                )
            }
            else -> {
                val weapons = MutableList(3) { idx -> prev.slottedWeaponSlots.getOrNull(idx) ?: "" }
                val oldSlotOfItem = weapons.indexOfFirst { it == itemId }
                val slotIdx = targetWeaponSlot?.coerceIn(0, 2)
                    ?: (if (oldSlotOfItem >= 0) oldSlotOfItem else weapons.indexOfFirst { it.isBlank() }.takeIf { it >= 0 })
                    ?: 0
                val existingInTarget = weapons[slotIdx]
                if (oldSlotOfItem >= 0) {
                    // Reorder/swap between character weapon slots
                    weapons[oldSlotOfItem] = if (existingInTarget != itemId) existingInTarget else ""
                    weapons[slotIdx] = itemId
                } else {
                    if (existingInTarget.isNotBlank() && existingInTarget != itemId) {
                        displacedItemId = existingInTarget
                    }
                    weapons[slotIdx] = itemId
                }
                prev.copy(
                    slottedWeaponSlots = weapons,
                    equippedWeaponId = itemId,
                )
            }
        }
        currentInv[ownedIdx] = currentInv[ownedIdx].copy(slotIndex = -1)
        if (displacedItemId != null) {
            val dIdx = currentInv.indexOfFirst { it.itemId == displacedItemId }
            if (dIdx >= 0) {
                val fallbackSlot = if (incomingSlotIndex >= 0) incomingSlotIndex else findLowestFreeSlot(
                    currentInv,
                    slottedSetFor(next),
                    excludeItemId = displacedItemId,
                )
                currentInv[dIdx] = currentInv[dIdx].copy(slotIndex = fallbackSlot)
            }
        }
        writeLocalProfile(next)
        writeLocalInventory(currentInv)
        return Result.success(Unit)
    }

    suspend fun unslotEquipmentItem(itemId: String, targetBackpackSlot: Int? = null): Result<Unit> {
        val prev = localProfileFlow.value
        val nextTools = prev.slottedToolIds.filterNot { it == itemId }
        val nextWeapons = List(3) { idx ->
            val current = prev.slottedWeaponSlots.getOrNull(idx) ?: ""
            if (current == itemId) "" else current
        }
        val nextEqTool = if (prev.equippedToolId == itemId) nextTools.firstOrNull() ?: "" else prev.equippedToolId
        val nextEqWeapon = if (prev.equippedWeaponId == itemId) {
            nextWeapons.firstOrNull { it.isNotBlank() } ?: ""
        } else {
            prev.equippedWeaponId
        }
        val nextProfile = prev.copy(
            slottedToolIds = nextTools,
            slottedWeaponSlots = nextWeapons,
            equippedToolId = nextEqTool,
            equippedWeaponId = nextEqWeapon,
        )
        writeLocalProfile(nextProfile)

        val currentInv = localInventoryFlow.value.toMutableList()
        val idx = currentInv.indexOfFirst { it.itemId == itemId }
        if (idx >= 0) {
            val slotted = slottedSetFor(nextProfile)
            val desiredSlot = targetBackpackSlot?.takeIf { s ->
                s in 0 until nextProfile.backpackCapacity &&
                    currentInv.none { it.quantity > 0L && !slotted.contains(it.itemId) && it.slotIndex == s }
            } ?: findLowestFreeSlot(currentInv, slotted, excludeItemId = itemId)
            currentInv[idx] = currentInv[idx].copy(slotIndex = desiredSlot)
            writeLocalInventory(currentInv)
        }
        return Result.success(Unit)
    }

    suspend fun moveBackpackItem(itemId: String, targetSlotIndex: Int): Result<Unit> {
        val profile = localProfileFlow.value
        val cap = profile.backpackCapacity.coerceIn(BASE_BACKPACK_CAPACITY, MAX_BACKPACK_CAPACITY)
        if (targetSlotIndex !in 0 until cap) {
            return Result.failure(IllegalArgumentException("جایگاه قفل است"))
        }
        val slotted = slottedSetFor(profile)
        if (slotted.contains(itemId)) {
            return Result.failure(IllegalStateException("آیتم در پنل شخصیت است"))
        }
        val currentInv = localInventoryFlow.value.toMutableList()
        val srcIdx = currentInv.indexOfFirst { it.itemId == itemId && it.quantity > 0L }
        if (srcIdx < 0) return Result.failure(IllegalStateException("آیتم یافت نشد"))

        val srcOldSlot = currentInv[srcIdx].slotIndex
        if (srcOldSlot == targetSlotIndex) return Result.success(Unit)

        val dstIdx = currentInv.indexOfFirst {
            it.quantity > 0L && !slotted.contains(it.itemId) && it.slotIndex == targetSlotIndex
        }
        if (dstIdx >= 0) {
            val swapSlot = if (srcOldSlot >= 0) srcOldSlot else findLowestFreeSlot(currentInv, slotted, excludeItemId = currentInv[dstIdx].itemId)
            currentInv[dstIdx] = currentInv[dstIdx].copy(slotIndex = swapSlot)
        }
        currentInv[srcIdx] = currentInv[srcIdx].copy(slotIndex = targetSlotIndex)
        writeLocalInventory(currentInv)
        return Result.success(Unit)
    }

    suspend fun awardLootItemToSlot(
        itemId: String,
        qty: Long,
        xpGain: Long,
        targetBackpackSlot: Int? = null,
    ): Result<GatherAwardResult> {
        if (qty <= 0L) return awardGatherAndXp(emptyMap(), xpGain)
        val profile = localProfileFlow.value
        val slotted = slottedSetFor(profile)
        val currentInv = localInventoryFlow.value.toMutableList()
        val existingIdx = currentInv.indexOfFirst { it.itemId == itemId }
        if (existingIdx >= 0) {
            val existing = currentInv[existingIdx]
            val slot = if (existing.slotIndex >= 0 || slotted.contains(itemId)) {
                existing.slotIndex
            } else {
                targetBackpackSlot?.takeIf { s ->
                    s in 0 until profile.backpackCapacity &&
                        currentInv.none { it.quantity > 0L && !slotted.contains(it.itemId) && it.slotIndex == s }
                } ?: findLowestFreeSlot(currentInv, slotted, excludeItemId = itemId)
            }
            currentInv[existingIdx] = existing.copy(
                quantity = (existing.quantity + qty).coerceIn(0L, 99999L),
                slotIndex = slot,
            )
        } else {
            val slot = targetBackpackSlot?.takeIf { s ->
                s in 0 until profile.backpackCapacity &&
                    currentInv.none { it.quantity > 0L && !slotted.contains(it.itemId) && it.slotIndex == s }
            } ?: findLowestFreeSlot(currentInv, slotted)
            val def = GameItemCatalog.getItem(itemId)
            currentInv.add(
                InventoryEntryDoc(
                    id = itemId,
                    itemId = itemId,
                    quantity = qty.coerceIn(1L, 99999L),
                    durability = def?.maxDurability?.takeIf { it > 0L } ?: 100L,
                    slotIndex = slot,
                )
            )
        }
        writeLocalInventory(currentInv)
        return awardGatherAndXp(itemDeltas = emptyMap(), xpGain = xpGain)
    }

    suspend fun expandBackpackCapacity(): Result<Int> {
        val profile = localProfileFlow.value
        val spec = nextBackpackUpgradeSpec(profile.backpackCapacity)
            ?: return Result.failure(IllegalStateException("ظرفیت کوله‌پشتی در حداکثر است"))
        if (profile.coins < spec.coinCost) {
            return Result.failure(IllegalStateException("به ${spec.coinCost} سکه نیاز است"))
        }
        val currentInv = localInventoryFlow.value.toMutableList()
        for ((reqId, reqQty) in spec.itemCosts) {
            val owned = currentInv.firstOrNull { it.itemId == reqId }?.quantity ?: 0L
            if (owned < reqQty) {
                return Result.failure(IllegalStateException("${GameItemCatalog.titleOf(reqId)} کافی نیست"))
            }
        }
        spec.itemCosts.forEach { (reqId, reqQty) ->
            val idx = currentInv.indexOfFirst { it.itemId == reqId }
            if (idx >= 0) {
                val left = (currentInv[idx].quantity - reqQty).coerceAtLeast(0L)
                if (left <= 0L) currentInv.removeAt(idx)
                else currentInv[idx] = currentInv[idx].copy(quantity = left)
            }
        }
        writeLocalInventory(currentInv)
        writeLocalProfile(
            profile.copy(
                coins = profile.coins - spec.coinCost,
                backpackCapacity = spec.toCapacity,
            )
        )
        return Result.success(spec.toCapacity)
    }

    suspend fun renamePlayer(newName: String): Result<String> {
        val cleaned = newName.trim().take(24)
        if (cleaned.isBlank()) {
            return Result.failure(IllegalArgumentException("نام بازیکن نمی‌تواند خالی باشد"))
        }
        val res = updateProfile(mapOf("displayName" to cleaned))
        return if (res.isSuccess) Result.success(cleaned) else Result.failure(
            res.exceptionOrNull() ?: IllegalStateException("خطا در ذخیره نام")
        )
    }

    suspend fun sortBackpackInventory(): Result<Unit> {
        val profile = localProfileFlow.value
        val slotted = slottedSetFor(profile)
        val currentInv = localInventoryFlow.value.toMutableList()

        // Merge same-item stacks for stackable resources and sort unlocked backpack entries
        val slottedEntries = currentInv.filter { it.quantity > 0L && slotted.contains(it.itemId) }
        val bagEntries = currentInv.filter { it.quantity > 0L && !slotted.contains(it.itemId) }

        val mergedBag = mutableListOf<InventoryEntryDoc>()
        bagEntries.forEach { entry ->
            val def = GameItemCatalog.getItem(entry.itemId)
            val stackable = def == null || !def.hasDurability
            val existingIdx = if (stackable) mergedBag.indexOfFirst { it.itemId == entry.itemId } else -1
            if (existingIdx >= 0) {
                val ex = mergedBag[existingIdx]
                mergedBag[existingIdx] = ex.copy(quantity = (ex.quantity + entry.quantity).coerceIn(1L, 99999L))
            } else {
                mergedBag.add(entry)
            }
        }

        val sortedBag = mergedBag.sortedWith(
            compareBy<InventoryEntryDoc>(
                { entry ->
                    when (GameItemCatalog.getItem(entry.itemId)?.category) {
                        com.example.game.ItemCategory.WEAPON -> 0
                        com.example.game.ItemCategory.TOOL -> 1
                        com.example.game.ItemCategory.RESOURCE -> 2
                        else -> 3
                    }
                },
                { entry -> GameItemCatalog.titleOf(entry.itemId) },
                { entry -> -entry.durability },
            )
        ).mapIndexed { index, entry -> entry.copy(slotIndex = index) }

        writeLocalInventory(slottedEntries + sortedBag)
        return Result.success(Unit)
    }

    suspend fun splitInventoryEntry(entryId: String): Result<Unit> {
        val profile = localProfileFlow.value
        val cap = profile.backpackCapacity.coerceIn(BASE_BACKPACK_CAPACITY, MAX_BACKPACK_CAPACITY)
        val slotted = slottedSetFor(profile)
        val currentInv = localInventoryFlow.value.toMutableList()
        val srcIdx = currentInv.indexOfFirst { (it.id == entryId || it.itemId == entryId) && it.quantity > 0L }
        if (srcIdx < 0) return Result.failure(IllegalStateException("آیتمی برای تقسیم انتخاب نشده است"))
        val src = currentInv[srcIdx]
        if (slotted.contains(src.itemId)) {
            return Result.failure(IllegalStateException("ابتدا آیتم را از بخش شخصیت خارج کنید"))
        }
        if (src.quantity < 2L) {
            return Result.failure(IllegalStateException("برای تقسیم حداقل ۲ عدد از این آیتم لازم است"))
        }
        val used = currentInv
            .filter { it.quantity > 0L && !slotted.contains(it.itemId) && it.slotIndex >= 0 }
            .map { it.slotIndex }
            .toSet()
        val freeSlot = (0 until cap).firstOrNull { !used.contains(it) }
            ?: return Result.failure(IllegalStateException("جای خالی باز در کوله‌پشتی وجود ندارد"))

        val splitAmount = src.quantity / 2L
        val keepAmount = src.quantity - splitAmount
        currentInv[srcIdx] = src.copy(quantity = keepAmount)
        currentInv.add(
            InventoryEntryDoc(
                id = "${src.itemId}_split_${System.currentTimeMillis()}_$freeSlot",
                itemId = src.itemId,
                quantity = splitAmount,
                durability = src.durability,
                slotIndex = freeSlot,
            )
        )
        writeLocalInventory(currentInv)
        return Result.success(Unit)
    }

    suspend fun deleteInventoryEntry(entryId: String): Result<String> {
        val currentInv = localInventoryFlow.value.toMutableList()
        val idx = currentInv.indexOfFirst { it.id == entryId || it.itemId == entryId }
        if (idx < 0) return Result.failure(IllegalStateException("آیتمی برای حذف انتخاب نشده است"))
        val removed = currentInv[idx]
        val title = GameItemCatalog.titleOf(removed.itemId)
        currentInv.removeAt(idx)

        val profile = localProfileFlow.value
        val remainingSameItem = currentInv.any { it.itemId == removed.itemId && it.quantity > 0L }
        if (!remainingSameItem) {
            val nextTools = profile.slottedToolIds.filterNot { it == removed.itemId }
            val nextWeapons = List(3) { wIdx ->
                val cur = profile.slottedWeaponSlots.getOrNull(wIdx) ?: ""
                if (cur == removed.itemId) "" else cur
            }
            val nextEqWeapon = if (profile.equippedWeaponId == removed.itemId) {
                nextWeapons.firstOrNull { it.isNotBlank() } ?: ""
            } else {
                profile.equippedWeaponId
            }
            val nextEqTool = if (profile.equippedToolId == removed.itemId) {
                nextTools.firstOrNull() ?: ""
            } else {
                profile.equippedToolId
            }
            writeLocalProfile(
                profile.copy(
                    equippedWeaponId = nextEqWeapon,
                    equippedToolId = nextEqTool,
                    slottedToolIds = nextTools,
                    slottedWeaponSlots = nextWeapons,
                )
            )
        }
        writeLocalInventory(currentInv)
        return Result.success(title)
    }

    suspend fun useInventoryEntry(entryId: String): Result<String> {
        val currentInv = localInventoryFlow.value.toMutableList()
        val idx = currentInv.indexOfFirst { (it.id == entryId || it.itemId == entryId) && it.quantity > 0L }
        if (idx < 0) return Result.failure(IllegalStateException("آیتمی انتخاب نشده است"))
        val entry = currentInv[idx]
        val def = GameItemCatalog.getItem(entry.itemId)
            ?: return Result.failure(IllegalArgumentException("آیتم نامعتبر"))

        if (def.isTool || def.isWeapon) {
            val res = slotEquipmentItem(entry.itemId)
            return if (res.isSuccess) Result.success("${def.titleFa} تجهیز شد")
            else Result.failure(res.exceptionOrNull() ?: IllegalStateException("امکان تجهیز نیست"))
        }

        val profile = localProfileFlow.value
        return when (entry.itemId) {
            "meat_raw" -> {
                val left = entry.quantity - 1L
                if (left <= 0L) currentInv.removeAt(idx) else currentInv[idx] = entry.copy(quantity = left)
                writeLocalInventory(currentInv)
                writeLocalProfile(
                    profile.copy(
                        hp = (profile.hp + 12.0).coerceAtMost(profile.maxHp),
                        energy = (profile.energy + 15.0).coerceAtMost(profile.maxEnergy),
                    )
                )
                Result.success("گوشت مصرف شد (+۱۲ جان، +۱۵ انرژی)")
            }
            "fat" -> {
                val left = entry.quantity - 1L
                if (left <= 0L) currentInv.removeAt(idx) else currentInv[idx] = entry.copy(quantity = left)
                writeLocalInventory(currentInv)
                writeLocalProfile(
                    profile.copy(oil = (profile.oil + 25.0).coerceAtMost(100.0))
                )
                Result.success("پیه مصرف شد (+۲۵ روغن)")
            }
            else -> Result.failure(IllegalStateException("«${def.titleFa}» برای مصرف مستقیم نیست"))
        }
    }

    suspend fun repairWorkshop(): Result<GatherAwardResult> {
        val currentInv = localInventoryFlow.value.toMutableList()
        val cost = GameItemCatalog.workshopRepairCost
        for ((reqId, reqQty) in cost) {
            val owned = currentInv.firstOrNull { it.itemId == reqId }?.quantity ?: 0L
            if (owned < reqQty) {
                return Result.failure(IllegalStateException("مواد لازم برای تعمیر کارگاه کافی نیست"))
            }
        }
        cost.forEach { (reqId, reqQty) ->
            val idx = currentInv.indexOfFirst { it.itemId == reqId }
            if (idx >= 0) {
                val left = (currentInv[idx].quantity - reqQty).coerceAtLeast(0L)
                if (left <= 0L) currentInv.removeAt(idx)
                else currentInv[idx] = currentInv[idx].copy(quantity = left)
            }
        }
        writeLocalInventory(currentInv)
        writeLocalProfile(localProfileFlow.value.copy(workshopRepaired = true))
        return awardGatherAndXp(itemDeltas = emptyMap(), xpGain = 35L)
    }

    suspend fun repairTool(itemId: String): Result<Unit> {
        val def = GameItemCatalog.getItem(itemId) ?: return Result.failure(IllegalArgumentException("آیتم نامعتبر"))
        if (!def.hasDurability) return Result.failure(IllegalArgumentException("نیاز به تعمیر ندارد"))
        val currentInv = localInventoryFlow.value.toMutableList()
        val targetIdx = currentInv.indexOfFirst { it.itemId == itemId && it.quantity > 0L }
        if (targetIdx < 0) return Result.failure(IllegalStateException("ابزار در کوله‌پشتی نیست"))

        val repairCost = GameItemCatalog.stoneToolRepairCost
        for ((reqId, reqQty) in repairCost) {
            val owned = currentInv.firstOrNull { it.itemId == reqId }?.quantity ?: 0L
            if (owned < reqQty) return Result.failure(IllegalStateException("چخماق برای تعمیر کافی نیست"))
        }
        repairCost.forEach { (reqId, reqQty) ->
            val idx = currentInv.indexOfFirst { it.itemId == reqId }
            if (idx >= 0) {
                val left = (currentInv[idx].quantity - reqQty).coerceAtLeast(0L)
                if (left <= 0L) currentInv.removeAt(idx)
                else currentInv[idx] = currentInv[idx].copy(quantity = left)
            }
        }
        val freshIdx = currentInv.indexOfFirst { it.itemId == itemId }
        if (freshIdx >= 0) {
            currentInv[freshIdx] = currentInv[freshIdx].copy(durability = def.maxDurability)
        }
        writeLocalInventory(currentInv)
        return Result.success(Unit)
    }

    suspend fun consumeToolDurability(itemId: String, amount: Long = 1L) {
        if (itemId.isBlank() || amount <= 0L) return
        val currentInv = localInventoryFlow.value.toMutableList()
        val idx = currentInv.indexOfFirst { it.itemId == itemId && it.quantity > 0L }
        if (idx < 0) return
        val entry = currentInv[idx]
        val nextDur = (entry.durability - amount).coerceAtLeast(0L)
        if (nextDur != entry.durability) {
            currentInv[idx] = entry.copy(durability = nextDur)
            writeLocalInventory(currentInv)
        }
    }

    suspend fun dropInventoryItem(itemId: String, count: Long = 1L) {
        if (itemId.isBlank() || count <= 0L) return
        val currentInv = localInventoryFlow.value.toMutableList()
        val idx = currentInv.indexOfFirst { it.itemId == itemId }
        if (idx < 0) return
        val entry = currentInv[idx]
        val left = (entry.quantity - count).coerceAtLeast(0L)
        if (left <= 0L) {
            currentInv.removeAt(idx)
            val profile = localProfileFlow.value
            val nextTools = profile.slottedToolIds.filterNot { it == itemId }
            val nextWeapons = List(3) { wIdx ->
                val cur = profile.slottedWeaponSlots.getOrNull(wIdx) ?: ""
                if (cur == itemId) "" else cur
            }
            val nextEqWeapon = if (profile.equippedWeaponId == itemId) {
                nextWeapons.firstOrNull { it.isNotBlank() } ?: ""
            } else {
                profile.equippedWeaponId
            }
            val nextEqTool = if (profile.equippedToolId == itemId) {
                nextTools.firstOrNull() ?: ""
            } else {
                profile.equippedToolId
            }
            writeLocalProfile(
                profile.copy(
                    equippedWeaponId = nextEqWeapon,
                    equippedToolId = nextEqTool,
                    slottedToolIds = nextTools,
                    slottedWeaponSlots = nextWeapons,
                )
            )
        } else {
            currentInv[idx] = entry.copy(quantity = left)
        }
        writeLocalInventory(currentInv)
    }

    suspend fun consumeRopeTrapForDeploy(): Result<Unit> {
        val currentInv = localInventoryFlow.value.toMutableList()
        val idx = currentInv.indexOfFirst { it.itemId == "rope_trap" && it.quantity > 0L }
        if (idx < 0) {
            return Result.failure(IllegalStateException("تله ریسمانی در کوله‌پشتی ندارید"))
        }
        val left = (currentInv[idx].quantity - 1L).coerceAtLeast(0L)
        if (left <= 0L) currentInv.removeAt(idx) else currentInv[idx] = currentInv[idx].copy(quantity = left)
        writeLocalInventory(currentInv)
        val prev = localProfileFlow.value
        writeLocalProfile(prev.copy(trapsPlacedCount = prev.trapsPlacedCount + 1L))
        return Result.success(Unit)
    }

    suspend fun recordHuntStats(
        smallPreyDelta: Long = 0L,
        predatorsDelta: Long = 0L,
        carcassesSkinnedDelta: Long = 0L,
    ) {
        if (smallPreyDelta == 0L && predatorsDelta == 0L && carcassesSkinnedDelta == 0L) return
        val prev = localProfileFlow.value
        writeLocalProfile(
            prev.copy(
                smallPreyHunted = (prev.smallPreyHunted + smallPreyDelta).coerceAtLeast(0L),
                predatorsDefeated = (prev.predatorsDefeated + predatorsDelta).coerceAtLeast(0L),
                carcassesSkinned = (prev.carcassesSkinned + carcassesSkinnedDelta).coerceAtLeast(0L),
            )
        )
    }

    suspend fun applyPlayerCombatDamage(damage: Double): Boolean {
        if (damage <= 0.0) return false
        val prev = localProfileFlow.value
        val nextHp = prev.hp - damage
        return if (nextHp <= 0.0) {
            writeLocalProfile(prev.copy(hp = prev.maxHp, energy = prev.maxEnergy))
            true
        } else {
            writeLocalProfile(prev.copy(hp = nextHp.coerceIn(1.0, prev.maxHp)))
            false
        }
    }

    suspend fun claimHohoQuest(quest: HohoQuestDef): Result<GatherAwardResult> {
        val prev = localProfileFlow.value
        if (prev.claimedQuests.contains(quest.id)) {
            return Result.failure(IllegalStateException("پاداش این مأموریت قبلاً دریافت شده است"))
        }
        writeLocalProfile(
            prev.copy(
                claimedQuests = prev.claimedQuests + quest.id,
                coins = prev.coins + quest.coinReward,
            )
        )
        return awardGatherAndXp(itemDeltas = emptyMap(), xpGain = quest.xpReward)
    }

    suspend fun claimMissionReward(mission: MissionDef): Result<GatherAwardResult> {
        val prev = localProfileFlow.value
        if (prev.claimedQuests.contains(mission.id)) {
            return Result.failure(IllegalStateException("پاداش این مأموریت قبلاً دریافت شده است"))
        }
        val coinGain = mission.rewards.filter { it.kind == MissionRewardKind.COINS }.sumOf { it.amount }
        val xpGain = mission.rewards.filter { it.kind == MissionRewardKind.XP }.sumOf { it.amount }
        val itemDeltas = buildMap<String, Long> {
            mission.rewards.filter { it.kind == MissionRewardKind.ITEM && !it.itemId.isNullOrBlank() }
                .forEach { r -> put(r.itemId!!, (get(r.itemId) ?: 0L) + r.amount) }
        }
        val nextTracked = if (prev.trackedMissionId == mission.id) "" else prev.trackedMissionId
        writeLocalProfile(
            prev.copy(
                claimedQuests = (prev.claimedQuests + mission.id).distinct(),
                coins = prev.coins + coinGain,
                trackedMissionId = nextTracked,
            )
        )
        return awardGatherAndXp(itemDeltas = itemDeltas, xpGain = xpGain)
    }

    suspend fun purchaseShopOffer(
        offer: ShopOfferDef,
        nowMs: Long = System.currentTimeMillis(),
        todayKey: String = ShopCatalog.currentDayKey(),
    ): Result<String> {
        val prev = localProfileFlow.value
        return when (offer.kind) {
            ShopOfferKind.BACKPACK_UPGRADE -> {
                val res = expandBackpackCapacity()
                if (res.isSuccess) {
                    val cap = res.getOrNull() ?: prev.backpackCapacity
                    Result.success("ظرفیت کوله‌پشتی به $cap خانه افزایش یافت")
                } else {
                    Result.failure(res.exceptionOrNull() ?: IllegalStateException("خطا در ارتقای کوله"))
                }
            }

            ShopOfferKind.COIN_PACK -> {
                val nextCoins = (prev.coins + offer.coinGrant).coerceAtMost(999_999L)
                writeLocalProfile(prev.copy(coins = nextCoins))
                Result.success("+${offer.coinGrant} سکه به موجودی اضافه شد")
            }

            ShopOfferKind.VIP_PASS -> {
                if (prev.vipExpiryMs > nowMs) {
                    return Result.failure(IllegalStateException("نشان VIP هم‌اکنون فعال است"))
                }
                if (prev.coins < offer.coinPrice) {
                    return Result.failure(IllegalStateException("سکه کافی نیست"))
                }
                writeLocalProfile(
                    prev.copy(
                        coins = prev.coins - offer.coinPrice,
                        vipExpiryMs = nowMs + ShopCatalog.VIP_DURATION_MS,
                        oil = (prev.oil + offer.oilGrant).coerceAtMost(100.0),
                    )
                )
                Result.success("نشان محافظ VIP برای ۳۰ روز فعال شد!")
            }

            ShopOfferKind.BUNDLE -> {
                if (offer.oneTimeOnly && prev.shopOneTimePurchases.contains(offer.id)) {
                    return Result.failure(IllegalStateException("این بسته قبلاً خریداری شده است"))
                }
                if (prev.coins < offer.coinPrice) {
                    return Result.failure(IllegalStateException("سکه کافی نیست"))
                }
                val itemDeltas = offer.itemGrants.associate { it.itemId to it.quantity }
                val nextOneTime = if (offer.oneTimeOnly) {
                    (prev.shopOneTimePurchases + offer.id).distinct()
                } else {
                    prev.shopOneTimePurchases
                }
                writeLocalProfile(
                    prev.copy(
                        coins = prev.coins - offer.coinPrice,
                        oil = (prev.oil + offer.oilGrant).coerceAtMost(100.0),
                        energy = (prev.energy + offer.energyGrant).coerceAtMost(prev.maxEnergy),
                        hp = (prev.hp + offer.hpGrant).coerceAtMost(prev.maxHp),
                        shopOneTimePurchases = nextOneTime,
                    )
                )
                if (itemDeltas.isNotEmpty()) {
                    awardGatherAndXp(itemDeltas = itemDeltas, xpGain = 0L)
                }
                Result.success("«${offer.titleFa}» خریداری و به کوله اضافه شد")
            }

            ShopOfferKind.HOHO_SUPPLY -> {
                val activeDaily = if (prev.shopDailyResetDate == todayKey) {
                    prev.shopDailyCounts.toMutableMap()
                } else {
                    mutableMapOf()
                }
                val boughtToday = activeDaily[offer.id] ?: 0L
                if (offer.dailyLimit > 0 && boughtToday >= offer.dailyLimit.toLong()) {
                    return Result.failure(IllegalStateException("سقف خرید امروز این کالا تکمیل شده است"))
                }
                if (prev.coins < offer.coinPrice) {
                    return Result.failure(IllegalStateException("سکه کافی نیست"))
                }
                activeDaily[offer.id] = boughtToday + 1L
                val itemDeltas = offer.itemGrants.associate { it.itemId to it.quantity }
                writeLocalProfile(
                    prev.copy(
                        coins = prev.coins - offer.coinPrice,
                        oil = (prev.oil + offer.oilGrant).coerceAtMost(100.0),
                        energy = (prev.energy + offer.energyGrant).coerceAtMost(prev.maxEnergy),
                        hp = (prev.hp + offer.hpGrant).coerceAtMost(prev.maxHp),
                        shopDailyResetDate = todayKey,
                        shopDailyCounts = activeDaily,
                    )
                )
                if (itemDeltas.isNotEmpty()) {
                    awardGatherAndXp(itemDeltas = itemDeltas, xpGain = 0L)
                }
                Result.success("«${offer.titleFa}» خریداری شد")
            }
        }
    }

    suspend fun placeStructure(
        structureId: String,
        stationType: String,
        biome: String,
        gridX: Long,
        gridZ: Long,
    ): Result<Unit> {
        if (!cloudSyncEnabled) {
            val doc = BaseStructureDoc(
                id = structureId,
                structureId = structureId,
                stationType = stationType,
                biome = biome,
                gridX = gridX.coerceIn(-50L, 50L),
                gridZ = gridZ.coerceIn(-50L, 50L),
            )
            localStructuresFlow.value = localStructuresFlow.value.filterNot { it.structureId == structureId } + doc
            return Result.success(Unit)
        }
        var docPath = "users/unknown/structures/$structureId"
        return try {
            val uid = requireUserId()
            require(structureId.isNotBlank()) { "structureId must not be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("structures").document(structureId)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "structureId" to structureId,
                    "stationType" to stationType,
                    "biome" to biome,
                    "gridX" to gridX.coerceIn(-50L, 50L),
                    "gridZ" to gridZ.coerceIn(-50L, 50L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun moveStructure(structureId: String, gridX: Long, gridZ: Long): Result<Unit> {
        if (!cloudSyncEnabled) {
            localStructuresFlow.value = localStructuresFlow.value.map {
                if (it.structureId == structureId) {
                    it.copy(gridX = gridX.coerceIn(-50L, 50L), gridZ = gridZ.coerceIn(-50L, 50L))
                } else it
            }
            return Result.success(Unit)
        }
        var docPath = "users/unknown/structures/$structureId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("structures").document(structureId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "gridX" to gridX.coerceIn(-50L, 50L),
                    "gridZ" to gridZ.coerceIn(-50L, 50L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStructure(structureId: String): Result<Unit> {
        if (!cloudSyncEnabled) {
            localStructuresFlow.value = localStructuresFlow.value.filterNot { it.structureId == structureId }
            return Result.success(Unit)
        }
        var docPath = "users/unknown/structures/$structureId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("structures").document(structureId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun startCraftingJob(
        jobId: String,
        recipeId: String,
        stationType: String,
        startedAtMs: Long,
        durationMs: Long,
    ): Result<Unit> {
        if (!cloudSyncEnabled) {
            val job = CraftingJobDoc(
                id = jobId,
                recipeId = recipeId,
                stationType = stationType,
                startedAtMs = startedAtMs.coerceAtLeast(0L),
                durationMs = durationMs.coerceIn(0L, 86_400_000L),
                claimed = false,
            )
            localCraftingJobsFlow.value = localCraftingJobsFlow.value.filterNot { it.id == jobId } + job
            return Result.success(Unit)
        }
        var docPath = "users/unknown/craftingJobs/$jobId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("craftingJobs").document(jobId)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "recipeId" to recipeId,
                    "stationType" to stationType,
                    "startedAtMs" to startedAtMs.coerceAtLeast(0L),
                    "durationMs" to durationMs.coerceIn(0L, 86_400_000L),
                    "claimed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimCraftingJob(jobId: String): Result<Unit> {
        if (!cloudSyncEnabled) {
            localCraftingJobsFlow.value = localCraftingJobsFlow.value.map {
                if (it.id == jobId) it.copy(claimed = true) else it
            }
            return Result.success(Unit)
        }
        var docPath = "users/unknown/craftingJobs/$jobId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("craftingJobs").document(jobId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "claimed" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
