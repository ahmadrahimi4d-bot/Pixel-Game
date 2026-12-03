package com.example.game

enum class ItemCategory(val titleFa: String) {
    ALL("همه"),
    TOOL("ابزار"),
    WEAPON("سلاح"),
    RESOURCE("منابع"),
}

enum class ToolRole {
    NONE,
    AXE,
    PICKAXE,
    SHOVEL,
    SICKLE,
    MELEE_WEAPON,
}

enum class CraftingStation(val titleFa: String) {
    HAND("ساخت دستی"),
    WORKSHOP("کارگاه تعمیرشده"),
}

data class GameItemDef(
    val id: String,
    val titleFa: String,
    val subtitleFa: String,
    val descriptionFa: String,
    val category: ItemCategory,
    val toolRole: ToolRole = ToolRole.NONE,
    val tier: Int = 0,
    val maxDurability: Long = 0L,
    val attackMultiplier: Float = 1f,
) {
    val hasDurability: Boolean get() = maxDurability > 0L
    val isWeapon: Boolean get() = category == ItemCategory.WEAPON
    val isTool: Boolean get() = category == ItemCategory.TOOL
}

data class CraftingRecipeDef(
    val recipeId: String,
    val outputItemId: String,
    val outputQty: Long = 1L,
    val ingredients: Map<String, Long>,
    val station: CraftingStation,
    val xpReward: Long,
)

object GameItemCatalog {
    const val STONE_TOOL_MAX_DURABILITY = 60L
    const val DULL_DURABILITY_THRESHOLD = 15L // <= 25% of 60 -> 40% slower

    val workshopRepairCost: Map<String, Long> = mapOf(
        "branch" to 3L,
        "flint" to 2L,
        "wood" to 3L,
    )

    val stoneToolRepairCost: Map<String, Long> = mapOf(
        "flint" to 1L,
    )

    val items: List<GameItemDef> = listOf(
        // Stone Tools (Durability 60)
        GameItemDef(
            id = "stone_axe",
            titleFa = "تبر سنگی",
            subtitleFa = "بریدن درختان سخت و کاج",
            descriptionFa = "تیغه‌ی چخماقی بسته‌شده با ریسمان روی شاخه‌ی محکم. برای بریدن تنه‌ی درختان بلوط سخت ضروری است و سرعت جمع‌آوری چوب را دو برابر می‌کند.",
            category = ItemCategory.TOOL,
            toolRole = ToolRole.AXE,
            tier = 1,
            maxDurability = STONE_TOOL_MAX_DURABILITY,
            attackMultiplier = 1.5f,
        ),
        GameItemDef(
            id = "stone_pickaxe",
            titleFa = "کلنگ سنگی",
            subtitleFa = "استخراج سنگ معدن و چخماق",
            descriptionFa = "نوک تیز چخماقی برای شکستن تخته‌سنگ‌های جنگل و استخراج سنگ و چخماق تازه.",
            category = ItemCategory.TOOL,
            toolRole = ToolRole.PICKAXE,
            tier = 1,
            maxDurability = STONE_TOOL_MAX_DURABILITY,
            attackMultiplier = 1.4f,
        ),
        GameItemDef(
            id = "stone_shovel",
            titleFa = "بیل سنگی",
            subtitleFa = "حفاری خاک رس و شن",
            descriptionFa = "ابزار حفر پهن از سنگ تراش‌خورده برای استخراج خاک رس بستر زمین.",
            category = ItemCategory.TOOL,
            toolRole = ToolRole.SHOVEL,
            tier = 1,
            maxDurability = STONE_TOOL_MAX_DURABILITY,
            attackMultiplier = 1.2f,
        ),
        GameItemDef(
            id = "stone_sickle",
            titleFa = "داس سنگی",
            subtitleFa = "درودن سریع الیاف و بوته‌ها",
            descriptionFa = "تیغه‌ی هلالی تیز برای بریدن سریع بوته‌های سرخس و جمع‌آوری فراوان الیاف گیاهی.",
            category = ItemCategory.TOOL,
            toolRole = ToolRole.SICKLE,
            tier = 1,
            maxDurability = STONE_TOOL_MAX_DURABILITY,
            attackMultiplier = 1.3f,
        ),
        // Weapons (Durability 60)
        GameItemDef(
            id = "wooden_club",
            titleFa = "چماق چوبی",
            subtitleFa = "سلاح سنگین ضربه‌زن",
            descriptionFa = "چماق گره‌دار جنگلی با آسیب ۱.۸ برابر مشت و برد بیشتر برای دفاع و کمبوی سنگین.",
            category = ItemCategory.WEAPON,
            toolRole = ToolRole.MELEE_WEAPON,
            tier = 1,
            maxDurability = STONE_TOOL_MAX_DURABILITY,
            attackMultiplier = 1.8f,
        ),
        GameItemDef(
            id = "stone_spear",
            titleFa = "نیزه سنگی",
            subtitleFa = "سلاح برد بلند عصر سنگ",
            descriptionFa = "نیزه‌ی نوک‌چخماقی ساخته‌شده در کارگاه با ۲.۴ برابر آسیب مشت و برد بلندتر.",
            category = ItemCategory.WEAPON,
            toolRole = ToolRole.MELEE_WEAPON,
            tier = 1,
            maxDurability = STONE_TOOL_MAX_DURABILITY,
            attackMultiplier = 2.4f,
        ),
        // Resources & Intermediates
        GameItemDef(
            id = "flint",
            titleFa = "چخماق",
            subtitleFa = "ماده‌ی خام تیز",
            descriptionFa = "سنگ تیز و جرقه‌زن برای ساخت سر ابزارهای سنگی، نیزه و تعمیر تجهیزات در کارگاه.",
            category = ItemCategory.RESOURCE,
        ),
        GameItemDef(
            id = "branch",
            titleFa = "شاخه",
            subtitleFa = "دسته‌ی چوبی مقاوم",
            descriptionFa = "شاخه‌های خشک جنگل؛ پایه‌ی دسته‌ی تبر، کلنگ، بیل، چماق و ریسمان اضطراری.",
            category = ItemCategory.RESOURCE,
        ),
        GameItemDef(
            id = "fiber",
            titleFa = "الیاف گیاهی",
            subtitleFa = "رشته‌ی طبیعی بوته‌ها",
            descriptionFa = "الیاف جداشده از سرخس‌ها و شاخه‌ها که با بافتن آن می‌توان ریسمان محکم ساخت.",
            category = ItemCategory.RESOURCE,
        ),
        GameItemDef(
            id = "rope",
            titleFa = "ریسمان",
            subtitleFa = "بست ابزار و سازه",
            descriptionFa = "طناب محکم بافته از الیاف گیاهی برای بستن تیغه‌ی سنگ به دسته‌ی چوبی.",
            category = ItemCategory.RESOURCE,
        ),
        GameItemDef(
            id = "wood",
            titleFa = "کنده چوب",
            subtitleFa = "چوب تنه‌ی درخت",
            descriptionFa = "کنده‌ی بریده‌شده از درختان جنگل؛ مورد نیاز برای تعمیر کارگاه و برش تخته چوب.",
            category = ItemCategory.RESOURCE,
        ),
        GameItemDef(
            id = "plank",
            titleFa = "تخته چوب",
            subtitleFa = "چوب فرآوری‌شده در کارگاه",
            descriptionFa = "تخته‌های هموار اره‌شده در کارگاه برای ساخت سازه‌ها و تجهیزات پیشرفته‌تر.",
            category = ItemCategory.RESOURCE,
        ),
        GameItemDef(
            id = "bark",
            titleFa = "پوست درخت",
            subtitleFa = "ماده‌ی جانبی درختان",
            descriptionFa = "پوست درختان جنگلی؛ در مراحل بعد برای دباغی چرم و سوخت استفاده می‌شود.",
            category = ItemCategory.RESOURCE,
        ),
        GameItemDef(
            id = "stone",
            titleFa = "سنگ معدن",
            subtitleFa = "استخراج با کلنگ سنگی",
            descriptionFa = "قطعه‌سنگ سخت استخراج‌شده از صخره‌ها؛ ماده‌ی اصلی کوره‌ها و پایگاه سنگی.",
            category = ItemCategory.RESOURCE,
        ),
        GameItemDef(
            id = "clay",
            titleFa = "خاک رس",
            subtitleFa = "حفاری با بیل سنگی",
            descriptionFa = "خاک رس مرطوب استخراج‌شده با بیل سنگی برای ساخت آجر و ظرف سفالی در آینده.",
            category = ItemCategory.RESOURCE,
        ),
        // Step 2-2 Hunting, Trap & Carcass Loot
        GameItemDef(
            id = "rope_trap",
            titleFa = "تله ریسمانی",
            subtitleFa = "شکار زنده خرگوش و قرقاول",
            descriptionFa = "تله‌ی حلقه‌ای ساخته‌شده از شاخه و ریسمان. آن را روی زمین بگذارید تا خرگوش‌ها و قرقاول‌های فراری را زنده گرفتار کند.",
            category = ItemCategory.RESOURCE,
        ),
        GameItemDef(
            id = "meat_raw",
            titleFa = "گوشت خام",
            subtitleFa = "برداشت از لاشه شکار",
            descriptionFa = "گوشت تازه‌ی حیوانات جنگل که با داس سنگی از لاشه جدا شده؛ منبع غذایی ارزشمند برای پخت‌وپز.",
            category = ItemCategory.RESOURCE,
        ),
        GameItemDef(
            id = "hide",
            titleFa = "پوست",
            subtitleFa = "برداشت با داس سنگی",
            descriptionFa = "پوست حیوانات شکارشده؛ در مراحل بعد برای دباغی چرم و ساخت زره‌های مقاوم به کار می‌رود.",
            category = ItemCategory.RESOURCE,
        ),
        GameItemDef(
            id = "fat",
            titleFa = "پیه",
            subtitleFa = "سوخت و فرآوری کارگاهی",
            descriptionFa = "چربی طبیعی شکار؛ پایه‌ی تولید روغن چراغ کمری و مشعل در فصل‌های بعدی.",
            category = ItemCategory.RESOURCE,
        ),
        GameItemDef(
            id = "bone",
            titleFa = "استخوان",
            subtitleFa = "ماده‌ی مقاوم شکار",
            descriptionFa = "استخوان محکم حیوانات بزرگ مثل گراز و گوزن برای تقویت نیزه‌ها و ابزارهای بعدی.",
            category = ItemCategory.RESOURCE,
        ),
        GameItemDef(
            id = "sinew",
            titleFa = "رگ‌وپی",
            subtitleFa = "الیاف کشسان طبیعی",
            descriptionFa = "رشته‌های بسیار محکم به دست‌آمده از لاشه‌ی شکار برای بافتن ریسمان‌های مقاوم و کمان.",
            category = ItemCategory.RESOURCE,
        ),
        GameItemDef(
            id = "feather",
            titleFa = "پر",
            subtitleFa = "پر سبک قرقاول",
            descriptionFa = "پرهای ظریف قرقاول جنگل؛ برای ساخت تیر و تجهیزات سبک شکار استفاده می‌شود.",
            category = ItemCategory.RESOURCE,
        ),
    )

    private val itemsById = items.associateBy { it.id }

    fun getItem(id: String): GameItemDef? = itemsById[id]

    fun titleOf(id: String): String = itemsById[id]?.titleFa ?: id

    val recipes: List<CraftingRecipeDef> = listOf(
        CraftingRecipeDef(
            recipeId = "craft_rope_fiber",
            outputItemId = "rope",
            outputQty = 1L,
            ingredients = mapOf("fiber" to 3L),
            station = CraftingStation.HAND,
            xpReward = 8L,
        ),
        CraftingRecipeDef(
            recipeId = "craft_rope_branch",
            outputItemId = "rope",
            outputQty = 1L,
            ingredients = mapOf("branch" to 2L),
            station = CraftingStation.HAND,
            xpReward = 8L,
        ),
        CraftingRecipeDef(
            recipeId = "craft_rope_trap",
            outputItemId = "rope_trap",
            outputQty = 1L,
            ingredients = mapOf("branch" to 4L, "rope" to 3L),
            station = CraftingStation.HAND,
            xpReward = 20L,
        ),
        CraftingRecipeDef(
            recipeId = "craft_stone_axe",
            outputItemId = "stone_axe",
            outputQty = 1L,
            ingredients = mapOf("branch" to 2L, "flint" to 2L, "rope" to 1L),
            station = CraftingStation.HAND,
            xpReward = 22L,
        ),
        CraftingRecipeDef(
            recipeId = "craft_stone_pickaxe",
            outputItemId = "stone_pickaxe",
            outputQty = 1L,
            ingredients = mapOf("branch" to 2L, "flint" to 3L, "rope" to 1L),
            station = CraftingStation.HAND,
            xpReward = 24L,
        ),
        CraftingRecipeDef(
            recipeId = "craft_stone_shovel",
            outputItemId = "stone_shovel",
            outputQty = 1L,
            ingredients = mapOf("branch" to 2L, "flint" to 1L, "rope" to 1L),
            station = CraftingStation.HAND,
            xpReward = 18L,
        ),
        CraftingRecipeDef(
            recipeId = "craft_stone_sickle",
            outputItemId = "stone_sickle",
            outputQty = 1L,
            ingredients = mapOf("branch" to 1L, "flint" to 1L, "rope" to 1L),
            station = CraftingStation.HAND,
            xpReward = 18L,
        ),
        CraftingRecipeDef(
            recipeId = "craft_wooden_club",
            outputItemId = "wooden_club",
            outputQty = 1L,
            ingredients = mapOf("branch" to 2L, "rope" to 1L),
            station = CraftingStation.HAND,
            xpReward = 16L,
        ),
        CraftingRecipeDef(
            recipeId = "craft_plank",
            outputItemId = "plank",
            outputQty = 3L,
            ingredients = mapOf("wood" to 1L),
            station = CraftingStation.WORKSHOP,
            xpReward = 12L,
        ),
        CraftingRecipeDef(
            recipeId = "craft_rope_sinew",
            outputItemId = "rope",
            outputQty = 2L,
            ingredients = mapOf("sinew" to 1L),
            station = CraftingStation.WORKSHOP,
            xpReward = 12L,
        ),
        CraftingRecipeDef(
            recipeId = "craft_stone_spear",
            outputItemId = "stone_spear",
            outputQty = 1L,
            ingredients = mapOf("branch" to 2L, "flint" to 2L, "rope" to 1L),
            station = CraftingStation.WORKSHOP,
            xpReward = 28L,
        ),
    )
}
