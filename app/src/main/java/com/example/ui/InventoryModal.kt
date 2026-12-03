package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.InventoryEntryDoc
import com.example.data.PlayerProfileDoc
import com.example.game.GameItemCatalog
import com.example.game.ItemCategory
import com.example.ui.components.GameImageMedallion
import com.example.ui.components.GameImageRowPlate
import com.example.ui.components.GameInventorySlotTile
import com.example.ui.components.GameInventoryWindowFrame
import com.example.ui.components.GamePaintedTabPlate
import com.example.ui.components.GamePaintedTrackBar
import com.example.ui.components.GameTexturedButton
import com.example.ui.components.ItemArtIcon
import com.example.ui.components.TexturedButtonStyle
import com.example.ui.theme.CopperBright
import com.example.ui.theme.CyanEnergy
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.OilGold
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.HudWeaponSlot

private enum class InventoryFilter(val titleFa: String) {
    ALL("همه"),
    GEAR("ابزار و سلاح"),
    RESOURCES("منابع"),
}

/**
 * Step 2-1 Game-Centric 3-Panel Inventory Modal backed 100% by painted RPG assets:
 * - Frame: Weathered Oak & Riveted Leather (`ui_panel_inventory`)
 * - Quick Slots: Sculpted Copper Plates (`ui_panel_row`)
 * - Backpack Grid: Sculpted Square Bronze Tiles (`ui_inventory_slot`)
 * - Filter Tabs & Bars: Painted Stone Plaques & Metallic Slider Tracks
 */
@Composable
fun InventoryThreePanelModal(
    profile: PlayerProfileDoc,
    inventory: List<InventoryEntryDoc>,
    weaponSlots: List<HudWeaponSlot>,
    selectedWeaponSlot: Int,
    onSelectSlot: (HudWeaponSlot) -> Unit,
    onEquipItem: (String) -> Unit,
    onDeployTrap: () -> Unit,
    onDropOne: (String) -> Unit,
    onOpenHandCraft: () -> Unit,
    onClose: () -> Unit,
) {
    var activeFilter by remember { mutableStateOf(InventoryFilter.ALL) }

    val filteredItems = remember(inventory, activeFilter) {
        inventory
            .filter { it.quantity > 0L }
            .filter { entry ->
                val def = GameItemCatalog.getItem(entry.itemId)
                when (activeFilter) {
                    InventoryFilter.ALL -> true
                    InventoryFilter.GEAR -> def?.category == ItemCategory.TOOL || def?.category == ItemCategory.WEAPON
                    InventoryFilter.RESOURCES -> def?.category == ItemCategory.RESOURCE || def == null
                }
            }
            .sortedWith(
                compareBy<InventoryEntryDoc>(
                    {
                        when (GameItemCatalog.getItem(it.itemId)?.category) {
                            ItemCategory.TOOL -> 0
                            ItemCategory.WEAPON -> 1
                            else -> 2
                        }
                    },
                    { it.itemId }
                )
            )
    }

    var selectedItemId by remember { mutableStateOf(filteredItems.firstOrNull()?.itemId) }
    val activeSelection = remember(filteredItems, selectedItemId) {
        filteredItems.firstOrNull { it.itemId == selectedItemId } ?: filteredItems.firstOrNull()
    }

    GameInventoryWindowFrame(
        modifier = Modifier
            .fillMaxHeight(0.92f)
            .widthIn(max = 820.dp)
            .testTag("inventory_three_panel_modal"),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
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
                        itemId = "BACKPACK",
                        contentDescription = "کوله‌پشتی",
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "کوله‌پشتی و تجهیزات",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                        color = CopperBright,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GamePaintedTabPlate(
                        selected = true,
                        onClick = onOpenHandCraft,
                        modifier = Modifier
                            .width(126.dp)
                            .height(32.dp)
                            .testTag("inventory_open_hand_craft"),
                    ) {
                        Text(
                            text = "ساخت دستی ابزارها",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Bold,
                            color = EmeraldGlow,
                            maxLines = 1,
                        )
                    }

                    GameImageMedallion(
                        drawableRes = R.drawable.ui_hud_medallion_close,
                        contentDescription = "بستن کوله‌پشتی",
                        size = 38.dp,
                        onTap = onClose,
                        modifier = Modifier.testTag("inventory_close_button"),
                    )
                }
            }

            // 3-Panel Body
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // PANEL 1: Pixel Preview, Status & 3 Sculpted Quick-Gear Plates
                Column(
                    modifier = Modifier
                        .weight(0.29f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(46.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ui_medallion_frame),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Image(
                                painter = painterResource(id = R.drawable.pixel_head_avatar),
                                contentDescription = "پیکسل",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize(0.64f)
                                    .clip(CircleShape),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "پیکسل • سطح ${profile.level}",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.5.sp),
                                color = IvoryCream,
                                maxLines = 1,
                            )
                            Text(
                                text = "جان ${profile.hp.toInt()} • انرژی ${profile.energy.toInt()}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                color = CyanEnergy,
                                maxLines = 1,
                            )
                            Text(
                                text = "روغن: ${profile.oil.toInt()}٪",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                color = OilGold,
                                maxLines = 1,
                            )
                        }
                    }

                    Text(
                        text = "۳ جایگاه سریع",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = CopperBright,
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        weaponSlots.forEach { slot ->
                            val isSelected = slot.index == selectedWeaponSlot && slot.unlocked
                            val iconId = when {
                                !slot.unlocked -> "LOCKED"
                                slot.index == 0 -> "FIST"
                                else -> slot.itemId ?: slot.weaponId
                            }
                            GameImageRowPlate(
                                dimmed = !slot.unlocked,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = slot.unlocked) { onSelectSlot(slot) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ItemArtIcon(
                                        itemId = iconId,
                                        contentDescription = slot.titleFa,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (slot.unlocked) slot.titleFa else "ابزار خالی",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                            color = if (isSelected) CyanEnergy else IvoryCream,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (slot.unlocked && slot.maxDurability > 0L) {
                                            GamePaintedTrackBar(
                                                fraction = slot.durability.toFloat() / slot.maxDurability,
                                                fillColor = durabilityColor(slot.durability, slot.maxDurability),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(5.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // PANEL 2: Center Backpack Grid with Sculpted Bronze Tiles
                Column(
                    modifier = Modifier
                        .weight(0.38f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        InventoryFilter.entries.forEach { filter ->
                            val selected = activeFilter == filter
                            GamePaintedTabPlate(
                                selected = selected,
                                onClick = { activeFilter = filter },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            ) {
                                Text(
                                    text = filter.titleFa,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) IvoryCream else TextSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    val slotCapacity = maxOf(12, ((filteredItems.size + 3) / 4) * 4)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(1.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        items(slotCapacity) { index ->
                            val entry = filteredItems.getOrNull(index)
                            if (entry == null) {
                                GameInventorySlotTile(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .alpha(0.58f),
                                ) {}
                            } else {
                                val def = GameItemCatalog.getItem(entry.itemId)
                                val isChosen = activeSelection?.itemId == entry.itemId
                                val isEquipped = profile.equippedWeaponId == entry.itemId || profile.equippedToolId == entry.itemId
                                GameInventorySlotTile(
                                    selected = isChosen,
                                    equipped = isEquipped,
                                    onClick = { selectedItemId = entry.itemId },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("inventory_slot_${entry.itemId}"),
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        ItemArtIcon(
                                            itemId = entry.itemId,
                                            contentDescription = def?.titleFa ?: entry.itemId,
                                            modifier = Modifier
                                                .fillMaxSize(0.68f)
                                                .align(Alignment.Center),
                                        )
                                        Text(
                                            text = "×${entry.quantity}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                            ),
                                            color = IvoryCream,
                                            modifier = Modifier.align(Alignment.TopEnd),
                                        )
                                        if (def != null && def.hasDurability) {
                                            GamePaintedTrackBar(
                                                fraction = entry.durability.toFloat() / def.maxDurability,
                                                fillColor = durabilityColor(entry.durability, def.maxDurability),
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .fillMaxWidth()
                                                    .height(5.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // PANEL 3: Left Selected Item Details & Compact Textured Actions
                Column(
                    modifier = Modifier
                        .weight(0.33f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (activeSelection == null) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "کوله‌پشتی خالی است.\nشاخه و چخماق بردارید یا ابزار بسازید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    } else {
                        val def = GameItemCatalog.getItem(activeSelection.itemId)
                        val isEquipped = profile.equippedWeaponId == activeSelection.itemId || profile.equippedToolId == activeSelection.itemId
                        Column(
                            modifier = Modifier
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
                                    modifier = Modifier.size(46.dp),
                                ) {
                                    ItemArtIcon(
                                        itemId = activeSelection.itemId,
                                        contentDescription = def?.titleFa,
                                        modifier = Modifier.fillMaxSize(0.74f),
                                    )
                                }
                                Column {
                                    Text(
                                        text = def?.titleFa ?: activeSelection.itemId,
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                                        color = CopperBright,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = def?.subtitleFa ?: "آیتم کوله‌پشتی",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = CyanEnergy,
                                        maxLines = 1,
                                    )
                                }
                            }

                            if (def != null && def.hasDurability) {
                                val dur = activeSelection.durability
                                val maxD = def.maxDurability
                                val durLabel = when {
                                    dur <= 0L -> "شکسته (نیاز به تعمیر)"
                                    dur <= GameItemCatalog.DULL_DURABILITY_THRESHOLD -> "دوام: $dur از $maxD • کند (-۴۰٪)"
                                    else -> "دوام: $dur از $maxD"
                                }
                                val durCol = durabilityColor(dur, maxD)
                                Text(
                                    text = durLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = durCol,
                                )
                                GamePaintedTrackBar(
                                    fraction = dur.toFloat() / maxD,
                                    fillColor = durCol,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp),
                                )
                            } else {
                                Text(
                                    text = "تعداد: ${activeSelection.quantity} عدد",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = EmeraldGlow,
                                )
                            }

                            Text(
                                text = def?.descriptionFa ?: "",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, lineHeight = 15.sp),
                                color = IvoryCream.copy(alpha = 0.90f),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (def != null && (def.isTool || def.isWeapon)) {
                                val usable = activeSelection.durability > 0L
                                GameTexturedButton(
                                    onClick = { onEquipItem(activeSelection.itemId) },
                                    style = TexturedButtonStyle.EMERALD,
                                    enabled = usable && !isEquipped,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("inventory_equip_button"),
                                ) {
                                    Text(
                                        text = when {
                                            !usable -> "شکسته"
                                            isEquipped -> "مجهز"
                                            else -> "تجهیز"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.5.sp),
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                            } else if (activeSelection.itemId == "rope_trap" && activeSelection.quantity > 0L) {
                                GameTexturedButton(
                                    onClick = onDeployTrap,
                                    style = TexturedButtonStyle.EMERALD,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("inventory_deploy_trap_button"),
                                ) {
                                    Text(
                                        text = "کاشت تله",
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.5.sp),
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                            }

                            GamePaintedTabPlate(
                                selected = true,
                                onClick = { onDropOne(activeSelection.itemId) },
                                modifier = Modifier
                                    .width(62.dp)
                                    .height(34.dp)
                                    .testTag("inventory_drop_button"),
                            ) {
                                Text(
                                    text = "حذف ۱",
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.5.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = CopperBright,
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

fun durabilityColor(durability: Long, maxDurability: Long): Color {
    if (durability <= 0L) return HealthCrimson
    val frac = durability.toFloat() / maxDurability.coerceAtLeast(1L).toFloat()
    return when {
        frac <= 0.25f -> HealthCrimson
        frac <= 0.55f -> OilGold
        else -> EmeraldGlow
    }
}
