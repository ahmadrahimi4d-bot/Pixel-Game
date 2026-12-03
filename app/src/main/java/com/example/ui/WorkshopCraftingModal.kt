package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.InventoryEntryDoc
import com.example.data.PlayerProfileDoc
import com.example.game.CraftingRecipeDef
import com.example.game.CraftingStation
import com.example.game.GameItemCatalog
import com.example.game.ItemCategory
import com.example.ui.components.GameBuildMenuWindowFrame
import com.example.ui.components.GameDarkBronzeSlotTile
import com.example.ui.components.GamePaintedInsetPlate
import com.example.ui.components.GamePaintedTabPlate
import com.example.ui.components.GameTexturedButton
import com.example.ui.components.ItemArtIcon
import com.example.ui.components.TexturedButtonStyle
import com.example.ui.theme.CopperBright
import com.example.ui.theme.CyanEnergy
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.ObsidianForest
import com.example.ui.theme.OilGold
import com.example.ui.theme.TextSecondary

private enum class BuildCategoryTab(
    val titleFa: String,
    val iconId: String,
) {
    ALL("همه", "TAB_ALL"),
    TOOLS("ابزارها", "stone_axe"),
    WEAPONS("سلاح و تله", "stone_spear"),
    RESOURCES("منابع", "TAB_RESOURCES"),
    REPAIR("تعمیر", "TAB_REPAIR"),
}

private sealed interface BuildMenuEntry {
    val key: String
    val iconId: String
    val qtyBadge: Long

    data object WorkshopRepair : BuildMenuEntry {
        override val key: String = "REPAIR_WORKSHOP"
        override val iconId: String = "WORKSHOP_TOOLS"
        override val qtyBadge: Long = 1L
    }

    data class Recipe(val recipe: CraftingRecipeDef) : BuildMenuEntry {
        override val key: String = recipe.recipeId
        override val iconId: String = recipe.outputItemId
        override val qtyBadge: Long = recipe.outputQty
    }

    data class ToolRepair(val entry: InventoryEntryDoc) : BuildMenuEntry {
        override val key: String = "REPAIR_${entry.itemId}"
        override val iconId: String = entry.itemId
        override val qtyBadge: Long = 1L
    }
}

/**
 * Polished Westland Survival / HUD_Build_Menu Build & Workshop Crafting Console:
 * - Clean circular emblem, sculpted title plaque, diamond close socket
 * - Left cavity: Crisp 3-slice category sidebar + 3-column dark-bronze grid w/ ready dots + gold scroll track
 * - Right cavity: Radial-glow item showcase, crisp title & meta, sleek inset resource rows, and 48dp Build/Repair CTA
 */
@Composable
fun WorkshopCraftingModal(
    profile: PlayerProfileDoc,
    inventory: List<InventoryEntryDoc>,
    handCraftOnly: Boolean,
    onCraftRecipe: (CraftingRecipeDef) -> Unit,
    onRepairWorkshop: () -> Unit,
    onRepairTool: (String) -> Unit,
    onClose: () -> Unit,
) {
    val invQtyMap = remember(inventory) {
        inventory.associate { it.itemId to it.quantity }
    }

    val repairableItems = remember(inventory) {
        inventory.filter { entry ->
            val def = GameItemCatalog.getItem(entry.itemId)
            entry.quantity > 0L && def != null && def.hasDurability && entry.durability < def.maxDurability
        }
    }

    var activeCategory by remember(handCraftOnly) {
        mutableStateOf(
            if (!profile.workshopRepaired && !handCraftOnly) BuildCategoryTab.REPAIR
            else BuildCategoryTab.ALL
        )
    }

    val visibleEntries = remember(profile.workshopRepaired, handCraftOnly, activeCategory, repairableItems) {
        val allRecipes = if (handCraftOnly) {
            GameItemCatalog.recipes.filter { it.station == CraftingStation.HAND }
        } else {
            GameItemCatalog.recipes
        }

        val list = mutableListOf<BuildMenuEntry>()
        when (activeCategory) {
            BuildCategoryTab.ALL -> {
                if (!profile.workshopRepaired && !handCraftOnly) {
                    list.add(BuildMenuEntry.WorkshopRepair)
                }
                allRecipes.forEach { list.add(BuildMenuEntry.Recipe(it)) }
                if (profile.workshopRepaired && !handCraftOnly) {
                    repairableItems.forEach { list.add(BuildMenuEntry.ToolRepair(it)) }
                }
            }
            BuildCategoryTab.TOOLS -> {
                allRecipes.filter {
                    GameItemCatalog.getItem(it.outputItemId)?.category == ItemCategory.TOOL
                }.forEach { list.add(BuildMenuEntry.Recipe(it)) }
            }
            BuildCategoryTab.WEAPONS -> {
                allRecipes.filter { r ->
                    val cat = GameItemCatalog.getItem(r.outputItemId)?.category
                    cat == ItemCategory.WEAPON || r.outputItemId == "rope_trap"
                }.forEach { list.add(BuildMenuEntry.Recipe(it)) }
            }
            BuildCategoryTab.RESOURCES -> {
                allRecipes.filter { r ->
                    val cat = GameItemCatalog.getItem(r.outputItemId)?.category
                    cat == ItemCategory.RESOURCE && r.outputItemId != "rope_trap"
                }.forEach { list.add(BuildMenuEntry.Recipe(it)) }
            }
            BuildCategoryTab.REPAIR -> {
                if (!profile.workshopRepaired) {
                    list.add(BuildMenuEntry.WorkshopRepair)
                }
                if (profile.workshopRepaired) {
                    repairableItems.forEach { list.add(BuildMenuEntry.ToolRepair(it)) }
                }
            }
        }
        list
    }

    var selectedEntryKey by remember(profile.workshopRepaired, handCraftOnly) {
        mutableStateOf(
            if (!profile.workshopRepaired && !handCraftOnly) BuildMenuEntry.WorkshopRepair.key
            else GameItemCatalog.recipes.firstOrNull()?.recipeId
        )
    }
    val selectedEntry = remember(visibleEntries, selectedEntryKey) {
        visibleEntries.firstOrNull { it.key == selectedEntryKey } ?: visibleEntries.firstOrNull()
    }

    val gridState = rememberLazyGridState()
    val scrollFraction by remember(visibleEntries) {
        derivedStateOf {
            val totalRows = ((visibleEntries.size + 2) / 3).coerceAtLeast(1)
            if (totalRows <= 3) 0f
            else {
                val firstRow = gridState.firstVisibleItemIndex / 3
                (firstRow.toFloat() / (totalRows - 3).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            }
        }
    }

    fun isEntryReady(entry: BuildMenuEntry): Boolean = when (entry) {
        is BuildMenuEntry.WorkshopRepair ->
            !profile.workshopRepaired && GameItemCatalog.workshopRepairCost.all { (id, req) -> (invQtyMap[id] ?: 0L) >= req }
        is BuildMenuEntry.Recipe -> {
            val unlocked = entry.recipe.station == CraftingStation.HAND || profile.workshopRepaired
            unlocked && entry.recipe.ingredients.all { (id, req) -> (invQtyMap[id] ?: 0L) >= req }
        }
        is BuildMenuEntry.ToolRepair ->
            profile.workshopRepaired && GameItemCatalog.stoneToolRepairCost.all { (id, req) -> (invQtyMap[id] ?: 0L) >= req }
    }

    fun isEntryLocked(entry: BuildMenuEntry): Boolean = when (entry) {
        is BuildMenuEntry.Recipe -> entry.recipe.station == CraftingStation.WORKSHOP && !profile.workshopRepaired
        is BuildMenuEntry.ToolRepair -> !profile.workshopRepaired
        is BuildMenuEntry.WorkshopRepair -> false
    }

    GameBuildMenuWindowFrame(
        titleFa = if (handCraftOnly) "ساخت دستی" else "ساخت‌وساز و کارگاه",
        onClose = onClose,
        modifier = Modifier
            .fillMaxHeight(0.95f)
            .fillMaxWidth(0.96f)
            .testTag("workshop_crafting_modal"),
        badgeContent = {
            ItemArtIcon(
                itemId = "WORKSHOP_TOOLS",
                contentDescription = "کارگاه ساخت‌وساز",
                modifier = Modifier.fillMaxSize(0.56f),
            )
        },
        leftMainContent = {
            // Vertical Category Sidebar + 3-Col Grid + Gold Scroll Track
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // 1. Vertical Category Sidebar (3-slice sculpted tabs)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        modifier = Modifier
                            .weight(0.32f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        BuildCategoryTab.entries.forEach { tab ->
                            val selected = activeCategory == tab
                            GamePaintedTabPlate(
                                selected = selected,
                                accentAmber = true,
                                onClick = {
                                    activeCategory = tab
                                    selectedEntryKey = null
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .testTag("build_tab_${tab.name}"),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.Start),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ItemArtIcon(
                                        itemId = tab.iconId,
                                        contentDescription = tab.titleFa,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = tab.titleFa,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.2.sp),
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = if (selected) IvoryCream else TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. 3-Column Dark Bronze Grid + Painted Scrollbar Track
                Row(
                    modifier = Modifier
                        .weight(0.68f)
                        .fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (visibleEntries.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = if (activeCategory == BuildCategoryTab.REPAIR && profile.workshopRepaired) {
                                        "همه‌ی ابزارها سالم هستند"
                                    } else {
                                        "موردی در این بخش نیست"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.5.sp),
                                    color = TextSecondary,
                                )
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            state = gridState,
                            contentPadding = PaddingValues(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            items(visibleEntries, key = { it.key }) { item ->
                                val isSelected = selectedEntry?.key == item.key
                                val locked = isEntryLocked(item)
                                val ready = isEntryReady(item)

                                GameDarkBronzeSlotTile(
                                    selected = isSelected,
                                    equipped = ready && !isSelected,
                                    dimmed = locked || (!ready && !isSelected),
                                    onClick = { selectedEntryKey = item.key },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .testTag("build_tile_${item.key}"),
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        ItemArtIcon(
                                            itemId = item.iconId,
                                            contentDescription = item.key,
                                            modifier = Modifier
                                                .fillMaxSize(0.74f)
                                                .align(Alignment.Center),
                                        )
                                        if (ready && !locked) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .align(Alignment.TopEnd)
                                                    .drawBehind {
                                                        drawCircle(
                                                            color = EmeraldGlow.copy(alpha = 0.40f),
                                                            radius = size.minDimension * 0.72f,
                                                        )
                                                        drawCircle(
                                                            color = EmeraldGlow,
                                                            radius = size.minDimension * 0.42f,
                                                        )
                                                    },
                                            )
                                        }
                                        if (locked) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ui_icon_lock),
                                                contentDescription = "نیاز به تعمیر کارگاه",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .align(Alignment.TopStart),
                                            )
                                        }
                                        if (item.qtyBadge > 1L) {
                                            Text(
                                                text = "×${item.qtyBadge}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 8.2.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    shadow = Shadow(ObsidianForest, Offset(0f, 1f), 2f),
                                                ),
                                                color = IvoryCream,
                                                modifier = Modifier.align(Alignment.BottomEnd),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Slim Gold Vertical Scrollbar Track
                    val hasScroll = ((visibleEntries.size + 2) / 3) > 3
                    Box(
                        modifier = Modifier
                            .width(7.dp)
                            .fillMaxHeight()
                            .padding(vertical = 4.dp)
                            .drawBehind {
                                drawRoundRect(
                                    color = Color(0xFF0E1418).copy(alpha = 0.85f),
                                    cornerRadius = CornerRadius(4f, 4f),
                                )
                                val thumbH = if (hasScroll) (size.height * 0.38f) else size.height
                                val maxY = (size.height - thumbH).coerceAtLeast(0f)
                                val thumbY = maxY * scrollFraction
                                drawRoundRect(
                                    brush = Brush.verticalGradient(listOf(OilGold, CopperBright)),
                                    topLeft = Offset(1f, thumbY),
                                    size = Size(size.width - 2f, thumbH),
                                    cornerRadius = CornerRadius(4f, 4f),
                                )
                            },
                    )
                }
            }
        },
        rightDetailContent = {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                val entry = selectedEntry
                if (entry == null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "یک مورد را انتخاب کنید",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                    }
                } else {
                    DetailInspectorColumn(
                        entry = entry,
                        profile = profile,
                        invQtyMap = invQtyMap,
                        onCraftRecipe = onCraftRecipe,
                        onRepairWorkshop = onRepairWorkshop,
                        onRepairTool = onRepairTool,
                    )
                }
            }
        },
    )
}

@Composable
private fun DetailInspectorColumn(
    entry: BuildMenuEntry,
    profile: PlayerProfileDoc,
    invQtyMap: Map<String, Long>,
    onCraftRecipe: (CraftingRecipeDef) -> Unit,
    onRepairWorkshop: () -> Unit,
    onRepairTool: (String) -> Unit,
) {
    val title: String
    val metaLine: String
    val description: String
    val costs: Map<String, Long>
    val ctaText: String
    val ctaEnabled: Boolean
    val ctaStyle: TexturedButtonStyle
    val ctaTag: String
    val onCtaClick: () -> Unit

    when (entry) {
        is BuildMenuEntry.WorkshopRepair -> {
            val canRepair = GameItemCatalog.workshopRepairCost.all { (id, req) -> (invQtyMap[id] ?: 0L) >= req }
            title = "تعمیر کارگاه باستانی"
            metaLine = "آزادسازی تخته و نیزه • +۳۵ XP"
            description = "با تعمیر میز کار، ساخت تخته چوب، نیزه سنگی و تعمیر ابزارها باز می‌شود."
            costs = GameItemCatalog.workshopRepairCost
            ctaText = if (canRepair) "تعمیر کارگاه" else "مواد ناقص"
            ctaEnabled = canRepair
            ctaStyle = TexturedButtonStyle.EMERALD
            ctaTag = "workshop_repair_button"
            onCtaClick = onRepairWorkshop
        }
        is BuildMenuEntry.Recipe -> {
            val recipe = entry.recipe
            val def = GameItemCatalog.getItem(recipe.outputItemId)
            val stationUnlocked = recipe.station == CraftingStation.HAND || profile.workshopRepaired
            val hasMaterials = recipe.ingredients.all { (id, req) -> (invQtyMap[id] ?: 0L) >= req }
            title = buildString {
                append(def?.titleFa ?: recipe.outputItemId)
                if (recipe.outputQty > 1L) append(" ×${recipe.outputQty}")
            }
            metaLine = buildString {
                append(recipe.station.titleFa)
                append(" • +${recipe.xpReward} XP")
                if (def?.hasDurability == true) append(" • دوام ${def.maxDurability}")
            }
            description = def?.descriptionFa ?: ""
            costs = recipe.ingredients
            ctaText = when {
                !stationUnlocked -> "نیاز به کارگاه"
                hasMaterials -> "ساخت"
                else -> "مواد ناقص"
            }
            ctaEnabled = stationUnlocked && hasMaterials
            ctaStyle = TexturedButtonStyle.COPPER
            ctaTag = "workshop_craft_button"
            onCtaClick = { onCraftRecipe(recipe) }
        }
        is BuildMenuEntry.ToolRepair -> {
            val invEntry = entry.entry
            val def = GameItemCatalog.getItem(invEntry.itemId)
            val hasMaterials = GameItemCatalog.stoneToolRepairCost.all { (id, req) -> (invQtyMap[id] ?: 0L) >= req }
            title = "تعمیر ${def?.titleFa ?: invEntry.itemId}"
            metaLine = "دوام: ${invEntry.durability} از ${def?.maxDurability ?: 60L}"
            description = "بازیابی کامل استحکام ابزار یا سلاح با یک سنگ چخماق."
            costs = GameItemCatalog.stoneToolRepairCost
            ctaText = if (hasMaterials) "تعمیر" else "کمبود چخماق"
            ctaEnabled = hasMaterials
            ctaStyle = TexturedButtonStyle.EMERALD
            ctaTag = "repair_tool_${invEntry.itemId}"
            onCtaClick = { onRepairTool(invEntry.itemId) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            // Uncluttered Showcase Icon over Soft Radial Glow (no heavy outer box)
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    OilGold.copy(alpha = 0.28f),
                                    CyanEnergy.copy(alpha = 0.08f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                radius = size.minDimension * 0.52f,
                            )
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                ItemArtIcon(
                    itemId = entry.iconId,
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(0.84f),
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 11.5.sp,
                    shadow = Shadow(ObsidianForest, Offset(0f, 1.5f), 2f),
                ),
                fontWeight = FontWeight.ExtraBold,
                color = CopperBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )

            Text(
                text = metaLine,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.4.sp),
                color = CyanEnergy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 8.4.sp,
                    lineHeight = 11.5.sp,
                ),
                color = IvoryCream.copy(alpha = 0.88f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = "مواد لازم:",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.6.sp),
                fontWeight = FontWeight.Bold,
                color = OilGold,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
            )

            costs.forEach { (reqId, reqQty) ->
                val owned = invQtyMap[reqId] ?: 0L
                val ok = owned >= reqQty
                GamePaintedInsetPlate(
                    dimmed = !ok,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ItemArtIcon(
                                itemId = reqId,
                                contentDescription = GameItemCatalog.titleOf(reqId),
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = GameItemCatalog.titleOf(reqId),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                color = IvoryCream,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "$owned / $reqQty",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = if (ok) EmeraldGlow else HealthCrimson,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Bottom Build / Repair CTA
        GameTexturedButton(
            onClick = onCtaClick,
            style = ctaStyle,
            enabled = ctaEnabled,
            modifier = Modifier
                .height(48.dp)
                .testTag(ctaTag),
        ) {
            Text(
                text = ctaText,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.5.sp),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}
