package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import com.example.ui.components.HudCleanText
import com.example.ui.components.SlantedHudMetricBar
import com.example.ui.components.toPersianDigits
import com.example.ui.theme.HudIvory
import com.example.ui.theme.LocalGameHapticsEnabled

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
            .padding(horizontal = 14.dp * scale, vertical = 10.dp * scale)
            .testTag("character_window_panel"),
    ) {
        // Header above HP bar: Level (Left) <-> [Pencil + Player Name] (Right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp * scale),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HudCleanText(
                text = "سطح ${toPersianDigits(displayLevel)}",
                fontSize = (11.2f * scale).sp,
                fontWeight = FontWeight.SemiBold,
                color = HudIvory,
                layoutDirection = LayoutDirection.Rtl,
                modifier = Modifier.testTag("character_level_label"),
            )

            Row(
                modifier = Modifier
                    .clickable(
                        interactionSource = editInteraction,
                        indication = ripple(bounded = false, radius = 20.dp),
                    ) {
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onEditNameClick()
                    }
                    .padding(horizontal = 3.dp * scale, vertical = 2.dp * scale)
                    .testTag("edit_player_name_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.5.dp * scale),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_cb_pencil),
                    contentDescription = stringResource(R.string.cb_cd_edit_name),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(11.dp * scale),
                )
                HudCleanText(
                    text = profile.displayName.ifBlank { "پیکسل" },
                    fontSize = (11.8f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HudIvory,
                    layoutDirection = LayoutDirection.Rtl,
                )
            }
        }

        Spacer(modifier = Modifier.height(2.5.dp * scale))

        // Red Slanted HP Bar + Thin #F1EDE8 XP Bar Underneath
        SlantedHudMetricBar(
            ratio = hpRatio,
            fillTopColor = Color(0xFFC83C3F),
            fillBottomColor = Color(0xFF9E292C),
            highlightColor = Color(0xFFE86F72),
            slant = 7.5.dp * scale,
            rightValueOrLabelText = "${toPersianDigits(hp)} / ${toPersianDigits(maxHp)}",
            scale = scale,
            modifier = Modifier
                .fillMaxWidth()
                .height(15.5.dp * scale)
                .testTag("character_hp_bar"),
        )

        Spacer(modifier = Modifier.height(2.5.dp * scale))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 7.5.dp * scale)
                .height(2.4.dp * scale)
                .testTag("character_xp_bar"),
        ) {
            drawRect(color = Color(0xDA0C1015))
            if (xpProgress > 0f) {
                drawRect(color = HudIvory, size = Size(size.width * xpProgress, size.height))
            }
        }

        Spacer(modifier = Modifier.height(8.dp * scale))

        // Middle Showcase Row: 3 Large Tool Slots (Left) + Dark Spotlight Chamber (Center) + 2 Weapon Slots (Right)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            val slotSize = minOf(49.dp * scale, ((maxHeight - 22.dp * scale) / 3f).coerceAtLeast(36.dp))
            Row(
                modifier = Modifier.fillMaxSize(),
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
                            itemId = itemId,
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

                // Center: Deep Dark Slate Chamber + Soft Radial Spotlight + Pixel + Delicate Orbital Pedestal
                ChamferedHudSurface(
                    chamfer = 9.dp * scale,
                    fillBrush = Brush.verticalGradient(listOf(Color(0xE80A0D12), Color(0xEE07090C))),
                    recessedGutterColor = null,
                    outerBorderColor = HudIvory.copy(alpha = 0.14f),
                    outerBorderWidth = 0.85.dp,
                    centerRadialHighlight = Color(0x34E4E8EE),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("character_showcase_chamber"),
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp * scale, vertical = 4.dp * scale),
                    ) {
                        val pedestalWidth = minOf(maxWidth * 0.90f, 184.dp * scale)
                        val pedestalHeight = pedestalWidth * (210f / 504f)
                        val pedestalBottom = 4.dp * scale
                        val pedestalCenterFromBottom = pedestalBottom + pedestalHeight * 0.50f

                        val pixelBottom = (pedestalCenterFromBottom - 6.dp * scale).coerceAtLeast(8.dp)
                        val pixelHeight = (maxHeight - pixelBottom - 4.dp * scale).coerceIn(96.dp, maxHeight * 0.86f)
                        val pixelWidth = pixelHeight * (517f / 1094f)

                        Image(
                            painter = painterResource(id = R.drawable.ui_cb_pedestal_robot),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = pedestalBottom)
                                .size(width = pedestalWidth, height = pedestalHeight),
                        )

                        // Grounded elliptical ambient + dual-boot contact shadow centered inside pedestal inner ring
                        val shadowWidth = pixelWidth * 1.04f
                        val shadowHeight = 24.dp * scale
                        Canvas(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = (pedestalCenterFromBottom - shadowHeight * 0.52f).coerceAtLeast(2.dp))
                                .size(width = shadowWidth, height = shadowHeight),
                        ) {
                            val center = Offset(size.width * 0.5f, size.height * 0.50f)
                            withTransform({
                                scale(scaleX = 1f, scaleY = 0.36f, pivot = center)
                            }) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xC8030507),
                                            Color(0x78030507),
                                            Color(0x24030507),
                                            Color.Transparent,
                                        ),
                                        center = center,
                                        radius = size.width * 0.44f,
                                    ),
                                    radius = size.width * 0.44f,
                                    center = center,
                                )
                            }

                            val leftBootCenter = Offset(size.width * 0.31f, size.height * 0.56f)
                            withTransform({
                                scale(scaleX = 1f, scaleY = 0.38f, pivot = leftBootCenter)
                            }) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0xDF020305), Color(0x66020305), Color.Transparent),
                                        center = leftBootCenter,
                                        radius = size.width * 0.21f,
                                    ),
                                    radius = size.width * 0.21f,
                                    center = leftBootCenter,
                                )
                            }

                            val rightBootCenter = Offset(size.width * 0.70f, size.height * 0.43f)
                            withTransform({
                                scale(scaleX = 1f, scaleY = 0.38f, pivot = rightBootCenter)
                            }) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0xD8020305), Color(0x5E020305), Color.Transparent),
                                        center = rightBootCenter,
                                        radius = size.width * 0.20f,
                                    ),
                                    radius = size.width * 0.20f,
                                    center = rightBootCenter,
                                )
                            }
                        }

                        Image(
                            painter = painterResource(id = R.drawable.img_pixel_character),
                            contentDescription = stringResource(R.string.cb_cd_pixel_character),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = pixelBottom)
                                .offset(x = -pixelWidth * 0.038f)
                                .size(width = pixelWidth, height = pixelHeight),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp * scale))

                // Right: 2 Weapon Slots
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp * scale),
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
                            itemId = itemId,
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
        }

        Spacer(modifier = Modifier.height(8.dp * scale))

        // Bottom Bars: 1. Energy Bar, 2. Oil Bar
        SlantedHudMetricBar(
            ratio = energyRatio,
            fillTopColor = Color(0xFF3CB3CD),
            fillBottomColor = Color(0xFF288298),
            highlightColor = Color(0xFF7FD9ED),
            slant = 7.5.dp * scale,
            leftValueText = "${toPersianDigits(energy)} / ${toPersianDigits(maxEnergy)}",
            rightValueOrLabelText = stringResource(R.string.cb_label_energy),
            scale = scale,
            modifier = Modifier
                .fillMaxWidth()
                .height(15.5.dp * scale)
                .testTag("character_energy_bar"),
        )

        Spacer(modifier = Modifier.height(5.5.dp * scale))

        SlantedHudMetricBar(
            ratio = oilRatio,
            fillTopColor = Color(0xFFD99A36),
            fillBottomColor = Color(0xFFB0741D),
            highlightColor = Color(0xFFF0C26B),
            slant = 7.5.dp * scale,
            leftValueText = "${toPersianDigits(oil)} / ${toPersianDigits(100)}",
            rightValueOrLabelText = stringResource(R.string.cb_label_oil),
            scale = scale,
            modifier = Modifier
                .fillMaxWidth()
                .height(15.5.dp * scale)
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .padding(horizontal = 10.dp * scale, vertical = 8.dp * scale)
            .testTag("backpack_window_panel"),
        contentAlignment = Alignment.Center,
    ) {
        val headerHeight = 23.dp * scale
        val headerSpacer = 5.5.dp * scale
        val footerSpacer = 5.5.dp * scale
        val footerHeight = 29.dp * scale
        val gridGap = 4.8.dp * scale
        val availGridHeight = (maxHeight - headerHeight - headerSpacer - footerSpacer - footerHeight).coerceAtLeast(100.dp)
        val cellSize = minOf((maxWidth - gridGap * 4f) / 5f, (availGridHeight - gridGap * 4f) / 5f).coerceAtLeast(24.dp)
        val gridSize = cellSize * 5f + gridGap * 4f

        Column(
            modifier = Modifier
                .width(gridSize)
                .fillMaxHeight(),
        ) {
            // Unified Top Header Row: Left = Compact Silver FG Coin Capsule, Right = "کوله‌پشتی" + Bare Sort Icon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(headerHeight),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChamferedHudSurface(
                    chamfer = 6.dp * scale,
                    fillBrush = Brush.verticalGradient(listOf(Color(0xEE161C23), Color(0xEE0D1116))),
                    recessedGutterColor = null,
                    outerBorderColor = HudIvory.copy(alpha = 0.30f),
                    outerBorderWidth = 0.9.dp,
                    innerPlateBorderColor = null,
                    modifier = Modifier
                        .height(22.dp * scale)
                        .testTag("backpack_coin_capsule"),
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(horizontal = 8.dp * scale),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.5.dp * scale),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_coin_fg_silver),
                                contentDescription = stringResource(R.string.cb_cd_coin),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(14.5.dp * scale),
                            )
                            HudCleanText(
                                text = toPersianDigits(profile.coins.toInt().coerceAtLeast(0)),
                                fontSize = (11.0f * scale).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = HudIvory,
                                layoutDirection = LayoutDirection.Ltr,
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp * scale),
                ) {
                    HudCleanText(
                        text = stringResource(R.string.hud_cd_backpack),
                        fontSize = (13.2f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HudIvory,
                        layoutDirection = LayoutDirection.Rtl,
                    )

                    Box(
                        modifier = Modifier
                            .clickable(
                                interactionSource = sortInteraction,
                                indication = ripple(bounded = false, radius = 20.dp),
                            ) {
                                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSortClick()
                            }
                            .padding(2.dp * scale)
                            .testTag("sort_backpack_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_cb_sort),
                            contentDescription = stringResource(R.string.cb_cd_sort),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(15.dp * scale)
                                .scale(scaleX = -1f, scaleY = 1f),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(headerSpacer))

            // 5x5 Exact 1:1 Square Grid (10 unlocked + 15 dark obsidian locked)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .size(gridSize)
                        .testTag("backpack_5x5_grid"),
                    verticalArrangement = Arrangement.spacedBy(gridGap),
                ) {
                    for (row in 0 until 5) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(cellSize),
                            horizontalArrangement = Arrangement.spacedBy(gridGap),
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
                                    itemId = entry?.itemId,
                                    iconDescription = def?.titleFa,
                                    durabilityFraction = durFrac,
                                    quantity = qtyBadge,
                                    scale = scale,
                                    testTagName = "backpack_slot_$slotIdx",
                                    onClick = { onSlotClick(slotIdx, entry, unlocked) },
                                    modifier = Modifier.size(cellSize),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(footerSpacer))

            // 4 Bottom Action Buttons (Strictly Right-to-Left order: استفاده <- تقسیم <- پاک کردن <- افزایش فضا)
            val canUseOrDelete = selectedEntry != null
            val canSplit = selectedEntry != null && selectedEntry.quantity >= 2L
            val canExpand = unlockedCount < GameRepository.MAX_BACKPACK_CAPACITY

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(footerHeight)
                    .testTag("backpack_action_buttons_row"),
                horizontalArrangement = Arrangement.spacedBy(6.dp * scale),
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
}
