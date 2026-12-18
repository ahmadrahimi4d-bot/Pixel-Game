package com.example.scene3d

import android.graphics.Bitmap
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Real-time hand-painted gouache 3D forest tree GLB builder producing all four
 * approved species from the concept sheet (`ForestTreeVariant`):
 *  - BROADLEAF_OAK ("بلوط تنومند")
 *  - SLENDER_YOUNG ("درخت جوان")
 *  - LAYERED_PINE ("کاج چندطبقه")
 *  - GNARLED_ANCIENT_OAK ("بلوط کهنسال")
 *
 * Designed specifically for crisp readability under Filament ACES + directional shadows:
 *  - Continuous seamless bark atlas (zero horizontal UV seam)
 *  - Lush plush scalloped billowing foliage clouds with sparse rim-feathered leaf cards
 *  - High-key warm gouache albedo & lifted underside vertex colors (zero crushed black cavities)
 *  - Broad rounded grounded buttress roots seated softly at y = 0
 */
object ForestTreeGlbBuilder {

    fun buildTreeGlb(variant: ForestTreeVariant, textureSize: Int = 640): ByteBuffer {
        val barkMesh = TreeMeshAccumulator()
        val canopyMesh = TreeMeshAccumulator()
        val tuftMesh = TreeMeshAccumulator()

        when (variant) {
            ForestTreeVariant.BROADLEAF_OAK -> buildBroadleafOak(barkMesh, canopyMesh, tuftMesh)
            ForestTreeVariant.SLENDER_YOUNG -> buildSlenderYoung(barkMesh, canopyMesh, tuftMesh)
            ForestTreeVariant.LAYERED_PINE -> buildLayeredPine(barkMesh, canopyMesh, tuftMesh)
            ForestTreeVariant.GNARLED_ANCIENT_OAK -> buildGnarledAncientOak(barkMesh, canopyMesh, tuftMesh)
        }

        barkMesh.finalizeBounds()
        canopyMesh.finalizeBounds()
        tuftMesh.finalizeBounds()

        val textures = TreeHandPaintedTextures.buildForVariant(variant, textureSize)
        return packThreeMaterialGlb(
            barkMesh = barkMesh,
            canopyMesh = canopyMesh,
            tuftMesh = tuftMesh,
            textures = textures,
            barkNormalScale = if (variant == ForestTreeVariant.GNARLED_ANCIENT_OAK) 0.80 else 0.66,
            canopyNormalScale = if (variant == ForestTreeVariant.LAYERED_PINE) 0.44 else 0.34,
        )
    }

    /** Backwards-compatible entry point returning the primary broadleaf oak GLB. */
    fun buildForestTreeGlb(textureSize: Int = 640): ByteBuffer =
        buildTreeGlb(ForestTreeVariant.BROADLEAF_OAK, textureSize)

    /** Backwards-compatible entry point returning the tall layered pine GLB. */
    fun buildPineTreeGlb(textureSize: Int = 640): ByteBuffer =
        buildTreeGlb(ForestTreeVariant.LAYERED_PINE, textureSize)

    // -------------------------------------------------------------------------
    // 1. Broadleaf Oak ("بلوط تنومند")
    // -------------------------------------------------------------------------
    private fun buildBroadleafOak(
        bark: TreeMeshAccumulator,
        canopy: TreeMeshAccumulator,
        tuft: TreeMeshAccumulator,
    ) {
        val barkBase = TreeVec3(1.04f, 0.99f, 0.94f)
        val barkUpper = TreeVec3(0.96f, 0.91f, 0.86f)
        val mossCollar = TreeMeshGeometry.colorSrgb(0.46f, 0.43f, 0.25f)

        // Sturdy unified fluted chestnut trunk rising cleanly to the shoulder fork
        TreeMeshGeometry.addSculptedLimb(
            bark,
            TreeLimbSpec(
                p0 = TreeVec3(0f, -0.05f, 0f),
                p1 = TreeVec3(0.03f, 0.56f, 0.02f),
                p2 = TreeVec3(-0.02f, 1.24f, -0.01f),
                p3 = TreeVec3(0.0f, 1.92f, 0.0f),
                rStart = 0.43f,
                rEnd = 0.31f,
                rings = 18,
                sides = 20,
                uvRepeatU = 2.0f,
                vScale = 0.62f,
                fluteAmp = 0.065f,
                fluteCount = 6,
                fluteTwist = 0.65f,
                flareBase = 0.14f,
                baseColor = barkBase,
                tipColor = barkUpper,
                groundMossTint = mossCollar,
                groundMossHeight = 0.26f,
                closeBase = true,
                closeTip = true,
                knotA = TreeVec3(-0.16f, 0.86f, 0.25f),
                knotB = TreeVec3(0.14f, 0.66f, 0.26f),
                knotRadius = 0.14f,
                radiusProfile = { t ->
                    when {
                        t < 0.35f -> TreeMeshGeometry.lerp(0.44f, 0.28f, (t / 0.35f).pow(0.72f))
                        t < 0.72f -> TreeMeshGeometry.lerp(0.28f, 0.30f, (t - 0.35f) / 0.37f)
                        else -> TreeMeshGeometry.lerp(0.30f, 0.34f, (t - 0.72f) / 0.28f)
                    }
                },
            ),
        )

        // Broad sweeping rounded buttress roots anchored into y = 0
        val rootAngles = floatArrayOf(0.18f, 1.15f, 2.05f, 2.95f, 4.02f, 5.10f)
        val rootReach = floatArrayOf(0.94f, 0.80f, 0.88f, 0.96f, 0.82f, 0.88f)
        val rootBend = floatArrayOf(14f, -10f, 14f, -14f, 12f, -12f)
        for (i in rootAngles.indices) {
            TreeMeshGeometry.addGroundedButtressRoot(
                mesh = bark,
                angleRad = rootAngles[i],
                startY = 0.28f,
                startDist = 0.14f,
                reachDist = rootReach[i],
                rStart = if (i % 2 == 0) 0.20f else 0.16f,
                rEnd = 0.080f,
                bendAngleDeg = rootBend[i],
                archHeight = 0.07f,
                squashY = 0.65f,
                mossTint = mossCollar,
                baseColor = barkBase,
            )
        }
        // Charming tiny rounded ground pebbles nestled softly beside the roots
        val pebbleCol = TreeMeshGeometry.colorSrgb(0.62f, 0.55f, 0.42f)
        TreeMeshGeometry.addSoilPebble(bark, TreeVec3(-0.74f, 0.025f, 0.48f), 0.10f, 0.055f, 0.08f, 0.4f, pebbleCol)
        TreeMeshGeometry.addSoilPebble(bark, TreeVec3(0.68f, 0.02f, 0.52f), 0.085f, 0.048f, 0.07f, -0.5f, pebbleCol)
        TreeMeshGeometry.addSoilPebble(bark, TreeVec3(0.18f, 0.022f, 0.84f), 0.07f, 0.04f, 0.06f, 1.1f, pebbleCol)
        TreeMeshGeometry.addSoilPebble(bark, TreeVec3(-0.34f, 0.022f, -0.78f), 0.09f, 0.05f, 0.075f, 0.8f, pebbleCol)

        // Short thick upper shoulder boughs nestled warmly inside the canopy collar
        val boughs = listOf(
            Triple(TreeVec3(-0.10f, 1.50f, 0.02f), TreeVec3(-0.56f, 2.02f, 0.18f), TreeVec3(-1.05f, 2.52f, 0.30f)),
            Triple(TreeVec3(0.11f, 1.54f, -0.02f), TreeVec3(0.58f, 2.06f, 0.14f), TreeVec3(1.10f, 2.55f, 0.24f)),
            Triple(TreeVec3(-0.04f, 1.58f, -0.08f), TreeVec3(-0.36f, 2.18f, -0.56f), TreeVec3(-0.70f, 2.75f, -0.95f)),
            Triple(TreeVec3(0.06f, 1.60f, -0.06f), TreeVec3(0.42f, 2.22f, -0.52f), TreeVec3(0.82f, 2.80f, -0.92f)),
            Triple(TreeVec3(0.0f, 1.66f, 0.06f), TreeVec3(0.04f, 2.38f, 0.28f), TreeVec3(0.06f, 3.05f, 0.32f)),
        )
        for ((idx, pts) in boughs.withIndex()) {
            val (p0, mid, p3) = pts
            val p1 = TreeMeshGeometry.lerpVec(p0, mid, 0.55f)
            val p2 = TreeMeshGeometry.lerpVec(mid, p3, 0.55f)
            TreeMeshGeometry.addSculptedLimb(
                bark,
                TreeLimbSpec(
                    p0 = p0, p1 = p1, p2 = p2, p3 = p3,
                    rStart = if (idx < 2) 0.19f else 0.16f,
                    rEnd = 0.085f,
                    rings = 8, sides = 10,
                    uvRepeatU = 1.1f, vScale = 0.72f,
                    fluteAmp = 0.035f, fluteCount = 4,
                    baseColor = barkUpper,
                    tipColor = barkUpper * 0.90f,
                    closeBase = false, closeTip = true,
                ),
            )
        }

        // Lush billowing olive-moss oak crown lobes (rich shadow depth + feathery leaf-tuft silhouettes)
        val cTop = TreeMeshGeometry.colorSrgb(0.96f, 0.96f, 0.84f)
        val cMid = TreeMeshGeometry.colorSrgb(0.84f, 0.88f, 0.74f)
        val cBot = TreeMeshGeometry.colorSrgb(0.56f, 0.64f, 0.50f)
        val treeCenter = TreeVec3(0f, 3.05f, 0f)

        val lobes = listOf(
            // Lower outer skirt pillows
            CanopyLobeSpec(TreeVec3(-1.26f, 2.58f, 0.36f), 0.96f, 0.76f, 0.92f, 101, cTop, cMid, cBot, scallopAmp = 0.13f, fringeCount = 15, fringeScale = 0.84f),
            CanopyLobeSpec(TreeVec3(1.28f, 2.60f, 0.32f), 0.98f, 0.76f, 0.92f, 102, cTop, cMid, cBot, scallopAmp = 0.13f, fringeCount = 15, fringeScale = 0.84f),
            CanopyLobeSpec(TreeVec3(-0.98f, 2.56f, -0.96f), 0.94f, 0.76f, 0.90f, 103, cTop, cMid, cBot, scallopAmp = 0.13f, fringeCount = 14, fringeScale = 0.80f),
            CanopyLobeSpec(TreeVec3(1.00f, 2.58f, -0.94f), 0.94f, 0.76f, 0.90f, 104, cTop, cMid, cBot, scallopAmp = 0.13f, fringeCount = 14, fringeScale = 0.80f),
            CanopyLobeSpec(TreeVec3(0.0f, 2.62f, 1.04f), 0.96f, 0.74f, 0.86f, 105, cTop, cMid, cBot, scallopAmp = 0.13f, fringeCount = 14, fringeScale = 0.80f),
            CanopyLobeSpec(TreeVec3(0.02f, 2.60f, -1.16f), 0.98f, 0.75f, 0.88f, 106, cTop, cMid, cBot, scallopAmp = 0.13f, fringeCount = 14, fringeScale = 0.80f),
            // Mid billowing shoulder dome
            CanopyLobeSpec(TreeVec3(-0.82f, 3.32f, 0.14f), 0.96f, 0.82f, 0.92f, 107, cTop, cMid, cBot, scallopAmp = 0.13f, fringeCount = 14, fringeScale = 0.78f),
            CanopyLobeSpec(TreeVec3(0.84f, 3.34f, 0.10f), 0.96f, 0.82f, 0.92f, 108, cTop, cMid, cBot, scallopAmp = 0.13f, fringeCount = 14, fringeScale = 0.78f),
            CanopyLobeSpec(TreeVec3(-0.18f, 3.38f, -0.68f), 0.98f, 0.82f, 0.90f, 109, cTop, cMid, cBot, scallopAmp = 0.13f, fringeCount = 12, fringeScale = 0.76f),
            CanopyLobeSpec(TreeVec3(0.24f, 3.35f, 0.68f), 0.92f, 0.78f, 0.88f, 110, cTop, cMid, cBot, scallopAmp = 0.13f, fringeCount = 12, fringeScale = 0.76f),
            // Rounded crown crest
            CanopyLobeSpec(TreeVec3(-0.14f, 3.92f, -0.02f), 1.04f, 0.80f, 0.98f, 111, cTop, cMid, cBot, scallopAmp = 0.13f, fringeCount = 15, fringeScale = 0.80f),
            CanopyLobeSpec(TreeVec3(0.56f, 3.80f, -0.18f), 0.78f, 0.68f, 0.76f, 112, cTop, cMid, cBot, scallopAmp = 0.12f, fringeCount = 11, fringeScale = 0.72f),
        )
        for (lobe in lobes) {
            TreeMeshGeometry.addPlushCanopyLobe(canopy, tuft, lobe, treeCenter)
        }
    }

    // -------------------------------------------------------------------------
    // 2. Slender Young Tree ("درخت جوان")
    // -------------------------------------------------------------------------
    private fun buildSlenderYoung(
        bark: TreeMeshAccumulator,
        canopy: TreeMeshAccumulator,
        tuft: TreeMeshAccumulator,
    ) {
        val barkBase = TreeVec3(1.04f, 0.99f, 0.94f)
        val barkUpper = TreeVec3(0.98f, 0.93f, 0.88f)
        val mossCollar = TreeMeshGeometry.colorSrgb(0.50f, 0.48f, 0.28f)

        // Graceful slim S-curving warm-brown trunk matching the concept sheet silhouette
        TreeMeshGeometry.addSculptedLimb(
            bark,
            TreeLimbSpec(
                p0 = TreeVec3(0.0f, -0.04f, 0.0f),
                p1 = TreeVec3(-0.22f, 0.88f, 0.06f),
                p2 = TreeVec3(0.32f, 1.84f, -0.06f),
                p3 = TreeVec3(0.04f, 2.75f, 0.03f),
                rStart = 0.175f,
                rEnd = 0.088f,
                rings = 20,
                sides = 14,
                uvRepeatU = 1.4f,
                vScale = 0.78f,
                fluteAmp = 0.035f,
                fluteCount = 4,
                fluteTwist = 0.8f,
                flareBase = 0.065f,
                baseColor = barkBase,
                tipColor = barkUpper,
                groundMossTint = mossCollar,
                groundMossHeight = 0.18f,
                closeBase = true,
                closeTip = true,
                radiusProfile = { t ->
                    val body = TreeMeshGeometry.lerp(0.175f, 0.088f, t.pow(0.75f))
                    body
                },
            ),
        )

        // Four delicate flared root toes resting neatly on y = 0
        val rootAngles = floatArrayOf(0.25f, 1.85f, 3.35f, 4.95f)
        for (i in rootAngles.indices) {
            TreeMeshGeometry.addGroundedButtressRoot(
                mesh = bark,
                angleRad = rootAngles[i],
                startY = 0.24f,
                startDist = 0.06f,
                reachDist = if (i % 2 == 0) 0.42f else 0.34f,
                rStart = 0.075f,
                rEnd = 0.025f,
                bendAngleDeg = if (i % 2 == 0) 10f else -8f,
                archHeight = 0.05f,
                squashY = 0.58f,
                mossTint = mossCollar,
                baseColor = barkBase,
            )
        }

        // Open airy asymmetric Y-forks carrying distinct leafy puffs
        val forks = listOf(
            // Main top leader sweeping gently left-upward
            Triple(TreeVec3(0.06f, 2.52f, 0.02f), TreeVec3(-0.06f, 3.16f, 0.05f), TreeVec3(-0.18f, 3.74f, 0.02f)),
            // Left mid graceful curving branch
            Triple(TreeVec3(0.14f, 1.98f, -0.02f), TreeVec3(-0.24f, 2.46f, 0.10f), TreeVec3(-0.62f, 2.86f, 0.16f)),
            // Lower-right delicate upturned twig
            Triple(TreeVec3(0.18f, 1.72f, 0.01f), TreeVec3(0.54f, 2.02f, -0.08f), TreeVec3(0.76f, 2.48f, -0.10f)),
            // Upper-right side branch
            Triple(TreeVec3(0.09f, 2.56f, 0.02f), TreeVec3(0.36f, 2.94f, 0.08f), TreeVec3(0.62f, 3.34f, 0.12f)),
            // Rear balance twig for full 360-degree beauty
            Triple(TreeVec3(0.10f, 2.28f, -0.03f), TreeVec3(-0.08f, 2.84f, -0.34f), TreeVec3(-0.24f, 3.38f, -0.56f)),
        )
        for ((idx, pts) in forks.withIndex()) {
            val (p0, mid, p3) = pts
            val p1 = TreeMeshGeometry.lerpVec(p0, mid, 0.56f)
            val p2 = TreeMeshGeometry.lerpVec(mid, p3, 0.54f)
            TreeMeshGeometry.addSculptedLimb(
                bark,
                TreeLimbSpec(
                    p0 = p0, p1 = p1, p2 = p2, p3 = p3,
                    rStart = if (idx == 0) 0.082f else 0.062f,
                    rEnd = 0.030f,
                    rings = 10, sides = 10,
                    uvRepeatU = 1.0f, vScale = 0.9f,
                    fluteAmp = 0.025f, fluteCount = 4,
                    baseColor = barkUpper,
                    tipColor = barkUpper * 0.94f,
                    closeBase = false, closeTip = true,
                ),
            )
        }

        // Airy light spring-olive foliage puffs matching the 4 distinct clusters in the concept sheet
        val cTop = TreeMeshGeometry.colorSrgb(0.98f, 0.97f, 0.86f)
        val cMid = TreeMeshGeometry.colorSrgb(0.86f, 0.90f, 0.76f)
        val cBot = TreeMeshGeometry.colorSrgb(0.60f, 0.68f, 0.52f)
        val treeCenter = TreeVec3(0f, 3.35f, 0f)

        val puffs = listOf(
            // Top crown cluster
            CanopyLobeSpec(TreeVec3(-0.20f, 3.92f, 0.04f), 0.66f, 0.58f, 0.62f, 201, cTop, cMid, cBot, scallopAmp = 0.13f, fringeCount = 13, fringeScale = 0.60f),
            CanopyLobeSpec(TreeVec3(-0.62f, 3.66f, 0.14f), 0.48f, 0.42f, 0.46f, 202, cTop, cMid, cBot, scallopAmp = 0.13f, fringeCount = 11, fringeScale = 0.52f),
            // Left mid puff
            CanopyLobeSpec(TreeVec3(-0.72f, 2.94f, 0.18f), 0.56f, 0.46f, 0.52f, 203, cTop, cMid, cBot, scallopAmp = 0.13f, fringeCount = 12, fringeScale = 0.54f),
            // Upper-right puff
            CanopyLobeSpec(TreeVec3(0.62f, 3.44f, 0.12f), 0.56f, 0.48f, 0.52f, 204, cTop, cMid, cBot, scallopAmp = 0.13f, fringeCount = 12, fringeScale = 0.54f),
            // Lower-right delicate puff
            CanopyLobeSpec(TreeVec3(0.84f, 2.58f, -0.10f), 0.52f, 0.44f, 0.48f, 205, cTop, cMid, cBot, scallopAmp = 0.13f, fringeCount = 12, fringeScale = 0.52f),
            // Back depth puff for seamless 360-degree inspection
            CanopyLobeSpec(TreeVec3(-0.22f, 3.48f, -0.58f), 0.58f, 0.48f, 0.54f, 206, cTop, cMid, cBot, scallopAmp = 0.13f, fringeCount = 11, fringeScale = 0.54f),
            CanopyLobeSpec(TreeVec3(0.24f, 3.74f, -0.26f), 0.48f, 0.42f, 0.46f, 207, cTop, cMid, cBot, scallopAmp = 0.12f, fringeCount = 10, fringeScale = 0.48f),
        )
        for (p in puffs) {
            TreeMeshGeometry.addPlushCanopyLobe(canopy, tuft, p, treeCenter)
        }
    }

    // -------------------------------------------------------------------------
    // 3. Tall Layered Pine ("کاج چندطبقه")
    // -------------------------------------------------------------------------
    private fun buildLayeredPine(
        bark: TreeMeshAccumulator,
        canopy: TreeMeshAccumulator,
        @Suppress("UNUSED_PARAMETER") tuft: TreeMeshAccumulator,
    ) {
        val cedarBase = TreeVec3(1.05f, 0.99f, 0.95f)
        val cedarUpper = TreeVec3(0.98f, 0.90f, 0.86f)

        // Tall straight furrowed reddish-cedar trunk (with gentle organic sway at crown)
        TreeMeshGeometry.addSculptedLimb(
            bark,
            TreeLimbSpec(
                p0 = TreeVec3(0f, -0.04f, 0f),
                p1 = TreeVec3(0.02f, 1.65f, 0.01f),
                p2 = TreeVec3(-0.02f, 3.45f, -0.01f),
                p3 = TreeVec3(0.02f, 5.15f, 0.0f),
                rStart = 0.28f,
                rEnd = 0.055f,
                rings = 22,
                sides = 16,
                uvRepeatU = 1.6f,
                vScale = 0.58f,
                fluteAmp = 0.055f,
                fluteCount = 6,
                fluteTwist = 0.35f,
                flareBase = 0.11f,
                baseColor = cedarBase,
                tipColor = cedarUpper,
                closeBase = true,
                closeTip = true,
                radiusProfile = { t ->
                    TreeMeshGeometry.lerp(0.28f, 0.055f, t.pow(0.88f))
                },
            ),
        )

        // Neat flaring cedar buttress roots grounded softly at y = 0
        val rootAngles = floatArrayOf(0.1f, 1.38f, 2.65f, 3.92f, 5.20f)
        for (i in rootAngles.indices) {
            TreeMeshGeometry.addGroundedButtressRoot(
                mesh = bark,
                angleRad = rootAngles[i],
                startY = 0.30f,
                startDist = 0.11f,
                reachDist = if (i % 2 == 0) 0.58f else 0.48f,
                rStart = 0.12f,
                rEnd = 0.038f,
                bendAngleDeg = if (i % 2 == 0) 6f else -5f,
                archHeight = 0.06f,
                squashY = 0.58f,
                baseColor = cedarBase,
            )
        }

        // Cute short broken cedar stub twig sticking out below the lowest skirt (matches concept!)
        TreeMeshGeometry.addSculptedLimb(
            bark,
            TreeLimbSpec(
                p0 = TreeVec3(0.14f, 0.82f, 0.08f),
                p1 = TreeVec3(0.32f, 0.94f, 0.14f),
                p2 = TreeVec3(0.46f, 1.00f, 0.18f),
                p3 = TreeVec3(0.56f, 1.00f, 0.20f),
                rStart = 0.068f, rEnd = 0.024f,
                rings = 6, sides = 8,
                uvRepeatU = 0.8f, vScale = 1.0f,
                fluteAmp = 0.03f, fluteCount = 4,
                baseColor = cedarBase, tipColor = cedarUpper,
                closeBase = false, closeTip = true,
            ),
        )

        // 6 stepped drooping sage-emerald needle whorls leaving subtle bark peeks between upper tiers
        val pTop = TreeMeshGeometry.colorSrgb(0.96f, 1.00f, 0.93f)
        val pMid = TreeMeshGeometry.colorSrgb(0.84f, 0.92f, 0.84f)
        val pBot = TreeMeshGeometry.colorSrgb(0.56f, 0.68f, 0.60f)

        data class PineTier(val y: Float, val count: Int, val len: Float, val baseW: Float, val drop: Float, val thick: Float, val phase: Float)
        val tiers = listOf(
            PineTier(y = 1.62f, count = 11, len = 1.54f, baseW = 0.90f, drop = 0.58f, thick = 0.22f, phase = 0.0f),
            PineTier(y = 2.34f, count = 10, len = 1.34f, baseW = 0.80f, drop = 0.52f, thick = 0.20f, phase = 0.34f),
            PineTier(y = 3.04f, count = 9, len = 1.14f, baseW = 0.70f, drop = 0.46f, thick = 0.18f, phase = 0.68f),
            PineTier(y = 3.70f, count = 8, len = 0.94f, baseW = 0.60f, drop = 0.40f, thick = 0.16f, phase = 0.15f),
            PineTier(y = 4.30f, count = 8, len = 0.72f, baseW = 0.50f, drop = 0.34f, thick = 0.14f, phase = 0.52f),
            PineTier(y = 4.82f, count = 7, len = 0.50f, baseW = 0.38f, drop = 0.26f, thick = 0.12f, phase = 0.88f),
        )

        for ((tIdx, tier) in tiers.withIndex()) {
            // Subtle warm bark collar shadow tucking beneath each whorl
            for (i in 0 until tier.count) {
                val frac = i.toFloat() / tier.count.toFloat()
                val jitter = sin(i * 2.7f + tIdx * 1.9f) * 0.08f
                val ang = frac * 2f * PI.toFloat() + tier.phase + jitter
                val lenMul = 1f + sin(i * 1.9f + tIdx * 3.1f) * 0.10f
                val yOff = sin(i * 3.3f + tIdx) * 0.055f
                val origin = TreeVec3(cos(ang) * 0.05f, tier.y + yOff, sin(ang) * 0.05f)
                TreeMeshGeometry.addDroopingPineFrond(
                    mesh = canopy,
                    origin = origin,
                    angleRad = ang,
                    length = tier.len * lenMul,
                    baseWidth = tier.baseW,
                    dropAmount = tier.drop,
                    thickness = tier.thick,
                    topColor = pTop,
                    midColor = pMid,
                    bottomColor = pBot,
                    phase = ang * 2f + tIdx,
                    tipCurl = 0.09f,
                )
            }
        }

        // Pointed tufted pine top spire matching the concept sheet
        TreeMeshGeometry.addPineTopSpire(
            mesh = canopy,
            baseY = 4.66f,
            tipY = 5.66f,
            baseRadius = 0.28f,
            topColor = pTop,
            midColor = pMid,
            bottomColor = pBot,
            tiltX = 0.045f,
            tiltZ = -0.015f,
        )
    }

    // -------------------------------------------------------------------------
    // 4. Gnarled Ancient Oak ("بلوط کهنسال")
    // -------------------------------------------------------------------------
    private fun buildGnarledAncientOak(
        bark: TreeMeshAccumulator,
        canopy: TreeMeshAccumulator,
        tuft: TreeMeshAccumulator,
    ) {
        val barkBase = TreeVec3(1.02f, 0.99f, 0.93f)
        val barkUpper = TreeVec3(0.95f, 0.91f, 0.85f)
        val mossTint = TreeMeshGeometry.colorSrgb(0.49f, 0.56f, 0.28f)

        // Thick twisted leaning ancient trunk with sculpted lower-left hollow cavity & heavy moss
        TreeMeshGeometry.addSculptedLimb(
            bark,
            TreeLimbSpec(
                p0 = TreeVec3(-0.08f, -0.05f, 0.0f),
                p1 = TreeVec3(-0.18f, 0.62f, 0.06f),
                p2 = TreeVec3(0.22f, 1.30f, -0.04f),
                p3 = TreeVec3(0.14f, 1.94f, 0.02f),
                rStart = 0.50f,
                rEnd = 0.33f,
                rings = 22,
                sides = 24,
                uvRepeatU = 2.2f,
                vScale = 0.56f,
                fluteAmp = 0.085f,
                fluteCount = 7,
                fluteTwist = 1.25f,
                flareBase = 0.19f,
                baseColor = barkBase,
                tipColor = barkUpper,
                groundMossTint = mossTint,
                groundMossHeight = 0.58f,
                closeBase = true,
                closeTip = true,
                hollowCenter = TreeVec3(-0.28f, 0.72f, 0.36f),
                hollowDir = TreeVec3(-0.46f, 0.08f, 0.88f),
                hollowRadius = 0.28f,
                radiusProfile = { t ->
                    when {
                        t < 0.32f -> TreeMeshGeometry.lerp(0.52f, 0.36f, (t / 0.32f).pow(0.75f))
                        t < 0.70f -> TreeMeshGeometry.lerp(0.36f, 0.34f, (t - 0.32f) / 0.38f)
                        else -> TreeMeshGeometry.lerp(0.34f, 0.36f, (t - 0.70f) / 0.30f)
                    }
                },
            ),
        )

        // Sprawling heavy gnarled root buttresses sweeping far across the soil
        val rootAngles = floatArrayOf(0.08f, 1.12f, 2.08f, 3.04f, 4.05f, 5.18f)
        val rootReach = floatArrayOf(1.16f, 0.98f, 1.08f, 1.22f, 1.00f, 1.10f)
        val rootBend = floatArrayOf(18f, -14f, 16f, -18f, 15f, -12f)
        for (i in rootAngles.indices) {
            TreeMeshGeometry.addGroundedButtressRoot(
                mesh = bark,
                angleRad = rootAngles[i],
                startY = 0.30f,
                startDist = 0.16f,
                reachDist = rootReach[i],
                rStart = if (i % 2 == 0) 0.24f else 0.19f,
                rEnd = 0.088f,
                bendAngleDeg = rootBend[i],
                archHeight = 0.08f,
                squashY = 0.64f,
                mossTint = mossTint,
                baseColor = barkBase,
            )
        }
        val pebbleCol = TreeMeshGeometry.colorSrgb(0.60f, 0.54f, 0.40f)
        TreeMeshGeometry.addSoilPebble(bark, TreeVec3(-0.92f, 0.025f, 0.60f), 0.11f, 0.06f, 0.09f, 0.3f, pebbleCol)
        TreeMeshGeometry.addSoilPebble(bark, TreeVec3(0.88f, 0.022f, 0.54f), 0.095f, 0.05f, 0.08f, -0.7f, pebbleCol)

        // Expressive twisting open gnarled boughs framing asymmetric golden-olive canopy pads
        data class GnarledBough(val p0: TreeVec3, val p1: TreeVec3, val p2: TreeVec3, val p3: TreeVec3, val r0: Float, val r1: Float)
        val boughs = listOf(
            // Wide sweeping left-lower dramatic limb (tucked cleanly inside left pad)
            GnarledBough(
                TreeVec3(-0.08f, 1.50f, 0.06f),
                TreeVec3(-0.72f, 1.82f, 0.20f),
                TreeVec3(-1.14f, 2.38f, 0.14f),
                TreeVec3(-1.26f, 2.74f, 0.18f),
                0.20f, 0.085f,
            ),
            // Sweeping right rising limb (tucked inside right pad)
            GnarledBough(
                TreeVec3(0.22f, 1.56f, 0.02f),
                TreeVec3(0.84f, 1.98f, 0.14f),
                TreeVec3(1.22f, 2.52f, 0.18f),
                TreeVec3(1.30f, 2.86f, 0.16f),
                0.19f, 0.082f,
            ),
            // Tall upper-left arching bough
            GnarledBough(
                TreeVec3(0.06f, 1.72f, -0.02f),
                TreeVec3(-0.26f, 2.36f, -0.14f),
                TreeVec3(-0.56f, 2.94f, -0.06f),
                TreeVec3(-0.66f, 3.40f, 0.02f),
                0.17f, 0.075f,
            ),
            // Tall right crown bough
            GnarledBough(
                TreeVec3(0.18f, 1.74f, -0.04f),
                TreeVec3(0.52f, 2.40f, -0.14f),
                TreeVec3(0.72f, 3.04f, -0.08f),
                TreeVec3(0.78f, 3.50f, -0.04f),
                0.18f, 0.078f,
            ),
            // Rear anchor bough
            GnarledBough(
                TreeVec3(0.06f, 1.62f, -0.12f),
                TreeVec3(0.08f, 2.28f, -0.62f),
                TreeVec3(-0.08f, 2.84f, -0.96f),
                TreeVec3(-0.14f, 3.12f, -1.02f),
                0.16f, 0.075f,
            ),
        )
        for (b in boughs) {
            TreeMeshGeometry.addSculptedLimb(
                bark,
                TreeLimbSpec(
                    p0 = b.p0, p1 = b.p1, p2 = b.p2, p3 = b.p3,
                    rStart = b.r0, rEnd = b.r1,
                    rings = 10, sides = 12,
                    uvRepeatU = 1.2f, vScale = 0.70f,
                    fluteAmp = 0.055f, fluteCount = 5, fluteTwist = 1.1f,
                    baseColor = barkUpper, tipColor = barkUpper * 0.90f,
                    groundMossTint = mossTint, groundMossHeight = 2.0f,
                    closeBase = false, closeTip = true,
                ),
            )
        }

        // Luminous warm golden yellow-olive upper pads over rich sage-olive undersides
        val cTop = TreeMeshGeometry.colorSrgb(1.00f, 0.96f, 0.78f)
        val cMid = TreeMeshGeometry.colorSrgb(0.86f, 0.88f, 0.70f)
        val cBot = TreeMeshGeometry.colorSrgb(0.54f, 0.62f, 0.48f)
        val treeCenter = TreeVec3(0.08f, 3.15f, 0f)

        val pads = listOf(
            // Wide sweeping left lower pad
            CanopyLobeSpec(TreeVec3(-1.42f, 2.80f, 0.22f), 0.92f, 0.66f, 0.86f, 401, cTop, cMid, cBot, scallopAmp = 0.13f, flattenBottom = 0.26f, fringeCount = 15, fringeScale = 0.80f),
            // Right wide lower pad
            CanopyLobeSpec(TreeVec3(1.42f, 2.94f, 0.16f), 0.92f, 0.68f, 0.86f, 402, cTop, cMid, cBot, scallopAmp = 0.13f, flattenBottom = 0.24f, fringeCount = 15, fringeScale = 0.80f),
            // Center-front asymmetric pad
            CanopyLobeSpec(TreeVec3(0.18f, 3.20f, 0.78f), 0.92f, 0.66f, 0.82f, 403, cTop, cMid, cBot, scallopAmp = 0.13f, flattenBottom = 0.22f, fringeCount = 14, fringeScale = 0.78f),
            // Upper-left sculpted sunlit crown pad
            CanopyLobeSpec(TreeVec3(-0.76f, 3.68f, 0.04f), 0.90f, 0.70f, 0.84f, 404, cTop, cMid, cBot, scallopAmp = 0.13f, flattenBottom = 0.20f, fringeCount = 14, fringeScale = 0.78f),
            // Highest right billowing sunlit pad (gives classic asymmetric silhouette!)
            CanopyLobeSpec(TreeVec3(0.86f, 3.84f, -0.04f), 0.98f, 0.78f, 0.90f, 405, cTop, cMid, cBot, scallopAmp = 0.13f, flattenBottom = 0.20f, fringeCount = 16, fringeScale = 0.82f),
            // Mid bridge & rear full-volume pads
            CanopyLobeSpec(TreeVec3(0.10f, 3.50f, -0.44f), 0.88f, 0.68f, 0.84f, 406, cTop, cMid, cBot, scallopAmp = 0.12f, fringeCount = 12, fringeScale = 0.74f),
            CanopyLobeSpec(TreeVec3(-0.18f, 3.12f, -1.06f), 0.96f, 0.68f, 0.84f, 407, cTop, cMid, cBot, scallopAmp = 0.13f, flattenBottom = 0.24f, fringeCount = 13, fringeScale = 0.76f),
            CanopyLobeSpec(TreeVec3(0.96f, 3.04f, -0.82f), 0.84f, 0.64f, 0.80f, 408, cTop, cMid, cBot, scallopAmp = 0.12f, flattenBottom = 0.22f, fringeCount = 12, fringeScale = 0.72f),
            CanopyLobeSpec(TreeVec3(-1.02f, 2.98f, -0.78f), 0.84f, 0.64f, 0.80f, 409, cTop, cMid, cBot, scallopAmp = 0.12f, flattenBottom = 0.22f, fringeCount = 12, fringeScale = 0.72f),
        )
        for (pad in pads) {
            TreeMeshGeometry.addPlushCanopyLobe(canopy, tuft, pad, treeCenter)
        }
    }

    // -------------------------------------------------------------------------
    // Turntable Pedestal Disc for Model Review Stage
    // -------------------------------------------------------------------------
    fun buildTurntableDiscGlb(radius: Float = 2.65f, textureSize: Int = 256): ByteBuffer {
        val mesh = TreeMeshAccumulator()
        val rings = 36
        val height = 0.20f

        val topCenter = mesh.addVertex(0f, 0f, 0f, 0f, 1f, 0f, 1f, 0f, 0f, 1f, 0.5f, 0.5f, 1f, 1f, 1f)
        for (i in 0..rings) {
            val u = i.toFloat() / rings.toFloat()
            val th = u * 2f * PI.toFloat()
            val cx = cos(th)
            val cz = sin(th)
            mesh.addVertex(
                cx * radius, 0f, cz * radius,
                0f, 1f, 0f, 1f, 0f, 0f, 1f,
                0.5f + cx * 0.48f, 0.5f + cz * 0.48f,
                0.96f, 0.96f, 0.94f,
            )
        }
        for (i in 1..rings) {
            mesh.addTri(topCenter, i + 1, i)
        }

        val rimStart = mesh.vertexCount
        for (i in 0..rings) {
            val u = i.toFloat() / rings.toFloat()
            val th = u * 2f * PI.toFloat()
            val cx = cos(th)
            val cz = sin(th)
            mesh.addVertex(cx * radius, 0f, cz * radius, cx, 0.25f, cz, -cz, 0f, cx, 1f, u * 3f, 0f, 0.88f, 0.84f, 0.78f)
            mesh.addVertex(cx * radius * 1.03f, -height, cz * radius * 1.03f, cx, -0.1f, cz, -cz, 0f, cx, 1f, u * 3f, 1f, 0.58f, 0.55f, 0.50f)
        }
        for (i in 0 until rings) {
            val a = rimStart + i * 2
            mesh.addQuad(a, a + 2, a + 3, a + 1)
        }
        mesh.finalizeBounds()

        val size = textureSize.coerceIn(64, 512)
        val albedo = ByteArray(size * size * 4)
        val normal = ByteArray(size * size * 4)
        val mr = ByteArray(size * size * 4)
        for (y in 0 until size) {
            val ny = (y.toFloat() / size.toFloat() - 0.5f) * 2f
            for (x in 0 until size) {
                val nx = (x.toFloat() / size.toFloat() - 0.5f) * 2f
                val dist = sqrt(nx * nx + ny * ny).coerceIn(0f, 1.4f)
                val n1 = hash2(x / 8, y / 8)
                val n2 = hash2(x / 3, y / 3)
                val grain = n1 * 0.6f + n2 * 0.4f
                // Warm painted sandy soil under the trunk blending softly to mossy grass edge
                val soilMix = (1f - (dist / 0.88f).coerceIn(0f, 1f)).pow(1.25f)
                val r = TreeMeshGeometry.lerp(96f, 152f, soilMix) + (grain - 0.5f) * 26f
                val g = TreeMeshGeometry.lerp(114f, 134f, soilMix) + (grain - 0.5f) * 22f
                val b = TreeMeshGeometry.lerp(72f, 98f, soilMix) + (grain - 0.5f) * 18f
                val p4 = (y * size + x) * 4
                albedo[p4] = r.toInt().coerceIn(0, 255).toByte()
                albedo[p4 + 1] = g.toInt().coerceIn(0, 255).toByte()
                albedo[p4 + 2] = b.toInt().coerceIn(0, 255).toByte()
                albedo[p4 + 3] = 255.toByte()
                normal[p4] = 128.toByte()
                normal[p4 + 1] = 128.toByte()
                normal[p4 + 2] = 255.toByte()
                normal[p4 + 3] = 255.toByte()
                mr[p4] = 0
                mr[p4 + 1] = 232.toByte()
                mr[p4 + 2] = 0
                mr[p4 + 3] = 255.toByte()
            }
        }

        return packSingleMaterialGlb(
            mesh = mesh,
            materialName = "TurntableGroundMat",
            albedoPng = encodeRgbaToPng(albedo, size),
            normalPng = encodeRgbaToPng(normal, size),
            mrPng = encodeRgbaToPng(mr, size),
        )
    }

    // -------------------------------------------------------------------------
    // GLB 2.0 Packing
    // -------------------------------------------------------------------------
    private fun packThreeMaterialGlb(
        barkMesh: TreeMeshAccumulator,
        canopyMesh: TreeMeshAccumulator,
        tuftMesh: TreeMeshAccumulator,
        textures: TreeTextureSet,
        barkNormalScale: Double,
        canopyNormalScale: Double,
    ): ByteBuffer {
        val m0 = meshToByteChunks(barkMesh)
        val m1 = meshToByteChunks(canopyMesh)
        val m2 = meshToByteChunks(tuftMesh)

        val chunks = ArrayList<Pair<ByteArray, Int?>>(25).apply {
            addAll(m0); addAll(m1); addAll(m2)
            add(Pair(textures.barkAlbedoPng, null))
            add(Pair(textures.barkNormalPng, null))
            add(Pair(textures.barkMrPng, null))
            add(Pair(textures.canopyAlbedoPng, null))
            add(Pair(textures.canopyNormalPng, null))
            add(Pair(textures.canopyMrPng, null))
            add(Pair(textures.leafTuftAlbedoPng, null))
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
            put("asset", JSONObject().put("version", "2.0").put("generator", "FGStudioHandPaintedTreeBuilder"))
            put("scene", 0)
            put("scenes", JSONArray().put(JSONObject().put("nodes", JSONArray().put(0))))
            put("nodes", JSONArray().put(JSONObject().put("mesh", 0)))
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
                    .put(JSONObject().put("bufferView", 21).put("mimeType", "image/png"))
                    .put(JSONObject().put("bufferView", 22).put("mimeType", "image/png"))
                    .put(JSONObject().put("bufferView", 23).put("mimeType", "image/png"))
                    .put(JSONObject().put("bufferView", 24).put("mimeType", "image/png")),
            )
            put(
                "textures",
                JSONArray()
                    .put(JSONObject().put("sampler", 0).put("source", 0))
                    .put(JSONObject().put("sampler", 0).put("source", 1))
                    .put(JSONObject().put("sampler", 0).put("source", 2))
                    .put(JSONObject().put("sampler", 0).put("source", 3))
                    .put(JSONObject().put("sampler", 0).put("source", 4))
                    .put(JSONObject().put("sampler", 0).put("source", 5))
                    .put(JSONObject().put("sampler", 1).put("source", 6)),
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
                            put("normalTexture", JSONObject().put("index", 1).put("scale", barkNormalScale))
                        },
                    )
                    .put(
                        JSONObject().apply {
                            put("name", "TreeCanopyMat")
                            put(
                                "pbrMetallicRoughness",
                                JSONObject()
                                    .put("baseColorTexture", JSONObject().put("index", 3))
                                    .put("metallicFactor", 0.0)
                                    .put("roughnessFactor", 1.0)
                                    .put("metallicRoughnessTexture", JSONObject().put("index", 5)),
                            )
                            put("normalTexture", JSONObject().put("index", 4).put("scale", canopyNormalScale))
                        },
                    )
                    .put(
                        JSONObject().apply {
                            put("name", "TreeLeafTuftMat")
                            put("alphaMode", "MASK")
                            put("alphaCutoff", 0.38)
                            put("doubleSided", true)
                            put(
                                "pbrMetallicRoughness",
                                JSONObject()
                                    .put("baseColorTexture", JSONObject().put("index", 6))
                                    .put("metallicFactor", 0.0)
                                    .put("roughnessFactor", 0.90),
                            )
                        },
                    ),
            )
            val primitives = JSONArray()
                .put(primitiveObj(0, 0))
                .put(primitiveObj(6, 1))
            if (tuftMesh.indices.isNotEmpty()) {
                primitives.put(primitiveObj(12, 2))
            }
            put("meshes", JSONArray().put(JSONObject().put("primitives", primitives)))
            put("buffers", JSONArray().put(JSONObject().put("byteLength", binPadded)))
            put("bufferViews", bvArray)
            put(
                "accessors",
                JSONArray().apply {
                    putMeshAccessors(this, barkMesh, 0)
                    putMeshAccessors(this, canopyMesh, 6)
                    putMeshAccessors(this, tuftMesh, 12)
                },
            )
        }

        return serializeGlb(json, chunks, offsets, binPadded)
    }

    private fun packSingleMaterialGlb(
        mesh: TreeMeshAccumulator,
        materialName: String,
        albedoPng: ByteArray,
        normalPng: ByteArray,
        mrPng: ByteArray,
    ): ByteBuffer {
        val mChunks = meshToByteChunks(mesh)
        val chunks = ArrayList<Pair<ByteArray, Int?>>(9).apply {
            addAll(mChunks)
            add(Pair(albedoPng, null))
            add(Pair(normalPng, null))
            add(Pair(mrPng, null))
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
        for (i in chunks.indices) bvArray.put(bv(0, offsets[i], chunks[i].first.size, chunks[i].second))

        val json = JSONObject().apply {
            put("asset", JSONObject().put("version", "2.0").put("generator", "FGStudioHandPaintedTreeBuilder"))
            put("scene", 0)
            put("scenes", JSONArray().put(JSONObject().put("nodes", JSONArray().put(0))))
            put("nodes", JSONArray().put(JSONObject().put("mesh", 0)))
            put("samplers", JSONArray().put(JSONObject().put("magFilter", 9729).put("minFilter", 9987).put("wrapS", 10497).put("wrapT", 10497)))
            put(
                "images",
                JSONArray()
                    .put(JSONObject().put("bufferView", 6).put("mimeType", "image/png"))
                    .put(JSONObject().put("bufferView", 7).put("mimeType", "image/png"))
                    .put(JSONObject().put("bufferView", 8).put("mimeType", "image/png")),
            )
            put(
                "textures",
                JSONArray()
                    .put(JSONObject().put("sampler", 0).put("source", 0))
                    .put(JSONObject().put("sampler", 0).put("source", 1))
                    .put(JSONObject().put("sampler", 0).put("source", 2)),
            )
            put(
                "materials",
                JSONArray().put(
                    JSONObject().apply {
                        put("name", materialName)
                        put(
                            "pbrMetallicRoughness",
                            JSONObject()
                                .put("baseColorTexture", JSONObject().put("index", 0))
                                .put("metallicFactor", 0.0)
                                .put("roughnessFactor", 1.0)
                                .put("metallicRoughnessTexture", JSONObject().put("index", 2)),
                        )
                        put("normalTexture", JSONObject().put("index", 1).put("scale", 0.8))
                    },
                ),
            )
            put("meshes", JSONArray().put(JSONObject().put("primitives", JSONArray().put(primitiveObj(0, 0)))))
            put("buffers", JSONArray().put(JSONObject().put("byteLength", binPadded)))
            put("bufferViews", bvArray)
            put("accessors", JSONArray().apply { putMeshAccessors(this, mesh, 0) })
        }

        return serializeGlb(json, chunks, offsets, binPadded)
    }

    private fun serializeGlb(
        json: JSONObject,
        chunks: List<Pair<ByteArray, Int?>>,
        offsets: IntArray,
        binPadded: Int,
    ): ByteBuffer {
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

    private fun encodeRgbaToPng(rgba: ByteArray, size: Int): ByteArray {
        val count = size * size
        val pixels = IntArray(count)
        for (i in 0 until count) {
            val p4 = i * 4
            val r = rgba[p4].toInt() and 0xFF
            val g = rgba[p4 + 1].toInt() and 0xFF
            val b = rgba[p4 + 2].toInt() and 0xFF
            val a = rgba[p4 + 3].toInt() and 0xFF
            pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        val bmp = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
        return try {
            ByteArrayOutputStream(size * size / 2).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.toByteArray()
            }
        } finally {
            bmp.recycle()
        }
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

    private fun hash2(ix: Int, iy: Int): Float {
        var n = ix * 374761393 + iy * 668265263
        n = (n xor (n ushr 13)) * 1274126177
        n = n xor (n ushr 16)
        return ((n and 0x7fffffff).toFloat() / 0x7fffffff.toFloat())
    }
}
