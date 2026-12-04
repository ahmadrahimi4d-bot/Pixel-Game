package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.HudIvory
import com.example.ui.theme.LocalGameHapticsEnabled
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun DrawScope.drawDiamondActionFrame(
    radius: Float,
    isLarge: Boolean,
) {
    val c = center
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color(0x700C1014),
            0.72f to Color(0x860A0E12),
            1f to Color(0xA0080B0F),
            center = c,
            radius = radius,
        ),
        radius = radius,
        center = c,
    )
    drawCircle(
        color = HudIvory.copy(alpha = 0.50f),
        radius = radius,
        center = c,
        style = Stroke(width = 0.85.dp.toPx()),
    )

    val outerR = radius + (if (isLarge) 3.1.dp.toPx() else 2.2.dp.toPx())
    val gapDeg = if (isLarge) 9.5f else 12.0f
    val arcStroke = if (isLarge) 0.75.dp.toPx() else 0.6.dp.toPx()
    val arcTopLeft = Offset(c.x - outerR, c.y - outerR)
    val arcSize = Size(outerR * 2f, outerR * 2f)

    for (i in 0 until 4) {
        drawArc(
            color = HudIvory.copy(alpha = 0.61f),
            startAngle = i * 90f + gapDeg,
            sweepAngle = 90f - 2f * gapDeg,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = arcStroke, cap = StrokeCap.Round),
        )
    }

    val dSize = if (isLarge) 2.0.dp.toPx() else 1.4.dp.toPx()
    for (i in 0 until 4) {
        val ang = i * PI / 2.0
        val dx = c.x + (cos(ang) * outerR).toFloat()
        val dy = c.y + (sin(ang) * outerR).toFloat()
        val diamond = Path().apply {
            moveTo(dx, dy - dSize)
            lineTo(dx + dSize, dy)
            lineTo(dx, dy + dSize)
            lineTo(dx - dSize, dy)
            close()
        }
        drawPath(diamond, color = HudIvory.copy(alpha = 0.88f))
    }
}

/**
 * Bottom-right Action Cluster (Items 15 & 16):
 * - Main Attack / Harvest circular button (74.dp * scale) with inner durability arc STRICTLY INSIDE
 * - Switch Weapon circular button (38.dp * scale) at top-left of Attack
 * - Dynamic Context Hand circular button (42.dp * scale) at bottom-left of Attack
 */
@Composable
fun HudActionCluster(
    attackMode: HudAttackMode,
    durabilityFraction: Float,
    showHandButton: Boolean,
    scale: Float,
    onAttackTap: () -> Unit,
    onSwitchWeaponTap: () -> Unit,
    onHandTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current

    val atkDiameter = 74.dp * scale
    val atkPad = 4.dp * scale
    val atkTotal = atkDiameter + atkPad * 2

    val switchDiameter = 38.dp * scale
    val switchPad = 3.dp * scale
    val switchTotal = switchDiameter + switchPad * 2

    val handDiameter = 42.dp * scale
    val handPad = 3.dp * scale
    val handTotal = handDiameter + handPad * 2

    val clusterWidth = 136.dp * scale
    val clusterHeight = 132.dp * scale

    // Exact centers scaled 1:1 from the 1600x760 PDF (1dp = 2px at scale=1)
    val atkCx = 92.dp * scale
    val atkCy = 76.dp * scale
    val switchCx = atkCx - 45.dp * scale
    val switchCy = atkCy - 47.dp * scale
    val handCx = atkCx - 68.dp * scale
    val handCy = atkCy + 16.dp * scale

    val atkBoxSize = maxOf(atkTotal, 48.dp)
    val switchBoxSize = maxOf(switchTotal, 48.dp)
    val handBoxSize = maxOf(handTotal, 48.dp)

    Box(modifier = modifier.size(width = clusterWidth, height = clusterHeight)) {
        // 15a: Switch Weapon (top-left of Attack)
        val switchInteraction = remember { MutableInteractionSource() }
        val switchPressed by switchInteraction.collectIsPressedAsState()
        val switchScale by animateFloatAsState(
            targetValue = if (switchPressed) 0.88f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "switch_press",
        )
        Box(
            modifier = Modifier
                .offset(x = switchCx - switchBoxSize / 2f, y = switchCy - switchBoxSize / 2f)
                .size(switchBoxSize)
                .scale(switchScale)
                .clickable(
                    interactionSource = switchInteraction,
                    indication = null,
                ) {
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSwitchWeaponTap()
                }
                .testTag("hud_switch_weapon_button"),
            contentAlignment = Alignment.Center,
        ) {
            Box(modifier = Modifier.size(switchTotal), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawDiamondActionFrame(radius = switchDiameter.toPx() / 2f, isLarge = false)
                }
                Image(
                    painter = painterResource(id = R.drawable.ic_hud_switch),
                    contentDescription = stringResource(R.string.hud_cd_switch_weapon),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(21.dp * scale),
                )
            }
        }

        // 15b: Dynamic Context Hand (bottom-left of Attack)
        if (showHandButton) {
            val handInteraction = remember { MutableInteractionSource() }
            val handPressed by handInteraction.collectIsPressedAsState()
            val handScale by animateFloatAsState(
                targetValue = if (handPressed) 0.88f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "hand_press",
            )
            Box(
                modifier = Modifier
                    .offset(x = handCx - handBoxSize / 2f, y = handCy - handBoxSize / 2f)
                    .size(handBoxSize)
                    .scale(handScale)
                    .clickable(
                        interactionSource = handInteraction,
                        indication = null,
                    ) {
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onHandTap()
                    }
                    .testTag("hud_pickup_hand_button"),
                contentAlignment = Alignment.Center,
            ) {
                Box(modifier = Modifier.size(handTotal), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawDiamondActionFrame(radius = handDiameter.toPx() / 2f, isLarge = false)
                    }
                    Image(
                        painter = painterResource(id = R.drawable.ic_hud_hand),
                        contentDescription = stringResource(R.string.hud_cd_pickup_hand),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(26.dp * scale),
                    )
                }
            }
        }

        // 16: Main Attack / Harvest Button with thin circular durability line STRICTLY INSIDE
        val atkInteraction = remember { MutableInteractionSource() }
        val atkPressed by atkInteraction.collectIsPressedAsState()
        val atkScale by animateFloatAsState(
            targetValue = if (atkPressed) 0.90f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "attack_press",
        )
        val clampedDur = durabilityFraction.coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .offset(x = atkCx - atkBoxSize / 2f, y = atkCy - atkBoxSize / 2f)
                .size(atkBoxSize)
                .scale(atkScale)
                .clickable(
                    interactionSource = atkInteraction,
                    indication = null,
                ) {
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAttackTap()
                }
                .testTag("hud_attack_button"),
            contentAlignment = Alignment.Center,
        ) {
            Box(modifier = Modifier.size(atkTotal), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = atkDiameter.toPx() / 2f
                    drawDiamondActionFrame(radius = r, isLarge = true)

                    // Thin circular durability ring STRICTLY INSIDE the circle
                    val durR = r - 5.5.dp.toPx()
                    drawCircle(
                        color = HudIvory.copy(alpha = 0.18f),
                        radius = durR,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                    drawArc(
                        color = HudIvory.copy(alpha = 0.93f),
                        startAngle = -90f,
                        sweepAngle = 360f * clampedDur,
                        useCenter = false,
                        topLeft = Offset(center.x - durR, center.y - durR),
                        size = Size(durR * 2f, durR * 2f),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                Image(
                    painter = painterResource(id = attackMode.iconRes),
                    contentDescription = attackMode.labelFa,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(35.dp * scale),
                )
            }
        }
    }
}
