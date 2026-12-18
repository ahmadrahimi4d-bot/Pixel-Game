package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameRepository
import com.example.data.PlayerProfileDoc
import com.example.game.StoryCatalog
import com.example.ui.components.ChamferedHudSurface
import com.example.ui.components.ChamferedShape
import com.example.ui.components.GameDustMotesLayer
import com.example.ui.components.HudCleanText
import com.example.ui.components.OrbitalPedestalLayer
import com.example.ui.components.PixelOrbitalPedestal
import com.example.ui.theme.BorderCopper
import com.example.ui.theme.CopperBright
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanEnergy
import com.example.ui.theme.HudIvory
import com.example.ui.theme.HudVipGold
import com.example.ui.theme.LocalGameHapticsEnabled
import com.example.ui.theme.VazirmatnFontFamily
import kotlin.math.roundToInt

/**
 * Stage 2 (Phase 0) Main Menu — "Forest Watchtower Gate" (دروازه‌ی دیده‌بان جنگل).
 *
 * Pure offline-first layout aligned with /docs/Main_Menu_Proposal.pdf:
 * - Unobstructed atmospheric forest & waterfall key art backdrop
 * - Minimal transparent FG Studio emblem + wordmark top-left
 * - Pixel character on orbital pedestal + Explorer status card bottom-left (no level/log/biome caps)
 * - Compact chamfered Command Panel bottom-right with primary CTA, Notebook & Settings, and local save footer
 */
@Composable
fun MainMenuScreen(
    profile: PlayerProfileDoc,
    settings: com.example.viewmodel.GameUiSettings,
    onContinueExploration: () -> Unit,
    onUpdateSettings: (com.example.viewmodel.GameUiSettings) -> Unit,
    onReplayPrologue: () -> Unit = {},
    onSignOut: (() -> Unit)? = null,
) {
    var activeSubPage by remember { mutableStateOf(GameFullScreenPage.NONE) }

    if (activeSubPage != GameFullScreenPage.NONE) {
        BackHandler { activeSubPage = GameFullScreenPage.NONE }
    }

    val safeLevel = profile.level.coerceAtLeast(1L)
    val xpNeeded = GameRepository.xpNeededForLevel(safeLevel).coerceAtLeast(1L)
    val xpRatio = (profile.xp.coerceAtLeast(0L).toFloat() / xpNeeded.toFloat()).coerceIn(0f, 1f)
    val xpPercent = (xpRatio * 100f).roundToInt().coerceIn(0, 100)
    val discoveredLogsCount = remember(profile.unlockedLogs) {
        val validIds = StoryCatalog.dataLogs.map { it.id }.toSet()
        profile.unlockedLogs.distinct().count { it in validIds }
    }
    val discoveredBiomesCount = remember(profile.repairedPortals) {
        profile.repairedPortals.distinct().size.coerceAtLeast(1)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val uiScale = minOf(maxWidth / 800.dp, maxHeight / 380.dp).coerceIn(0.84f, 1.38f)

        ForestKeyArtBackdrop(showParticles = settings.ambientParticles)

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 20.dp * uiScale, vertical = 14.dp * uiScale),
            ) {
                // Top-Left: Transparent FG Studio emblem + wordmark lockup
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .testTag("menu_studio_logo"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp * uiScale),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.fg_studio_icon),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(26.dp * uiScale),
                    )
                    Image(
                        painter = painterResource(id = R.drawable.fg_studio_text),
                        contentDescription = stringResource(R.string.splash_cd_fg_studio),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .height(13.dp * uiScale)
                            .aspectRatio(2784f / 288f),
                    )
                }

                // Top-Right: Dedicated 3D Model Review Stage shortcut
                MenuChamferedButton(
                    height = 48.dp,
                    chamfer = 6.dp * uiScale,
                    fillBrush = Brush.verticalGradient(
                        colors = listOf(Color(0xE0131C26), Color(0xEC0B1016)),
                    ),
                    outerBorderColor = CyanEnergy.copy(alpha = 0.78f),
                    innerBorderColor = HudIvory.copy(alpha = 0.16f),
                    onClick = { activeSubPage = GameFullScreenPage.MODEL_REVIEW },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("menu_model_review_button"),
                ) {
                    Canvas(modifier = Modifier.size(10.dp * uiScale)) {
                        val r = size.minDimension * 0.45f
                        val c = center
                        val diamond = Path().apply {
                            moveTo(c.x, c.y - r)
                            lineTo(c.x + r, c.y)
                            lineTo(c.x, c.y + r)
                            lineTo(c.x - r, c.y)
                            close()
                        }
                        drawPath(path = diamond, color = CyanBright)
                    }
                    Spacer(modifier = Modifier.width(7.dp * uiScale))
                    HudCleanText(
                        text = stringResource(R.string.menu_model_review),
                        fontSize = (10.2f * uiScale).sp,
                        fontWeight = FontWeight.Bold,
                        color = HudIvory,
                        layoutDirection = LayoutDirection.Rtl,
                    )
                }

                // Bottom-Left: Pixel Hero + Orbital Pedestal + Explorer Status Card
                Column(
                    modifier = Modifier.align(Alignment.BottomStart),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    MenuPixelShowcase(uiScale = uiScale)

                    Spacer(modifier = Modifier.height(5.dp * uiScale))

                    MenuExplorerStatusCard(
                        displayName = profile.displayName.ifBlank { "پیکسل" },
                        level = safeLevel,
                        xpRatio = xpRatio,
                        xpPercent = xpPercent,
                        discoveredLogsCount = discoveredLogsCount,
                        discoveredBiomesCount = discoveredBiomesCount,
                        uiScale = uiScale,
                    )
                }

                // Bottom-Right: Compact Command Panel
                MenuCommandPanel(
                    prologueSeen = profile.prologueSeen,
                    uiScale = uiScale,
                    onContinueClick = onContinueExploration,
                    onCodexClick = { activeSubPage = GameFullScreenPage.EXPLORER_NOTEBOOK },
                    onSettingsClick = { activeSubPage = GameFullScreenPage.SETTINGS },
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
            }
        }

        AnimatedVisibility(
            visible = activeSubPage != GameFullScreenPage.NONE,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            when (activeSubPage) {
                GameFullScreenPage.EXPLORER_NOTEBOOK -> FullScreenExplorerNotebookPage(
                    profile = profile,
                    onClose = { activeSubPage = GameFullScreenPage.NONE },
                    onReplayPrologue = {
                        activeSubPage = GameFullScreenPage.NONE
                        onReplayPrologue()
                    },
                )
                GameFullScreenPage.SETTINGS -> FullScreenSettingsPage(
                    profile = profile,
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                    onReplayPrologue = onReplayPrologue,
                    onSignOut = onSignOut,
                    onClose = { activeSubPage = GameFullScreenPage.NONE },
                )
                GameFullScreenPage.MODEL_REVIEW -> ModelReviewScreen(
                    initialTimeOverrideHours = settings.timeOfDayOverrideHours,
                    onClose = { activeSubPage = GameFullScreenPage.NONE },
                )
                GameFullScreenPage.CHARACTER_BACKPACK_HUB,
                GameFullScreenPage.NONE -> Unit
            }
        }
    }
}

@Composable
private fun MenuPixelShowcase(
    uiScale: Float,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "pixel_idle_float")
    val bobOffset by transition.animateFloat(
        initialValue = -1.5f,
        targetValue = 2.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pixel_bob",
    )

    val pixelSize = 132.dp * uiScale
    val pedestalWidth = 144.dp * uiScale
    val pedestalHeight = 32.dp * uiScale

    Box(
        modifier = modifier
            .width(164.dp * uiScale)
            .height(142.dp * uiScale),
        contentAlignment = Alignment.BottomCenter,
    ) {
        PixelOrbitalPedestal(
            scale = uiScale * 0.90f,
            layer = OrbitalPedestalLayer.BACK,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .width(pedestalWidth)
                .height(pedestalHeight),
        )

        Image(
            painter = painterResource(id = R.drawable.img_pixel_character),
            contentDescription = stringResource(R.string.menu_cd_pixel_character),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 11.dp * uiScale)
                .offset(y = (bobOffset * uiScale).dp)
                .size(pixelSize),
        )

        PixelOrbitalPedestal(
            scale = uiScale * 0.90f,
            layer = OrbitalPedestalLayer.FRONT,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .width(pedestalWidth)
                .height(pedestalHeight),
        )
    }
}

@Composable
private fun MenuExplorerStatusCard(
    displayName: String,
    level: Long,
    xpRatio: Float,
    xpPercent: Int,
    discoveredLogsCount: Int,
    discoveredBiomesCount: Int,
    uiScale: Float,
    modifier: Modifier = Modifier,
) {
    ChamferedHudSurface(
        chamfer = 8.dp * uiScale,
        fillColor = Color(0xEC0C1116),
        recessedGutterColor = Color(0xF2080B0F),
        outerBorderColor = BorderCopper.copy(alpha = 0.85f),
        outerBorderWidth = 1.dp,
        innerPlateBorderColor = Color(0x4FC87A45),
        innerPlateBorderWidth = 0.7.dp,
        innerInsetDp = 2.6.dp,
        cornerTicksColor = CopperBright.copy(alpha = 0.72f),
        modifier = modifier
            .width(220.dp * uiScale)
            .testTag("menu_explorer_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp * uiScale, vertical = 10.dp * uiScale),
            verticalArrangement = Arrangement.spacedBy(7.dp * uiScale),
        ) {
            // Top Row: Gold level pill (left) + Explorer name (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChamferedHudSurface(
                    chamfer = 4.dp * uiScale,
                    fillColor = Color(0xE8141A21),
                    recessedGutterColor = null,
                    outerBorderColor = HudVipGold.copy(alpha = 0.85f),
                    outerBorderWidth = 0.9.dp,
                    modifier = Modifier.testTag("menu_explorer_level"),
                ) {
                    HudCleanText(
                        text = stringResource(R.string.menu_level_fmt, toPersianDigits(level)),
                        fontSize = (9.8f * uiScale).sp,
                        fontWeight = FontWeight.Bold,
                        color = CopperBright,
                        layoutDirection = LayoutDirection.Rtl,
                        modifier = Modifier.padding(horizontal = 8.dp * uiScale, vertical = 3.dp * uiScale),
                    )
                }

                HudCleanText(
                    text = stringResource(R.string.menu_explorer_name_fmt, displayName),
                    fontSize = (11.2f * uiScale).sp,
                    fontWeight = FontWeight.Bold,
                    color = HudIvory,
                    layoutDirection = LayoutDirection.Rtl,
                    modifier = Modifier.testTag("menu_explorer_name"),
                )
            }

            // Middle Row: XP % (left) + RTL slanted Cyan XP progress bar (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp * uiScale),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HudCleanText(
                    text = stringResource(R.string.menu_xp_percent_fmt, toPersianDigits(xpPercent)),
                    fontSize = (9.6f * uiScale).sp,
                    fontWeight = FontWeight.Bold,
                    color = CyanEnergy,
                    layoutDirection = LayoutDirection.Rtl,
                    modifier = Modifier.testTag("menu_explorer_xp_percent"),
                )

                MenuRtlSlantedXpBar(
                    ratio = xpRatio,
                    uiScale = uiScale,
                    modifier = Modifier
                        .weight(1f)
                        .height(6.5.dp * uiScale)
                        .testTag("menu_explorer_xp_bar"),
                )
            }

            // Bottom Row: Discovered biomes (left) + Discovered logs (right) — spoiler-free, no caps
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HudCleanText(
                    text = stringResource(
                        R.string.menu_biomes_discovered_fmt,
                        toPersianDigits(discoveredBiomesCount),
                    ),
                    fontSize = (8.8f * uiScale).sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFC5D0DA),
                    layoutDirection = LayoutDirection.Rtl,
                    modifier = Modifier.testTag("menu_discovered_biomes"),
                )

                HudCleanText(
                    text = stringResource(
                        R.string.menu_logs_discovered_fmt,
                        toPersianDigits(discoveredLogsCount),
                    ),
                    fontSize = (8.8f * uiScale).sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFC5D0DA),
                    layoutDirection = LayoutDirection.Rtl,
                    modifier = Modifier.testTag("menu_discovered_logs"),
                )
            }
        }
    }
}

@Composable
private fun MenuRtlSlantedXpBar(
    ratio: Float,
    uiScale: Float,
    modifier: Modifier = Modifier,
) {
    val clamped = ratio.coerceIn(0f, 1f)
    Canvas(modifier = modifier) {
        val slant = (5.dp * uiScale).toPx().coerceAtMost(size.width * 0.16f)
        val trackPath = Path().apply {
            moveTo(slant, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width - slant, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(trackPath, color = Color(0xF50A1118))
        clipPath(trackPath) {
            val fillW = size.width * clamped
            if (fillW > 1f) {
                val leftX = (size.width - fillW).coerceAtLeast(0f)
                val fillPath = Path().apply {
                    moveTo((leftX + slant * 0.65f).coerceAtMost(size.width), 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width, size.height)
                    lineTo(leftX, size.height)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(CyanBright, CyanEnergy, Color(0xFF0E7490)),
                        startX = leftX,
                        endX = size.width,
                    ),
                )
                drawRect(
                    color = Color.White.copy(alpha = 0.35f),
                    topLeft = Offset(leftX, 0f),
                    size = Size(size.width - leftX, 1.dp.toPx()),
                )
            }
        }
        drawPath(
            trackPath,
            color = HudIvory.copy(alpha = 0.24f),
            style = Stroke(width = 0.75.dp.toPx()),
        )
    }
}

@Composable
private fun MenuCommandPanel(
    prologueSeen: Boolean,
    uiScale: Float,
    onContinueClick: () -> Unit,
    onCodexClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val buttonHeight = (48.dp * uiScale).coerceAtLeast(48.dp)

    ChamferedHudSurface(
        chamfer = 10.dp * uiScale,
        fillColor = Color(0xEE0C1116),
        recessedGutterColor = Color(0xF2080B0F),
        outerBorderColor = BorderCopper.copy(alpha = 0.88f),
        outerBorderWidth = 1.dp,
        innerPlateBorderColor = Color(0x4FC87A45),
        innerPlateBorderWidth = 0.75.dp,
        innerInsetDp = 2.8.dp,
        cornerTicksColor = CopperBright.copy(alpha = 0.75f),
        centerRadialHighlight = Color(0x1438BDF8),
        modifier = modifier
            .width(292.dp * uiScale)
            .testTag("menu_command_panel"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp * uiScale, vertical = 14.dp * uiScale),
            verticalArrangement = Arrangement.spacedBy(10.dp * uiScale),
        ) {
            // Game Title & Atmospheric Tagline (RTL right-aligned)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(3.dp * uiScale),
                ) {
                    Text(
                        text = stringResource(R.string.menu_game_title),
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (21.5f * uiScale).sp,
                            shadow = Shadow(
                                color = Color(0xCC000000),
                                offset = Offset(0f, 2f),
                                blurRadius = 4f,
                            ),
                        ),
                        color = HudIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("menu_game_title"),
                    )
                    Text(
                        text = stringResource(R.string.menu_game_subtitle),
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = (10.2f * uiScale).sp,
                        ),
                        color = Color(0xFFB5C4D0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Hairline divider with centered cyan diamond
            MenuHorizontalDiamondDivider(uiScale = uiScale)

            // Primary CTA Button: "آغاز ماجراجویی" or "ادامه‌ی کاوش"
            MenuChamferedButton(
                height = buttonHeight,
                chamfer = 7.dp * uiScale,
                fillBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF148577), Color(0xFF0A584F)),
                ),
                outerBorderColor = CopperBright.copy(alpha = 0.85f),
                innerBorderColor = CyanBright.copy(alpha = 0.35f),
                onClick = onContinueClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("menu_continue_button"),
            ) {
                MenuRtlPlayTriangle(
                    color = HudIvory,
                    size = 10.dp * uiScale,
                )
                Spacer(modifier = Modifier.width(8.dp * uiScale))
                HudCleanText(
                    text = stringResource(
                        if (prologueSeen) R.string.menu_continue_exploration
                        else R.string.menu_start_adventure,
                    ),
                    fontSize = (14.2f * uiScale).sp,
                    fontWeight = FontWeight.Bold,
                    color = HudIvory,
                    layoutDirection = LayoutDirection.Rtl,
                )
            }

            // Secondary 2-Column Action Row: Settings (left) + Explorer Notebook (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp * uiScale),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MenuChamferedButton(
                    height = buttonHeight,
                    chamfer = 6.dp * uiScale,
                    fillBrush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF161F28), Color(0xFF0E141B)),
                    ),
                    outerBorderColor = BorderCopper.copy(alpha = 0.72f),
                    innerBorderColor = HudIvory.copy(alpha = 0.14f),
                    onClick = onSettingsClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("menu_settings_button"),
                ) {
                    HudCleanText(
                        text = stringResource(R.string.menu_settings),
                        fontSize = (11.2f * uiScale).sp,
                        fontWeight = FontWeight.Bold,
                        color = HudIvory,
                        layoutDirection = LayoutDirection.Rtl,
                    )
                    Spacer(modifier = Modifier.width(6.dp * uiScale))
                    Image(
                        painter = painterResource(id = R.drawable.ic_hud_settings),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(13.5.dp * uiScale),
                    )
                }

                MenuChamferedButton(
                    height = buttonHeight,
                    chamfer = 6.dp * uiScale,
                    fillBrush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF161F28), Color(0xFF0E141B)),
                    ),
                    outerBorderColor = BorderCopper.copy(alpha = 0.72f),
                    innerBorderColor = HudIvory.copy(alpha = 0.14f),
                    onClick = onCodexClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("menu_codex_button"),
                ) {
                    HudCleanText(
                        text = stringResource(R.string.menu_explorer_notebook),
                        fontSize = (11.2f * uiScale).sp,
                        fontWeight = FontWeight.Bold,
                        color = HudIvory,
                        layoutDirection = LayoutDirection.Rtl,
                    )
                    Spacer(modifier = Modifier.width(6.dp * uiScale))
                    Image(
                        painter = painterResource(id = R.drawable.ic_hud_book),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(14.dp * uiScale),
                    )
                }
            }

            // Minimal Footer: Version (left) + Local Save status indicator (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = stringResource(R.string.menu_version_myket),
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = (8.8f * uiScale).sp,
                        ),
                        color = Color(0xFF9AA9B6),
                        maxLines = 1,
                        modifier = Modifier.testTag("menu_version_label"),
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp * uiScale),
                    modifier = Modifier.testTag("menu_save_status"),
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = stringResource(R.string.menu_local_save_active),
                            style = TextStyle(
                                fontFamily = VazirmatnFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = (8.8f * uiScale).sp,
                            ),
                            color = Color(0xFFB5C4D0),
                            maxLines = 1,
                        )
                    }
                    Canvas(modifier = Modifier.size(5.5.dp * uiScale)) {
                        drawCircle(color = CyanEnergy.copy(alpha = 0.35f), radius = size.minDimension * 0.5f)
                        drawCircle(color = CyanEnergy, radius = size.minDimension * 0.32f)
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuChamferedButton(
    height: Dp,
    chamfer: Dp,
    fillBrush: Brush,
    outerBorderColor: Color,
    innerBorderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 640f),
        label = "menu_btn_scale",
    )
    val haptics = LocalHapticFeedback.current
    val hapticsOn = LocalGameHapticsEnabled.current
    val shape = ChamferedShape(chamfer)

    ChamferedHudSurface(
        chamfer = chamfer,
        fillBrush = fillBrush,
        recessedGutterColor = null,
        outerBorderColor = if (pressed) CopperBright else outerBorderColor,
        outerBorderWidth = 1.dp,
        innerPlateBorderColor = innerBorderColor,
        innerPlateBorderWidth = 0.7.dp,
        modifier = modifier
            .height(height)
            .scale(scale)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = HudIvory.copy(alpha = 0.30f)),
                role = Role.Button,
                onClick = {
                    if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content()
        }
    }
}

@Composable
private fun MenuHorizontalDiamondDivider(uiScale: Float) {
    val lineColor = BorderCopper.copy(alpha = 0.55f)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(7.dp * uiScale),
    ) {
        val cy = size.height / 2f
        val cx = size.width / 2f
        val dr = 2.8.dp.toPx() * uiScale
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, lineColor),
                startX = 0f,
                endX = cx - dr * 2.5f,
            ),
            start = Offset(0f, cy),
            end = Offset(cx - dr * 2.5f, cy),
            strokeWidth = 0.9.dp.toPx(),
        )
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(lineColor, Color.Transparent),
                startX = cx + dr * 2.5f,
                endX = size.width,
            ),
            start = Offset(cx + dr * 2.5f, cy),
            end = Offset(size.width, cy),
            strokeWidth = 0.9.dp.toPx(),
        )
        val diamond = Path().apply {
            moveTo(cx, cy - dr)
            lineTo(cx + dr, cy)
            lineTo(cx, cy + dr)
            lineTo(cx - dr, cy)
            close()
        }
        drawPath(path = diamond, color = CyanEnergy)
    }
}

@Composable
private fun MenuRtlPlayTriangle(
    color: Color,
    size: Dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.14f, h * 0.50f)
            lineTo(w * 0.86f, h * 0.12f)
            lineTo(w * 0.86f, h * 0.88f)
            close()
        }
        drawPath(path = path, color = color)
    }
}

@Composable
fun ForestKeyArtBackdrop(showParticles: Boolean = true) {
    val transition = rememberInfiniteTransition(label = "backdrop_breath")
    val zoom by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "backdrop_zoom",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_forest_menu_backdrop),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .scale(zoom),
        )
        // Subtle right-side & bottom-floor atmospheric vignette keeping canopy/waterfall clear
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0x2805090D),
                            Color.Transparent,
                            Color(0x6E05090D),
                        ),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x2405090D),
                            Color.Transparent,
                            Color(0xAD05090D),
                        ),
                    ),
                ),
        )
        if (showParticles) {
            GameDustMotesLayer(
                count = 24,
                modifier = Modifier.alpha(0.75f),
            )
        }
    }
}
