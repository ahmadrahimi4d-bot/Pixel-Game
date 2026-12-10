package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.InventoryEntryDoc
import com.example.data.PlayerProfileDoc
import com.example.game.MissionCatalog
import com.example.game.MissionCategory
import com.example.game.MissionDef
import com.example.game.MissionListEntryKind
import com.example.game.MissionRewardKind
import com.example.game.MissionRewardSpec
import com.example.game.MissionStatus
import com.example.ui.components.ChamferedHudSurface
import com.example.ui.components.ChamferedShape
import com.example.ui.components.CharacterBackpackItemGlyph
import com.example.ui.components.HudCleanText
import com.example.ui.components.HudOutlinedText
import com.example.ui.components.toPersianDigits
import com.example.ui.theme.AmberCopper
import com.example.ui.theme.HudIvory
import com.example.ui.theme.LocalGameHapticsEnabled
import com.example.ui.theme.VazirmatnFontFamily
import java.util.Calendar

private enum class MissionActionKind {
    STOP_TRACKING,
    START_TRACKING,
    CLAIM_REWARD,
    CLAIMED,
}

@Composable
fun MissionsPanel(
    profile: PlayerProfileDoc,
    inventory: List<InventoryEntryDoc>,
    scale: Float,
    onToggleTrack: (missionId: String, track: Boolean) -> Unit,
    onClaimReward: (MissionDef) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeCategory by remember { mutableStateOf(MissionCategory.STORY) }

    val storyCount = remember(profile, inventory) {
        MissionCatalog.activeStoryCount(profile, inventory)
    }
    val statuses = remember(activeCategory, profile, inventory) {
        MissionCatalog.evaluateStatuses(activeCategory, profile, inventory)
    }
    val questStatuses = remember(statuses) {
        statuses.filter { it.def.kind == MissionListEntryKind.QUEST }
    }

    var selectedMissionId by remember(activeCategory) {
        val preferred = questStatuses.firstOrNull { it.def.id == profile.trackedMissionId }
            ?: questStatuses.firstOrNull { it.canClaim }
            ?: questStatuses.firstOrNull { !it.completed }
            ?: questStatuses.firstOrNull()
        mutableStateOf(preferred?.def?.id)
    }

    LaunchedEffect(statuses) {
        if (questStatuses.none { it.def.id == selectedMissionId }) {
            selectedMissionId = questStatuses.firstOrNull()?.def?.id
        }
    }

    val selectedStatus = questStatuses.firstOrNull { it.def.id == selectedMissionId }
        ?: questStatuses.firstOrNull()

    val listState = rememberLazyListState()
    val scrollMetrics by remember(statuses.size) {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount.coerceAtLeast(1)
            val visible = info.visibleItemsInfo.size.coerceAtLeast(1)
            val thumbFrac = (visible.toFloat() / total.toFloat()).coerceIn(0.28f, 1f)
            val maxFirst = (total - visible).coerceAtLeast(1)
            val progress = (listState.firstVisibleItemIndex.toFloat() / maxFirst.toFloat()).coerceIn(0f, 1f)
            thumbFrac to progress
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp * scale, vertical = 8.dp * scale)
                .testTag("missions_panel"),
        ) {
            // Top 2 Sub-Tabs Row: داستانی (X) [left] | روزانه [right]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MissionSubTabButton(
                    title = stringResource(R.string.ms_tab_story_fmt, toPersianDigits(storyCount)),
                    isActive = activeCategory == MissionCategory.STORY,
                    isStory = true,
                    scale = scale,
                    testTagName = "mission_tab_story",
                    onClick = { activeCategory = MissionCategory.STORY },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
                MissionSubTabButton(
                    title = stringResource(R.string.ms_tab_daily),
                    isActive = activeCategory == MissionCategory.DAILY,
                    isStory = false,
                    scale = scale,
                    testTagName = "mission_tab_daily",
                    onClick = { activeCategory = MissionCategory.DAILY },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }

            Spacer(modifier = Modifier.height(6.dp * scale))

            // Two-Column Body: Left = Scrollable Missions List | Right = Details + Rewards + Action
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                // LEFT COLUMN: Slim Scrollbar + Missions List
                Row(
                    modifier = Modifier
                        .weight(0.465f)
                        .fillMaxHeight(),
                ) {
                    MissionVerticalScrollbar(
                        thumbFraction = scrollMetrics.first,
                        progress = scrollMetrics.second,
                        scale = scale,
                    )

                    Spacer(modifier = Modifier.width(8.dp * scale))

                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(4.5.dp * scale),
                        contentPadding = PaddingValues(bottom = 4.dp * scale),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("mission_list"),
                    ) {
                        items(
                            items = statuses,
                            key = { it.def.id },
                        ) { status ->
                            when (status.def.kind) {
                                MissionListEntryKind.CHAPTER_HEADER -> MissionHeaderRow(
                                    title = status.def.titleFa,
                                    isSideQuestHeader = false,
                                    dailyResetText = if (activeCategory == MissionCategory.DAILY) {
                                        stringResource(R.string.ms_daily_reset_fmt, computeDailyResetCountdownFa())
                                    } else null,
                                    scale = scale,
                                )
                                MissionListEntryKind.SIDE_HEADER -> MissionHeaderRow(
                                    title = stringResource(R.string.ms_section_side_quests),
                                    isSideQuestHeader = true,
                                    dailyResetText = null,
                                    scale = scale,
                                )
                                MissionListEntryKind.QUEST -> MissionQuestRow(
                                    status = status,
                                    isSelected = status.def.id == selectedStatus?.def?.id,
                                    isTracked = status.def.id == profile.trackedMissionId,
                                    scale = scale,
                                    onClick = { selectedMissionId = status.def.id },
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp * scale))

                // RIGHT COLUMN: Details Card + Rewards + Action Button
                Column(
                    modifier = Modifier
                        .weight(0.535f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (selectedStatus != null) {
                        val isTracked = selectedStatus.def.id == profile.trackedMissionId
                        MissionDetailsCard(
                            status = selectedStatus,
                            scale = scale,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )

                        Spacer(modifier = Modifier.height(8.dp * scale))

                        // Rewards Header
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp * scale),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CardGiftcard,
                                    contentDescription = stringResource(R.string.ms_cd_rewards),
                                    tint = AmberCopper,
                                    modifier = Modifier.size(14.dp * scale),
                                )
                                HudCleanText(
                                    text = stringResource(R.string.ms_rewards_title),
                                    fontSize = (11f * scale).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = HudIvory,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(5.dp * scale))

                        // Reward Slots Row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.testTag("mission_rewards_row"),
                        ) {
                            selectedStatus.def.rewards.forEachIndexed { idx, reward ->
                                MissionRewardSlot(
                                    reward = reward,
                                    index = idx,
                                    scale = scale,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp * scale))

                        val actionKind = when {
                            selectedStatus.canClaim -> MissionActionKind.CLAIM_REWARD
                            selectedStatus.claimed -> MissionActionKind.CLAIMED
                            isTracked -> MissionActionKind.STOP_TRACKING
                            else -> MissionActionKind.START_TRACKING
                        }
                        val actionLabel = when (actionKind) {
                            MissionActionKind.CLAIM_REWARD -> stringResource(R.string.ms_action_claim)
                            MissionActionKind.CLAIMED -> stringResource(R.string.ms_action_claimed)
                            MissionActionKind.STOP_TRACKING -> stringResource(R.string.ms_action_stop_tracking)
                            MissionActionKind.START_TRACKING -> stringResource(R.string.ms_action_track)
                        }

                        MissionActionButton(
                            label = actionLabel,
                            kind = actionKind,
                            scale = scale,
                            enabled = actionKind != MissionActionKind.CLAIMED,
                            onClick = {
                                when (actionKind) {
                                    MissionActionKind.CLAIM_REWARD -> onClaimReward(selectedStatus.def)
                                    MissionActionKind.STOP_TRACKING -> onToggleTrack(selectedStatus.def.id, false)
                                    MissionActionKind.START_TRACKING -> onToggleTrack(selectedStatus.def.id, true)
                                    MissionActionKind.CLAIMED -> Unit
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MissionSubTabButton(
    title: String,
    isActive: Boolean,
    isStory: Boolean,
    scale: Float,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember(testTagName) { MutableInteractionSource() }

    val fillBrush = if (isActive) {
        Brush.verticalGradient(
            colors = listOf(Color(0xE89B5D27), Color(0xEE6F3F16), Color(0xF54C2A0D)),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color(0xCC131922), Color(0xDD0C1016)),
        )
    }
    val outerBorder = if (isActive) Color(0xFFE5AF63) else HudIvory.copy(alpha = 0.24f)
    val innerBorder = if (isActive) HudIvory.copy(alpha = 0.22f) else HudIvory.copy(alpha = 0.08f)

    // 48.dp touch wrapper with null indication + ripple clipped inside visual chamfered box
    Box(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClickLabel = title,
            ) {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(testTagName),
        contentAlignment = Alignment.Center,
    ) {
        ChamferedHudSurface(
            chamfer = 6.dp * scale,
            fillBrush = fillBrush,
            recessedGutterColor = Color(0xCC06090D),
            outerBorderColor = outerBorder,
            outerBorderWidth = if (isActive) 1.15.dp else 0.9.dp,
            innerPlateBorderColor = innerBorder,
            modifier = Modifier
                .fillMaxWidth()
                .height((37.dp * scale).coerceAtMost(48.dp))
                .clip(ChamferedShape(6.dp * scale))
                .indication(
                    interactionSource = interactionSource,
                    indication = ripple(color = HudIvory.copy(alpha = 0.30f)),
                ),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (isStory) Icons.Rounded.AutoStories else Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = if (isActive) HudIvory else HudIvory.copy(alpha = 0.60f),
                        modifier = Modifier.size(16.dp * scale),
                    )
                    Spacer(modifier = Modifier.width(6.dp * scale))
                    HudCleanText(
                        text = title,
                        fontSize = (11.8f * scale).sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isActive) HudIvory else HudIvory.copy(alpha = 0.68f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MissionVerticalScrollbar(
    thumbFraction: Float,
    progress: Float,
    scale: Float,
) {
    Canvas(
        modifier = Modifier
            .width(3.dp * scale)
            .fillMaxHeight()
            .padding(vertical = 2.dp * scale)
            .testTag("mission_list_scrollbar"),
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
private fun MissionHeaderRow(
    title: String,
    isSideQuestHeader: Boolean,
    dailyResetText: String?,
    scale: Float,
) {
    ChamferedHudSurface(
        chamfer = 4.5.dp * scale,
        fillBrush = Brush.horizontalGradient(
            colors = listOf(Color(0xE01A232D), Color(0xE8131A22)),
        ),
        recessedGutterColor = null,
        outerBorderColor = HudIvory.copy(alpha = 0.24f),
        outerBorderWidth = 0.85.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(31.5.dp * scale),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp * scale),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isSideQuestHeader) {
                    Box(
                        modifier = Modifier
                            .size(15.dp * scale)
                            .clip(CircleShape)
                            .background(HudIvory.copy(alpha = 0.90f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "!",
                            style = TextStyle(
                                fontFamily = VazirmatnFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = (10.5f * scale).sp,
                                color = Color(0xFF131A22),
                            ),
                        )
                    }
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.ic_hud_scroll),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(15.dp * scale),
                    )
                }
                Spacer(modifier = Modifier.width(7.dp * scale))
                HudCleanText(
                    text = title,
                    fontSize = (10.8f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    color = HudIvory,
                    modifier = Modifier.weight(1f),
                )
                if (dailyResetText != null) {
                    HudCleanText(
                        text = dailyResetText,
                        fontSize = (8.8f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AmberCopper,
                        modifier = Modifier.testTag("mission_daily_reset_badge"),
                    )
                }
            }
        }
    }
}

@Composable
private fun MissionQuestRow(
    status: MissionStatus,
    isSelected: Boolean,
    isTracked: Boolean,
    scale: Float,
    onClick: () -> Unit,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember(status.def.id) { MutableInteractionSource() }

    val highlighted = isSelected || isTracked
    val fillBrush = when {
        highlighted -> Brush.horizontalGradient(
            colors = listOf(Color(0xEB8D5220), Color(0xF05B3310)),
        )
        status.completed -> Brush.horizontalGradient(
            colors = listOf(Color(0xDE162E24), Color(0xE610221B)),
        )
        else -> Brush.horizontalGradient(
            colors = listOf(Color(0xD8121820), Color(0xE00C1117)),
        )
    }
    val borderColor = when {
        isSelected -> Color(0xFFE8B36A)
        isTracked -> Color(0xFFC48B44)
        status.completed -> Color(0xFF34785A)
        else -> HudIvory.copy(alpha = 0.18f)
    }
    val textColor = when {
        highlighted -> HudIvory
        status.completed -> Color(0xFF9DE3BE)
        else -> HudIvory.copy(alpha = 0.88f)
    }

    val shape = ChamferedShape(4.5.dp * scale)
    ChamferedHudSurface(
        chamfer = 4.5.dp * scale,
        fillBrush = fillBrush,
        recessedGutterColor = null,
        outerBorderColor = borderColor,
        outerBorderWidth = if (isSelected) 1.15.dp else 0.8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(31.5.dp * scale)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = HudIvory.copy(alpha = 0.25f)),
                role = Role.Button,
                onClickLabel = status.def.titleFa,
            ) {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag("mission_row_${status.def.id}"),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp * scale),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (status.completed) {
                    Box(
                        modifier = Modifier
                            .size(14.dp * scale)
                            .clip(CircleShape)
                            .background(Color(0xFF3DBE7C))
                            .testTag("mission_check_${status.def.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_cb_check),
                            contentDescription = stringResource(R.string.ms_cd_completed),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(9.dp * scale),
                        )
                    }
                    Spacer(modifier = Modifier.width(7.dp * scale))
                }
                HudCleanText(
                    text = status.def.titleFa,
                    fontSize = (10.5f * scale).sp,
                    fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                    color = textColor,
                    modifier = Modifier.weight(1f),
                )
                if (isTracked) {
                    Box(
                        modifier = Modifier
                            .size(20.dp * scale)
                            .clip(CircleShape)
                            .background(Color(0x40000000))
                            .testTag("mission_eye_${status.def.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = stringResource(R.string.ms_cd_tracking_active),
                            tint = HudIvory,
                            modifier = Modifier.size(12.5.dp * scale),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MissionDetailsCard(
    status: MissionStatus,
    scale: Float,
    modifier: Modifier = Modifier,
) {
    val bodyScroll = rememberScrollState()
    ChamferedHudSurface(
        chamfer = 7.dp * scale,
        fillBrush = Brush.verticalGradient(
            colors = listOf(Color(0xE810161E), Color(0xF20A0E14)),
        ),
        recessedGutterColor = Color(0xCC05070A),
        outerBorderColor = HudIvory.copy(alpha = 0.28f),
        outerBorderWidth = 1.dp,
        innerPlateBorderColor = HudIvory.copy(alpha = 0.09f),
        modifier = modifier.testTag("mission_details_card"),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp * scale, vertical = 10.dp * scale)
                    .verticalScroll(bodyScroll),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp * scale),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = if (status.completed) Color(0xFF4CD38E) else AmberCopper,
                        modifier = Modifier.size(16.dp * scale),
                    )
                    HudCleanText(
                        text = status.def.titleFa,
                        fontSize = (12.2f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        color = HudIvory,
                        modifier = Modifier.testTag("mission_details_title"),
                    )
                }

                Spacer(modifier = Modifier.height(3.dp * scale))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp * scale),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = stringResource(R.string.ms_cd_location),
                        tint = Color(0xFFA7B8C6),
                        modifier = Modifier.size(12.dp * scale),
                    )
                    HudCleanText(
                        text = status.def.locationFa,
                        fontSize = (9.4f * scale).sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFA7B8C6),
                        modifier = Modifier.testTag("mission_details_location"),
                    )
                }

                Spacer(modifier = Modifier.height(6.dp * scale))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(HudIvory.copy(alpha = 0.12f)),
                )
                Spacer(modifier = Modifier.height(6.dp * scale))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HudCleanText(
                        text = "• ${status.def.objectiveFa}",
                        fontSize = (10.2f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HudIvory,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp * scale))
                    HudCleanText(
                        text = "${toPersianDigits(status.currentCount.toInt())} / ${toPersianDigits(status.def.targetCount.toInt())}",
                        fontSize = (10.5f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        color = if (status.completed) Color(0xFF4CD38E) else AmberCopper,
                        layoutDirection = LayoutDirection.Ltr,
                        modifier = Modifier.testTag("mission_details_progress"),
                    )
                }

                Spacer(modifier = Modifier.height(5.dp * scale))

                Text(
                    text = status.def.narrativeFa,
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = (9.6f * scale).sp,
                        lineHeight = (14.5f * scale).sp,
                        color = HudIvory.copy(alpha = 0.80f),
                    ),
                    modifier = Modifier.testTag("mission_details_narrative"),
                )

                Spacer(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.height(6.dp * scale))

                Text(
                    text = status.def.tipFa,
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = (9.1f * scale).sp,
                        lineHeight = (13.5f * scale).sp,
                        color = Color(0xFFE6C38E),
                    ),
                    modifier = Modifier.testTag("mission_details_tip"),
                )
            }
        }
    }
}

@Composable
private fun MissionRewardSlot(
    reward: MissionRewardSpec,
    index: Int,
    scale: Float,
) {
    Box(
        modifier = Modifier
            .size(50.dp * scale)
            .clip(ChamferedShape(5.dp * scale))
            .testTag("mission_reward_slot_$index"),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ui_cb_slot_unlocked),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )
        when (reward.kind) {
            MissionRewardKind.COINS -> Image(
                painter = painterResource(id = R.drawable.ic_coin_fg_silver),
                contentDescription = reward.labelFa,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .padding(bottom = 4.dp * scale)
                    .size(23.5.dp * scale),
            )
            MissionRewardKind.XP -> Box(
                modifier = Modifier
                    .padding(bottom = 4.dp * scale)
                    .size(24.dp * scale)
                    .clip(ChamferedShape(4.dp * scale))
                    .background(HudIvory.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "XP",
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = (10.5f * scale).sp,
                        color = HudIvory,
                    ),
                )
            }
            MissionRewardKind.ITEM -> CharacterBackpackItemGlyph(
                itemId = reward.itemId ?: "stone_spear",
                iconDescription = reward.labelFa,
                alpha = 0.96f,
                modifier = Modifier
                    .padding(bottom = 4.dp * scale)
                    .size(24.dp * scale),
            )
        }

        HudOutlinedText(
            text = toPersianDigits(reward.amount.toInt()),
            style = TextStyle(
                fontFamily = VazirmatnFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (9f * scale).sp,
            ),
            color = HudIvory,
            outlineWidthDp = 0.85.dp * scale,
            layoutDirection = LayoutDirection.Ltr,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 9.dp * scale, bottom = 6.dp * scale),
        )
    }
}

@Composable
private fun MissionActionButton(
    label: String,
    kind: MissionActionKind,
    scale: Float,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember(kind) { MutableInteractionSource() }

    val fillBrush = when (kind) {
        MissionActionKind.STOP_TRACKING -> Brush.verticalGradient(
            colors = listOf(Color(0xEE4A202B), Color(0xF52C1219)),
        )
        MissionActionKind.START_TRACKING -> Brush.verticalGradient(
            colors = listOf(Color(0xEE22303D), Color(0xF5141D26)),
        )
        MissionActionKind.CLAIM_REWARD -> Brush.verticalGradient(
            colors = listOf(Color(0xE8328151), Color(0xF217492B)),
        )
        MissionActionKind.CLAIMED -> Brush.verticalGradient(
            colors = listOf(Color(0xCC182721), Color(0xDC111B17)),
        )
    }
    val borderColor = when (kind) {
        MissionActionKind.STOP_TRACKING -> Color(0xFFA04C5E)
        MissionActionKind.START_TRACKING -> Color(0xFF7291AD)
        MissionActionKind.CLAIM_REWARD -> Color(0xFF5FC78B)
        MissionActionKind.CLAIMED -> Color(0xFF34785A)
    }
    val textColor = if (kind == MissionActionKind.CLAIMED) Color(0xFF9DE3BE) else HudIvory

    val visualShape = ChamferedShape(5.dp * scale)
    // 48.dp touch target outer Box with indication = null; clipped ripple lives inside inner visual Box.
    Box(
        modifier = Modifier
            .width(160.dp * scale)
            .height(48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClickLabel = label,
            ) {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag("mission_action_button"),
        contentAlignment = Alignment.Center,
    ) {
        ChamferedHudSurface(
            chamfer = 5.dp * scale,
            fillBrush = fillBrush,
            recessedGutterColor = null,
            outerBorderColor = borderColor,
            outerBorderWidth = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height((29.dp * scale).coerceAtMost(48.dp))
                .clip(visualShape)
                .then(
                    if (enabled) {
                        Modifier.indication(
                            interactionSource = interactionSource,
                            indication = ripple(color = HudIvory.copy(alpha = 0.35f)),
                        )
                    } else Modifier
                ),
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                HudCleanText(
                    text = label,
                    fontSize = (10.2f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor,
                )
            }
        }
    }
}

private fun computeDailyResetCountdownFa(): String {
    val now = Calendar.getInstance()
    val elapsedSecs = now.get(Calendar.HOUR_OF_DAY) * 3600 +
        now.get(Calendar.MINUTE) * 60 +
        now.get(Calendar.SECOND)
    val remaining = (24 * 3600 - elapsedSecs).coerceAtLeast(1)
    val h = remaining / 3600
    val m = (remaining % 3600) / 60
    val s = remaining % 60
    val raw = "%02d:%02d:%02d".format(h, m, s)
    return buildString(raw.length) {
        for (ch in raw) {
            append(if (ch in '0'..'9') ('۰' + (ch - '0')) else ch)
        }
    }
}
