package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.InventoryEntryDoc
import com.example.data.PlayerProfileDoc
import com.example.game.CraftingRecipeDef
import com.example.game.CraftingStation
import com.example.game.GameItemCatalog
import com.example.game.ItemCategory
import com.example.ui.components.GameImageMedallion
import com.example.ui.components.GameImageRowPlate
import com.example.ui.components.GameInventorySlotTile
import com.example.ui.components.GamePaintedTabPlate
import com.example.ui.components.GamePaintedTrackBar
import com.example.ui.components.GameTexturedButton
import com.example.ui.components.GameWorkshopWindowFrame
import com.example.ui.components.ItemArtIcon
import com.example.ui.components.TexturedButtonStyle
import com.example.ui.theme.CopperBright
import com.example.ui.theme.CyanEnergy
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.OilGold
import com.example.ui.theme.TextSecondary

private enum class WorkshopTab(val titleFa: String) {
    ALL("همه"),
    TOOLS("ابزارها"),
    MATERIALS_WEAPONS("فرآوری و سلاح"),
    REPAIR("تعمیر ابزار"),
}

/**
 * Step 2-1 Workshop & Hand-Crafting Console backed 100% by painted RPG assets:
 * - Frame: Carved Mossy Stone & Copper Workbench (`ui_panel_workshop`)
 * - Tabs & Requirement Plates: Sculpted Stone/Copper Plaques (`ui_panel_prologue_subtitle`, `ui_panel_row`)
 * - Icon Sockets: Sculpted Bronze Tiles (`ui_inventory_slot`)
 * - Buttons: Compact 48dp Textured Emerald/Copper Plaques (`GameTexturedButton`)
 */
@Composable
fun WorkshopCraftingModal(
    profile: PlayerProfileDoc,
    inventory: List<InventoryEntryDoc>,
    handCraftOnly: Boolean,
    feedbackMessage: String?,
    onCraftRecipe: (CraftingRecipeDef) -> Unit,
    onRepairWorkshop: () -> Unit,
    onRepairTool: (String) -> Unit,
    onClose: () -> Unit,
) {
    val invQtyMap = remember(inventory) {
        inventory.associate { it.itemId to it.quantity }
    }
    var viewHandCraftMode by remember(handCraftOnly) { mutableStateOf(handCraftOnly) }
    var activeTab by remember { mutableStateOf(WorkshopTab.ALL) }

    val availableRecipes = remember(profile.workshopRepaired, viewHandCraftMode, activeTab) {
        val stationAllowed = if (profile.workshopRepaired && !viewHandCraftMode) {
            GameItemCatalog.recipes
        } else {
            GameItemCatalog.recipes.filter { it.station == CraftingStation.HAND }
        }
        when (activeTab) {
            WorkshopTab.ALL -> stationAllowed
            WorkshopTab.TOOLS -> stationAllowed.filter {
                GameItemCatalog.getItem(it.outputItemId)?.category == ItemCategory.TOOL
            }
            WorkshopTab.MATERIALS_WEAPONS -> stationAllowed.filter {
                val cat = GameItemCatalog.getItem(it.outputItemId)?.category
                cat == ItemCategory.RESOURCE || cat == ItemCategory.WEAPON
            }
            WorkshopTab.REPAIR -> emptyList()
        }
    }

    var selectedRecipeId by remember { mutableStateOf(availableRecipes.firstOrNull()?.recipeId) }
    val selectedRecipe = remember(availableRecipes, selectedRecipeId) {
        availableRecipes.firstOrNull { it.recipeId == selectedRecipeId } ?: availableRecipes.firstOrNull()
    }

    val repairableItems = remember(inventory) {
        inventory.filter { entry ->
            val def = GameItemCatalog.getItem(entry.itemId)
            entry.quantity > 0L && def != null && def.hasDurability && entry.durability < def.maxDurability
        }
    }

    GameWorkshopWindowFrame(
        modifier = Modifier
            .fillMaxHeight(0.92f)
            .widthIn(max = 820.dp)
            .testTag("workshop_crafting_modal"),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            // Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ItemArtIcon(
                        itemId = "WORKSHOP_TOOLS",
                        contentDescription = "ابزار کارگاه",
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = when {
                            !profile.workshopRepaired && !viewHandCraftMode -> "کارگاه ویران باستانی"
                            viewHandCraftMode -> "ساخت دستی ابزارها"
                            else -> "کارگاه ساخت‌وساز پیکسل"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                        color = CopperBright,
                        maxLines = 1,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (feedbackMessage != null) {
                        Text(
                            text = feedbackMessage,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = EmeraldGlow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (!profile.workshopRepaired) {
                        GamePaintedTabPlate(
                            selected = true,
                            onClick = { viewHandCraftMode = !viewHandCraftMode },
                            modifier = Modifier
                                .width(116.dp)
                                .height(30.dp),
                        ) {
                            Text(
                                text = if (viewHandCraftMode) "تعمیر کارگاه" else "ساخت دستی",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = CyanEnergy,
                                maxLines = 1,
                            )
                        }
                    }

                    GameImageMedallion(
                        drawableRes = R.drawable.ui_hud_medallion_close,
                        contentDescription = "بستن کارگاه",
                        size = 38.dp,
                        onTap = onClose,
                        modifier = Modifier.testTag("workshop_close_button"),
                    )
                }
            }

            if (!profile.workshopRepaired && !viewHandCraftMode) {
                // RUINED WORKSHOP REPAIR VIEW
                val repairCost = GameItemCatalog.workshopRepairCost
                val canRepairWorkshop = repairCost.all { (id, req) -> (invQtyMap[id] ?: 0L) >= req }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GameInventorySlotTile(
                                selected = true,
                                modifier = Modifier.size(44.dp),
                            ) {
                                ItemArtIcon(
                                    itemId = "WORKSHOP_TOOLS",
                                    contentDescription = "میز کار باستانی",
                                    modifier = Modifier.fillMaxSize(0.76f),
                                )
                            }
                            Text(
                                text = "راه‌اندازی میز کار باستانی",
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                                color = CyanEnergy,
                            )
                        }
                        Text(
                            text = "این کارگاه قدیمی بر اثر فرود آسیب دیده است. با تعمیر آن می‌توانید تخته چوب و نیزه سنگی بسازید و ابزارهای آسیب‌دیده را تعمیر کنید.",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp, lineHeight = 16.sp),
                            color = IvoryCream.copy(alpha = 0.92f),
                        )
                        Text(
                            text = "نکته: ریسمان و ابزارهای اولیه از دکمه‌ی «ساخت دستی» در دسترس‌اند.",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = OilGold,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "مواد لازم برای تعمیر کارگاه:",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.5.sp),
                                color = CopperBright,
                            )
                            repairCost.forEach { (itemId, reqQty) ->
                                val owned = invQtyMap[itemId] ?: 0L
                                val ok = owned >= reqQty
                                GamePaintedTabPlate(
                                    selected = ok,
                                    onClick = {},
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(29.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            ItemArtIcon(
                                                itemId = itemId,
                                                contentDescription = GameItemCatalog.titleOf(itemId),
                                                modifier = Modifier.size(17.dp),
                                            )
                                            Text(
                                                text = GameItemCatalog.titleOf(itemId),
                                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                                color = IvoryCream,
                                            )
                                        }
                                        Text(
                                            text = "$owned از $reqQty",
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = if (ok) EmeraldGlow else HealthCrimson,
                                        )
                                    }
                                }
                            }
                        }

                        GameTexturedButton(
                            onClick = onRepairWorkshop,
                            style = TexturedButtonStyle.EMERALD,
                            enabled = canRepairWorkshop,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("workshop_repair_button"),
                        ) {
                            Text(
                                text = if (canRepairWorkshop) "تعمیر (+۳۵ XP)" else "مواد ناقص است",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.5.sp),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            } else {
                // CRAFTING + REPAIR CONSOLE
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    val tabs = if (profile.workshopRepaired && !viewHandCraftMode) {
                        WorkshopTab.entries
                    } else {
                        listOf(WorkshopTab.ALL, WorkshopTab.TOOLS, WorkshopTab.MATERIALS_WEAPONS)
                    }
                    tabs.forEach { tab ->
                        val selected = activeTab == tab
                        GamePaintedTabPlate(
                            selected = selected,
                            onClick = { activeTab = tab },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            Text(
                                text = tab.titleFa,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) IvoryCream else TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }

                if (activeTab == WorkshopTab.REPAIR) {
                    val flintOwned = invQtyMap["flint"] ?: 0L
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "تعمیر ابزارها و سلاح‌های آسیب‌دیده (هزینه: ۱ چخماق)",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                color = CopperBright,
                            )
                            Text(
                                text = "چخماق موجود: $flintOwned",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                color = CyanEnergy,
                            )
                        }

                        if (repairableItems.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "همه‌ی ابزارها و سلاح‌های شما در سلامت کامل (۶۰ از ۶۰) هستند.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                items(repairableItems, key = { it.itemId }) { entry ->
                                    val def = GameItemCatalog.getItem(entry.itemId) ?: return@items
                                    val durCol = durabilityColor(entry.durability, def.maxDurability)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        GameImageRowPlate(
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    ItemArtIcon(
                                                        itemId = entry.itemId,
                                                        contentDescription = def.titleFa,
                                                        modifier = Modifier.size(22.dp),
                                                    )
                                                    Text(
                                                        text = def.titleFa,
                                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.5.sp),
                                                        color = IvoryCream,
                                                    )
                                                }
                                                Column(
                                                    horizontalAlignment = Alignment.End,
                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                ) {
                                                    Text(
                                                        text = "${entry.durability} از ${def.maxDurability}",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                        color = durCol,
                                                    )
                                                    GamePaintedTrackBar(
                                                        fraction = entry.durability.toFloat() / def.maxDurability,
                                                        fillColor = durCol,
                                                        modifier = Modifier
                                                            .width(72.dp)
                                                            .height(5.dp),
                                                    )
                                                }
                                            }
                                        }
                                        GameTexturedButton(
                                            onClick = { onRepairTool(entry.itemId) },
                                            style = TexturedButtonStyle.EMERALD,
                                            enabled = flintOwned >= 1L,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("repair_tool_${entry.itemId}"),
                                        ) {
                                            Text(
                                                text = if (flintOwned >= 1L) "تعمیر" else "کمبود",
                                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.5.sp),
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // 2-Column Recipe List (Sculpted Row Plates) + Selected Recipe Details & Compact Craft Button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .weight(0.47f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            items(availableRecipes, key = { it.recipeId }) { recipe ->
                                val outDef = GameItemCatalog.getItem(recipe.outputItemId)
                                val canCraft = recipe.ingredients.all { (id, req) -> (invQtyMap[id] ?: 0L) >= req }
                                val isChosen = selectedRecipe?.recipeId == recipe.recipeId
                                GameImageRowPlate(
                                    dimmed = !canCraft && !isChosen,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedRecipeId = recipe.recipeId }
                                        .testTag("recipe_row_${recipe.recipeId}"),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            ItemArtIcon(
                                                itemId = recipe.outputItemId,
                                                contentDescription = outDef?.titleFa,
                                                modifier = Modifier.size(22.dp),
                                            )
                                            Column {
                                                Text(
                                                    text = "${outDef?.titleFa ?: recipe.outputItemId} ×${recipe.outputQty}",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.5.sp),
                                                    fontWeight = if (isChosen) FontWeight.ExtraBold else FontWeight.Bold,
                                                    color = if (isChosen) CyanEnergy else IvoryCream,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = recipe.ingredients.entries.joinToString(" • ") { (id, q) ->
                                                        "${GameItemCatalog.titleOf(id)} ×$q"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                                    color = TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (canCraft) "آماده" else "",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldGlow,
                                        )
                                    }
                                }
                            }
                        }

                        // Selected Recipe Details + Compact 48dp Craft Button
                        Column(
                            modifier = Modifier
                                .weight(0.53f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            selectedRecipe?.let { recipe ->
                                val outDef = GameItemCatalog.getItem(recipe.outputItemId)
                                val canCraft = recipe.ingredients.all { (id, req) -> (invQtyMap[id] ?: 0L) >= req }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        GameInventorySlotTile(
                                            selected = true,
                                            modifier = Modifier.size(44.dp),
                                        ) {
                                            ItemArtIcon(
                                                itemId = recipe.outputItemId,
                                                contentDescription = outDef?.titleFa,
                                                modifier = Modifier.fillMaxSize(0.74f),
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = "${outDef?.titleFa ?: recipe.outputItemId} ×${recipe.outputQty}",
                                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                                                color = CopperBright,
                                            )
                                            Text(
                                                text = "${recipe.station.titleFa} • +${recipe.xpReward} XP" +
                                                    if (outDef?.hasDurability == true) " • دوام ${outDef.maxDurability}" else "",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                color = CyanEnergy,
                                            )
                                        }
                                    }

                                    Text(
                                        text = outDef?.descriptionFa ?: "",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.5.sp, lineHeight = 14.sp),
                                        color = IvoryCream.copy(alpha = 0.88f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        recipe.ingredients.forEach { (reqId, reqQty) ->
                                            val owned = invQtyMap[reqId] ?: 0L
                                            val ok = owned >= reqQty
                                            GamePaintedTabPlate(
                                                selected = ok,
                                                onClick = {},
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(28.dp),
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    ItemArtIcon(
                                                        itemId = reqId,
                                                        contentDescription = GameItemCatalog.titleOf(reqId),
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                    Text(
                                                        text = "${GameItemCatalog.titleOf(reqId)}: $owned از $reqQty",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (ok) EmeraldGlow else HealthCrimson,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                GameTexturedButton(
                                    onClick = { onCraftRecipe(recipe) },
                                    style = TexturedButtonStyle.EMERALD,
                                    enabled = canCraft,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("workshop_craft_button"),
                                ) {
                                    Text(
                                        text = if (canCraft) "ساخت" else "مواد ناکافی",
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
