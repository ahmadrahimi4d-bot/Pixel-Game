package com.example.scene3d

import android.view.Choreographer
import android.view.Surface
import android.view.SurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private object FilamentBoot {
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

data class ScenePerfStats(
    val fps: Int = 60,
    val frameTimeMs: Float = 16.6f,
    val modelInstances: Int = 0,
)

/**
 * High-performance Google Filament PBR 3D Forest Scene for Step 1-2 & 1-3 ("جنگل انبوه"):
 * - Full sculpted & normal-mapped PBR `.glb` models with baked vertex AO
 * - Procedural forest canopy IBL reflection + skybox cubemaps
 * - Articulated 3-hit melee combo + heavy strike + equippable wooden club on Pixel's right hand
 * - Interactive flint/branch ground pickups & multi-hit harvestable trees with camera impact trauma
 */
@Composable
fun FilamentForestSceneView(
    simulation: ForestWorldSimulation,
    joystickX: Float,
    joystickY: Float,
    dashTriggerSeq: Int,
    attackTriggerSeq: Int,
    attackIsHeavy: Boolean,
    pickupTriggerSeq: Int,
    selectedWeaponSlot: Int,
    shielding: Boolean,
    beltLampActive: Boolean,
    ambientParticles: Boolean,
    onHudSnapshot: (WorldHudSnapshot) -> Unit,
    onGatherReward: (Map<String, Long>, Long) -> Unit = { _, _ -> },
    onPerfStats: (ScenePerfStats) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val latestJoyX by rememberUpdatedState(joystickX)
    val latestJoyY by rememberUpdatedState(joystickY)
    val latestDashSeq by rememberUpdatedState(dashTriggerSeq)
    val latestAttackSeq by rememberUpdatedState(attackTriggerSeq)
    val latestAttackHeavy by rememberUpdatedState(attackIsHeavy)
    val latestPickupSeq by rememberUpdatedState(pickupTriggerSeq)
    val latestWeaponSlot by rememberUpdatedState(selectedWeaponSlot)
    val latestShielding by rememberUpdatedState(shielding)
    val latestLamp by rememberUpdatedState(beltLampActive)
    val latestParticles by rememberUpdatedState(ambientParticles)
    val latestSnapshotCb by rememberUpdatedState(onHudSnapshot)
    val latestGatherCb by rememberUpdatedState(onGatherReward)
    val latestPerfCb by rememberUpdatedState(onPerfStats)

    val host = remember {
        FilamentBoot.ensureInit()
        FilamentForestHost(context.applicationContext, simulation)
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
            SurfaceView(ctx).also { sv ->
                host.attachSurfaceView(sv) {
                    host.readInputs(
                        joyX = latestJoyX,
                        joyY = latestJoyY,
                        dashSeq = latestDashSeq,
                        attackSeq = latestAttackSeq,
                        attackHeavy = latestAttackHeavy,
                        pickupSeq = latestPickupSeq,
                        weaponSlot = latestWeaponSlot,
                        shielding = latestShielding,
                        beltLamp = latestLamp,
                        particles = latestParticles,
                        onSnapshot = latestSnapshotCb,
                        onGather = latestGatherCb,
                        onPerf = latestPerfCb,
                    )
                }
            }
        },
        update = {
            host.readInputs(
                joyX = latestJoyX,
                joyY = latestJoyY,
                dashSeq = latestDashSeq,
                attackSeq = latestAttackSeq,
                attackHeavy = latestAttackHeavy,
                pickupSeq = latestPickupSeq,
                weaponSlot = latestWeaponSlot,
                shielding = latestShielding,
                beltLamp = latestLamp,
                particles = latestParticles,
                onSnapshot = latestSnapshotCb,
                onGather = latestGatherCb,
                onPerf = latestPerfCb,
            )
        },
    )
}

private class FilamentForestHost(
    private val appContext: android.content.Context,
    private val sim: ForestWorldSimulation,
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

    private val createdLightEntities = mutableListOf<Int>()
    private var portalLightEntity: Int = 0
    private var beltLampEntity: Int = 0

    private val loadedAssets = mutableListOf<FilamentAsset>()
    private var totalModelInstances: Int = 0

    // Dynamic animated entities + rest pose matrices
    private var pixelAsset: FilamentAsset? = null
    private val pixelRest = HashMap<String, FloatArray>()
    private val pixelNodes = HashMap<String, Int>()
    private var clubRootEntity: Int = 0
    private var lastClubShown: Boolean? = null

    private var narenjAsset: FilamentAsset? = null
    private val narenjRest = HashMap<String, FloatArray>()
    private val narenjNodes = HashMap<String, Int>()

    private var hohoAsset: FilamentAsset? = null
    private val hohoRest = HashMap<String, FloatArray>()
    private val hohoNodes = HashMap<String, Int>()
    private var hohoPerchY: Float = 1.20f

    private val dustMoteRoots = mutableListOf<Int>()
    private val smokePuffRoots = mutableListOf<Int>()
    private var motesWereHidden = false

    // Step 1-3 interactive world nodes mapped to Filament entity roots
    private val pickupRootById = HashMap<String, Int>()
    private val pickupWasActive = HashMap<String, Boolean>()
    private val treeRootById = HashMap<String, Int>()
    private val treeWasActive = HashMap<String, Boolean>()
    private var targetRingRoot: Int = 0
    private var targetRingHidden = true

    // Reusable 4x4 matrices (zero per-frame allocations)
    private val mWork = FloatArray(16)
    private val mDelta = FloatArray(16)
    private val mTemp = FloatArray(16)
    private val mProj = FloatArray(16)
    private val mView = FloatArray(16)
    private val mVp = FloatArray(16)
    private val projXY = FloatArray(2)

    private val framePopups = ArrayList<PendingWorldPopup>(8)
    private val frameRewards = ArrayList<PendingGatherReward>(4)

    // Smooth camera state
    private var camX = sim.pixelX
    private var camZ = sim.pixelZ
    private var viewAspect = 16f / 9f

    // Frame inputs
    private var inJoyX = 0f
    private var inJoyY = 0f
    private var inDashSeq = 0
    private var inAttackSeq = 0
    private var inAttackHeavy = false
    private var inPickupSeq = 0
    private var inWeaponSlot = 0
    private var inShielding = false
    private var inBeltLamp = false
    private var inParticles = true
    private var snapshotCallback: (WorldHudSnapshot) -> Unit = {}
    private var gatherCallback: (Map<String, Long>, Long) -> Unit = { _, _ -> }
    private var perfCallback: (ScenePerfStats) -> Unit = {}
    private var inputPullCallback: () -> Unit = {}

    private var isRunning = false
    private var lastFrameNanos = 0L
    private var hudNotifyAccum = 0f
    private var lastHudPixelX = Float.NaN
    private var lastHudPixelZ = Float.NaN
    private var lastHudLandmark: ForestLandmarkId? = null
    private var lastHudPickupId: String? = null
    private var lastFocusedTreeId: String? = null
    private var lastFocusedTreeHp: Int = -1
    private var wasBeltLamp = false
    private var perfFrames = 0
    private var perfAccumSec = 0f

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isRunning) return
            choreographer.postFrameCallback(this)

            val dtSec = if (lastFrameNanos == 0L) 0.016f else ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f)
            lastFrameNanos = frameTimeNanos

            inputPullCallback()
            sim.step(
                dtSec = dtSec,
                joyX = inJoyX,
                joyY = inJoyY,
                dashTriggerSeq = inDashSeq,
                attackTriggerSeq = inAttackSeq,
                attackIsHeavy = inAttackHeavy,
                pickupTriggerSeq = inPickupSeq,
                selectedWeaponSlot = inWeaponSlot,
            )

            // Forward newly earned gather rewards immediately to ViewModel/Repository
            frameRewards.clear()
            sim.drainPendingRewards(frameRewards)
            if (frameRewards.isNotEmpty()) {
                for (r in frameRewards) {
                    gatherCallback(r.itemDeltas, r.xpGain)
                }
            }

            updateSceneTransforms(dtSec)

            // Drain any floating popups generated this frame
            framePopups.clear()
            sim.drainPendingPopups(framePopups)

            val focusedTree = sim.getFocusedTree()
            val focusChanged = focusedTree?.id != lastFocusedTreeId || (focusedTree?.hp ?: -1) != lastFocusedTreeHp
            val targetedPickupId = sim.getTargetedPickup()?.id
            val pickupTargetChanged = targetedPickupId != lastHudPickupId
            val notifyInterval = if (focusedTree != null) 0.05f else 0.12f

            hudNotifyAccum += dtSec
            if (framePopups.isNotEmpty() || focusChanged || pickupTargetChanged || hudNotifyAccum >= notifyInterval) {
                val moved = lastHudPixelX.isNaN() ||
                    abs(sim.pixelX - lastHudPixelX) > 0.02f ||
                    abs(sim.pixelZ - lastHudPixelZ) > 0.02f ||
                    focusChanged ||
                    pickupTargetChanged ||
                    framePopups.isNotEmpty()

                val focusedHud = if (focusedTree != null) {
                    val ty = sim.terrainHeightAt(focusedTree.worldX, focusedTree.worldZ) + 2.85f
                    if (FilamentMatrixHelper.projectWorldToNormalizedScreen(
                            mVp, focusedTree.worldX, ty, focusedTree.worldZ, projXY
                        )
                    ) {
                        FocusedResourceHud(
                            id = focusedTree.id,
                            titleFa = focusedTree.titleFa,
                            hp = focusedTree.hp,
                            maxHp = focusedTree.maxHp,
                            normX = projXY[0].coerceIn(0.08f, 0.92f),
                            normY = projXY[1].coerceIn(0.08f, 0.85f),
                        )
                    } else null
                } else null

                val projectedPopups = if (framePopups.isEmpty()) {
                    emptyList()
                } else {
                    framePopups.mapNotNull { p ->
                        if (FilamentMatrixHelper.projectWorldToNormalizedScreen(
                                mVp, p.worldX, p.worldY, p.worldZ, projXY
                            )
                        ) {
                            WorldFloatingPopup(
                                id = p.id,
                                text = p.text,
                                kind = p.kind,
                                normX = projXY[0].coerceIn(0.08f, 0.92f),
                                normY = projXY[1].coerceIn(0.10f, 0.86f),
                            )
                        } else null
                    }
                }

                val provisional = sim.buildHudSnapshot(focusedHud, projectedPopups)
                if (moved || provisional.nearbyLandmark != lastHudLandmark) {
                    hudNotifyAccum = 0f
                    lastHudPixelX = provisional.pixelX
                    lastHudPixelZ = provisional.pixelZ
                    lastHudLandmark = provisional.nearbyLandmark
                    lastHudPickupId = targetedPickupId
                    lastFocusedTreeId = focusedTree?.id
                    lastFocusedTreeHp = focusedTree?.hp ?: -1
                    snapshotCallback(provisional)
                } else if (hudNotifyAccum >= notifyInterval) {
                    hudNotifyAccum = 0f
                }
            }

            if (dtSec in 0.001f..0.25f) {
                perfFrames++
                perfAccumSec += dtSec
                if (perfAccumSec >= 0.40f) {
                    val avgDt = perfAccumSec / perfFrames
                    val fps = (1f / avgDt).roundToInt().coerceIn(1, 144)
                    perfCallback(
                        ScenePerfStats(
                            fps = fps,
                            frameTimeMs = avgDt * 1000f,
                            modelInstances = totalModelInstances,
                        )
                    )
                    perfFrames = 0
                    perfAccumSec = 0f
                }
            }

            val sc = swapChain ?: return
            if (uiHelper.isReadyToRender && renderer.beginFrame(sc, frameTimeNanos)) {
                renderer.render(view)
                renderer.endFrame()
            }
        }
    }

    init {
        engine.isAutomaticInstancingEnabled = true
        setupRendererAndAtmosphere()
        loadForestWorldAssets()
    }

    fun readInputs(
        joyX: Float,
        joyY: Float,
        dashSeq: Int,
        attackSeq: Int,
        attackHeavy: Boolean,
        pickupSeq: Int,
        weaponSlot: Int,
        shielding: Boolean,
        beltLamp: Boolean,
        particles: Boolean,
        onSnapshot: (WorldHudSnapshot) -> Unit,
        onGather: (Map<String, Long>, Long) -> Unit,
        onPerf: (ScenePerfStats) -> Unit,
    ) {
        inJoyX = joyX
        inJoyY = joyY
        inDashSeq = dashSeq
        inAttackSeq = attackSeq
        inAttackHeavy = attackHeavy
        inPickupSeq = pickupSeq
        inWeaponSlot = weaponSlot
        inShielding = shielding
        inBeltLamp = beltLamp
        inParticles = particles
        snapshotCallback = onSnapshot
        gatherCallback = onGather
        perfCallback = onPerf
    }

    fun attachSurfaceView(sv: SurfaceView, pullInputs: () -> Unit) {
        surfaceView = sv
        inputPullCallback = pullInputs

        uiHelper.isOpaque = true
        uiHelper.renderCallback = object : UiHelper.RendererCallback {
            override fun onNativeWindowChanged(surface: Surface) {
                swapChain?.let { engine.destroySwapChain(it) }
                swapChain = engine.createSwapChain(surface, uiHelper.swapChainFlags)
                sv.display?.let { displayHelper.attach(renderer, it) }
            }

            override fun onDetachedFromSurface() {
                displayHelper.detach()
                swapChain?.let {
                    engine.destroySwapChain(it)
                    engine.flushAndWait()
                    swapChain = null
                }
            }

            override fun onResized(width: Int, height: Int) {
                if (width <= 0 || height <= 0) return
                view.viewport = Viewport(0, 0, width, height)
                val aspect = width.toDouble() / height.toDouble()
                viewAspect = aspect.toFloat()
                camera.setProjection(36.0, aspect, 0.35, 75.0, Camera.Fov.VERTICAL)
            }
        }
        uiHelper.attachTo(sv)
    }

    fun resume() {
        if (isRunning) return
        isRunning = true
        lastFrameNanos = 0L
        perfFrames = 0
        perfAccumSec = 0f
        choreographer.postFrameCallback(frameCallback)
    }

    fun pause() {
        isRunning = false
        choreographer.removeFrameCallback(frameCallback)
    }

    fun destroy() {
        pause()
        uiHelper.detach()
        displayHelper.detach()

        swapChain?.let { engine.destroySwapChain(it) }
        swapChain = null

        for (asset in loadedAssets) {
            scene.removeEntities(asset.entities)
            assetLoader.destroyAsset(asset)
        }
        loadedAssets.clear()

        for (le in createdLightEntities) {
            scene.removeEntity(le)
            engine.destroyEntity(le)
            EntityManager.get().destroy(le)
        }
        createdLightEntities.clear()

        colorGrading?.let { engine.destroyColorGrading(it) }
        indirectLight?.let { engine.destroyIndirectLight(it) }
        skybox?.let { engine.destroySkybox(it) }
        reflectionTex?.let { engine.destroyTexture(it) }
        skyboxTex?.let { engine.destroyTexture(it) }

        resourceLoader.destroy()
        assetLoader.destroy()
        materialProvider.destroyMaterials()
        materialProvider.destroy()

        engine.destroyView(view)
        engine.destroyScene(scene)
        engine.destroyRenderer(renderer)
        engine.destroyCameraComponent(cameraEntity)
        EntityManager.get().destroy(cameraEntity)
        engine.destroy()
    }

    private fun setupRendererAndAtmosphere() {
        view.scene = scene
        view.camera = camera

        // High-FPS mobile & emulator rendering pipeline
        view.ambientOcclusion = View.AmbientOcclusion.NONE
        view.antiAliasing = View.AntiAliasing.NONE
        view.dithering = View.Dithering.NONE
        view.dynamicResolutionOptions = View.DynamicResolutionOptions().apply {
            enabled = true
            minScale = 0.55f
            maxScale = 0.85f
            quality = View.QualityLevel.LOW
            homogeneousScaling = true
            sharpness = 0.0f
        }
        view.renderQuality = View.RenderQuality().apply {
            hdrColorBuffer = View.QualityLevel.LOW
        }
        view.setShadowingEnabled(true)
        view.setShadowType(View.ShadowType.PCF)
        view.bloomOptions = View.BloomOptions().apply {
            enabled = false
        }
        view.fogOptions = View.FogOptions().apply {
            enabled = true
            distance = 14.5f
            cutOffDistance = 40.0f
            maximumOpacity = 0.62f
            density = 0.044f
            height = 0.45f
            heightFalloff = 0.45f
            color = floatArrayOf(0.08f, 0.18f, 0.14f)
        }
        colorGrading = ColorGrading.Builder()
            .toneMapping(ColorGrading.ToneMapping.ACES_LEGACY)
            .contrast(1.08f)
            .vibrance(1.16f)
            .saturation(1.08f)
            .build(engine)
        view.colorGrading = colorGrading

        skyboxTex = FilamentMatrixHelper.createForestCubemapTexture(engine, isSkybox = true)
        skybox = Skybox.Builder()
            .environment(skyboxTex!!)
            .intensity(24_000f)
            .build(engine)
        scene.skybox = skybox

        val irradianceBands = floatArrayOf(
            0.44f, 0.49f, 0.39f,
            0.10f, 0.12f, 0.09f,
            0.16f, 0.18f, 0.13f,
            0.06f, 0.07f, 0.05f,
            0.02f, 0.03f, 0.02f,
            0.01f, 0.02f, 0.01f,
            -0.02f, -0.02f, -0.01f,
            0.02f, 0.02f, 0.01f,
            0.01f, 0.01f, 0.01f,
        )
        reflectionTex = FilamentMatrixHelper.createForestCubemapTexture(engine, isSkybox = false)
        indirectLight = IndirectLight.Builder()
            .irradiance(3, irradianceBands)
            .reflections(reflectionTex!!)
            .intensity(36_000f)
            .build(engine)
        scene.indirectLight = indirectLight

        val sun = EntityManager.get().create()
        createdLightEntities.add(sun)
        val sunShadowOpts = LightManager.ShadowOptions().apply {
            mapSize = 512
            shadowCascades = 1
            shadowFar = 22f
            stable = true
        }
        LightManager.Builder(LightManager.Type.SUN)
            .color(1.0f, 0.91f, 0.72f)
            .intensity(108_000f)
            .direction(-0.44f, -0.78f, -0.44f)
            .castShadows(true)
            .shadowOptions(sunShadowOpts)
            .build(engine, sun)
        scene.addEntity(sun)

        portalLightEntity = EntityManager.get().create()
        createdLightEntities.add(portalLightEntity)
        LightManager.Builder(LightManager.Type.POINT)
            .position(ForestLandmarkId.BROKEN_PORTAL.worldX, 1.65f, ForestLandmarkId.BROKEN_PORTAL.worldZ)
            .color(0.15f, 0.94f, 0.90f)
            .intensity(28_000f)
            .falloff(6.5f)
            .build(engine, portalLightEntity)
        scene.addEntity(portalLightEntity)

        beltLampEntity = EntityManager.get().create()
        createdLightEntities.add(beltLampEntity)
        LightManager.Builder(LightManager.Type.POINT)
            .position(sim.pixelX, 1.2f, sim.pixelZ)
            .color(1.0f, 0.84f, 0.48f)
            .intensity(0f)
            .falloff(6.5f)
            .build(engine, beltLampEntity)
        scene.addEntity(beltLampEntity)

        camera.setExposure(16f, 1f / 125f, 100f)
    }

    private fun loadSingleGlb(fileName: String): FilamentAsset? {
        val buf = FilamentMatrixHelper.loadGlbBuffer(appContext, "models/$fileName")
        val asset = assetLoader.createAsset(buf) ?: return null
        resourceLoader.loadResources(asset)
        asset.releaseSourceData()
        scene.addEntities(asset.entities)
        loadedAssets.add(asset)
        totalModelInstances++
        return asset
    }

    private fun loadInstancedGlb(fileName: String, count: Int): Pair<FilamentAsset, Array<FilamentInstance?>>? {
        if (count <= 0) return null
        val buf = FilamentMatrixHelper.loadGlbBuffer(appContext, "models/$fileName")
        val instances = arrayOfNulls<FilamentInstance>(count)
        val asset = assetLoader.createInstancedAsset(buf, instances) ?: return null
        resourceLoader.loadResources(asset)
        asset.releaseSourceData()
        for (inst in instances) {
            inst?.let {
                scene.addEntities(it.entities)
                totalModelInstances++
            }
        }
        loadedAssets.add(asset)
        return asset to instances
    }

    private fun captureNodeBindPoses(
        asset: FilamentAsset,
        nodeMap: MutableMap<String, Int>,
        restMap: MutableMap<String, FloatArray>,
        names: List<String>,
    ) {
        val tm = engine.transformManager
        for (name in names) {
            val entity = asset.getFirstEntityByName(name)
            if (entity != 0 && tm.hasComponent(entity)) {
                val ti = tm.getInstance(entity)
                nodeMap[name] = entity
                val mat = FloatArray(16)
                tm.getTransform(ti, mat)
                restMap[name] = mat
            }
        }
    }

    private fun setEntityTrs(
        entity: Int,
        tx: Float,
        ty: Float,
        tz: Float,
        rxRad: Float = 0f,
        ryRad: Float = 0f,
        rzRad: Float = 0f,
        sx: Float = 1f,
        sy: Float = 1f,
        sz: Float = 1f,
    ) {
        val tm = engine.transformManager
        if (entity == 0 || !tm.hasComponent(entity)) return
        FilamentMatrixHelper.setTrsRadians(mWork, tx, ty, tz, rxRad, ryRad, rzRad, sx, sy, sz)
        tm.setTransform(tm.getInstance(entity), mWork)
    }

    private fun disableShadowCasting(entities: IntArray) {
        val rm = engine.renderableManager
        for (entity in entities) {
            if (entity != 0 && rm.hasComponent(entity)) {
                rm.setCastShadows(rm.getInstance(entity), false)
            }
        }
    }

    private fun loadForestWorldAssets() {
        // 1. Forest Terrain (receives shadows, does not cast shadows)
        loadSingleGlb("forest_clearing.glb")?.let {
            setEntityTrs(it.root, 0f, 0f, 0f)
            disableShadowCasting(it.entities)
        }

        // 2. Main Landmarks matching dirt trails
        loadSingleGlb("crash_pod.glb")?.let {
            val lm = ForestLandmarkId.CRASH_POD
            setEntityTrs(it.root, lm.worldX, sim.terrainHeightAt(lm.worldX, lm.worldZ) - 0.06f, lm.worldZ, ryRad = 0.48f)
        }
        loadSingleGlb("ruined_workshop.glb")?.let {
            val lm = ForestLandmarkId.RUINED_WORKSHOP
            setEntityTrs(it.root, lm.worldX, sim.terrainHeightAt(lm.worldX, lm.worldZ), lm.worldZ, ryRad = 0.25f)
        }
        loadSingleGlb("broken_portal.glb")?.let {
            val lm = ForestLandmarkId.BROKEN_PORTAL
            setEntityTrs(it.root, lm.worldX, sim.terrainHeightAt(lm.worldX, lm.worldZ), lm.worldZ, ryRad = -0.45f)
        }
        loadSingleGlb("hoho_rock.glb")?.let {
            val lm = ForestLandmarkId.HOHO_ROCK
            val baseH = sim.terrainHeightAt(lm.worldX, lm.worldZ) - 0.05f
            hohoPerchY = baseH + 1.21f
            setEntityTrs(it.root, lm.worldX, baseH, lm.worldZ, ryRad = 0.15f)
        }

        // 3. HooHoo perched atop Sanctuary Rock
        hohoAsset = loadSingleGlb("hoho.glb")?.also {
            captureNodeBindPoses(it, hohoNodes, hohoRest, listOf("body", "head", "wing_l", "wing_r"))
            val lm = ForestLandmarkId.HOHO_ROCK
            setEntityTrs(it.root, lm.worldX, hohoPerchY, lm.worldZ, ryRad = sim.hohoYaw, sx = 1.08f, sy = 1.08f, sz = 1.08f)
        }

        // 4. Pixel, equppable Wooden Club & Narenj
        pixelAsset = loadSingleGlb("pixel.glb")?.also {
            captureNodeBindPoses(
                it, pixelNodes, pixelRest,
                listOf("pelvis", "torso", "head", "eye_l", "eye_r", "antenna", "arm_l", "arm_r", "leg_l", "leg_r"),
            )
        }
        loadSingleGlb("wooden_club.glb")?.also { club ->
            disableShadowCasting(club.entities)
            clubRootEntity = club.root
            val armREntity = pixelNodes["arm_r"] ?: 0
            val tm = engine.transformManager
            if (armREntity != 0 && tm.hasComponent(armREntity) && tm.hasComponent(club.root)) {
                tm.setParent(tm.getInstance(club.root), tm.getInstance(armREntity))
            }
            setEntityTrs(clubRootEntity, 0.032f, -0.28f, 0.045f, rxRad = 0.25f, sx = 0f, sy = 0f, sz = 0f)
        }
        narenjAsset = loadSingleGlb("narenj.glb")?.also {
            captureNodeBindPoses(
                it, narenjNodes, narenjRest,
                listOf("body", "head", "ear_l", "ear_r", "tail", "leg_fl", "leg_fr", "leg_bl", "leg_br"),
            )
        }

        // 5. Step 1-3 Ground Pickups (Flint & Fallen Branches)
        val flintPickups = sim.pickups.filter { it.kind == PickupKind.FLINT }
        loadInstancedGlb("flint_pickup.glb", flintPickups.size)?.let { (_, insts) ->
            flintPickups.forEachIndexed { idx, node ->
                insts[idx]?.let { inst ->
                    pickupRootById[node.id] = inst.root
                    pickupWasActive[node.id] = true
                    disableShadowCasting(inst.entities)
                    setEntityTrs(
                        inst.root,
                        node.worldX,
                        sim.terrainHeightAt(node.worldX, node.worldZ),
                        node.worldZ,
                        ryRad = node.yaw,
                        sx = 1.05f,
                        sy = 1.05f,
                        sz = 1.05f,
                    )
                }
            }
        }
        val branchPickups = sim.pickups.filter { it.kind == PickupKind.BRANCH }
        loadInstancedGlb("branch_pickup.glb", branchPickups.size)?.let { (_, insts) ->
            branchPickups.forEachIndexed { idx, node ->
                insts[idx]?.let { inst ->
                    pickupRootById[node.id] = inst.root
                    pickupWasActive[node.id] = true
                    disableShadowCasting(inst.entities)
                    setEntityTrs(
                        inst.root,
                        node.worldX,
                        sim.terrainHeightAt(node.worldX, node.worldZ),
                        node.worldZ,
                        ryRad = node.yaw,
                        sx = 1.05f,
                        sy = 1.05f,
                        sz = 1.05f,
                    )
                }
            }
        }
        loadSingleGlb("target_ring.glb")?.let { ring ->
            disableShadowCasting(ring.entities)
            targetRingRoot = ring.root
            setEntityTrs(ring.root, 0f, -10f, 0f, sx = 0f, sy = 0f, sz = 0f)
        }

        // 6. Step 1-3 Harvestable Timber Trees
        loadInstancedGlb("harvest_tree.glb", sim.harvestTrees.size)?.let { (_, insts) ->
            sim.harvestTrees.forEachIndexed { idx, tree ->
                insts[idx]?.let { inst ->
                    treeRootById[tree.id] = inst.root
                    treeWasActive[tree.id] = true
                    setEntityTrs(
                        inst.root,
                        tree.worldX,
                        sim.terrainHeightAt(tree.worldX, tree.worldZ) - 0.04f,
                        tree.worldZ,
                        ryRad = tree.yaw,
                        sx = tree.scale,
                        sy = tree.scale,
                        sz = tree.scale,
                    )
                }
            }
        }

        // 7. Ancient Pine Forest Ring (open south camera corridor so trees never obscure Pixel)
        val pineCoords = listOf(
            floatArrayOf(-9.8f, -6.5f, 1.15f, 0.2f),
            floatArrayOf(-6.8f, -9.2f, 1.25f, 1.1f),
            floatArrayOf(-2.8f, -10.5f, 1.18f, 2.3f),
            floatArrayOf(1.6f, -10.8f, 1.30f, 0.7f),
            floatArrayOf(6.0f, -9.6f, 1.22f, 1.9f),
            floatArrayOf(9.4f, -6.8f, 1.10f, 3.0f),
            floatArrayOf(11.4f, -2.5f, 1.25f, 0.4f),
            floatArrayOf(11.6f, 2.8f, 1.16f, 2.1f),
            floatArrayOf(-11.4f, -2.2f, 1.22f, 1.5f),
            floatArrayOf(-11.5f, 2.6f, 1.14f, 0.8f),
            floatArrayOf(-14.2f, -9.5f, 1.38f, 0.9f),
            floatArrayOf(-9.6f, -13.5f, 1.44f, 2.2f),
            floatArrayOf(-3.2f, -15.0f, 1.42f, 0.5f),
            floatArrayOf(3.8f, -14.8f, 1.42f, 2.8f),
            floatArrayOf(10.8f, -12.6f, 1.36f, 0.3f),
            floatArrayOf(-14.2f, 6.2f, 1.28f, 1.9f),
            floatArrayOf(14.0f, 6.8f, 1.30f, 2.4f),
        )
        loadInstancedGlb("ancient_pine.glb", pineCoords.size)?.let { (_, insts) ->
            pineCoords.forEachIndexed { i, p ->
                val inst = insts[i] ?: return@forEachIndexed
                setEntityTrs(inst.root, p[0], sim.terrainHeightAt(p[0], p[1]) - 0.12f, p[1], ryRad = p[3], sx = p[2], sy = p[2], sz = p[2])
            }
        }

        // 8. Lush Ferns, Grass/Flower Clumps & Moss Boulders (shadow-cast disabled for FPS)
        val fernCoords = listOf(
            floatArrayOf(-6.8f, -2.9f, 1.15f), floatArrayOf(-4.1f, -3.4f, 0.95f),
            floatArrayOf(-3.8f, -6.2f, 1.10f), floatArrayOf(-0.9f, -5.8f, 1.05f),
            floatArrayOf(2.4f, -5.6f, 1.15f), floatArrayOf(4.2f, -3.5f, 0.95f),
            floatArrayOf(6.8f, -3.2f, 1.20f), floatArrayOf(7.2f, 0.5f, 1.05f),
            floatArrayOf(-7.6f, 0.6f, 1.10f), floatArrayOf(-7.2f, 3.8f, 1.00f),
            floatArrayOf(6.6f, 4.1f, 1.05f), floatArrayOf(0.2f, -7.8f, 1.15f),
        )
        loadInstancedGlb("forest_fern.glb", fernCoords.size)?.let { (_, insts) ->
            fernCoords.forEachIndexed { i, f ->
                val inst = insts[i] ?: return@forEachIndexed
                setEntityTrs(inst.root, f[0], sim.terrainHeightAt(f[0], f[1]), f[1], ryRad = i * 0.9f, sx = f[2], sy = f[2], sz = f[2])
                disableShadowCasting(inst.entities)
            }
        }

        val grassCoords = buildList {
            for (i in 0 until 32) {
                val angle = i * 2.39996f
                val radius = 2.5f + ((i % 7) * 1.15f)
                val gx = cos(angle) * radius
                val gz = sin(angle) * radius * 0.85f - 0.8f
                val tooClose = ForestLandmarkId.entries.any { lm ->
                    hypot(gx - lm.worldX, gz - lm.worldZ) < lm.collisionRadius + 0.55f
                }
                if (!tooClose) {
                    val sc = 0.90f + (i % 4) * 0.15f
                    add(floatArrayOf(gx, gz, sc, angle))
                }
            }
        }
        loadInstancedGlb("grass_clump.glb", grassCoords.size)?.let { (_, insts) ->
            grassCoords.forEachIndexed { i, g ->
                val inst = insts[i] ?: return@forEachIndexed
                setEntityTrs(inst.root, g[0], sim.terrainHeightAt(g[0], g[1]) - 0.02f, g[1], ryRad = g[3], sx = g[2], sy = g[2], sz = g[2])
                disableShadowCasting(inst.entities)
            }
        }

        val boulderCoords = listOf(
            floatArrayOf(-7.5f, -0.4f, 0.9f), floatArrayOf(-6.2f, 2.8f, 0.75f),
            floatArrayOf(-4.4f, -7.4f, 1.05f), floatArrayOf(3.4f, -6.8f, 0.95f),
            floatArrayOf(7.6f, -0.6f, 0.85f), floatArrayOf(7.4f, 3.2f, 0.8f),
            floatArrayOf(-8.5f, -4.4f, 1.1f),
        )
        loadInstancedGlb("moss_boulder.glb", boulderCoords.size)?.let { (_, insts) ->
            boulderCoords.forEachIndexed { i, b ->
                val inst = insts[i] ?: return@forEachIndexed
                setEntityTrs(inst.root, b[0], sim.terrainHeightAt(b[0], b[1]) - 0.08f, b[1], ryRad = i * 1.1f, sx = b[2], sy = b[2], sz = b[2])
                disableShadowCasting(inst.entities)
            }
        }

        // 9. Single instanced batch for ambient fireflies + crash pod smoke
        val moteCount = 12
        val smokeCount = 4
        loadInstancedGlb("glow_mote.glb", moteCount + smokeCount)?.let { (_, insts) ->
            for (i in 0 until moteCount) {
                insts[i]?.let {
                    dustMoteRoots.add(it.root)
                    disableShadowCasting(it.entities)
                }
            }
            for (i in moteCount until moteCount + smokeCount) {
                insts[i]?.let {
                    smokePuffRoots.add(it.root)
                    disableShadowCasting(it.entities)
                }
            }
        }
    }

    private fun updateNodeDelta(
        nodes: Map<String, Int>,
        rest: Map<String, FloatArray>,
        name: String,
        dx: Float = 0f, dy: Float = 0f, dz: Float = 0f,
        rx: Float = 0f, ry: Float = 0f, rz: Float = 0f,
        sx: Float = 1f, sy: Float = 1f, sz: Float = 1f,
    ) {
        val ent = nodes[name] ?: return
        val base = rest[name] ?: return
        val tm = engine.transformManager
        if (!tm.hasComponent(ent)) return
        FilamentMatrixHelper.applyLocalDelta(mTemp, base, mDelta, dx, dy, dz, rx, ry, rz, sx, sy, sz)
        tm.setTransform(tm.getInstance(ent), mTemp)
    }

    private fun updateSceneTransforms(dt: Float) {
        val tm = engine.transformManager
        tm.openLocalTransformTransaction()

        val t = sim.elapsedSec
        val pGroundY = sim.terrainHeightAt(sim.pixelX, sim.pixelZ)
        val nGroundY = sim.terrainHeightAt(sim.narenjX, sim.narenjZ)

        // --- Pixel root + articulated Idle/Run + 3-Hit Combo / Heavy Attack animation ---
        pixelAsset?.let { asset ->
            val sp = sim.pixelSpeedNorm
            val walk = sim.pixelWalkPhase
            val bounce = if (sp > 0.05f) abs(sin(walk)) * 0.055f * sp else sin(t * 2.4f) * 0.015f
            val lean = sp * 0.14f

            val pAtk = sim.attackSwingProgress()
            val attacking = sim.isAttacking()
            val swingBell = if (attacking) sin(pAtk * PI.toFloat()) else 0f

            var torsoPitch = lean
            var torsoYaw = if (sp > 0.05f) sin(walk) * 0.06f * sp else 0f
            var armLRx = sin(walk) * 0.58f * sp
            var armLRz = -0.06f
            var armRRx = -sin(walk) * 0.58f * sp
            var armRRy = 0f
            var armRRz = 0.06f

            if (attacking) {
                if (sim.activeAttackHeavy) {
                    // Heavy windup (0..0.38) then overhead slam (0.38..1)
                    val heavyCurve = if (pAtk < 0.38f) -(pAtk / 0.38f) * 0.75f else sin(((pAtk - 0.38f) / 0.62f) * PI.toFloat()) * 1.85f
                    armRRx = -heavyCurve
                    armLRx = -heavyCurve * 0.55f
                    torsoPitch += heavyCurve * 0.22f
                } else {
                    when (sim.activeComboStep) {
                        1 -> {
                            // Quick right strike
                            armRRx = -swingBell * 1.45f
                            armLRx = swingBell * 0.48f
                            torsoYaw = swingBell * 0.26f
                        }
                        2 -> {
                            if (inWeaponSlot == 1) {
                                // Club backhand cross sweep
                                armRRx = -swingBell * 1.15f
                                armRRy = -swingBell * 0.72f
                                armRRz = -swingBell * 0.55f
                                torsoYaw = -swingBell * 0.34f
                            } else {
                                // Left fist cross punch
                                armLRx = -swingBell * 1.55f
                                armRRx = swingBell * 0.45f
                                torsoYaw = -swingBell * 0.28f
                            }
                        }
                        else -> {
                            // Combo 3 finisher upper-arc slam
                            armRRx = -swingBell * 1.75f
                            armLRx = -swingBell * 0.90f
                            torsoPitch += swingBell * 0.26f
                            torsoYaw = swingBell * 0.30f
                        }
                    }
                }
            }

            if (sim.isPickingUp()) {
                val pPick = sin(sim.pickupReachProgress() * PI.toFloat())
                torsoPitch += pPick * 0.34f
                armRRx = -pPick * 1.15f
            }

            if (inShielding) {
                armLRx = -0.95f
                armLRz = 0.35f
            }

            setEntityTrs(asset.root, sim.pixelX, pGroundY + bounce, sim.pixelZ, ryRad = sim.pixelYaw)
            updateNodeDelta(pixelNodes, pixelRest, "torso", rx = torsoPitch, ry = torsoYaw)
            updateNodeDelta(pixelNodes, pixelRest, "arm_l", rx = armLRx, rz = armLRz)
            updateNodeDelta(pixelNodes, pixelRest, "arm_r", rx = armRRx, ry = armRRy, rz = armRRz)
            val swing = sin(walk) * 0.58f * sp
            updateNodeDelta(pixelNodes, pixelRest, "leg_l", rx = -swing * 0.95f)
            updateNodeDelta(pixelNodes, pixelRest, "leg_r", rx = swing * 0.95f)

            val headYaw = if (sp < 0.05f && !attacking) sin(t * 1.1f) * 0.14f else 0f
            val headPitch = if (sp < 0.05f && !attacking) sin(t * 1.7f) * 0.05f else -lean * 0.45f
            updateNodeDelta(pixelNodes, pixelRest, "head", rx = headPitch, ry = headYaw)
            updateNodeDelta(pixelNodes, pixelRest, "antenna", rz = sin(t * 3.8f + walk * 0.5f) * 0.12f)

            val blinkMod = t % 3.4f
            val eyeScaleY = if (blinkMod in 3.22f..3.36f) 0.14f else 1.0f
            updateNodeDelta(pixelNodes, pixelRest, "eye_l", sy = eyeScaleY)
            updateNodeDelta(pixelNodes, pixelRest, "eye_r", sy = eyeScaleY)

            val showClub = inWeaponSlot == 1
            if (clubRootEntity != 0 && showClub != lastClubShown) {
                lastClubShown = showClub
                val s = if (showClub) 1.0f else 0f
                setEntityTrs(clubRootEntity, 0.032f, -0.28f, 0.045f, rxRad = 0.25f, sx = s, sy = s, sz = s)
            }
        }

        // --- Narenj upright companion animation ---
        narenjAsset?.let { asset ->
            val sp = sim.narenjSpeedNorm
            val walk = sim.narenjWalkPhase
            val hop = if (sp > 0.05f) abs(sin(walk)) * 0.055f * sp else sin(t * 2.8f) * 0.012f
            setEntityTrs(asset.root, sim.narenjX, nGroundY + hop, sim.narenjZ, ryRad = sim.narenjYaw, sx = 1.0f, sy = 1.0f, sz = 1.0f)

            val trot = sin(walk) * 0.56f * sp
            updateNodeDelta(narenjNodes, narenjRest, "body", rx = sp * 0.14f)
            updateNodeDelta(narenjNodes, narenjRest, "leg_bl", rx = trot)
            updateNodeDelta(narenjNodes, narenjRest, "leg_br", rx = -trot)
            updateNodeDelta(narenjNodes, narenjRest, "leg_fl", rx = -trot * 0.72f)
            updateNodeDelta(narenjNodes, narenjRest, "leg_fr", rx = trot * 0.72f)

            val wag = sin(t * (if (sp > 0.05f) 9.5f else 5.2f)) * 0.36f
            updateNodeDelta(narenjNodes, narenjRest, "tail", ry = wag, rx = sin(t * 3.2f) * 0.08f)
            updateNodeDelta(narenjNodes, narenjRest, "head", rx = sin(t * 2.1f) * 0.06f - sp * 0.10f, ry = sin(t * 1.4f) * 0.10f)
            val earTwitch = if ((t % 4.1f) > 3.92f) 0.20f else 0f
            updateNodeDelta(narenjNodes, narenjRest, "ear_l", rz = earTwitch)
        }

        // --- HooHoo breathing & gaze tracking ---
        hohoAsset?.let { asset ->
            val lm = ForestLandmarkId.HOHO_ROCK
            setEntityTrs(asset.root, lm.worldX, hohoPerchY, lm.worldZ, ryRad = 0.1f, sx = 1.08f, sy = 1.08f, sz = 1.08f)
            val breath = 1.0f + sin(t * 2.1f) * 0.025f
            updateNodeDelta(hohoNodes, hohoRest, "body", sx = breath, sz = breath)
            updateNodeDelta(hohoNodes, hohoRest, "head", ry = (sim.hohoYaw - 0.1f) * 0.72f, rx = sin(t * 1.6f) * 0.04f)
        }

        // --- Step 1-3 Ground Pickups (stationary on terrain for both flint & branch, hide when gathered) ---
        sim.pickups.forEach { node ->
            val root = pickupRootById[node.id] ?: return@forEach
            if (node.active) {
                if (pickupWasActive[node.id] == false) {
                    pickupWasActive[node.id] = true
                    val y = sim.terrainHeightAt(node.worldX, node.worldZ)
                    setEntityTrs(root, node.worldX, y, node.worldZ, ryRad = node.yaw, sx = 1.05f, sy = 1.05f, sz = 1.05f)
                }
            } else if (pickupWasActive[node.id] == true) {
                pickupWasActive[node.id] = false
                setEntityTrs(root, 0f, -10f, 0f, sx = 0f, sy = 0f, sz = 0f)
            }
        }

        // --- Glowing 3D target ring underneath the targeted ground pickup ---
        val targetPickup = sim.getTargetedPickup()
        if (targetRingRoot != 0) {
            if (targetPickup != null) {
                targetRingHidden = false
                val ringY = sim.terrainHeightAt(targetPickup.worldX, targetPickup.worldZ) + 0.015f
                val pulse = 0.94f + sin(t * 5.2f) * 0.08f
                setEntityTrs(
                    targetRingRoot,
                    targetPickup.worldX,
                    ringY,
                    targetPickup.worldZ,
                    ryRad = t * 1.1f,
                    sx = pulse,
                    sy = 1.0f,
                    sz = pulse,
                )
            } else if (!targetRingHidden) {
                targetRingHidden = true
                setEntityTrs(targetRingRoot, 0f, -10f, 0f, sx = 0f, sy = 0f, sz = 0f)
            }
        }

        // --- Step 1-3 Harvestable Timber Trees (hit wobble + chop disappear/respawn) ---
        sim.harvestTrees.forEach { tree ->
            val root = treeRootById[tree.id] ?: return@forEach
            if (tree.active) {
                val y = sim.terrainHeightAt(tree.worldX, tree.worldZ) - 0.04f
                val shakeFactor = (tree.hitShakeSec / 0.30f).coerceIn(0f, 1f)
                if (treeWasActive[tree.id] == false || shakeFactor > 0.001f) {
                    treeWasActive[tree.id] = true
                    val wobbleZ = sin(t * 54f) * 0.085f * shakeFactor
                    val wobbleX = cos(t * 47f) * 0.055f * shakeFactor
                    setEntityTrs(
                        root,
                        tree.worldX,
                        y,
                        tree.worldZ,
                        rxRad = wobbleX,
                        ryRad = tree.yaw,
                        rzRad = wobbleZ,
                        sx = tree.scale,
                        sy = tree.scale,
                        sz = tree.scale,
                    )
                }
            } else if (treeWasActive[tree.id] == true) {
                treeWasActive[tree.id] = false
                setEntityTrs(root, tree.worldX, -10f, tree.worldZ, sx = 0f, sy = 0f, sz = 0f)
            }
        }

        // --- Ambient forest dust motes ---
        if (inParticles) {
            motesWereHidden = false
            dustMoteRoots.forEachIndexed { idx, root ->
                val phase = (t * (0.28f + (idx % 4) * 0.07f) + idx * 0.63f)
                val rx = ((idx * 37 % 16) - 8) * 1.05f + sin(phase) * 0.65f
                val rz = ((idx * 53 % 14) - 8) * 1.05f + cos(phase * 0.8f) * 0.65f
                val ry = 0.65f + (idx % 5) * 0.45f + sin(phase * 1.3f) * 0.35f
                setEntityTrs(root, rx, ry, rz, sx = 0.65f, sy = 0.65f, sz = 0.65f)
            }
        } else if (!motesWereHidden) {
            motesWereHidden = true
            dustMoteRoots.forEach { root -> setEntityTrs(root, 0f, -10f, 0f, sx = 0f, sy = 0f, sz = 0f) }
        }

        val pod = ForestLandmarkId.CRASH_POD
        smokePuffRoots.forEachIndexed { idx, root ->
            val cycle = (t * 0.55f + idx * 0.20f) % 1.0f
            val s = (1.1f + cycle * 1.8f) * (1f - cycle * 0.5f)
            val sx = pod.worldX - 0.15f + sin(cycle * 5f + idx) * 0.22f
            val sy = 2.05f + cycle * 2.3f
            val sz = pod.worldZ + cos(cycle * 4f + idx) * 0.18f
            setEntityTrs(root, sx, sy, sz, sx = s, sy = s, sz = s)
        }

        if (inBeltLamp || wasBeltLamp) {
            wasBeltLamp = inBeltLamp
            val lm = engine.lightManager
            if (beltLampEntity != 0 && lm.hasComponent(beltLampEntity)) {
                val li = lm.getInstance(beltLampEntity)
                if (inBeltLamp) {
                    lm.setPosition(li, sim.pixelX, pGroundY + 1.15f, sim.pixelZ)
                    lm.setIntensity(li, 38_000f)
                } else {
                    lm.setIntensity(li, 0f)
                }
            }
        }

        tm.commitLocalTransformTransaction()

        // --- Semi-isometric hero-framed follow camera + subtle damped impact trauma ---
        val followLerp = (dt * 6.5f).coerceAtMost(1f)
        camX += (sim.pixelX - camX) * followLerp
        camZ += (sim.pixelZ - camZ) * followLerp

        val traumaSq = sim.cameraShakeTrauma * sim.cameraShakeTrauma
        val shakeX = sin(t * 52f) * 0.13f * traumaSq
        val shakeY = cos(t * 67f) * 0.08f * traumaSq

        val eyeX = camX + shakeX
        val eyeY = 5.85f + shakeY
        val eyeZ = camZ + 7.55f
        val targetX = camX + shakeX * 0.65f
        val targetY = 0.72f + shakeY * 0.65f
        val targetZ = camZ - 0.30f

        camera.lookAt(
            eyeX.toDouble(), eyeY.toDouble(), eyeZ.toDouble(),
            targetX.toDouble(), targetY.toDouble(), targetZ.toDouble(),
            0.0, 1.0, 0.0,
        )
        FilamentMatrixHelper.computeViewProjection(
            outVp = mVp,
            tempProj = mProj,
            tempView = mView,
            fovYDeg = 36f,
            aspect = viewAspect,
            near = 0.35f,
            far = 75f,
            eyeX = eyeX,
            eyeY = eyeY,
            eyeZ = eyeZ,
            targetX = targetX,
            targetY = targetY,
            targetZ = targetZ,
        )
    }
}
