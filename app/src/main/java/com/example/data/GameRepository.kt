package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.R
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
        private const val KEY_PROLOGUE_SEEN = "prologue_seen"
        private const val KEY_BRIDGE_BUILT = "river_bridge_built"
        private const val KEY_PORTALS = "repaired_portals"
        private const val KEY_UNLOCKED_LOGS = "unlocked_logs"
        private const val KEY_ARENA_CLEARED = "arena_last_cleared_ms"
        private const val KEY_INVENTORY = "inventory_json"

        private const val KEY_HAPTICS = "ui_haptics_enabled"
        private const val KEY_PARTICLES = "ui_ambient_particles"
        private const val KEY_HUD_OPACITY = "ui_hud_opacity"

        fun xpNeededForLevel(level: Long): Long = level.coerceAtLeast(1L) * 50L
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
                    add(
                        InventoryEntryDoc(
                            id = itemId,
                            itemId = itemId,
                            quantity = obj.optLong("quantity", 0L).coerceIn(0L, 99999L),
                            durability = obj.optLong("durability", 100L).coerceIn(0L, 500L),
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeLocalInventory(items: List<InventoryEntryDoc>) {
        val arr = JSONArray()
        items.forEach { item ->
            if (item.itemId.isNotBlank() && item.quantity > 0L) {
                arr.put(
                    JSONObject().apply {
                        put("itemId", item.itemId)
                        put("quantity", item.quantity.coerceIn(0L, 99999L))
                        put("durability", item.durability.coerceIn(0L, 500L))
                    }
                )
            }
        }
        prefs.edit().putString(KEY_INVENTORY, arr.toString()).apply()
        localInventoryFlow.value = items.filter { it.quantity > 0L }
    }

    private fun readLocalProfile(): PlayerProfileDoc {
        val portalsRaw = prefs.getString(KEY_PORTALS, "FOREST") ?: "FOREST"
        val logsRaw = prefs.getString(KEY_UNLOCKED_LOGS, "") ?: ""
        return PlayerProfileDoc(
            id = LOCAL_USER_ID,
            userId = LOCAL_USER_ID,
            displayName = prefs.getString(KEY_DISPLAY_NAME, "پیکسل") ?: "پیکسل",
            level = prefs.getLong(KEY_LEVEL, 1L),
            xp = prefs.getLong(KEY_XP, 0L),
            hp = prefs.getFloat(KEY_HP, 100f).toDouble(),
            maxHp = prefs.getFloat(KEY_MAX_HP, 100f).toDouble(),
            energy = prefs.getFloat(KEY_ENERGY, 50f).toDouble(),
            maxEnergy = prefs.getFloat(KEY_MAX_ENERGY, 50f).toDouble(),
            oil = prefs.getFloat(KEY_OIL, 100f).toDouble(),
            coins = prefs.getLong(KEY_COINS, 20L),
            currentBiome = prefs.getString(KEY_BIOME, "FOREST") ?: "FOREST",
            activeWeapon = prefs.getString(KEY_WEAPON, "FIST") ?: "FIST",
            beltLampActive = prefs.getBoolean(KEY_LAMP, false),
            prologueSeen = prefs.getBoolean(KEY_PROLOGUE_SEEN, false),
            riverBridgeBuilt = prefs.getBoolean(KEY_BRIDGE_BUILT, false),
            repairedPortals = portalsRaw.split(",").filter { it.isNotBlank() }.ifEmpty { listOf("FOREST") },
            unlockedLogs = logsRaw.split(",").filter { it.isNotBlank() },
            arenaLastClearedMs = prefs.getLong(KEY_ARENA_CLEARED, 0L),
        )
    }

    private fun writeLocalProfile(profile: PlayerProfileDoc) {
        prefs.edit()
            .putString(KEY_DISPLAY_NAME, profile.displayName)
            .putLong(KEY_LEVEL, profile.level)
            .putLong(KEY_XP, profile.xp)
            .putFloat(KEY_HP, profile.hp.toFloat())
            .putFloat(KEY_MAX_HP, profile.maxHp.toFloat())
            .putFloat(KEY_ENERGY, profile.energy.toFloat())
            .putFloat(KEY_MAX_ENERGY, profile.maxEnergy.toFloat())
            .putFloat(KEY_OIL, profile.oil.toFloat())
            .putLong(KEY_COINS, profile.coins)
            .putString(KEY_BIOME, profile.currentBiome)
            .putString(KEY_WEAPON, profile.activeWeapon)
            .putBoolean(KEY_LAMP, profile.beltLampActive)
            .putBoolean(KEY_PROLOGUE_SEEN, profile.prologueSeen)
            .putBoolean(KEY_BRIDGE_BUILT, profile.riverBridgeBuilt)
            .putString(KEY_PORTALS, profile.repairedPortals.joinToString(","))
            .putString(KEY_UNLOCKED_LOGS, profile.unlockedLogs.joinToString(","))
            .putLong(KEY_ARENA_CLEARED, profile.arenaLastClearedMs)
            .apply()
        localProfileFlow.value = profile
    }

    fun loadHapticsEnabled(): Boolean = prefs.getBoolean(KEY_HAPTICS, true)
    fun loadAmbientParticles(): Boolean = prefs.getBoolean(KEY_PARTICLES, true)
    fun loadHudOpacity(): Float = prefs.getFloat(KEY_HUD_OPACITY, 0.92f).coerceIn(0.45f, 1.0f)

    fun saveUiPreferences(hapticsEnabled: Boolean, ambientParticles: Boolean, hudOpacity: Float) {
        prefs.edit()
            .putBoolean(KEY_HAPTICS, hapticsEnabled)
            .putBoolean(KEY_PARTICLES, ambientParticles)
            .putFloat(KEY_HUD_OPACITY, hudOpacity.coerceIn(0.45f, 1.0f))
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
                "energy" to 50.0,
                "maxEnergy" to 50.0,
                "oil" to 100.0,
                "coins" to 20L,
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
                    "prologueSeen" -> next.copy(prologueSeen = value as? Boolean ?: next.prologueSeen)
                    "riverBridgeBuilt" -> next.copy(riverBridgeBuilt = value as? Boolean ?: next.riverBridgeBuilt)
                    "repairedPortals" -> next.copy(repairedPortals = (value as? List<String>) ?: next.repairedPortals)
                    "unlockedLogs" -> next.copy(unlockedLogs = (value as? List<String>) ?: next.unlockedLogs)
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
