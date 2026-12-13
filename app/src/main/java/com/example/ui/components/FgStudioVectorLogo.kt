package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Clean, background-free programmatic vector recreation of the FG Studio emblem,
 * geometric wordmark ("FG STUDIO"), and subtitle ("FUTURE GENERATION STUDIO").
 *
 * Designed strictly on a transparent canvas so it blends seamlessly onto any backdrop
 * without rectangular borders or raster artifacts.
 */
@Composable
fun FgStudioVectorLogo(
    contentDescription: String?,
    modifier: Modifier = Modifier,
    emblemSize: Dp = 112.dp,
    showSubtitle: Boolean = true,
    scanGlowProgress: Float = -1f,
) {
    val semanticsModifier = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }

    Column(
        modifier = semanticsModifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        FgMonogramEmblem(
            size = emblemSize,
            scanGlowProgress = scanGlowProgress,
        )

        Spacer(modifier = Modifier.height(emblemSize * 0.16f))

        FgStudioWordmark(
            width = emblemSize * 2.55f,
            height = emblemSize * 0.25f,
            scanGlowProgress = scanGlowProgress,
        )

        if (showSubtitle) {
            Spacer(modifier = Modifier.height(emblemSize * 0.08f))
            FgStudioSubtitleRow(
                totalWidth = emblemSize * 2.65f,
                fontSize = (emblemSize.value * 0.085f).coerceIn(8f, 13f).sp,
            )
        }
    }
}

@Composable
fun FgMonogramEmblem(
    size: Dp,
    modifier: Modifier = Modifier,
    scanGlowProgress: Float = -1f,
) {
    Box(modifier = modifier.size(size)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            fun x(u: Float) = (u / 100f) * w
            fun y(v: Float) = (v / 100f) * h

            val brandGradient = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF1E6DFF),
                    Color(0xFF15AEFF),
                    Color(0xFF00F0E0),
                ),
                start = Offset(x(10f), y(28f)),
                end = Offset(x(88f), y(90f)),
            )

            // Piece 1: Outer C/G cap & left curve flowing smoothly into F's vertical stem + upper & middle arms
            val mainFGPath = Path().apply {
                // Start at top-right slanted cut of outer cap
                moveTo(x(77f), y(8f))
                lineTo(x(45f), y(8f))
                // Outer top-left curve down to left wall
                cubicTo(x(22f), y(8f), x(13f), y(21f), x(13f), y(43f))
                lineTo(x(13f), y(57f))
                // Outer bottom-left curve down to flat bottom meeting F stem
                cubicTo(x(13f), y(78f), x(23f), y(91f), x(44f), y(91f))
                lineTo(x(45.5f), y(91f))
                // Up right wall of F stem to middle arm bottom
                lineTo(x(45.5f), y(60.5f))
                lineTo(x(54.5f), y(60.5f))
                // Slanted cut of F middle arm (/)
                lineTo(x(62f), y(48.5f))
                lineTo(x(45.5f), y(48.5f))
                // Up to F upper arm bottom
                lineTo(x(45.5f), y(40.5f))
                lineTo(x(65f), y(40.5f))
                // Slanted cut of F upper arm (/)
                lineTo(x(72.5f), y(28.5f))
                lineTo(x(47f), y(28.5f))
                // Smooth inner curve from F upper arm into F vertical stem left wall
                cubicTo(x(37f), y(28.5f), x(33.5f), y(33.5f), x(33.5f), y(43f))
                lineTo(x(33.5f), y(75.5f))
                // Inner U-turn at bottom-left inside the C hollow
                cubicTo(x(28.5f), y(75.5f), x(25f), y(69f), x(25f), y(57f))
                lineTo(x(25f), y(43f))
                // Inner top-left curve back to top cap
                cubicTo(x(25f), y(27f), x(32f), y(20f), x(46f), y(20f))
                lineTo(x(69.5f), y(20f))
                // Slanted cut back to start
                close()
            }

            // Piece 2: Independent lower-right G hook separated by clean uniform gaps
            val gHookPath = Path().apply {
                // Start at top-left slanted bevel of G's crossbar
                moveTo(x(70f), y(48.5f))
                lineTo(x(87f), y(48.5f))
                lineTo(x(87f), y(58f))
                // Outer bottom-right sweep of G
                cubicTo(x(87f), y(78f), x(77f), y(91f), x(55.5f), y(91f))
                lineTo(x(52.5f), y(91f))
                lineTo(x(52.5f), y(79f))
                lineTo(x(55.5f), y(79f))
                // Inner bottom-right curve up to underside of G crossbar
                cubicTo(x(69f), y(79f), x(75f), y(72f), x(75f), y(60.5f))
                lineTo(x(62.5f), y(60.5f))
                close()
            }

            drawPath(path = mainFGPath, brush = brandGradient)
            drawPath(path = gHookPath, brush = brandGradient)

            // Subtle cyan telemetry highlight when scanline passes over emblem
            if (scanGlowProgress in 0f..1f) {
                val center = scanGlowProgress
                val highlightBrush = Brush.verticalGradient(
                    0f to Color.Transparent,
                    (center - 0.14f).coerceIn(0f, 1f) to Color.Transparent,
                    center.coerceIn(0f, 1f) to Color(0x887AF7FF),
                    (center + 0.14f).coerceIn(0f, 1f) to Color.Transparent,
                    1f to Color.Transparent,
                )
                drawPath(path = mainFGPath, brush = highlightBrush)
                drawPath(path = gHookPath, brush = highlightBrush)
            }
        }
    }
}

@Composable
private fun FgStudioWordmark(
    width: Dp,
    height: Dp,
    scanGlowProgress: Float = -1f,
) {
    Canvas(modifier = Modifier.width(width).height(height)) {
        val totalW = this.size.width
        val totalH = this.size.height
        // Virtual coordinate box: 420 x 44
        val sx = totalW / 420f
        val sy = totalH / 44f
        val sw = 5.4f * sx

        val fgBrush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF1D74FF), Color(0xFF14C2FF)),
            startX = 0f,
            endX = 110f * sx,
        )
        val studioColor = Color(0xFFF3F6FA)

        val fgStroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val studioStroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // "F" in [10..42]
        val fPath = Path().apply {
            moveTo(10f * sx, 38f * sy)
            lineTo(10f * sx, 7f * sy)
            lineTo(42f * sx, 7f * sy)
            moveTo(10f * sx, 22f * sy)
            lineTo(36f * sx, 22f * sy)
        }
        drawPath(fPath, brush = fgBrush, style = fgStroke)

        // "G" in [58..96] (wide futuristic rounded-rect G with flat top & inner crossbar)
        val gPath = Path().apply {
            moveTo(95f * sx, 11f * sy)
            lineTo(90f * sx, 7f * sy)
            lineTo(68f * sx, 7f * sy)
            cubicTo(60f * sx, 7f * sy, 58f * sx, 11f * sy, 58f * sx, 18f * sy)
            lineTo(58f * sx, 27f * sy)
            cubicTo(58f * sx, 34f * sy, 60f * sx, 38f * sy, 68f * sx, 38f * sy)
            lineTo(86f * sx, 38f * sy)
            cubicTo(94f * sx, 38f * sy, 96f * sx, 34f * sy, 96f * sx, 27f * sy)
            lineTo(96f * sx, 22f * sy)
            lineTo(78f * sx, 22f * sy)
        }
        drawPath(gPath, brush = fgBrush, style = fgStroke)

        // "S" in [132..168]
        val sPath = Path().apply {
            moveTo(166f * sx, 10f * sy)
            cubicTo(164f * sx, 7f * sy, 160f * sx, 7f * sy, 152f * sx, 7f * sy)
            lineTo(142f * sx, 7f * sy)
            cubicTo(135f * sx, 7f * sy, 132f * sx, 10f * sy, 132f * sx, 14.5f * sy)
            cubicTo(132f * sx, 19.5f * sy, 135f * sx, 22f * sy, 142f * sx, 22f * sy)
            lineTo(158f * sx, 22f * sy)
            cubicTo(165f * sx, 22f * sy, 168f * sx, 25f * sy, 168f * sx, 30f * sy)
            cubicTo(168f * sx, 35f * sy, 165f * sx, 38f * sy, 158f * sx, 38f * sy)
            lineTo(142f * sx, 38f * sy)
            cubicTo(136f * sx, 38f * sy, 133f * sx, 37f * sy, 131f * sx, 34.5f * sy)
        }
        drawPath(sPath, color = studioColor, style = studioStroke)

        // "T" in [186..224]
        val tPath = Path().apply {
            moveTo(186f * sx, 7f * sy)
            lineTo(224f * sx, 7f * sy)
            moveTo(205f * sx, 7f * sy)
            lineTo(205f * sx, 38f * sy)
        }
        drawPath(tPath, color = studioColor, style = studioStroke)

        // "U" in [242..278]
        val uPath = Path().apply {
            moveTo(242f * sx, 7f * sy)
            lineTo(242f * sx, 27f * sy)
            cubicTo(242f * sx, 35f * sy, 246f * sx, 38f * sy, 254f * sx, 38f * sy)
            lineTo(266f * sx, 38f * sy)
            cubicTo(274f * sx, 38f * sy, 278f * sx, 35f * sy, 278f * sx, 27f * sy)
            lineTo(278f * sx, 7f * sy)
        }
        drawPath(uPath, color = studioColor, style = studioStroke)

        // "D" in [298..334]
        val dPath = Path().apply {
            moveTo(298f * sx, 38f * sy)
            lineTo(298f * sx, 7f * sy)
            lineTo(318f * sx, 7f * sy)
            cubicTo(329f * sx, 7f * sy, 334f * sx, 12f * sy, 334f * sx, 22.5f * sy)
            cubicTo(334f * sx, 33f * sy, 329f * sx, 38f * sy, 318f * sx, 38f * sy)
            close()
        }
        drawPath(dPath, color = studioColor, style = studioStroke)

        // "I" in [354]
        val iPath = Path().apply {
            moveTo(354f * sx, 7f * sy)
            lineTo(354f * sx, 38f * sy)
        }
        drawPath(iPath, color = studioColor, style = studioStroke)

        // "O" in [374..410]
        val oPath = Path().apply {
            moveTo(386f * sx, 7f * sy)
            lineTo(398f * sx, 7f * sy)
            cubicTo(407f * sx, 7f * sy, 410f * sx, 11f * sy, 410f * sx, 18f * sy)
            lineTo(410f * sx, 27f * sy)
            cubicTo(410f * sx, 34f * sy, 407f * sx, 38f * sy, 398f * sx, 38f * sy)
            lineTo(386f * sx, 38f * sy)
            cubicTo(377f * sx, 38f * sy, 374f * sx, 34f * sy, 374f * sx, 27f * sy)
            lineTo(374f * sx, 18f * sy)
            cubicTo(374f * sx, 11f * sy, 377f * sx, 7f * sy, 386f * sx, 7f * sy)
            close()
        }
        drawPath(oPath, color = studioColor, style = studioStroke)

        if (scanGlowProgress in 0.65f..1f) {
            val shimmerAlpha = (1f - (scanGlowProgress - 0.65f) / 0.35f).coerceIn(0f, 1f) * 0.45f
            val glowStroke = Stroke(width = sw * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(fPath, color = Color(0xFF7AF7FF).copy(alpha = shimmerAlpha), style = glowStroke)
            drawPath(gPath, color = Color(0xFF7AF7FF).copy(alpha = shimmerAlpha), style = glowStroke)
        }
    }
}

@Composable
private fun FgStudioSubtitleRow(
    totalWidth: Dp,
    fontSize: TextUnit,
) {
    Row(
        modifier = Modifier.width(totalWidth),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(1.dp),
        ) {
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color(0xFF6B8199)),
                ),
                start = Offset(0f, center.y),
                end = Offset(size.width, center.y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        Text(
            text = "FUTURE GENERATION STUDIO",
            color = Color(0xFFB5C5D6),
            fontSize = fontSize,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.SansSerif,
            letterSpacing = 2.4.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )

        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(1.dp),
        ) {
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF6B8199), Color.Transparent),
                ),
                start = Offset(0f, center.y),
                end = Offset(size.width, center.y),
                strokeWidth = 1.dp.toPx(),
            )
        }
    }
}
