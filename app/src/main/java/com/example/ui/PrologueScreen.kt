package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.PrologueSoundEngine
import com.example.game.PrologueSlide
import com.example.game.StoryCatalog
import com.example.ui.components.ChamferedHudSurface
import com.example.ui.components.ChamferedShape
import com.example.ui.components.GameDustMotesLayer
import com.example.ui.components.HudCleanText
import com.example.ui.components.toPersianDigits
import com.example.ui.theme.BorderCopper
import com.example.ui.theme.CopperBright
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanEnergy
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.HudIvory
import com.example.ui.theme.HudVipGold
import com.example.ui.theme.LocalGameHapticsEnabled
import com.example.ui.theme.ObsidianForest
import com.example.ui.theme.VazirmatnFontFamily
import kotlinx.coroutines.delay

/**
 * 3-Act Right-to-Left Living Motion Comic Prologue:
 * Act 1 (ORBIT): Silent space scout ship patrol -> cyan pulse navigation lock -> atmospheric dive
 * Act 2 (CRASH): Night pine treetop shatter -> smoking wreck in mud trench -> shy timid fox eyes peeking from moonlit ferns
 * Act 3 (AWAKEN): Waking in cracked cockpit -> stepping into dawn fog -> facing glowing broken ancient portal
 */
@Composable
fun PrologueScreen(onComplete: () -> Unit) {
    val slides = StoryCatalog.prologueSlides
    var actIndex by remember { mutableIntStateOf(0) }
    val slide = slides[actIndex]
    var soundEnabled by remember { mutableStateOf(true) }

    var revealedBeats by remember(actIndex) { mutableIntStateOf(1) }
    LaunchedEffect(actIndex) {
        revealedBeats = 1
        PrologueSoundEngine.playBeatCue(actIndex, 0, soundEnabled)
        delay(2400L)
        if (revealedBeats < 2) {
            revealedBeats = 2
            PrologueSoundEngine.playBeatCue(actIndex, 1, soundEnabled)
        }
        delay(2400L)
        if (revealedBeats < 3) {
            revealedBeats = 3
            PrologueSoundEngine.playBeatCue(actIndex, 2, soundEnabled)
        }
    }

    val haptics = LocalHapticFeedback.current
    val hapticsOn = LocalGameHapticsEnabled.current

    BackHandler {
        if (actIndex > 0) {
            actIndex--
        } else {
            onComplete()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070A0E))
                .pointerInput(Unit) {
                    detectTapGestures {
                        if (revealedBeats < 3) revealedBeats = 3
                    }
                }
                .safeDrawingPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            val uiScale = (maxHeight / 380.dp).coerceIn(0.86f, 1.24f)

            // Act-matched atmospheric background glow + subtle floating dust motes
            PrologueActBackdropGlow(actIndex = actIndex)
            GameDustMotesLayer(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (actIndex == 2) 0.45f else 0.25f),
            )

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp * uiScale),
            ) {
                PrologueTopBar(
                    actIndex = actIndex,
                    totalActs = slides.size,
                    slideTitle = slide.title,
                    soundEnabled = soundEnabled,
                    onToggleSound = {
                        if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        soundEnabled = !soundEnabled
                    },
                    onSkip = {
                        if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onComplete()
                    },
                )

                // Middle Stage: 3-Panel RTL Cascading Motion Comic
                AnimatedContent(
                    targetState = slide,
                    transitionSpec = {
                        fadeIn(tween(340, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(240, easing = FastOutSlowInEasing))
                    },
                    label = "prologue_act_transition",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) { activeSlide ->
                    PrologueRtlComicStage(
                        slide = activeSlide,
                        revealedBeats = if (activeSlide.index == actIndex) revealedBeats else 3,
                        uiScale = uiScale,
                    )
                }

                // Bottom Bar: Next CTA (Right) + 3-Beat Synced Narration Plaque (Center) + Prev CTA (Left)
                PrologueBottomBar(
                    slide = slide,
                    actIndex = actIndex,
                    isLastAct = actIndex == slides.lastIndex,
                    revealedBeats = revealedBeats,
                    uiScale = uiScale,
                    onPrev = {
                        if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (actIndex > 0) actIndex--
                    },
                    onNext = {
                        if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (actIndex < slides.lastIndex) {
                            actIndex++
                        } else {
                            onComplete()
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun PrologueActBackdropGlow(actIndex: Int) {
    val rightGlow = when (actIndex) {
        0 -> CyanEnergy.copy(alpha = 0.14f)
        1 -> BorderCopper.copy(alpha = 0.16f)
        else -> HudVipGold.copy(alpha = 0.14f)
    }
    val leftGlow = when (actIndex) {
        0 -> HealthCrimson.copy(alpha = 0.12f)
        1 -> CopperBright.copy(alpha = 0.12f)
        else -> CyanEnergy.copy(alpha = 0.14f)
    }
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(rightGlow, Color.Transparent),
                center = Offset(size.width * 0.82f, size.height * 0.30f),
                radius = size.maxDimension * 0.55f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(leftGlow, Color.Transparent),
                center = Offset(size.width * 0.18f, size.height * 0.55f),
                radius = size.maxDimension * 0.52f,
            ),
        )
    }
}

@Composable
private fun PrologueTopBar(
    actIndex: Int,
    totalActs: Int,
    slideTitle: String,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onSkip: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Top-Right in RTL: Act progress pills & localized act counter
        ChamferedHudSurface(
            chamfer = 8.dp,
            fillColor = Color(0xEC0E141C),
            outerBorderColor = CyanEnergy.copy(alpha = 0.55f),
            innerPlateBorderColor = BorderCopper.copy(alpha = 0.35f),
            cornerTicksColor = CyanBright.copy(alpha = 0.65f),
            modifier = Modifier
                .weight(1f, fill = false)
                .widthIn(max = 360.dp)
                .testTag("prologue_act_badge"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    repeat(totalActs) { idx ->
                        val color = when {
                            idx == actIndex && actIndex == 0 -> CyanEnergy
                            idx == actIndex -> CopperBright
                            idx < actIndex -> BorderCopper.copy(alpha = 0.85f)
                            else -> Color(0xFF334150)
                        }
                        Box(
                            modifier = Modifier
                                .height(5.dp)
                                .width(if (idx == actIndex) 18.dp else 10.dp)
                                .clip(CircleShape)
                                .background(color),
                        )
                    }
                }
                HudCleanText(
                    text = stringResource(
                        R.string.prologue_act_counter_fmt,
                        toPersianDigits(actIndex + 1),
                        toPersianDigits(totalActs),
                        slideTitle,
                    ),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = HudIvory,
                )
            }
        }

        // Top-Left in RTL: Sound toggle + Skip button (48.dp min touch targets)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChamferedHudSurface(
                chamfer = 8.dp,
                fillColor = Color(0xED131A22),
                outerBorderColor = if (soundEnabled) CyanEnergy.copy(alpha = 0.65f) else BorderCopper.copy(alpha = 0.55f),
                innerPlateBorderColor = CopperBright.copy(alpha = 0.22f),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(ChamferedShape(8.dp))
                    .clickable(onClick = onToggleSound)
                    .testTag("prologue_sound_button"),
            ) {
                Box(
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = stringResource(
                            if (soundEnabled) R.string.prologue_cd_sound_on else R.string.prologue_cd_sound_off,
                        ),
                        tint = if (soundEnabled) CyanBright else CopperBright.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            ChamferedHudSurface(
                chamfer = 8.dp,
                fillColor = Color(0xED131A22),
                outerBorderColor = BorderCopper.copy(alpha = 0.72f),
                innerPlateBorderColor = CopperBright.copy(alpha = 0.25f),
                modifier = Modifier
                    .defaultMinSize(minWidth = 96.dp, minHeight = 48.dp)
                    .clip(ChamferedShape(8.dp))
                    .clickable(onClick = onSkip)
                    .testTag("prologue_skip_button"),
            ) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.prologue_cd_skip),
                        tint = CopperBright,
                        modifier = Modifier.size(16.dp),
                    )
                    HudCleanText(
                        text = stringResource(R.string.prologue_skip),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = HudIvory,
                    )
                }
            }
        }
    }
}

@Composable
private fun PrologueRtlComicStage(
    slide: PrologueSlide,
    revealedBeats: Int,
    uiScale: Float,
) {
    val drawables = remember(slide.index) { resolveActPanelDrawables(slide.index) }
    val borderAccents = remember {
        listOf(CopperBright, CyanEnergy, HudVipGold)
    }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(6.dp * uiScale),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (panelIdx in 0 until 3) {
            val isRevealed = revealedBeats >= panelIdx + 1
            val topStagger: Dp = (panelIdx * 7).dp * uiScale
            val bottomStagger: Dp = ((2 - panelIdx) * 7).dp * uiScale

            PrologueComicPanelCard(
                drawableRes = drawables[panelIdx],
                label = slide.panelLabels.getOrElse(panelIdx) { "" },
                actIndex = slide.index,
                panelIndex = panelIdx,
                isRevealed = isRevealed,
                accentColor = borderAccents[panelIdx],
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(top = topStagger, bottom = bottomStagger)
                    .testTag("prologue_panel_${slide.index}_$panelIdx"),
            )

            if (panelIdx < 2) {
                val arrowActive = revealedBeats >= panelIdx + 2
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = borderAccents[panelIdx].copy(alpha = if (arrowActive) 0.9f else 0.25f),
                    modifier = Modifier.size(20.dp * uiScale),
                )
            }
        }
    }
}

@Composable
private fun PrologueComicPanelCard(
    drawableRes: Int,
    label: String,
    actIndex: Int,
    panelIndex: Int,
    isRevealed: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val panelAlpha by animateFloatAsState(
        targetValue = if (isRevealed) 1f else 0.14f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "panel_alpha",
    )
    val panelScale by animateFloatAsState(
        targetValue = if (isRevealed) 1f else 0.94f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "panel_scale",
    )
    val shape = ChamferedShape(11.dp)

    Box(
        modifier = modifier
            .scale(panelScale)
            .alpha(panelAlpha)
            .clip(shape)
            .background(ObsidianForest)
            .border(
                width = if (isRevealed) 1.7.dp else 1.dp,
                color = accentColor.copy(alpha = if (isRevealed) 0.88f else 0.3f),
                shape = shape,
            ),
    ) {
        PrologueLivingPanelArtwork(
            drawableRes = drawableRes,
            contentDescription = label,
            actIndex = actIndex,
            panelIndex = panelIndex,
            isRevealed = isRevealed,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle vignette edge for comic frame depth
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x5205080C),
                        0.25f to Color.Transparent,
                        0.75f to Color.Transparent,
                        1.0f to Color(0x8805080C),
                    ),
                ),
        )

        // Top-Right RTL step label pill inside panel
        if (label.isNotEmpty()) {
            ChamferedHudSurface(
                chamfer = 6.dp,
                fillColor = Color(0xE00A0F16),
                outerBorderColor = accentColor.copy(alpha = 0.78f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(7.dp),
            ) {
                HudCleanText(
                    text = label,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = HudIvory,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun PrologueBottomBar(
    slide: PrologueSlide,
    actIndex: Int,
    isLastAct: Boolean,
    revealedBeats: Int,
    uiScale: Float,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    val beatColors = remember { listOf(CopperBright, CyanEnergy, HudVipGold) }
    val beats = slide.captionBeats.ifEmpty { slide.caption.lines() }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp * uiScale),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Bottom-Right in RTL: Primary Next / Enter Forest button
        val ctaFill = if (isLastAct) Color(0xFF145848) else Color(0xFF7B401D)
        val ctaBorder = if (isLastAct) EmeraldGlow else CopperBright
        ChamferedHudSurface(
            chamfer = 9.dp,
            fillColor = ctaFill,
            outerBorderColor = ctaBorder.copy(alpha = 0.92f),
            innerPlateBorderColor = HudIvory.copy(alpha = 0.25f),
            cornerTicksColor = ctaBorder,
            modifier = Modifier
                .defaultMinSize(minWidth = 132.dp, minHeight = 52.dp)
                .clip(ChamferedShape(9.dp))
                .clickable(onClick = onNext)
                .testTag("prologue_next_button"),
        ) {
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 52.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HudCleanText(
                    text = stringResource(
                        if (isLastAct) R.string.prologue_enter_forest else R.string.prologue_next_act,
                    ),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = HudIvory,
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.prologue_cd_next),
                    tint = HudIvory,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Center: 3-Beat Synced Narration Plaque
        ChamferedHudSurface(
            chamfer = 10.dp,
            fillColor = Color(0xF00B1017),
            outerBorderColor = BorderCopper.copy(alpha = 0.72f),
            innerPlateBorderColor = CyanEnergy.copy(alpha = 0.26f),
            cornerTicksColor = CopperBright.copy(alpha = 0.75f),
            modifier = Modifier
                .weight(1f)
                .testTag("prologue_caption_plaque"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp * uiScale),
                verticalArrangement = Arrangement.spacedBy(3.dp * uiScale),
            ) {
                beats.forEachIndexed { lineIdx, lineText ->
                    val lineVisible = revealedBeats >= lineIdx + 1
                    val lineAlpha by animateFloatAsState(
                        targetValue = if (lineVisible) 1f else 0.14f,
                        animationSpec = tween(durationMillis = 360),
                        label = "caption_beat_alpha_$lineIdx",
                    )
                    val offsetSlide by animateFloatAsState(
                        targetValue = if (lineVisible) 0f else -8f,
                        animationSpec = tween(durationMillis = 360),
                        label = "caption_beat_slide_$lineIdx",
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(lineAlpha)
                            .offset(x = offsetSlide.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(beatColors.getOrElse(lineIdx) { CopperBright }),
                        )
                        Text(
                            text = lineText,
                            style = TextStyle(
                                fontFamily = VazirmatnFontFamily,
                                fontWeight = if (lineIdx == 2) FontWeight.Bold else FontWeight.Medium,
                                fontSize = (11.5f * uiScale).coerceIn(10.5f, 13f).sp,
                                lineHeight = (16.5f * uiScale).sp,
                                shadow = Shadow(Color(0xD9000000), Offset(0f, 1.5f), 3f),
                            ),
                            color = if (lineIdx == 2) Color(0xFFFFE5BE) else HudIvory,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Bottom-Left in RTL: Previous Act button (kept symmetric with spacer on Act 1)
        if (actIndex > 0) {
            ChamferedHudSurface(
                chamfer = 9.dp,
                fillColor = Color(0xED131A22),
                outerBorderColor = BorderCopper.copy(alpha = 0.72f),
                innerPlateBorderColor = CopperBright.copy(alpha = 0.25f),
                modifier = Modifier
                    .defaultMinSize(minWidth = 116.dp, minHeight = 52.dp)
                    .clip(ChamferedShape(9.dp))
                    .clickable(onClick = onPrev)
                    .testTag("prologue_prev_button"),
            ) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 52.dp)
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.prologue_cd_prev),
                        tint = CopperBright,
                        modifier = Modifier.size(18.dp),
                    )
                    HudCleanText(
                        text = stringResource(R.string.prologue_prev_act),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = HudIvory,
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.width(116.dp))
        }
    }
}

private fun resolveActPanelDrawables(actIndex: Int): List<Int> = when (actIndex) {
    0 -> listOf(
        R.drawable.img_prologue_1_1,
        R.drawable.img_prologue_1_2,
        R.drawable.img_prologue_1_3,
    )
    1 -> listOf(
        R.drawable.img_prologue_2_1,
        R.drawable.img_prologue_2_2,
        R.drawable.img_prologue_2_3,
    )
    else -> listOf(
        R.drawable.img_prologue_3_1,
        R.drawable.img_prologue_3_2,
        R.drawable.img_prologue_3_3,
    )
}
