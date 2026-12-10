package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlayerProfileDoc
import com.example.game.GameItemCatalog
import com.example.game.WorkbenchQueueSlotState
import com.example.game.WorkbenchStationDef
import com.example.game.WorkshopCatalog
import com.example.ui.components.ChamferedShape
import com.example.ui.components.CharacterBackpackItemGlyph
import com.example.ui.components.HudCleanText
import com.example.ui.components.toPersianDigits
import com.example.ui.theme.AmberCopper
import com.example.ui.theme.HudIvory
import com.example.ui.theme.LocalGameHapticsEnabled

@Composable
fun WorkbenchesListPanel(
    profile: PlayerProfileDoc,
    scale: Float,
    onBuildWorkbenchClick: (WorkbenchStationDef) -> Unit,
    stations: List<WorkbenchStationDef> = WorkshopCatalog.stations,
    builtWorkbenchIds: Set<String> = remember(stations) {
        stations.filter { it.defaultBuilt }.map { it.workbenchId }.toSet()
    },
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyGridState()
    val scrollMetrics by remember(stations.size) {
        derivedStateOf {
            val info = gridState.layoutInfo
            val totalItems = info.totalItemsCount.coerceAtLeast(1)
            val totalRows = ((totalItems + 1) / 2).coerceAtLeast(1)
            val visibleRows = ((info.visibleItemsInfo.size + 1) / 2).coerceAtLeast(1)
            val firstVisibleRow = gridState.firstVisibleItemIndex / 2
            val thumbFrac = (visibleRows.toFloat() / totalRows.toFloat()).coerceIn(0.24f, 1f)
            val maxStartRow = (totalRows - visibleRows).coerceAtLeast(1)
            val progress = (firstVisibleRow.toFloat() / maxStartRow.toFloat()).coerceIn(0f, 1f)
            thumbFrac to progress
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp * scale, vertical = 7.5.dp * scale)
                .testTag("workbenches_list_panel"),
        ) {
            // Top Header: NO coin bar — only right-aligned Persian title "فهرست کارگاه‌ها"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(25.dp * scale)
                    .padding(end = 2.dp * scale),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HudCleanText(
                    text = stringResource(R.string.wb_title_workbenches_list),
                    fontSize = (13.4f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HudIvory,
                    layoutDirection = LayoutDirection.Rtl,
                    modifier = Modifier.testTag("workshop_panel_title"),
                )
            }

            Spacer(modifier = Modifier.height(7.dp * scale))

            // Body: Slim vertical scrollbar on left + 2-column scrollable RTL grid
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                WorkshopVerticalScrollbar(
                    thumbFraction = scrollMetrics.first,
                    progress = scrollMetrics.second,
                    scale = scale,
                )

                Spacer(modifier = Modifier.width(8.dp * scale))

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val colGap = 9.dp * scale
                    val rowGap = 6.5.dp * scale
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(colGap),
                        verticalArrangement = Arrangement.spacedBy(rowGap),
                        contentPadding = PaddingValues(bottom = 4.dp * scale),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("workbenches_grid"),
                    ) {
                        items(
                            items = stations,
                            key = { it.workbenchId },
                        ) { station ->
                            val isBuilt = builtWorkbenchIds.contains(station.workbenchId)
                            val isUnlocked = profile.level >= station.requiredLevel
                            WorkbenchCard(
                                station = station,
                                isBuilt = isBuilt,
                                isUnlocked = isUnlocked,
                                scale = scale,
                                onBuildClick = { onBuildWorkbenchClick(station) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkshopVerticalScrollbar(
    thumbFraction: Float,
    progress: Float,
    scale: Float,
) {
    Canvas(
        modifier = Modifier
            .width(3.dp * scale)
            .fillMaxHeight()
            .padding(vertical = 2.dp * scale)
            .testTag("workshop_grid_scrollbar"),
    ) {
        val radius = CornerRadius(size.width / 2f, size.width / 2f)
        drawRoundRect(
            color = HudIvory.copy(alpha = 0.12f),
            cornerRadius = radius,
        )
        val thumbH = (size.height * thumbFraction).coerceAtLeast(18.dp.toPx())
        val thumbTop = (size.height - thumbH) * progress
        drawRoundRect(
            color = HudIvory.copy(alpha = 0.55f),
            topLeft = Offset(0f, thumbTop),
            size = Size(size.width, thumbH),
            cornerRadius = radius,
        )
    }
}

@Composable
private fun WorkbenchCard(
    station: WorkbenchStationDef,
    isBuilt: Boolean,
    isUnlocked: Boolean,
    scale: Float,
    onBuildClick: () -> Unit,
) {
    val cardHeight = 99.dp * scale
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
            .clip(ChamferedShape(6.dp * scale))
            .testTag("workbench_card_${station.workbenchId}"),
    ) {
        Image(
            painter = painterResource(id = R.drawable.ui_wb_card_frame),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp * scale, vertical = 7.dp * scale),
            ) {
                // Top-Right Title ("نام کارگاه" or "نام کارگاه — ساخته نشده")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!isBuilt) {
                        HudCleanText(
                            text = " — ${stringResource(R.string.wb_status_not_built)}",
                            fontSize = (8.6f * scale).sp,
                            fontWeight = FontWeight.Normal,
                            color = HudIvory.copy(alpha = 0.72f),
                            layoutDirection = LayoutDirection.Rtl,
                            modifier = Modifier.testTag("workbench_not_built_${station.workbenchId}"),
                        )
                    }
                    HudCleanText(
                        text = station.titleFa,
                        fontSize = (11.2f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (!isBuilt && !isUnlocked) HudIvory.copy(alpha = 0.72f) else HudIvory,
                        layoutDirection = LayoutDirection.Rtl,
                        modifier = Modifier.testTag("workbench_title_${station.workbenchId}"),
                    )
                }

                Spacer(modifier = Modifier.height(4.dp * scale))

                // Lower Body: Left = 5 Queue Slots OR Build/Lock bar; Right = Icon + optional Level Badge
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left & Middle Content Area
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(end = 8.dp * scale),
                    ) {
                        if (isBuilt) {
                            WorkbenchQueueSlotsRow(
                                workbenchId = station.workbenchId,
                                slots = station.queueSlots,
                                scale = scale,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else if (isUnlocked) {
                            WorkbenchBuildActionButton(
                                workbenchId = station.workbenchId,
                                workbenchTitle = station.titleFa,
                                scale = scale,
                                onClick = onBuildClick,
                                modifier = Modifier.align(Alignment.BottomStart),
                            )
                        } else {
                            WorkbenchLockedBar(
                                workbenchId = station.workbenchId,
                                requiredLevel = station.requiredLevel,
                                scale = scale,
                                modifier = Modifier.align(Alignment.BottomStart),
                            )
                        }
                    }

                    // Right Info Column: Workbench Icon + Level Badge (ONLY when built)
                    Column(
                        modifier = Modifier
                            .width(68.dp * scale)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        val iconAlpha = when {
                            isBuilt -> 1f
                            isUnlocked -> 0.86f
                            else -> 0.50f
                        }
                        Image(
                            painter = painterResource(id = station.iconRes),
                            contentDescription = station.titleFa,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(0.84f)
                                .alpha(iconAlpha)
                                .testTag("workbench_icon_${station.workbenchId}"),
                        )

                        if (isBuilt) {
                            Spacer(modifier = Modifier.height(2.dp * scale))
                            Box(
                                modifier = Modifier
                                    .width(60.dp * scale)
                                    .height(13.5.dp * scale)
                                    .testTag("workbench_level_badge_${station.workbenchId}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ui_wb_badge_level),
                                    contentDescription = null,
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                HudCleanText(
                                    text = "${stringResource(R.string.wb_level_prefix)} ${toPersianDigits(station.currentLevel)}",
                                    fontSize = (7.4f * scale).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = HudIvory,
                                    layoutDirection = LayoutDirection.Rtl,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Centered vertical Box holding 5 queue slots where Slot 1 is a vertical rectangle anchored
 * next to the workbench icon and the remaining 4 square slots (~55% of Slot 1 height) align
 * cleanly to the Top edge inside that centered Box.
 */
@Composable
private fun WorkbenchQueueSlotsRow(
    workbenchId: String,
    slots: List<WorkbenchQueueSlotState>,
    scale: Float,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier.testTag("workbench_queue_box_$workbenchId"),
        contentAlignment = Alignment.CenterEnd,
    ) {
        val rawSlot1H = maxHeight * 0.96f
        val rawSlot1W = rawSlot1H * 0.65f
        val rawSquareSize = rawSlot1H * 0.55f
        val rawGap = 5.dp * scale
        val rawTotalW = rawSlot1W + rawSquareSize * 4f + rawGap * 4f
        val fitFactor = if (rawTotalW > maxWidth && rawTotalW > 0.dp) {
            (maxWidth / rawTotalW).coerceAtMost(1f)
        } else 1f

        val slot1H = rawSlot1H * fitFactor
        val slot1W = rawSlot1W * fitFactor
        val squareSize = rawSquareSize * fitFactor
        val gap = rawGap * fitFactor

        // Rendered LTR: [Slot 5, Slot 4, Slot 3, Slot 2, Slot 1] with Top vertical alignment
        // so Slot 1 sits closest to the icon on the right and Slots 2..5 extend leftward at Top.
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            for (slotIdx in 4 downTo 1) {
                val slotState = slots.getOrNull(slotIdx) ?: WorkbenchQueueSlotState()
                QueueSquareSlot(
                    workbenchId = workbenchId,
                    slotIndex = slotIdx,
                    sizeDp = squareSize,
                    slotState = slotState,
                )
            }
            val primarySlot = slots.firstOrNull() ?: WorkbenchQueueSlotState()
            QueueVerticalPrimarySlot(
                workbenchId = workbenchId,
                widthDp = slot1W,
                heightDp = slot1H,
                slotState = primarySlot,
                scale = scale,
            )
        }
    }
}

@Composable
private fun QueueVerticalPrimarySlot(
    workbenchId: String,
    widthDp: Dp,
    heightDp: Dp,
    slotState: WorkbenchQueueSlotState,
    scale: Float,
) {
    Box(
        modifier = Modifier
            .width(widthDp)
            .height(heightDp)
            .clip(ChamferedShape(3.5.dp * scale))
            .testTag("workbench_slot_0_$workbenchId"),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ui_wb_slot_vertical),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )
        if (slotState.itemId != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp * scale, vertical = 4.dp * scale),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    CharacterBackpackItemGlyph(
                        itemId = slotState.itemId,
                        iconDescription = GameItemCatalog.titleOf(slotState.itemId),
                        alpha = 0.96f,
                        modifier = Modifier.fillMaxSize(0.76f),
                    )
                }
                if (slotState.remainingSeconds != null) {
                    HudCleanText(
                        text = WorkshopCatalog.formatQueueTimerFa(slotState.remainingSeconds),
                        fontSize = (7.0f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AmberCopper,
                        layoutDirection = LayoutDirection.Ltr,
                        modifier = Modifier.testTag("workbench_slot_0_timer_$workbenchId"),
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueSquareSlot(
    workbenchId: String,
    slotIndex: Int,
    sizeDp: Dp,
    slotState: WorkbenchQueueSlotState,
) {
    // 4 square slots (~55%): display ONLY icon (no timer)
    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(ChamferedShape(3.dp))
            .testTag("workbench_slot_${slotIndex}_$workbenchId"),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ui_wb_slot_square),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )
        if (slotState.itemId != null) {
            CharacterBackpackItemGlyph(
                itemId = slotState.itemId,
                iconDescription = GameItemCatalog.titleOf(slotState.itemId),
                alpha = 0.96f,
                modifier = Modifier.fillMaxSize(0.68f),
            )
        }
    }
}

@Composable
private fun WorkbenchBuildActionButton(
    workbenchId: String,
    workbenchTitle: String,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember(workbenchId) { MutableInteractionSource() }
    val actionLabel = stringResource(R.string.wb_action_build)

    // 48.dp minimum touch target wrapper with no unclipped visual indication;
    // ripple is shared via interactionSource onto the clipped chamfered visual button below.
    Box(
        modifier = modifier
            .width(142.dp * scale)
            .height(48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = "$actionLabel $workbenchTitle",
            ) {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag("workbench_build_button_$workbenchId"),
        contentAlignment = Alignment.BottomStart,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp * scale)
                .clip(ChamferedShape(4.dp * scale))
                .indication(
                    interactionSource = interactionSource,
                    indication = ripple(color = HudIvory.copy(alpha = 0.35f)),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ui_wb_btn_build),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )
            HudCleanText(
                text = actionLabel,
                fontSize = (9.6f * scale).sp,
                fontWeight = FontWeight.SemiBold,
                color = HudIvory,
                layoutDirection = LayoutDirection.Rtl,
            )
        }
    }
}

@Composable
private fun WorkbenchLockedBar(
    workbenchId: String,
    requiredLevel: Int,
    scale: Float,
    modifier: Modifier = Modifier,
) {
    val lockText = stringResource(R.string.wb_level_required_fmt, toPersianDigits(requiredLevel))
    Box(
        modifier = modifier
            .width(142.dp * scale)
            .height(26.dp * scale)
            .clip(ChamferedShape(4.dp * scale))
            .background(Color.Transparent)
            .testTag("workbench_locked_bar_$workbenchId"),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ui_wb_bar_locked),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp * scale),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            HudCleanText(
                text = lockText,
                fontSize = (8.6f * scale).sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFF3C6C6),
                layoutDirection = LayoutDirection.Rtl,
            )
            Spacer(modifier = Modifier.width(5.dp * scale))
            Image(
                painter = painterResource(id = R.drawable.ui_icon_lock),
                contentDescription = stringResource(R.string.bp_cd_locked),
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(10.dp * scale),
            )
        }
    }
}
