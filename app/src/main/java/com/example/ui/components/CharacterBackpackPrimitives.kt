package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.HudIvory
import com.example.ui.theme.LocalGameHapticsEnabled
import com.example.ui.theme.VazirmatnFontFamily

@DrawableRes
fun resolveCharacterBackpackItemIcon(itemId: String): Int = when (itemId) {
    "wooden_club", "stone_spear" -> R.drawable.ic_hud_sword
    "stone_axe" -> R.drawable.ic_hud_axe
    "stone_pickaxe" -> R.drawable.ic_hud_pickaxe
    "stone_shovel" -> R.drawable.ic_hud_shovel
    "stone_sickle", "craft", "rope", "rope_trap" -> R.drawable.ic_hud_craft
    "meat_raw", "fat", "bone", "hide", "sinew", "feather" -> R.drawable.ic_hud_hand
    else -> R.drawable.ic_hud_craft
}

fun buildChamferPath(width: Float, height: Float, chamfer: Float): Path {
    val c = chamfer.coerceAtMost(minOf(width, height) * 0.45f)
    return Path().apply {
        moveTo(c, 0f)
        lineTo(width - c, 0f)
        lineTo(width, c)
        lineTo(width, height - c)
        lineTo(width - c, height)
        lineTo(c, height)
        lineTo(0f, height - c)
        lineTo(0f, c)
        close()
    }
}

@Composable
fun ChamferedHudSurface(
    chamfer: Dp = 8.dp,
    fillColor: Color,
    outerBorderColor: Color,
    outerBorderWidth: Dp = 1.2.dp,
    innerBorderColor: Color? = null,
    cornerTicksColor: Color? = null,
    selectedGlowColor: Color? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cPx = chamfer.toPx()
            val outer = buildChamferPath(size.width, size.height, cPx)
            if (selectedGlowColor != null) {
                drawPath(outer, color = selectedGlowColor, style = Stroke(width = 4.dp.toPx()))
            }
            drawPath(outer, color = fillColor)
            drawPath(outer, color = outerBorderColor, style = Stroke(width = outerBorderWidth.toPx()))

            if (innerBorderColor != null) {
                val inset = 3.5.dp.toPx()
                if (size.width > inset * 3f && size.height > inset * 3f) {
                    val innerC = (cPx - 2.5.dp.toPx()).coerceAtLeast(2.dp.toPx())
                    val innerPath = Path().apply {
                        val l = inset
                        val t = inset
                        val r = size.width - inset
                        val b = size.height - inset
                        moveTo(l + innerC, t)
                        lineTo(r - innerC, t)
                        lineTo(r, t + innerC)
                        lineTo(r, b - innerC)
                        lineTo(r - innerC, b)
                        lineTo(l + innerC, b)
                        lineTo(l, b - innerC)
                        lineTo(l, t + innerC)
                        close()
                    }
                    drawPath(innerPath, color = innerBorderColor, style = Stroke(width = 0.85.dp.toPx()))
                }
            }

            if (cornerTicksColor != null) {
                val pad = 6.dp.toPx()
                val len = 4.5.dp.toPx()
                val stroke = 0.9.dp.toPx()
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
    fillColor: Color,
    highlightColor: Color,
    trackColor: Color = Color(0xEA14181D),
    slant: Dp = 9.dp,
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
                        color = fillColor,
                        size = Size(fillW, size.height),
                    )
                    drawRect(
                        color = highlightColor.copy(alpha = 0.65f),
                        size = Size(fillW, (size.height * 0.18f).coerceAtLeast(1.5.dp.toPx())),
                    )
                }
            }
            drawPath(
                trackPath,
                color = HudIvory.copy(alpha = 0.28f),
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        if (leftValueText != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp * scale),
            ) {
                HudOutlinedText(
                    text = leftValueText,
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (11.5f * scale).sp,
                    ),
                    color = HudIvory,
                    outlineWidthDp = 1.3.dp * scale,
                    layoutDirection = LayoutDirection.Ltr,
                )
            }
        }

        if (rightValueOrLabelText != null) {
            val isNumericRatio = rightValueOrLabelText.any { it == '/' }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 13.dp * scale),
            ) {
                HudOutlinedText(
                    text = rightValueOrLabelText,
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (if (isNumericRatio) 11f else 12f).times(scale).sp,
                    ),
                    color = HudIvory,
                    outlineWidthDp = 1.3.dp * scale,
                    layoutDirection = if (isNumericRatio) LayoutDirection.Ltr else LayoutDirection.Rtl,
                )
            }
        }
    }
}

@Composable
fun PixelOrbitalPedestal(
    scale: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = (size.width * 0.44f).coerceAtLeast(10f)
        val ry = (size.height * 0.40f).coerceAtLeast(4f)

        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x9E000000), Color.Transparent),
                center = Offset(cx, cy),
                radius = rx,
            ),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f),
        )

        val arcRect = Rect(cx - rx, cy - ry, cx + rx, cy + ry)
        val stroke = Stroke(width = (1.4f * scale).dp.toPx())
        val arcColor = HudIvory.copy(alpha = 0.64f)
        listOf(12f, 102f, 192f, 282f).forEach { startAngle ->
            drawArc(
                color = arcColor,
                startAngle = startAngle,
                sweepAngle = 66f,
                useCenter = false,
                topLeft = arcRect.topLeft,
                size = arcRect.size,
                style = stroke,
            )
        }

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

        val dr = 3.5.dp.toPx() * scale
        drawDiamondPoint(cx + rx, cy, dr, 0.92f)
        drawDiamondPoint(cx - rx, cy, dr, 0.92f)
        drawDiamondPoint(cx, cy - ry, dr * 0.9f, 0.72f)
        drawDiamondPoint(cx, cy + ry, dr * 1.05f, 0.96f)
    }
}

@Composable
fun CharacterBackpackSlotBox(
    unlocked: Boolean,
    selected: Boolean,
    @DrawableRes iconRes: Int?,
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

    val fillColor = when {
        selected -> Color(0xD8232A33)
        unlocked -> Color(0xC2161B22)
        else -> Color(0xE00B0E12)
    }
    val outerBorder = when {
        selected -> HudIvory.copy(alpha = 0.92f)
        unlocked -> HudIvory.copy(alpha = 0.32f)
        else -> HudIvory.copy(alpha = 0.10f)
    }
    val innerBorder = when {
        selected -> HudIvory.copy(alpha = 0.38f)
        unlocked -> HudIvory.copy(alpha = 0.09f)
        else -> HudIvory.copy(alpha = 0.04f)
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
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
        ChamferedHudSurface(
            chamfer = 8.dp * scale,
            fillColor = fillColor,
            outerBorderColor = outerBorder,
            outerBorderWidth = if (selected) 1.7.dp else 1.1.dp,
            innerBorderColor = innerBorder,
            cornerTicksColor = if (unlocked && !selected) HudIvory.copy(alpha = 0.17f) else null,
            selectedGlowColor = if (selected) HudIvory.copy(alpha = 0.14f) else null,
            modifier = Modifier.fillMaxSize(),
        ) {
            if (iconRes != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp * scale, vertical = 5.dp * scale),
                ) {
                    Image(
                        painter = painterResource(id = iconRes),
                        contentDescription = iconDescription,
                        colorFilter = ColorFilter.tint(HudIvory.copy(alpha = 0.96f)),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = if (durabilityFraction != null) 4.dp * scale else 0.dp)
                            .fillMaxSize(0.62f),
                    )

                    if (durabilityFraction != null) {
                        val dur = durabilityFraction.coerceIn(0f, 1f)
                        Canvas(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(0.64f)
                                .height(3.dp * scale),
                        ) {
                            drawRect(color = Color(0xD20A0C0F))
                            drawRect(
                                color = HudIvory,
                                size = Size(size.width * dur, size.height),
                            )
                        }
                    }

                    if (quantity != null && quantity > 1L) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 2.dp * scale),
                        ) {
                            HudOutlinedText(
                                text = "×${toPersianDigits(quantity.toInt())}",
                                style = TextStyle(
                                    fontFamily = VazirmatnFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = (10.5f * scale).sp,
                                ),
                                color = HudIvory,
                                outlineWidthDp = 1.2.dp * scale,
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

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .alpha(if (enabled) 1f else 0.56f)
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
        ChamferedHudSurface(
            chamfer = 8.dp * scale,
            fillColor = if (primary) Color(0xE6272F38) else Color(0xD8161C23),
            outerBorderColor = if (primary) HudIvory.copy(alpha = 0.84f) else HudIvory.copy(alpha = 0.38f),
            outerBorderWidth = if (primary) 1.5.dp else 1.1.dp,
            innerBorderColor = HudIvory.copy(alpha = if (primary) 0.28f else 0.10f),
            modifier = Modifier.fillMaxSize(),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp * scale),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        HudOutlinedText(
                            text = label,
                            style = TextStyle(
                                fontFamily = VazirmatnFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = (12.5f * scale).sp,
                            ),
                            color = HudIvory,
                            outlineWidthDp = 1.2.dp * scale,
                            layoutDirection = LayoutDirection.Rtl,
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp * scale))
                    Image(
                        painter = painterResource(id = iconRes),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(HudIvory.copy(alpha = 0.96f)),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(16.dp * scale),
                    )
                }
            }
        }
    }
}
