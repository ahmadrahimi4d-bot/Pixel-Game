package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.StoryCatalog
import com.example.ui.components.ChamferedShape
import com.example.ui.components.GamePrologueSubtitlePlaque
import com.example.ui.components.GameTexturedButton
import com.example.ui.components.TexturedButtonStyle
import com.example.ui.theme.BorderCopper
import com.example.ui.theme.CopperBright
import com.example.ui.theme.CyanEnergy
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.ObsidianForest

/**
 * 3-Slide Hand-Painted Comic Prologue faithful to Section 5 of `Pixel_Storyline_Silent_Pulse.pdf`:
 * 1) Explorer pod in orbit above misty green planet struck by turquoise beam + red cockpit alert
 * 2) Crash among towering forest pines; smoke from wreckage & Narenj peeking from dark fern bush
 * 3) Pixel emerging in morning forest mist with icy peak & glowing broken portal pillar
 */
@Composable
fun PrologueScreen(onComplete: () -> Unit) {
    val slides = StoryCatalog.prologueSlides
    var index by remember { mutableIntStateOf(0) }
    val slide = slides[index]

    BackHandler {
        if (index > 0) index-- else onComplete()
    }

    val motion = rememberInfiniteTransition(label = "prologue_kenburns")
    val breathZoom by motion.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7_500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "prologue_zoom",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF03090E))
            .safeDrawingPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(ChamferedShape(14.dp))
                .border(2.dp, BorderCopper.copy(alpha = 0.85f), ChamferedShape(14.dp)),
        ) {
            Crossfade(
                targetState = slide.visualTag,
                animationSpec = tween(durationMillis = 520),
                label = "prologue_comic_scene",
            ) { tag ->
                val artRes = when (tag) {
                    "ORBIT" -> R.drawable.img_prologue_orbit
                    "CRASH" -> R.drawable.img_prologue_crash
                    else -> R.drawable.img_prologue_awaken
                }
                Image(
                    painter = painterResource(id = artRes),
                    contentDescription = slide.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(breathZoom),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to ObsidianForest.copy(alpha = 0.72f),
                            0.20f to Color.Transparent,
                            0.64f to Color.Transparent,
                            1.0f to ObsidianForest.copy(alpha = 0.92f),
                        )
                    ),
            )

            // Top Bar: Undistorted Natural-Aspect Bronze Badge + Undistorted Copper Skip Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GamePrologueSubtitlePlaque(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .widthIn(max = 340.dp)
                        .padding(end = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            slides.forEachIndexed { i, _ ->
                                val dotColor = when {
                                    i == index && index == 0 -> HealthCrimson
                                    i == index -> CyanEnergy
                                    i < index -> EmeraldGlow
                                    else -> BorderCopper.copy(alpha = 0.45f)
                                }
                                Box(
                                    modifier = Modifier
                                        .height(6.dp)
                                        .width(if (i == index) 18.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(dotColor),
                                )
                            }
                        }
                        Text(
                            text = "قاب ${index + 1} از ${slides.size} • ${slide.title}",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                            color = CopperBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                GameTexturedButton(
                    onClick = onComplete,
                    style = TexturedButtonStyle.COPPER,
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("prologue_skip_button"),
                ) {
                    Text("رد کردن", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            // Bottom Bar: Undistorted Natural-Aspect Wide Subtitle Plaque + Emerald Next Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                GamePrologueSubtitlePlaque(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 560.dp)
                        .padding(end = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = slide.caption,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Medium,
                            shadow = Shadow(Color.Black, Offset(0f, 1.5f), 3f),
                        ),
                        color = IvoryCream,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                GameTexturedButton(
                    onClick = {
                        if (index < slides.lastIndex) index++ else onComplete()
                    },
                    style = TexturedButtonStyle.EMERALD,
                    modifier = Modifier
                        .height(72.dp)
                        .testTag("prologue_next_button"),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ui_icon_play),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (index < slides.lastIndex) "اسلاید بعد" else "ورود به جنگل",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
