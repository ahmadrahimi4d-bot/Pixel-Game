package com.example.scene3d

import android.content.Context
import android.util.Log
import android.view.Choreographer
import android.view.Surface
import android.view.SurfaceView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.google.android.filament.gltfio.FilamentInstance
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
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private object ForestFilamentBoot {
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

private data class ForestPreparedAssets(
    val terrainGlb: ByteBuffer,
    val treeGlbs: Map<ForestTreeVariant, ByteBuffer>,
    val moteGlb: ByteBuffer,
)

private object ForestGlbCache {
    @Volatile
    private var cachedTerrainBytes: ByteArray? = null

    private val cachedTreeBytes = HashMap<ForestTreeVariant, ByteArray>()

    @Volatile
    private var cachedMoteBytes: ByteArray? = null

    fun getOrBuild(): ForestPreparedAssets {
        val tBytes: ByteArray
        val mBytes: ByteArray
        val treesMap = HashMap<ForestTreeVariant, ByteBuffer>(ForestTreeVariant.entries.size)
        synchronized(this) {
            var terrain = cachedTerrainBytes
            if (terrain == null) {
                val buf = ForestTerrainGlbBuilder.buildTerrainGlb(gridResolution = 96, textureSize = 512)
                terrain = ByteArray(buf.remaining()).also { buf.get(it) }
                cachedTerrainBytes = terrain
            }
            tBytes = terrain
            for (variant in ForestTreeVariant.entries) {
                val bytes = cachedTreeBytes.getOrPut(variant) {
                    val buf = ForestTreeGlbBuilder.buildTreeGlb(variant, textureSize = 512)
                    ByteArray(buf.remaining()).also { buf.get(it) }
                }
                treesMap[variant] = toDirectBuffer(bytes)
            }
            var mote = cachedMoteBytes
            if (mote == null) {
                val buf = ForestTerrainGlbBuilder.buildMoteGlb()
                mote = ByteArray(buf.remaining()).also { buf.get(it) }
                cachedMoteBytes = mote
            }
            mBytes = mote
        }
        return ForestPreparedAssets(
            terrainGlb = toDirectBuffer(tBytes),
            treeGlbs = treesMap,
            moteGlb = toDirectBuffer(mBytes),
        )
    }

    private fun toDirectBuffer(bytes: ByteArray): ByteBuffer =
        ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.LITTLE_ENDIAN).apply {
            put(bytes)
            rewind()
        }
}

/**
 * Empty 3D Forest Base Stage built with Google Filament:
 * - Elevated ~47-degree 3/4 isometric camera (38 deg FOV) over undulating PBR terrain
 * - Seamless 512x512 soil/moss/pebble ground loaded natively via gltfio StbProvider
 * - Real-world synchronized 24-hour Day/Night cycle (dawn, day, golden dusk, readable moonlit night)
 * - Soft exponential depth fog and gentle ambient forest motes
 */
@Composable
fun ForestSceneView(
    joystickX: Float,
    joystickY: Float,
    pauseRendering: Boolean,
    ambientParticles: Boolean,
    timeOfDayOverrideHours: Float?,
    onHudSnapshot: (WorldHudSnapshot) -> Unit,
    onPerfStats: (ScenePerfStats) -> Unit,
    onDayNightState: (AtmosphereLightingState) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val latestJoyX by rememberUpdatedState(joystickX)
    val latestJoyY by rememberUpdatedState(joystickY)
    val latestPause by rememberUpdatedState(pauseRendering)
    val latestParticles by rememberUpdatedState(ambientParticles)
    val latestTimeOverride by rememberUpdatedState(timeOfDayOverrideHours)
    val latestSnapshotCb by rememberUpdatedState(onHudSnapshot)
    val latestPerfCb by rememberUpdatedState(onPerfStats)
    val latestDayNightCb by rememberUpdatedState(onDayNightState)

    var preparedAssets by remember { mutableStateOf<ForestPreparedAssets?>(null) }
    LaunchedEffect(Unit) {
        preparedAssets = withContext(Dispatchers.Default) {
            runCatching { ForestGlbCache.getOrBuild() }
                .onFailure { Log.e("ForestSceneView", "Failed to prepare 3D terrain assets", it) }
                .getOrNull()
        }
    }

    val readyAssets = preparedAssets
    if (readyAssets == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFF0B1217)),
        )
        return
    }

    val hostResult = remember {
        runCatching {
            ForestFilamentBoot.ensureInit()
            ForestSceneHost(
                appContext = context.applicationContext,
                terrainGlb = readyAssets.terrainGlb,
                treeGlbs = readyAssets.treeGlbs,
                moteGlb = readyAssets.moteGlb,
            )
        }.onFailure { err ->
            Log.e("ForestSceneView", "Failed to initialize Filament 3D scene host", err)
        }
    }

    val host = hostResult.getOrNull()
    if (host == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFF0E181D)),
        )
        return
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
                        joyX = latestJoyX,
                        joyY = latestJoyY,
                        pauseRender = latestPause,
                        particles = latestParticles,
                        timeOverride = latestTimeOverride,
                        onSnapshot = latestSnapshotCb,
                        onPerf = latestPerfCb,
                        onDayNight = latestDayNightCb,
                    )
                }
            }
        },
        update = {
            host.readInputs(
                joyX = latestJoyX,
                joyY = latestJoyY,
                pauseRender = latestPause,
                particles = latestParticles,
                timeOverride = latestTimeOverride,
                onSnapshot = latestSnapshotCb,
                onPerf = latestPerfCb,
                onDayNight = latestDayNightCb,
            )
        },
    )
}

private class ForestSceneHost(
    private val appContext: Context,
    terrainGlb: ByteBuffer,
    treeGlbs: Map<ForestTreeVariant, ByteBuffer>,
    moteGlb: ByteBuffer,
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
    private var surfaceView: SurfaceView? = null
    private var skybox: Skybox? = null
    private var skyboxTex: Texture? = null
    private var indirectLight: IndirectLight? = null
    private var reflectionTex: Texture? = null
    private var colorGrading: ColorGrading? = null
    private var sunEntity: Int = 0

    private val loadedAssets = mutableListOf<FilamentAsset>()
    private val sceneAssetEntities = mutableListOf<IntArray>()
    private val moteSeeds = ArrayList<MoteSeed>(32)
    private val moteRoots = ArrayList<Int>(32)
    private var motesHidden = false
    private var lastReportedMinute = -1

    private val mWork = FloatArray(16)
    private val mProj = FloatArray(16)
    private val mView = FloatArray(16)
    private val mVp = FloatArray(16)

    // Isometric camera target state
    private var targetX = 0f
    private var targetZ = 0f
    private var targetY = ForestTerrainField.heightAt(0f, 0f)
    private var velX = 0f
    private var velZ = 0f
    private var viewAspect = 16f / 9f

    // Frame inputs
    private var inJoyX = 0f
    private var inJoyY = 0f
    private var inPauseRender = false
    private var inParticles = true
    private var inTimeOverride: Float? = null
    private var snapshotCallback: (WorldHudSnapshot) -> Unit = {}
    private var perfCallback: (ScenePerfStats) -> Unit = {}
    private var dayNightCallback: (AtmosphereLightingState) -> Unit = {}
    private var inputPullCallback: () -> Unit = {}

    private var isRunning = false
    private var isDestroyed = false
    private var lastFrameNanos = 0L
    private var elapsedSec = 0f
    private var lastCubemapHour = Float.NaN
    private var lastHudX = Float.NaN
    private var lastHudZ = Float.NaN
    private var hudAccumSec = 0f
    private var perfFrames = 0
    private var perfAccumSec = 0f

    private data class MoteSeed(
        val offsetX: Float,
        val offsetZ: Float,
        val baseHeight: Float,
        val phase: Float,
        val speed: Float,
        val radius: Float,
        val baseScale: Float,
    )

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isRunning || isDestroyed) return
            choreographer.postFrameCallback(this)

            inputPullCallback()
            if (inPauseRender) {
                lastFrameNanos = 0L
                return
            }

            val rawDt = if (lastFrameNanos == 0L) 0.016f else ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f)
            val dt = rawDt.coerceIn(0.001f, 0.05f)
            lastFrameNanos = frameTimeNanos
            elapsedSec += dt

            try {
                stepCamera(dt)
                stepAtmosphere()
                stepMotes()

                val sc = swapChain ?: return
                if (!uiHelper.isReadyToRender) return
                if (renderer.beginFrame(sc, frameTimeNanos)) {
                    renderer.render(view)
                    renderer.endFrame()
                }
            } catch (t: Throwable) {
                Log.e("ForestSceneView", "Error rendering 3D frame", t)
                pause()
                return
            }

            hudAccumSec += dt
            if (hudAccumSec >= 0.14f || lastHudX.isNaN() || abs(targetX - lastHudX) > 0.06f || abs(targetZ - lastHudZ) > 0.06f) {
                hudAccumSec = 0f
                lastHudX = targetX
                lastHudZ = targetZ
                snapshotCallback(
                    WorldHudSnapshot(
                        pixelX = targetX,
                        pixelZ = targetZ,
                        pixelYaw = 0f,
                    )
                )
            }

            perfFrames++
            perfAccumSec += dt
            if (perfAccumSec >= 0.5f) {
                val fps = (perfFrames / perfAccumSec).roundToInt().coerceIn(1, 120)
                val ms = (perfAccumSec / perfFrames) * 1000f
                perfCallback(
                    ScenePerfStats(
                        fps = fps,
                        frameTimeMs = ms,
                        modelInstances = 2 + moteRoots.size,
                    )
                )
                perfFrames = 0
                perfAccumSec = 0f
            }
        }
    }

    init {
        configureView()
        setupSunLight()
        loadTerrain(terrainGlb)
        loadForestGrove(treeGlbs)
        loadMotes(moteGlb)
        stepAtmosphere(forceCubemap = true)
        stepCamera(0f)
    }

    private fun configureView() {
        view.scene = scene
        view.camera = camera
        view.antiAliasing = View.AntiAliasing.FXAA
        view.dithering = View.Dithering.TEMPORAL

        // Keep SSAO off on open terrain so mobile/emulator depth buffers never band horizontally
        view.ambientOcclusionOptions = view.ambientOcclusionOptions.apply {
            enabled = false
        }
        view.bloomOptions = view.bloomOptions.apply {
            enabled = true
            strength = 0.045f
        }
        colorGrading = ColorGrading.Builder()
            .toneMapper(ToneMapper.ACES())
            .build(engine)
        view.colorGrading = colorGrading
    }

    private fun setupSunLight() {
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
                    shadowNearHint = 2.0f
                    shadowFarHint = 55.0f
                    maxShadowDistance = 38.0f
                }
            )
            .build(engine, sunEntity)
        scene.addEntity(sunEntity)
    }

    private fun loadTerrain(terrainGlb: ByteBuffer) {
        val terrainBuf = terrainGlb.duplicate().apply { rewind() }
        val asset = assetLoader.createAsset(terrainBuf) ?: return
        resourceLoader.loadResources(asset)
        asset.releaseSourceData()

        val entities = asset.entities
        val rm = engine.renderableManager
        for (entity in entities) {
            val ri = rm.getInstance(entity)
            if (ri != 0) {
                rm.setCastShadows(ri, false)
                rm.setReceiveShadows(ri, true)
            }
        }
        scene.addEntities(entities)
        sceneAssetEntities.add(entities)
        loadedAssets.add(asset)
    }

    private fun loadForestGrove(treeGlbs: Map<ForestTreeVariant, ByteBuffer>) {
        data class TreePlacement(
            val variant: ForestTreeVariant,
            val x: Float,
            val z: Float,
            val ryRad: Float,
            val scale: Float,
        )
        val grove = listOf(
            TreePlacement(ForestTreeVariant.BROADLEAF_OAK, x = -2.8f, z = -2.6f, ryRad = 0.38f, scale = 1.0f),
            TreePlacement(ForestTreeVariant.LAYERED_PINE, x = 2.6f, z = -4.2f, ryRad = 1.15f, scale = 1.02f),
            TreePlacement(ForestTreeVariant.GNARLED_ANCIENT_OAK, x = -5.6f, z = 1.4f, ryRad = 2.15f, scale = 1.04f),
            TreePlacement(ForestTreeVariant.SLENDER_YOUNG, x = 3.2f, z = 1.2f, ryRad = -0.65f, scale = 0.96f),
            TreePlacement(ForestTreeVariant.LAYERED_PINE, x = -6.8f, z = -5.4f, ryRad = 0.55f, scale = 0.92f),
            TreePlacement(ForestTreeVariant.BROADLEAF_OAK, x = 6.2f, z = -2.2f, ryRad = 1.85f, scale = 0.95f),
        )
        val byVariant = grove.groupBy { it.variant }
        val rm = engine.renderableManager
        val tm = engine.transformManager
        for ((variant, placements) in byVariant) {
            val buf = treeGlbs[variant]?.duplicate()?.apply { rewind() } ?: continue
            val instances = arrayOfNulls<FilamentInstance>(placements.size)
            val asset = assetLoader.createInstancedAsset(buf, instances) ?: continue
            resourceLoader.loadResources(asset)
            asset.releaseSourceData()
            loadedAssets.add(asset)
            for (i in placements.indices) {
                val inst = instances[i] ?: continue
                val p = placements[i]
                for (entity in inst.entities) {
                    val ri = rm.getInstance(entity)
                    if (ri != 0) {
                        rm.setCastShadows(ri, true)
                        rm.setReceiveShadows(ri, true)
                    }
                }
                val ti = tm.getInstance(inst.root)
                if (ti != 0) {
                    FilamentMath.setTrsRadians(
                        mWork,
                        tx = p.x,
                        ty = ForestTerrainField.heightAt(p.x, p.z),
                        tz = p.z,
                        ryRad = p.ryRad,
                        sx = p.scale,
                        sy = p.scale,
                        sz = p.scale,
                    )
                    tm.setTransform(ti, mWork)
                }
                scene.addEntities(inst.entities)
                sceneAssetEntities.add(inst.entities)
            }
        }
    }

    private fun loadMotes(moteGlb: ByteBuffer) {
        val count = 32
        val instances = arrayOfNulls<FilamentInstance>(count)
        val moteBuf = moteGlb.duplicate().apply { rewind() }
        val asset = assetLoader.createInstancedAsset(moteBuf, instances) ?: return
        resourceLoader.loadResources(asset)
        asset.releaseSourceData()
        loadedAssets.add(asset)

        val rng = Random(4049)
        for (i in 0 until count) {
            val inst = instances[i] ?: continue
            val entities = inst.entities
            scene.addEntities(entities)
            sceneAssetEntities.add(entities)
            moteRoots.add(inst.root)
            moteSeeds.add(
                MoteSeed(
                    offsetX = (rng.nextFloat() - 0.5f) * 19f,
                    offsetZ = (rng.nextFloat() - 0.5f) * 19f,
                    baseHeight = 0.45f + rng.nextFloat() * 2.15f,
                    phase = rng.nextFloat() * 2f * PI.toFloat(),
                    speed = 0.45f + rng.nextFloat() * 0.65f,
                    radius = 0.25f + rng.nextFloat() * 0.55f,
                    baseScale = 0.65f + rng.nextFloat() * 0.75f,
                )
            )
        }
    }

    private fun stepCamera(dt: Float) {
        val joyMag = hypot(inJoyX, inJoyY)
        val deadzone = 0.10f
        val normMag = if (joyMag > deadzone) ((joyMag - deadzone) / (1f - deadzone)).coerceIn(0f, 1f) else 0f

        // Align joystick axes to screen axes under the 45-degree isometric view:
        // Screen Right = (+0.707, -0.707), Screen Up (joyY < 0) = (-0.707, -0.707)
        val desiredVx: Float
        val desiredVz: Float
        if (normMag > 0f && joyMag > 1e-4f) {
            val nx = inJoyX / joyMag
            val ny = inJoyY / joyMag
            val maxSpeed = 5.6f
            desiredVx = (nx + ny) * 0.70710677f * normMag * maxSpeed
            desiredVz = (-nx + ny) * 0.70710677f * normMag * maxSpeed
        } else {
            desiredVx = 0f
            desiredVz = 0f
        }

        val accelAlpha = if (dt <= 0f) 1f else 1f - exp(-dt * 11f)
        velX += (desiredVx - velX) * accelAlpha
        velZ += (desiredVz - velZ) * accelAlpha

        val bound = 22f
        targetX = (targetX + velX * dt).coerceIn(-bound, bound)
        targetZ = (targetZ + velZ * dt).coerceIn(-bound, bound)

        val groundH = ForestTerrainField.heightAt(targetX, targetZ)
        val yAlpha = if (dt <= 0f) 1f else 1f - exp(-dt * 8f)
        targetY += (groundH - targetY) * yAlpha

        // Elevated 3/4 isometric framing (~42 deg pitch, 45 deg azimuth, crisp 34 deg FOV)
        val lookY = targetY + 0.30f
        val eyeX = targetX + 10.0f
        val eyeY = lookY + 12.7f
        val eyeZ = targetZ + 10.0f

        camera.setProjection(34.0, viewAspect.toDouble(), 0.8, 140.0, Camera.Fov.VERTICAL)
        camera.lookAt(
            eyeX.toDouble(), eyeY.toDouble(), eyeZ.toDouble(),
            targetX.toDouble(), lookY.toDouble(), targetZ.toDouble(),
            0.0, 1.0, 0.0,
        )
        FilamentMath.computeViewProjection(
            mVp, mProj, mView,
            fovYDeg = 34f,
            aspect = viewAspect,
            near = 0.8f,
            far = 140f,
            eyeX = eyeX, eyeY = eyeY, eyeZ = eyeZ,
            targetX = targetX, targetY = lookY, targetZ = targetZ,
        )
    }

    private fun stepAtmosphere(forceCubemap: Boolean = false) {
        val hour = RealTimeDayNightCycle.resolveHour(inTimeOverride)
        val state = RealTimeDayNightCycle.evaluate(hour)
        val minuteBucket = (hour * 60f).toInt()
        if (forceCubemap || minuteBucket != lastReportedMinute) {
            lastReportedMinute = minuteBucket
            dayNightCallback(state)
        }

        val lm = engine.lightManager
        val li = lm.getInstance(sunEntity)
        if (li != 0) {
            lm.setDirection(li, state.keyLightDirX, state.keyLightDirY, state.keyLightDirZ)
            lm.setColor(li, state.keyLightColor[0], state.keyLightColor[1], state.keyLightColor[2])
            lm.setIntensity(li, state.keyLightIntensity)
        }

        view.fogOptions = view.fogOptions.apply {
            enabled = true
            distance = state.fogStartDistance
            density = state.fogDensity
            maximumOpacity = 0.72f
            height = -2.2f
            heightFalloff = 0.55f
            color = state.fogColor
            fogColorFromIbl = false
        }

        view.bloomOptions = view.bloomOptions.apply {
            enabled = true
            strength = state.bloomStrength
        }

        val hourDiff = if (lastCubemapHour.isNaN()) 99f else {
            val d = abs(hour - lastCubemapHour)
            minOf(d, 24f - d)
        }
        if (forceCubemap || hourDiff >= 0.16f) {
            lastCubemapHour = hour
            rebuildAtmosphereCubemaps(state)
        } else {
            indirectLight?.intensity = state.iblIntensity
        }
    }

    private fun rebuildAtmosphereCubemaps(state: AtmosphereLightingState) {
        val oldSkybox = skybox
        val oldSkyTex = skyboxTex
        val oldIbl = indirectLight
        val oldRefTex = reflectionTex

        val nextSkyTex = FilamentMath.createAtmosphereCubemap(engine, state, isSkybox = true, baseSize = 32)
        val nextSkybox = Skybox.Builder().environment(nextSkyTex).build(engine)
        scene.skybox = nextSkybox

        val nextRefTex = FilamentMath.createAtmosphereCubemap(engine, state, isSkybox = false, baseSize = 32)
        val diffuseIr = floatArrayOf(
            (state.iblSkyTopColor[0] * 0.45f + state.iblHorizonColor[0] * 0.40f + state.iblGroundColor[0] * 0.15f),
            (state.iblSkyTopColor[1] * 0.45f + state.iblHorizonColor[1] * 0.40f + state.iblGroundColor[1] * 0.15f),
            (state.iblSkyTopColor[2] * 0.45f + state.iblHorizonColor[2] * 0.40f + state.iblGroundColor[2] * 0.15f),
        )
        val nextIbl = IndirectLight.Builder()
            .reflections(nextRefTex)
            .irradiance(1, diffuseIr)
            .intensity(state.iblIntensity)
            .build(engine)
        scene.indirectLight = nextIbl

        skybox = nextSkybox
        skyboxTex = nextSkyTex
        indirectLight = nextIbl
        reflectionTex = nextRefTex

        oldSkybox?.let { engine.destroySkybox(it) }
        oldSkyTex?.let { engine.destroyTexture(it) }
        oldIbl?.let { engine.destroyIndirectLight(it) }
        oldRefTex?.let { engine.destroyTexture(it) }
    }

    private fun stepMotes() {
        val tm = engine.transformManager
        if (!inParticles) {
            if (!motesHidden) {
                for (root in moteRoots) {
                    val ti = tm.getInstance(root)
                    if (ti != 0) {
                        FilamentMath.setTrsRadians(mWork, tx = 0f, ty = -40f, tz = 0f, sx = 0.001f, sy = 0.001f, sz = 0.001f)
                        tm.setTransform(ti, mWork)
                    }
                }
                motesHidden = true
            }
            return
        }
        motesHidden = false

        for (i in moteRoots.indices) {
            val seed = moteSeeds[i]
            val wx = targetX + seed.offsetX + cos(elapsedSec * seed.speed + seed.phase) * seed.radius
            val wz = targetZ + seed.offsetZ + sin(elapsedSec * seed.speed * 0.85f + seed.phase) * seed.radius
            val wy = ForestTerrainField.heightAt(wx, wz) + seed.baseHeight +
                sin(elapsedSec * 1.15f + seed.phase) * 0.24f
            val pulse = 0.78f + 0.32f * sin(elapsedSec * 2.1f + seed.phase)
            val s = seed.baseScale * pulse
            val ti = tm.getInstance(moteRoots[i])
            if (ti != 0) {
                FilamentMath.setTrsRadians(
                    mWork,
                    tx = wx, ty = wy, tz = wz,
                    ryRad = elapsedSec * 0.9f + seed.phase,
                    sx = s, sy = s, sz = s,
                )
                tm.setTransform(ti, mWork)
            }
        }
    }

    fun attachSurfaceView(sv: SurfaceView, onInputPull: () -> Unit) {
        surfaceView = sv
        inputPullCallback = onInputPull
        uiHelper.renderCallback = object : UiHelper.RendererCallback {
            override fun onNativeWindowChanged(surface: Surface) {
                swapChain?.let { engine.destroySwapChain(it) }
                swapChain = engine.createSwapChain(surface)
                sv.display?.let { display ->
                    displayHelper.attach(renderer, display)
                }
            }

            override fun onDetachedFromSurface() {
                displayHelper.detach()
                swapChain?.let {
                    engine.destroySwapChain(it)
                    engine.flushAndWait()
                }
                swapChain = null
            }

            override fun onResized(width: Int, height: Int) {
                view.viewport = Viewport(0, 0, width, height)
                viewAspect = if (height > 0) (width.toFloat() / height.toFloat()).coerceAtLeast(0.5f) else 16f / 9f
                stepCamera(0f)
            }
        }
        uiHelper.attachTo(sv)
    }

    fun readInputs(
        joyX: Float,
        joyY: Float,
        pauseRender: Boolean,
        particles: Boolean,
        timeOverride: Float?,
        onSnapshot: (WorldHudSnapshot) -> Unit,
        onPerf: (ScenePerfStats) -> Unit,
        onDayNight: (AtmosphereLightingState) -> Unit,
    ) {
        inJoyX = joyX
        inJoyY = joyY
        inPauseRender = pauseRender
        inParticles = particles
        inTimeOverride = timeOverride
        snapshotCallback = onSnapshot
        perfCallback = onPerf
        dayNightCallback = onDayNight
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
        swapChain?.let {
            engine.destroySwapChain(it)
            engine.flushAndWait()
        }
        swapChain = null

        for (entities in sceneAssetEntities) {
            scene.removeEntities(entities)
        }
        sceneAssetEntities.clear()
        for (asset in loadedAssets) {
            assetLoader.destroyAsset(asset)
        }
        loadedAssets.clear()
        moteRoots.clear()
        moteSeeds.clear()

        if (sunEntity != 0) {
            scene.removeEntity(sunEntity)
            engine.destroyEntity(sunEntity)
            EntityManager.get().destroy(sunEntity)
            sunEntity = 0
        }

        skybox?.let { engine.destroySkybox(it) }
        skyboxTex?.let { engine.destroyTexture(it) }
        indirectLight?.let { engine.destroyIndirectLight(it) }
        reflectionTex?.let { engine.destroyTexture(it) }
        colorGrading?.let { engine.destroyColorGrading(it) }

        engine.destroyRenderer(renderer)
        engine.destroyView(view)
        engine.destroyScene(scene)
        engine.destroyCameraComponent(cameraEntity)
        EntityManager.get().destroy(cameraEntity)
        resourceLoader.destroy()
        assetLoader.destroy()
        materialProvider.destroy()
        engine.destroy()
    }
}
