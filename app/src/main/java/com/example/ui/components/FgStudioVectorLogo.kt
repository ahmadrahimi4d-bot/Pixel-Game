package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
 * wide geometric wordmark ("FG STUDIO"), and subtitle ("FUTURE GENERATION STUDIO").
 *
 * Recreated strictly on a transparent canvas with proportions, bevel angles, negative-space
 * channel widths, and flat-terminal geometric glyphs faithful to the brand mark.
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

    val wordmarkWidth = emblemSize * 2.22f
    // Match the virtual 460:38 aspect ratio strictly so horizontal & vertical strokes are 100% uniform
    val wordmarkHeight = wordmarkWidth * (38f / 460f)

    Column(
        modifier = semanticsModifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        FgMonogramEmblem(
            size = emblemSize,
            scanGlowProgress = scanGlowProgress,
        )

        Spacer(modifier = Modifier.height(emblemSize * 0.14f))

        FgStudioWordmark(
            width = wordmarkWidth,
            height = wordmarkHeight,
            scanGlowProgress = scanGlowProgress,
        )

        if (showSubtitle) {
            Spacer(modifier = Modifier.height(emblemSize * 0.085f))
            FgStudioSubtitleRow(
                totalWidth = wordmarkWidth,
                fontSize = (emblemSize.value * 0.072f).coerceIn(7.5f, 11.5f).sp,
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
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height
            fun x(u: Float) = (u / 100f) * w
            fun y(v: Float) = (v / 100f) * h

            val brandGradient = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF1E70FF),
                    Color(0xFF11A8FF),
                    Color(0xFF00EFE0),
                ),
                start = Offset(x(10f), y(24f)),
                end = Offset(x(88f), y(86f)),
            )

            // Piece 1: True circular outer C arc flowing seamlessly into F's vertical stem + arms
            // Outer circle spans x=[8, 92] and y=[8, 92] (84x84 true 1:1 round silhouette).
            val mainFGPath = Path().apply {
                // Start at top-right slanted cut of outer cap
                moveTo(x(86f), y(8f))
                lineTo(x(50f), y(8f))
                // True circular top-left outer arc down to left tangent x=8
                cubicTo(x(23.5f), y(8f), x(8f), y(23.5f), x(8f), y(50f))
                // True circular bottom-left outer arc to flat bottom meeting F stem
                cubicTo(x(8f), y(76.5f), x(23.5f), y(92f), x(43.5f), y(92f))
                // Crisp vertical right wall of F stem up to underside of middle arm
                lineTo(x(43.5f), y(60.5f))
                lineTo(x(51f), y(60.5f))
                // Slanted / right tip of F middle arm
                lineTo(x(59.5f), y(48.5f))
                // Top of F middle arm back to sharp 90° junction with F stem
                lineTo(x(43.5f), y(48.5f))
                lineTo(x(43.5f), y(41f))
                // Underside of F upper arm out to slanted / tip
                lineTo(x(64.5f), y(41f))
                lineTo(x(73f), y(29f))
                lineTo(x(49f), y(29f))
                // Smooth inner curve connecting F upper arm to F vertical stem left wall (x=30.5)
                cubicTo(x(37f), y(29f), x(30.5f), y(34.5f), x(30.5f), y(46.5f))
                // Straight down F left stem wall until intersecting concentric inner C arc
                lineTo(x(30.5f), y(77f))
                // Concentric inner C arc sweeping up around left inner wall x=20.5 back to top cap
                cubicTo(x(24f), y(71f), x(20.5f), y(62f), x(20.5f), y(50f))
                cubicTo(x(20.5f), y(31f), x(31f), y(20.5f), x(50f), y(20.5f))
                lineTo(x(77.5f), y(20.5f))
                close()
            }

            // Piece 2: Lower-right G hook matching circular outer envelope (x=92, y=92) with sharp 90° corner
            val gHookPath = Path().apply {
                moveTo(x(69.5f), y(48.5f))
                lineTo(x(92f), y(48.5f))
                lineTo(x(92f), y(52f))
                // Circular outer bottom-right arc to flat bottom at x=51.5
                cubicTo(x(92f), y(77.5f), x(77f), y(92f), x(55f), y(92f))
                lineTo(x(51.5f), y(92f))
                lineTo(x(51.5f), y(79.5f))
                lineTo(x(55f), y(79.5f))
                // Concentric inner bottom-right curve up to sharp corner under G's crossbar
                cubicTo(x(70.5f), y(79.5f), x(79f), y(71.5f), x(79f), y(60.5f))
                lineTo(x(61f), y(60.5f))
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
        // Isotropic virtual coordinate box: 460 x 38 (uniform stroke thickness = 6.5)
        val sx = totalW / 460f
        val sy = totalH / 38f
        val sw = 6.5f * sx

        val fgBrush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF1D74FF), Color(0xFF11BEFF)),
            startX = 0f,
            endX = 112f * sx,
        )
        val studioColor = Color(0xFFF3F6FA)

        val flatStroke = Stroke(
            width = sw,
            cap = StrokeCap.Butt,
            join = StrokeJoin.Miter,
            miter = 8f,
        )

        // "F" in [0..40]: crisp 90-degree geometric filled bars
        val fBarW = 6.5f * sx
        val fBarH = 6.5f * sy
        drawRect(fgBrush, topLeft = Offset(0f, 4f * sy), size = Size(fBarW, 30f * sy))
        drawRect(fgBrush, topLeft = Offset(0f, 4f * sy), size = Size(40f * sx, fBarH))
        drawRect(fgBrush, topLeft = Offset(0f, 16.5f * sy), size = Size(34f * sx, fBarH))

        // "G" in [58..105]: wide squircle with flat top bar, crisp outer top-right gap, sharp crossbar corner
        val gPath = Path().apply {
            moveTo(104.5f * sx, 7.2f * sy)
            lineTo(72f * sx, 7.2f * sy)
            cubicTo(62.5f * sx, 7.2f * sy, 61.3f * sx, 10.2f * sy, 61.3f * sx, 17f * sy)
            lineTo(61.3f * sx, 21f * sy)
            cubicTo(61.3f * sx, 27.8f * sy, 62.5f * sx, 30.8f * sy, 72f * sx, 30.8f * sy)
            lineTo(94f * sx, 30.8f * sy)
            cubicTo(102.5f * sx, 30.8f * sy, 103.7f * sx, 27.8f * sy, 103.7f * sx, 21f * sy)
            lineTo(103.7f * sx, 19.2f * sy)
            lineTo(83f * sx, 19.2f * sy)
        }
        drawPath(gPath, brush = fgBrush, style = flatStroke)

        // "S" in [138..184]: wide flat-ended extended geometric S
        val sPath = Path().apply {
            moveTo(183f * sx, 7.2f * sy)
            lineTo(150f * sx, 7.2f * sy)
            cubicTo(142.2f * sx, 7.2f * sy, 141.3f * sx, 9.6f * sy, 141.3f * sx, 13.1f * sy)
            cubicTo(141.3f * sx, 16.6f * sy, 142.2f * sx, 19f * sy, 150f * sx, 19f * sy)
            lineTo(172f * sx, 19f * sy)
            cubicTo(179.8f * sx, 19f * sy, 180.7f * sx, 21.4f * sy, 180.7f * sx, 24.9f * sy)
            cubicTo(180.7f * sx, 28.4f * sy, 179.8f * sx, 30.8f * sy, 172f * sx, 30.8f * sy)
            lineTo(138.5f * sx, 30.8f * sy)
        }
        drawPath(sPath, color = studioColor, style = flatStroke)

        // "T" in [199..246]: crisp 90-degree geometric filled bars
        drawRect(studioColor, topLeft = Offset(199f * sx, 4f * sy), size = Size(47f * sx, fBarH))
        drawRect(studioColor, topLeft = Offset(219.2f * sx, 4f * sy), size = Size(fBarW, 30f * sy))

        // "U" in [263..309]: vertical flat top ends + squircle bottom
        val uPath = Path().apply {
            moveTo(266.3f * sx, 4f * sy)
            lineTo(266.3f * sx, 21f * sy)
            cubicTo(266.3f * sx, 27.8f * sy, 267.8f * sx, 30.8f * sy, 277f * sx, 30.8f * sy)
            lineTo(295f * sx, 30.8f * sy)
            cubicTo(304.2f * sx, 30.8f * sy, 305.7f * sx, 27.8f * sy, 305.7f * sx, 21f * sy)
            lineTo(305.7f * sx, 4f * sy)
        }
        drawPath(uPath, color = studioColor, style = flatStroke)

        // "D" in [328..374]: sharp 90-degree left corners + squircle right curve
        val dPath = Path().apply {
            moveTo(331.3f * sx, 7.2f * sy)
            lineTo(359.5f * sx, 7.2f * sy)
            cubicTo(369.2f * sx, 7.2f * sy, 370.7f * sx, 10.6f * sy, 370.7f * sx, 19f * sy)
            cubicTo(370.7f * sx, 27.4f * sy, 369.2f * sx, 30.8f * sy, 359.5f * sx, 30.8f * sy)
            lineTo(331.3f * sx, 30.8f * sy)
            close()
        }
        drawPath(dPath, color = studioColor, style = flatStroke)

        // "I" in [393..399.6]: crisp 90-degree geometric filled bar
        drawRect(studioColor, topLeft = Offset(393f * sx, 4f * sy), size = Size(fBarW, 30f * sy))

        // "O" in [415..460]: symmetric wide squircle ring matching G/U/D
        val oPath = Path().apply {
            moveTo(428f * sx, 7.2f * sy)
            lineTo(446f * sx, 7.2f * sy)
            cubicTo(455.2f * sx, 7.2f * sy, 456.7f * sx, 10.4f * sy, 456.7f * sx, 17f * sy)
            lineTo(456.7f * sx, 21f * sy)
            cubicTo(456.7f * sx, 27.6f * sy, 455.2f * sx, 30.8f * sy, 446f * sx, 30.8f * sy)
            lineTo(428f * sx, 30.8f * sy)
            cubicTo(418.8f * sx, 30.8f * sy, 417.3f * sx, 27.6f * sy, 417.3f * sx, 21f * sy)
            lineTo(417.3f * sx, 17f * sy)
            cubicTo(417.3f * sx, 10.4f * sy, 418.8f * sx, 7.2f * sy, 428f * sx, 7.2f * sy)
            close()
        }
        drawPath(oPath, color = studioColor, style = flatStroke)

        if (scanGlowProgress in 0.65f..1f) {
            val shimmerAlpha = (1f - (scanGlowProgress - 0.65f) / 0.35f).coerceIn(0f, 1f) * 0.40f
            val shimmerColor = Color(0xFF7AF7FF).copy(alpha = shimmerAlpha)
            drawRect(shimmerColor, topLeft = Offset(0f, 4f * sy), size = Size(fBarW, 30f * sy))
            drawRect(shimmerColor, topLeft = Offset(0f, 4f * sy), size = Size(40f * sx, fBarH))
            drawRect(shimmerColor, topLeft = Offset(0f, 16.5f * sy), size = Size(34f * sx, fBarH))
            drawPath(gPath, color = shimmerColor, style = flatStroke)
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
                    colors = listOf(Color(0x336B8199), Color(0xFF7A8FA6)),
                ),
                start = Offset(0f, center.y),
                end = Offset(size.width, center.y),
                strokeWidth = 0.9.dp.toPx(),
            )
        }

        Text(
            text = "FUTURE GENERATION STUDIO",
            color = Color(0xFFAEC0D4),
            fontSize = fontSize,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.SansSerif,
            letterSpacing = 2.1.sp,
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
                    colors = listOf(Color(0xFF7A8FA6), Color(0x336B8199)),
                ),
                start = Offset(0f, center.y),
                end = Offset(size.width, center.y),
                strokeWidth = 0.9.dp.toPx(),
            )
        }
    }
}
