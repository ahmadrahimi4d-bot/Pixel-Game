package com.example.game

import com.example.data.InventoryEntryDoc
import com.example.data.PlayerProfileDoc

data class HohoQuestDef(
    val id: String,
    val titleFa: String,
    val descriptionFa: String,
    val iconItemId: String,
    val targetCount: Long,
    val coinReward: Long,
    val xpReward: Long,
)

data class HohoQuestStatus(
    val quest: HohoQuestDef,
    val currentCount: Long,
    val completed: Boolean,
    val claimed: Boolean,
) {
    val canClaim: Boolean get() = completed && !claimed
}

object HohoQuestCatalog {
    val quests: List<HohoQuestDef> = listOf(
        HohoQuestDef(
            id = "quest_sickle_prep",
            titleFa = "آماده‌سازی ابزار شکار",
            descriptionFa = "یک داس سنگی بساز تا بتوانی لاشه‌ی حیوانات جنگل را سریع برداشت کنی.",
            iconItemId = "stone_sickle",
            targetCount = 1L,
            coinReward = 25L,
            xpReward = 30L,
        ),
        HohoQuestDef(
            id = "quest_rope_trap",
            titleFa = "شکار با تله ریسمانی",
            descriptionFa = "یک تله ریسمانی بساز و روی زمین بگذار یا خرگوش و قرقاول شکار کن.",
            iconItemId = "rope_trap",
            targetCount = 1L,
            coinReward = 35L,
            xpReward = 40L,
        ),
        HohoQuestDef(
            id = "quest_boar_coyote",
            titleFa = "مهار گراز و کایوت",
            descriptionFa = "با سپر یا جاخالی از خط قرمز شارژ گراز بگذر و ۱ گراز وحشی یا کایوت را شکست بده.",
            iconItemId = "stone_spear",
            targetCount = 1L,
            coinReward = 55L,
            xpReward = 60L,
        ),
        HohoQuestDef(
            id = "quest_skinning_master",
            titleFa = "برداشت غنایم شکار",
            descriptionFa = "۳ لاشه را با داس سنگی برداشت کن و گوشت خام، پوست و پیه جمع‌آوری کن.",
            iconItemId = "meat_raw",
            targetCount = 3L,
            coinReward = 80L,
            xpReward = 85L,
        ),
    )

    fun evaluateStatuses(
        profile: PlayerProfileDoc,
        inventory: List<InventoryEntryDoc>,
    ): List<HohoQuestStatus> {
        val invMap = inventory.associateBy { it.itemId }
        val hasSickle = (invMap["stone_sickle"]?.quantity ?: 0L) > 0L
        val hasTrapOrUsed = (invMap["rope_trap"]?.quantity ?: 0L) > 0L || profile.trapsPlacedCount > 0L

        return quests.map { q ->
            val rawProgress = when (q.id) {
                "quest_sickle_prep" -> if (hasSickle) 1L else 0L
                "quest_rope_trap" -> maxOf(if (hasTrapOrUsed) 1L else 0L, profile.smallPreyHunted)
                "quest_boar_coyote" -> profile.predatorsDefeated
                "quest_skinning_master" -> profile.carcassesSkinned
                else -> 0L
            }
            val clamped = rawProgress.coerceIn(0L, q.targetCount)
            val isClaimed = profile.claimedQuests.contains(q.id)
            HohoQuestStatus(
                quest = q,
                currentCount = if (isClaimed) q.targetCount else clamped,
                completed = isClaimed || clamped >= q.targetCount,
                claimed = isClaimed,
            )
        }
    }
}
