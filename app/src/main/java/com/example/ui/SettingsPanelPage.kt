package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.scene3d.RealTimeDayNightCycle
import com.example.ui.components.ChamferedHudSurface
import com.example.ui.components.ChamferedShape
import com.example.ui.components.HudCleanText
import com.example.ui.theme.AmberCopper
import com.example.ui.theme.CyanEnergy
import com.example.ui.theme.HudIvory
import com.example.ui.theme.LocalGameHapticsEnabled
import com.example.ui.theme.VazirmatnFontFamily
import kotlin.math.roundToInt

private const val HUD_OPACITY_MIN = 0.45f
private const val HUD_OPACITY_MAX = 1.0f

@Composable
internal fun SettingsPanelContent(
    controller: GameSettingsController,
) {
    val state = controller.state
    val actions = controller.actions
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current

    BackHandler(onBack = actions.onClose)

    val screenTitle = if (state.isAccountMode) {
        stringResource(R.string.st_title_account)
    } else {
        stringResource(R.string.st_title_basic)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("fullscreen_settings_page"),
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
                        colors = listOf(Color(0xDE080B0F), Color(0xED06080B)),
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
                    SettingsTopHeaderBar(
                        title = screenTitle,
                        subtitle = stringResource(R.string.st_subtitle),
                        scale = scale,
                        onClose = {
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            actions.onClose()
                        },
                    )

                    Spacer(modifier = Modifier.height(6.dp * scale))
                    SettingsHorizontalDiamondDivider(scale = scale)
                    Spacer(modifier = Modifier.height(8.dp * scale))

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        SettingsAccountColumn(
                            state = state,
                            actions = actions,
                            scale = scale,
                            hapticsEnabled = hapticsEnabled,
                            modifier = Modifier
                                .weight(0.44f)
                                .fillMaxHeight(),
                        )

                        Spacer(modifier = Modifier.width(12.dp * scale))

                        SettingsDisplayColumn(
                            state = state,
                            actions = actions,
                            scale = scale,
                            hapticsEnabled = hapticsEnabled,
                            modifier = Modifier
                                .weight(0.56f)
                                .fillMaxHeight(),
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp * scale))

                    SettingsBottomUtilityBar(
                        scale = scale,
                        onResetDefaults = {
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            actions.onResetDefaults()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsTopHeaderBar(
    title: String,
    subtitle: String,
    scale: Float,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp * scale),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val backLabel = stringResource(R.string.st_back)
        ChamferedHudSurface(
            chamfer = 5.5.dp * scale,
            fillBrush = Brush.verticalGradient(
                colors = listOf(Color(0xDD151C24), Color(0xEC0C1016)),
            ),
            recessedGutterColor = Color(0xCC06080B),
            outerBorderColor = HudIvory.copy(alpha = 0.28f),
            outerBorderWidth = 0.9.dp,
            innerPlateBorderColor = HudIvory.copy(alpha = 0.10f),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .height(32.dp * scale)
                .widthIn(min = 86.dp * scale)
                .clip(ChamferedShape(5.5.dp * scale))
                .clickable(
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = HudIvory.copy(alpha = 0.25f)),
                    onClick = onClose,
                )
                .testTag("close_settings_button"),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(horizontal = 12.dp * scale),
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
                        text = backLabel,
                        fontSize = (10.2f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HudIvory,
                    )
                }
            }
        }

        // Far-right edge in RTL: gear badge FIRST, then right-aligned title & subtitle
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp * scale),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp * scale)
                        .clip(ChamferedShape(5.dp * scale))
                        .background(Color(0xD8151C24))
                        .border(
                            width = 0.9.dp,
                            color = AmberCopper.copy(alpha = 0.55f),
                            shape = ChamferedShape(5.dp * scale),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_hud_settings),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(18.dp * scale),
                    )
                }
                Column(horizontalAlignment = Alignment.Start) {
                    HudCleanText(
                        text = title,
                        fontSize = (13.4f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        color = HudIvory,
                    )
                    HudCleanText(
                        text = subtitle,
                        fontSize = (8.6f * scale).sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFFA7B8C6),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsAccountColumn(
    state: GameSettingsScreenState,
    actions: GameSettingsActions,
    scale: Float,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val hasSessionActions = actions.onReturnToMainMenu != null || actions.onSignOut != null

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp * scale),
    ) {
        SettingsSectionHeader(
            title = stringResource(R.string.st_section_account),
            accentColor = CyanEnergy,
            scale = scale,
        )

        // Explorer Profile Card
        ChamferedHudSurface(
            chamfer = 6.5.dp * scale,
            fillBrush = Brush.verticalGradient(colors = listOf(Color(0xEA121A24), Color(0xF50B1016))),
            recessedGutterColor = Color(0xCC05070A),
            outerBorderColor = HudIvory.copy(alpha = 0.28f),
            outerBorderWidth = 0.95.dp,
            innerPlateBorderColor = HudIvory.copy(alpha = 0.08f),
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (hasSessionActions) 0.36f else 0.45f),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp * scale, vertical = 9.dp * scale),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp * scale),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp * scale)
                            .clip(ChamferedShape(5.dp * scale))
                            .background(Color(0xFF17222D))
                            .border(0.9.dp, AmberCopper.copy(alpha = 0.55f), ChamferedShape(5.dp * scale)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_pixel_character),
                            contentDescription = stringResource(R.string.cb_cd_pixel_character),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(35.dp * scale),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp * scale),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HudCleanText(
                                text = state.displayName.ifBlank { stringResource(R.string.app_name) },
                                fontSize = (11.6f * scale).sp,
                                fontWeight = FontWeight.Bold,
                                color = HudIvory,
                            )
                            SettingsSyncStatusPill(isAccountMode = state.isAccountMode, scale = scale)
                        }
                        HudCleanText(
                            text = stringResource(
                                R.string.st_profile_stats_fmt,
                                toPersianDigits(state.level),
                                toPersianDigits(state.unlockedLogsCount),
                                toPersianDigits(state.totalLogsCount),
                            ),
                            fontSize = (8.6f * scale).sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFFA7B8C6),
                        )
                    }
                }
            }
        }

        // Prologue Archive Card
        ChamferedHudSurface(
            chamfer = 6.5.dp * scale,
            fillBrush = Brush.verticalGradient(colors = listOf(Color(0xEA121A24), Color(0xF50B1016))),
            recessedGutterColor = Color(0xCC05070A),
            outerBorderColor = HudIvory.copy(alpha = 0.24f),
            outerBorderWidth = 0.9.dp,
            innerPlateBorderColor = HudIvory.copy(alpha = 0.08f),
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (hasSessionActions) 0.41f else 0.55f),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp * scale, vertical = 9.dp * scale),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.5.dp * scale)) {
                        HudCleanText(
                            text = stringResource(R.string.st_prologue_title),
                            fontSize = (10.4f * scale).sp,
                            fontWeight = FontWeight.Bold,
                            color = HudIvory,
                        )
                        Text(
                            text = stringResource(R.string.st_prologue_desc),
                            style = TextStyle(
                                fontFamily = VazirmatnFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = (8.3f * scale).sp,
                                lineHeight = (12.2f * scale).sp,
                                color = Color(0xFFA7B8C6),
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    SettingsActionButton(
                        label = stringResource(R.string.st_prologue_replay),
                        icon = Icons.Rounded.PlayArrow,
                        fillColors = listOf(Color(0xEE18313A), Color(0xF5102128)),
                        borderColor = CyanEnergy.copy(alpha = 0.55f),
                        scale = scale,
                        testTag = "settings_replay_prologue_button",
                        onClick = {
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            actions.onReplayPrologue()
                        },
                    )
                }
            }
        }

        // Conditional Session Actions Box (shown when in-game or signed-in)
        if (hasSessionActions) {
            ChamferedHudSurface(
                chamfer = 6.5.dp * scale,
                fillBrush = Brush.verticalGradient(colors = listOf(Color(0xEA121A24), Color(0xF50B1016))),
                recessedGutterColor = null,
                outerBorderColor = HudIvory.copy(alpha = 0.22f),
                outerBorderWidth = 0.85.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.23f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp * scale, vertical = 6.dp * scale),
                    horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    actions.onSignOut?.let { signOut ->
                        SettingsActionButton(
                            label = stringResource(R.string.st_sign_out),
                            icon = Icons.AutoMirrored.Rounded.Logout,
                            fillColors = listOf(Color(0xEE3C1B24), Color(0xF5261017)),
                            borderColor = Color(0xFF964758),
                            scale = scale,
                            testTag = "settings_sign_out_button",
                            onClick = {
                                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                signOut()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    actions.onReturnToMainMenu?.let { returnMenu ->
                        SettingsActionButton(
                            label = stringResource(R.string.st_return_main_menu),
                            icon = Icons.Rounded.Home,
                            fillColors = listOf(Color(0xEE1D2A36), Color(0xF5121B24)),
                            borderColor = Color(0xFF6B89A4),
                            scale = scale,
                            testTag = "settings_return_main_menu_button",
                            onClick = {
                                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                returnMenu()
                            },
                            modifier = Modifier.weight(1.12f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSyncStatusPill(
    isAccountMode: Boolean,
    scale: Float,
) {
    val bgColor = if (isAccountMode) Color(0xD813262E) else Color(0xFF231C12)
    val borderColor = if (isAccountMode) CyanEnergy.copy(alpha = 0.50f) else AmberCopper.copy(alpha = 0.55f)
    val textColor = if (isAccountMode) Color(0xFF8BD8F2) else AmberCopper
    val icon = if (isAccountMode) Icons.Rounded.CloudDone else Icons.Rounded.Lock
    val text = stringResource(if (isAccountMode) R.string.st_cloud_sync else R.string.st_local_save)

    Box(
        modifier = Modifier
            .clip(ChamferedShape(3.5.dp * scale))
            .background(bgColor)
            .border(0.75.dp, borderColor, ChamferedShape(3.5.dp * scale))
            .padding(horizontal = 6.dp * scale, vertical = 2.dp * scale)
            .testTag("settings_profile_sync_badge"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp * scale),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(10.dp * scale),
            )
            HudCleanText(
                text = text,
                fontSize = (7.8f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
            )
        }
    }
}

@Composable
private fun SettingsDisplayColumn(
    state: GameSettingsScreenState,
    actions: GameSettingsActions,
    scale: Float,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp * scale),
    ) {
        SettingsSectionHeader(
            title = stringResource(R.string.st_section_display),
            accentColor = AmberCopper,
            scale = scale,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(7.dp * scale),
        ) {
            // Card 1: HUD Opacity Slider
            ChamferedHudSurface(
                chamfer = 6.5.dp * scale,
                fillBrush = Brush.verticalGradient(colors = listOf(Color(0xEA121A24), Color(0xF50B1016))),
                recessedGutterColor = Color(0xCC05070A),
                outerBorderColor = HudIvory.copy(alpha = 0.28f),
                outerBorderWidth = 0.95.dp,
                innerPlateBorderColor = HudIvory.copy(alpha = 0.08f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp * scale),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 13.dp * scale, vertical = 8.dp * scale),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp * scale),
                        ) {
                            SettingsCardIconSlot(icon = Icons.Rounded.Opacity, scale = scale)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.5.dp * scale),
                            ) {
                                HudCleanText(
                                    text = stringResource(R.string.st_hud_opacity_title),
                                    fontSize = (10.4f * scale).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = HudIvory,
                                )
                                Text(
                                    text = stringResource(R.string.st_hud_opacity_desc),
                                    style = TextStyle(
                                        fontFamily = VazirmatnFontFamily,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = (8.2f * scale).sp,
                                        color = Color(0xFFA7B8C6),
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(ChamferedShape(4.dp * scale))
                                    .background(Color(0xD8281D12))
                                    .border(0.8.dp, AmberCopper.copy(alpha = 0.65f), ChamferedShape(4.dp * scale))
                                    .padding(horizontal = 8.dp * scale, vertical = 2.5.dp * scale)
                                    .testTag("settings_hud_opacity_value"),
                            ) {
                                HudCleanText(
                                    text = "${toPersianDigits(state.hudOpacityPercent)}٪",
                                    fontSize = (9.5f * scale).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberCopper,
                                )
                            }
                        }

                        ChamferedHudOpacitySlider(
                            hudOpacity = state.hudOpacity,
                            scale = scale,
                            onValueChange = actions.onChangeHudOpacity,
                        )
                    }
                }
            }

            // Card 2: Haptics Toggle
            SettingsToggleCard(
                icon = Icons.Rounded.Vibration,
                title = stringResource(R.string.st_haptics_title),
                desc = stringResource(R.string.st_haptics_desc),
                checked = state.hapticsEnabled,
                scale = scale,
                switchTestTag = "settings_haptics_switch",
                onToggle = { next ->
                    if (next) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    actions.onToggleHaptics(next)
                },
                modifier = Modifier.height(60.dp * scale),
            )

            // Card 3: Ambient Particles Toggle
            SettingsToggleCard(
                icon = Icons.Rounded.AutoAwesome,
                title = stringResource(R.string.st_particles_title),
                desc = stringResource(R.string.st_particles_desc),
                checked = state.ambientParticles,
                scale = scale,
                switchTestTag = "settings_particles_switch",
                onToggle = { next ->
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    actions.onToggleAmbientParticles(next)
                },
                modifier = Modifier.height(60.dp * scale),
            )

            // Card 4 (Temporary Dev Test): Real-Time Day/Night Override Slider
            SettingsTempTimePreviewCard(
                overrideHours = state.timeOfDayOverrideHours,
                scale = scale,
                onChangeHours = actions.onChangeTimeOfDayOverride,
            )
        }
    }
}

@Composable
private fun SettingsTempTimePreviewCard(
    overrideHours: Float?,
    scale: Float,
    onChangeHours: (Float?) -> Unit,
) {
    val activeHours = RealTimeDayNightCycle.resolveHour(overrideHours)
    val phase = RealTimeDayNightCycle.phaseForHour(activeHours)
    val formattedClock = RealTimeDayNightCycle.formatPersianClock(activeHours)
    val normalizedTarget = (activeHours / 23.95f).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = normalizedTarget,
        animationSpec = tween(90),
        label = "temp_time_fraction",
    )
    var trackWidthPx by remember { mutableIntStateOf(1) }
    val sliderDesc = stringResource(R.string.st_time_preview_title)

    fun hoursFromX(xPx: Float): Float {
        val ratio = (xPx / trackWidthPx.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        return ((ratio * 23.95f * 4f).roundToInt() / 4f).coerceIn(0f, 23.75f)
    }

    ChamferedHudSurface(
        chamfer = 6.5.dp * scale,
        fillBrush = Brush.verticalGradient(colors = listOf(Color(0xEA121A24), Color(0xF50B1016))),
        recessedGutterColor = Color(0xCC05070A),
        outerBorderColor = CyanEnergy.copy(alpha = 0.34f),
        outerBorderWidth = 0.95.dp,
        innerPlateBorderColor = HudIvory.copy(alpha = 0.08f),
        modifier = Modifier
            .fillMaxWidth()
            .height(94.dp * scale)
            .testTag("settings_temp_time_card"),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 13.dp * scale, vertical = 8.dp * scale),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp * scale),
                ) {
                    SettingsCardIconSlot(icon = Icons.Rounded.WbTwilight, scale = scale)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.5.dp * scale),
                    ) {
                        HudCleanText(
                            text = stringResource(R.string.st_time_preview_title),
                            fontSize = (10.1f * scale).sp,
                            fontWeight = FontWeight.Bold,
                            color = HudIvory,
                        )
                        Text(
                            text = stringResource(R.string.st_time_preview_desc),
                            style = TextStyle(
                                fontFamily = VazirmatnFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = (7.9f * scale).sp,
                                color = Color(0xFFA7B8C6),
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp * scale),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (overrideHours != null) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(22.dp * scale)
                                    .clip(ChamferedShape(4.dp * scale))
                                    .background(Color(0xD8152931))
                                    .border(0.75.dp, CyanEnergy.copy(alpha = 0.65f), ChamferedShape(4.dp * scale))
                                    .clickable { onChangeHours(null) }
                                    .padding(horizontal = 7.dp * scale)
                                    .testTag("settings_temp_time_reset_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                HudCleanText(
                                    text = stringResource(R.string.st_time_preview_reset),
                                    fontSize = (7.6f * scale).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CyanEnergy,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(ChamferedShape(4.dp * scale))
                                .background(Color(0xD816232D))
                                .border(0.8.dp, CyanEnergy.copy(alpha = 0.55f), ChamferedShape(4.dp * scale))
                                .padding(horizontal = 7.dp * scale, vertical = 2.5.dp * scale)
                                .testTag("settings_temp_time_value"),
                        ) {
                            HudCleanText(
                                text = "$formattedClock · ${phase.labelFa}",
                                fontSize = (8.3f * scale).sp,
                                fontWeight = FontWeight.Bold,
                                color = CyanEnergy,
                            )
                        }
                    }
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp * scale),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(24.dp * scale)
                                .minimumInteractiveComponentSize()
                                .onSizeChanged { trackWidthPx = it.width }
                                .pointerInput(Unit) {
                                    detectTapGestures { offset ->
                                        onChangeHours(hoursFromX(offset.x))
                                    }
                                }
                                .pointerInput(Unit) {
                                    detectHorizontalDragGestures { change, _ ->
                                        change.consume()
                                        onChangeHours(hoursFromX(change.position.x))
                                    }
                                }
                                .semantics {
                                    contentDescription = sliderDesc
                                    setProgress { target ->
                                        onChangeHours(target.coerceIn(0f, 23.75f))
                                        true
                                    }
                                }
                                .testTag("settings_temp_time_slider"),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp * scale)
                                    .clip(ChamferedShape(2.5.dp * scale))
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color(0xFF102038), // Night
                                                Color(0xFFF3B16E), // Dawn
                                                Color(0xFF69C6D8), // Day
                                                Color(0xFFE07F45), // Dusk
                                                Color(0xFF102038), // Night
                                            ),
                                        ),
                                    )
                                    .border(0.7.dp, HudIvory.copy(alpha = 0.22f), ChamferedShape(2.5.dp * scale)),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (animatedFraction > 0.02f) {
                                    Spacer(modifier = Modifier.weight(animatedFraction.coerceIn(0.02f, 0.98f)))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(16.dp * scale)
                                        .clip(ChamferedShape(3.5.dp * scale))
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(Color(0xFF7BE9F6), Color(0xFF28899B)),
                                            ),
                                        )
                                        .border(1.dp, HudIvory, ChamferedShape(3.5.dp * scale)),
                                )
                                if (animatedFraction < 0.98f) {
                                    Spacer(modifier = Modifier.weight((1f - animatedFraction).coerceIn(0.02f, 0.98f)))
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HudCleanText("۰۰:۰۰", (7.2f * scale).sp, FontWeight.Medium, HudIvory.copy(alpha = 0.48f))
                            HudCleanText("۰۶:۰۰ طلوع", (7.2f * scale).sp, FontWeight.Medium, HudIvory.copy(alpha = 0.48f))
                            HudCleanText("۱۲:۰۰ ظهر", (7.2f * scale).sp, FontWeight.Medium, HudIvory.copy(alpha = 0.48f))
                            HudCleanText("۱۸:۰۰ غروب", (7.2f * scale).sp, FontWeight.Medium, HudIvory.copy(alpha = 0.48f))
                            HudCleanText("۲۴:۰۰", (7.2f * scale).sp, FontWeight.Medium, HudIvory.copy(alpha = 0.48f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsBottomUtilityBar(
    scale: Float,
    onResetDefaults: () -> Unit,
) {
    ChamferedHudSurface(
        chamfer = 5.dp * scale,
        fillBrush = Brush.verticalGradient(colors = listOf(Color(0xCE10161F), Color(0xDC0A0E14))),
        recessedGutterColor = null,
        outerBorderColor = HudIvory.copy(alpha = 0.16f),
        outerBorderWidth = 0.75.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp * scale),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp * scale),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
                ) {
                    HudCleanText(
                        text = "FG Studio",
                        fontSize = (8.4f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        color = AmberCopper.copy(alpha = 0.90f),
                    )
                    Box(
                        modifier = Modifier
                            .size(width = 1.dp, height = 11.dp * scale)
                            .background(HudIvory.copy(alpha = 0.18f)),
                    )
                    HudCleanText(
                        text = stringResource(R.string.st_studio_footer),
                        fontSize = (8.3f * scale).sp,
                        fontWeight = FontWeight.Medium,
                        color = HudIvory.copy(alpha = 0.72f),
                    )
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp * scale),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp * scale),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF6CD39D),
                            modifier = Modifier.size(11.dp * scale),
                        )
                        HudCleanText(
                            text = stringResource(R.string.st_auto_save_active),
                            fontSize = (8.2f * scale).sp,
                            fontWeight = FontWeight.Medium,
                            color = HudIvory.copy(alpha = 0.68f),
                        )
                    }

                    val resetLabel = stringResource(R.string.st_reset_defaults)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(24.dp * scale)
                            .clip(ChamferedShape(4.dp * scale))
                            .background(Color(0xEE18202A))
                            .border(0.8.dp, HudIvory.copy(alpha = 0.30f), ChamferedShape(4.dp * scale))
                            .clickable(
                                role = Role.Button,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = HudIvory.copy(alpha = 0.25f)),
                                onClick = onResetDefaults,
                            )
                            .padding(horizontal = 10.dp * scale)
                            .testTag("settings_reset_defaults_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp * scale),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                tint = HudIvory,
                                modifier = Modifier.size(12.dp * scale),
                            )
                            HudCleanText(
                                text = resetLabel,
                                fontSize = (8.5f * scale).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = HudIvory,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(
    title: String,
    accentColor: Color,
    scale: Float,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp * scale),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp * scale),
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp * scale)
                    .height(12.dp * scale)
                    .clip(ChamferedShape(1.dp * scale))
                    .background(accentColor),
            )
            HudCleanText(
                text = title,
                fontSize = (10.2f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = HudIvory,
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(0.75.dp)
                    .background(HudIvory.copy(alpha = 0.14f)),
            )
        }
    }
}

@Composable
private fun SettingsCardIconSlot(icon: ImageVector, scale: Float) {
    Box(
        modifier = Modifier
            .size(32.dp * scale)
            .clip(ChamferedShape(4.5.dp * scale))
            .background(Color(0xFF151E28))
            .border(0.75.dp, HudIvory.copy(alpha = 0.22f), ChamferedShape(4.5.dp * scale)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = HudIvory,
            modifier = Modifier.size(16.5.dp * scale),
        )
    }
}

@Composable
private fun SettingsToggleCard(
    icon: ImageVector,
    title: String,
    desc: String,
    checked: Boolean,
    scale: Float,
    switchTestTag: String,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    ChamferedHudSurface(
        chamfer = 6.5.dp * scale,
        fillBrush = Brush.verticalGradient(colors = listOf(Color(0xEA121A24), Color(0xF50B1016))),
        recessedGutterColor = Color(0xCC05070A),
        outerBorderColor = HudIvory.copy(alpha = 0.26f),
        outerBorderWidth = 0.9.dp,
        innerPlateBorderColor = HudIvory.copy(alpha = 0.08f),
        modifier = modifier
            .fillMaxWidth()
            .clip(ChamferedShape(6.5.dp * scale))
            .clickable(
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = HudIvory.copy(alpha = 0.15f)),
                onClick = { onToggle(!checked) },
            )
            .testTag(switchTestTag),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 13.dp * scale, vertical = 8.dp * scale),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp * scale),
            ) {
                SettingsCardIconSlot(icon = icon, scale = scale)

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp * scale),
                ) {
                    HudCleanText(
                        text = title,
                        fontSize = (10.3f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        color = HudIvory,
                    )
                    Text(
                        text = desc,
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = (8.1f * scale).sp,
                            lineHeight = (11.6f * scale).sp,
                            color = Color(0xFFA7B8C6),
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                ChamferedToggleSwitch(checked = checked, scale = scale)
            }
        }
    }
}

@Composable
private fun ChamferedToggleSwitch(
    checked: Boolean,
    scale: Float,
) {
    val bgColor by animateColorAsState(
        targetValue = if (checked) Color(0xFF102821) else Color(0xFF11161D),
        animationSpec = tween(180),
        label = "switch_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) Color(0xFF47B881) else HudIvory.copy(alpha = 0.22f),
        animationSpec = tween(180),
        label = "switch_border",
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier
                .width(74.dp * scale)
                .height(25.dp * scale)
                .clip(ChamferedShape(4.5.dp * scale))
                .background(bgColor)
                .border(0.85.dp, borderColor, ChamferedShape(4.5.dp * scale))
                .padding(horizontal = 3.5.dp * scale),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (checked) {
                HudCleanText(
                    text = stringResource(R.string.st_switch_on),
                    fontSize = (8.0f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFB3E6CB),
                    modifier = Modifier.padding(start = 5.dp * scale),
                )
                Box(
                    modifier = Modifier
                        .size(width = 21.dp * scale, height = 18.dp * scale)
                        .clip(ChamferedShape(3.dp * scale))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF47C58B), Color(0xFF238258)),
                            ),
                        )
                        .border(0.7.dp, HudIvory.copy(alpha = 0.55f), ChamferedShape(3.dp * scale)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(width = 21.dp * scale, height = 18.dp * scale)
                        .clip(ChamferedShape(3.dp * scale))
                        .background(Color(0xFF29323C))
                        .border(0.7.dp, HudIvory.copy(alpha = 0.24f), ChamferedShape(3.dp * scale)),
                )
                HudCleanText(
                    text = stringResource(R.string.st_switch_off),
                    fontSize = (7.9f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HudIvory.copy(alpha = 0.55f),
                    modifier = Modifier.padding(end = 3.5.dp * scale),
                )
            }
        }
    }
}

@Composable
private fun ChamferedHudOpacitySlider(
    hudOpacity: Float,
    scale: Float,
    onValueChange: (Float) -> Unit,
) {
    val normalizedTarget = ((hudOpacity - HUD_OPACITY_MIN) / (HUD_OPACITY_MAX - HUD_OPACITY_MIN)).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = normalizedTarget,
        animationSpec = tween(90),
        label = "hud_opacity_fraction",
    )
    var trackWidthPx by remember { mutableIntStateOf(1) }
    val sliderDesc = stringResource(R.string.st_hud_opacity_title)

    fun opacityFromX(xPx: Float): Float {
        val ratio = (xPx / trackWidthPx.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        val raw = HUD_OPACITY_MIN + ratio * (HUD_OPACITY_MAX - HUD_OPACITY_MIN)
        return ((raw * 100f).roundToInt() / 100f).coerceIn(HUD_OPACITY_MIN, HUD_OPACITY_MAX)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(3.dp * scale),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp * scale)
                    .minimumInteractiveComponentSize()
                    .onSizeChanged { trackWidthPx = it.width }
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            onValueChange(opacityFromX(offset.x))
                        }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            onValueChange(opacityFromX(change.position.x))
                        }
                    }
                    .semantics {
                        contentDescription = sliderDesc
                        setProgress { target ->
                            val clamped = target.coerceIn(HUD_OPACITY_MIN, HUD_OPACITY_MAX)
                            onValueChange(clamped)
                            true
                        }
                    }
                    .testTag("settings_hud_opacity_slider"),
                contentAlignment = Alignment.CenterStart,
            ) {
                // Track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp * scale)
                        .clip(ChamferedShape(2.5.dp * scale))
                        .background(Color(0xFF0C1117))
                        .border(0.7.dp, HudIvory.copy(alpha = 0.20f), ChamferedShape(2.5.dp * scale)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedFraction.coerceIn(0.03f, 1f))
                            .fillMaxHeight()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(AmberCopper, Color(0xFF68B6C8)),
                                ),
                            ),
                    )
                }

                // Thumb
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (animatedFraction > 0.02f) {
                        Spacer(modifier = Modifier.weight(animatedFraction.coerceIn(0.02f, 0.98f)))
                    }
                    Box(
                        modifier = Modifier
                            .size(16.dp * scale)
                            .clip(ChamferedShape(3.5.dp * scale))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFFF6C46D), Color(0xFFB87324)),
                                ),
                            )
                            .border(1.dp, HudIvory, ChamferedShape(3.5.dp * scale)),
                    )
                    if (animatedFraction < 0.98f) {
                        Spacer(modifier = Modifier.weight((1f - animatedFraction).coerceIn(0.02f, 0.98f)))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HudCleanText(
                    text = "۴۵٪",
                    fontSize = (7.4f * scale).sp,
                    fontWeight = FontWeight.Medium,
                    color = HudIvory.copy(alpha = 0.48f),
                )
                HudCleanText(
                    text = "۷۵٪",
                    fontSize = (7.4f * scale).sp,
                    fontWeight = FontWeight.Medium,
                    color = HudIvory.copy(alpha = 0.36f),
                )
                HudCleanText(
                    text = "۱۰۰٪",
                    fontSize = (7.4f * scale).sp,
                    fontWeight = FontWeight.Medium,
                    color = HudIvory.copy(alpha = 0.48f),
                )
            }
        }
    }
}

@Composable
private fun SettingsActionButton(
    label: String,
    icon: ImageVector,
    fillColors: List<Color>,
    borderColor: Color,
    scale: Float,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChamferedHudSurface(
        chamfer = 5.dp * scale,
        fillBrush = Brush.verticalGradient(colors = fillColors),
        recessedGutterColor = null,
        outerBorderColor = borderColor,
        outerBorderWidth = 0.9.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(29.dp * scale)
            .clip(ChamferedShape(5.dp * scale))
            .clickable(
                role = Role.Button,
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
                    tint = HudIvory,
                    modifier = Modifier.size(13.5.dp * scale),
                )
                Spacer(modifier = Modifier.width(5.dp * scale))
                HudCleanText(
                    text = label,
                    fontSize = (8.9f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HudIvory,
                )
            }
        }
    }
}

@Composable
internal fun SettingsHorizontalDiamondDivider(scale: Float) {
    val lineColor = HudIvory.copy(alpha = 0.28f)
    val diamondColor = HudIvory.copy(alpha = 0.85f)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp * scale),
    ) {
        val cy = size.height / 2f
        val cx = size.width / 2f
        val dr = 2.6.dp.toPx()
        drawLine(color = lineColor, start = Offset(0f, cy), end = Offset(cx - dr * 2f, cy), strokeWidth = 1.dp.toPx())
        drawLine(color = lineColor, start = Offset(cx + dr * 2f, cy), end = Offset(size.width, cy), strokeWidth = 1.dp.toPx())
        val path = Path().apply {
            moveTo(cx, cy - dr)
            lineTo(cx + dr, cy)
            lineTo(cx, cy + dr)
            lineTo(cx - dr, cy)
            close()
        }
        drawPath(path = path, color = diamondColor)
    }
}

internal fun toPersianDigits(number: Number): String {
    val digits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    return number.toString().map { ch ->
        if (ch in '0'..'9') digits[ch - '0'] else ch
    }.joinToString("")
}
