package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PlayerProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "پیکسل",
    val level: Long = 5L,
    val xp: Long = 140L,
    val hp: Double = 78.0,
    val maxHp: Double = 100.0,
    val energy: Double = 84.0,
    val maxEnergy: Double = 100.0,
    val oil: Double = 62.0,
    val coins: Long = 240L,
    val currentBiome: String = "FOREST",
    val activeWeapon: String = "FIST",
    val beltLampActive: Boolean = false,
    val workshopRepaired: Boolean = false,
    val equippedWeaponId: String = "wooden_club",
    val equippedToolId: String = "",
    val slottedToolIds: List<String> = emptyList(),
    val slottedWeaponSlots: List<String> = listOf("wooden_club", "", ""),
    val backpackCapacity: Int = 10,
    val prologueSeen: Boolean = false,
    val riverBridgeBuilt: Boolean = false,
    val repairedPortals: List<String> = listOf("FOREST"),
    val unlockedLogs: List<String> = emptyList(),
    val claimedQuests: List<String> = emptyList(),
    val trackedMissionId: String = "story_pulse_track",
    val trapsPlacedCount: Long = 0L,
    val smallPreyHunted: Long = 0L,
    val predatorsDefeated: Long = 0L,
    val carcassesSkinned: Long = 0L,
    val arenaLastClearedMs: Long = 0L,
    val vipExpiryMs: Long = 0L,
    val shopDailyResetDate: String = "",
    val shopDailyCounts: Map<String, Long> = emptyMap(),
    val shopOneTimePurchases: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun isVipActive(nowMs: Long = System.currentTimeMillis()): Boolean = vipExpiryMs > nowMs
}

@Keep
@IgnoreExtraProperties
data class InventoryEntryDoc(
    @DocumentId val id: String = "",
    val itemId: String = "",
    val quantity: Long = 0L,
    val durability: Long = 0L,
    val slotIndex: Int = -1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BaseStructureDoc(
    @DocumentId val id: String = "",
    val structureId: String = "",
    val stationType: String = "",
    val biome: String = "FOREST",
    val gridX: Long = 0L,
    val gridZ: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CraftingJobDoc(
    @DocumentId val id: String = "",
    val recipeId: String = "",
    val stationType: String = "",
    val startedAtMs: Long = 0L,
    val durationMs: Long = 0L,
    val claimed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
