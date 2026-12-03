package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AmberCopper
import com.example.ui.theme.CopperBright
import com.example.ui.theme.CyanEnergy
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.LocalGameHapticsEnabled
import com.example.ui.theme.ObsidianForest
import com.example.ui.theme.OilGold
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

class ChamferedShape(private val cornerCut: Dp = 12.dp) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val cut = with(density) { cornerCut.toPx() }.coerceAtMost(size.minDimension * 0.45f)
        val path = Path().apply {
            moveTo(cut, 0f)
            lineTo(size.width - cut, 0f)
            lineTo(size.width, cut)
            lineTo(size.width, size.height - cut)
            lineTo(size.width - cut, size.height)
            lineTo(cut, size.height)
            lineTo(0f, size.height - cut)
            lineTo(0f, cut)
            close()
        }
        return Outline.Generic(path)
    }
}

enum class TexturedButtonStyle {
    EMERALD,
    COPPER,
}

/**
 * Hand-painted PNG plaque button (`ui_btn_emerald` / `ui_btn_copper`) locked to its exact natural
 * aspect ratio (560:252 / 560:245) so copper scrollwork and crystal facets are never stretched.
 */
@Composable
fun GameTexturedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: TexturedButtonStyle = TexturedButtonStyle.EMERALD,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 620f),
        label = "tex_btn_scale",
    )
    val haptics = LocalHapticFeedback.current
    val hapticsOn = LocalGameHapticsEnabled.current

    val plateRes = if (style == TexturedButtonStyle.EMERALD) {
        R.drawable.ui_btn_emerald
    } else {
        R.drawable.ui_btn_copper
    }
    val naturalRatio = if (style == TexturedButtonStyle.EMERALD) {
        560f / 252f
    } else {
        560f / 245f
    }

    val brightnessFilter = remember(pressed, enabled) {
        when {
            !enabled -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.25f) })
            pressed -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.16f, 0f, 0f, 0f, 10f,
                        0f, 1.16f, 0f, 0f, 10f,
                        0f, 0f, 1.16f, 0f, 10f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
            else -> null
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(naturalRatio)
            .scale(scale)
            .defaultMinSize(minHeight = 48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = {
                    if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        val innerHPad = (maxWidth * 0.14f).coerceAtLeast(12.dp)
        val innerVPad = (maxHeight * 0.14f).coerceAtLeast(4.dp)
        Image(
            painter = painterResource(id = plateRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            colorFilter = brightnessFilter,
            modifier = Modifier.fillMaxSize(),
        )
        CompositionLocalProvider(
            LocalContentColor provides if (enabled) IvoryCream else Color(0xFF94A3B8),
            LocalTextStyle provides MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                shadow = Shadow(
                    color = ObsidianForest.copy(alpha = 0.94f),
                    offset = Offset(0f, 2f),
                    blurRadius = 4f,
                ),
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = innerHPad, vertical = innerVPad),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

/**
 * Hand-painted RPG toggle switch backed directly by `ui_switch_on` and `ui_switch_off` textures
 * at their natural aspect ratios.
 */
@Composable
fun GameImageToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    switchHeight: Dp = 26.dp,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 620f),
        label = "img_switch_scale",
    )
    val haptics = LocalHapticFeedback.current
    val hapticsOn = LocalGameHapticsEnabled.current

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 82.dp, minHeight = 48.dp)
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(!checked)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(
            targetState = checked,
            animationSpec = tween(durationMillis = 160),
            label = "switch_texture",
        ) { isOn ->
            Image(
                painter = painterResource(
                    id = if (isOn) R.drawable.ui_switch_on else R.drawable.ui_switch_off
                ),
                contentDescription = if (isOn) "روشن" else "خاموش",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(switchHeight)
                    .aspectRatio(469f / 150f),
            )
        }
    }
}

/**
 * Hand-painted bronze & crystal slider using `ui_slider_track` and `ui_slider_knob`.
 */
@Composable
fun GameImageSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    modifier: Modifier = Modifier,
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val trackBmp = ImageBitmap.imageResource(id = R.drawable.ui_slider_track)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxWidth()
                .height(34.dp)
                .pointerInput(valueRange) {
                    detectTapGestures { offset ->
                        val nextFrac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + nextFrac * span)
                    }
                }
                .pointerInput(valueRange) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val nextFrac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + nextFrac * span)
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            val knobSize = 28.dp
            val usableTrackWidth = (maxWidth - knobSize).coerceAtLeast(1.dp)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .padding(horizontal = 4.dp)
                    .drawBehind {
                        drawThreeSliceHorizontal(
                            bmp = trackBmp,
                            capSrcWidth = 54,
                        )
                        val padX = size.height * 0.42f
                        val innerW = (size.width - padX * 2f).coerceAtLeast(1f)
                        val fillW = innerW * fraction
                        if (fillW > 2f) {
                            drawRoundRect(
                                brush = Brush.horizontalGradient(listOf(EmeraldGlow, CyanEnergy)),
                                topLeft = Offset(padX, size.height * 0.30f),
                                size = Size(fillW, size.height * 0.40f),
                                cornerRadius = CornerRadius(4f, 4f),
                            )
                        }
                    },
            )

            Image(
                painter = painterResource(id = R.drawable.ui_slider_knob),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .offset(x = usableTrackWidth * fraction)
                    .size(knobSize),
            )
        }
    }
}

/**
 * Animated painted Memory Crystal medallion loader (zero geometric Compose Canvas drawings).
 */
@Composable
fun GamePulseLoader(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val infinite = rememberInfiniteTransition(label = "pulse_crystal_loader")
    val pulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "loader_scale",
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ui_medallion_frame),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Image(
            painter = painterResource(id = R.drawable.ui_icon_save),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize(0.54f)
                .scale(pulse),
        )
    }
}

/**
 * Hand-painted standalone circular action medallion (`ui_hud_attack`, `ui_hud_dash`, `ui_hud_shield`,
 * `ui_hud_lamp`, `ui_hud_medallion_tools`, `ui_hud_medallion_close`, `ui_hud_medallion_home`,
 * `ui_hud_medallion_codex`) with squash feedback, radial cooldown arc, and optional gestures.
 */
@Composable
fun GameImageMedallion(
    @DrawableRes drawableRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 54.dp,
    isActive: Boolean = false,
    cooldownProgress: Float = 0f,
    onTap: () -> Unit = {},
    onLongPress: (() -> Unit)? = null,
    onPressHoldChange: ((Boolean) -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressedState by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressedState || isActive) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.54f, stiffness = 660f),
        label = "medallion_scale",
    )
    val haptics = LocalHapticFeedback.current
    val hapticsOn = LocalGameHapticsEnabled.current

    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val currentOnPressHoldChange by rememberUpdatedState(onPressHoldChange)

    val gestureModifier = if (onLongPress != null || onPressHoldChange != null) {
        Modifier.pointerInput(onLongPress != null, onPressHoldChange != null) {
            detectTapGestures(
                onPress = {
                    currentOnPressHoldChange?.invoke(true)
                    tryAwaitRelease()
                    currentOnPressHoldChange?.invoke(false)
                },
                onTap = {
                    if (currentOnPressHoldChange == null) {
                        if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        currentOnTap()
                    }
                },
                onLongPress = {
                    val lp = currentOnLongPress
                    if (lp != null) {
                        if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        lp.invoke()
                    }
                },
            )
        }
    } else {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                currentOnTap()
            },
        )
    }

    val activeFilter = remember(isActive, pressedState) {
        if (isActive || pressedState) {
            ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.18f, 0f, 0f, 0f, 12f,
                        0f, 1.18f, 0f, 0f, 12f,
                        0f, 0f, 1.18f, 0f, 12f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
        } else null
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .scale(scale)
            .then(gestureModifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                colorFilter = activeFilter,
                modifier = Modifier.fillMaxSize(),
            )
            if (cooldownProgress > 0.01f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = ObsidianForest.copy(alpha = 0.72f),
                        startAngle = -90f,
                        sweepAngle = 360f * cooldownProgress.coerceIn(0f, 1f),
                        useCenter = true,
                    )
                }
            }
        }
    }
}

/**
 * Ancient Mossy Stone & Cyan Rune Window (`ui_panel_codex`, 1280x691) locked to its exact natural
 * aspect ratio so corner rune stones and copper clasps never stretch.
 */
@Composable
fun GameCodexWindowFrame(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1280f / 691f)
            .clickable(enabled = false) {},
    ) {
        val hPad = maxWidth * 0.105f
        val topPad = maxHeight * 0.170f
        val bottomPad = maxHeight * 0.185f + 6.dp
        Image(
            painter = painterResource(id = R.drawable.ui_panel_codex),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = hPad, end = hPad, top = topPad, bottom = bottomPad)
                .clipToBounds(),
            content = content,
        )
    }
}

/**
 * Widescreen Hammered Copper & Steel Settings Console (`ui_panel_settings_wide`, 1280x695,
 * cavity X=[5.3%..94.6%], Y=[9.1%..89.8%]) locked to its exact natural aspect ratio.
 */
@Composable
fun GameSettingsWindowFrame(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1280f / 695f)
            .clickable(enabled = false) {},
    ) {
        val hPad = maxWidth * 0.085f
        val vPad = maxHeight * 0.125f
        Image(
            painter = painterResource(id = R.drawable.ui_panel_settings_wide),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = hPad, vertical = vPad),
            content = content,
        )
    }
}

/**
 * Settings Grid Slot Plate (`ui_settings_slot`, 900x295, cavity X=[2.3%..97.6%], Y=[7.5%..92.2%])
 * locked strictly to its natural 3.05:1 aspect ratio (ZERO stretching).
 */
@Composable
fun GameSettingsSlotCard(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier.aspectRatio(900f / 295f),
    ) {
        val hPad = maxWidth * 0.06f
        val vPad = maxHeight * 0.135f
        Image(
            painter = painterResource(id = R.drawable.ui_settings_slot),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = hPad, vertical = vPad),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

/**
 * Wide Sleek Prologue Subtitle & Banner Plaque (`ui_panel_prologue_subtitle`, 1252x257,
 * cavity X=[1.9%..97.9%], Y=[9.7%..88.3%]) locked strictly to its natural 4.87:1 aspect ratio.
 */
@Composable
fun GamePrologueSubtitlePlaque(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier.aspectRatio(1252f / 257f),
    ) {
        val hPad = maxWidth * 0.055f
        val vPad = maxHeight * 0.15f
        Image(
            painter = painterResource(id = R.drawable.ui_panel_prologue_subtitle),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = hPad, vertical = vPad),
            contentAlignment = contentAlignment,
            content = content,
        )
    }
}

/**
 * Sculpted Codex Lore Row Plate (`ui_panel_row`, 1185x281, cavity X=[4.3%..89.1%], Y=[18.5%..81.1%])
 * locked strictly to its natural 4.22:1 aspect ratio (ZERO stretching).
 */
@Composable
fun GameImageRowPlate(
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1185f / 281f)
            .alpha(if (dimmed) 0.72f else 1f),
    ) {
        val hPad = maxWidth * 0.07f
        val vPad = maxHeight * 0.21f
        Image(
            painter = painterResource(id = R.drawable.ui_panel_row),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = hPad, vertical = vPad),
            contentAlignment = Alignment.CenterStart,
            content = content,
        )
    }
}

/**
 * Weathered Oak & Riveted Leather/Bronze Backpack Frame (`ui_panel_inventory`, 1280x673)
 * locked to its natural 1.902:1 aspect ratio so inventory never looks like Settings.
 */
@Composable
fun GameInventoryWindowFrame(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1280f / 673f)
            .clickable(enabled = false) {},
    ) {
        val hPad = maxWidth * 0.072f
        val vPad = maxHeight * 0.132f
        Image(
            painter = painterResource(id = R.drawable.ui_panel_inventory),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = hPad, vertical = vPad)
                .clipToBounds(),
            content = content,
        )
    }
}

/**
 * Carved Mossy Stone & Wrought Copper Workbench Frame (`ui_panel_workshop`, 1280x684)
 * locked to its natural 1.871:1 aspect ratio for crafting & workshop repair.
 */
@Composable
fun GameWorkshopWindowFrame(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1280f / 684f)
            .clickable(enabled = false) {},
    ) {
        val hPad = maxWidth * 0.078f
        val vPad = maxHeight * 0.140f
        Image(
            painter = painterResource(id = R.drawable.ui_panel_workshop),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = hPad, vertical = vPad)
                .clipToBounds(),
            content = content,
        )
    }
}

/**
 * Ancient Carved Slate & Owl-Feather Brass Quests Window (`ui_panel_quests`, 1280x714)
 * locked strictly to its natural 1.7927:1 aspect ratio for HooHoo's Sanctuary & 4 Quests.
 */
@Composable
fun GameQuestsWindowFrame(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1280f / 714f)
            .clickable(enabled = false) {},
    ) {
        val hPad = maxWidth * 0.100f
        val topPad = maxHeight * 0.175f
        val bottomPad = maxHeight * 0.190f
        Image(
            painter = painterResource(id = R.drawable.ui_panel_quests),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = hPad, end = hPad, top = topPad, bottom = bottomPad)
                .clipToBounds(),
            content = content,
        )
    }
}

/**
 * Hand-painted square bronze & obsidian inventory slot (`ui_inventory_slot`, 256x256).
 */
@Composable
fun GameInventorySlotTile(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    equipped: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val tint = remember(selected, equipped) {
        when {
            selected -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.18f, 0f, 0f, 0f, 8f,
                        0f, 1.32f, 0f, 0f, 16f,
                        0f, 0f, 1.42f, 0f, 24f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
            equipped -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.05f, 0f, 0f, 0f, 0f,
                        0f, 1.25f, 0f, 0f, 14f,
                        0f, 0f, 1.12f, 0f, 8f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
            else -> null
        }
    }
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base },
        contentAlignment = Alignment.Center,
    ) {
        val pad = maxWidth * 0.14f
        Image(
            painter = painterResource(id = R.drawable.ui_inventory_slot),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            colorFilter = tint,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

/**
 * Character Panel sculpted stone/copper frame (`ui_panel_char_frame`, 651x893)
 * with centered top nameplate title and calibrated interior cavity.
 */
@Composable
fun GameCharacterPanelFrame(
    titleFa: String,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(651f / 893f)
            .clickable(enabled = false) {},
    ) {
        val w = maxWidth
        val h = maxHeight
        Image(
            painter = painterResource(id = R.drawable.ui_panel_char_frame),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .offset(x = w * 0.20f, y = h * 0.073f)
                .size(width = w * 0.60f, height = h * 0.068f),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = titleFa,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    shadow = Shadow(ObsidianForest, Offset(0f, 1.5f), 3f),
                ),
                color = IvoryCream,
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier
                .offset(x = w * 0.115f, y = h * 0.208f)
                .size(width = w * 0.770f, height = h * 0.690f)
                .clipToBounds(),
            content = content,
        )
    }
}

/**
 * Backpack Panel sculpted copper/stone frame (`ui_panel_bag_frame`, 641x871)
 * with centered top nameplate title and calibrated interior cavity.
 */
@Composable
fun GameBackpackPanelFrame(
    titleFa: String,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(641f / 871f)
            .clickable(enabled = false) {},
    ) {
        val w = maxWidth
        val h = maxHeight
        Image(
            painter = painterResource(id = R.drawable.ui_panel_bag_frame),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .offset(x = w * 0.22f, y = h * 0.014f)
                .size(width = w * 0.56f, height = h * 0.054f),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = titleFa,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    shadow = Shadow(ObsidianForest, Offset(0f, 1.5f), 3f),
                ),
                color = IvoryCream,
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier
                .offset(x = w * 0.108f, y = h * 0.152f)
                .size(width = w * 0.784f, height = h * 0.752f)
                .clipToBounds(),
            content = content,
        )
    }
}

/**
 * Carcass Loot Panel sculpted frame (`ui_panel_loot_frame`, 698x924) with centered top nameplate
 * title and calibrated interior cavity.
 */
@Composable
fun GameLootPanelFrame(
    titleFa: String,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(698f / 924f)
            .clickable(enabled = false) {},
    ) {
        val w = maxWidth
        val h = maxHeight
        Image(
            painter = painterResource(id = R.drawable.ui_panel_loot_frame),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .offset(x = w * 0.22f, y = h * 0.054f)
                .size(width = w * 0.56f, height = h * 0.068f),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = titleFa,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    shadow = Shadow(ObsidianForest, Offset(0f, 1.5f), 3f),
                ),
                color = IvoryCream,
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier
                .offset(x = w * 0.105f, y = h * 0.212f)
                .size(width = w * 0.790f, height = h * 0.692f)
                .clipToBounds(),
            content = content,
        )
    }
}

/**
 * Full-width 9-sliced Weathered Oak & Riveted Leather Survival Hub Window (`ui_panel_inventory`, 1280x673).
 * Preserves sharp unstretched leather corner buckles at any landscape aspect ratio while giving maximum
 * interior workspace (Westland Survival hub style).
 */
@Composable
fun GameSurvivalHubWindowFrame(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    closeTestTag: String = "inventory_close_button",
    content: @Composable BoxScope.() -> Unit,
) {
    val frameBmp = ImageBitmap.imageResource(id = R.drawable.ui_panel_inventory)
    val density = LocalDensity.current
    val capDstPx = remember(density) { with(density) { 50.dp.toPx() } }

    Box(
        modifier = modifier.clickable(enabled = false) {},
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawNineSlice(
                        bmp = frameBmp,
                        capXSrc = 136,
                        capYSrc = 116,
                        capDstSizePx = capDstPx,
                    )
                }
                .padding(horizontal = 28.dp, vertical = 22.dp)
                .clipToBounds(),
            content = content,
        )

        GameImageMedallion(
            drawableRes = R.drawable.ui_hud_medallion_close,
            contentDescription = "بستن",
            size = 42.dp,
            onTap = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 6.dp, y = (-6).dp)
                .testTag(closeTestTag),
        )
    }
}

/**
 * 9-sliced Sculpted Bronze & Slate Inset Plate (`ui_settings_slot`, 900x295) for inspector cards,
 * capacity panels, and requirement strips without Material cards/borders.
 */
@Composable
fun GamePaintedInsetPlate(
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val plateBmp = ImageBitmap.imageResource(id = R.drawable.ui_settings_slot)
    val density = LocalDensity.current
    val capDstPx = remember(density) { with(density) { 14.dp.toPx() } }

    Box(
        modifier = modifier
            .alpha(if (dimmed) 0.72f else 1f)
            .drawBehind {
                drawNineSlice(
                    bmp = plateBmp,
                    capXSrc = 46,
                    capYSrc = 46,
                    capDstSizePx = capDstPx,
                )
            }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = contentAlignment,
        content = content,
    )
}

/**
 * Bespoke Build & Crafting Menu Window (`ui_panel_build_menu`, 1333x695) with top-left circular crest,
 * sculpted title plaque, top-right diamond close socket, left main grid cavity, and right detail cavity.
 */
@Composable
fun GameBuildMenuWindowFrame(
    titleFa: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    badgeContent: @Composable BoxScope.() -> Unit = {},
    leftMainContent: @Composable BoxScope.() -> Unit,
    rightDetailContent: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val closePressed by interactionSource.collectIsPressedAsState()
    val closeScale by animateFloatAsState(
        targetValue = if (closePressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 640f),
        label = "build_close_scale",
    )

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1333f / 695f)
            .clickable(enabled = false) {},
    ) {
        val w = maxWidth
        val h = maxHeight

        Image(
            painter = painterResource(id = R.drawable.ui_panel_build_menu),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )

        // Top-Left Circular Workshop Emblem
        Box(
            modifier = Modifier
                .offset(x = w * 0.056f, y = h * 0.048f)
                .size(width = w * 0.116f, height = h * 0.234f),
            contentAlignment = Alignment.Center,
            content = badgeContent,
        )

        // Header Title Plaque
        Box(
            modifier = Modifier
                .offset(x = w * 0.200f, y = h * 0.095f)
                .size(width = w * 0.330f, height = h * 0.125f),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = titleFa,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    shadow = Shadow(ObsidianForest, Offset(0f, 1.5f), 3f),
                ),
                color = IvoryCream,
                maxLines = 1,
            )
        }

        // Top-Right Diamond Close Button Socket (min 48dp touch target)
        Box(
            modifier = Modifier
                .offset(x = w * 0.840f, y = h * 0.058f)
                .size(width = w * 0.104f, height = h * 0.214f)
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .scale(closeScale)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClose,
                )
                .testTag("workshop_close_button"),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ui_icon_close),
                contentDescription = "بستن",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(0.42f),
            )
        }

        // Left Main Cavity (Category Sidebar + 3-Col Grid)
        Box(
            modifier = Modifier
                .offset(x = w * 0.088f, y = h * 0.278f)
                .size(width = w * 0.500f, height = h * 0.602f)
                .clipToBounds(),
            content = leftMainContent,
        )

        // Right Detail Cavity (Preview + Info + Costs + Build CTA)
        Box(
            modifier = Modifier
                .offset(x = w * 0.638f, y = h * 0.278f)
                .size(width = w * 0.275f, height = h * 0.602f)
                .clipToBounds(),
            content = rightDetailContent,
        )
    }
}

/**
 * Dark forged bronze square slot tile (`ui_slot_dark_bronze`, 204x204) supporting selection,
 * equipped highlight, drag-drop hover highlight, and locked states without Material borders.
 */
@Composable
fun GameDarkBronzeSlotTile(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    equipped: Boolean = false,
    dropHighlighted: Boolean = false,
    dimmed: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val tint = remember(selected, equipped, dropHighlighted, dimmed) {
        when {
            dropHighlighted -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.05f, 0f, 0f, 0f, 10f,
                        0f, 1.48f, 0f, 0f, 28f,
                        0f, 0f, 1.38f, 0f, 24f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
            selected -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.26f, 0f, 0f, 0f, 14f,
                        0f, 1.24f, 0f, 0f, 10f,
                        0f, 0f, 1.05f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
            equipped -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.02f, 0f, 0f, 0f, 4f,
                        0f, 1.26f, 0f, 0f, 14f,
                        0f, 0f, 1.22f, 0f, 12f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
            dimmed -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.35f) })
            else -> null
        }
    }
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base },
        contentAlignment = Alignment.Center,
    ) {
        val pad = maxWidth * 0.11f
        Image(
            painter = painterResource(id = R.drawable.ui_slot_dark_bronze),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            colorFilter = tint,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

/**
 * Three-slice sculpted horizontal tab/pill plaque backed by `ui_panel_prologue_subtitle` (1252x257)
 * so metal corner rivets never stretch or squish at any aspect ratio.
 */
@Composable
fun GamePaintedTabPlate(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentAmber: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val tabBmp = ImageBitmap.imageResource(id = R.drawable.ui_panel_prologue_subtitle)
    val colorFilter = remember(selected, accentAmber) {
        when {
            selected && accentAmber -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.48f, 0f, 0f, 0f, 32f,
                        0f, 1.18f, 0f, 0f, 12f,
                        0f, 0f, 0.72f, 0f, -12f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
            selected -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.12f, 0f, 0f, 0f, 6f,
                        0f, 1.32f, 0f, 0f, 18f,
                        0f, 0f, 1.30f, 0f, 18f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
            else -> null
        }
    }
    Box(
        modifier = modifier
            .alpha(if (selected) 1f else 0.76f)
            .drawBehind {
                drawThreeSliceHorizontal(
                    bmp = tabBmp,
                    capSrcWidth = 64,
                    colorFilter = colorFilter,
                )
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/**
 * Three-slice metallic slider track repurposed cleanly as a painted durability / progress bar.
 */
@Composable
fun GamePaintedTrackBar(
    fraction: Float,
    fillColor: Color,
    modifier: Modifier = Modifier,
) {
    val trackBmp = ImageBitmap.imageResource(id = R.drawable.ui_slider_track)
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier.drawBehind {
            drawThreeSliceHorizontal(bmp = trackBmp, capSrcWidth = 54)
            val padX = size.height * 0.42f
            val innerW = (size.width - padX * 2f).coerceAtLeast(1f)
            val fillW = innerW * clamped
            if (fillW > 1.5f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(fillColor.copy(alpha = 0.85f), fillColor)),
                    topLeft = Offset(padX, size.height * 0.28f),
                    size = Size(fillW, size.height * 0.44f),
                    cornerRadius = CornerRadius(3f, 3f),
                )
            }
        },
    )
}

/**
 * Painted Resource Strip & Recessed XP Bar Plate (`ui_hud_bag_xp_plate`, 960x208)
 * sitting seamlessly under `SculptedPortraitStatusPlate`.
 */
@Composable
fun GameBagXpPlate(
    xpFraction: Float,
    modifier: Modifier = Modifier,
    topContent: @Composable RowScope.() -> Unit,
) {
    val clamped = xpFraction.coerceIn(0f, 1f)
    BoxWithConstraints(
        modifier = modifier
            .width(208.dp)
            .aspectRatio(960f / 208f),
    ) {
        val w = maxWidth
        val h = maxHeight

        Image(
            painter = painterResource(id = R.drawable.ui_hud_bag_xp_plate),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )

        // Top dark slate area for Flint / Branch / Wood / XP numbers
        Row(
            modifier = Modifier
                .offset(x = w * 0.068f, y = h * 0.19f)
                .size(width = w * 0.864f, height = h * 0.40f)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            content = topContent,
        )

        // Bottom sculpted metal groove for live XP progress fill
        Box(
            modifier = Modifier
                .offset(x = w * 0.072f, y = h * 0.688f)
                .size(width = w * 0.856f, height = h * 0.095f)
                .drawBehind {
                    if (clamped > 0.005f) {
                        val fillW = size.width * clamped
                        drawRect(
                            brush = Brush.horizontalGradient(listOf(EmeraldGlow, CyanEnergy)),
                            size = Size(fillW, size.height),
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.35f),
                            start = Offset(0f, 0.8.dp.toPx()),
                            end = Offset(fillW, 0.8.dp.toPx()),
                            strokeWidth = 0.8.dp.toPx(),
                        )
                    }
                },
        )
    }
}

/**
 * Painted World-Space Resource Health Plaque backed by `ui_hud_bag_xp_plate` (960x208).
 */
@Composable
fun GameResourceHpPlaque(
    titleFa: String,
    hp: Int,
    maxHp: Int,
    modifier: Modifier = Modifier,
) {
    val frac = (hp.toFloat() / maxHp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val fillColor = if (frac > 0.45f) EmeraldGlow else OilGold
    BoxWithConstraints(
        modifier = modifier
            .width(136.dp)
            .aspectRatio(960f / 208f),
    ) {
        val w = maxWidth
        val h = maxHeight
        Image(
            painter = painterResource(id = R.drawable.ui_hud_bag_xp_plate),
            contentDescription = titleFa,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Row(
            modifier = Modifier
                .offset(x = w * 0.07f, y = h * 0.19f)
                .size(width = w * 0.86f, height = h * 0.40f)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = titleFa,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                color = IvoryCream,
                maxLines = 1,
            )
            Text(
                text = "$hp/$maxHp",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = CopperBright,
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier
                .offset(x = w * 0.072f, y = h * 0.688f)
                .size(width = w * 0.856f, height = h * 0.095f)
                .drawBehind {
                    if (frac > 0.005f) {
                        drawRect(
                            brush = Brush.horizontalGradient(listOf(fillColor.copy(alpha = 0.85f), fillColor)),
                            size = Size(size.width * frac, size.height),
                        )
                    }
                },
        )
    }
}

/**
 * Sculpted Portrait Status Plate (`ui_hud_portrait_plate`, 720x402): Pixel avatar sits behind
 * the cutout circular bezel and 7 o'clock octagonal Level Crest socket; level number renders
 * flush inside the painted copper crest, and stat bars fill the three recessed steel channels.
 */
@Composable
fun SculptedPortraitStatusPlate(
    level: Long,
    hpFraction: Float,
    hpText: String,
    energyFraction: Float,
    energyText: String,
    oilFraction: Float,
    oilText: String,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .width(208.dp)
            .aspectRatio(720f / 402f),
    ) {
        val w = maxWidth
        val h = maxHeight

        // 1) Pixel avatar tucked behind the circular cutout and octagonal level crest
        val socketSize = w * 0.340f
        Image(
            painter = painterResource(id = R.drawable.pixel_head_avatar),
            contentDescription = "پیکسل",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .offset(x = w * 0.2229f - socketSize / 2f, y = h * 0.5050f - socketSize / 2f)
                .size(socketSize)
                .clip(CircleShape),
        )

        // 2) Dynamic HP / Energy / Oil fills rendered BEHIND the punched-out metal frame
        //    so the pointed chevron tips and left notches clip the bars cleanly to exact frame contours.
        val barStartX = w * 0.495f
        val barWidth = w * 0.459f
        val barHeight = h * 0.096f
        val barTopYs = listOf(h * 0.212f, h * 0.456f, h * 0.700f)
        val barConfigs = listOf(
            Triple(hpFraction, hpText, HealthCrimson),
            Triple(energyFraction, energyText, CyanEnergy),
            Triple(oilFraction, oilText, OilGold),
        )

        barTopYs.forEachIndexed { idx, topY ->
            val (frac, _, color) = barConfigs[idx]
            Box(
                modifier = Modifier
                    .offset(x = barStartX, y = topY)
                    .size(width = barWidth, height = barHeight)
                    .background(Color(0xFF0E1720))
                    .drawBehind {
                        val p = frac.coerceIn(0f, 1f)
                        if (p > 0f) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    listOf(color.copy(alpha = 0.82f), color)
                                ),
                                size = Size(this.size.width * p, this.size.height),
                            )
                            drawLine(
                                color = Color.White.copy(alpha = 0.35f),
                                start = Offset(0f, 1.dp.toPx()),
                                end = Offset(this.size.width * p, 1.dp.toPx()),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }
                    },
            )
        }

        // 3) Hand-painted ivory & hammered-copper bezel + punched bar channels + level crest frame ON TOP
        Image(
            painter = painterResource(id = R.drawable.ui_hud_portrait_plate),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )

        // 4) Crisp Level numeral centered inside the integrated 7 o'clock octagonal crest socket
        val crestW = w * 0.0889f
        val crestH = h * 0.1667f
        Box(
            modifier = Modifier
                .offset(x = w * 0.1049f - crestW / 2f, y = h * 0.7861f - crestH / 2f)
                .size(width = crestW, height = crestH),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "$level",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    shadow = Shadow(ObsidianForest, Offset(0f, 1.5f), 3f),
                ),
                color = IvoryCream,
                maxLines = 1,
            )
        }

        // 5) Stat labels aligned cleanly inside the straight safe span of each channel
        barTopYs.forEachIndexed { idx, topY ->
            val (_, label, _) = barConfigs[idx]
            Box(
                modifier = Modifier
                    .offset(x = w * 0.525f, y = topY)
                    .size(width = w * 0.385f, height = barHeight),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        shadow = Shadow(ObsidianForest, Offset(0f, 1f), 2f),
                    ),
                    color = IvoryCream,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun GameDustMotesLayer(
    modifier: Modifier = Modifier,
    count: Int = 28,
) {
    val transition = rememberInfiniteTransition(label = "dust_motes")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "dust_phase",
    )
    val seeds = remember(count) {
        List(count) { idx ->
            val fx = ((idx * 37 + 13) % 100) / 100f
            val fy = ((idx * 53 + 29) % 100) / 100f
            val speed = 0.4f + ((idx * 17) % 10) / 10f
            val size = 1.6f + ((idx * 7) % 4) * 0.9f
            val isCyan = idx % 5 == 0
            listOf(fx, fy, speed, size, if (isCyan) 1f else 0f)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        seeds.forEach { s ->
            val t = (phase * s[2] + s[1]) % 1f
            val x = (s[0] + sin(t * 2f * PI.toFloat()) * 0.03f) * size.width
            val y = (1f - t) * size.height
            val alpha = sin(t * PI.toFloat()).coerceIn(0f, 1f) * 0.55f
            val col = if (s[4] > 0.5f) CyanEnergy else CopperBright
            drawCircle(
                color = col.copy(alpha = alpha),
                radius = s[3].dp.toPx(),
                center = Offset(x, y),
            )
        }
    }
}

private fun DrawScope.drawThreeSliceHorizontal(
    bmp: ImageBitmap,
    capSrcWidth: Int,
    colorFilter: ColorFilter? = null,
) {
    val dstW = size.width.roundToInt().coerceAtLeast(4)
    val dstH = size.height.roundToInt().coerceAtLeast(4)
    val srcW = bmp.width
    val srcH = bmp.height
    val capSrc = capSrcWidth.coerceAtMost(srcW / 3)
    val midSrcW = (srcW - capSrc * 2).coerceAtLeast(1)

    val capDstW = (dstH * (capSrc.toFloat() / srcH)).roundToInt().coerceAtMost(dstW / 3)
    val midDstW = (dstW - capDstW * 2).coerceAtLeast(1)

    drawImage(bmp, IntOffset(0, 0), IntSize(capSrc, srcH), IntOffset(0, 0), IntSize(capDstW, dstH), colorFilter = colorFilter)
    drawImage(bmp, IntOffset(capSrc, 0), IntSize(midSrcW, srcH), IntOffset(capDstW, 0), IntSize(midDstW, dstH), colorFilter = colorFilter)
    drawImage(bmp, IntOffset(srcW - capSrc, 0), IntSize(capSrc, srcH), IntOffset(capDstW + midDstW, 0), IntSize(dstW - capDstW - midDstW, dstH), colorFilter = colorFilter)
}

private fun DrawScope.drawNineSlice(
    bmp: ImageBitmap,
    capXSrc: Int,
    capYSrc: Int,
    capDstSizePx: Float,
) {
    val dstW = size.width.roundToInt().coerceAtLeast(16)
    val dstH = size.height.roundToInt().coerceAtLeast(16)
    val srcW = bmp.width
    val srcH = bmp.height
    val cxSrc = capXSrc.coerceIn(1, srcW / 3)
    val cySrc = capYSrc.coerceIn(1, srcH / 3)
    val midSrcW = (srcW - cxSrc * 2).coerceAtLeast(1)
    val midSrcH = (srcH - cySrc * 2).coerceAtLeast(1)

    val cxDst = capDstSizePx.roundToInt().coerceIn(4, dstW / 3)
    val cyDst = (capDstSizePx * (cySrc.toFloat() / cxSrc.toFloat())).roundToInt().coerceIn(4, dstH / 3)
    val midDstW = (dstW - cxDst * 2).coerceAtLeast(1)
    val midDstH = (dstH - cyDst * 2).coerceAtLeast(1)

    val rxSrc = srcW - cxSrc
    val bySrc = srcH - cySrc
    val rxDst = cxDst + midDstW
    val byDst = cyDst + midDstH
    val rDstW = (dstW - rxDst).coerceAtLeast(1)
    val bDstH = (dstH - byDst).coerceAtLeast(1)

    // 4 Corners
    drawImage(bmp, IntOffset(0, 0), IntSize(cxSrc, cySrc), IntOffset(0, 0), IntSize(cxDst, cyDst))
    drawImage(bmp, IntOffset(rxSrc, 0), IntSize(cxSrc, cySrc), IntOffset(rxDst, 0), IntSize(rDstW, cyDst))
    drawImage(bmp, IntOffset(0, bySrc), IntSize(cxSrc, cySrc), IntOffset(0, byDst), IntSize(cxDst, bDstH))
    drawImage(bmp, IntOffset(rxSrc, bySrc), IntSize(cxSrc, cySrc), IntOffset(rxDst, byDst), IntSize(rDstW, bDstH))

    // 4 Edges
    drawImage(bmp, IntOffset(cxSrc, 0), IntSize(midSrcW, cySrc), IntOffset(cxDst, 0), IntSize(midDstW, cyDst))
    drawImage(bmp, IntOffset(cxSrc, bySrc), IntSize(midSrcW, cySrc), IntOffset(cxDst, byDst), IntSize(midDstW, bDstH))
    drawImage(bmp, IntOffset(0, cySrc), IntSize(cxSrc, midSrcH), IntOffset(0, cyDst), IntSize(cxDst, midDstH))
    drawImage(bmp, IntOffset(rxSrc, cySrc), IntSize(cxSrc, midSrcH), IntOffset(rxDst, cyDst), IntSize(rDstW, midDstH))

    // Center
    drawImage(bmp, IntOffset(cxSrc, cySrc), IntSize(midSrcW, midSrcH), IntOffset(cxDst, cyDst), IntSize(midDstW, midDstH))
}
