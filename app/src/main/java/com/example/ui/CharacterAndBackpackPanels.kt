package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameRepository
import com.example.data.InventoryEntryDoc
import com.example.data.PlayerProfileDoc
import com.example.game.GameItemCatalog
import com.example.ui.components.BackpackActionButton
import com.example.ui.components.ChamferedHudSurface
import com.example.ui.components.CharacterBackpackSlotBox
import com.example.ui.components.HudOutlinedText
import com.example.ui.components.PixelOrbitalPedestal
import com.example.ui.components.SlantedHudMetricBar
import com.example.ui.components.resolveCharacterBackpackItemIcon
import com.example.ui.components.toPersianDigits
import com.example.ui.theme.HudIvory
import com.example.ui.theme.HudPlayerHpRed
import com.example.ui.theme.LocalGameHapticsEnabled
import com.example.ui.theme.VazirmatnFontFamily

@Composable
fun CharacterWindowPanel(
    profile: PlayerProfileDoc,
    inventoryById: Map<String, InventoryEntryDoc>,
    scale: Float,
    onEditNameClick: () -> Unit,
    onToolSlotClick: (slotIndex: Int, itemId: String?) -> Unit,
    onWeaponSlotClick: (slotIndex: Int, itemId: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val editInteraction = remember { MutableInteractionSource() }

    val displayLevel = profile.level.toInt().coerceAtLeast(1)
    val xpNeed = GameRepository.xpNeededForLevel(profile.level).coerceAtLeast(1L)
    val xpProgress = (profile.xp.toFloat() / xpNeed.toFloat()).coerceIn(0f, 1f)

    val hp = profile.hp.toInt().coerceAtLeast(0)
    val maxHp = profile.maxHp.toInt().coerceAtLeast(1)
    val hpRatio = (hp.toFloat() / maxHp.toFloat()).coerceIn(0f, 1f)

    val energy = profile.energy.toInt().coerceAtLeast(0)
    val maxEnergy = profile.maxEnergy.toInt().coerceAtLeast(1)
    val energyRatio = (energy.toFloat() / maxEnergy.toFloat()).coerceIn(0f, 1f)

    val oil = profile.oil.toInt().coerceIn(0, 100)
    val oilRatio = (oil / 100f).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxHeight()
            .padding(horizontal = 16.dp * scale, vertical = 10.dp * scale)
            .testTag("character_window_panel"),
    ) {
        // Header above HP bar: Level (Left) <-> Name + Pencil (Right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp * scale),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HudOutlinedText(
                text = "سطح ${toPersianDigits(displayLevel)}",
                style = TextStyle(
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (15f * scale).sp,
                ),
                color = HudIvory,
                outlineWidthDp = 1.5.dp * scale,
                layoutDirection = LayoutDirection.Rtl,
                modifier = Modifier.testTag("character_level_label"),
            )

            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable(
                        interactionSource = editInteraction,
                        indication = ripple(bounded = false, radius = 24.dp),
                    ) {
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onEditNameClick()
                    }
                    .padding(horizontal = 4.dp * scale)
                    .testTag("edit_player_name_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp * scale),
            ) {
                HudOutlinedText(
                    text = profile.displayName.ifBlank { "پیکسل" },
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (15f * scale).sp,
                    ),
                    color = HudIvory,
                    outlineWidthDp = 1.5.dp * scale,
                    layoutDirection = LayoutDirection.Rtl,
                )
                Image(
                    painter = painterResource(id = R.drawable.ic_cb_pencil),
                    contentDescription = stringResource(R.string.cb_cd_edit_name),
                    colorFilter = ColorFilter.tint(HudIvory.copy(alpha = 0.94f)),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(14.dp * scale),
                )
            }
        }

        Spacer(modifier = Modifier.height(3.dp * scale))

        // Red Slanted HP Bar + Thin #F1EDE8 XP Bar Underneath
        SlantedHudMetricBar(
            ratio = hpRatio,
            fillColor = HudPlayerHpRed,
            highlightColor = Color(0xFFDE5E60),
            slant = 8.dp * scale,
            rightValueOrLabelText = "${toPersianDigits(hp)} / ${toPersianDigits(maxHp)}",
            scale = scale,
            modifier = Modifier
                .fillMaxWidth()
                .height(17.dp * scale)
                .testTag("character_hp_bar"),
        )

        Spacer(modifier = Modifier.height(3.dp * scale))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 9.dp * scale)
                .height(2.5.dp * scale)
                .testTag("character_xp_bar"),
        ) {
            drawRect(color = Color(0xDC14181D))
            if (xpProgress > 0f) {
                drawRect(color = HudIvory, size = Size(size.width * xpProgress, size.height))
            }
        }

        Spacer(modifier = Modifier.height(10.dp * scale))

        // Middle Showcase Row: 3 Tool Slots (Left) + Pixel Character (Center) + 2 Weapon Slots (Right)
        val slotSize = 54.dp * scale
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left: 3 Tool Slots
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp * scale),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                for (toolIdx in 0 until 3) {
                    val itemId = profile.slottedToolIds.getOrNull(toolIdx)?.takeIf { it.isNotBlank() }
                    val entry = itemId?.let { inventoryById[it] }
                    val def = itemId?.let { GameItemCatalog.getItem(it) }
                    val durFrac = if (entry != null && def != null && def.hasDurability) {
                        (entry.durability.toFloat() / def.maxDurability.coerceAtLeast(1L)).coerceIn(0f, 1f)
                    } else null
                    CharacterBackpackSlotBox(
                        unlocked = true,
                        selected = itemId != null && itemId == profile.equippedToolId,
                        iconRes = itemId?.let { resolveCharacterBackpackItemIcon(it) },
                        iconDescription = def?.titleFa,
                        durabilityFraction = durFrac,
                        quantity = null,
                        scale = scale,
                        testTagName = "character_tool_slot_$toolIdx",
                        onClick = { onToolSlotClick(toolIdx, itemId) },
                        modifier = Modifier.size(slotSize),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp * scale))

            // Center: Pixel Character + 4-Arc Diamond Pedestal
            ChamferedHudSurface(
                chamfer = 10.dp * scale,
                fillColor = Color(0x730D1217),
                outerBorderColor = HudIvory.copy(alpha = 0.14f),
                outerBorderWidth = 1.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("character_showcase_chamber"),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp * scale, vertical = 8.dp * scale),
                ) {
                    PixelOrbitalPedestal(
                        scale = scale,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(0.76f)
                            .height(26.dp * scale)
                            .padding(bottom = 2.dp * scale),
                    )
                    Image(
                        painter = painterResource(id = R.drawable.img_pixel_character),
                        contentDescription = stringResource(R.string.cb_cd_pixel_character),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxHeight(0.92f)
                            .padding(bottom = 8.dp * scale),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp * scale))

            // Right: 2 Weapon Slots
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp * scale),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                for (weaponIdx in 0 until 2) {
                    val itemId = profile.slottedWeaponSlots.getOrNull(weaponIdx)?.takeIf { it.isNotBlank() }
                    val entry = itemId?.let { inventoryById[it] }
                    val def = itemId?.let { GameItemCatalog.getItem(it) }
                    val durFrac = if (entry != null && def != null && def.hasDurability) {
                        (entry.durability.toFloat() / def.maxDurability.coerceAtLeast(1L)).coerceIn(0f, 1f)
                    } else null
                    CharacterBackpackSlotBox(
                        unlocked = true,
                        selected = itemId != null && itemId == profile.equippedWeaponId,
                        iconRes = itemId?.let { resolveCharacterBackpackItemIcon(it) },
                        iconDescription = def?.titleFa,
                        durabilityFraction = durFrac,
                        quantity = null,
                        scale = scale,
                        testTagName = "character_weapon_slot_$weaponIdx",
                        onClick = { onWeaponSlotClick(weaponIdx, itemId) },
                        modifier = Modifier.size(slotSize),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp * scale))

        // Bottom Bars: 1. Energy Bar, 2. Oil Bar
        SlantedHudMetricBar(
            ratio = energyRatio,
            fillColor = Color(0xFF329FB8),
            highlightColor = Color(0xFF6DCADF),
            slant = 8.dp * scale,
            leftValueText = "${toPersianDigits(energy)} / ${toPersianDigits(maxEnergy)}",
            rightValueOrLabelText = stringResource(R.string.cb_label_energy),
            scale = scale,
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp * scale)
                .testTag("character_energy_bar"),
        )

        Spacer(modifier = Modifier.height(7.dp * scale))

        SlantedHudMetricBar(
            ratio = oilRatio,
            fillColor = Color(0xFFC88B2B),
            highlightColor = Color(0xFFE7B65E),
            slant = 8.dp * scale,
            leftValueText = "${toPersianDigits(oil)} / ${toPersianDigits(100)}",
            rightValueOrLabelText = stringResource(R.string.cb_label_oil),
            scale = scale,
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp * scale)
                .testTag("character_oil_bar"),
        )
    }
}

@Composable
fun BackpackWindowPanel(
    profile: PlayerProfileDoc,
    backpackSlots: Map<Int, InventoryEntryDoc>,
    selectedSlotIndex: Int?,
    scale: Float,
    onSortClick: () -> Unit,
    onSlotClick: (slotIndex: Int, entry: InventoryEntryDoc?, unlocked: Boolean) -> Unit,
    onUseClick: () -> Unit,
    onSplitClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onExpandClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val sortInteraction = remember { MutableInteractionSource() }

    val unlockedCount = profile.backpackCapacity.coerceIn(
        GameRepository.BASE_BACKPACK_CAPACITY,
        GameRepository.MAX_BACKPACK_CAPACITY,
    )
    val selectedEntry = selectedSlotIndex?.let { backpackSlots[it] }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .padding(horizontal = 16.dp * scale, vertical = 10.dp * scale)
            .testTag("backpack_window_panel"),
    ) {
        // Unified Top Header Row: Left = Silver FG Coin Capsule, Right = "کوله‌پشتی" + Bare Sort Icon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp * scale),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Coin Capsule with Silver FG Coin
            ChamferedHudSurface(
                chamfer = 7.dp * scale,
                fillColor = Color(0xE110141A),
                outerBorderColor = HudIvory.copy(alpha = 0.38f),
                outerBorderWidth = 1.1.dp,
                innerBorderColor = HudIvory.copy(alpha = 0.10f),
                modifier = Modifier
                    .height(28.dp * scale)
                    .testTag("backpack_coin_capsule"),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 9.dp * scale),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_coin_fg_silver),
                            contentDescription = stringResource(R.string.cb_cd_coin),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(18.dp * scale),
                        )
                        HudOutlinedText(
                            text = toPersianDigits(profile.coins.toInt().coerceAtLeast(0)),
                            style = TextStyle(
                                fontFamily = VazirmatnFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = (13.5f * scale).sp,
                            ),
                            color = HudIvory,
                            outlineWidthDp = 1.3.dp * scale,
                            layoutDirection = LayoutDirection.Ltr,
                        )
                    }
                }
            }

            // Title + Bare Sort Icon (no circle background)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp * scale),
            ) {
                HudOutlinedText(
                    text = stringResource(R.string.hud_cd_backpack),
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (17f * scale).sp,
                    ),
                    color = HudIvory,
                    outlineWidthDp = 1.5.dp * scale,
                    layoutDirection = LayoutDirection.Rtl,
                )

                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(
                            interactionSource = sortInteraction,
                            indication = ripple(bounded = false, radius = 24.dp),
                        ) {
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSortClick()
                        }
                        .testTag("sort_backpack_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_cb_sort),
                        contentDescription = stringResource(R.string.cb_cd_sort),
                        colorFilter = ColorFilter.tint(HudIvory.copy(alpha = 0.96f)),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(18.dp * scale),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp * scale))

        // 5x5 Minimal Grid (First 10 unlocked at start, remaining 15 darker locked without lock icon)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("backpack_5x5_grid"),
            verticalArrangement = Arrangement.spacedBy(7.dp * scale),
        ) {
            for (row in 0 until 5) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
                ) {
                    for (col in 0 until 5) {
                        val slotIdx = row * 5 + col
                        val unlocked = slotIdx < unlockedCount
                        val entry = if (unlocked) backpackSlots[slotIdx] else null
                        val def = entry?.let { GameItemCatalog.getItem(it.itemId) }
                        val durFrac = if (entry != null && def != null && def.hasDurability) {
                            (entry.durability.toFloat() / def.maxDurability.coerceAtLeast(1L)).coerceIn(0f, 1f)
                        } else null
                        val qtyBadge = if (entry != null && entry.quantity > 1L) entry.quantity else null

                        CharacterBackpackSlotBox(
                            unlocked = unlocked,
                            selected = selectedSlotIndex == slotIdx,
                            iconRes = entry?.let { resolveCharacterBackpackItemIcon(it.itemId) },
                            iconDescription = def?.titleFa,
                            durabilityFraction = durFrac,
                            quantity = qtyBadge,
                            scale = scale,
                            testTagName = "backpack_slot_$slotIdx",
                            onClick = { onSlotClick(slotIdx, entry, unlocked) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .aspectRatio(1.12f, matchHeightConstraintsFirst = true),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp * scale))

        // 4 Bottom Action Buttons (Strictly Right-to-Left order: استفاده <- تقسیم <- پاک کردن <- افزایش فضا)
        val canUseOrDelete = selectedEntry != null
        val canSplit = selectedEntry != null && selectedEntry.quantity >= 2L
        val canExpand = unlockedCount < GameRepository.MAX_BACKPACK_CAPACITY

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp * scale)
                .testTag("backpack_action_buttons_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BackpackActionButton(
                label = stringResource(R.string.cb_action_expand),
                iconRes = R.drawable.ic_cb_expand,
                primary = false,
                enabled = canExpand,
                scale = scale,
                testTagName = "backpack_expand_button",
                onClick = onExpandClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            BackpackActionButton(
                label = stringResource(R.string.cb_action_delete),
                iconRes = R.drawable.ic_cb_trash,
                primary = false,
                enabled = canUseOrDelete,
                scale = scale,
                testTagName = "backpack_delete_button",
                onClick = onDeleteClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            BackpackActionButton(
                label = stringResource(R.string.cb_action_split),
                iconRes = R.drawable.ic_cb_split,
                primary = false,
                enabled = canSplit,
                scale = scale,
                testTagName = "backpack_split_button",
                onClick = onSplitClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            BackpackActionButton(
                label = stringResource(R.string.cb_action_use),
                iconRes = R.drawable.ic_cb_check,
                primary = true,
                enabled = canUseOrDelete,
                scale = scale,
                testTagName = "backpack_use_button",
                onClick = onUseClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    }
}
