package com.example.game

import com.example.data.InventoryEntryDoc
import com.example.data.PlayerProfileDoc

enum class MissionCategory {
    STORY,
    DAILY,
}

enum class MissionListEntryKind {
    CHAPTER_HEADER,
    SIDE_HEADER,
    QUEST,
}

enum class MissionRewardKind {
    ITEM,
    COINS,
    XP,
}

data class MissionRewardSpec(
    val kind: MissionRewardKind,
    val amount: Long,
    val itemId: String? = null,
    val labelFa: String,
)

data class MissionDef(
    val id: String,
    val category: MissionCategory,
    val kind: MissionListEntryKind,
    val titleFa: String,
    val locationFa: String = "",
    val objectiveFa: String = "",
    val narrativeFa: String = "",
    val tipFa: String = "",
    val targetCount: Long = 1L,
    val preCompleted: Boolean = false,
    val rewards: List<MissionRewardSpec> = emptyList(),
)

data class MissionStatus(
    val def: MissionDef,
    val currentCount: Long,
    val completed: Boolean,
    val claimed: Boolean,
) {
    val canClaim: Boolean get() = def.kind == MissionListEntryKind.QUEST && completed && !claimed
}

object MissionCatalog {
    const val DEFAULT_TRACKED_MISSION_ID = "story_pulse_track"

    val storyEntries: List<MissionDef> = listOf(
        MissionDef(
            id = "header_act_1",
            category = MissionCategory.STORY,
            kind = MissionListEntryKind.CHAPTER_HEADER,
            titleFa = "پرده ۱: پالسِ خاموش",
        ),
        MissionDef(
            id = "story_pulse_track",
            category = MissionCategory.STORY,
            kind = MissionListEntryKind.QUEST,
            titleFa = "ردیابی پالس اضطراری",
            locationFa = "پایگاه اصلی — جنگل انبوه",
            objectiveFa = "ساخت تله‌ی ریسمانی و بررسی لوح شماره ۱",
            narrativeFa = "هوهو نگران موج‌های غیرعادی اطراف پرتال متروکه است. پیش از پیشروی به سمت رودخانه، باید سرپناه را امن کنی و نخستین سنگ‌نوشته‌ی معماران را بخوانی.",
            tipFa = "راهنما: ابتدا تله‌ی ریسمانی را در کارگاه بساز و سپس لوح باستانی کنار پایگاه را بررسی کن.",
            targetCount = 2L,
            rewards = listOf(
                MissionRewardSpec(MissionRewardKind.ITEM, 1L, itemId = "stone_spear", labelFa = "نیزه‌ی سنگی"),
                MissionRewardSpec(MissionRewardKind.XP, 450L, labelFa = "امتیاز تجربه"),
            ),
        ),
        MissionDef(
            id = "story_river_bridge",
            category = MissionCategory.STORY,
            kind = MissionListEntryKind.QUEST,
            titleFa = "عبور از رودخانه و پل کهن",
            locationFa = "رودخانه‌ی بی‌انتها",
            objectiveFa = "ترمیم پل رودخانه و کشف لوح ۲",
            narrativeFa = "پرتال شرقی به سنگلاخ و کوره‌های کهن راه دارد؛ اما پل چوبی کنار رودخانه در طوفان شبح‌ها آسیب دیده است.",
            tipFa = "راهنما: چوب و طناب کافی آماده کن و با عبور از پل، ثبت پایگاه دوم را بخوان.",
            targetCount = 2L,
            rewards = listOf(
                MissionRewardSpec(MissionRewardKind.COINS, 120L, labelFa = "سکه"),
                MissionRewardSpec(MissionRewardKind.XP, 500L, labelFa = "امتیاز تجربه"),
            ),
        ),
        MissionDef(
            id = "header_side_quests",
            category = MissionCategory.STORY,
            kind = MissionListEntryKind.SIDE_HEADER,
            titleFa = "مأموریت‌های جانبی",
        ),
        MissionDef(
            id = "quest_sickle_prep",
            category = MissionCategory.STORY,
            kind = MissionListEntryKind.QUEST,
            titleFa = "آماده‌سازی داس سنگی",
            locationFa = "جنگل انبوه",
            objectiveFa = "ساخت ۱ داس سنگی در کارگاه",
            narrativeFa = "برای برداشت سریع پوست، پیه و گوشت شکار، داس سنگی کارآمدترین ابزار پایه‌ی پیکسل است.",
            tipFa = "راهنما: از تب ساخت وسایل یا کارگاه اصلی یک داس سنگی بساز.",
            targetCount = 1L,
            preCompleted = true,
            rewards = listOf(
                MissionRewardSpec(MissionRewardKind.COINS, 25L, labelFa = "سکه"),
                MissionRewardSpec(MissionRewardKind.XP, 30L, labelFa = "امتیاز تجربه"),
            ),
        ),
        MissionDef(
            id = "quest_rope_trap",
            category = MissionCategory.STORY,
            kind = MissionListEntryKind.QUEST,
            titleFa = "تله‌ی ریسمانی برای شکار",
            locationFa = "حاشیه‌ی پایگاه اصلی",
            objectiveFa = "ساخت یا کارگذاری تله‌ی ریسمانی",
            narrativeFa = "شکار حیوانات کوچک مثل خرگوش و قرقاول بدون تله‌ی ریسمانی انرژی زیادی از پیکسل می‌گیرد.",
            tipFa = "راهنما: یک تله‌ی ریسمانی بساز و از کوله‌پشتی روی زمین بگذار.",
            targetCount = 1L,
            rewards = listOf(
                MissionRewardSpec(MissionRewardKind.COINS, 35L, labelFa = "سکه"),
                MissionRewardSpec(MissionRewardKind.XP, 40L, labelFa = "امتیاز تجربه"),
            ),
        ),
        MissionDef(
            id = "story_act_0_orbit",
            category = MissionCategory.STORY,
            kind = MissionListEntryKind.QUEST,
            titleFa = "پرده ۰: سقوط در مدار",
            locationFa = "لاشه سفینه — تپه مهتاب",
            objectiveFa = "بازیابی سیستم تعادل پس از فرود اضطراری",
            narrativeFa = "سیگنال پالسِ خاموش ناوبری سفینه را قفل کرد؛ با بازیابی هسته اولیه، پیکسل آماده کاوش جنگل شد.",
            tipFa = "این مأموریت آغازین با موفقیت تکمیل شده است.",
            targetCount = 1L,
            preCompleted = true,
            rewards = listOf(
                MissionRewardSpec(MissionRewardKind.XP, 100L, labelFa = "امتیاز تجربه"),
            ),
        ),
        MissionDef(
            id = "story_hearth_workshop",
            category = MissionCategory.STORY,
            kind = MissionListEntryKind.QUEST,
            titleFa = "برپایی آتش و کارگاه اصلی",
            locationFa = "پایگاه اصلی",
            objectiveFa = "راه‌اندازی میز کار و اجاق اولیه",
            narrativeFa = "نارنج و هوهو کنار صخره راهنمایت کردند تا نخستین پناهگاه و کارگاه بقا را زنده کنی.",
            tipFa = "این مرحله با موفقیت تکمیل شده است.",
            targetCount = 1L,
            preCompleted = true,
            rewards = listOf(
                MissionRewardSpec(MissionRewardKind.COINS, 40L, labelFa = "سکه"),
                MissionRewardSpec(MissionRewardKind.XP, 120L, labelFa = "امتیاز تجربه"),
            ),
        ),
        MissionDef(
            id = "story_first_club",
            category = MissionCategory.STORY,
            kind = MissionListEntryKind.QUEST,
            titleFa = "ساخت نخستین سلاح سنگی",
            locationFa = "جنگل انبوه",
            objectiveFa = "تجهیز چماق چوبی یا سلاح دفاعی",
            narrativeFa = "جنگل شب‌ها بی‌خطر نیست؛ داشتن سلاح آماده در اسلات سریع، نخستین شرط دوام آوردن است.",
            tipFa = "این مرحله با موفقیت تکمیل شده است.",
            targetCount = 1L,
            preCompleted = true,
            rewards = listOf(
                MissionRewardSpec(MissionRewardKind.XP, 80L, labelFa = "امتیاز تجربه"),
            ),
        ),
    )

    val dailyEntries: List<MissionDef> = listOf(
        MissionDef(
            id = "header_daily_hoho",
            category = MissionCategory.DAILY,
            kind = MissionListEntryKind.CHAPTER_HEADER,
            titleFa = "وظایف امروز هوهو",
        ),
        MissionDef(
            id = "quest_boar_coyote",
            category = MissionCategory.DAILY,
            kind = MissionListEntryKind.QUEST,
            titleFa = "شکار گراز و کفتار جنگل",
            locationFa = "تپه شمالی جنگل",
            objectiveFa = "دفع مهاجمان اطراف پایگاه",
            narrativeFa = "مهاجمان وحشی به حصارهای نزدیک پایگاه نزدیک شده‌اند. یک شکارچی آماده باید مسیر را امن کند.",
            tipFa = "راهنما: با سلاح مناسب و جاخالی، ۳ گراز یا کفتار را شکست بده.",
            targetCount = 3L,
            preCompleted = true,
            rewards = listOf(
                MissionRewardSpec(MissionRewardKind.COINS, 80L, labelFa = "سکه"),
                MissionRewardSpec(MissionRewardKind.XP, 250L, labelFa = "امتیاز تجربه"),
            ),
        ),
        MissionDef(
            id = "daily_dry_wood",
            category = MissionCategory.DAILY,
            kind = MissionListEntryKind.QUEST,
            titleFa = "جمع‌آوری ۵ چوب خشک",
            locationFa = "جنگل انبوه",
            objectiveFa = "ذخیره شاخه و چوب برای اجاق و کوره‌ها",
            narrativeFa = "اجاق پایگاه و کوره‌ی زغال برای ادامه‌ی ساخت‌وساز به سوخت تازه نیاز دارند.",
            tipFa = "راهنما: از درختان و بوته‌های اطراف شاخه و چوب جمع‌آوری کن.",
            targetCount = 5L,
            preCompleted = true,
            rewards = listOf(
                MissionRewardSpec(MissionRewardKind.COINS, 45L, labelFa = "سکه"),
                MissionRewardSpec(MissionRewardKind.XP, 140L, labelFa = "امتیاز تجربه"),
            ),
        ),
        MissionDef(
            id = "quest_skinning_master",
            category = MissionCategory.DAILY,
            kind = MissionListEntryKind.QUEST,
            titleFa = "دباغی ۳ پوست حیوان",
            locationFa = "کارگاه دباغی — پایگاه",
            objectiveFa = "برداشت لاشه و آماده‌سازی پوست",
            narrativeFa = "پوست دباغی‌شده برای دوخت تجهیزات مقاوم در برابر سرما و ضربه ضروری است.",
            tipFa = "راهنما: پس از شکار، با داس سنگی لاشه‌ها را برداشت کن و در رک دباغی قرار بده.",
            targetCount = 3L,
            rewards = listOf(
                MissionRewardSpec(MissionRewardKind.COINS, 65L, labelFa = "سکه"),
                MissionRewardSpec(MissionRewardKind.XP, 190L, labelFa = "امتیاز تجربه"),
            ),
        ),
    )

    val allQuestDefs: List<MissionDef> =
        (storyEntries + dailyEntries).filter { it.kind == MissionListEntryKind.QUEST }

    fun evaluateStatuses(
        category: MissionCategory,
        profile: PlayerProfileDoc,
        inventory: List<InventoryEntryDoc>,
    ): List<MissionStatus> {
        val entries = when (category) {
            MissionCategory.STORY -> storyEntries
            MissionCategory.DAILY -> dailyEntries
        }
        val invMap = inventory.associateBy { it.itemId }
        val hasTrap = (invMap["rope_trap"]?.quantity ?: 0L) > 0L || profile.trapsPlacedCount > 0L
        val hasLog1 = profile.unlockedLogs.contains("log_1")
        val hasLog2 = profile.unlockedLogs.contains("log_2")
        val woodCount = (invMap["branch"]?.quantity ?: 0L) + (invMap["wood"]?.quantity ?: 0L)

        return entries.map { def ->
            if (def.kind != MissionListEntryKind.QUEST) {
                return@map MissionStatus(def = def, currentCount = 0L, completed = false, claimed = false)
            }
            val isClaimed = profile.claimedQuests.contains(def.id) ||
                (def.preCompleted && !isDailyClaimableSample(def.id))
            val raw = when (def.id) {
                "story_pulse_track" -> (if (hasTrap) 1L else 0L) + (if (hasLog1) 1L else 0L)
                "story_river_bridge" -> (if (profile.riverBridgeBuilt) 1L else 0L) + (if (hasLog2) 1L else 0L)
                "quest_sickle_prep" -> if (def.preCompleted || (invMap["stone_sickle"]?.quantity ?: 0L) > 0L) 1L else 0L
                "quest_rope_trap" -> maxOf(if (hasTrap) 1L else 0L, profile.smallPreyHunted)
                "quest_boar_coyote" -> maxOf(if (def.preCompleted) def.targetCount else 0L, profile.predatorsDefeated)
                "daily_dry_wood" -> maxOf(if (def.preCompleted) def.targetCount else 0L, woodCount)
                "quest_skinning_master" -> profile.carcassesSkinned
                else -> if (def.preCompleted) def.targetCount else 0L
            }
            val clamped = if (isClaimed) def.targetCount else raw.coerceIn(0L, def.targetCount)
            MissionStatus(
                def = def,
                currentCount = clamped,
                completed = isClaimed || clamped >= def.targetCount,
                claimed = isClaimed,
            )
        }
    }

    fun activeStoryCount(profile: PlayerProfileDoc, inventory: List<InventoryEntryDoc>): Int =
        evaluateStatuses(MissionCategory.STORY, profile, inventory)
            .count { it.def.kind == MissionListEntryKind.QUEST && !it.completed }

    // Daily sample quest ("quest_boar_coyote") starts completed & unclaimed so players can immediately test claiming rewards
    private fun isDailyClaimableSample(id: String): Boolean = id == "quest_boar_coyote"
}
