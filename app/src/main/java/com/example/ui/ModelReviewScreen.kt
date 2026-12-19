package com.example.ui

import android.content.Context
import android.os.Build
import android.util.Log
import android.view.Choreographer
import android.view.Surface
import android.view.SurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.scene3d.AtmosphereLightingState
import com.example.scene3d.FilamentMath
import com.example.scene3d.ForestTreeGlbBuilder
import com.example.scene3d.ForestTreeVariant
import com.example.scene3d.OakPaintedCardTreeBuilder
import com.example.scene3d.RealTimeDayNightCycle
import com.example.scene3d.ScenePerfStats
import com.example.ui.components.ChamferedHudSurface
import com.example.ui.components.ChamferedShape
import com.example.ui.components.HudCleanText
import com.example.ui.components.toPersianDigits
import com.example.ui.theme.BorderCopper
import com.example.ui.theme.CopperBright
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanEnergy
import com.example.ui.theme.HudIvory
import com.google.android.filament.Camera
import com.google.android.filament.ColorGrading
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.Filament
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.Renderer
import com.google.android.filament.Scene
import com.google.android.filament.Skybox
import com.google.android.filament.SwapChain
import com.google.android.filament.Texture
import com.google.android.filament.ToneMapper
import com.google.android.filament.View
import com.google.android.filament.Viewport
import com.google.android.filament.android.DisplayHelper
import com.google.android.filament.android.UiHelper
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.FilamentAsset
import com.google.android.filament.gltfio.Gltfio
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.gltfio.UbershaderProvider
import com.google.android.filament.utils.Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class ReviewModelKind(
    val variant: ForestTreeVariant?,
    val titleFa: String,
    val specFa: String,
    val focusHeightMeters: Float,
    val defaultDistance: Float,
    val defaultYawDeg: Float,
) {
    OAK_PAINTED_TEST(
        variant = null,
        titleFa = "بلوط نقاشی‌شده",
        specFa = "تست ۲.۵ بعدی · تنه سه‌بعدی + برگ نقاشی‌شده",
        focusHeightMeters = 2.25f,
        defaultDistance = 9.2f,
        defaultYawDeg = 6f,
    ),
    BROADLEAF_OAK(
        variant = ForestTreeVariant.BROADLEAF_OAK,
        titleFa = ForestTreeVariant.BROADLEAF_OAK.titleFa,
        specFa = ForestTreeVariant.BROADLEAF_OAK.specFa,
        focusHeightMeters = ForestTreeVariant.BROADLEAF_OAK.focusHeightMeters,
        defaultDistance = ForestTreeVariant.BROADLEAF_OAK.defaultOrbitDistance,
        defaultYawDeg = ForestTreeVariant.BROADLEAF_OAK.defaultYawDeg,
    ),
    SLENDER_YOUNG(
        variant = ForestTreeVariant.SLENDER_YOUNG,
        titleFa = ForestTreeVariant.SLENDER_YOUNG.titleFa,
        specFa = ForestTreeVariant.SLENDER_YOUNG.specFa,
        focusHeightMeters = ForestTreeVariant.SLENDER_YOUNG.focusHeightMeters,
        defaultDistance = ForestTreeVariant.SLENDER_YOUNG.defaultOrbitDistance,
        defaultYawDeg = ForestTreeVariant.SLENDER_YOUNG.defaultYawDeg,
    ),
    LAYERED_PINE(
        variant = ForestTreeVariant.LAYERED_PINE,
        titleFa = ForestTreeVariant.LAYERED_PINE.titleFa,
        specFa = ForestTreeVariant.LAYERED_PINE.specFa,
        focusHeightMeters = ForestTreeVariant.LAYERED_PINE.focusHeightMeters,
        defaultDistance = ForestTreeVariant.LAYERED_PINE.defaultOrbitDistance,
        defaultYawDeg = ForestTreeVariant.LAYERED_PINE.defaultYawDeg,
    ),
    GNARLED_ANCIENT_OAK(
        variant = ForestTreeVariant.GNARLED_ANCIENT_OAK,
        titleFa = ForestTreeVariant.GNARLED_ANCIENT_OAK.titleFa,
        specFa = ForestTreeVariant.GNARLED_ANCIENT_OAK.specFa,
        focusHeightMeters = ForestTreeVariant.GNARLED_ANCIENT_OAK.focusHeightMeters,
        defaultDistance = ForestTreeVariant.GNARLED_ANCIENT_OAK.defaultOrbitDistance,
        defaultYawDeg = ForestTreeVariant.GNARLED_ANCIENT_OAK.defaultYawDeg,
    ),
}

private fun isReviewRobolectricRuntime(): Boolean =
    Build.FINGERPRINT.equals("robolectric", ignoreCase = true) ||
        Build.HARDWARE.equals("robolectric", ignoreCase = true)

private object ReviewFilamentBoot {
    @Volatile
    private var initialized = false

    fun ensureInit() {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    Filament.init()
                    Gltfio.init()
                    Utils.init()
                    initialized = true
                }
            }
        }
    }
}

private data class ReviewPreparedBuffers(
    val modelGlb: ByteBuffer,
    val turntableGlb: ByteBuffer,
)

private object ReviewGlbCache {
    private val cachedModelBytes = HashMap<ReviewModelKind, ByteArray>()

    @Volatile
    private var cachedTurntableBytes: ByteArray? = null

    fun getOrBuild(kind: ReviewModelKind, context: Context): ReviewPreparedBuffers {
        val mBytes: ByteArray
        val dBytes: ByteArray
        synchronized(this) {
            mBytes = cachedModelBytes.getOrPut(kind) {
                val buf = if (kind == ReviewModelKind.OAK_PAINTED_TEST) {
                    OakPaintedCardTreeBuilder.buildFromContext(context)
                } else {
                    ForestTreeGlbBuilder.buildTreeGlb(requireNotNull(kind.variant), textureSize = 512)
                }
                ByteArray(buf.remaining()).also { buf.get(it) }
            }
            var disc = cachedTurntableBytes
            if (disc == null) {
                val buf = ForestTreeGlbBuilder.buildTurntableDiscGlb(radius = 2.65f, textureSize = 256)
                disc = ByteArray(buf.remaining()).also { buf.get(it) }
                cachedTurntableBytes = disc
            }
            dBytes = disc
        }
        return ReviewPreparedBuffers(
            modelGlb = toDirectBuffer(mBytes),
            turntableGlb = toDirectBuffer(dBytes),
        )
    }

    private fun toDirectBuffer(bytes: ByteArray): ByteBuffer =
        ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.LITTLE_ENDIAN).apply {
            put(bytes)
            rewind()
        }
}

/**
 * Dedicated 3D Model Inspection Stage launched from the Main Menu.
 * - Vertical compact editor panel anchored on the LEFT edge (never overlaps bottom/root of model)
 * - Top-right Eye button hides ALL controls & panels cleanly for 100% unobstructed viewing
 * - Supports 360-deg orbit, vertical pitch (-8 deg .. +75 deg), pinch zoom, auto-spin, and 24h light preview
 */
@Composable
fun ModelReviewScreen(
    initialTimeOverrideHours: Float?,
    onClose: () -> Unit,
    enable3DScene: Boolean = !isReviewRobolectricRuntime(),
) {
    BackHandler { onClose() }

    var selectedModel by remember { mutableStateOf(ReviewModelKind.OAK_PAINTED_TEST) }
    var orbitYawDeg by remember { mutableFloatStateOf(selectedModel.defaultYawDeg) }
    var orbitPitchDeg by remember { mutableFloatStateOf(12f) }
    var orbitDistance by remember { mutableFloatStateOf(selectedModel.defaultDistance) }
    var autoSpin by remember { mutableStateOf(true) }
    var reviewHour by remember { mutableFloatStateOf(initialTimeOverrideHours ?: 10.75f) }
    var uiHidden by remember { mutableStateOf(false) }
    var perfStats by remember { mutableStateOf(ScenePerfStats()) }
    val lightingState = remember(reviewHour) { RealTimeDayNightCycle.evaluate(reviewHour) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090E13))
            .testTag("model_review_screen"),
    ) {
        val uiScale = minOf(maxWidth / 800.dp, maxHeight / 380.dp).coerceIn(0.84f, 1.30f)

        if (enable3DScene) {
            ModelReviewFilamentViewport(
                modelKind = selectedModel,
                orbitYawDeg = orbitYawDeg,
                orbitPitchDeg = orbitPitchDeg,
                orbitDistance = orbitDistance,
                autoSpin = autoSpin,
                reviewHour = reviewHour,
                onPerfStats = { perfStats = it },
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            if (abs(pan.x) > 0.25f || abs(pan.y) > 0.25f) {
                                orbitYawDeg = (orbitYawDeg - pan.x * 0.34f) % 360f
                                orbitPitchDeg = (orbitPitchDeg + pan.y * 0.26f).coerceIn(-8f, 75f)
                            }
                            if (abs(zoom - 1f) > 0.002f) {
                                orbitDistance = (orbitDistance / zoom).coerceIn(3.2f, 14.5f)
                            }
                        }
                    },
            )
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 14.dp * uiScale, vertical = 10.dp * uiScale),
            ) {
                // LEFT: Vertical Compact Inspector Editor Rail (hidden smoothly when Eye toggle is active)
                AnimatedVisibility(
                    visible = !uiHidden,
                    enter = fadeIn() + slideInHorizontally(initialOffsetX = { -it / 2 }),
                    exit = fadeOut() + slideOutHorizontally(targetOffsetX = { -it / 2 }),
                    modifier = Modifier.align(Alignment.CenterStart),
                ) {
                    ChamferedHudSurface(
                        chamfer = 8.dp * uiScale,
                        fillColor = Color(0xDC0C1116),
                        recessedGutterColor = Color(0xE8080B0F),
                        outerBorderColor = BorderCopper.copy(alpha = 0.82f),
                        outerBorderWidth = 1.dp,
                        innerPlateBorderColor = Color(0x3AC87A45),
                        innerPlateBorderWidth = 0.7.dp,
                        innerInsetDp = 2.dp,
                        modifier = Modifier
                            .width(196.dp * uiScale)
                            .fillMaxHeight()
                            .testTag("model_review_left_editor"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp * uiScale, vertical = 10.dp * uiScale),
                            verticalArrangement = Arrangement.spacedBy(8.dp * uiScale),
                        ) {
                            // Back to Main Menu button
                            ReviewVerticalButton(
                                label = stringResource(R.string.st_back),
                                accentColor = CopperBright,
                                uiScale = uiScale,
                                onClick = onClose,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("model_review_close_button"),
                            )

                            // Model selector chips
                            ReviewModelKind.entries.forEach { kind ->
                                val active = kind == selectedModel
                                ReviewVerticalButton(
                                    label = kind.titleFa,
                                    accentColor = if (active) CyanEnergy else BorderCopper,
                                    uiScale = uiScale,
                                    onClick = {
                                        selectedModel = kind
                                        orbitYawDeg = kind.defaultYawDeg
                                        orbitDistance = kind.defaultDistance
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("model_review_pick_${kind.name.lowercase()}"),
                                )
                            }

                            // Auto-Spin toggle
                            ReviewVerticalButton(
                                label = if (autoSpin) {
                                    stringResource(R.string.model_review_spin_on)
                                } else {
                                    stringResource(R.string.model_review_spin_off)
                                },
                                accentColor = if (autoSpin) CyanEnergy else BorderCopper,
                                uiScale = uiScale,
                                onClick = { autoSpin = !autoSpin },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("model_review_spin_toggle"),
                            )

                            // Camera framing presets
                            ReviewVerticalButton(
                                label = stringResource(R.string.model_review_iso_preset),
                                accentColor = CopperBright,
                                uiScale = uiScale,
                                onClick = {
                                    orbitYawDeg = 45f
                                    orbitPitchDeg = 42f
                                    orbitDistance = 10.8f
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("model_review_iso_button"),
                            )

                            ReviewVerticalButton(
                                label = stringResource(R.string.model_review_hero_preset),
                                accentColor = CyanBright,
                                uiScale = uiScale,
                                onClick = {
                                    orbitYawDeg = 35f
                                    orbitPitchDeg = 16f
                                    orbitDistance = selectedModel.defaultDistance
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("model_review_hero_button"),
                            )

                            Spacer(modifier = Modifier.weight(1f, fill = false))

                            // Lighting hour scrubber stacked cleanly inside vertical left panel
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(2.dp * uiScale),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    HudCleanText(
                                        text = "${lightingState.phase.labelFa} ${RealTimeDayNightCycle.formatPersianClock(reviewHour)}",
                                        fontSize = (9.0f * uiScale).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CyanEnergy,
                                        layoutDirection = LayoutDirection.Rtl,
                                    )
                                    HudCleanText(
                                        text = stringResource(R.string.model_review_light_label),
                                        fontSize = (9.0f * uiScale).sp,
                                        fontWeight = FontWeight.Medium,
                                        color = HudIvory,
                                        layoutDirection = LayoutDirection.Rtl,
                                    )
                                }
                                Slider(
                                    value = reviewHour,
                                    onValueChange = { reviewHour = it },
                                    valueRange = 0f..23.95f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = CopperBright,
                                        activeTrackColor = CyanEnergy,
                                        inactiveTrackColor = Color(0xFF202B36),
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(28.dp * uiScale)
                                        .testTag("model_review_time_slider"),
                                )
                            }

                            HudCleanText(
                                text = stringResource(R.string.model_review_drag_hint),
                                fontSize = (8.4f * uiScale).sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFA8B8C6),
                                layoutDirection = LayoutDirection.Rtl,
                                modifier = Modifier.align(Alignment.End),
                            )
                        }
                    }
                }

                // TOP-RIGHT: Info Badge + Always-Accessible Eye Toggle to Hide/Show All UI
                Row(
                    modifier = Modifier.align(Alignment.TopEnd),
                    horizontalArrangement = Arrangement.spacedBy(8.dp * uiScale),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedVisibility(
                        visible = !uiHidden,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        ChamferedHudSurface(
                            chamfer = 6.dp * uiScale,
                            fillColor = Color(0xDC0C1116),
                            recessedGutterColor = null,
                            outerBorderColor = BorderCopper.copy(alpha = 0.78f),
                            outerBorderWidth = 0.9.dp,
                            modifier = Modifier.testTag("model_review_info_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp * uiScale, vertical = 6.dp * uiScale),
                                horizontalAlignment = Alignment.End,
                            ) {
                                HudCleanText(
                                    text = selectedModel.titleFa,
                                    fontSize = (11.6f * uiScale).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = HudIvory,
                                    layoutDirection = LayoutDirection.Rtl,
                                    modifier = Modifier.testTag("model_review_title"),
                                )
                                HudCleanText(
                                    text = "${selectedModel.specFa} · ${toPersianDigits(perfStats.fps)} FPS",
                                    fontSize = (8.8f * uiScale).sp,
                                    fontWeight = FontWeight.Medium,
                                    color = CyanEnergy,
                                    layoutDirection = LayoutDirection.Rtl,
                                )
                            }
                        }
                    }

                    ReviewEyeToggleButton(
                        uiHidden = uiHidden,
                        uiScale = uiScale,
                        onClick = { uiHidden = !uiHidden },
                        modifier = Modifier.testTag("model_review_hide_ui_button"),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewEyeToggleButton(
    uiHidden: Boolean,
    uiScale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = ChamferedShape(6.dp * uiScale)
    val cdText = stringResource(
        if (uiHidden) R.string.model_review_cd_show_ui else R.string.model_review_cd_hide_ui,
    )
    ChamferedHudSurface(
        chamfer = 6.dp * uiScale,
        fillColor = if (uiHidden) Color(0x980C1116) else Color(0xE8131A22),
        recessedGutterColor = null,
        outerBorderColor = if (uiHidden) CyanEnergy.copy(alpha = 0.72f) else CopperBright.copy(alpha = 0.85f),
        outerBorderWidth = 0.9.dp,
        modifier = modifier
            .size(48.dp)
            .alpha(if (uiHidden) 0.78f else 1f)
            .clip(shape)
            .semantics { contentDescription = cdText }
            .clickable(
                indication = ripple(color = HudIvory.copy(alpha = 0.28f)),
                interactionSource = remember { MutableInteractionSource() },
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(22.dp)) {
                val w = size.width
                val h = size.height
                val cy = h * 0.5f
                val eyeOutline = Path().apply {
                    moveTo(w * 0.08f, cy)
                    quadraticTo(w * 0.50f, h * 0.14f, w * 0.92f, cy)
                    quadraticTo(w * 0.50f, h * 0.86f, w * 0.08f, cy)
                    close()
                }
                drawPath(
                    path = eyeOutline,
                    color = HudIvory,
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
                )
                drawCircle(
                    color = if (uiHidden) CopperBright else CyanEnergy,
                    radius = w * 0.15f,
                    center = Offset(w * 0.5f, cy),
                )
                if (uiHidden) {
                    drawLine(
                        color = CopperBright,
                        start = Offset(w * 0.18f, h * 0.82f),
                        end = Offset(w * 0.82f, h * 0.18f),
                        strokeWidth = 2.0.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewVerticalButton(
    label: String,
    accentColor: Color,
    uiScale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = ChamferedShape(5.dp * uiScale)
    ChamferedHudSurface(
        chamfer = 5.dp * uiScale,
        fillColor = Color(0xE8131A22),
        recessedGutterColor = null,
        outerBorderColor = accentColor.copy(alpha = 0.85f),
        outerBorderWidth = 0.9.dp,
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .clickable(
                indication = ripple(color = HudIvory.copy(alpha = 0.28f)),
                interactionSource = remember { MutableInteractionSource() },
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp * uiScale),
            contentAlignment = Alignment.Center,
        ) {
            HudCleanText(
                text = label,
                fontSize = (9.8f * uiScale).sp,
                fontWeight = FontWeight.Bold,
                color = HudIvory,
                layoutDirection = LayoutDirection.Rtl,
            )
        }
    }
}

@Composable
private fun ModelReviewFilamentViewport(
    modelKind: ReviewModelKind,
    orbitYawDeg: Float,
    orbitPitchDeg: Float,
    orbitDistance: Float,
    autoSpin: Boolean,
    reviewHour: Float,
    onPerfStats: (ScenePerfStats) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val latestModel by rememberUpdatedState(modelKind)
    val latestYaw by rememberUpdatedState(orbitYawDeg)
    val latestPitch by rememberUpdatedState(orbitPitchDeg)
    val latestDist by rememberUpdatedState(orbitDistance)
    val latestSpin by rememberUpdatedState(autoSpin)
    val latestHour by rememberUpdatedState(reviewHour)
    val latestPerfCb by rememberUpdatedState(onPerfStats)

    var prepared by remember { mutableStateOf<Pair<ReviewModelKind, ReviewPreparedBuffers>?>(null) }
    LaunchedEffect(modelKind) {
        prepared = withContext(Dispatchers.Default) {
            runCatching { modelKind to ReviewGlbCache.getOrBuild(modelKind, context.applicationContext) }
                .onFailure { Log.e("ModelReviewScreen", "Failed to build review GLB for $modelKind", it) }
                .getOrNull()
        }
    }

    val initialPair = prepared
    if (initialPair == null) {
        Box(modifier = modifier.background(Color(0xFF0A1015)))
        return
    }

    val host = remember {
        runCatching {
            ReviewFilamentBoot.ensureInit()
            ModelReviewFilamentHost(
                appContext = context.applicationContext,
                initialModel = initialPair.first,
                initialTreeGlb = initialPair.second.modelGlb,
                turntableGlb = initialPair.second.turntableGlb,
            )
        }.onFailure {
            Log.e("ModelReviewScreen", "Failed to init Filament review host", it)
        }.getOrNull()
    } ?: return

    LaunchedEffect(initialPair) {
        host.swapModelIfNeeded(initialPair.first, initialPair.second.modelGlb)
    }

    DisposableEffect(lifecycleOwner, host) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> host.resume()
                Lifecycle.Event.ON_PAUSE -> host.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        host.resume()

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            host.destroy()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            SurfaceView(ctx).apply {
                setZOrderOnTop(false)
            }.also { sv ->
                host.attachSurfaceView(sv) {
                    host.readInputs(
                        model = latestModel,
                        yawDeg = latestYaw,
                        pitchDeg = latestPitch,
                        distance = latestDist,
                        spin = latestSpin,
                        hour = latestHour,
                        onPerf = latestPerfCb,
                    )
                }
            }
        },
        update = {
            host.readInputs(
                model = latestModel,
                yawDeg = latestYaw,
                pitchDeg = latestPitch,
                distance = latestDist,
                spin = latestSpin,
                hour = latestHour,
                onPerf = latestPerfCb,
            )
        },
    )
}

private class ModelReviewFilamentHost(
    private val appContext: Context,
    initialModel: ReviewModelKind,
    initialTreeGlb: ByteBuffer,
    turntableGlb: ByteBuffer,
) {
    private val engine: Engine = Engine.create()
    private val renderer: Renderer = engine.createRenderer()
    private val scene: Scene = engine.createScene()
    private val view: View = engine.createView()
    private val cameraEntity: Int = EntityManager.get().create()
    private val camera: Camera = engine.createCamera(cameraEntity)
    private val materialProvider = UbershaderProvider(engine)
    private val assetLoader = AssetLoader(engine, materialProvider, EntityManager.get())
    private val resourceLoader = ResourceLoader(engine, true)
    private val uiHelper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK)
    private val displayHelper = DisplayHelper(appContext)
    private val choreographer = Choreographer.getInstance()

    private var swapChain: SwapChain? = null
    private var skybox: Skybox? = null
    private var skyboxTex: Texture? = null
    private var indirectLight: IndirectLight? = null
    private var reflectionTex: Texture? = null
    private var colorGrading: ColorGrading? = null
    private var sunEntity: Int = 0

    private var turntableAsset: FilamentAsset? = null
    private var currentModelAsset: FilamentAsset? = null
    private var loadedModelKind: ReviewModelKind = initialModel
    private var modelRootEntity: Int = 0
    private val mWork = FloatArray(16)

    private var inModel = initialModel
    private var inYawDeg = initialModel.defaultYawDeg
    private var inPitchDeg = 14f
    private var inDist = initialModel.defaultDistance
    private var inSpin = true
    private var inHour = 10.75f
    private var perfCb: (ScenePerfStats) -> Unit = {}
    private var pullCb: () -> Unit = {}

    private var spinAngleRad = 0f
    private var isRunning = false
    private var isDestroyed = false
    private var lastFrameNanos = 0L
    private var lastCubemapHour = Float.NaN
    private var viewAspect = 16f / 9f
    private var perfFrames = 0
    private var perfAccumSec = 0f

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isRunning || isDestroyed) return
            choreographer.postFrameCallback(this)

            pullCb()
            val dt = if (lastFrameNanos == 0L) 0.016f else ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            lastFrameNanos = frameTimeNanos

            try {
                if (inSpin) {
                    spinAngleRad = (spinAngleRad + dt * 0.42f) % (2f * PI.toFloat())
                }
                if (modelRootEntity != 0) {
                    val ti = engine.transformManager.getInstance(modelRootEntity)
                    if (ti != 0) {
                        FilamentMath.setTrsRadians(mWork, ryRad = spinAngleRad)
                        engine.transformManager.setTransform(ti, mWork)
                    }
                }
                stepCamera()
                stepAtmosphere()

                val sc = swapChain ?: return
                if (!uiHelper.isReadyToRender) return
                if (renderer.beginFrame(sc, frameTimeNanos)) {
                    renderer.render(view)
                    renderer.endFrame()
                }
            } catch (t: Throwable) {
                Log.e("ModelReviewScreen", "Render error in model viewer", t)
                pause()
                return
            }

            perfFrames++
            perfAccumSec += dt
            if (perfAccumSec >= 0.45f) {
                val fps = (perfFrames / perfAccumSec).roundToInt().coerceIn(1, 120)
                perfCb(ScenePerfStats(fps = fps, frameTimeMs = (perfAccumSec / perfFrames) * 1000f, modelInstances = 2))
                perfFrames = 0
                perfAccumSec = 0f
            }
        }
    }

    init {
        configureView()
        setupSun()
        turntableAsset = loadAssetIntoScene(turntableGlb, castShadows = false, receiveShadows = true)
        currentModelAsset = loadAssetIntoScene(initialTreeGlb, castShadows = true, receiveShadows = true)
        modelRootEntity = currentModelAsset?.root ?: 0
        stepAtmosphere(forceCubemap = true)
        stepCamera()
    }

    private fun configureView() {
        view.scene = scene
        view.camera = camera
        view.antiAliasing = View.AntiAliasing.FXAA
        view.dithering = View.Dithering.TEMPORAL
        view.ambientOcclusionOptions = view.ambientOcclusionOptions.apply { enabled = false }
        view.bloomOptions = view.bloomOptions.apply { enabled = true; strength = 0.045f }
        colorGrading = ColorGrading.Builder().toneMapper(ToneMapper.ACES()).build(engine)
        view.colorGrading = colorGrading
    }

    private fun setupSun() {
        sunEntity = EntityManager.get().create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(1.0f, 0.95f, 0.86f)
            .intensity(105_000f)
            .direction(-0.45f, -0.78f, -0.42f)
            .castShadows(true)
            .shadowOptions(
                LightManager.ShadowOptions().apply {
                    mapSize = 1024
                    shadowCascades = 2
                    cascadeSplitPositions = floatArrayOf(0.32f, 0.58f, 0.85f)
                    shadowNearHint = 1.0f
                    shadowFarHint = 30.0f
                    maxShadowDistance = 24.0f
                }
            )
            .build(engine, sunEntity)
        scene.addEntity(sunEntity)
    }

    private fun loadAssetIntoScene(glb: ByteBuffer, castShadows: Boolean, receiveShadows: Boolean): FilamentAsset? {
        val buf = glb.duplicate().apply { rewind() }
        val asset = assetLoader.createAsset(buf) ?: return null
        resourceLoader.loadResources(asset)
        asset.releaseSourceData()
        val canopyEntity = asset.getFirstEntityByName(OakPaintedCardTreeBuilder.NODE_CANOPY)
        val rm = engine.renderableManager
        for (e in asset.entities) {
            val ri = rm.getInstance(e)
            if (ri != 0) {
                rm.setCastShadows(ri, castShadows)
                // Keep foliage cards casting soft shadows on the ground without muddy card-on-card self-shadowing
                val isCanopyCardNode = canopyEntity != 0 && e == canopyEntity
                rm.setReceiveShadows(ri, receiveShadows && !isCanopyCardNode)
            }
        }
        scene.addEntities(asset.entities)
        return asset
    }

    fun swapModelIfNeeded(kind: ReviewModelKind, glb: ByteBuffer) {
        if (isDestroyed || kind == loadedModelKind) return
        currentModelAsset?.let { old ->
            scene.removeEntities(old.entities)
            assetLoader.destroyAsset(old)
        }
        currentModelAsset = loadAssetIntoScene(glb, castShadows = true, receiveShadows = true)
        modelRootEntity = currentModelAsset?.root ?: 0
        loadedModelKind = kind
        spinAngleRad = 0f
        stepCamera()
    }

    private fun stepCamera() {
        val yawRad = Math.toRadians(inYawDeg.toDouble()).toFloat()
        val pitchRad = Math.toRadians(inPitchDeg.toDouble()).toFloat()
        val cosP = cos(pitchRad)
        val lookY = inModel.focusHeightMeters
        val eyeX = cosP * sin(yawRad) * inDist
        val eyeY = (lookY + sin(pitchRad) * inDist).coerceAtLeast(0.28f)
        val eyeZ = cosP * cos(yawRad) * inDist

        camera.setProjection(34.0, viewAspect.toDouble(), 0.4, 90.0, Camera.Fov.VERTICAL)
        camera.lookAt(
            eyeX.toDouble(), eyeY.toDouble(), eyeZ.toDouble(),
            0.0, lookY.toDouble(), 0.0,
            0.0, 1.0, 0.0,
        )
    }

    private fun stepAtmosphere(forceCubemap: Boolean = false) {
        val state = RealTimeDayNightCycle.evaluate(inHour)
        val lm = engine.lightManager
        val li = lm.getInstance(sunEntity)
        if (li != 0) {
            lm.setDirection(li, state.keyLightDirX, state.keyLightDirY, state.keyLightDirZ)
            lm.setColor(li, state.keyLightColor[0], state.keyLightColor[1], state.keyLightColor[2])
            lm.setIntensity(li, state.keyLightIntensity)
        }
        view.fogOptions = view.fogOptions.apply { enabled = false }

        val diff = if (lastCubemapHour.isNaN()) 99f else minOf(abs(inHour - lastCubemapHour), 24f - abs(inHour - lastCubemapHour))
        if (forceCubemap || diff >= 0.16f) {
            lastCubemapHour = inHour
            rebuildCubemaps(state)
        } else {
            indirectLight?.intensity = state.iblIntensity
        }
    }

    private fun rebuildCubemaps(state: AtmosphereLightingState) {
        val oldSkybox = skybox
        val oldSkyTex = skyboxTex
        val oldIbl = indirectLight
        val oldRefTex = reflectionTex

        val nextSkyTex = FilamentMath.createAtmosphereCubemap(engine, state, isSkybox = true, baseSize = 32)
        val nextSkybox = Skybox.Builder().environment(nextSkyTex).build(engine)
        scene.skybox = nextSkybox

        val nextRefTex = FilamentMath.createAtmosphereCubemap(engine, state, isSkybox = false, baseSize = 32)
        // Gentle lifted sky-bounce irradiance prevents ACES from crushing lush painted greens in shadow
        val diffuseIr = floatArrayOf(
            (state.iblSkyTopColor[0] * 0.50f + state.iblHorizonColor[0] * 0.42f + state.iblGroundColor[0] * 0.22f).coerceAtLeast(0.28f),
            (state.iblSkyTopColor[1] * 0.50f + state.iblHorizonColor[1] * 0.42f + state.iblGroundColor[1] * 0.22f).coerceAtLeast(0.30f),
            (state.iblSkyTopColor[2] * 0.50f + state.iblHorizonColor[2] * 0.42f + state.iblGroundColor[2] * 0.22f).coerceAtLeast(0.28f),
        )
        val nextIbl = IndirectLight.Builder()
            .reflections(nextRefTex)
            .irradiance(1, diffuseIr)
            .intensity(state.iblIntensity * 1.18f)
            .build(engine)
        scene.indirectLight = nextIbl

        skybox = nextSkybox; skyboxTex = nextSkyTex
        indirectLight = nextIbl; reflectionTex = nextRefTex
        oldSkybox?.let { engine.destroySkybox(it) }
        oldSkyTex?.let { engine.destroyTexture(it) }
        oldIbl?.let { engine.destroyIndirectLight(it) }
        oldRefTex?.let { engine.destroyTexture(it) }
    }

    fun attachSurfaceView(sv: SurfaceView, onPull: () -> Unit) {
        pullCb = onPull
        uiHelper.renderCallback = object : UiHelper.RendererCallback {
            override fun onNativeWindowChanged(surface: Surface) {
                swapChain?.let { engine.destroySwapChain(it) }
                swapChain = engine.createSwapChain(surface)
                sv.display?.let { displayHelper.attach(renderer, it) }
            }

            override fun onDetachedFromSurface() {
                displayHelper.detach()
                swapChain?.let { engine.destroySwapChain(it); engine.flushAndWait() }
                swapChain = null
            }

            override fun onResized(width: Int, height: Int) {
                view.viewport = Viewport(0, 0, width, height)
                viewAspect = if (height > 0) (width.toFloat() / height.toFloat()).coerceAtLeast(0.5f) else 16f / 9f
                stepCamera()
            }
        }
        uiHelper.attachTo(sv)
    }

    fun readInputs(
        model: ReviewModelKind,
        yawDeg: Float,
        pitchDeg: Float,
        distance: Float,
        spin: Boolean,
        hour: Float,
        onPerf: (ScenePerfStats) -> Unit,
    ) {
        inModel = model; inYawDeg = yawDeg; inPitchDeg = pitchDeg
        inDist = distance; inSpin = spin; inHour = hour; perfCb = onPerf
    }

    fun resume() {
        if (isDestroyed || isRunning) return
        isRunning = true
        lastFrameNanos = 0L
        choreographer.postFrameCallback(frameCallback)
    }

    fun pause() {
        if (!isRunning) return
        isRunning = false
        choreographer.removeFrameCallback(frameCallback)
        lastFrameNanos = 0L
    }

    fun destroy() {
        if (isDestroyed) return
        isDestroyed = true
        pause()
        uiHelper.detach()
        displayHelper.detach()
        swapChain?.let { engine.destroySwapChain(it); engine.flushAndWait() }
        swapChain = null
        currentModelAsset?.let {
            scene.removeEntities(it.entities)
            assetLoader.destroyAsset(it)
        }
        currentModelAsset = null
        turntableAsset?.let {
            scene.removeEntities(it.entities)
            assetLoader.destroyAsset(it)
        }
        turntableAsset = null
        if (sunEntity != 0) {
            scene.removeEntity(sunEntity); engine.destroyEntity(sunEntity)
            EntityManager.get().destroy(sunEntity); sunEntity = 0
        }
        skybox?.let { engine.destroySkybox(it) }; skyboxTex?.let { engine.destroyTexture(it) }
        indirectLight?.let { engine.destroyIndirectLight(it) }; reflectionTex?.let { engine.destroyTexture(it) }
        colorGrading?.let { engine.destroyColorGrading(it) }
        engine.destroyRenderer(renderer); engine.destroyView(view); engine.destroyScene(scene)
        engine.destroyCameraComponent(cameraEntity); EntityManager.get().destroy(cameraEntity)
        resourceLoader.destroy(); assetLoader.destroy(); materialProvider.destroy(); engine.destroy()
    }
}
