package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlayerProfileDoc
import com.example.ui.components.ChamferedHudSurface
import com.example.ui.components.ChamferedShape
import com.example.ui.components.HudCleanText
import com.example.ui.theme.AmberCopper
import com.example.ui.theme.CyanEnergy
import com.example.ui.theme.HudIvory
import com.example.ui.theme.LocalGameHapticsEnabled
import com.example.ui.theme.VazirmatnFontFamily
import kotlinx.coroutines.launch

enum class ExplorerNotebookTab {
    LOGS,
    WORLD,
    GUIDE,
}

@Composable
internal fun ExplorerNotebookContent(
    profile: PlayerProfileDoc,
    notebookState: ExplorerNotebookUiState,
    onReplayPrologue: (() -> Unit)?,
    onClose: () -> Unit,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    var activeTab by remember { mutableStateOf(ExplorerNotebookTab.LOGS) }

    val initialSelectedIndex = remember(notebookState.entries) {
        notebookState.entries.indexOfFirst { it.unlocked }.takeIf { it >= 0 } ?: 0
    }
    var selectedLogIndex by remember { mutableIntStateOf(initialSelectedIndex) }
    val safeIndex = selectedLogIndex.coerceIn(0, (notebookState.entries.size - 1).coerceAtLeast(0))

    BackHandler(onBack = {
        if (activeTab != ExplorerNotebookTab.LOGS) {
            activeTab = ExplorerNotebookTab.LOGS
        } else {
            onClose()
        }
    })

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("fullscreen_explorer_notebook_page"),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_forest_menu_backdrop),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xDC080B0F), Color(0xE806080B)),
                    ),
                ),
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.Center,
        ) {
            val scale = (maxHeight / 380.dp).coerceIn(0.84f, 1.32f)

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1120.dp)
                        .padding(horizontal = 16.dp * scale, vertical = 10.dp * scale),
                ) {
                    ExplorerNotebookHeaderBar(
                        unlockedCount = notebookState.unlockedCount,
                        totalCount = notebookState.totalCount,
                        activeTab = activeTab,
                        scale = scale,
                        onSelectTab = { nextTab ->
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeTab = nextTab
                        },
                        onClose = {
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClose()
                        },
                    )

                    Spacer(modifier = Modifier.height(6.dp * scale))
                    SettingsHorizontalDiamondDivider(scale = scale)
                    Spacer(modifier = Modifier.height(8.dp * scale))

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        when (activeTab) {
                            ExplorerNotebookTab.LOGS -> ExplorerNotebookLogsTab(
                                state = notebookState,
                                selectedIndex = safeIndex,
                                scale = scale,
                                onSelectIndex = { idx ->
                                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedLogIndex = idx
                                },
                            )
                            ExplorerNotebookTab.WORLD -> ExplorerNotebookWorldTab(
                                unlockedLogs = profile.unlockedLogs.toSet(),
                                scale = scale,
                                onReplayPrologue = onReplayPrologue,
                            )
                            ExplorerNotebookTab.GUIDE -> ExplorerNotebookGuideTab(scale = scale)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExplorerNotebookHeaderBar(
    unlockedCount: Int,
    totalCount: Int,
    activeTab: ExplorerNotebookTab,
    scale: Float,
    onSelectTab: (ExplorerNotebookTab) -> Unit,
    onClose: () -> Unit,
) {
    val progress = (unlockedCount.toFloat() / totalCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp * scale),
        horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left: Back Button
        ChamferedHudSurface(
            chamfer = 5.5.dp * scale,
            fillBrush = Brush.verticalGradient(colors = listOf(Color(0xDD151C24), Color(0xEC0C1016))),
            recessedGutterColor = Color(0xCC06080B),
            outerBorderColor = HudIvory.copy(alpha = 0.28f),
            outerBorderWidth = 0.9.dp,
            innerPlateBorderColor = HudIvory.copy(alpha = 0.10f),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .height(34.dp * scale)
                .widthIn(min = 84.dp * scale)
                .clip(ChamferedShape(5.5.dp * scale))
                .clickable(
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = HudIvory.copy(alpha = 0.25f)),
                    onClick = onClose,
                )
                .testTag("close_menu_codex_button"),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(horizontal = 11.dp * scale),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_cb_close),
                        contentDescription = stringResource(R.string.cb_cd_close),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(11.dp * scale),
                    )
                    Spacer(modifier = Modifier.width(6.dp * scale))
                    HudCleanText(
                        text = stringResource(R.string.st_back),
                        fontSize = (10.2f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HudIvory,
                    )
                }
            }
        }

        // Middle: 3 Chamfered Navigation Tabs (ordered right-to-left visually in LTR Row)
        NotebookTabChip(
            label = stringResource(R.string.nb_tab_guide),
            icon = Icons.Rounded.Explore,
            selected = activeTab == ExplorerNotebookTab.GUIDE,
            scale = scale,
            testTag = "notebook_tab_guide",
            onClick = { onSelectTab(ExplorerNotebookTab.GUIDE) },
            modifier = Modifier.weight(0.95f),
        )
        NotebookTabChip(
            label = stringResource(R.string.nb_tab_world),
            icon = Icons.Rounded.Public,
            selected = activeTab == ExplorerNotebookTab.WORLD,
            scale = scale,
            testTag = "notebook_tab_world",
            onClick = { onSelectTab(ExplorerNotebookTab.WORLD) },
            modifier = Modifier.weight(1.05f),
        )
        NotebookTabChip(
            label = stringResource(
                R.string.nb_tab_logs_fmt,
                toPersianDigits(unlockedCount),
                toPersianDigits(totalCount),
            ),
            icon = Icons.Rounded.MenuBook,
            selected = activeTab == ExplorerNotebookTab.LOGS,
            scale = scale,
            testTag = "notebook_tab_logs",
            onClick = { onSelectTab(ExplorerNotebookTab.LOGS) },
            modifier = Modifier.weight(1.18f),
        )

        Spacer(modifier = Modifier.width(4.dp * scale))

        // Far Right: Icon FIRST in RTL + Title + Progress Strip
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp * scale)
                        .clip(ChamferedShape(5.dp * scale))
                        .background(Color(0xD8151C24))
                        .border(0.9.dp, AmberCopper.copy(alpha = 0.50f), ChamferedShape(5.dp * scale)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_hud_book),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(19.dp * scale),
                    )
                }
                Column(
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(2.dp * scale),
                ) {
                    HudCleanText(
                        text = stringResource(R.string.nb_title),
                        fontSize = (13.4f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        color = HudIvory,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp * scale),
                    ) {
                        HudCleanText(
                            text = stringResource(
                                R.string.nb_progress_fmt,
                                toPersianDigits(unlockedCount),
                                toPersianDigits(totalCount),
                            ),
                            fontSize = (8.5f * scale).sp,
                            fontWeight = FontWeight.Medium,
                            color = AmberCopper,
                        )
                        Box(
                            modifier = Modifier
                                .width(52.dp * scale)
                                .height(4.5.dp * scale)
                                .clip(ChamferedShape(2.dp * scale))
                                .background(Color(0xFF1A242E)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress.coerceAtLeast(0.04f))
                                    .fillMaxHeight()
                                    .background(
                                        Brush.horizontalGradient(listOf(AmberCopper, CyanEnergy)),
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotebookTabChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    scale: Float,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fillBrush = if (selected) {
        Brush.verticalGradient(colors = listOf(Color(0xEB8A521D), Color(0xF53B210B)))
    } else {
        Brush.verticalGradient(colors = listOf(Color(0xDD131B24), Color(0xEC0C1117)))
    }
    val borderColor = if (selected) AmberCopper else HudIvory.copy(alpha = 0.24f)

    ChamferedHudSurface(
        chamfer = 5.5.dp * scale,
        fillBrush = fillBrush,
        recessedGutterColor = Color(0xCC06080B),
        outerBorderColor = borderColor,
        outerBorderWidth = if (selected) 1.05.dp else 0.8.dp,
        innerPlateBorderColor = HudIvory.copy(alpha = if (selected) 0.16f else 0.06f),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(34.dp * scale)
            .clip(ChamferedShape(5.5.dp * scale))
            .clickable(
                role = Role.Tab,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = HudIvory.copy(alpha = 0.22f)),
                onClick = onClick,
            )
            .testTag(testTag),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp * scale),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) HudIvory else Color(0xFF9FB0BE),
                    modifier = Modifier.size(13.5.dp * scale),
                )
                Spacer(modifier = Modifier.width(5.dp * scale))
                HudCleanText(
                    text = label,
                    fontSize = (9.6f * scale).sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) HudIvory else Color(0xFFC2CFD9),
                )
            }
        }
    }
}

private sealed interface NotebookIndexRow {
    data class ChapterHeader(val label: String, val unlockedInAct: Boolean) : NotebookIndexRow
    data class LogRow(val index: Int, val entry: ExplorerNotebookEntry) : NotebookIndexRow
}

@Composable
private fun ExplorerNotebookLogsTab(
    state: ExplorerNotebookUiState,
    selectedIndex: Int,
    scale: Float,
    onSelectIndex: (Int) -> Unit,
) {
    val entries = state.entries
    val selectedEntry = entries.getOrNull(selectedIndex) ?: return
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val rows = remember(entries) {
        buildList {
            var currentAct = ""
            entries.forEachIndexed { idx, entry ->
                if (entry.actFa != currentAct) {
                    currentAct = entry.actFa
                    val actUnlocked = entries.any { it.actFa == currentAct && it.unlocked }
                    add(NotebookIndexRow.ChapterHeader(label = currentAct, unlockedInAct = actUnlocked))
                }
                add(NotebookIndexRow.LogRow(index = idx, entry = entry))
            }
        }
    }

    Row(modifier = Modifier.fillMaxSize()) {
        // LEFT PANE: Manuscript Reader (46%)
        ChamferedHudSurface(
            chamfer = 7.dp * scale,
            fillBrush = Brush.verticalGradient(colors = listOf(Color(0xEB101720), Color(0xF50A0E14))),
            recessedGutterColor = Color(0xCC05070A),
            outerBorderColor = HudIvory.copy(alpha = 0.28f),
            outerBorderWidth = 1.dp,
            innerPlateBorderColor = HudIvory.copy(alpha = 0.08f),
            modifier = Modifier
                .weight(0.46f)
                .fillMaxHeight()
                .testTag("notebook_reader_card"),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp * scale, vertical = 11.dp * scale),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Top Metadata Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp * scale),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp * scale),
                            ) {
                                if (selectedEntry.unlocked) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.5.dp * scale)
                                            .clip(CircleShape)
                                            .background(CyanEnergy),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = Color(0xFF7D8E9E),
                                        modifier = Modifier.size(13.dp * scale),
                                    )
                                }
                                Text(
                                    text = selectedEntry.title,
                                    style = TextStyle(
                                        fontFamily = VazirmatnFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = (12.0f * scale).sp,
                                        color = if (selectedEntry.unlocked) HudIvory else Color(0xFF9EB0C0),
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("notebook_reader_title"),
                                )
                            }

                            if (selectedEntry.unlocked) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp * scale),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = AmberCopper,
                                        modifier = Modifier.size(11.dp * scale),
                                    )
                                    HudCleanText(
                                        text = stringResource(R.string.nb_location_fmt, selectedEntry.locationFa),
                                        fontSize = (8.8f * scale).sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFFA7B8C6),
                                    )
                                }
                            } else {
                                HudCleanText(
                                    text = stringResource(R.string.nb_locked_signal),
                                    fontSize = (8.6f * scale).sp,
                                    fontWeight = FontWeight.Medium,
                                    color = AmberCopper.copy(alpha = 0.85f),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp * scale))

                        Box(
                            modifier = Modifier
                                .clip(ChamferedShape(4.dp * scale))
                                .background(if (selectedEntry.unlocked) Color(0xD8142A33) else Color(0xCC1B222A))
                                .border(
                                    0.75.dp,
                                    if (selectedEntry.unlocked) CyanEnergy.copy(alpha = 0.45f) else HudIvory.copy(alpha = 0.20f),
                                    ChamferedShape(4.dp * scale),
                                )
                                .padding(horizontal = 7.dp * scale, vertical = 3.dp * scale),
                        ) {
                            HudCleanText(
                                text = if (selectedEntry.unlocked) {
                                    "${selectedEntry.actShortFa} • کشف‌شده"
                                } else {
                                    "${selectedEntry.actShortFa} • قفل"
                                },
                                fontSize = (8.0f * scale).sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedEntry.unlocked) Color(0xFF8BE2FF) else Color(0xFF9EB0C0),
                            )
                        }
                    }

                    SettingsHorizontalDiamondDivider(scale = scale * 0.9f)

                    // Body Manuscript Plaque + Pixel Field Note
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 6.dp * scale),
                        verticalArrangement = Arrangement.spacedBy(8.dp * scale, Alignment.CenterVertically),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(ChamferedShape(5.5.dp * scale))
                                .background(Color(0xD6121A24))
                                .border(0.8.dp, HudIvory.copy(alpha = 0.14f), ChamferedShape(5.5.dp * scale))
                                .padding(horizontal = 12.dp * scale, vertical = 10.dp * scale),
                        ) {
                            Text(
                                text = if (selectedEntry.unlocked) "«${selectedEntry.displayBody}»" else selectedEntry.displayBody,
                                style = TextStyle(
                                    fontFamily = VazirmatnFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = (9.8f * scale).sp,
                                    lineHeight = (15.5f * scale).sp,
                                    color = if (selectedEntry.unlocked) HudIvory else Color(0xFFAAB9C7),
                                ),
                                modifier = Modifier.testTag("notebook_reader_body"),
                            )
                        }

                        if (selectedEntry.unlocked && !selectedEntry.pixelAnalysisFa.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(ChamferedShape(5.dp * scale))
                                    .background(Color(0xB80E151D))
                                    .border(0.7.dp, AmberCopper.copy(alpha = 0.30f), ChamferedShape(5.dp * scale))
                                    .padding(horizontal = 10.dp * scale, vertical = 7.dp * scale),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp * scale)) {
                                    HudCleanText(
                                        text = stringResource(R.string.nb_analysis_title),
                                        fontSize = (8.3f * scale).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AmberCopper,
                                    )
                                    Text(
                                        text = selectedEntry.pixelAnalysisFa,
                                        style = TextStyle(
                                            fontFamily = VazirmatnFontFamily,
                                            fontWeight = FontWeight.Normal,
                                            fontSize = (8.7f * scale).sp,
                                            lineHeight = (13.4f * scale).sp,
                                            color = Color(0xFFB3C3D1),
                                        ),
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Pager Bar (ChevronRight for Prev, ChevronLeft for Next in RTL)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val canPrev = selectedIndex > 0
                        val canNext = selectedIndex < entries.lastIndex

                        NotebookPagerButton(
                            label = stringResource(R.string.nb_prev_log),
                            icon = Icons.Rounded.ChevronRight,
                            iconFirst = true,
                            enabled = canPrev,
                            scale = scale,
                            testTag = "notebook_prev_log_button",
                            onClick = {
                                if (canPrev) {
                                    val target = selectedIndex - 1
                                    onSelectIndex(target)
                                    val rowIdx = rows.indexOfFirst { it is NotebookIndexRow.LogRow && it.index == target }
                                    if (rowIdx >= 0) coroutineScope.launch { listState.animateScrollToItem(rowIdx) }
                                }
                            },
                        )

                        HudCleanText(
                            text = stringResource(
                                R.string.nb_pager_fmt,
                                toPersianDigits(selectedIndex + 1),
                                toPersianDigits(entries.size),
                            ),
                            fontSize = (9.2f * scale).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = HudIvory.copy(alpha = 0.78f),
                        )

                        NotebookPagerButton(
                            label = stringResource(R.string.nb_next_log),
                            icon = Icons.Rounded.ChevronLeft,
                            iconFirst = false,
                            enabled = canNext,
                            scale = scale,
                            testTag = "notebook_next_log_button",
                            onClick = {
                                if (canNext) {
                                    val target = selectedIndex + 1
                                    onSelectIndex(target)
                                    val rowIdx = rows.indexOfFirst { it is NotebookIndexRow.LogRow && it.index == target }
                                    if (rowIdx >= 0) coroutineScope.launch { listState.animateScrollToItem(rowIdx) }
                                }
                            },
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(10.dp * scale))

        // RIGHT PANE: Act-Grouped Index + Slim Scrollbar (54%)
        Box(
            modifier = Modifier
                .weight(0.54f)
                .fillMaxHeight(),
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Slim Vertical Scrollbar Track (on left edge of index list)
                val firstVisible = listState.firstVisibleItemIndex
                val totalItems = rows.size.coerceAtLeast(1)
                val thumbOffsetFraction = (firstVisible.toFloat() / totalItems.toFloat()).coerceIn(0f, 0.72f)

                Box(
                    modifier = Modifier
                        .width(4.dp * scale)
                        .fillMaxHeight()
                        .padding(vertical = 4.dp * scale)
                        .clip(CircleShape)
                        .background(Color(0xFF151E28)),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (thumbOffsetFraction > 0.01f) {
                            Spacer(modifier = Modifier.weight(thumbOffsetFraction))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.28f)
                                .clip(CircleShape)
                                .background(HudIvory.copy(alpha = 0.48f)),
                        )
                        val remaining = (1f - thumbOffsetFraction - 0.28f).coerceAtLeast(0.01f)
                        Spacer(modifier = Modifier.weight(remaining))
                    }
                }

                Spacer(modifier = Modifier.width(6.dp * scale))

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("notebook_index_list"),
                    verticalArrangement = Arrangement.spacedBy(5.dp * scale),
                ) {
                    itemsIndexed(
                        items = rows,
                        key = { idx, item ->
                            when (item) {
                                is NotebookIndexRow.ChapterHeader -> "hdr_$idx"
                                is NotebookIndexRow.LogRow -> item.entry.id
                            }
                        },
                    ) { _, row ->
                        when (row) {
                            is NotebookIndexRow.ChapterHeader -> NotebookChapterHeaderRow(
                                title = row.label,
                                unlocked = row.unlockedInAct,
                                scale = scale,
                            )
                            is NotebookIndexRow.LogRow -> NotebookLogIndexItemRow(
                                entry = row.entry,
                                selected = row.index == selectedIndex,
                                scale = scale,
                                onClick = { onSelectIndex(row.index) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotebookChapterHeaderRow(
    title: String,
    unlocked: Boolean,
    scale: Float,
) {
    ChamferedHudSurface(
        chamfer = 4.dp * scale,
        fillBrush = Brush.verticalGradient(colors = listOf(Color(0xD8151E28), Color(0xE80F151D))),
        recessedGutterColor = null,
        outerBorderColor = HudIvory.copy(alpha = if (unlocked) 0.22f else 0.14f),
        outerBorderWidth = 0.75.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(25.dp * scale),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp * scale),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp * scale),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = null,
                    tint = if (unlocked) AmberCopper else Color(0xFF7B8C9C),
                    modifier = Modifier.size(12.dp * scale),
                )
                HudCleanText(
                    text = title,
                    fontSize = (9.2f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    color = if (unlocked) HudIvory else Color(0xFF9EB0C0),
                )
            }
        }
    }
}

@Composable
private fun NotebookLogIndexItemRow(
    entry: ExplorerNotebookEntry,
    selected: Boolean,
    scale: Float,
    onClick: () -> Unit,
) {
    val fillBrush = when {
        selected -> Brush.verticalGradient(colors = listOf(Color(0xEB8A521D), Color(0xF544260D)))
        entry.unlocked -> Brush.verticalGradient(colors = listOf(Color(0xD8122823), Color(0xEC0C1A17)))
        else -> Brush.verticalGradient(colors = listOf(Color(0xC811161D), Color(0xDC0B0F14)))
    }
    val borderColor = when {
        selected -> AmberCopper
        entry.unlocked -> Color(0xFF2D6A56)
        else -> HudIvory.copy(alpha = 0.14f)
    }

    ChamferedHudSurface(
        chamfer = 4.5.dp * scale,
        fillBrush = fillBrush,
        recessedGutterColor = null,
        outerBorderColor = borderColor,
        outerBorderWidth = if (selected) 1.0.dp else 0.75.dp,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .height(32.dp * scale)
            .clip(ChamferedShape(4.5.dp * scale))
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = HudIvory.copy(alpha = 0.22f)),
                onClick = onClick,
            )
            .testTag("notebook_log_row_${entry.id}"),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp * scale),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp * scale),
                ) {
                    if (entry.unlocked) {
                        Box(
                            modifier = Modifier
                                .size(15.dp * scale)
                                .clip(CircleShape)
                                .background(Color(0xFF28B47C)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = HudIvory,
                                modifier = Modifier.size(10.dp * scale),
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = Color(0xFF6B7B8A),
                            modifier = Modifier.size(12.dp * scale),
                        )
                    }

                    Text(
                        text = entry.title,
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = (9.4f * scale).sp,
                            color = if (entry.unlocked || selected) HudIvory else Color(0xFF8393A2),
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp * scale))

                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = HudIvory,
                        modifier = Modifier.size(13.dp * scale),
                    )
                } else {
                    HudCleanText(
                        text = entry.locationFa,
                        fontSize = (8.2f * scale).sp,
                        fontWeight = FontWeight.Normal,
                        color = if (entry.unlocked) Color(0xFF9EB0C0) else Color(0xFF6B7B8A),
                    )
                }
            }
        }
    }
}

@Composable
private fun NotebookPagerButton(
    label: String,
    icon: ImageVector,
    iconFirst: Boolean,
    enabled: Boolean,
    scale: Float,
    testTag: String,
    onClick: () -> Unit,
) {
    val alpha = if (enabled) 1f else 0.42f
    ChamferedHudSurface(
        chamfer = 4.5.dp * scale,
        fillBrush = Brush.verticalGradient(colors = listOf(Color(0xDD151D26), Color(0xEC0C1118))),
        recessedGutterColor = null,
        outerBorderColor = HudIvory.copy(alpha = if (enabled) 0.30f else 0.14f),
        outerBorderWidth = 0.85.dp,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(27.dp * scale)
            .widthIn(min = 90.dp * scale)
            .clip(ChamferedShape(4.5.dp * scale))
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = HudIvory.copy(alpha = 0.22f)),
                onClick = onClick,
            )
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 10.dp * scale),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (iconFirst) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = HudIvory.copy(alpha = alpha),
                    modifier = Modifier.size(14.dp * scale),
                )
                Spacer(modifier = Modifier.width(3.dp * scale))
                HudCleanText(
                    text = label,
                    fontSize = (8.8f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HudIvory.copy(alpha = alpha),
                )
            } else {
                HudCleanText(
                    text = label,
                    fontSize = (8.8f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HudIvory.copy(alpha = alpha),
                )
                Spacer(modifier = Modifier.width(3.dp * scale))
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = HudIvory.copy(alpha = alpha),
                    modifier = Modifier.size(14.dp * scale),
                )
            }
        }
    }
}
