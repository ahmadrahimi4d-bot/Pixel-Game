package com.example.scene3d

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Hand-Painted Stylized Broadleaf Oak Tree (~4.82m tall) crafted to match the gouache
 * illustrated oak aesthetic of Normal_Tree_3D_Model_0a77c7fb.jpg:
 * - Sculpted oak trunk with deep vertical flutes, concave root-buttress skirt, and 2 physically
 *   recessed & collared 3D bark knots mapped 1:1 (zero UV bleed onto limbs/roots!)
 * - 6 thick winding roots + exactly welded secondary forked root toes hugging flat terrain (y = 0)
 * - Smooth organic V-fork crown boughs & secondary limbs supporting distinct cantilevered leaf clouds
 * - Multi-tiered asymmetric canopy of billowing olive-moss cushions wrapped in tangent-hugged
 *   scalloped gouache leaf-cluster shells with deep inter-cluster shadow crevices
 */
object ForestTreeGlbBuilder {

    const val TREE_HEIGHT_METERS = 4.82f

    private class MeshAccumulator {
        val positions = ArrayList<Float>(16384)
        val normals = ArrayList<Float>(16384)
        val tangents = ArrayList<Float>(21845)
        val uvs = ArrayList<Float>(10922)
        val colors = ArrayList<Float>(21845)
        val indices = ArrayList<Int>(32768)

        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY

        fun addVertex(
            x: Float,
            y: Float,
            z: Float,
            u: Float,
            v: Float,
            lr: Float,
            lg: Float,
            lb: Float,
            nx: Float = 0f,
            ny: Float = 1f,
            nz: Float = 0f,
            tx: Float = 1f,
            ty: Float = 0f,
            tz: Float = 0f,
        ): Int {
            val idx = positions.size / 3
            positions.add(x); positions.add(y); positions.add(z)
            normals.add(nx); normals.add(ny); normals.add(nz)
            tangents.add(tx); tangents.add(ty); tangents.add(tz); tangents.add(1f)
            uvs.add(u); uvs.add(v)
            colors.add(lr); colors.add(lg); colors.add(lb); colors.add(1f)

            if (x < minX) minX = x
            if (y < minY) minY = y
            if (z < minZ) minZ = z
            if (x > maxX) maxX = x
            if (y > maxY) maxY = y
            if (z > maxZ) maxZ = z
            return idx
        }

        fun addTriangle(a: Int, b: Int, c: Int) {
            indices.add(a); indices.add(b); indices.add(c)
        }

        fun recomputeSmoothNormalsAndTangents() {
            val vertCount = positions.size / 3
            val accumN = FloatArray(vertCount * 3)
            var t = 0
            while (t < indices.size) {
                val i0 = indices[t]
                val i1 = indices[t + 1]
                val i2 = indices[t + 2]
                t += 3

                val p0x = positions[i0 * 3]; val p0y = positions[i0 * 3 + 1]; val p0z = positions[i0 * 3 + 2]
                val p1x = positions[i1 * 3]; val p1y = positions[i1 * 3 + 1]; val p1z = positions[i1 * 3 + 2]
                val p2x = positions[i2 * 3]; val p2y = positions[i2 * 3 + 1]; val p2z = positions[i2 * 3 + 2]

                val e1x = p1x - p0x; val e1y = p1y - p0y; val e1z = p1z - p0z
                val e2x = p2x - p0x; val e2y = p2y - p0y; val e2z = p2z - p0z

                val nx = e1y * e2z - e1z * e2y
                val ny = e1z * e2x - e1x * e2z
                val nz = e1x * e2y - e1y * e2x

                accumN[i0 * 3] += nx; accumN[i0 * 3 + 1] += ny; accumN[i0 * 3 + 2] += nz
                accumN[i1 * 3] += nx; accumN[i1 * 3 + 1] += ny; accumN[i1 * 3 + 2] += nz
                accumN[i2 * 3] += nx; accumN[i2 * 3 + 1] += ny; accumN[i2 * 3 + 2] += nz
            }

            for (v in 0 until vertCount) {
                val p3 = v * 3
                var nx = accumN[p3]
                var ny = accumN[p3 + 1]
                var nz = accumN[p3 + 2]
                val nLen = sqrt(nx * nx + ny * ny + nz * nz)
                if (nLen > 1e-5f) {
                    nx /= nLen; ny /= nLen; nz /= nLen
                } else {
                    nx = 0f; ny = 1f; nz = 0f
                }
                normals[p3] = nx; normals[p3 + 1] = ny; normals[p3 + 2] = nz
                orthogonalizeTangent(v, nx, ny, nz)
            }
        }

        fun normalizePresetNormalsAndTangents() {
            val vertCount = positions.size / 3
            for (v in 0 until vertCount) {
                val p3 = v * 3
                var nx = normals[p3]
                var ny = normals[p3 + 1]
                var nz = normals[p3 + 2]
                val nLen = sqrt(nx * nx + ny * ny + nz * nz)
                if (nLen > 1e-5f) {
                    nx /= nLen; ny /= nLen; nz /= nLen
                } else {
                    nx = 0f; ny = 1f; nz = 0f
                }
                normals[p3] = nx; normals[p3 + 1] = ny; normals[p3 + 2] = nz
                orthogonalizeTangent(v, nx, ny, nz)
            }
        }

        private fun orthogonalizeTangent(v: Int, nx: Float, ny: Float, nz: Float) {
            val p4 = v * 4
            var tx = tangents[p4]
            var ty = tangents[p4 + 1]
            var tz = tangents[p4 + 2]
            val dot = tx * nx + ty * ny + tz * nz
            tx -= dot * nx; ty -= dot * ny; tz -= dot * nz
            val tLen = sqrt(tx * tx + ty * ty + tz * tz)
            if (tLen > 1e-5f) {
                tx /= tLen; ty /= tLen; tz /= tLen
            } else {
                val ax = if (abs(ny) < 0.9f) 0f else 1f
                val ay = if (abs(ny) < 0.9f) 1f else 0f
                tx = ay * nz
                ty = -ax * nz
                tz = ax * ny - ay * nx
                val fallbackLen = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(1e-5f)
                tx /= fallbackLen; ty /= fallbackLen; tz /= fallbackLen
            }
            tangents[p4] = tx; tangents[p4 + 1] = ty; tangents[p4 + 2] = tz; tangents[p4 + 3] = 1f
        }
    }

    private data class CubicLimbSpec(
        val p0x: Float, val p0y: Float, val p0z: Float,
        val p1x: Float, val p1y: Float, val p1z: Float,
        val p2x: Float, val p2y: Float, val p2z: Float,
        val p3x: Float, val p3y: Float, val p3z: Float,
        val rStart: Float,
        val rEnd: Float,
        val aoStart: Float,
        val aoEnd: Float,
        val closeTip: Boolean = false,
        val radPow: Float = 1.0f,
        val grooveDepth: Float = 0.0f,
        val twistRate: Float = 0.35f,
        val collarBoost: Float = 0.0f,
        val closeBase: Boolean = false,
        val tDelay: Float = 0.0f,
    ) {
        fun evalPoint(t: Float): FloatArray {
            val mt = 1.0f - t
            val x = mt * mt * mt * p0x + 3f * mt * mt * t * p1x + 3f * mt * t * t * p2x + t * t * t * p3x
            val y = mt * mt * mt * p0y + 3f * mt * mt * t * p1y + 3f * mt * t * t * p2y + t * t * t * p3y
            val z = mt * mt * mt * p0z + 3f * mt * mt * t * p1z + 3f * mt * t * t * p2z + t * t * t * p3z
            return floatArrayOf(x, y, z)
        }

        fun evalRadius(t: Float): Float {
            val boost = if (collarBoost > 0f && t < 0.48f) {
                sin((t / 0.48f) * PI.toFloat()) * collarBoost
            } else {
                0f
            }
            val taperT = if (tDelay > 0f) ((t - tDelay) / (1f - tDelay)).coerceIn(0f, 1f) else t
            return lerp(rStart, rEnd, taperT.pow(radPow)) + boost
        }
    }

    private data class FoliageCluster(
        val cx: Float,
        val cy: Float,
        val cz: Float,
        val rx: Float,
        val ry: Float,
        val rz: Float,
        val sunBias: Float,
        val droop: Float,
    )

    private data class SculptedKnot(
        val theta: Float,
        val hFrac: Float,
        val radiusAngular: Float,
        val radiusVertical: Float,
        val depth: Float,
        val rimHeight: Float,
    )

    // Left 68% of bark atlas = bespoke vertical-mapped trunk texture with 2 hero knots;
    // Right 32% of bark atlas = clean seamless wood strips for roots & branches (zero stray knots!)
    private const val BARK_TRUNK_U_MAX = 0.68f
    private const val BARK_LIMB_U_START = 0.70f
    private const val BARK_LIMB_U_SPAN = 0.28f

    private val sculptedKnots = listOf(
        SculptedKnot(theta = 0.94f, hFrac = 0.48f, radiusAngular = 0.34f, radiusVertical = 0.135f, depth = 0.048f, rimHeight = 0.028f),
        SculptedKnot(theta = 3.92f, hFrac = 0.42f, radiusAngular = 0.32f, radiusVertical = 0.125f, depth = 0.044f, rimHeight = 0.025f),
    )

    fun buildForestTreeGlb(textureSize: Int = 768): ByteBuffer {
        val texRes = textureSize.coerceAtLeast(512)
        val barkMesh = MeshAccumulator()
        val canopyCoreMesh = MeshAccumulator()
        val leafPlumesMesh = MeshAccumulator()

        buildSculptedOakTrunkAndRoots(barkMesh)
        buildGnarledForkCrownAndLimbs(barkMesh)

        // Asymmetric stepped oak tiers matching Normal_Tree_3D_Model_0a77c7fb.jpg:
        // Wider lower-mid overhanging wings + cantilevered foreground cushion + slightly offset twin crown lobes
        val clusters = listOf(
            // Tier 1: Wide asymmetric overhanging oak wings (tucked slightly lower so boughs enter cleanly into foliage)
            FoliageCluster(cx = -1.56f, cy = 2.38f, cz = 0.40f, rx = 0.90f, ry = 0.52f, rz = 0.86f, sunBias = 0.58f, droop = 0.18f),
            FoliageCluster(cx = 1.58f, cy = 2.52f, cz = 0.30f, rx = 0.88f, ry = 0.52f, rz = 0.84f, sunBias = 0.64f, droop = 0.16f),
            FoliageCluster(cx = 0.22f, cy = 2.62f, cz = 1.38f, rx = 0.88f, ry = 0.52f, rz = 0.84f, sunBias = 0.68f, droop = 0.16f),
            FoliageCluster(cx = -1.26f, cy = 2.60f, cz = -0.88f, rx = 0.86f, ry = 0.50f, rz = 0.84f, sunBias = 0.56f, droop = 0.16f),
            FoliageCluster(cx = 0.34f, cy = 2.52f, cz = -1.40f, rx = 0.90f, ry = 0.52f, rz = 0.86f, sunBias = 0.60f, droop = 0.16f),
            FoliageCluster(cx = 1.22f, cy = 2.74f, cz = -0.86f, rx = 0.82f, ry = 0.50f, rz = 0.80f, sunBias = 0.66f, droop = 0.14f),

            // Tier 2: Stepped mid-tier foliage billows (deep crevice separation between clouds)
            FoliageCluster(cx = 0.94f, cy = 3.20f, cz = 0.84f, rx = 0.86f, ry = 0.54f, rz = 0.84f, sunBias = 0.86f, droop = 0.08f),
            FoliageCluster(cx = -0.78f, cy = 3.08f, cz = 0.96f, rx = 0.86f, ry = 0.52f, rz = 0.84f, sunBias = 0.82f, droop = 0.08f),
            FoliageCluster(cx = -1.16f, cy = 3.30f, cz = -0.26f, rx = 0.84f, ry = 0.52f, rz = 0.82f, sunBias = 0.80f, droop = 0.08f),
            FoliageCluster(cx = -0.26f, cy = 3.28f, cz = -1.02f, rx = 0.86f, ry = 0.54f, rz = 0.84f, sunBias = 0.82f, droop = 0.08f),
            FoliageCluster(cx = 1.04f, cy = 3.36f, cz = -0.44f, rx = 0.82f, ry = 0.52f, rz = 0.80f, sunBias = 0.84f, droop = 0.08f),
            FoliageCluster(cx = 0.00f, cy = 2.86f, cz = 0.00f, rx = 0.94f, ry = 0.56f, rz = 0.92f, sunBias = 0.36f, droop = 0.04f),

            // Tier 3: Uneven sculpted crown crest (offset top peak + stepped shoulder clouds)
            FoliageCluster(cx = 0.60f, cy = 3.86f, cz = 0.38f, rx = 0.78f, ry = 0.50f, rz = 0.76f, sunBias = 0.94f, droop = 0.04f),
            FoliageCluster(cx = -0.66f, cy = 3.74f, cz = 0.14f, rx = 0.78f, ry = 0.48f, rz = 0.76f, sunBias = 0.90f, droop = 0.04f),
            FoliageCluster(cx = -0.06f, cy = 3.90f, cz = -0.62f, rx = 0.76f, ry = 0.48f, rz = 0.74f, sunBias = 0.92f, droop = 0.04f),
            FoliageCluster(cx = -0.10f, cy = 4.24f, cz = 0.08f, rx = 0.80f, ry = 0.50f, rz = 0.78f, sunBias = 1.00f, droop = 0.03f),
        )

        for ((idx, cluster) in clusters.withIndex()) {
            addSculptedCloudCore(canopyCoreMesh, cluster, clusters, idx)
            addTangentHuggedLeafPlumes(leafPlumesMesh, cluster, clusters, idx)
        }

        barkMesh.recomputeSmoothNormalsAndTangents()
        canopyCoreMesh.recomputeSmoothNormalsAndTangents()
        leafPlumesMesh.normalizePresetNormalsAndTangents()

        val barkTextures = paintHandPaintedBarkTextures(texRes)
        val canopyTextures = paintHandPaintedCanopyCoreTextures(texRes)
        val leafAtlasPng = encodeRgbaToPng(paintHandPaintedLeafBunchAtlasRgba(texRes), texRes)

        return packTreeGlb(
            barkMesh = barkMesh,
            canopyMesh = canopyCoreMesh,
            tuftMesh = leafPlumesMesh,
            barkAlbedoPng = encodeRgbaToPng(barkTextures.first, texRes),
            barkNormalPng = encodeRgbaToPng(barkTextures.second, texRes),
            barkMrPng = encodeRgbaToPng(barkTextures.third, texRes),
            canopyAlbedoPng = encodeRgbaToPng(canopyTextures.first, texRes),
            canopyNormalPng = encodeRgbaToPng(canopyTextures.second, texRes),
            canopyMrPng = encodeRgbaToPng(canopyTextures.third, texRes),
            leafTuftAlbedoPng = leafAtlasPng,
        )
    }

    /** Backwards-compatible alias. */
    fun buildPineTreeGlb(textureSize: Int = 768): ByteBuffer = buildForestTreeGlb(textureSize)

    /**
     * Grounded circular inspection turntable pad (top flat at y = 0.0).
     */
    fun buildTurntableDiscGlb(radius: Float = 2.65f, textureSize: Int = 256): ByteBuffer {
        val mesh = MeshAccumulator()
        val segments = 48
        val rings = listOf(
            Pair(0.0f, 0.0f),
            Pair(radius * 0.94f, 0.0f),
            Pair(radius, -0.05f),
            Pair(radius * 0.98f, -0.18f),
            Pair(0.0f, -0.18f),
        )

        val ringStartIndices = ArrayList<Int>(rings.size)
        for ((rIdx, pair) in rings.withIndex()) {
            val r = pair.first
            val y = pair.second
            ringStartIndices.add(mesh.positions.size / 3)

            val isRim = rIdx >= 2
            val srgbBase = if (isRim) floatArrayOf(0.18f, 0.20f, 0.24f) else floatArrayOf(0.76f, 0.80f, 0.72f)
            val lr = srgbToLinear(srgbBase[0])
            val lg = srgbToLinear(srgbBase[1])
            val lb = srgbToLinear(srgbBase[2])

            for (s in 0..segments) {
                val theta = (s.toFloat() / segments.toFloat()) * (2f * PI.toFloat())
                val cosT = cos(theta)
                val sinT = sin(theta)
                val x = r * cosT
                val z = r * sinT
                val u = (x / (radius * 2f) + 0.5f) * 2.2f
                val v = (z / (radius * 2f) + 0.5f) * 2.2f
                mesh.addVertex(x, y, z, u, v, lr, lg, lb, tx = -sinT, ty = 0f, tz = cosT)
            }
        }

        for (rIdx in 0 until rings.size - 1) {
            val rowA = ringStartIndices[rIdx]
            val rowB = ringStartIndices[rIdx + 1]
            for (s in 0 until segments) {
                val a = rowA + s
                val b = a + 1
                val c = rowB + s
                val d = c + 1
                mesh.addTriangle(a, b, c)
                mesh.addTriangle(b, d, c)
            }
        }
        mesh.recomputeSmoothNormalsAndTangents()

        val pbr = ForestTerrainGlbBuilder.generateTerrainPbrMaps(size = textureSize)
        return packSingleMaterialGlb(
            mesh = mesh,
            materialName = "TurntableTurfMat",
            albedoPng = encodeRgbaToPng(pbr.albedoRgba, textureSize),
            normalPng = encodeRgbaToPng(pbr.normalRgba, textureSize),
            mrPng = encodeRgbaToPng(pbr.metallicRoughnessRgba, textureSize),
        )
    }

    private fun buildSculptedOakTrunkAndRoots(mesh: MeshAccumulator) {
        val trunkRings = 44
        val trunkSegs = 48
        val trunkHeight = 0.90f
        val ringStarts = IntArray(trunkRings + 1)

        val rootAngles = floatArrayOf(0.16f, 1.12f, 2.20f, 3.08f, 4.18f, 5.26f)

        for (ri in 0..trunkRings) {
            val tFromTop = ri.toFloat() / trunkRings.toFloat()
            val hFrac = 1.0f - tFromTop
            val y = lerp(-0.025f, trunkHeight, hFrac)

            val swayX = sin(hFrac * 1.4f) * 0.005f
            val swayZ = cos(hFrac * 1.3f + 0.3f) * 0.004f

            // Smooth waist from 0.198m -> 0.174m at hFrac=0.72 (y=0.64m), then dome smoothly
            // down inside the 0.176m coaxial Y-bough union (clean bark margin above the knot!)
            val waistBase = lerp(0.198f, 0.174f, (hFrac / 0.72f).coerceIn(0f, 1f))
            val uDome = ((hFrac - 0.72f) / 0.28f).coerceIn(0f, 1f)
            val domeSmooth = uDome * uDome * (3f - 2f * uDome)
            val topRecede = -0.154f * domeSmooth
            val baseWeight = (1.0f - (hFrac / 0.34f).coerceIn(0f, 1f)).pow(2.1f)

            ringStarts[ri] = mesh.positions.size / 3
            for (si in 0..trunkSegs) {
                val uFrac = si.toFloat() / trunkSegs.toFloat()
                val theta = uFrac * 2f * PI.toFloat()
                val twistedTheta = theta + (1f - hFrac) * 0.20f
                val cosT = cos(theta)
                val sinT = sin(theta)

                var rootButtress = baseWeight * 0.014f
                if (baseWeight > 0.004f) {
                    for (rAng in rootAngles) {
                        val dAng = wrapAngle(theta - rAng)
                        val lobe = cos((dAng * 2.0f).coerceIn(-PI.toFloat(), PI.toFloat())) * 0.5f + 0.5f
                        rootButtress = max(rootButtress, (0.014f + lobe.pow(1.6f) * 0.044f) * baseWeight)
                    }
                }

                val fluteFade = (1f - ((hFrac - 0.56f) / 0.20f).coerceIn(0f, 1f))
                val barkFlute = (sin(twistedTheta * 7f) * 0.008f +
                    cos(twistedTheta * 13f + hFrac * 3.4f) * 0.004f +
                    cos(twistedTheta * 3f - 0.4f) * 0.005f) * fluteFade

                var knotDisp = 0f
                var knotAo = 1f
                var knotUDeflect = 0f
                for (k in sculptedKnots) {
                    val dTheta = wrapAngle(theta - k.theta)
                    val dH = hFrac - k.hFrac
                    val ellip = sqrt((dTheta / k.radiusAngular).pow(2) + (dH / k.radiusVertical).pow(2))
                    if (ellip < 1.55f) {
                        if (ellip < 0.65f) {
                            val hollow = cos((ellip / 0.65f) * PI.toFloat() * 0.5f).pow(1.35f)
                            knotDisp -= k.depth * hollow
                            knotAo *= lerp(0.58f, 0.90f, ellip / 0.65f)
                        } else {
                            val rimBell = sin(((ellip - 0.65f) / 0.90f) * PI.toFloat())
                            knotDisp += k.rimHeight * rimBell
                            knotAo *= (1.0f + 0.08f * rimBell)
                            val flowPush = rimBell * 0.013f
                            knotUDeflect += if (dTheta >= 0f) flowPush else -flowPush
                        }
                    }
                }

                val radius = (waistBase + topRecede + rootButtress + barkFlute + knotDisp).coerceAtLeast(0.020f)
                val vx = swayX + cosT * radius
                val vz = swayZ + sinT * radius

                val groundAo = 0.85f + 0.15f * (hFrac * 3.2f).coerceIn(0f, 1f)
                val grooveAo = 0.91f + 0.09f * (barkFlute / 0.015f).coerceIn(-1f, 1f)
                val shade = (groundAo * grooveAo * knotAo).coerceIn(0.46f, 1.06f)

                val uTex = uFrac * BARK_TRUNK_U_MAX + knotUDeflect
                val vTex = 1.0f - hFrac

                mesh.addVertex(
                    x = vx, y = y, z = vz,
                    u = uTex,
                    v = vTex,
                    lr = srgbToLinear((1.00f * shade).coerceIn(0.12f, 1.0f)),
                    lg = srgbToLinear((0.96f * shade).coerceIn(0.10f, 1.0f)),
                    lb = srgbToLinear((0.90f * shade).coerceIn(0.08f, 1.0f)),
                    tx = -sinT, ty = 0f, tz = cosT,
                )
            }
        }

        for (ri in 0 until trunkRings) {
            val rowA = ringStarts[ri]
            val rowB = ringStarts[ri + 1]
            for (si in 0 until trunkSegs) {
                val a = rowA + si
                val b = a + 1
                val c = rowB + si
                val d = c + 1
                mesh.addTriangle(a, b, c)
                mesh.addTriangle(b, d, c)
            }
        }

        val topRow = ringStarts[0]
        val topCenter = mesh.addVertex(
            sin(1.4f) * 0.005f, trunkHeight, cos(1.6f) * 0.004f,
            BARK_LIMB_U_START + BARK_LIMB_U_SPAN * 0.5f, 0.5f,
            srgbToLinear(0.96f), srgbToLinear(0.92f), srgbToLinear(0.86f),
        )
        for (si in 0 until trunkSegs) mesh.addTriangle(topCenter, topRow + si + 1, topRow + si)
        val botRow = ringStarts[trunkRings]
        val botCenter = mesh.addVertex(
            0f, -0.025f, cos(0.3f) * 0.004f,
            BARK_LIMB_U_START + BARK_LIMB_U_SPAN * 0.5f, 0.5f,
            srgbToLinear(0.84f), srgbToLinear(0.80f), srgbToLinear(0.74f),
        )
        for (si in 0 until trunkSegs) mesh.addTriangle(botRow + si, botRow + si + 1, botCenter)

        // 6 short, muscular oak roots sweeping smoothly out of the lower buttresses into y=0
        for ((idx, ang) in rootAngles.withIndex()) {
            val reach = 0.58f + (idx % 3) * 0.05f
            val sweepDir = if (idx % 2 == 0) 1f else -1f
            val midYaw = ang + sweepDir * 0.11f
            val endYaw = ang + sweepDir * 0.17f
            val cosA = cos(ang); val sinA = sin(ang)
            val cosM = cos(midYaw); val sinM = sin(midYaw)
            val cosE = cos(endYaw); val sinE = sin(endYaw)

            val rootSpec = CubicLimbSpec(
                p0x = cosA * 0.070f, p0y = 0.30f, p0z = sinA * 0.070f,
                p1x = cosA * 0.21f, p1y = 0.17f, p1z = sinA * 0.21f,
                p2x = cosM * (reach * 0.72f), p2y = 0.068f, p2z = sinM * (reach * 0.72f),
                p3x = cosE * reach, p3y = -0.032f, p3z = sinE * reach,
                rStart = 0.136f,
                rEnd = 0.016f,
                aoStart = 0.94f,
                aoEnd = 0.84f,
                closeTip = true,
                radPow = 0.78f,
                grooveDepth = 0.0f,
                twistRate = 0.18f,
            )
            buildSculptedBezierLimb(mesh, rootSpec, steps = 16, segs = 16, uvVScale = 1.0f)

            if (idx % 2 == 0) {
                val pStart = rootSpec.evalPoint(0.45f)
                val rParent = rootSpec.evalRadius(0.45f)
                val toeAng = midYaw + (if (idx % 4 == 0) 0.44f else -0.42f)
                val cosT = cos(toeAng); val sinT = sin(toeAng)
                buildSculptedBezierLimb(
                    mesh = mesh,
                    spec = CubicLimbSpec(
                        p0x = pStart[0], p0y = pStart[1], p0z = pStart[2],
                        p1x = pStart[0] + cosT * 0.08f, p1y = pStart[1] * 0.85f, p1z = pStart[2] + sinT * 0.08f,
                        p2x = pStart[0] + cosT * 0.17f, p2y = 0.042f, p2z = pStart[2] + sinT * 0.17f,
                        p3x = pStart[0] + cosT * 0.25f, p3y = -0.028f, p3z = pStart[2] + sinT * 0.25f,
                        rStart = rParent * 0.56f,
                        rEnd = 0.014f,
                        aoStart = 0.88f,
                        aoEnd = 0.80f,
                        closeTip = true,
                        radPow = 0.80f,
                        grooveDepth = 0.0f,
                    ),
                    steps = 12,
                    segs = 12,
                    uvVScale = 0.7f,
                )
            }
        }
    }

    private fun buildGnarledForkCrownAndLimbs(mesh: MeshAccumulator) {
        // Coaxial vertical Y-stem (tDelay=0.10 holds r=0.176m straight past y=0.82m so 100% of
        // trunk dome [0.64..0.90m] stays completely buried inside the smooth Y-fork!)
        val swayAtForkX = sin(0.75f * 1.4f) * 0.005f
        val swayAtForkZ = cos(0.75f * 1.3f + 0.3f) * 0.004f

        val leftMain = CubicLimbSpec(
            p0x = swayAtForkX - 0.006f, p0y = 0.60f, p0z = swayAtForkZ + 0.002f,
            p1x = swayAtForkX - 0.016f, p1y = 1.08f, p1z = swayAtForkZ + 0.005f,
            p2x = -0.36f, p2y = 1.66f, p2z = 0.12f,
            p3x = -1.28f, p3y = 2.50f, p3z = 0.26f,
            rStart = 0.176f, rEnd = 0.056f,
            aoStart = 0.98f, aoEnd = 0.68f,
            closeTip = true, radPow = 0.84f, grooveDepth = 0.003f, twistRate = 0.18f, tDelay = 0.10f,
        )
        val rightMain = CubicLimbSpec(
            p0x = swayAtForkX + 0.006f, p0y = 0.60f, p0z = swayAtForkZ + 0.002f,
            p1x = swayAtForkX + 0.016f, p1y = 1.08f, p1z = swayAtForkZ + 0.005f,
            p2x = 0.38f, p2y = 1.70f, p2z = 0.10f,
            p3x = 1.34f, p3y = 2.56f, p3z = 0.22f,
            rStart = 0.176f, rEnd = 0.056f,
            aoStart = 0.98f, aoEnd = 0.68f,
            closeTip = true, radPow = 0.84f, grooveDepth = 0.003f, twistRate = 0.18f, tDelay = 0.10f,
        )
        val rearMain = CubicLimbSpec(
            p0x = swayAtForkX, p0y = 0.64f, p0z = swayAtForkZ - 0.008f,
            p1x = swayAtForkX + 0.008f, p1y = 1.14f, p1z = swayAtForkZ - 0.028f,
            p2x = 0.08f, p2y = 1.82f, p2z = -0.56f,
            p3x = 0.18f, p3y = 2.58f, p3z = -1.24f,
            rStart = 0.168f, rEnd = 0.054f,
            aoStart = 0.96f, aoEnd = 0.68f,
            closeTip = true, radPow = 0.84f, grooveDepth = 0.003f, twistRate = 0.18f, tDelay = 0.09f,
        )

        val mainBoughs = listOf(leftMain, rightMain, rearMain)
        for (bough in mainBoughs) {
            buildSculptedBezierLimb(mesh, bough, steps = 22, segs = 16, uvVScale = 1.6f)
        }

        // Secondary limbs use p1 = parent tangent (ptAhead) and penetrate cleanly inside foliage clusters
        data class BranchAttach(val parent: CubicLimbSpec, val t: Float, val dx: Float, val dy: Float, val dz: Float)
        val subBranches = listOf(
            BranchAttach(rightMain, 0.48f, 0.42f, 1.02f, 0.80f),
            BranchAttach(rightMain, 0.60f, 0.52f, 0.92f, -0.62f),
            BranchAttach(leftMain, 0.50f, -0.46f, 1.00f, -0.72f),
            BranchAttach(leftMain, 0.62f, -0.34f, 0.94f, 0.70f),
            BranchAttach(rearMain, 0.52f, -0.74f, 0.94f, -0.26f),
            BranchAttach(rearMain, 0.60f, 0.66f, 0.92f, -0.22f),
        )
        for (sub in subBranches) {
            val pt0 = sub.parent.evalPoint((sub.t - 0.06f).coerceAtLeast(0.20f))
            val ptRef = sub.parent.evalPoint(sub.t)
            val ptAhead = sub.parent.evalPoint((sub.t + 0.10f).coerceAtMost(0.95f))
            val rad = sub.parent.evalRadius(sub.t)
            val endX = ptRef[0] + sub.dx
            val endY = ptRef[1] + sub.dy
            val endZ = ptRef[2] + sub.dz
            buildSculptedBezierLimb(
                mesh = mesh,
                spec = CubicLimbSpec(
                    p0x = pt0[0], p0y = pt0[1], p0z = pt0[2],
                    p1x = ptAhead[0], p1y = ptAhead[1], p1z = ptAhead[2],
                    p2x = ptRef[0] + sub.dx * 0.56f, p2y = ptRef[1] + sub.dy * 0.70f, p2z = ptRef[2] + sub.dz * 0.56f,
                    p3x = endX, p3y = endY, p3z = endZ,
                    rStart = rad * 0.52f,
                    rEnd = 0.022f,
                    aoStart = 0.88f,
                    aoEnd = 0.64f,
                    closeTip = true,
                    radPow = 0.85f,
                    grooveDepth = 0.002f,
                ),
                steps = 14,
                segs = 12,
                uvVScale = 1.15f,
            )
        }
    }

    private fun buildSculptedBezierLimb(
        mesh: MeshAccumulator,
        spec: CubicLimbSpec,
        steps: Int,
        segs: Int,
        uvVScale: Float,
    ) {
        val ringStarts = IntArray(steps + 1)
        var tipX = spec.p3x; var tipY = spec.p3y; var tipZ = spec.p3z

        // Initialize Parallel Transport (Bishop) frame at base (t=0) and walk monotonically to tip (t=1)
        // so cross-sections NEVER flip 90/180 deg when a branch curves across vertical!
        var prevRx = 0f; var prevRy = 0f; var prevRz = 0f
        var frameInitialized = false

        for (stepIdx in 0..steps) {
            val t = stepIdx.toFloat() / steps.toFloat()
            val i = steps - stepIdx // ringStarts[0] = tip (t=1), ringStarts[steps] = base (t=0)
            val mt = 1.0f - t

            val cx = mt * mt * mt * spec.p0x + 3f * mt * mt * t * spec.p1x + 3f * mt * t * t * spec.p2x + t * t * t * spec.p3x
            val cy = mt * mt * mt * spec.p0y + 3f * mt * mt * t * spec.p1y + 3f * mt * t * t * spec.p2y + t * t * t * spec.p3y
            val cz = mt * mt * mt * spec.p0z + 3f * mt * mt * t * spec.p1z + 3f * mt * t * t * spec.p2z + t * t * t * spec.p3z

            if (i == 0) {
                tipX = cx; tipY = cy; tipZ = cz
            }

            var tx = 3f * mt * mt * (spec.p1x - spec.p0x) + 6f * mt * t * (spec.p2x - spec.p1x) + 3f * t * t * (spec.p3x - spec.p2x)
            var ty = 3f * mt * mt * (spec.p1y - spec.p0y) + 6f * mt * t * (spec.p2y - spec.p1y) + 3f * t * t * (spec.p3y - spec.p2y)
            var tz = 3f * mt * mt * (spec.p1z - spec.p0z) + 6f * mt * t * (spec.p2z - spec.p1z) + 3f * t * t * (spec.p3z - spec.p2z)
            val tLen = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(1e-4f)
            tx /= tLen; ty /= tLen; tz /= tLen

            var rx: Float; var ry: Float; var rz: Float
            if (!frameInitialized) {
                val ux: Float; val uy: Float; val uz: Float
                if (abs(ty) > 0.90f) {
                    ux = 0f; uy = 0f; uz = 1f
                } else {
                    ux = 0f; uy = 1f; uz = 0f
                }
                rx = ty * uz - tz * uy
                ry = tz * ux - tx * uz
                rz = tx * uy - ty * ux
                frameInitialized = true
            } else {
                val dot = prevRx * tx + prevRy * ty + prevRz * tz
                rx = prevRx - dot * tx
                ry = prevRy - dot * ty
                rz = prevRz - dot * tz
            }
            val rLen = sqrt(rx * rx + ry * ry + rz * rz).coerceAtLeast(1e-4f)
            rx /= rLen; ry /= rLen; rz /= rLen
            prevRx = rx; prevRy = ry; prevRz = rz

            val bx = ry * tz - rz * ty
            val by = rz * tx - rx * tz
            val bz = rx * ty - ry * tx

            val baseRad = spec.evalRadius(t)
            val ao = lerp(spec.aoStart, spec.aoEnd, t)

            ringStarts[i] = mesh.positions.size / 3
            for (s in 0..segs) {
                val uFrac = s.toFloat() / segs.toFloat()
                val theta = uFrac * 2f * PI.toFloat()
                val cT = cos(theta); val sT = sin(theta)

                val smoothGrooveWeight = min(1f, t * 4.5f) * (1f - t).coerceIn(0f, 1f)
                val barkRib = sin(theta * 5f + t * spec.twistRate * 6f) * spec.grooveDepth * smoothGrooveWeight
                val rad = (baseRad + barkRib).coerceAtLeast(0.005f)

                val vx = cx + (rx * cT + bx * sT) * rad
                val vy = cy + (ry * cT + by * sT) * rad
                val vz = cz + (rz * cT + bz * sT) * rad

                mesh.addVertex(
                    x = vx, y = vy, z = vz,
                    u = BARK_LIMB_U_START + uFrac * BARK_LIMB_U_SPAN,
                    v = t * uvVScale,
                    lr = srgbToLinear((0.99f * ao).coerceIn(0.12f, 1.0f)),
                    lg = srgbToLinear((0.95f * ao).coerceIn(0.10f, 1.0f)),
                    lb = srgbToLinear((0.89f * ao).coerceIn(0.08f, 1.0f)),
                    tx = tx, ty = ty, tz = tz,
                )
            }
        }

        for (i in 0 until steps) {
            val rowA = ringStarts[i]
            val rowB = ringStarts[i + 1]
            for (s in 0 until segs) {
                val a = rowA + siSafe(s)
                val b = a + 1
                val c = rowB + s
                val d = c + 1
                mesh.addTriangle(a, b, c)
                mesh.addTriangle(b, d, c)
            }
        }

        if (spec.closeBase) {
            val baseRing = ringStarts[steps]
            val baseAo = spec.aoStart
            val baseVert = mesh.addVertex(
                x = spec.p0x, y = spec.p0y.coerceAtLeast(-0.006f), z = spec.p0z,
                u = BARK_LIMB_U_START + BARK_LIMB_U_SPAN * 0.5f, v = 0f,
                lr = srgbToLinear((0.99f * baseAo).coerceIn(0.12f, 1.0f)),
                lg = srgbToLinear((0.95f * baseAo).coerceIn(0.10f, 1.0f)),
                lb = srgbToLinear((0.89f * baseAo).coerceIn(0.08f, 1.0f)),
            )
            for (s in 0 until segs) {
                mesh.addTriangle(baseRing + s, baseRing + s + 1, baseVert)
            }
        }

        if (spec.closeTip) {
            val tipRing = ringStarts[0]
            val tipAo = spec.aoEnd
            val tipVert = mesh.addVertex(
                x = tipX, y = tipY.coerceAtLeast(-0.015f), z = tipZ,
                u = BARK_LIMB_U_START + BARK_LIMB_U_SPAN * 0.5f, v = uvVScale,
                lr = srgbToLinear((0.99f * tipAo).coerceIn(0.12f, 1.0f)),
                lg = srgbToLinear((0.95f * tipAo).coerceIn(0.10f, 1.0f)),
                lb = srgbToLinear((0.89f * tipAo).coerceIn(0.08f, 1.0f)),
            )
            for (s in 0 until segs) {
                mesh.addTriangle(tipVert, tipRing + s + 1, tipRing + s)
            }
        }
    }

    private fun siSafe(s: Int): Int = s

    /**
     * Recessed inner shaded canopy volume (coreInset = 0.80) so outer layered leaf-spray cards
     * build 100% of the ruffled leafy perimeter without smooth core spheres peeking through!
     */
    private fun addSculptedCloudCore(
        mesh: MeshAccumulator,
        cluster: FoliageCluster,
        allClusters: List<FoliageCluster>,
        clusterIdx: Int,
    ) {
        val subdiv = 8
        val faces = arrayOf(
            arrayOf(floatArrayOf(1f, 0f, 0f), floatArrayOf(0f, 0f, -1f), floatArrayOf(0f, 1f, 0f)),
            arrayOf(floatArrayOf(-1f, 0f, 0f), floatArrayOf(0f, 0f, 1f), floatArrayOf(0f, 1f, 0f)),
            arrayOf(floatArrayOf(0f, 1f, 0f), floatArrayOf(1f, 0f, 0f), floatArrayOf(0f, 0f, -1f)),
            arrayOf(floatArrayOf(0f, -1f, 0f), floatArrayOf(1f, 0f, 0f), floatArrayOf(0f, 0f, 1f)),
            arrayOf(floatArrayOf(0f, 0f, 1f), floatArrayOf(1f, 0f, 0f), floatArrayOf(0f, 1f, 0f)),
            arrayOf(floatArrayOf(0f, 0f, -1f), floatArrayOf(-1f, 0f, 0f), floatArrayOf(0f, 1f, 0f)),
        )

        val seedOffset = clusterIdx * 17
        for (face in faces) {
            val fn = face[0]; val fu = face[1]; val fv = face[2]
            val grid = Array(subdiv + 1) { IntArray(subdiv + 1) }

            for (iy in 0..subdiv) {
                val vyNorm = (iy.toFloat() / subdiv.toFloat()) * 2f - 1f
                for (ix in 0..subdiv) {
                    val uxNorm = (ix.toFloat() / subdiv.toFloat()) * 2f - 1f

                    val cx = fn[0] + fu[0] * uxNorm + fv[0] * vyNorm
                    val cy = fn[1] + fu[1] * uxNorm + fv[1] * vyNorm
                    val cz = fn[2] + fu[2] * uxNorm + fv[2] * vyNorm
                    val len = sqrt(cx * cx + cy * cy + cz * cz).coerceAtLeast(1e-5f)
                    val nx = cx / len
                    val ny = cy / len
                    val nz = cz / len

                    val lump = 1.0f +
                        0.12f * sin(nx * 4.2f + seedOffset * 0.6f) * cos(nz * 3.9f) +
                        0.08f * cos(ny * 4.6f - nx * 2.8f + seedOffset * 0.4f)

                    val yScale = if (ny < 0f) 0.68f else 1.0f
                    val coreInset = 0.80f
                    val px = cluster.cx + nx * cluster.rx * coreInset * lump
                    val py = cluster.cy + ny * cluster.ry * coreInset * yScale * lump
                    val pz = cluster.cz + nz * cluster.rz * coreInset * lump

                    val creviceAo = computeClusterCreviceAo(px, py, pz, clusterIdx, allClusters)
                    val upLight = ((ny * 0.5f + 0.5f) * 0.60f + cluster.sunBias * 0.40f).coerceIn(0f, 1f)
                    val shade = (lerp(0.52f, 0.90f, upLight) * creviceAo).coerceIn(0.36f, 0.92f)

                    val lr = srgbToLinear((lerp(0.82f, 0.98f, upLight) * shade).coerceIn(0.16f, 1.0f))
                    val lg = srgbToLinear((lerp(0.90f, 0.98f, upLight) * shade).coerceIn(0.20f, 1.0f))
                    val lb = srgbToLinear((lerp(0.74f, 0.86f, upLight) * shade).coerceIn(0.12f, 1.0f))

                    val texU = (uxNorm * 0.5f + 0.5f) * 1.15f + seedOffset * 0.13f
                    val texV = (vyNorm * 0.5f + 0.5f) * 1.15f + seedOffset * 0.19f

                    grid[iy][ix] = mesh.addVertex(
                        x = px, y = py, z = pz,
                        u = texU,
                        v = texV,
                        lr = lr, lg = lg, lb = lb,
                        tx = fu[0], ty = fu[1], tz = fu[2],
                    )
                }
            }

            for (iy in 0 until subdiv) {
                for (ix in 0 until subdiv) {
                    val a = grid[iy][ix]
                    val b = grid[iy][ix + 1]
                    val c = grid[iy + 1][ix]
                    val d = grid[iy + 1][ix + 1]
                    mesh.addTriangle(a, b, c)
                    mesh.addTriangle(b, d, c)
                }
            }
        }
    }

    /**
     * Wraps every foliage cushion with 26 fuller overlapping curved leaf-spray shells
     * (halfSize = 0.42..0.52m) sitting across [0.88..0.99] radius so neighboring sprays blend into
     * cohesive sculpted oak foliage boughs rather than isolated mini-pompoms!
     */
    private fun addTangentHuggedLeafPlumes(
        mesh: MeshAccumulator,
        cluster: FoliageCluster,
        allClusters: List<FoliageCluster>,
        clusterIdx: Int,
    ) {
        val count = 26
        val seedOffset = clusterIdx * 31
        for (i in 0 until count) {
            val golden = (i + 0.5f) / count.toFloat()
            val ny = lerp(-0.46f, 0.96f, golden)
            val rPlane = sqrt((1f - ny * ny).coerceAtLeast(0.02f))
            val theta = (i * 2.39996f) + seedOffset * 0.61f
            val nx = rPlane * cos(theta)
            val nz = rPlane * sin(theta)

            val radialPush = lerp(0.88f, 0.98f, hash2(i * 5 + seedOffset, 19))
            val ax = cluster.cx + nx * cluster.rx * radialPush
            val ay = cluster.cy + ny * cluster.ry * (if (ny < 0f) 0.70f else 1.0f) * radialPush
            val az = cluster.cz + nz * cluster.rz * radialPush

            val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-4f)
            val snx = nx / nLen
            val sny = ny / nLen
            val snz = nz / nLen

            val tx = -sin(theta)
            val ty = 0f
            val tz = cos(theta)
            var bx = sny * tz - snz * ty
            var by = snz * tx - snx * tz
            var bz = snx * ty - sny * tx
            val bLen = sqrt(bx * bx + by * by + bz * bz).coerceAtLeast(1e-4f)
            bx /= bLen; by /= bLen; bz /= bLen

            val roll = (hash2(i * 7 + seedOffset, 23) - 0.5f) * 0.90f
            val cr = cos(roll); val sr = sin(roll)
            val rX = tx * cr + bx * sr; val rY = ty * cr + by * sr; val rZ = tz * cr + bz * sr
            val uX = -tx * sr + bx * cr; val uY = -ty * sr + by * cr; val uZ = -tz * sr + bz * cr

            val halfSize = 0.43f + (i % 3) * 0.048f
            val cupDepth = 0.16f

            val creviceAo = computeClusterCreviceAo(ax, ay, az, clusterIdx, allClusters)
            val upLight = ((sny * 0.5f + 0.5f) * 0.64f + cluster.sunBias * 0.36f).coerceIn(0f, 1f)
            val shade = (lerp(0.62f, 1.04f, upLight) * creviceAo).coerceIn(0.42f, 1.04f)

            val colR = srgbToLinear((lerp(0.84f, 1.00f, upLight) * shade).coerceIn(0.20f, 1.0f))
            val colG = srgbToLinear((lerp(0.92f, 1.00f, upLight) * shade).coerceIn(0.24f, 1.0f))
            val colB = srgbToLinear((lerp(0.76f, 0.88f, upLight) * shade).coerceIn(0.14f, 1.0f))

            val trNx = snx * 0.82f + (ax * 0.12f)
            val trNy = sny * 0.82f + 0.45f
            val trNz = snz * 0.82f + (az * 0.12f)

            val quad = (i + seedOffset) and 3
            val qx = (quad and 1) * 0.5f
            val qy = ((quad ushr 1) and 1) * 0.5f
            val pad = 0.015f

            val gridIdx = IntArray(9)
            for (gy in 0..2) {
                val fy = (gy - 1).toFloat()
                val vNorm = gy * 0.5f
                val uvV = qy + lerp(pad, 0.5f - pad, 1f - vNorm)
                for (gx in 0..2) {
                    val fx = (gx - 1).toFloat()
                    val uNorm = gx * 0.5f
                    val uvU = qx + lerp(pad, 0.5f - pad, uNorm)

                    val edgeSq = fx * fx + fy * fy
                    val lift = -edgeSq * cupDepth * 0.56f + 0.06f
                    val extraDroop = if (ny < 0.0f && fy < 0f) cluster.droop * (-fy) * 0.36f else 0f

                    val vx = ax + (rX * fx + uX * fy) * halfSize + snx * lift
                    val vy = ay + (rY * fx + uY * fy) * halfSize + sny * lift - extraDroop
                    val vz = az + (rZ * fx + uZ * fy) * halfSize + snz * lift

                    gridIdx[gy * 3 + gx] = mesh.addVertex(
                        x = vx, y = vy, z = vz,
                        u = uvU, v = uvV,
                        lr = colR, lg = colG, lb = colB,
                        nx = trNx, ny = trNy, nz = trNz,
                        tx = rX, ty = rY, tz = rZ,
                    )
                }
            }
            for (gy in 0 until 2) {
                for (gx in 0 until 2) {
                    val a = gridIdx[gy * 3 + gx]
                    val b = gridIdx[gy * 3 + gx + 1]
                    val c = gridIdx[(gy + 1) * 3 + gx]
                    val d = gridIdx[(gy + 1) * 3 + gx + 1]
                    mesh.addTriangle(a, b, c)
                    mesh.addTriangle(b, d, c)
                }
            }
        }
    }

    private fun computeClusterCreviceAo(
        px: Float,
        py: Float,
        pz: Float,
        selfIdx: Int,
        clusters: List<FoliageCluster>,
    ): Float {
        var ao = 1.0f
        for ((j, other) in clusters.withIndex()) {
            if (j == selfIdx) continue
            val dx = (px - other.cx) / other.rx
            val dy = (py - other.cy) / other.ry
            val dz = (pz - other.cz) / other.rz
            val d = sqrt(dx * dx + dy * dy + dz * dz)
            if (d < 1.18f) {
                val depth = (1f - d / 1.18f).coerceIn(0f, 1f)
                ao = min(ao, lerp(1.0f, 0.56f, depth))
            }
        }
        return ao
    }

    /**
     * Paints a bespoke split-zone oak bark texture:
     * - Left 68% [0 .. 0.68]: Trunk bark with 2 bold, swirling concentric oak knots aligned 1:1 with 3D hollows
     * - Right 32% [0.68 .. 1.0]: Clean seamless wood ridges for roots & upper boughs
     */
    private fun paintHandPaintedBarkTextures(size: Int): Triple<ByteArray, ByteArray, ByteArray> {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val s = size.toFloat()

        canvas.drawColor(Color.rgb(104, 60, 32))

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }

        val twoPi = 2f * PI.toFloat()
        val knotImageCoords = sculptedKnots.map { k ->
            floatArrayOf(
                (k.theta / twoPi) * BARK_TRUNK_U_MAX,
                1.0f - k.hFrac,
                (k.radiusAngular / twoPi) * BARK_TRUNK_U_MAX * 1.12f,
                k.radiusVertical * 0.92f,
            )
        }

        fun deflectTrunkX(px: Float, py: Float): Float {
            val nx = px / s
            if (nx > BARK_TRUNK_U_MAX) return px
            val ny = ((py / s) % 1f + 1f) % 1f
            var offX = 0f
            for (k in knotImageCoords) {
                var dx = nx - k[0]
                if (dx > BARK_TRUNK_U_MAX * 0.5f) dx -= BARK_TRUNK_U_MAX
                if (dx < -BARK_TRUNK_U_MAX * 0.5f) dx += BARK_TRUNK_U_MAX
                val dy = ny - k[1]
                val dist = sqrt((dx / k[2]).pow(2) + (dy / k[3]).pow(2))
                if (dist in 0.45f..2.2f) {
                    val push = (1f - (dist - 0.45f) / 1.75f).coerceIn(0f, 1f) * k[2] * 0.92f * s
                    offX += if (dx >= 0f) push else -push
                }
            }
            return px + offX
        }

        val trunkW = BARK_TRUNK_U_MAX * s
        for (i in 0 until 250) {
            val h0 = hash2(i * 7 + 3, 19)
            val h1 = hash2(i * 11 + 5, 37)
            val h2 = hash2(i * 13 + 7, 53)
            val h3 = hash2(i * 17 + 9, 71)

            val cx = h0 * trunkW
            val yStart = h1 * s
            val len = lerp(0.18f, 0.56f, h2) * s
            val halfW = lerp(0.0045f, 0.014f, h2) * s
            val wobble = (h3 - 0.5f) * 0.036f * s

            val y1 = yStart + len * 0.33f
            val y2 = yStart + len * 0.66f
            val y3 = yStart + len
            val x0 = deflectTrunkX(cx, yStart)
            val x1 = deflectTrunkX(cx + wobble, y1)
            val x2 = deflectTrunkX(cx - wobble, y2)
            val x3 = deflectTrunkX(cx + wobble * 0.35f, y3)

            fillPaint.color = when (i % 7) {
                0, 3 -> Color.argb(170, 56, 28, 14)
                1, 4 -> Color.argb(135, 152, 100, 58)
                else -> Color.argb(145, 124, 76, 40)
            }

            val ribbon = Path().apply {
                moveTo(x0, yStart)
                cubicTo(x1 - halfW, y1, x2 - halfW * 0.9f, y2, x3, y3)
                cubicTo(x2 + halfW * 0.9f, y2, x1 + halfW, y1, x0, yStart)
                close()
            }

            canvas.save()
            canvas.clipRect(0f, 0f, trunkW, s)
            for (ox in -1..1) {
                for (oy in -1..1) {
                    canvas.save()
                    canvas.translate(ox * trunkW, oy * s)
                    canvas.drawPath(ribbon, fillPaint)
                    canvas.restore()
                }
            }
            canvas.restore()
        }

        // Bold swirling oak knots + concentric collar rings aligned directly over 3D hollows
        canvas.save()
        canvas.clipRect(0f, 0f, trunkW, s)
        for (k in knotImageCoords) {
            val kx = k[0] * s; val ky = k[1] * s
            val rx = k[2] * s; val ry = k[3] * s

            val knotPath = Path().apply {
                moveTo(kx, ky - ry)
                cubicTo(kx + rx * 1.18f, ky - ry * 0.44f, kx + rx * 1.06f, ky + ry * 0.54f, kx, ky + ry)
                cubicTo(kx - rx * 1.06f, ky + ry * 0.54f, kx - rx * 1.18f, ky - ry * 0.44f, kx, ky - ry)
                close()
            }
            fillPaint.shader = LinearGradient(
                kx - rx, ky, kx + rx, ky,
                intArrayOf(Color.rgb(72, 38, 18), Color.rgb(124, 74, 38), Color.rgb(176, 120, 70)),
                floatArrayOf(0.0f, 0.48f, 1.0f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawPath(knotPath, fillPaint)

            // Inner ring collar
            fillPaint.shader = null
            fillPaint.color = Color.argb(175, 92, 52, 26)
            canvas.save()
            canvas.translate(kx, ky)
            canvas.scale(0.76f, 0.80f)
            canvas.translate(-kx, -ky)
            canvas.drawPath(knotPath, fillPaint)
            canvas.restore()

            // Deep dark wood eye
            fillPaint.color = Color.argb(236, 44, 20, 10)
            canvas.save()
            canvas.translate(kx, ky)
            canvas.scale(0.46f, 0.56f)
            canvas.translate(-kx, -ky)
            canvas.drawPath(knotPath, fillPaint)
            canvas.restore()

            strokePaint.strokeWidth = 0.006f * s
            strokePaint.color = Color.argb(195, 198, 140, 84)
            canvas.drawArc(
                kx - rx * 1.14f, ky - ry * 1.06f,
                kx + rx * 1.14f, ky + ry * 1.06f,
                -70f, 150f, false, strokePaint,
            )
            strokePaint.strokeWidth = 0.0038f * s
            strokePaint.color = Color.argb(145, 70, 36, 18)
            canvas.drawArc(
                kx - rx * 0.90f, ky - ry * 0.88f,
                kx + rx * 0.90f, ky + ry * 0.88f,
                105f, 150f, false, strokePaint,
            )
        }
        canvas.restore()

        val limbStartPx = BARK_TRUNK_U_MAX * s
        val limbW = s - limbStartPx
        canvas.save()
        canvas.clipRect(limbStartPx, 0f, s, s)
        for (i in 0 until 120) {
            val h0 = hash2(i * 11 + 503, 29)
            val h1 = hash2(i * 13 + 701, 47)
            val h2 = hash2(i * 17 + 907, 61)
            val h3 = hash2(i * 19 + 313, 83)

            val cx = limbStartPx + h0 * limbW
            val yStart = h1 * s
            val len = lerp(0.18f, 0.54f, h2) * s
            val halfW = lerp(0.0045f, 0.014f, h2) * s
            val wobble = (h3 - 0.5f) * 0.024f * s

            val y1 = yStart + len * 0.33f
            val y2 = yStart + len * 0.66f
            val y3 = yStart + len

            fillPaint.color = when (i % 7) {
                0, 3 -> Color.argb(170, 56, 28, 14)
                1, 4 -> Color.argb(135, 152, 100, 58)
                else -> Color.argb(145, 124, 76, 40)
            }

            val ribbon = Path().apply {
                moveTo(cx, yStart)
                cubicTo(cx + wobble - halfW, y1, cx - wobble - halfW * 0.9f, y2, cx + wobble * 0.35f, y3)
                cubicTo(cx - wobble + halfW * 0.9f, y2, cx + wobble + halfW, y1, cx, yStart)
                close()
            }
            for (ox in -1..1) {
                for (oy in -1..1) {
                    canvas.save()
                    canvas.translate(ox * limbW, oy * s)
                    canvas.drawPath(ribbon, fillPaint)
                    canvas.restore()
                }
            }
        }
        canvas.restore()

        val alb = bitmapToRgbaAndBuildMaps(bmp, size, normalStrength = 2.3f, minRough = 216, maxRough = 246)
        bmp.recycle()
        return alb
    }

    /**
     * Paints the inner cloud core texture in calibrated natural earthy olive-moss tones
     * (never neon chartreuse!) so shadowed crevices and underside pockets stay deep organic moss.
     */
    private fun paintHandPaintedCanopyCoreTextures(size: Int): Triple<ByteArray, ByteArray, ByteArray> {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val s = size.toFloat()

        canvas.drawColor(Color.rgb(54, 68, 24))

        val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        val totalLeaves = 420
        for (i in 0 until totalLeaves) {
            val h0 = hash2(i * 7 + 1, 23)
            val h1 = hash2(i * 11 + 5, 41)
            val h2 = hash2(i * 13 + 7, 67)
            val h3 = hash2(i * 19 + 9, 89)

            val cx = h0 * s
            val cy = h1 * s
            val angleDeg = (h2 - 0.5f) * 165f - 90f
            val leafLen = lerp(0.090f, 0.142f, h3) * s
            val leafWid = leafLen * 0.72f
            val skew = (hash2(i * 29 + 3, 59) - 0.5f) * 0.22f

            val depthFrac = i.toFloat() / totalLeaves.toFloat()
            val tone = (depthFrac * 0.78f + h3 * 0.22f).coerceIn(0f, 1f)

            val baseCol = Color.rgb(
                lerp(56f, 84f, tone).toInt(),
                lerp(72f, 98f, tone).toInt(),
                lerp(24f, 36f, tone).toInt(),
            )
            val tipCol = Color.rgb(
                lerp(88f, 128f, tone).toInt(),
                lerp(104f, 138f, tone).toInt(),
                lerp(36f, 54f, tone).toInt(),
            )

            val leafPath = buildSoftPainterlyOakLeafPath(leafLen, leafWid, skew)
            leafPaint.shader = LinearGradient(
                0f, leafLen * 0.42f, -leafWid * 0.18f, -leafLen * 0.50f,
                baseCol, tipCol, Shader.TileMode.CLAMP,
            )
            shadowPaint.color = Color.argb(96, 36, 46, 16)

            for (ox in -1..1) {
                for (oy in -1..1) {
                    canvas.save()
                    canvas.translate(cx + ox * s, cy + oy * s)
                    canvas.rotate(angleDeg)
                    canvas.save()
                    canvas.translate(0f, leafLen * 0.08f)
                    canvas.drawPath(leafPath, shadowPaint)
                    canvas.restore()
                    canvas.drawPath(leafPath, leafPaint)
                    canvas.restore()
                }
            }
        }

        val maps = bitmapToRgbaAndBuildMaps(bmp, size, normalStrength = 1.35f, minRough = 216, maxRough = 246)
        bmp.recycle()
        return maps
    }

    /**
     * Paints a crisp 2x2 atlas of sweeping, expressive oak leaf sprays:
     * ~26 larger high-contrast broadleaf strokes per bunch (instead of 40 tiny blurry dots!)
     * so individual oak leaves read clearly like Normal_Tree_3D_Model_0a77c7fb.jpg!
     */
    private fun paintHandPaintedLeafBunchAtlasRgba(size: Int): ByteArray {
        val colorBmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val maskBmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val cCanvas = Canvas(colorBmp)
        val mCanvas = Canvas(maskBmp)
        val halfS = size * 0.5f

        cCanvas.drawColor(Color.rgb(88, 102, 40))
        mCanvas.drawColor(Color.TRANSPARENT)

        val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val coreGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

        for (quad in 0 until 4) {
            val qx = (quad and 1) * halfS
            val qy = ((quad ushr 1) and 1) * halfS
            val cxCenter = qx + halfS * 0.50f
            val cyCenter = qy + halfS * 0.52f
            val seed = quad * 53 + 19

            val rxBase = if (quad == 1) halfS * 0.25f else halfS * 0.21f
            val ryBase = if (quad == 2) halfS * 0.23f else halfS * 0.19f
            coreGlowPaint.shader = RadialGradient(
                cxCenter, cyCenter, max(rxBase, ryBase),
                intArrayOf(Color.rgb(102, 116, 46), Color.rgb(66, 80, 30)),
                floatArrayOf(0.0f, 1.0f),
                Shader.TileMode.CLAMP,
            )
            cCanvas.drawOval(cxCenter - rxBase, cyCenter - ryBase, cxCenter + rxBase, cyCenter + ryBase, coreGlowPaint)
            mCanvas.drawOval(cxCenter - rxBase * 0.90f, cyCenter - ryBase * 0.90f, cxCenter + rxBase * 0.90f, cyCenter + ryBase * 0.90f, maskPaint)

            val leafCount = 26
            for (i in 0 until leafCount) {
                val depthFrac = i.toFloat() / (leafCount - 1).toFloat()
                val h0 = hash2(i * 11 + seed, 13)
                val h1 = hash2(i * 17 + seed, 29)
                val h2 = hash2(i * 23 + seed, 47)
                val h3 = hash2(i * 31 + seed, 61)

                val ang = i * 2.39996f + seed * 0.37f + (h0 - 0.5f) * 0.24f
                val radFrac = sqrt(1f - depthFrac * 0.88f) * lerp(0.22f, 0.29f, h1)
                val xSpread = if (quad == 1) 1.18f else 1.05f
                val ySpread = if (quad == 2) 1.05f else 0.90f
                val lx = qx + (0.50f + cos(ang) * radFrac * xSpread) * halfS
                val ly = qy + (0.53f + sin(ang) * radFrac * ySpread - depthFrac * 0.08f) * halfS

                val outwardDeg = Math.toDegrees(ang.toDouble()).toFloat() + 90f
                val angleDeg = lerp(outwardDeg, (h3 - 0.5f) * 42f, 0.35f)

                val leafLen = lerp(0.185f, 0.255f, h2) * halfS
                val leafWid = leafLen * lerp(0.68f, 0.82f, h1)
                val skew = (h0 - 0.5f) * 0.24f

                val verticalLift = ((0.55f - sin(ang) * 0.5f).coerceIn(0f, 1f))
                val tone = (depthFrac * 0.65f + verticalLift * 0.25f + h3 * 0.10f).coerceIn(0f, 1f)

                val baseCol = Color.rgb(
                    lerp(56f, 86f, tone).toInt(),
                    lerp(72f, 102f, tone).toInt(),
                    lerp(24f, 38f, tone).toInt(),
                )
                val tipCol = Color.rgb(
                    lerp(96f, 142f, tone).toInt(),
                    lerp(112f, 152f, tone).toInt(),
                    lerp(38f, 62f, tone).toInt(),
                )

                val path = buildSoftPainterlyOakLeafPath(leafLen, leafWid, skew)
                val tipWashPath = buildSoftPainterlyOakLeafPath(leafLen * 0.56f, leafWid * 0.62f, skew)
                leafPaint.shader = LinearGradient(
                    0f, leafLen * 0.44f, -leafWid * 0.14f, -leafLen * 0.50f,
                    baseCol, tipCol, Shader.TileMode.CLAMP,
                )
                shadowPaint.color = Color.argb(92, 36, 46, 16)
                val tipWashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb((lerp(32f, 80f, tone)).toInt(), 162, 174, 78)
                }

                cCanvas.save()
                cCanvas.translate(lx, ly)
                cCanvas.rotate(angleDeg)
                cCanvas.save()
                cCanvas.translate(0f, leafLen * 0.085f)
                cCanvas.drawPath(path, shadowPaint)
                cCanvas.restore()
                cCanvas.drawPath(path, leafPaint)
                if (depthFrac > 0.48f) {
                    cCanvas.save()
                    cCanvas.translate(skew * leafWid * 0.22f, -leafLen * 0.13f)
                    cCanvas.drawPath(tipWashPath, tipWashPaint)
                    cCanvas.restore()
                }
                cCanvas.restore()

                mCanvas.save()
                mCanvas.translate(lx, ly)
                mCanvas.rotate(angleDeg)
                mCanvas.drawPath(path, maskPaint)
                mCanvas.restore()
            }
        }

        val count = size * size
        val rgbPx = IntArray(count)
        val mskPx = IntArray(count)
        colorBmp.getPixels(rgbPx, 0, size, 0, 0, size, size)
        maskBmp.getPixels(mskPx, 0, size, 0, 0, size, size)
        colorBmp.recycle()
        maskBmp.recycle()

        val out = ByteArray(count * 4)
        for (i in 0 until count) {
            val argb = rgbPx[i]
            val maskAlpha = (mskPx[i] ushr 24) and 0xFF
            val p4 = i * 4
            out[p4] = ((argb ushr 16) and 0xFF).toByte()
            out[p4 + 1] = ((argb ushr 8) and 0xFF).toByte()
            out[p4 + 2] = (argb and 0xFF).toByte()
            out[p4 + 3] = (if (maskAlpha >= 85) 255 else 0).toByte()
        }
        return out
    }

    /**
     * Softly rounded-tipped broadleaf oak gouache stroke (plush & organic, NOT spiky triangles!).
     */
    private fun buildSoftPainterlyOakLeafPath(len: Float, wid: Float, curveSkew: Float): Path = Path().apply {
        val halfH = len * 0.50f
        val halfW = wid * 0.55f
        val tipX = curveSkew * halfW
        moveTo(0f, halfH)
        cubicTo(
            -halfW * 1.12f + tipX * 0.25f, halfH * 0.24f,
            -halfW * 0.96f + tipX * 0.72f, -halfH * 0.76f,
            tipX, -halfH,
        )
        cubicTo(
            halfW * 0.98f + tipX * 0.72f, -halfH * 0.76f,
            halfW * 1.12f + tipX * 0.25f, halfH * 0.24f,
            0f, halfH,
        )
        close()
    }

    private fun bitmapToRgbaAndBuildMaps(
        bmp: Bitmap,
        size: Int,
        normalStrength: Float,
        minRough: Int,
        maxRough: Int,
    ): Triple<ByteArray, ByteArray, ByteArray> {
        val count = size * size
        val px = IntArray(count)
        bmp.getPixels(px, 0, size, 0, 0, size, size)

        val alb = ByteArray(count * 4)
        val nrm = ByteArray(count * 4)
        val mr = ByteArray(count * 4)
        val luma = FloatArray(count)

        for (i in 0 until count) {
            val argb = px[i]
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            val p4 = i * 4
            alb[p4] = r.toByte()
            alb[p4 + 1] = g.toByte()
            alb[p4 + 2] = b.toByte()
            alb[p4 + 3] = 255.toByte()

            val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
            luma[i] = lum
            val rough = lerp(maxRough.toFloat(), minRough.toFloat(), lum).toInt().coerceIn(minRough, maxRough)
            mr[p4] = 0
            mr[p4 + 1] = rough.toByte()
            mr[p4 + 2] = 0
            mr[p4 + 3] = 255.toByte()
        }

        computeWrappedNormalMap(luma, nrm, size, strength = normalStrength)
        return Triple(alb, nrm, mr)
    }

    private fun computeWrappedNormalMap(heightBuf: FloatArray, outNormalRgba: ByteArray, size: Int, strength: Float) {
        for (y in 0 until size) {
            val yUp = (y - 1 + size) % size
            val yDn = (y + 1) % size
            for (x in 0 until size) {
                val xLt = (x - 1 + size) % size
                val xRt = (x + 1) % size
                val hL = heightBuf[y * size + xLt]
                val hR = heightBuf[y * size + xRt]
                val hU = heightBuf[yUp * size + x]
                val hD = heightBuf[yDn * size + x]

                val dx = (hL - hR) * strength
                val dy = (hU - hD) * strength
                val dz = 1.0f
                val inv = 1f / sqrt(dx * dx + dy * dy + dz * dz)

                val p4 = (y * size + x) * 4
                outNormalRgba[p4] = (((dx * inv) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255).toByte()
                outNormalRgba[p4 + 1] = (((dy * inv) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255).toByte()
                outNormalRgba[p4 + 2] = (((dz * inv) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255).toByte()
                outNormalRgba[p4 + 3] = 255.toByte()
            }
        }
    }

    private fun packTreeGlb(
        barkMesh: MeshAccumulator,
        canopyMesh: MeshAccumulator,
        tuftMesh: MeshAccumulator,
        barkAlbedoPng: ByteArray,
        barkNormalPng: ByteArray,
        barkMrPng: ByteArray,
        canopyAlbedoPng: ByteArray,
        canopyNormalPng: ByteArray,
        canopyMrPng: ByteArray,
        leafTuftAlbedoPng: ByteArray,
    ): ByteBuffer {
        val m0 = meshToByteChunks(barkMesh)
        val m1 = meshToByteChunks(canopyMesh)
        val m2 = meshToByteChunks(tuftMesh)

        val chunks = ArrayList<Pair<ByteArray, Int?>>(25).apply {
            addAll(m0); addAll(m1); addAll(m2)
            add(Pair(barkAlbedoPng, null))
            add(Pair(barkNormalPng, null))
            add(Pair(barkMrPng, null))
            add(Pair(canopyAlbedoPng, null))
            add(Pair(canopyNormalPng, null))
            add(Pair(canopyMrPng, null))
            add(Pair(leafTuftAlbedoPng, null))
        }

        var cursor = 0
        val offsets = IntArray(chunks.size)
        for (i in chunks.indices) {
            cursor = pad4(cursor)
            offsets[i] = cursor
            cursor += chunks[i].first.size
        }
        val binRawSize = cursor
        val binPadded = pad4(binRawSize)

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
                    .put(
                        JSONObject()
                            .put("magFilter", 9729)
                            .put("minFilter", 9987)
                            .put("wrapS", 10497)
                            .put("wrapT", 10497),
                    )
                    .put(
                        JSONObject()
                            .put("magFilter", 9729)
                            .put("minFilter", 9987)
                            .put("wrapS", 33071)
                            .put("wrapT", 33071),
                    ),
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
                                JSONObject().apply {
                                    put("baseColorTexture", JSONObject().put("index", 0))
                                    put("metallicFactor", 0.0)
                                    put("roughnessFactor", 1.0)
                                    put("metallicRoughnessTexture", JSONObject().put("index", 2))
                                },
                            )
                            put("normalTexture", JSONObject().put("index", 1).put("scale", 0.85))
                        },
                    )
                    .put(
                        JSONObject().apply {
                            put("name", "TreeCanopyMat")
                            put(
                                "pbrMetallicRoughness",
                                JSONObject().apply {
                                    put("baseColorTexture", JSONObject().put("index", 3))
                                    put("metallicFactor", 0.0)
                                    put("roughnessFactor", 1.0)
                                    put("metallicRoughnessTexture", JSONObject().put("index", 5))
                                },
                            )
                            put("normalTexture", JSONObject().put("index", 4).put("scale", 0.40))
                        },
                    )
                    .put(
                        JSONObject().apply {
                            put("name", "TreeLeafTuftMat")
                            put("alphaMode", "MASK")
                            put("alphaCutoff", 0.36)
                            put("doubleSided", true)
                            put(
                                "pbrMetallicRoughness",
                                JSONObject().apply {
                                    put("baseColorTexture", JSONObject().put("index", 6))
                                    put("metallicFactor", 0.0)
                                    put("roughnessFactor", 0.90)
                                },
                            )
                        },
                    ),
            )
            put(
                "meshes",
                JSONArray().put(
                    JSONObject().put(
                        "primitives",
                        JSONArray()
                            .put(primitiveObj(0, 0))
                            .put(primitiveObj(6, 1))
                            .put(primitiveObj(12, 2)),
                    ),
                ),
            )
            put("buffers", JSONArray().put(JSONObject().put("byteLength", binPadded)))
            put("bufferViews", bvArray)
            put(
                "accessors",
                JSONArray().apply {
                    putMeshAccessors(this, barkMesh, baseIdx = 0)
                    putMeshAccessors(this, canopyMesh, baseIdx = 6)
                    putMeshAccessors(this, tuftMesh, baseIdx = 12)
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

    private fun packSingleMaterialGlb(
        mesh: MeshAccumulator,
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
        val binRawSize = cursor
        val binPadded = pad4(binRawSize)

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
                JSONArray().put(
                    JSONObject()
                        .put("magFilter", 9729)
                        .put("minFilter", 9987)
                        .put("wrapS", 10497)
                        .put("wrapT", 10497),
                ),
            )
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
                            JSONObject().apply {
                                put("baseColorTexture", JSONObject().put("index", 0))
                                put("metallicFactor", 0.0)
                                put("roughnessFactor", 1.0)
                                put("metallicRoughnessTexture", JSONObject().put("index", 2))
                            },
                        )
                        put("normalTexture", JSONObject().put("index", 1).put("scale", 1.0))
                    },
                ),
            )
            put(
                "meshes",
                JSONArray().put(
                    JSONObject().put("primitives", JSONArray().put(primitiveObj(0, 0))),
                ),
            )
            put("buffers", JSONArray().put(JSONObject().put("byteLength", binPadded)))
            put("bufferViews", bvArray)
            put("accessors", JSONArray().apply { putMeshAccessors(this, mesh, baseIdx = 0) })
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

    private fun meshToByteChunks(mesh: MeshAccumulator): List<Pair<ByteArray, Int?>> = listOf(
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

    private fun putMeshAccessors(array: JSONArray, mesh: MeshAccumulator, baseIdx: Int) {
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
            ByteArrayOutputStream(size * size).use { out ->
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
        JSONObject()
            .put("bufferView", bufferView)
            .put("componentType", componentType)
            .put("count", count)
            .put("type", type)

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

    private fun srgbToLinear(c: Float): Float = c.coerceIn(0f, 1f).pow(2.2f)

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun wrapAngle(a: Float): Float {
        var r = a
        val twoPi = 2f * PI.toFloat()
        while (r > PI.toFloat()) r -= twoPi
        while (r < -PI.toFloat()) r += twoPi
        return r
    }

    private fun hash2(ix: Int, iy: Int): Float {
        var n = ix * 374761393 + iy * 668265263
        n = (n xor (n ushr 13)) * 1274126177
        n = n xor (n ushr 16)
        return ((n and 0x7fffffff).toFloat() / 0x7fffffff.toFloat())
    }
}
