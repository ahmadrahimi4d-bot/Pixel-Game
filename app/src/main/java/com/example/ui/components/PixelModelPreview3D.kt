package com.example.ui.components

import android.view.Choreographer
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.scene3d.FilamentMatrixHelper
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
import com.google.android.filament.gltfio.Gltfio
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.gltfio.UbershaderProvider
import com.google.android.filament.utils.Utils
import kotlin.math.sin

private object PreviewFilamentBoot {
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

/**
 * Interactive 3D Filament TextureView inspection stage for `models/pixel.glb` inside the Character
 * panel. Renders on TextureView (safe layering inside modals) and supports smooth horizontal
 * touch-drag 360-degree rotation.
 */
@Composable
fun PixelModelPreview3D(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var yawRadians by remember { mutableFloatStateOf(0.28f) }
    val latestYaw by rememberUpdatedState(yawRadians)

    val host = remember {
        PreviewFilamentBoot.ensureInit()
        PixelPreviewHost(context.applicationContext)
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

    Box(
        modifier = modifier.pointerInput(Unit) {
            detectHorizontalDragGestures { change, dragAmount ->
                change.consume()
                yawRadians += dragAmount * 0.015f
            }
        },
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                TextureView(ctx).also { tv ->
                    host.attachTextureView(tv) { latestYaw }
                }
            },
            update = {
                host.setTargetYaw(latestYaw)
            },
        )
    }
}

private class PixelPreviewHost(
    private val appContext: android.content.Context,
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
    private var indirectLight: IndirectLight? = null
    private var reflectionTex: Texture? = null
    private var colorGrading: ColorGrading? = null
    private val lightEntities = mutableListOf<Int>()

    private var pixelAsset: FilamentAsset? = null
    private val pixelNodes = HashMap<String, Int>()
    private val pixelRest = HashMap<String, FloatArray>()

    private val mWork = FloatArray(16)
    private val mDelta = FloatArray(16)
    private val mTemp = FloatArray(16)

    private var targetYaw = 0.28f
    private var smoothedYaw = 0.28f
    private var yawSupplier: () -> Float = { targetYaw }
    private var isRunning = false
    private var lastFrameNanos = 0L
    private var elapsedSec = 0f

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isRunning) return
            choreographer.postFrameCallback(this)

            val dt = if (lastFrameNanos == 0L) 0.016f
            else ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            lastFrameNanos = frameTimeNanos
            elapsedSec += dt

            targetYaw = yawSupplier()
            smoothedYaw += (targetYaw - smoothedYaw) * (dt * 14f).coerceAtMost(1f)
            updateTransforms()

            val sc = swapChain ?: return
            if (uiHelper.isReadyToRender && renderer.beginFrame(sc, frameTimeNanos)) {
                renderer.render(view)
                renderer.endFrame()
            }
        }
    }

    init {
        setupScene()
        loadPixel()
    }

    private fun setupScene() {
        view.scene = scene
        view.camera = camera
        view.ambientOcclusion = View.AmbientOcclusion.NONE
        view.antiAliasing = View.AntiAliasing.NONE
        view.dithering = View.Dithering.NONE
        view.setShadowingEnabled(false)
        view.bloomOptions = View.BloomOptions().apply { enabled = false }

        colorGrading = ColorGrading.Builder()
            .toneMapping(ColorGrading.ToneMapping.ACES_LEGACY)
            .contrast(1.06f)
            .vibrance(1.12f)
            .build(engine)
        view.colorGrading = colorGrading

        // Dark charcoal slate background matching the Character frame interior
        skybox = Skybox.Builder()
            .color(0.068f, 0.086f, 0.098f, 1.0f)
            .build(engine)
        scene.skybox = skybox

        val irradianceBands = floatArrayOf(
            0.52f, 0.56f, 0.50f,
            0.12f, 0.14f, 0.12f,
            0.18f, 0.20f, 0.16f,
            0.08f, 0.09f, 0.07f,
            0.03f, 0.04f, 0.03f,
            0.02f, 0.02f, 0.02f,
            -0.02f, -0.02f, -0.01f,
            0.02f, 0.02f, 0.01f,
            0.01f, 0.01f, 0.01f,
        )
        reflectionTex = FilamentMatrixHelper.createForestCubemapTexture(engine, isSkybox = false)
        indirectLight = IndirectLight.Builder()
            .irradiance(3, irradianceBands)
            .reflections(reflectionTex!!)
            .intensity(34_000f)
            .build(engine)
        scene.indirectLight = indirectLight

        val keySun = EntityManager.get().create()
        lightEntities.add(keySun)
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(1.0f, 0.92f, 0.78f)
            .intensity(92_000f)
            .direction(-0.36f, -0.48f, -0.80f)
            .castShadows(false)
            .build(engine, keySun)
        scene.addEntity(keySun)

        val rimCyan = EntityManager.get().create()
        lightEntities.add(rimCyan)
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(0.28f, 0.90f, 0.88f)
            .intensity(42_000f)
            .direction(0.60f, -0.18f, 0.78f)
            .castShadows(false)
            .build(engine, rimCyan)
        scene.addEntity(rimCyan)

        camera.setExposure(16f, 1f / 125f, 100f)
        camera.lookAt(
            0.0, 0.58, 2.38,
            0.0, 0.50, 0.0,
            0.0, 1.0, 0.0,
        )
    }

    private fun loadPixel() {
        val buf = FilamentMatrixHelper.loadGlbBuffer(appContext, "models/pixel.glb")
        val asset = assetLoader.createAsset(buf) ?: return
        resourceLoader.loadResources(asset)
        asset.releaseSourceData()
        scene.addEntities(asset.entities)
        pixelAsset = asset

        val tm = engine.transformManager
        val names = listOf("torso", "head", "eye_l", "eye_r", "antenna", "arm_l", "arm_r")
        for (name in names) {
            val entity = asset.getFirstEntityByName(name)
            if (entity != 0 && tm.hasComponent(entity)) {
                val ti = tm.getInstance(entity)
                pixelNodes[name] = entity
                val mat = FloatArray(16)
                tm.getTransform(ti, mat)
                pixelRest[name] = mat
            }
        }
    }

    private fun updateNodeDelta(
        name: String,
        rx: Float = 0f,
        ry: Float = 0f,
        rz: Float = 0f,
        sy: Float = 1f,
    ) {
        val ent = pixelNodes[name] ?: return
        val base = pixelRest[name] ?: return
        val tm = engine.transformManager
        if (!tm.hasComponent(ent)) return
        FilamentMatrixHelper.applyLocalDelta(mTemp, base, mDelta, rxRad = rx, ryRad = ry, rzRad = rz, sy = sy)
        tm.setTransform(tm.getInstance(ent), mTemp)
    }

    private fun updateTransforms() {
        val asset = pixelAsset ?: return
        val tm = engine.transformManager
        tm.openLocalTransformTransaction()

        val bob = sin(elapsedSec * 2.2f) * 0.014f
        if (tm.hasComponent(asset.root)) {
            FilamentMatrixHelper.setTrsRadians(mWork, 0f, bob, 0f, ryRad = smoothedYaw)
            tm.setTransform(tm.getInstance(asset.root), mWork)
        }

        updateNodeDelta("torso", rx = sin(elapsedSec * 1.8f) * 0.025f)
        updateNodeDelta("head", ry = sin(elapsedSec * 1.1f) * 0.08f, rx = sin(elapsedSec * 1.6f) * 0.03f)
        updateNodeDelta("arm_l", rz = -0.06f + sin(elapsedSec * 2.0f) * 0.03f)
        updateNodeDelta("arm_r", rz = 0.06f - sin(elapsedSec * 2.0f) * 0.03f)
        updateNodeDelta("antenna", rz = sin(elapsedSec * 3.5f) * 0.11f)

        val blinkMod = elapsedSec % 3.6f
        val eyeScaleY = if (blinkMod in 3.42f..3.56f) 0.14f else 1.0f
        updateNodeDelta("eye_l", sy = eyeScaleY)
        updateNodeDelta("eye_r", sy = eyeScaleY)

        tm.commitLocalTransformTransaction()
    }

    fun setTargetYaw(yaw: Float) {
        targetYaw = yaw
    }

    fun attachTextureView(tv: TextureView, pullYaw: () -> Float) {
        yawSupplier = pullYaw
        uiHelper.isOpaque = true
        uiHelper.renderCallback = object : UiHelper.RendererCallback {
            override fun onNativeWindowChanged(surface: Surface) {
                swapChain?.let { engine.destroySwapChain(it) }
                swapChain = engine.createSwapChain(surface, uiHelper.swapChainFlags)
                tv.display?.let { displayHelper.attach(renderer, it) }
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
                camera.setProjection(32.0, aspect, 0.1, 20.0, Camera.Fov.VERTICAL)
            }
        }
        uiHelper.attachTo(tv)
    }

    fun resume() {
        if (isRunning) return
        isRunning = true
        lastFrameNanos = 0L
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

        pixelAsset?.let { asset ->
            scene.removeEntities(asset.entities)
            assetLoader.destroyAsset(asset)
        }
        pixelAsset = null

        for (le in lightEntities) {
            scene.removeEntity(le)
            engine.destroyEntity(le)
            EntityManager.get().destroy(le)
        }
        lightEntities.clear()

        colorGrading?.let { engine.destroyColorGrading(it) }
        indirectLight?.let { engine.destroyIndirectLight(it) }
        skybox?.let { engine.destroySkybox(it) }
        reflectionTex?.let { engine.destroyTexture(it) }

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
}
