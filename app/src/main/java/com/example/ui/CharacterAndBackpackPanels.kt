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
import com.example.ui.components.OrbitalPedestalLayer
import com.example.ui.components.PixelOrbitalPedestal
import com.example.ui.components.SlantedHudMetricBar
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
            HudOutlinedText(
                text = "سطح ${toPersianDigits(displayLevel)}",
                style = TextStyle(
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (11.2f * scale).sp,
                ),
                color = HudIvory,
                outlineColor = Color(0xA6080A0D),
                outlineWidthDp = 0.75.dp * scale,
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
                horizontalArrangement = Arrangement.spacedBy(5.dp * scale),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_cb_pencil),
                    contentDescription = stringResource(R.string.cb_cd_edit_name),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(11.dp * scale),
                )
                HudOutlinedText(
                    text = profile.displayName.ifBlank { "پیکسل" },
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (11.5f * scale).sp,
                    ),
                    color = HudIvory,
                    outlineColor = Color(0xA6080A0D),
                    outlineWidthDp = 0.75.dp * scale,
                    layoutDirection = LayoutDirection.Rtl,
                )
            }
        }

        Spacer(modifier = Modifier.height(3.dp * scale))

        // Red Slanted HP Bar + Thin #F1EDE8 XP Bar Underneath
        SlantedHudMetricBar(
            ratio = hpRatio,
            fillColor = HudPlayerHpRed,
            highlightColor = Color(0xFFDE5E60),
            slant = 7.dp * scale,
            rightValueOrLabelText = "${toPersianDigits(hp)} / ${toPersianDigits(maxHp)}",
            scale = scale,
            modifier = Modifier
                .fillMaxWidth()
                .height(15.dp * scale)
                .testTag("character_hp_bar"),
        )

        Spacer(modifier = Modifier.height(2.5.dp * scale))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 7.dp * scale)
                .height(2.2.dp * scale)
                .testTag("character_xp_bar"),
        ) {
            drawRect(color = Color(0xD212161B))
            if (xpProgress > 0f) {
                drawRect(color = HudIvory, size = Size(size.width * xpProgress, size.height))
            }
        }

        Spacer(modifier = Modifier.height(8.dp * scale))

        // Middle Showcase Row: 3 Large Tool Slots (Left) + Spotlight Chamber (Center) + 2 Weapon Slots (Right)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            val slotSize = minOf(56.dp * scale, ((maxHeight - 24.dp * scale) / 3f).coerceAtLeast(36.dp))
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left: 3 Tool Slots
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp * scale),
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

                // Center: Deep Dark Slate Chamber with Soft Radial Spotlight + Pixel + Orbital Pedestal
                ChamferedHudSurface(
                    chamfer = 8.dp * scale,
                    fillColor = Color(0xBA0C1015),
                    outerBorderColor = HudIvory.copy(alpha = 0.14f),
                    outerBorderWidth = 0.9.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("character_showcase_chamber"),
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp * scale, vertical = 5.dp * scale),
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0x28F1EDE8),
                                        Color(0x0EC5D0D8),
                                        Color.Transparent,
                                    ),
                                    center = Offset(size.width * 0.5f, size.height * 0.44f),
                                    radius = size.minDimension * 0.55f,
                                ),
                            )
                        }

                        val pedestalWidth = minOf(maxWidth * 0.74f, 148.dp * scale)
                        val pedestalHeight = 30.dp * scale

                        PixelOrbitalPedestal(
                            scale = scale,
                            layer = OrbitalPedestalLayer.BACK,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp * scale)
                                .size(width = pedestalWidth, height = pedestalHeight),
                        )

                        Image(
                            painter = painterResource(id = R.drawable.img_pixel_character),
                            contentDescription = stringResource(R.string.cb_cd_pixel_character),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxHeight(0.85f)
                                .padding(top = 6.dp * scale, bottom = 18.dp * scale),
                        )

                        PixelOrbitalPedestal(
                            scale = scale,
                            layer = OrbitalPedestalLayer.FRONT,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp * scale)
                                .size(width = pedestalWidth, height = pedestalHeight),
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
            fillColor = Color(0xFF329FB8),
            highlightColor = Color(0xFF6DCADF),
            slant = 7.dp * scale,
            leftValueText = "${toPersianDigits(energy)} / ${toPersianDigits(maxEnergy)}",
            rightValueOrLabelText = stringResource(R.string.cb_label_energy),
            scale = scale,
            modifier = Modifier
                .fillMaxWidth()
                .height(15.dp * scale)
                .testTag("character_energy_bar"),
        )

        Spacer(modifier = Modifier.height(6.dp * scale))

        SlantedHudMetricBar(
            ratio = oilRatio,
            fillColor = Color(0xFFC88B2B),
            highlightColor = Color(0xFFE7B65E),
            slant = 7.dp * scale,
            leftValueText = "${toPersianDigits(oil)} / ${toPersianDigits(100)}",
            rightValueOrLabelText = stringResource(R.string.cb_label_oil),
            scale = scale,
            modifier = Modifier
                .fillMaxWidth()
                .height(15.dp * scale)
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
            .padding(horizontal = 14.dp * scale, vertical = 10.dp * scale)
            .testTag("backpack_window_panel"),
    ) {
        // Unified Top Header Row: Left = Compact Silver FG Coin Capsule, Right = "کوله‌پشتی" + Bare Sort Icon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp * scale),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChamferedHudSurface(
                chamfer = 5.5.dp * scale,
                fillColor = Color(0xDC10141A),
                outerBorderColor = HudIvory.copy(alpha = 0.36f),
                outerBorderWidth = 0.95.dp,
                innerBorderColor = HudIvory.copy(alpha = 0.08f),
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp * scale),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_coin_fg_silver),
                            contentDescription = stringResource(R.string.cb_cd_coin),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(14.dp * scale),
                        )
                        HudOutlinedText(
                            text = toPersianDigits(profile.coins.toInt().coerceAtLeast(0)),
                            style = TextStyle(
                                fontFamily = VazirmatnFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = (10.5f * scale).sp,
                            ),
                            color = HudIvory,
                            outlineColor = Color(0xA6080A0D),
                            outlineWidthDp = 0.7.dp * scale,
                            layoutDirection = LayoutDirection.Ltr,
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp * scale),
            ) {
                HudOutlinedText(
                    text = stringResource(R.string.hud_cd_backpack),
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (13.0f * scale).sp,
                    ),
                    color = HudIvory,
                    outlineColor = Color(0xA6080A0D),
                    outlineWidthDp = 0.8.dp * scale,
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
                            .size(14.dp * scale)
                            .scale(scaleX = -1f, scaleY = 1f),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(7.dp * scale))

        // 5x5 Minimal Grid (Edge-to-edge widescreen chamfered cells; 10 unlocked + 15 darkened locked)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("backpack_5x5_grid"),
            verticalArrangement = Arrangement.spacedBy(6.dp * scale),
        ) {
            for (row in 0 until 5) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.5.dp * scale),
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
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(7.5.dp * scale))

        // 4 Bottom Action Buttons (Strictly Right-to-Left order: استفاده <- تقسیم <- پاک کردن <- افزایش فضا)
        val canUseOrDelete = selectedEntry != null
        val canSplit = selectedEntry != null && selectedEntry.quantity >= 2L
        val canExpand = unlockedCount < GameRepository.MAX_BACKPACK_CAPACITY

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.5.dp * scale)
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
