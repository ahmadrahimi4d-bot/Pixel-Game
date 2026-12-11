package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.HudIvory
import com.example.ui.theme.LocalGameHapticsEnabled
import com.example.ui.theme.VazirmatnFontFamily

@Composable
fun HudCleanText(
    text: String,
    fontSize: TextUnit,
    fontWeight: FontWeight = FontWeight.SemiBold,
    color: Color = HudIvory,
    layoutDirection: LayoutDirection = LayoutDirection.Rtl,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = VazirmatnFontFamily,
                fontWeight = fontWeight,
                fontSize = fontSize,
                shadow = Shadow(
                    color = Color(0xCC000000),
                    offset = Offset(0f, 1.5f),
                    blurRadius = 3f,
                ),
            ),
            color = color,
            maxLines = 1,
            softWrap = false,
            modifier = modifier,
        )
    }
}

@DrawableRes
fun resolveCharacterBackpackItemIcon(itemId: String): Int? = when (itemId) {
    "wooden_club", "stone_spear", "forest_bow", "heavy_spear", "guardian_club" -> R.drawable.ic_hud_sword
    "stone_axe", "bone_axe" -> R.drawable.ic_hud_axe
    "stone_pickaxe" -> R.drawable.ic_hud_pickaxe
    "stone_shovel" -> R.drawable.ic_hud_shovel
    "stone_sickle" -> R.drawable.ic_hud_craft
    else -> null
}

@Composable
fun CharacterBackpackItemGlyph(
    itemId: String,
    iconDescription: String?,
    alpha: Float,
    modifier: Modifier = Modifier,
    tintOverride: Color? = null,
) {
    val drawableRes = resolveCharacterBackpackItemIcon(itemId)
    if (drawableRes != null) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = iconDescription,
            alpha = alpha,
            colorFilter = tintOverride?.let { androidx.compose.ui.graphics.ColorFilter.tint(it) },
            contentScale = ContentScale.Fit,
            modifier = modifier,
        )
        return
    }

    val baseColor = tintOverride ?: HudIvory
    val tint = baseColor.copy(alpha = alpha)
    val shadowTint = baseColor.copy(alpha = alpha * 0.52f)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeThin = (w * 0.075f).coerceAtLeast(1.2.dp.toPx())

        when (itemId) {
            "branch" -> {
                drawLine(
                    color = tint,
                    start = Offset(w * 0.16f, h * 0.84f),
                    end = Offset(w * 0.84f, h * 0.16f),
                    strokeWidth = w * 0.13f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.44f, h * 0.56f),
                    end = Offset(w * 0.30f, h * 0.24f),
                    strokeWidth = w * 0.085f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = shadowTint,
                    start = Offset(w * 0.62f, h * 0.38f),
                    end = Offset(w * 0.82f, h * 0.48f),
                    strokeWidth = w * 0.07f,
                    cap = StrokeCap.Round,
                )
            }

            "flint" -> {
                val shard = Path().apply {
                    moveTo(w * 0.50f, h * 0.10f)
                    lineTo(w * 0.82f, h * 0.44f)
                    lineTo(w * 0.66f, h * 0.88f)
                    lineTo(w * 0.28f, h * 0.84f)
                    lineTo(w * 0.18f, h * 0.46f)
                    close()
                }
                drawPath(shard, color = tint)
                val facet = Path().apply {
                    moveTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.54f, h * 0.85f)
                    lineTo(w * 0.65f, h * 0.85f)
                    lineTo(w * 0.78f, h * 0.45f)
                    close()
                }
                drawPath(facet, color = Color(0x38080A0D))
            }

            "fiber" -> {
                for (dx in listOf(-0.18f, 0f, 0.18f)) {
                    val blade = Path().apply {
                        moveTo(w * (0.50f + dx * 0.45f), h * 0.86f)
                        quadraticTo(
                            w * (0.50f + dx * 1.15f),
                            h * 0.48f,
                            w * (0.50f + dx * 1.75f),
                            h * (0.14f + kotlin.math.abs(dx) * 0.35f),
                        )
                    }
                    drawPath(
                        blade,
                        color = tint,
                        style = Stroke(width = strokeThin * 1.25f, cap = StrokeCap.Round),
                    )
                }
                drawLine(
                    color = shadowTint,
                    start = Offset(w * 0.34f, h * 0.72f),
                    end = Offset(w * 0.66f, h * 0.72f),
                    strokeWidth = strokeThin * 1.15f,
                    cap = StrokeCap.Round,
                )
            }

            "rope", "rope_trap", "sinew" -> {
                drawOval(
                    color = tint,
                    topLeft = Offset(w * 0.18f, h * 0.22f),
                    size = Size(w * 0.64f, h * 0.56f),
                    style = Stroke(width = w * 0.12f),
                )
                drawOval(
                    color = shadowTint,
                    topLeft = Offset(w * 0.28f, h * 0.32f),
                    size = Size(w * 0.44f, h * 0.36f),
                    style = Stroke(width = strokeThin),
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.70f, h * 0.68f),
                    end = Offset(w * 0.86f, h * 0.88f),
                    strokeWidth = w * 0.11f,
                    cap = StrokeCap.Round,
                )
            }

            "wood", "plank", "bark" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.30f),
                    size = Size(w * 0.72f, h * 0.40f),
                    cornerRadius = CornerRadius(w * 0.12f, h * 0.18f),
                )
                drawOval(
                    color = Color(0x45080A0D),
                    topLeft = Offset(w * 0.16f, h * 0.32f),
                    size = Size(w * 0.18f, h * 0.36f),
                )
            }

            "stone", "clay" -> {
                val rock = Path().apply {
                    moveTo(w * 0.26f, h * 0.30f)
                    lineTo(w * 0.64f, h * 0.20f)
                    lineTo(w * 0.86f, h * 0.50f)
                    lineTo(w * 0.72f, h * 0.82f)
                    lineTo(w * 0.20f, h * 0.78f)
                    lineTo(w * 0.14f, h * 0.48f)
                    close()
                }
                drawPath(rock, color = tint)
            }

            "bone" -> {
                drawLine(
                    color = tint,
                    start = Offset(w * 0.24f, h * 0.76f),
                    end = Offset(w * 0.76f, h * 0.24f),
                    strokeWidth = w * 0.15f,
                    cap = StrokeCap.Round,
                )
                listOf(
                    Offset(w * 0.20f, h * 0.70f),
                    Offset(w * 0.30f, h * 0.82f),
                    Offset(w * 0.70f, h * 0.18f),
                    Offset(w * 0.82f, h * 0.30f),
                ).forEach { c ->
                    drawCircle(color = tint, radius = w * 0.10f, center = c)
                }
            }

            "feather" -> {
                val plume = Path().apply {
                    moveTo(w * 0.22f, h * 0.82f)
                    quadraticTo(w * 0.32f, h * 0.24f, w * 0.82f, h * 0.16f)
                    quadraticTo(w * 0.70f, h * 0.64f, w * 0.22f, h * 0.82f)
                    close()
                }
                drawPath(plume, color = tint)
                drawLine(
                    color = Color(0x45080A0D),
                    start = Offset(w * 0.18f, h * 0.86f),
                    end = Offset(w * 0.74f, h * 0.24f),
                    strokeWidth = strokeThin,
                    cap = StrokeCap.Round,
                )
            }

            "hide" -> {
                val pelt = Path().apply {
                    moveTo(w * 0.24f, h * 0.18f)
                    lineTo(w * 0.50f, h * 0.26f)
                    lineTo(w * 0.76f, h * 0.18f)
                    lineTo(w * 0.84f, h * 0.48f)
                    lineTo(w * 0.72f, h * 0.82f)
                    lineTo(w * 0.50f, h * 0.74f)
                    lineTo(w * 0.28f, h * 0.82f)
                    lineTo(w * 0.16f, h * 0.48f)
                    close()
                }
                drawPath(pelt, color = tint)
            }

            "meat_raw" -> {
                val steak = Path().apply {
                    moveTo(w * 0.22f, h * 0.36f)
                    quadraticTo(w * 0.36f, h * 0.14f, w * 0.72f, h * 0.22f)
                    quadraticTo(w * 0.88f, h * 0.36f, w * 0.78f, h * 0.68f)
                    quadraticTo(w * 0.62f, h * 0.86f, w * 0.28f, h * 0.78f)
                    quadraticTo(w * 0.12f, h * 0.64f, w * 0.22f, h * 0.36f)
                    close()
                }
                drawPath(steak, color = tint)
                drawCircle(
                    color = Color(0x55080A0D),
                    radius = w * 0.11f,
                    center = Offset(w * 0.44f, h * 0.48f),
                )
            }

            "fat" -> {
                val drop = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f)
                    quadraticTo(w * 0.82f, h * 0.48f, w * 0.74f, h * 0.72f)
                    quadraticTo(w * 0.64f, h * 0.88f, w * 0.50f, h * 0.88f)
                    quadraticTo(w * 0.36f, h * 0.88f, w * 0.26f, h * 0.72f)
                    quadraticTo(w * 0.18f, h * 0.48f, w * 0.50f, h * 0.12f)
                    close()
                }
                drawPath(drop, color = tint)
                drawLine(
                    color = Color(0x45080A0D),
                    start = Offset(w * 0.42f, h * 0.52f),
                    end = Offset(w * 0.40f, h * 0.72f),
                    strokeWidth = strokeThin,
                    cap = StrokeCap.Round,
                )
            }

            else -> {
                drawCircle(
                    color = tint,
                    radius = w * 0.28f,
                    center = Offset(w * 0.5f, h * 0.5f),
                )
                drawCircle(
                    color = shadowTint,
                    radius = w * 0.38f,
                    center = Offset(w * 0.5f, h * 0.5f),
                    style = Stroke(width = strokeThin),
                )
            }
        }
    }
}

fun buildChamferPath(
    width: Float,
    height: Float,
    chamfer: Float,
    left: Float = 0f,
    top: Float = 0f,
): Path {
    val c = chamfer.coerceAtMost(minOf(width, height) * 0.45f)
    val right = left + width
    val bottom = top + height
    return Path().apply {
        moveTo(left + c, top)
        lineTo(right - c, top)
        lineTo(right, top + c)
        lineTo(right, bottom - c)
        lineTo(right - c, bottom)
        lineTo(left + c, bottom)
        lineTo(left, bottom - c)
        lineTo(left, top + c)
        close()
    }
}

/**
 * 3-part chamfered HUD frame matching the PDF artwork:
 * Outer bezel frame -> Dark recessed channel -> Raised inner glass/slate plate with bevel & optional corner ticks.
 */
@Composable
fun ChamferedHudSurface(
    chamfer: Dp = 7.dp,
    fillColor: Color = Color(0xF00B0E12),
    fillBrush: Brush? = null,
    recessedGutterColor: Color? = Color(0xF2090C10),
    outerBorderColor: Color,
    outerBorderWidth: Dp = 0.85.dp,
    innerPlateBorderColor: Color? = null,
    innerPlateBorderWidth: Dp = 0.65.dp,
    innerInsetDp: Dp = 2.6.dp,
    cornerTicksColor: Color? = null,
    centerRadialHighlight: Color? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cPx = chamfer.toPx()
            val outer = buildChamferPath(size.width, size.height, cPx)

            // Outer recessed channel / base fill
            if (recessedGutterColor != null) {
                drawPath(outer, color = recessedGutterColor)
            } else if (fillBrush != null) {
                drawPath(outer, brush = fillBrush)
            } else {
                drawPath(outer, color = fillColor)
            }

            // Raised inner chamfered plate separated by the dark recessed gutter
            val inset = if (recessedGutterColor != null) innerInsetDp.toPx() else 0f
            val innerW = (size.width - inset * 2f).coerceAtLeast(2f)
            val innerH = (size.height - inset * 2f).coerceAtLeast(2f)
            val innerChamfer = (cPx - inset * 0.72f).coerceAtLeast(1.5.dp.toPx())
            val innerPlate = buildChamferPath(innerW, innerH, innerChamfer, left = inset, top = inset)

            if (recessedGutterColor != null) {
                if (fillBrush != null) {
                    drawPath(innerPlate, brush = fillBrush)
                } else {
                    drawPath(innerPlate, color = fillColor)
                }
            }

            if (centerRadialHighlight != null) {
                clipPath(innerPlate) {
                    val glowCenter = Offset(size.width * 0.5f, size.height * 0.44f)
                    val glowRadius = (size.maxDimension * 0.68f).coerceAtLeast(4f)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                centerRadialHighlight,
                                centerRadialHighlight.copy(alpha = centerRadialHighlight.alpha * 0.42f),
                                Color.Transparent,
                            ),
                            center = glowCenter,
                            radius = glowRadius,
                        ),
                    )
                }
            }

            // Inner plate subtle highlight border
            if (innerPlateBorderColor != null) {
                drawPath(
                    innerPlate,
                    color = innerPlateBorderColor,
                    style = Stroke(width = innerPlateBorderWidth.toPx()),
                )
            }

            // Crisp outer bezel border
            drawPath(
                outer,
                color = outerBorderColor,
                style = Stroke(width = outerBorderWidth.toPx()),
            )

            // Corner L-brackets inside the inner plate (top-left & bottom-right)
            if (cornerTicksColor != null) {
                val pad = inset + 4.dp.toPx()
                val len = 3.5.dp.toPx()
                val stroke = 0.75.dp.toPx()
                drawLine(cornerTicksColor, Offset(pad, pad), Offset(pad + len, pad), stroke)
                drawLine(cornerTicksColor, Offset(pad, pad), Offset(pad, pad + len), stroke)
                drawLine(
                    cornerTicksColor,
                    Offset(size.width - pad - len, size.height - pad),
                    Offset(size.width - pad, size.height - pad),
                    stroke,
                )
                drawLine(
                    cornerTicksColor,
                    Offset(size.width - pad, size.height - pad - len),
                    Offset(size.width - pad, size.height - pad),
                    stroke,
                )
            }
        }
        content()
    }
}

@Composable
fun SlantedHudMetricBar(
    ratio: Float,
    fillTopColor: Color,
    fillBottomColor: Color,
    highlightColor: Color,
    trackColor: Color = Color(0xF50C1015),
    slant: Dp = 7.5.dp,
    leftValueText: String? = null,
    rightValueOrLabelText: String? = null,
    scale: Float = 1f,
    modifier: Modifier = Modifier,
) {
    val clamped = ratio.coerceIn(0f, 1f)
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val slantPx = slant.toPx().coerceAtMost(size.width * 0.25f)
            val trackPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width - slantPx, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(trackPath, color = trackColor)
            clipPath(trackPath) {
                val fillW = size.width * clamped
                if (fillW > 0f) {
                    drawRect(
                        brush = Brush.verticalGradient(listOf(fillTopColor, fillBottomColor)),
                        size = Size(fillW, size.height),
                    )
                    drawRect(
                        color = highlightColor.copy(alpha = 0.46f),
                        size = Size(fillW, 1.2.dp.toPx()),
                    )
                }
            }
            drawPath(
                trackPath,
                color = HudIvory.copy(alpha = 0.24f),
                style = Stroke(width = 0.75.dp.toPx()),
            )
        }

        if (leftValueText != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 8.dp * scale),
            ) {
                HudOutlinedText(
                    text = leftValueText,
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (8.5f * scale).sp,
                    ),
                    color = HudIvory,
                    outlineColor = Color(0xEB070A0D),
                    outlineWidthDp = 0.85.dp * scale,
                    layoutDirection = LayoutDirection.Ltr,
                )
            }
        }

        if (rightValueOrLabelText != null) {
            val isNumericRatio = rightValueOrLabelText.any { it == '/' }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 11.5.dp * scale),
            ) {
                if (isNumericRatio) {
                    HudOutlinedText(
                        text = rightValueOrLabelText,
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (8.5f * scale).sp,
                        ),
                        color = HudIvory,
                        outlineColor = Color(0xEB070A0D),
                        outlineWidthDp = 0.8.dp * scale,
                        layoutDirection = LayoutDirection.Ltr,
                    )
                } else {
                    HudCleanText(
                        text = rightValueOrLabelText,
                        fontSize = (9.0f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HudIvory,
                        layoutDirection = LayoutDirection.Rtl,
                    )
                }
            }
        }
    }
}

enum class OrbitalPedestalLayer {
    BACK,
    FRONT,
}

@Composable
fun PixelOrbitalPedestal(
    scale: Float,
    layer: OrbitalPedestalLayer? = null,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = (size.width * 0.47f).coerceAtLeast(10f)
        val ry = (size.height * 0.39f).coerceAtLeast(4f)
        val arcRect = Rect(cx - rx, cy - ry, cx + rx, cy + ry)
        val glowStroke = Stroke(width = (1.6.dp * scale).toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round)
        val mainStroke = Stroke(width = (0.9.dp * scale).toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round)
        val arcColor = HudIvory.copy(alpha = 0.62f)
        val glowColor = HudIvory.copy(alpha = 0.08f)

        fun drawDiamondPoint(px: Float, py: Float, r: Float, alpha: Float) {
            val d = Path().apply {
                moveTo(px, py - r)
                lineTo(px + r, py)
                lineTo(px, py + r)
                lineTo(px - r, py)
                close()
            }
            drawPath(d, color = HudIvory.copy(alpha = alpha))
        }

        val dr = 2.0.dp.toPx() * scale

        if (layer == null || layer == OrbitalPedestalLayer.BACK) {
            // Soft dark contact drop shadow under Pixel's soles
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xC0000000), Color(0x52000000), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = rx * 0.72f,
                ),
                topLeft = Offset(cx - rx * 0.72f, cy - ry * 0.72f),
                size = Size(rx * 1.44f, ry * 1.44f),
            )

            // Back broken orbital arcs with tight breaks around cardinal diamonds
            listOf(188f, 278f).forEach { startAngle ->
                drawArc(
                    color = glowColor,
                    startAngle = startAngle,
                    sweepAngle = 74f,
                    useCenter = false,
                    topLeft = arcRect.topLeft,
                    size = arcRect.size,
                    style = glowStroke,
                )
                drawArc(
                    color = arcColor,
                    startAngle = startAngle,
                    sweepAngle = 74f,
                    useCenter = false,
                    topLeft = arcRect.topLeft,
                    size = arcRect.size,
                    style = mainStroke,
                )
            }
            drawDiamondPoint(cx, cy - ry, dr * 0.85f, 0.55f)
        }

        if (layer == null || layer == OrbitalPedestalLayer.FRONT) {
            listOf(8f, 98f).forEach { startAngle ->
                drawArc(
                    color = glowColor,
                    startAngle = startAngle,
                    sweepAngle = 74f,
                    useCenter = false,
                    topLeft = arcRect.topLeft,
                    size = arcRect.size,
                    style = glowStroke,
                )
                drawArc(
                    color = arcColor,
                    startAngle = startAngle,
                    sweepAngle = 74f,
                    useCenter = false,
                    topLeft = arcRect.topLeft,
                    size = arcRect.size,
                    style = mainStroke,
                )
            }
            drawDiamondPoint(cx + rx, cy, dr, 0.90f)
            drawDiamondPoint(cx - rx, cy, dr, 0.90f)
            drawDiamondPoint(cx, cy + ry, dr * 1.16f, 0.96f)
        }
    }
}

@Composable
fun CharacterBackpackSlotBox(
    unlocked: Boolean,
    selected: Boolean,
    itemId: String?,
    iconDescription: String?,
    durabilityFraction: Float?,
    quantity: Long?,
    scale: Float,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    @DrawableRes val slotBgRes = when {
        selected -> R.drawable.ui_cb_slot_selected
        !unlocked -> R.drawable.ui_cb_slot_locked
        itemId != null -> R.drawable.ui_cb_slot_filled
        else -> R.drawable.ui_cb_slot_unlocked
    }

    Box(
        modifier = modifier
            .clip(ChamferedShape(6.5.dp * scale))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = HudIvory.copy(alpha = 0.35f)),
            ) {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(testTagName),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = slotBgRes),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )

        if (itemId != null) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
            ) {
                val platePadH = maxWidth * 0.08f
                val platePadV = maxHeight * 0.08f
                val plateHeight = (maxHeight - platePadV * 2f).coerceAtLeast(16.dp)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = platePadH, vertical = platePadV),
                ) {
                    CharacterBackpackItemGlyph(
                        itemId = itemId,
                        iconDescription = iconDescription,
                        alpha = if (selected) 1f else 0.96f,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = if (durabilityFraction != null) plateHeight * 0.11f else 0.dp)
                            .fillMaxSize(if (durabilityFraction != null) 0.66f else 0.65f),
                    )

                    if (durabilityFraction != null) {
                        val dur = durabilityFraction.coerceIn(0f, 1f)
                        Canvas(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 1.5.dp * scale)
                                .fillMaxWidth(0.76f)
                                .height(2.2.dp * scale),
                        ) {
                            drawRect(color = Color(0xEB080A0D))
                            drawRect(
                                color = HudIvory,
                                size = Size(size.width * dur, size.height),
                            )
                            drawRect(
                                color = HudIvory.copy(alpha = 0.20f),
                                style = Stroke(width = 0.45.dp.toPx()),
                            )
                        }
                    }

                    if (quantity != null && quantity > 1L) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(
                                    end = 2.dp * scale,
                                    bottom = if (durabilityFraction != null) 4.dp * scale else 1.5.dp * scale,
                                ),
                        ) {
                            HudCleanText(
                                text = "×${toPersianDigits(quantity.toInt())}",
                                fontSize = (7.6f * scale).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = HudIvory,
                                layoutDirection = LayoutDirection.Ltr,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BackpackActionButton(
    label: String,
    @DrawableRes iconRes: Int,
    primary: Boolean,
    enabled: Boolean,
    scale: Float,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    @DrawableRes val btnBgRes = if (primary) R.drawable.ui_cb_btn_active else R.drawable.ui_cb_btn_standard

    Box(
        modifier = modifier
            .clip(ChamferedShape(6.dp * scale))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = HudIvory.copy(alpha = 0.35f)),
            ) {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(testTagName),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = btnBgRes),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (enabled || primary) 1f else 0.84f)
                    .padding(horizontal = 4.dp * scale),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                HudCleanText(
                    text = label,
                    fontSize = (7.8f * scale).sp,
                    fontWeight = FontWeight.Normal,
                    color = HudIvory,
                    layoutDirection = LayoutDirection.Rtl,
                )
                Spacer(modifier = Modifier.width(3.5.dp * scale))
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(10.5.dp * scale),
                )
            }
        }
    }
}

/**
 * Fixed-width coin capsule sized for at least a 6-digit coin count, with an integrated '+'
 * button inside the same frame right after the coin icon and amount.
 */
@Composable
fun HubCoinCapsule(
    coins: Long,
    scale: Float,
    onAddCoinsClick: () -> Unit,
    capsuleTestTag: String = "backpack_coin_capsule",
    addButtonTestTag: String = "coin_capsule_add_button",
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val addInteraction = remember { MutableInteractionSource() }
    val clampedCoins = coins.coerceAtLeast(0L).toInt()

    ChamferedHudSurface(
        chamfer = 6.dp * scale,
        fillBrush = Brush.verticalGradient(listOf(Color(0xEE161C23), Color(0xEE0D1116))),
        recessedGutterColor = null,
        outerBorderColor = HudIvory.copy(alpha = 0.30f),
        outerBorderWidth = 0.9.dp,
        innerPlateBorderColor = null,
        modifier = modifier
            .width(108.dp * scale)
            .height(23.dp * scale)
            .testTag(capsuleTestTag),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 6.5.dp * scale, end = 2.dp * scale),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_coin_fg_silver),
                    contentDescription = stringResource(R.string.cb_cd_coin),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(13.5.dp * scale),
                )
                Spacer(modifier = Modifier.width(4.dp * scale))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = toPersianDigits(clampedCoins),
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (10.2f * scale).sp,
                            shadow = Shadow(
                                color = Color(0xCC000000),
                                offset = Offset(0f, 1.2f),
                                blurRadius = 2.5f,
                            ),
                        ),
                        color = HudIvory,
                        textAlign = TextAlign.Start,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Box(
                    modifier = Modifier
                        .width(21.dp * scale)
                        .fillMaxHeight()
                        .clip(ChamferedShape(4.dp * scale))
                        .clickable(
                            interactionSource = addInteraction,
                            indication = ripple(color = HudIvory.copy(alpha = 0.4f)),
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.cb_cd_add_coins),
                        ) {
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAddCoinsClick()
                        }
                        .testTag(addButtonTestTag),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Hairline divider separating balance from integrated '+' button
                        drawLine(
                            color = HudIvory.copy(alpha = 0.18f),
                            start = Offset(0.5.dp.toPx(), size.height * 0.20f),
                            end = Offset(0.5.dp.toPx(), size.height * 0.80f),
                            strokeWidth = 0.75.dp.toPx(),
                        )
                        val cx = size.width * 0.52f
                        val cy = size.height * 0.50f
                        val half = 3.8.dp.toPx() * scale
                        val stroke = 1.45.dp.toPx() * scale
                        drawLine(
                            color = HudIvory,
                            start = Offset(cx - half, cy),
                            end = Offset(cx + half, cy),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = HudIvory,
                            start = Offset(cx, cy - half),
                            end = Offset(cx, cy + half),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        }
    }
}
