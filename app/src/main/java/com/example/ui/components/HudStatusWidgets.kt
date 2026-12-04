package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.HudIvory
import com.example.ui.theme.HudPlayerHpRed
import com.example.ui.theme.HudPlayerHpTrack
import com.example.ui.theme.HudTargetHpRed
import com.example.ui.theme.HudTargetHpTrack
import com.example.ui.theme.HudVipGold
import com.example.ui.theme.LocalGameHapticsEnabled
import com.example.ui.theme.VazirmatnFontFamily

enum class HudAttackMode(
    @DrawableRes val iconRes: Int,
    val labelFa: String,
) {
    WEAPON(R.drawable.ic_hud_sword, "حمله با سلاح"),
    FIST(R.drawable.ic_hud_fist, "حمله با مشت"),
    AXE(R.drawable.ic_hud_axe, "بریدن درخت با تبر"),
    PICKAXE(R.drawable.ic_hud_pickaxe, "کندن سنگ با کلنگ"),
    SHOVEL(R.drawable.ic_hud_shovel, "کندن خاک با بیل"),
}

fun toPersianDigits(number: Int): String {
    val persian = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    return number.toString().map { ch ->
        if (ch in '0'..'9') persian[ch - '0'] else ch
    }.joinToString("")
}

@Composable
fun HudOutlinedText(
    text: String,
    style: TextStyle,
    color: Color,
    outlineColor: Color = Color(0xE60A0C0F),
    outlineWidthDp: Dp = 1.6.dp,
    layoutDirection: LayoutDirection = LayoutDirection.Rtl,
    modifier: Modifier = Modifier,
) {
    val strokePx = with(LocalDensity.current) { outlineWidthDp.toPx() }
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = style.copy(
                    color = outlineColor,
                    drawStyle = Stroke(width = strokePx, join = StrokeJoin.Round, cap = StrokeCap.Round),
                ),
                maxLines = 1,
                softWrap = false,
            )
            Text(
                text = text,
                style = style.copy(color = color),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/**
 * Top-left HUD cluster (Items 1, 2, 3):
 * - Flat-left, slanted-right HP bar (#B53335 over #191D1C)
 * - Thin #F1EDE8 XP progress bar directly underneath (zero XP numbers)
 * - Stacked outlined Persian level label + numeral right AFTER the slanted end
 */
@Composable
fun HudPlayerStatusCluster(
    hp: Int,
    maxHp: Int,
    xpProgress: Float,
    level: Int,
    scale: Float,
    modifier: Modifier = Modifier,
) {
    val barWidth = 149.dp * scale
    val barHeight = 13.dp * scale
    val slant = 5.5.dp * scale
    val hpRatio = (hp.toFloat() / maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
    val clampedXp = xpProgress.coerceIn(0f, 1f)

    Row(
        modifier = modifier.testTag("hud_player_status"),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp * scale),
        ) {
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(barHeight),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val slantPx = slant.toPx()
                    val shape = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width, 0f)
                        lineTo(size.width - slantPx, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(shape, color = HudPlayerHpTrack.copy(alpha = 0.88f))
                    clipPath(shape) {
                        drawRect(
                            color = HudPlayerHpRed,
                            topLeft = Offset.Zero,
                            size = Size(size.width * hpRatio, size.height),
                        )
                    }
                    drawPath(
                        shape,
                        color = HudIvory.copy(alpha = 0.49f),
                        style = Stroke(width = 0.8.dp.toPx()),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(end = 10.dp * scale),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    HudOutlinedText(
                        text = "$hp / $maxHp",
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (7.2f * scale).sp,
                        ),
                        color = HudIvory,
                        outlineColor = Color(0xB0000000),
                        outlineWidthDp = 1.1.dp,
                        layoutDirection = LayoutDirection.Ltr,
                    )
                }
            }

            // Thin XP progress bar directly underneath (no XP text)
            Canvas(
                modifier = Modifier
                    .width(barWidth - slant)
                    .height(2.4.dp * scale),
            ) {
                drawRect(color = HudPlayerHpTrack.copy(alpha = 0.85f))
                drawRect(
                    color = HudIvory,
                    size = Size(size.width * clampedXp, size.height),
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp * scale))

        Column(
            modifier = Modifier.offset(y = (-2).dp * scale),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HudOutlinedText(
                text = "سطح",
                style = TextStyle(
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (6.8f * scale).sp,
                ),
                color = HudIvory,
                outlineWidthDp = 1.5.dp,
            )
            HudOutlinedText(
                text = toPersianDigits(level),
                style = TextStyle(
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (12.2f * scale).sp,
                ),
                color = HudIvory,
                outlineWidthDp = 1.8.dp,
                modifier = Modifier.offset(y = (-3).dp * scale),
            )
        }
    }
}

/**
 * Top-center dynamic target HP bar (Item 4):
 * Pointed hexagonal bar (#CC4144 over #181616) showing target name inside on the right
 * and target level inside on the left (only for creatures/enemies; static resources omit level).
 */
@Composable
fun HudTargetHealthBar(
    targetNameFa: String,
    targetHpFraction: Float,
    targetLevel: Int?,
    scale: Float,
    modifier: Modifier = Modifier,
) {
    val barWidth = 208.dp * scale
    val barHeight = 17.5.dp * scale
    val tipWidth = 6.dp * scale
    val fillRatio = targetHpFraction.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .width(barWidth)
            .height(barHeight)
            .testTag("hud_target_health_bar"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tipPx = tipWidth.toPx()
            val midY = size.height / 2f
            val hexPath = Path().apply {
                moveTo(tipPx, 0f)
                lineTo(size.width - tipPx, 0f)
                lineTo(size.width, midY)
                lineTo(size.width - tipPx, size.height)
                lineTo(tipPx, size.height)
                lineTo(0f, midY)
                close()
            }
            drawPath(hexPath, color = HudTargetHpTrack.copy(alpha = 0.91f))
            clipPath(hexPath) {
                drawRect(
                    color = HudTargetHpRed,
                    topLeft = Offset.Zero,
                    size = Size(size.width * fillRatio, size.height),
                )
            }
            drawPath(
                hexPath,
                color = HudIvory.copy(alpha = 0.50f),
                style = Stroke(width = 0.8.dp.toPx()),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 17.dp * scale),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (targetLevel != null) {
                HudOutlinedText(
                    text = "سطح ${toPersianDigits(targetLevel)}",
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (7.4f * scale).sp,
                    ),
                    color = HudIvory,
                    outlineColor = Color(0xA6000000),
                    outlineWidthDp = 1.0.dp,
                )
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            HudOutlinedText(
                text = targetNameFa,
                style = TextStyle(
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (8.0f * scale).sp,
                ),
                color = HudIvory,
                outlineColor = Color(0xA6000000),
                outlineWidthDp = 1.0.dp,
            )
        }
    }
}

/**
 * Golden VIP badge without circle background (Item 5).
 */
@Composable
fun HudVipBadge(
    scale: Float,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "vip_press",
    )

    Column(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .scale(pressScale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag("hud_vip_badge"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(id = R.drawable.ic_hud_vip),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(Color.Black.copy(alpha = 0.55f)),
                modifier = Modifier
                    .size(21.dp * scale)
                    .offset(x = 0.5.dp, y = 1.5.dp),
            )
            Image(
                painter = painterResource(id = R.drawable.ic_hud_vip),
                contentDescription = stringResource(R.string.hud_cd_vip),
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(21.dp * scale),
            )
        }
        HudOutlinedText(
            text = "VIP",
            style = TextStyle(
                fontFamily = VazirmatnFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (7.2f * scale).sp,
            ),
            color = HudVipGold,
            outlineColor = Color(0xE80A0C0F),
            outlineWidthDp = 1.5.dp,
            layoutDirection = LayoutDirection.Ltr,
            modifier = Modifier.offset(y = (-2).dp * scale),
        )
    }
}
