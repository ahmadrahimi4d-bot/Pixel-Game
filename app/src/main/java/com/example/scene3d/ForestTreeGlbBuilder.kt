package com.example.scene3d

import android.graphics.Bitmap
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Procedurally constructs a stylized-realistic Survival Forest Pine (`ancient_pine`, ~5.4m tall)
 * plus a studio inspection pedestal disc for the Main Menu 3D Model Reviewer.
 *
 * All PBR textures (Albedo, Normal, MetallicRoughness) are encoded as PNG and embedded in the GLB
 * with unescaped `"image/png"` MIME types for native `gltfio` `StbProvider` decoding.
 */
object ForestTreeGlbBuilder {

    const val PINE_TREE_HEIGHT_METERS = 5.45f

    private class MeshAccumulator {
        val positions = ArrayList<Float>(4096)
        val normals = ArrayList<Float>(4096)
        val tangents = ArrayList<Float>(4096)
        val uvs = ArrayList<Float>(2048)
        val colors = ArrayList<Float>(4096)
        val indices = ArrayList<Int>(6144)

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
            tx: Float,
            ty: Float,
            tz: Float,
        ): Int {
            val idx = positions.size / 3
            positions.add(x); positions.add(y); positions.add(z)
            normals.add(0f); normals.add(1f); normals.add(0f)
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
                val p4 = v * 4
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

                // Orthogonalize tangent against smoothed vertex normal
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
    }

    fun buildPineTreeGlb(textureSize: Int = 256): ByteBuffer {
        val barkMesh = MeshAccumulator()
        val foliageMesh = MeshAccumulator()

        buildPineTrunkAndBranches(barkMesh)
        buildPineFoliageCanopy(foliageMesh)

        barkMesh.recomputeSmoothNormalsAndTangents()
        foliageMesh.recomputeSmoothNormalsAndTangents()

        val barkTextures = generateBarkPbrMaps(textureSize)
        val needleTextures = generatePineNeedlePbrMaps(textureSize)

        return packDualMaterialGlb(
            barkMesh = barkMesh,
            foliageMesh = foliageMesh,
            barkAlbedoPng = encodeRgbaToPng(barkTextures.first, textureSize),
            barkNormalPng = encodeRgbaToPng(barkTextures.second, textureSize),
            barkMrPng = encodeRgbaToPng(barkTextures.third, textureSize),
            needleAlbedoPng = encodeRgbaToPng(needleTextures.first, textureSize),
            needleNormalPng = encodeRgbaToPng(needleTextures.second, textureSize),
            needleMrPng = encodeRgbaToPng(needleTextures.third, textureSize),
        )
    }

    /**
     * Builds a grounded circular inspection turntable pad (top flat at y = 0.0)
     * so models reviewed in the Main Menu scene cast shadows cleanly onto a tactile base.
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
            val start = mesh.positions.size / 3
            ringStartIndices.add(start)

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
                mesh.addVertex(x, y, z, u, v, lr, lg, lb, -sinT, 0f, cosT)
            }
        }

        val stride = segments + 1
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
        val albPng = encodeRgbaToPng(pbr.albedoRgba, textureSize)
        val nrmPng = encodeRgbaToPng(pbr.normalRgba, textureSize)
        val mrPng = encodeRgbaToPng(pbr.metallicRoughnessRgba, textureSize)

        return packSingleMaterialGlb(
            mesh = mesh,
            materialName = "TurntableTurfMat",
            albedoPng = albPng,
            normalPng = nrmPng,
            mrPng = mrPng,
        )
    }

    private fun buildPineTrunkAndBranches(mesh: MeshAccumulator) {
        val trunkRings = 16
        val trunkSegs = 16
        val trunkHeight = 4.65f
        val ringStarts = IntArray(trunkRings + 1)

        for (ri in 0..trunkRings) {
            // Order TOP -> BOTTOM so outward normal winding matches (a,b,c),(b,d,c)
            val tFromTop = ri.toFloat() / trunkRings.toFloat()
            val hFrac = 1.0f - tFromTop
            val y = hFrac * trunkHeight
            val centerX = sin(hFrac * 2.8f) * 0.06f
            val centerZ = cos(hFrac * 2.2f + 0.4f) * 0.045f - 0.045f * (1f - hFrac)

            val baseRadius = lerp(0.245f, 0.042f, hFrac.pow(0.84f))
            val rootFlare = exp(-((hFrac / 0.14f) * (hFrac / 0.14f))) * 0.13f

            ringStarts[ri] = mesh.positions.size / 3
            for (si in 0..trunkSegs) {
                val uFrac = si.toFloat() / trunkSegs.toFloat()
                val theta = uFrac * 2f * PI.toFloat()
                val cosT = cos(theta)
                val sinT = sin(theta)

                // 4 grounded buttress root lobes near y = 0 + natural bark flutes
                val rootLobe = (0.5f + 0.5f * cos(theta * 4f + 0.4f)).pow(1.6f) * rootFlare
                val flute = sin(theta * 7f + hFrac * 4.5f) * 0.008f
                val radius = (baseRadius + rootLobe + flute).coerceAtLeast(0.025f)

                val x = centerX + cosT * radius
                val z = centerZ + sinT * radius

                // Darker moss-kissed roots at base, warmer bark mid-trunk, shadowed inside upper canopy
                val baseShadow = (0.58f + 0.42f * (hFrac * 3.2f).coerceIn(0f, 1f))
                val canopyOcclusion = if (hFrac > 0.38f) lerp(1.0f, 0.62f, ((hFrac - 0.38f) / 0.62f)) else 1.0f
                val mossTint = exp(-((hFrac / 0.18f) * (hFrac / 0.18f))) * 0.32f
                val shade = baseShadow * canopyOcclusion
                val lr = srgbToLinear((0.86f - mossTint * 0.28f) * shade)
                val lg = srgbToLinear((0.82f + mossTint * 0.06f) * shade)
                val lb = srgbToLinear((0.76f - mossTint * 0.26f) * shade)

                mesh.addVertex(
                    x = x, y = y, z = z,
                    u = uFrac * 2.0f,
                    v = hFrac * 4.2f,
                    lr = lr, lg = lg, lb = lb,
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

        // Bottom cap closing trunk base at y = 0
        val bottomRow = ringStarts[trunkRings]
        val bottomCenterIdx = mesh.addVertex(0f, 0f, 0f, 0.5f, 0.5f, 0.12f, 0.10f, 0.08f, 1f, 0f, 0f)
        for (si in 0 until trunkSegs) {
            mesh.addTriangle(bottomRow + si, bottomRow + si + 1, bottomCenterIdx)
        }

        // Add 5 sturdy angled branch limbs supporting the lower/mid bough tiers
        val branchSpecs = listOf(
            floatArrayOf(1.62f, 0.40f, 0.72f, 0.062f),
            floatArrayOf(1.88f, 2.55f, 0.78f, 0.060f),
            floatArrayOf(2.25f, 4.45f, 0.70f, 0.055f),
            floatArrayOf(2.68f, 1.35f, 0.64f, 0.050f),
            floatArrayOf(3.15f, 3.60f, 0.54f, 0.044f),
        )
        for (spec in branchSpecs) {
            addBranchLimb(
                mesh = mesh,
                startY = spec[0],
                yawRad = spec[1],
                length = spec[2],
                baseRadius = spec[3],
            )
        }
    }

    private fun addBranchLimb(
        mesh: MeshAccumulator,
        startY: Float,
        yawRad: Float,
        length: Float,
        baseRadius: Float,
    ) {
        val dirX = cos(yawRad)
        val dirZ = sin(yawRad)
        val dirY = 0.24f
        val dLen = sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ)
        val ux = dirX / dLen; val uy = dirY / dLen; val uz = dirZ / dLen

        // Orthonormal basis perpendicular to branch axis
        val rx = -sin(yawRad)
        val ry = 0f
        val rz = cos(yawRad)
        val bx = uy * rz - uz * ry
        val by = uz * rx - ux * rz
        val bz = ux * ry - uy * rx

        val steps = 4
        val segs = 7
        val ringStarts = IntArray(steps + 1)

        // Start from tip (steps) down to trunk root (0) so outward winding matches
        for (ri in 0..steps) {
            val tFromTip = ri.toFloat() / steps.toFloat()
            val along = (1f - tFromTip) * length
            val sag = -along * along * 0.14f
            val cx = ux * along
            val cy = startY + uy * along + sag
            val cz = uz * along
            val rad = lerp(baseRadius * 0.22f, baseRadius, tFromTip)

            ringStarts[ri] = mesh.positions.size / 3
            for (si in 0..segs) {
                val theta = (si.toFloat() / segs.toFloat()) * 2f * PI.toFloat()
                val cT = cos(theta)
                val sT = sin(theta)
                val vx = cx + (rx * cT + bx * sT) * rad
                val vy = cy + (ry * cT + by * sT) * rad
                val vz = cz + (rz * cT + bz * sT) * rad
                val shade = lerp(0.55f, 0.72f, tFromTip)
                mesh.addVertex(
                    x = vx, y = vy, z = vz,
                    u = si.toFloat() / segs.toFloat(),
                    v = along * 2.2f,
                    lr = srgbToLinear(0.75f * shade),
                    lg = srgbToLinear(0.68f * shade),
                    lb = srgbToLinear(0.60f * shade),
                    tx = ux, ty = uy, tz = uz,
                )
            }
        }

        for (ri in 0 until steps) {
            val rowA = ringStarts[ri]
            val rowB = ringStarts[ri + 1]
            for (si in 0 until segs) {
                val a = rowA + si
                val b = a + 1
                val c = rowB + si
                val d = c + 1
                mesh.addTriangle(a, b, c)
                mesh.addTriangle(b, d, c)
            }
        }
    }

    private fun buildPineFoliageCanopy(mesh: MeshAccumulator) {
        data class BoughTier(
            val apexY: Float,
            val rimY: Float,
            val underY: Float,
            val baseRadius: Float,
            val lobeCount: Int,
            val lobeAmp: Float,
            val yawOffset: Float,
            val droop: Float,
        )

        val tiers = listOf(
            BoughTier(apexY = 2.95f, rimY = 1.62f, underY = 1.92f, baseRadius = 1.62f, lobeCount = 11, lobeAmp = 0.24f, yawOffset = 0.15f, droop = 0.22f),
            BoughTier(apexY = 3.55f, rimY = 2.28f, underY = 2.54f, baseRadius = 1.40f, lobeCount = 10, lobeAmp = 0.22f, yawOffset = 0.68f, droop = 0.18f),
            BoughTier(apexY = 4.18f, rimY = 2.96f, underY = 3.18f, baseRadius = 1.14f, lobeCount = 9, lobeAmp = 0.20f, yawOffset = 1.12f, droop = 0.15f),
            BoughTier(apexY = 4.78f, rimY = 3.65f, underY = 3.84f, baseRadius = 0.86f, lobeCount = 8, lobeAmp = 0.17f, yawOffset = 0.42f, droop = 0.12f),
            BoughTier(apexY = 5.45f, rimY = 4.34f, underY = 4.46f, baseRadius = 0.56f, lobeCount = 7, lobeAmp = 0.12f, yawOffset = 1.48f, droop = 0.08f),
        )

        val segs = 44
        for ((tierIdx, tier) in tiers.withIndex()) {
            // 6 profile rings: Apex -> UpperSlope -> MidSlope -> DroopRim -> UnderSkirt -> InnerCore
            val ringRadiiFrac = floatArrayOf(0.03f, 0.36f, 0.72f, 1.00f, 0.56f, 0.04f)
            val ringHeights = floatArrayOf(
                tier.apexY,
                lerp(tier.apexY, tier.rimY, 0.33f) + 0.06f,
                lerp(tier.apexY, tier.rimY, 0.70f) + 0.04f,
                tier.rimY - tier.droop,
                tier.underY - 0.06f,
                tier.underY + 0.10f,
            )
            val ringShade = floatArrayOf(0.86f, 0.94f, 1.00f, 0.95f, 0.52f, 0.34f)
            val tierBrightness = lerp(0.84f, 1.04f, tierIdx.toFloat() / (tiers.size - 1).toFloat())

            val centerShiftX = sin((tier.rimY / 4.65f) * 2.8f) * 0.05f
            val centerShiftZ = cos((tier.rimY / 4.65f) * 2.2f + 0.4f) * 0.04f - 0.04f * (1f - tier.rimY / 4.65f)

            val ringStarts = IntArray(ringRadiiFrac.size)
            for (ri in ringRadiiFrac.indices) {
                val rFrac = ringRadiiFrac[ri]
                val baseY = ringHeights[ri]
                val ao = ringShade[ri] * tierBrightness
                val isRim = (ri == 2 || ri == 3 || ri == 4)

                ringStarts[ri] = mesh.positions.size / 3
                for (si in 0..segs) {
                    val uFrac = si.toFloat() / segs.toFloat()
                    val theta = uFrac * 2f * PI.toFloat()
                    val cosT = cos(theta)
                    val sinT = sin(theta)

                    // Scalloped bough fronds with organic irregular asymmetry
                    val lobePhase = theta * tier.lobeCount + tier.yawOffset
                    val mainLobe = cos(lobePhase) * 0.5f + 0.5f
                    val subLobe = sin(theta * (tier.lobeCount * 2 + 1) - tier.yawOffset * 1.7f) * 0.5f + 0.5f
                    val lobeFactor = mainLobe * 0.72f + subLobe * 0.28f

                    val radialScale = 1.0f + (lobeFactor - 0.45f) * tier.lobeAmp * (if (isRim) 1.0f else 0.45f)
                    val radius = (tier.baseRadius * rFrac * radialScale).coerceAtLeast(0.02f)

                    // Outer bough tips droop slightly more on extended fronds
                    val yPerturb = if (ri == 3) -(lobeFactor - 0.35f) * 0.14f else (lobeFactor - 0.5f) * 0.03f
                    val vx = centerShiftX + cosT * radius
                    val vy = baseY + yPerturb
                    val vz = centerShiftZ + sinT * radius

                    // Subtle sunlight gradient on outer tips + deep forest shadow underneath
                    val tipGlow = if (ri == 3) (0.94f + lobeFactor * 0.14f) else 1.0f
                    val lr = srgbToLinear((0.76f * ao * tipGlow).coerceIn(0.04f, 1.0f))
                    val lg = srgbToLinear((0.94f * ao * tipGlow).coerceIn(0.05f, 1.0f))
                    val lb = srgbToLinear((0.68f * ao * tipGlow).coerceIn(0.04f, 1.0f))

                    mesh.addVertex(
                        x = vx, y = vy, z = vz,
                        u = uFrac * 4.0f,
                        v = (ri.toFloat() / 3.0f) * 1.5f,
                        lr = lr, lg = lg, lb = lb,
                        tx = -sinT, ty = 0f, tz = cosT,
                    )
                }
            }

            for (ri in 0 until ringRadiiFrac.size - 1) {
                val rowA = ringStarts[ri]
                val rowB = ringStarts[ri + 1]
                for (si in 0 until segs) {
                    val a = rowA + si
                    val b = a + 1
                    val c = rowB + si
                    val d = c + 1
                    mesh.addTriangle(a, b, c)
                    mesh.addTriangle(b, d, c)
                }
            }
        }
    }

    private fun generateBarkPbrMaps(size: Int): Triple<ByteArray, ByteArray, ByteArray> {
        val count = size * size
        val hBuf = FloatArray(count)
        val alb = ByteArray(count * 4)
        val nrm = ByteArray(count * 4)
        val mr = ByteArray(count * 4)

        for (y in 0 until size) {
            val fy = y.toFloat() / size.toFloat()
            for (x in 0 until size) {
                val fx = x.toFloat() / size.toFloat()

                // Elongated vertical pine bark plates and deep longitudinal fissures
                val fissureWave = periodicFbm(fx * 1.0f, fy * 0.25f, baseFreq = 12, octaves = 3)
                val ridgeBand = sin(fx * 2f * PI.toFloat() * 14f + fissureWave * 5.2f) * 0.5f + 0.5f
                val plateBreak = periodicFbm(fx + 0.41f, fy + 0.17f, baseFreq = 8, octaves = 3)
                val grain = periodicValueNoise(fx * 48f, fy * 16f, 48)
                val micro = periodicValueNoise(fx * 96f, fy * 48f, 96)

                val h = ridgeBand.pow(1.4f) * 0.54f + plateBreak * 0.28f + grain * 0.12f + micro * 0.06f
                val idx = y * size + x
                hBuf[idx] = h

                val ridgeMask = (ridgeBand * 0.72f + plateBreak * 0.28f).coerceIn(0f, 1f)
                var r = lerp(0.18f, 0.46f, ridgeMask) + (grain - 0.5f) * 0.08f
                var g = lerp(0.11f, 0.28f, ridgeMask) + (grain - 0.5f) * 0.05f
                var b = lerp(0.08f, 0.18f, ridgeMask) + (grain - 0.5f) * 0.04f

                // Subtle lichen / moss flecks in sheltered bark crevices
                if (ridgeMask < 0.34f && plateBreak > 0.58f) {
                    val mMix = ((0.34f - ridgeMask) / 0.34f) * ((plateBreak - 0.58f) / 0.42f)
                    r = lerp(r, 0.22f, mMix * 0.65f)
                    g = lerp(g, 0.34f, mMix * 0.65f)
                    b = lerp(b, 0.15f, mMix * 0.65f)
                }

                val ao = (0.68f + h * 0.42f).coerceIn(0.48f, 1.05f)
                val p4 = idx * 4
                alb[p4] = (r * ao * 255f).toInt().coerceIn(0, 255).toByte()
                alb[p4 + 1] = (g * ao * 255f).toInt().coerceIn(0, 255).toByte()
                alb[p4 + 2] = (b * ao * 255f).toInt().coerceIn(0, 255).toByte()
                alb[p4 + 3] = 255.toByte()

                val rough = ((0.86f + (1f - ridgeMask) * 0.11f + (micro - 0.5f) * 0.04f).coerceIn(0.75f, 0.99f) * 255f).toInt()
                mr[p4] = 0
                mr[p4 + 1] = rough.toByte()
                mr[p4 + 2] = 0
                mr[p4 + 3] = 255.toByte()
            }
        }

        computeWrappedNormalMap(hBuf, nrm, size, strength = 4.6f)
        return Triple(alb, nrm, mr)
    }

    private fun generatePineNeedlePbrMaps(size: Int): Triple<ByteArray, ByteArray, ByteArray> {
        val count = size * size
        val hBuf = FloatArray(count)
        val alb = ByteArray(count * 4)
        val nrm = ByteArray(count * 4)
        val mr = ByteArray(count * 4)

        for (y in 0 until size) {
            val fy = y.toFloat() / size.toFloat()
            for (x in 0 until size) {
                val fx = x.toFloat() / size.toFloat()

                // Directional spruce/pine needle clusters radiating softly downward along V
                val clump = periodicFbm(fx, fy, baseFreq = 6, octaves = 3)
                val streakA = periodicValueNoise(fx * 64f + sin(fy * 12f) * 1.4f, fy * 16f, 64)
                val streakB = periodicValueNoise(fx * 96f - 5.3f, fy * 24f + 7.1f, 96)
                val needleSpine = (streakA * 0.62f + streakB * 0.38f)

                val h = clump * 0.45f + needleSpine * 0.55f
                val idx = y * size + x
                hBuf[idx] = h

                val lush = (clump * 0.5f + needleSpine * 0.5f).coerceIn(0f, 1f)
                var r = lerp(0.08f, 0.22f, lush)
                var g = lerp(0.21f, 0.44f, lush)
                var b = lerp(0.07f, 0.16f, lush)

                // Sun-dappled fresh spring tips & tiny warm twig accents
                if (needleSpine > 0.72f) {
                    val tip = ((needleSpine - 0.72f) / 0.28f).coerceIn(0f, 1f)
                    r = lerp(r, 0.30f, tip * 0.65f)
                    g = lerp(g, 0.54f, tip * 0.65f)
                    b = lerp(b, 0.18f, tip * 0.65f)
                }

                val ao = (0.72f + h * 0.36f).coerceIn(0.55f, 1.04f)
                val p4 = idx * 4
                alb[p4] = (r * ao * 255f).toInt().coerceIn(0, 255).toByte()
                alb[p4 + 1] = (g * ao * 255f).toInt().coerceIn(0, 255).toByte()
                alb[p4 + 2] = (b * ao * 255f).toInt().coerceIn(0, 255).toByte()
                alb[p4 + 3] = 255.toByte()

                val rough = ((0.78f + (1f - lush) * 0.16f).coerceIn(0.66f, 0.96f) * 255f).toInt()
                mr[p4] = 0
                mr[p4 + 1] = rough.toByte()
                mr[p4 + 2] = 0
                mr[p4 + 3] = 255.toByte()
            }
        }

        computeWrappedNormalMap(hBuf, nrm, size, strength = 3.6f)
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

    private fun packDualMaterialGlb(
        barkMesh: MeshAccumulator,
        foliageMesh: MeshAccumulator,
        barkAlbedoPng: ByteArray,
        barkNormalPng: ByteArray,
        barkMrPng: ByteArray,
        needleAlbedoPng: ByteArray,
        needleNormalPng: ByteArray,
        needleMrPng: ByteArray,
    ): ByteBuffer {
        val m0Pos = floatListToLeBytes(barkMesh.positions)
        val m0Nrm = floatListToLeBytes(barkMesh.normals)
        val m0Tan = floatListToLeBytes(barkMesh.tangents)
        val m0Uv = floatListToLeBytes(barkMesh.uvs)
        val m0Col = floatListToLeBytes(barkMesh.colors)
        val m0Idx = intListToLeBytes(barkMesh.indices)

        val m1Pos = floatListToLeBytes(foliageMesh.positions)
        val m1Nrm = floatListToLeBytes(foliageMesh.normals)
        val m1Tan = floatListToLeBytes(foliageMesh.tangents)
        val m1Uv = floatListToLeBytes(foliageMesh.uvs)
        val m1Col = floatListToLeBytes(foliageMesh.colors)
        val m1Idx = intListToLeBytes(foliageMesh.indices)

        val chunks = listOf(
            Pair(m0Pos, 34962), Pair(m0Nrm, 34962), Pair(m0Tan, 34962), Pair(m0Uv, 34962), Pair(m0Col, 34962), Pair(m0Idx, 34963),
            Pair(m1Pos, 34962), Pair(m1Nrm, 34962), Pair(m1Tan, 34962), Pair(m1Uv, 34962), Pair(m1Col, 34962), Pair(m1Idx, 34963),
            Pair(barkAlbedoPng, null), Pair(barkNormalPng, null), Pair(barkMrPng, null),
            Pair(needleAlbedoPng, null), Pair(needleNormalPng, null), Pair(needleMrPng, null),
        )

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

        val m0VertCount = barkMesh.positions.size / 3
        val m1VertCount = foliageMesh.positions.size / 3

        val json = JSONObject().apply {
            put("asset", JSONObject().put("version", "2.0").put("generator", "FGStudioForestTreeBuilder"))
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
                    .put(JSONObject().put("bufferView", 12).put("mimeType", "image/png"))
                    .put(JSONObject().put("bufferView", 13).put("mimeType", "image/png"))
                    .put(JSONObject().put("bufferView", 14).put("mimeType", "image/png"))
                    .put(JSONObject().put("bufferView", 15).put("mimeType", "image/png"))
                    .put(JSONObject().put("bufferView", 16).put("mimeType", "image/png"))
                    .put(JSONObject().put("bufferView", 17).put("mimeType", "image/png")),
            )
            put(
                "textures",
                JSONArray()
                    .put(JSONObject().put("sampler", 0).put("source", 0))
                    .put(JSONObject().put("sampler", 0).put("source", 1))
                    .put(JSONObject().put("sampler", 0).put("source", 2))
                    .put(JSONObject().put("sampler", 0).put("source", 3))
                    .put(JSONObject().put("sampler", 0).put("source", 4))
                    .put(JSONObject().put("sampler", 0).put("source", 5)),
            )
            put(
                "materials",
                JSONArray()
                    .put(
                        JSONObject().apply {
                            put("name", "PineBarkMat")
                            put(
                                "pbrMetallicRoughness",
                                JSONObject().apply {
                                    put("baseColorTexture", JSONObject().put("index", 0))
                                    put("metallicFactor", 0.0)
                                    put("roughnessFactor", 1.0)
                                    put("metallicRoughnessTexture", JSONObject().put("index", 2))
                                },
                            )
                            put("normalTexture", JSONObject().put("index", 1).put("scale", 1.25))
                        },
                    )
                    .put(
                        JSONObject().apply {
                            put("name", "PineNeedlesMat")
                            put(
                                "pbrMetallicRoughness",
                                JSONObject().apply {
                                    put("baseColorTexture", JSONObject().put("index", 3))
                                    put("metallicFactor", 0.0)
                                    put("roughnessFactor", 1.0)
                                    put("metallicRoughnessTexture", JSONObject().put("index", 5))
                                },
                            )
                            put("normalTexture", JSONObject().put("index", 4).put("scale", 1.05))
                        },
                    ),
            )
            put(
                "meshes",
                JSONArray().put(
                    JSONObject().put(
                        "primitives",
                        JSONArray()
                            .put(
                                JSONObject().apply {
                                    put(
                                        "attributes",
                                        JSONObject()
                                            .put("POSITION", 0)
                                            .put("NORMAL", 1)
                                            .put("TANGENT", 2)
                                            .put("TEXCOORD_0", 3)
                                            .put("COLOR_0", 4),
                                    )
                                    put("indices", 5)
                                    put("material", 0)
                                },
                            )
                            .put(
                                JSONObject().apply {
                                    put(
                                        "attributes",
                                        JSONObject()
                                            .put("POSITION", 6)
                                            .put("NORMAL", 7)
                                            .put("TANGENT", 8)
                                            .put("TEXCOORD_0", 9)
                                            .put("COLOR_0", 10),
                                    )
                                    put("indices", 11)
                                    put("material", 1)
                                },
                            ),
                    ),
                ),
            )
            put("buffers", JSONArray().put(JSONObject().put("byteLength", binPadded)))
            put("bufferViews", bvArray)
            put(
                "accessors",
                JSONArray()
                    .put(
                        accessor(0, 5126, m0VertCount, "VEC3").apply {
                            put("min", JSONArray(listOf(barkMesh.minX.toDouble(), barkMesh.minY.toDouble(), barkMesh.minZ.toDouble())))
                            put("max", JSONArray(listOf(barkMesh.maxX.toDouble(), barkMesh.maxY.toDouble(), barkMesh.maxZ.toDouble())))
                        },
                    )
                    .put(accessor(1, 5126, m0VertCount, "VEC3"))
                    .put(accessor(2, 5126, m0VertCount, "VEC4"))
                    .put(accessor(3, 5126, m0VertCount, "VEC2"))
                    .put(accessor(4, 5126, m0VertCount, "VEC4"))
                    .put(accessor(5, 5125, barkMesh.indices.size, "SCALAR"))
                    .put(
                        accessor(6, 5126, m1VertCount, "VEC3").apply {
                            put("min", JSONArray(listOf(foliageMesh.minX.toDouble(), foliageMesh.minY.toDouble(), foliageMesh.minZ.toDouble())))
                            put("max", JSONArray(listOf(foliageMesh.maxX.toDouble(), foliageMesh.maxY.toDouble(), foliageMesh.maxZ.toDouble())))
                        },
                    )
                    .put(accessor(7, 5126, m1VertCount, "VEC3"))
                    .put(accessor(8, 5126, m1VertCount, "VEC4"))
                    .put(accessor(9, 5126, m1VertCount, "VEC2"))
                    .put(accessor(10, 5126, m1VertCount, "VEC4"))
                    .put(accessor(11, 5125, foliageMesh.indices.size, "SCALAR")),
            )
        }

        // CRITICAL: keep literal "image/png" (never escaped "image\/png") for gltfio StbProvider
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
        val mPos = floatListToLeBytes(mesh.positions)
        val mNrm = floatListToLeBytes(mesh.normals)
        val mTan = floatListToLeBytes(mesh.tangents)
        val mUv = floatListToLeBytes(mesh.uvs)
        val mCol = floatListToLeBytes(mesh.colors)
        val mIdx = intListToLeBytes(mesh.indices)

        val chunks = listOf(
            Pair(mPos, 34962), Pair(mNrm, 34962), Pair(mTan, 34962), Pair(mUv, 34962), Pair(mCol, 34962), Pair(mIdx, 34963),
            Pair(albedoPng, null), Pair(normalPng, null), Pair(mrPng, null),
        )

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
        val vertCount = mesh.positions.size / 3

        val json = JSONObject().apply {
            put("asset", JSONObject().put("version", "2.0").put("generator", "FGStudioForestTreeBuilder"))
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
                        put("normalTexture", JSONObject().put("index", 1).put("scale", 1.1))
                    },
                ),
            )
            put(
                "meshes",
                JSONArray().put(
                    JSONObject().put(
                        "primitives",
                        JSONArray().put(
                            JSONObject().apply {
                                put(
                                    "attributes",
                                    JSONObject()
                                        .put("POSITION", 0)
                                        .put("NORMAL", 1)
                                        .put("TANGENT", 2)
                                        .put("TEXCOORD_0", 3)
                                        .put("COLOR_0", 4),
                                )
                                put("indices", 5)
                                put("material", 0)
                            },
                        ),
                    ),
                ),
            )
            put("buffers", JSONArray().put(JSONObject().put("byteLength", binPadded)))
            put("bufferViews", bvArray)
            put(
                "accessors",
                JSONArray()
                    .put(
                        accessor(0, 5126, vertCount, "VEC3").apply {
                            put("min", JSONArray(listOf(mesh.minX.toDouble(), mesh.minY.toDouble(), mesh.minZ.toDouble())))
                            put("max", JSONArray(listOf(mesh.maxX.toDouble(), mesh.maxY.toDouble(), mesh.maxZ.toDouble())))
                        },
                    )
                    .put(accessor(1, 5126, vertCount, "VEC3"))
                    .put(accessor(2, 5126, vertCount, "VEC4"))
                    .put(accessor(3, 5126, vertCount, "VEC2"))
                    .put(accessor(4, 5126, vertCount, "VEC4"))
                    .put(accessor(5, 5125, mesh.indices.size, "SCALAR")),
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

    private fun hash2(ix: Int, iy: Int): Float {
        var n = ix * 374761393 + iy * 668265263
        n = (n xor (n ushr 13)) * 1274126177
        n = n xor (n ushr 16)
        return ((n and 0x7fffffff).toFloat() / 0x7fffffff.toFloat())
    }

    private fun periodicValueNoise(x: Float, y: Float, period: Int): Float {
        val ix0 = floor(x).toInt()
        val iy0 = floor(y).toInt()
        val fx = x - ix0
        val fy = y - iy0
        val ux = fx * fx * (3f - 2f * fx)
        val uy = fy * fy * (3f - 2f * fy)

        val x0 = ((ix0 % period) + period) % period
        val y0 = ((iy0 % period) + period) % period
        val x1 = (x0 + 1) % period
        val y1 = (y0 + 1) % period

        val a = hash2(x0, y0)
        val b = hash2(x1, y0)
        val c = hash2(x0, y1)
        val d = hash2(x1, y1)
        return lerp(lerp(a, b, ux), lerp(c, d, ux), uy)
    }

    private fun periodicFbm(fx: Float, fy: Float, baseFreq: Int, octaves: Int): Float {
        var sum = 0f
        var amp = 0.5f
        var norm = 0f
        var freq = baseFreq
        for (i in 0 until octaves) {
            sum += amp * periodicValueNoise(fx * freq, fy * freq, freq)
            norm += amp
            amp *= 0.5f
            freq *= 2
        }
        return if (norm > 0f) sum / norm else 0f
    }
}
