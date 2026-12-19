package com.example.scene3d

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Technique 2 (2.5D Layered Hand-Painted Cards + Sculpted 3D Bark Trunk) test model
 * faithfully matching the reference gouache oak tree:
 *  - Named glTF nodes: `OakTrunk` (bark + smooth matte painted pebbles) and `OakCanopy`
 *    so Filament keeps crisp shadows on trunk/pebbles and casts soft feathery canopy shadows
 *    onto the ground WITHOUT dark self-shadow banding between overlapping foliage cards.
 *  - Real pre-baked hand-painted gouache textures loaded from `assets/trees/`:
 *      * `oak_bark_painted.png` (+ `oak_bark_normal.png`, `oak_bark_mr.png`)
 *      * `oak_leaf_cluster.png` (halo-free eroded + color-dilated RGBA alpha mask)
 *  - Distinct billowing asymmetric cloud clusters built from curved domed 4x4 cards with
 *    transferred spherical normals for soft Ghibli-style lighting from every 360° & 42° iso angle.
 */
object OakPaintedCardTreeBuilder {

    const val NODE_TRUNK = "OakTrunk"
    const val NODE_CANOPY = "OakCanopy"

    const val ASSET_LEAF_CLUSTER = "trees/oak_leaf_cluster.png"
    const val ASSET_BARK_ALBEDO = "trees/oak_bark_painted.png"
    const val ASSET_BARK_NORMAL = "trees/oak_bark_normal.png"
    const val ASSET_BARK_MR = "trees/oak_bark_mr.png"

    fun buildFromContext(context: Context): ByteBuffer {
        val assets = context.assets
        val leafPng = assets.open(ASSET_LEAF_CLUSTER).use { it.readBytes() }
        val barkPng = assets.open(ASSET_BARK_ALBEDO).use { it.readBytes() }
        val barkNormalPng = assets.open(ASSET_BARK_NORMAL).use { it.readBytes() }
        val barkMrPng = assets.open(ASSET_BARK_MR).use { it.readBytes() }
        return build(
            leafClusterPng = leafPng,
            barkAlbedoPng = barkPng,
            barkNormalPng = barkNormalPng,
            barkMrPng = barkMrPng,
        )
    }

    fun build(
        leafClusterPng: ByteArray,
        barkAlbedoPng: ByteArray,
        barkNormalPng: ByteArray,
        barkMrPng: ByteArray,
    ): ByteBuffer {
        val barkMesh = TreeMeshAccumulator()
        val pebbleMesh = TreeMeshAccumulator()
        val canopyMesh = TreeMeshAccumulator()

        buildSculptedOakTrunkAndRoots(barkMesh, pebbleMesh)
        buildLayeredPaintedCanopy(canopyMesh)

        barkMesh.finalizeBounds()
        pebbleMesh.finalizeBounds()
        canopyMesh.finalizeBounds()

        return packGlb(
            barkMesh = barkMesh,
            pebbleMesh = pebbleMesh,
            canopyMesh = canopyMesh,
            barkAlbedoPng = barkAlbedoPng,
            barkNormalPng = barkNormalPng,
            barkMrPng = barkMrPng,
            leafClusterPng = leafClusterPng,
        )
    }

    private fun buildSculptedOakTrunkAndRoots(bark: TreeMeshAccumulator, pebbles: TreeMeshAccumulator) {
        val barkBase = TreeVec3(1.04f, 0.99f, 0.95f)
        val barkUpper = TreeVec3(0.95f, 0.90f, 0.86f)
        val mossCollar = TreeMeshGeometry.colorSrgb(0.46f, 0.44f, 0.27f)

        // Sturdy fluted oak trunk tapering gracefully into the upper crown crotch (no flat cylinder cut!)
        TreeMeshGeometry.addSculptedLimb(
            bark,
            TreeLimbSpec(
                p0 = TreeVec3(0f, -0.06f, 0f),
                p1 = TreeVec3(0.02f, 0.56f, 0.01f),
                p2 = TreeVec3(-0.02f, 1.38f, -0.01f),
                p3 = TreeVec3(0.01f, 2.38f, 0.0f),
                rStart = 0.48f,
                rEnd = 0.16f,
                rings = 26,
                sides = 24,
                uvRepeatU = 1.8f,
                vScale = 0.50f,
                fluteAmp = 0.070f,
                fluteCount = 6,
                fluteTwist = 0.45f,
                flareBase = 0.22f,
                baseColor = barkBase,
                tipColor = barkUpper,
                groundMossTint = mossCollar,
                groundMossHeight = 0.22f,
                closeBase = true,
                closeTip = true,
                // Two iconic sculpted oval oak knots seated cleanly ON the front trunk face
                knotA = TreeVec3(-0.13f, 1.04f, 0.28f),
                knotB = TreeVec3(0.14f, 0.72f, 0.29f),
                knotRadius = 0.19f,
                radiusProfile = { t ->
                    when {
                        t < 0.28f -> TreeMeshGeometry.lerp(0.49f, 0.32f, (t / 0.28f).pow(0.68f))
                        t < 0.60f -> TreeMeshGeometry.lerp(0.32f, 0.33f, (t - 0.28f) / 0.32f)
                        t < 0.76f -> TreeMeshGeometry.lerp(0.33f, 0.36f, (t - 0.60f) / 0.16f)
                        else -> TreeMeshGeometry.lerp(0.36f, 0.16f, ((t - 0.76f) / 0.24f).pow(1.1f))
                    }
                },
            ),
        )

        // 7 plump organically-flowing sweeping buttress roots anchored seamlessly into the soil
        val rootAngles = floatArrayOf(0.14f, 0.98f, 1.86f, 2.74f, 3.60f, 4.48f, 5.38f)
        val rootReach = floatArrayOf(1.06f, 0.90f, 1.00f, 1.10f, 0.94f, 1.02f, 0.92f)
        val rootBend = floatArrayOf(22f, -18f, 20f, -20f, 18f, -18f, 15f)
        for (i in rootAngles.indices) {
            val ang = rootAngles[i]
            val dirX = cos(ang)
            val dirZ = sin(ang)
            val bendRad = Math.toRadians(rootBend[i].toDouble()).toFloat()
            val midAng = ang + bendRad * 0.42f
            val endAng = ang + bendRad
            val reach = rootReach[i]
            val r0 = if (i % 2 == 0) 0.28f else 0.23f

            val p0 = TreeVec3(0f, 0.22f, 0f)
            val p1 = TreeVec3(cos(midAng) * (reach * 0.44f), 0.11f, sin(midAng) * (reach * 0.44f))
            val p2 = TreeVec3(cos(endAng) * (reach * 0.78f), 0.045f, sin(endAng) * (reach * 0.78f))
            val p3 = TreeVec3(cos(endAng) * reach, -0.06f, sin(endAng) * reach)

            TreeMeshGeometry.addSculptedLimb(
                bark,
                TreeLimbSpec(
                    p0 = p0, p1 = p1, p2 = p2, p3 = p3,
                    rStart = r0,
                    rEnd = 0.060f,
                    rings = 16,
                    sides = 14,
                    uvRepeatU = 0.65f,
                    vScale = 0.28f,
                    fluteAmp = 0.032f,
                    fluteCount = 4,
                    fluteTwist = 0.15f,
                    baseColor = barkBase,
                    tipColor = barkBase * 0.90f,
                    groundMossTint = mossCollar,
                    groundMossHeight = 0.22f,
                    squashY = 0.42f,
                    closeBase = false,
                    closeTip = true,
                    tipShade = 0.88f,
                    radiusProfile = { t ->
                        val body = TreeMeshGeometry.lerp(r0, 0.075f, t.pow(0.82f))
                        val tipRound = if (t > 0.76f) kotlin.math.sqrt((1f - ((t - 0.76f) / 0.24f)).coerceIn(0f, 1f)) else 1f
                        (body * tipRound).coerceAtLeast(0.022f)
                    },
                ),
            )
        }

        // Smooth matte hand-painted sandy-stone pebbles (separate non-bark material — zero brown stripes!)
        val pebbleWarm = TreeMeshGeometry.colorSrgb(0.68f, 0.61f, 0.46f)
        val pebbleMid = TreeMeshGeometry.colorSrgb(0.58f, 0.53f, 0.40f)
        val pebbleCool = TreeMeshGeometry.colorSrgb(0.54f, 0.51f, 0.42f)
        TreeMeshGeometry.addSoilPebble(pebbles, TreeVec3(-0.82f, 0.024f, 0.50f), 0.115f, 0.052f, 0.092f, 0.4f, pebbleWarm)
        TreeMeshGeometry.addSoilPebble(pebbles, TreeVec3(-1.04f, 0.018f, 0.20f), 0.075f, 0.036f, 0.062f, -0.3f, pebbleCool)
        TreeMeshGeometry.addSoilPebble(pebbles, TreeVec3(-0.46f, 0.019f, 0.78f), 0.068f, 0.032f, 0.056f, 1.2f, pebbleMid)
        TreeMeshGeometry.addSoilPebble(pebbles, TreeVec3(0.76f, 0.022f, 0.56f), 0.098f, 0.046f, 0.082f, -0.6f, pebbleWarm)
        TreeMeshGeometry.addSoilPebble(pebbles, TreeVec3(1.06f, 0.018f, 0.12f), 0.078f, 0.038f, 0.064f, 0.7f, pebbleCool)
        TreeMeshGeometry.addSoilPebble(pebbles, TreeVec3(0.20f, 0.020f, 0.90f), 0.082f, 0.038f, 0.066f, 1.1f, pebbleMid)
        TreeMeshGeometry.addSoilPebble(pebbles, TreeVec3(-0.28f, 0.020f, -0.84f), 0.096f, 0.044f, 0.080f, 0.8f, pebbleCool)
        TreeMeshGeometry.addSoilPebble(pebbles, TreeVec3(0.54f, 0.022f, -0.78f), 0.086f, 0.040f, 0.072f, -0.4f, pebbleWarm)

        // Organic arching Y-fork boughs growing smoothly out of the tapered trunk crotch
        val boughs = listOf(
            // Wide sweeping left limb framing the arched opening under the foliage
            Triple(TreeVec3(-0.08f, 1.48f, 0.02f), TreeVec3(-0.52f, 1.92f, 0.10f), TreeVec3(-0.98f, 2.38f, 0.14f)),
            // Strong right limb
            Triple(TreeVec3(0.08f, 1.50f, 0.02f), TreeVec3(0.50f, 1.96f, 0.08f), TreeVec3(0.96f, 2.42f, 0.12f)),
            // Rear-left & rear-right support boughs
            Triple(TreeVec3(-0.05f, 1.56f, -0.06f), TreeVec3(-0.42f, 2.08f, -0.46f), TreeVec3(-0.76f, 2.56f, -0.82f)),
            Triple(TreeVec3(0.05f, 1.58f, -0.06f), TreeVec3(0.44f, 2.12f, -0.44f), TreeVec3(0.82f, 2.60f, -0.78f)),
            // Characteristic short stub twig under right shoulder (echoes reference!)
            Triple(TreeVec3(0.26f, 1.72f, 0.05f), TreeVec3(0.50f, 1.88f, 0.14f), TreeVec3(0.68f, 2.02f, 0.18f)),
        )
        for ((idx, pts) in boughs.withIndex()) {
            val (p0, mid, p3) = pts
            val p1 = TreeMeshGeometry.lerpVec(p0, mid, 0.54f)
            val p2 = TreeMeshGeometry.lerpVec(mid, p3, 0.54f)
            val isMain = idx < 2
            val isStub = idx == 4
            TreeMeshGeometry.addSculptedLimb(
                bark,
                TreeLimbSpec(
                    p0 = p0, p1 = p1, p2 = p2, p3 = p3,
                    rStart = when {
                        isMain -> 0.21f
                        isStub -> 0.082f
                        else -> 0.16f
                    },
                    rEnd = if (isStub) 0.044f else 0.088f,
                    rings = if (isStub) 6 else 10,
                    sides = if (isStub) 8 else 12,
                    uvRepeatU = 1.0f,
                    vScale = 0.60f,
                    fluteAmp = 0.04f,
                    fluteCount = 4,
                    baseColor = barkUpper,
                    tipColor = barkUpper * 0.88f,
                    closeBase = false,
                    closeTip = true,
                ),
            )
        }
    }

    private data class PuffCardSpec(
        val center: TreeVec3,
        val width: Float,
        val height: Float,
        val faceDir: TreeVec3,
        val rollDeg: Float = 0f,
        val flipU: Boolean = false,
        val bulge: Float = 0.32f,
        val tintScale: Float = 1.0f,
    )

    /**
     * Builds the iconic billowing asymmetric cloud-lobe silhouette of the reference oak
     * using distinct grouped sub-poufs (NO monotonous round mushroom dome!).
     * Every puff uses strongly domed 4x4 cards so zero flat edges peek out at 42° iso or side views.
     */
    private fun buildLayeredPaintedCanopy(canopy: TreeMeshAccumulator) {
        val rng = Random(8821)
        val canopyCenter = TreeVec3(0f, 3.00f, 0f)
        val cards = ArrayList<PuffCardSpec>(52)

        // Solid lush inner volume core (guarantees ZERO sky gaps from front, side, back, or 42° iso!)
        cards.add(PuffCardSpec(TreeVec3(0f, 3.08f, 0f), 2.30f, 2.15f, TreeVec3(0.0f, 0.22f, 1.0f), bulge = 0.12f, tintScale = 0.90f))
        cards.add(PuffCardSpec(TreeVec3(0f, 3.08f, 0f), 2.30f, 2.15f, TreeVec3(1.0f, 0.22f, 0.0f), flipU = true, bulge = 0.12f, tintScale = 0.90f))
        cards.add(PuffCardSpec(TreeVec3(0f, 3.22f, 0.12f), 2.15f, 2.05f, TreeVec3(0.71f, 0.45f, 0.71f), bulge = 0.14f, tintScale = 0.94f))
        cards.add(PuffCardSpec(TreeVec3(0f, 3.22f, -0.12f), 2.15f, 2.05f, TreeVec3(-0.71f, 0.45f, 0.71f), flipU = true, bulge = 0.14f, tintScale = 0.94f))
        cards.add(PuffCardSpec(TreeVec3(0f, 3.44f, 0f), 2.35f, 2.25f, TreeVec3(0.0f, 1.0f, 0.08f), rollDeg = 14f, bulge = 0.16f, tintScale = 0.98f))
        cards.add(PuffCardSpec(TreeVec3(0f, 2.66f, 0f), 2.18f, 2.02f, TreeVec3(0.0f, -0.92f, 0.22f), rollDeg = -12f, flipU = true, bulge = 0.14f, tintScale = 0.80f))

        // Helper: drops a tight plush cluster of gently bowed puffs around a sculptural lobe center
        fun addCloudLobe(
            lobeCenter: TreeVec3,
            size: Float,
            outDir: TreeVec3,
            tint: Float,
            extraTop: Boolean = false,
        ) {
            val d = outDir.norm()
            val side = TreeVec3(-d.z, 0f, d.x).let { if (it.len() < 0.05f) TreeVec3(1f, 0f, 0f) else it.norm() }
            cards.add(
                PuffCardSpec(
                    center = lobeCenter,
                    width = size,
                    height = size * 0.94f,
                    faceDir = d,
                    rollDeg = (rng.nextFloat() - 0.5f) * 12f,
                    flipU = rng.nextBoolean(),
                    bulge = 0.085f,
                    tintScale = tint,
                ),
            )
            val dSide = (d * 0.72f + side * 0.48f + TreeVec3(0f, 0.32f, 0f)).norm()
            cards.add(
                PuffCardSpec(
                    center = lobeCenter + side * (size * 0.14f) + TreeVec3(0f, size * 0.06f, 0f),
                    width = size * 0.92f,
                    height = size * 0.88f,
                    faceDir = dSide,
                    rollDeg = (rng.nextFloat() - 0.5f) * 14f,
                    flipU = rng.nextBoolean(),
                    bulge = 0.085f,
                    tintScale = tint * 1.02f,
                ),
            )
            if (extraTop) {
                val dTop = (d * 0.50f + TreeVec3(0f, 0.86f, 0f)).norm()
                cards.add(
                    PuffCardSpec(
                        center = lobeCenter + TreeVec3(0f, size * 0.15f, 0f),
                        width = size * 0.94f,
                        height = size * 0.90f,
                        faceDir = dTop,
                        rollDeg = (rng.nextFloat() - 0.5f) * 16f,
                        flipU = rng.nextBoolean(),
                        bulge = 0.095f,
                        tintScale = (tint * 1.04f).coerceAtMost(1.07f),
                    ),
                )
            }
        }

        // --- Sculpted Asymmetric Lower Skirt Cloud Lobes (buoyant plush frame around Y-fork!) ---
        addCloudLobe(TreeVec3(-1.34f, 2.74f, 0.22f), 1.54f, TreeVec3(-0.84f, 0.32f, 0.44f), 0.96f, extraTop = true)
        addCloudLobe(TreeVec3(1.36f, 2.72f, 0.18f), 1.56f, TreeVec3(0.84f, 0.30f, 0.44f), 0.96f, extraTop = true)
        addCloudLobe(TreeVec3(-0.74f, 2.72f, 0.94f), 1.48f, TreeVec3(-0.46f, 0.28f, 0.84f), 0.99f)
        addCloudLobe(TreeVec3(0.74f, 2.74f, 0.92f), 1.50f, TreeVec3(0.46f, 0.30f, 0.84f), 1.00f)
        addCloudLobe(TreeVec3(-1.06f, 2.68f, -0.90f), 1.52f, TreeVec3(-0.66f, 0.30f, -0.68f), 0.94f, extraTop = true)
        addCloudLobe(TreeVec3(1.10f, 2.70f, -0.86f), 1.52f, TreeVec3(0.68f, 0.30f, -0.66f), 0.94f, extraTop = true)
        addCloudLobe(TreeVec3(0.02f, 2.72f, -1.14f), 1.56f, TreeVec3(0.0f, 0.30f, -0.95f), 0.95f)

        // --- Mid Tier Billowing Asymmetric Shoulder Lobes ---
        addCloudLobe(TreeVec3(-1.04f, 3.36f, 0.08f), 1.56f, TreeVec3(-0.76f, 0.50f, 0.36f), 1.02f, extraTop = true)
        addCloudLobe(TreeVec3(1.04f, 3.38f, 0.12f), 1.54f, TreeVec3(0.74f, 0.52f, 0.38f), 1.02f, extraTop = true)
        addCloudLobe(TreeVec3(-0.26f, 3.36f, 0.86f), 1.56f, TreeVec3(-0.22f, 0.48f, 0.84f), 1.04f)
        addCloudLobe(TreeVec3(0.54f, 3.32f, 0.64f), 1.46f, TreeVec3(0.48f, 0.52f, 0.70f), 1.03f)
        addCloudLobe(TreeVec3(-0.54f, 3.34f, -0.82f), 1.52f, TreeVec3(-0.42f, 0.50f, -0.76f), 0.99f)
        addCloudLobe(TreeVec3(0.56f, 3.36f, -0.78f), 1.52f, TreeVec3(0.46f, 0.50f, -0.74f), 0.99f)

        // --- Broad Rounded Storybook Oak Crown Crest (plush from front, side, AND 42° iso!) ---
        addCloudLobe(TreeVec3(-0.56f, 3.74f, 0.06f), 1.56f, TreeVec3(-0.42f, 0.86f, 0.28f), 1.05f)
        addCloudLobe(TreeVec3(0.58f, 3.72f, -0.06f), 1.54f, TreeVec3(0.44f, 0.86f, -0.26f), 1.05f)
        addCloudLobe(TreeVec3(-0.18f, 3.80f, 0.16f), 1.58f, TreeVec3(-0.16f, 0.84f, 0.50f), 1.06f)
        addCloudLobe(TreeVec3(0.24f, 3.76f, -0.18f), 1.54f, TreeVec3(0.24f, 0.84f, -0.48f), 1.05f)
        cards.add(PuffCardSpec(TreeVec3(0.0f, 3.86f, 0.0f), 1.78f, 1.68f, TreeVec3(0.0f, 0.99f, 0.12f), rollDeg = 10f, bulge = 0.10f, tintScale = 1.07f))

        for (card in cards) {
            addDomedFoliageCard(canopy, card, canopyCenter)
        }
    }

    /**
     * Adds a strongly bowed 4x4 dome card oriented toward `spec.faceDir` while keeping the painted
     * sunlit crown of `oak_leaf_cluster.png` aligned roughly skyward.
     * Applies **transferred spherical canopy normals** for cohesive soft gouache lighting.
     */
    private fun addDomedFoliageCard(
        mesh: TreeMeshAccumulator,
        spec: PuffCardSpec,
        canopyCenter: TreeVec3,
    ) {
        val fwd = spec.faceDir.norm()
        val worldUpHint = if (abs(fwd.y) < 0.86f) TreeVec3(0f, 1f, 0f) else TreeVec3(0f, 0f, -1f)
        val right0 = worldUpHint.cross(fwd).norm()
        val up0 = fwd.cross(right0).norm()

        val rollRad = Math.toRadians(spec.rollDeg.toDouble()).toFloat()
        val cr = cos(rollRad)
        val sr = sin(rollRad)
        val right = (right0 * cr + up0 * sr).norm()
        val up = (up0 * cr - right0 * sr).norm()

        val segs = 4
        val start = mesh.vertexCount

        // Soft warm sunlit top -> gentle cool-sage bottom (balanced so ACES never crushes!)
        val warmTop = TreeVec3(1.06f, 1.04f, 0.95f)
        val midTone = TreeVec3(0.99f, 1.00f, 0.94f)
        val coolBot = TreeVec3(0.78f, 0.84f, 0.76f)

        for (iy in 0..segs) {
            val v = iy.toFloat() / segs.toFloat()
            val yLocal = (v - 0.5f) * spec.height
            val dv = (v - 0.5f) * 2f
            for (ix in 0..segs) {
                val u = ix.toFloat() / segs.toFloat()
                val xLocal = (u - 0.5f) * spec.width
                val du = (u - 0.5f) * 2f

                val radialSq = (du * du + dv * dv).coerceAtMost(2f)
                val domeZ = (1f - radialSq * 0.5f).coerceAtLeast(0f) * spec.bulge * spec.width

                val pos = spec.center + right * xLocal + up * yLocal + fwd * domeZ

                val sphereOffset = pos - canopyCenter
                val transferredN = TreeVec3(
                    sphereOffset.x * 0.80f,
                    sphereOffset.y * 0.65f + 0.92f,
                    sphereOffset.z * 0.80f,
                ).norm()

                val hFrac = ((pos.y - 2.05f) / 2.25f).coerceIn(0f, 1f)
                val vGrad = (0.78f * hFrac + 0.22f * v).coerceIn(0f, 1f)
                val tint = if (vGrad > 0.5f) {
                    TreeMeshGeometry.lerpVec(midTone, warmTop, (vGrad - 0.5f) * 2f)
                } else {
                    TreeMeshGeometry.lerpVec(coolBot, midTone, vGrad * 2f)
                }

                val texU = if (spec.flipU) 1f - u else u
                val texV = 1f - v
                mesh.addVertex(
                    pos.x, pos.y, pos.z,
                    transferredN.x, transferredN.y, transferredN.z,
                    right.x, right.y, right.z, 1f,
                    texU, texV,
                    tint.x * spec.tintScale,
                    tint.y * spec.tintScale,
                    tint.z * spec.tintScale,
                )
            }
        }

        val stride = segs + 1
        for (iy in 0 until segs) {
            for (ix in 0 until segs) {
                val a = start + iy * stride + ix
                val b = start + iy * stride + ix + 1
                val c = start + (iy + 1) * stride + ix + 1
                val d = start + (iy + 1) * stride + ix
                mesh.addQuad(a, b, c, d)
            }
        }
    }

    // -------------------------------------------------------------------------
    // Two-Node GLB 2.0 Packer (`OakTrunk` with bark + smooth pebbles, `OakCanopy`)
    // -------------------------------------------------------------------------
    private fun packGlb(
        barkMesh: TreeMeshAccumulator,
        pebbleMesh: TreeMeshAccumulator,
        canopyMesh: TreeMeshAccumulator,
        barkAlbedoPng: ByteArray,
        barkNormalPng: ByteArray,
        barkMrPng: ByteArray,
        leafClusterPng: ByteArray,
    ): ByteBuffer {
        val m0 = meshToByteChunks(barkMesh)    // 0..5
        val m1 = meshToByteChunks(pebbleMesh)  // 6..11
        val m2 = meshToByteChunks(canopyMesh)  // 12..17
        val chunks = ArrayList<Pair<ByteArray, Int?>>(22).apply {
            addAll(m0)
            addAll(m1)
            addAll(m2)
            add(Pair(barkAlbedoPng, null))  // 18
            add(Pair(barkNormalPng, null))  // 19
            add(Pair(barkMrPng, null))      // 20
            add(Pair(leafClusterPng, null)) // 21
        }

        var cursor = 0
        val offsets = IntArray(chunks.size)
        for (i in chunks.indices) {
            cursor = pad4(cursor)
            offsets[i] = cursor
            cursor += chunks[i].first.size
        }
        val binPadded = pad4(cursor)

        val bvArray = JSONArray()
        for (i in chunks.indices) {
            bvArray.put(bv(0, offsets[i], chunks[i].first.size, chunks[i].second))
        }

        val json = JSONObject().apply {
            put("asset", JSONObject().put("version", "2.0").put("generator", "FGStudioOakPaintedCardBuilder"))
            put("scene", 0)
            put("scenes", JSONArray().put(JSONObject().put("nodes", JSONArray().put(0).put(1))))
            put(
                "nodes",
                JSONArray()
                    .put(JSONObject().put("name", NODE_TRUNK).put("mesh", 0))
                    .put(JSONObject().put("name", NODE_CANOPY).put("mesh", 1)),
            )
            put(
                "samplers",
                JSONArray()
                    .put(JSONObject().put("magFilter", 9729).put("minFilter", 9987).put("wrapS", 10497).put("wrapT", 10497))
                    .put(JSONObject().put("magFilter", 9729).put("minFilter", 9987).put("wrapS", 33071).put("wrapT", 33071)),
            )
            put(
                "images",
                JSONArray()
                    .put(JSONObject().put("bufferView", 18).put("mimeType", "image/png"))
                    .put(JSONObject().put("bufferView", 19).put("mimeType", "image/png"))
                    .put(JSONObject().put("bufferView", 20).put("mimeType", "image/png"))
                    .put(JSONObject().put("bufferView", 21).put("mimeType", "image/png")),
            )
            put(
                "textures",
                JSONArray()
                    .put(JSONObject().put("sampler", 0).put("source", 0))
                    .put(JSONObject().put("sampler", 0).put("source", 1))
                    .put(JSONObject().put("sampler", 0).put("source", 2))
                    .put(JSONObject().put("sampler", 1).put("source", 3)),
            )
            put(
                "materials",
                JSONArray()
                    .put(
                        JSONObject().apply {
                            put("name", "TreeBarkMat")
                            put(
                                "pbrMetallicRoughness",
                                JSONObject()
                                    .put("baseColorTexture", JSONObject().put("index", 0))
                                    .put("metallicFactor", 0.0)
                                    .put("roughnessFactor", 1.0)
                                    .put("metallicRoughnessTexture", JSONObject().put("index", 2)),
                            )
                            put("normalTexture", JSONObject().put("index", 1).put("scale", 0.48))
                        },
                    )
                    .put(
                        JSONObject().apply {
                            put("name", "TreePebbleMat")
                            put(
                                "pbrMetallicRoughness",
                                JSONObject()
                                    .put("baseColorFactor", JSONArray(listOf(1.0, 1.0, 1.0, 1.0)))
                                    .put("metallicFactor", 0.0)
                                    .put("roughnessFactor", 0.96),
                            )
                        },
                    )
                    .put(
                        JSONObject().apply {
                            put("name", "TreeLeafCardMat")
                            put("alphaMode", "MASK")
                            put("alphaCutoff", 0.45)
                            put("doubleSided", true)
                            put(
                                "pbrMetallicRoughness",
                                JSONObject()
                                    .put("baseColorTexture", JSONObject().put("index", 3))
                                    .put("metallicFactor", 0.0)
                                    .put("roughnessFactor", 0.94),
                            )
                        },
                    ),
            )
            put(
                "meshes",
                JSONArray()
                    .put(
                        JSONObject().put("name", NODE_TRUNK).put(
                            "primitives",
                            JSONArray()
                                .put(primitiveObj(0, 0))
                                .put(primitiveObj(6, 1)),
                        ),
                    )
                    .put(
                        JSONObject().put("name", NODE_CANOPY).put(
                            "primitives",
                            JSONArray().put(primitiveObj(12, 2)),
                        ),
                    ),
            )
            put("buffers", JSONArray().put(JSONObject().put("byteLength", binPadded)))
            put("bufferViews", bvArray)
            put(
                "accessors",
                JSONArray().apply {
                    putMeshAccessors(this, barkMesh, 0)
                    putMeshAccessors(this, pebbleMesh, 6)
                    putMeshAccessors(this, canopyMesh, 12)
                },
            )
        }

        val jsonBytes = json.toString().replace("\\/", "/").toByteArray(Charsets.UTF_8)
        val jsonPadded = pad4(jsonBytes.size)
        val totalLen = 12 + 8 + jsonPadded + 8 + binPadded
        return ByteBuffer.allocateDirect(totalLen).order(ByteOrder.LITTLE_ENDIAN).apply {
            putInt(0x46546C67)
            putInt(2)
            putInt(totalLen)
            putInt(jsonPadded)
            putInt(0x4E4F534A)
            put(jsonBytes)
            repeat(jsonPadded - jsonBytes.size) { put(0x20.toByte()) }
            putInt(binPadded)
            putInt(0x004E4942)
            var written = 0
            for (i in chunks.indices) {
                val pad = offsets[i] - written
                if (pad > 0) {
                    repeat(pad) { put(0.toByte()) }
                    written += pad
                }
                put(chunks[i].first)
                written += chunks[i].first.size
            }
            repeat(binPadded - written) { put(0.toByte()) }
            rewind()
        }
    }

    private fun meshToByteChunks(mesh: TreeMeshAccumulator): List<Pair<ByteArray, Int?>> = listOf(
        Pair(floatListToLeBytes(mesh.positions), 34962),
        Pair(floatListToLeBytes(mesh.normals), 34962),
        Pair(floatListToLeBytes(mesh.tangents), 34962),
        Pair(floatListToLeBytes(mesh.uvs), 34962),
        Pair(floatListToLeBytes(mesh.colors), 34962),
        Pair(intListToLeBytes(mesh.indices), 34963),
    )

    private fun primitiveObj(baseAccessor: Int, materialIdx: Int): JSONObject =
        JSONObject().apply {
            put(
                "attributes",
                JSONObject()
                    .put("POSITION", baseAccessor)
                    .put("NORMAL", baseAccessor + 1)
                    .put("TANGENT", baseAccessor + 2)
                    .put("TEXCOORD_0", baseAccessor + 3)
                    .put("COLOR_0", baseAccessor + 4),
            )
            put("indices", baseAccessor + 5)
            put("material", materialIdx)
        }

    private fun putMeshAccessors(array: JSONArray, mesh: TreeMeshAccumulator, baseIdx: Int) {
        val vertCount = mesh.positions.size / 3
        array.put(
            accessor(baseIdx, 5126, vertCount, "VEC3").apply {
                put("min", JSONArray(listOf(mesh.minX.toDouble(), mesh.minY.toDouble(), mesh.minZ.toDouble())))
                put("max", JSONArray(listOf(mesh.maxX.toDouble(), mesh.maxY.toDouble(), mesh.maxZ.toDouble())))
            },
        )
        array.put(accessor(baseIdx + 1, 5126, vertCount, "VEC3"))
        array.put(accessor(baseIdx + 2, 5126, vertCount, "VEC4"))
        array.put(accessor(baseIdx + 3, 5126, vertCount, "VEC2"))
        array.put(accessor(baseIdx + 4, 5126, vertCount, "VEC4"))
        array.put(accessor(baseIdx + 5, 5125, mesh.indices.size, "SCALAR"))
    }

    private fun bv(buffer: Int, byteOffset: Int, byteLength: Int, target: Int?): JSONObject =
        JSONObject().apply {
            put("buffer", buffer)
            put("byteOffset", byteOffset)
            put("byteLength", byteLength)
            if (target != null) put("target", target)
        }

    private fun accessor(bufferView: Int, componentType: Int, count: Int, type: String): JSONObject =
        JSONObject().put("bufferView", bufferView).put("componentType", componentType).put("count", count).put("type", type)

    private fun pad4(n: Int): Int = (n + 3) and 3.inv()

    private fun floatListToLeBytes(src: List<Float>): ByteArray {
        val bb = ByteBuffer.allocate(src.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (v in src) bb.putFloat(v)
        return bb.array()
    }

    private fun intListToLeBytes(src: List<Int>): ByteArray {
        val bb = ByteBuffer.allocate(src.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (v in src) bb.putInt(v)
        return bb.array()
    }
}
