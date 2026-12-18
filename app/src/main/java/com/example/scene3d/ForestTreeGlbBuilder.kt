package com.example.scene3d

import android.graphics.Bitmap
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Procedurally builds a Hand-Painted Stylized Forest Broadleaf Tree (~4.85m tall) matching the
 * game's illustrated art direction (thick furrowed trunk with sweeping roots and oval bark knots,
 * forked upper limbs, and layered hand-painted olive foliage clusters with scalloped leaf tufts),
 * plus a clean turntable pad for the Main Menu 3D Model Reviewer.
 */
object ForestTreeGlbBuilder {

    const val TREE_HEIGHT_METERS = 4.85f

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
            tangents[p4] = tx; tangents[p4 + 1] = ty; tangents[p4 + 2] = tz; tangents.set(p4 + 3, 1f)
        }
    }

    private data class BranchTarget(
        val startY: Float,
        val yawRad: Float,
        val reach: Float,
        val endY: Float,
        val baseRadius: Float,
    )

    private data class FoliagePuff(
        val cx: Float,
        val cy: Float,
        val cz: Float,
        val rx: Float,
        val ry: Float,
        val rz: Float,
        val sunBias: Float,
    )

    fun buildForestTreeGlb(textureSize: Int = 256): ByteBuffer {
        val barkMesh = MeshAccumulator()
        val canopyCoreMesh = MeshAccumulator()
        val leafTuftsMesh = MeshAccumulator()

        val branches = listOf(
            BranchTarget(startY = 1.62f, yawRad = 0.28f, reach = 1.18f, endY = 2.74f, baseRadius = 0.145f),
            BranchTarget(startY = 1.70f, yawRad = 1.65f, reach = 1.10f, endY = 2.86f, baseRadius = 0.135f),
            BranchTarget(startY = 1.66f, yawRad = 2.88f, reach = 1.24f, endY = 2.68f, baseRadius = 0.142f),
            BranchTarget(startY = 1.74f, yawRad = 4.18f, reach = 1.14f, endY = 2.80f, baseRadius = 0.136f),
            BranchTarget(startY = 1.82f, yawRad = 5.32f, reach = 0.98f, endY = 2.98f, baseRadius = 0.125f),
        )

        buildSculptedTrunkAndRoots(barkMesh)
        for (b in branches) {
            buildForkBranch(barkMesh, b)
        }

        // Lush billowing hand-painted broadleaf clusters forming an asymmetric oak dome
        val puffs = listOf(
            // Lower outer canopy crown resting atop the 5 thick bark limbs
            FoliagePuff(cx = 1.26f, cy = 2.84f, cz = 0.34f, rx = 0.98f, ry = 0.66f, rz = 0.92f, sunBias = 0.56f),
            FoliagePuff(cx = -0.10f, cy = 2.94f, cz = 1.24f, rx = 0.94f, ry = 0.66f, rz = 0.90f, sunBias = 0.58f),
            FoliagePuff(cx = -1.28f, cy = 2.78f, cz = 0.32f, rx = 1.02f, ry = 0.68f, rz = 0.96f, sunBias = 0.54f),
            FoliagePuff(cx = -0.66f, cy = 2.88f, cz = -1.08f, rx = 0.96f, ry = 0.64f, rz = 0.94f, sunBias = 0.56f),
            FoliagePuff(cx = 0.68f, cy = 3.00f, cz = -1.00f, rx = 0.92f, ry = 0.64f, rz = 0.90f, sunBias = 0.60f),

            // Mid-tier overlapping cloud-tufts bridging the crown
            FoliagePuff(cx = 0.86f, cy = 3.44f, cz = 0.88f, rx = 0.88f, ry = 0.64f, rz = 0.86f, sunBias = 0.74f),
            FoliagePuff(cx = -0.92f, cy = 3.38f, cz = 0.84f, rx = 0.90f, ry = 0.66f, rz = 0.88f, sunBias = 0.72f),
            FoliagePuff(cx = -1.02f, cy = 3.46f, cz = -0.58f, rx = 0.88f, ry = 0.64f, rz = 0.88f, sunBias = 0.74f),
            FoliagePuff(cx = 0.14f, cy = 3.48f, cz = -1.16f, rx = 0.86f, ry = 0.62f, rz = 0.84f, sunBias = 0.76f),
            FoliagePuff(cx = 1.16f, cy = 3.42f, cz = -0.38f, rx = 0.88f, ry = 0.64f, rz = 0.84f, sunBias = 0.74f),
            FoliagePuff(cx = 0.02f, cy = 3.20f, cz = 0.04f, rx = 1.05f, ry = 0.72f, rz = 1.02f, sunBias = 0.48f),

            // Upper crown & sunlit crest
            FoliagePuff(cx = 0.48f, cy = 3.96f, cz = 0.36f, rx = 0.82f, ry = 0.60f, rz = 0.80f, sunBias = 0.88f),
            FoliagePuff(cx = -0.56f, cy = 3.92f, cz = 0.24f, rx = 0.84f, ry = 0.60f, rz = 0.80f, sunBias = 0.86f),
            FoliagePuff(cx = -0.18f, cy = 3.98f, cz = -0.56f, rx = 0.82f, ry = 0.58f, rz = 0.78f, sunBias = 0.88f),
            FoliagePuff(cx = 0.54f, cy = 3.90f, cz = -0.44f, rx = 0.76f, ry = 0.56f, rz = 0.76f, sunBias = 0.86f),
            FoliagePuff(cx = -0.02f, cy = 4.28f, cz = -0.04f, rx = 0.88f, ry = 0.58f, rz = 0.86f, sunBias = 1.00f),
        )

        for ((idx, puff) in puffs.withIndex()) {
            addFoliagePuffVolume(canopyCoreMesh, puff, seedOffset = idx * 17)
            addPainterlyLeafTuftCards(leafTuftsMesh, puff, seedOffset = idx * 31)
        }

        barkMesh.recomputeSmoothNormalsAndTangents()
        canopyCoreMesh.recomputeSmoothNormalsAndTangents()
        leafTuftsMesh.normalizePresetNormalsAndTangents()

        val barkTextures = generateHandPaintedBarkMaps(textureSize)
        val canopyTextures = generateHandPaintedCanopyMaps(textureSize)
        val leafTuftPng = encodeRgbaToPng(generateHandPaintedLeafSprayRgba(textureSize), textureSize)

        return packTreeGlb(
            barkMesh = barkMesh,
            canopyMesh = canopyCoreMesh,
            tuftMesh = leafTuftsMesh,
            barkAlbedoPng = encodeRgbaToPng(barkTextures.first, textureSize),
            barkNormalPng = encodeRgbaToPng(barkTextures.second, textureSize),
            barkMrPng = encodeRgbaToPng(barkTextures.third, textureSize),
            canopyAlbedoPng = encodeRgbaToPng(canopyTextures.first, textureSize),
            canopyNormalPng = encodeRgbaToPng(canopyTextures.second, textureSize),
            canopyMrPng = encodeRgbaToPng(canopyTextures.third, textureSize),
            leafTuftAlbedoPng = leafTuftPng,
        )
    }

    /** Backwards-compatible alias kept so existing call sites continue compiling smoothly. */
    fun buildPineTreeGlb(textureSize: Int = 256): ByteBuffer = buildForestTreeGlb(textureSize)

    /**
     * Builds a grounded circular inspection turntable pad (top flat at y = 0.0)
     * so models reviewed in the Main Menu scene sit cleanly and catch real directional shadows.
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

    private fun buildSculptedTrunkAndRoots(mesh: MeshAccumulator) {
        val trunkRings = 16
        val trunkSegs = 24
        val trunkHeight = 2.38f
        val ringStarts = IntArray(trunkRings + 1)

        // Root toes match the sprawling, planted buttresses in the hand-painted reference
        val rootAngles = floatArrayOf(0.22f, 1.32f, 2.38f, 3.44f, 4.52f, 5.48f)

        for (ri in 0..trunkRings) {
            val tFromTop = ri.toFloat() / trunkRings.toFloat()
            val hFrac = 1.0f - tFromTop
            val y = hFrac * trunkHeight

            val bendX = sin(hFrac * 2.2f) * 0.055f
            val bendZ = cos(hFrac * 1.9f + 0.5f) * 0.04f - 0.04f * (1f - hFrac)

            // Taper gracefully through waist (~0.38m) then flare into the crown fork
            val waistRadius = lerp(0.42f, 0.31f, (hFrac / 0.72f).coerceIn(0f, 1f))
            val crownFlare = if (hFrac > 0.65f) ((hFrac - 0.65f) / 0.35f).pow(1.4f) * 0.14f else 0f
            val baseRootSwirl = exp(-((hFrac / 0.24f) * (hFrac / 0.24f)))

            ringStarts[ri] = mesh.positions.size / 3
            for (si in 0..trunkSegs) {
                val uFrac = si.toFloat() / trunkSegs.toFloat()
                val theta = uFrac * 2f * PI.toFloat()
                val cosT = cos(theta)
                val sinT = sin(theta)

                // 6 sweeping root buttresses flaring outward on flat y = 0 ground
                var maxLobe = 0f
                for (rAng in rootAngles) {
                    val dAng = wrapAngleDiff(theta - rAng)
                    val lobe = exp(-(dAng * dAng) / (0.28f * 0.28f))
                    if (lobe > maxLobe) maxLobe = lobe
                }
                val rootExtend = maxLobe * baseRootSwirl * 0.64f
                val barkFlute = sin(theta * 6f + hFrac * 3.8f) * 0.022f * (1f - hFrac * 0.4f)
                val radius = (waistRadius + crownFlare + rootExtend + barkFlute).coerceAtLeast(0.18f)

                val vx = bendX + cosT * radius
                val vz = bendZ + sinT * radius

                // Rich hand-painted AO: shaded under foliage fork, dark crevice grooves, warm sunlit mid-bark
                val groundAo = 0.68f + 0.32f * (hFrac * 3.5f).coerceIn(0f, 1f)
                val underCanopyShade = if (hFrac > 0.68f) lerp(1.0f, 0.64f, (hFrac - 0.68f) / 0.32f) else 1.0f
                val grooveAo = 0.90f + 0.10f * (barkFlute / 0.022f)
                val shade = groundAo * underCanopyShade * grooveAo

                mesh.addVertex(
                    x = vx, y = y, z = vz,
                    u = uFrac * 2.0f,
                    v = hFrac * 1.4f,
                    lr = srgbToLinear((1.00f * shade).coerceIn(0.08f, 1.0f)),
                    lg = srgbToLinear((0.92f * shade).coerceIn(0.06f, 1.0f)),
                    lb = srgbToLinear((0.84f * shade).coerceIn(0.05f, 1.0f)),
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

        // Top & bottom closed caps so trunk is watertight from any inspection angle
        val topRow = ringStarts[0]
        val topCenter = mesh.addVertex(0f, trunkHeight, 0f, 0.5f, 0.5f, 0.25f, 0.18f, 0.10f)
        for (si in 0 until trunkSegs) {
            mesh.addTriangle(topCenter, topRow + si + 1, topRow + si)
        }
        val bottomRow = ringStarts[trunkRings]
        val bottomCenter = mesh.addVertex(0f, 0f, 0f, 0.5f, 0.5f, 0.22f, 0.16f, 0.10f)
        for (si in 0 until trunkSegs) {
            mesh.addTriangle(bottomRow + si, bottomRow + si + 1, bottomCenter)
        }
    }

    private fun buildForkBranch(mesh: MeshAccumulator, target: BranchTarget) {
        val steps = 7
        val segs = 10
        val ringStarts = IntArray(steps + 1)

        val endX = cos(target.yawRad) * target.reach
        val endZ = sin(target.yawRad) * target.reach
        val dirY = target.endY - target.startY
        val totalLen = sqrt(endX * endX + dirY * dirY + endZ * endZ).coerceAtLeast(0.1f)
        val ux = endX / totalLen; val uy = dirY / totalLen; val uz = endZ / totalLen

        // Perpendicular basis around limb
        val rx = -sin(target.yawRad)
        val ry = 0f
        val rz = cos(target.yawRad)
        val bx = uy * rz - uz * ry
        val by = uz * rx - ux * rz
        val bz = ux * ry - uy * rx

        // Build from tip down to trunk socket so outward winding matches (a,b,c),(b,d,c)
        for (ri in 0..steps) {
            val tFromTip = ri.toFloat() / steps.toFloat()
            val alongFrac = 1.0f - tFromTip
            val archY = sin(alongFrac * PI.toFloat()) * 0.12f

            val cx = lerp(0.06f * cos(target.yawRad), endX, alongFrac)
            val cy = lerp(target.startY, target.endY, alongFrac) + archY
            val cz = lerp(0.06f * sin(target.yawRad), endZ, alongFrac)
            val rad = lerp(target.baseRadius * 1.15f, target.baseRadius * 0.42f, alongFrac)

            ringStarts[ri] = mesh.positions.size / 3
            for (si in 0..segs) {
                val uFrac = si.toFloat() / segs.toFloat()
                val theta = uFrac * 2f * PI.toFloat()
                val cT = cos(theta)
                val sT = sin(theta)

                val vx = cx + (rx * cT + bx * sT) * rad
                val vy = cy + (ry * cT + by * sT) * rad
                val vz = cz + (rz * cT + bz * sT) * rad

                val shade = lerp(0.86f, 0.56f, alongFrac)
                mesh.addVertex(
                    x = vx, y = vy, z = vz,
                    u = uFrac,
                    v = alongFrac * 1.6f,
                    lr = srgbToLinear(0.96f * shade),
                    lg = srgbToLinear(0.88f * shade),
                    lb = srgbToLinear(0.78f * shade),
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

    private fun addFoliagePuffVolume(mesh: MeshAccumulator, puff: FoliagePuff, seedOffset: Int) {
        val latSteps = 8
        val lonSteps = 14
        val ringStarts = IntArray(latSteps + 1)

        for (lat in 0..latSteps) {
            val vFrac = lat.toFloat() / latSteps.toFloat()
            val phi = vFrac * PI.toFloat()
            val sinP = sin(phi)
            val cosP = cos(phi)

            ringStarts[lat] = mesh.positions.size / 3
            for (lon in 0..lonSteps) {
                val uFrac = lon.toFloat() / lonSteps.toFloat()
                val theta = uFrac * 2f * PI.toFloat()
                val cosT = cos(theta)
                val sinT = sin(theta)

                // Organic hand-sculpted lumpiness (not a rigid smooth sphere)
                val nx = sinP * cosT
                val ny = cosP
                val nz = sinP * sinT
                val lump = 1.0f +
                    0.12f * sin(theta * 3f + seedOffset * 0.4f) * sinP +
                    0.09f * cos(phi * 4f - theta * 2f + seedOffset * 0.7f) * sinP

                // Flatten underside slightly like painted foliage pillows
                val ySquash = if (ny < 0f) 0.74f else 1.0f
                val vx = puff.cx + nx * puff.rx * lump
                val vy = puff.cy + ny * puff.ry * ySquash * lump
                val vz = puff.cz + nz * puff.rz * lump

                // Hand-painted vertical & crown lighting gradient baked in linear COLOR_0
                val upLight = (ny * 0.5f + 0.5f).coerceIn(0f, 1f)
                val shade = lerp(0.46f, 1.06f, (upLight * 0.65f + puff.sunBias * 0.35f).coerceIn(0f, 1f))
                val lr = srgbToLinear((0.86f * shade).coerceIn(0.06f, 1.0f))
                val lg = srgbToLinear((0.96f * shade).coerceIn(0.08f, 1.0f))
                val lb = srgbToLinear((0.72f * shade).coerceIn(0.04f, 1.0f))

                mesh.addVertex(
                    x = vx, y = vy, z = vz,
                    u = uFrac * 2.0f,
                    v = vFrac * 1.4f,
                    lr = lr, lg = lg, lb = lb,
                    tx = -sinT, ty = 0f, tz = cosT,
                )
            }
        }

        for (lat in 0 until latSteps) {
            val rowA = ringStarts[lat]
            val rowB = ringStarts[lat + 1]
            for (lon in 0 until lonSteps) {
                val a = rowA + lon
                val b = a + 1
                val c = rowB + lon
                val d = c + 1
                mesh.addTriangle(a, b, c)
                mesh.addTriangle(b, d, c)
            }
        }
    }

    /**
     * Scatters angled hand-painted alpha-cutout leaf cluster cards around the puff silhouette
     * using outward spherical canopy normals so leaf edges catch light cleanly without dark card seams.
     */
    private fun addPainterlyLeafTuftCards(mesh: MeshAccumulator, puff: FoliagePuff, seedOffset: Int) {
        val cardCount = 8
        for (i in 0 until cardCount) {
            val golden = (i + 0.5f) / cardCount.toFloat()
            val ny = lerp(-0.35f, 0.92f, golden)
            val rPlane = sqrt((1f - ny * ny).coerceAtLeast(0.02f))
            val theta = (i * 2.39996f) + seedOffset * 0.63f
            val nx = rPlane * cos(theta)
            val nz = rPlane * sin(theta)

            val anchorX = puff.cx + nx * puff.rx * 0.88f
            val anchorY = puff.cy + ny * puff.ry * (if (ny < 0f) 0.72f else 0.90f)
            val anchorZ = puff.cz + nz * puff.rz * 0.88f

            // Spherical crown normal shared across all corners of this tuft card
            val cLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.001f)
            val snx = nx / cLen
            val sny = (ny + 0.25f) / cLen
            val snz = nz / cLen

            // Card basis: tangent right & upward tilt
            val rx = -sin(theta)
            val rz = cos(theta)
            val upX = snx * 0.25f
            val upY = 0.94f
            val upZ = snz * 0.25f

            val halfW = 0.42f + (i % 3) * 0.05f
            val cardH = 0.50f + ((i + 1) % 2) * 0.08f

            val upLight = (ny * 0.5f + 0.5f).coerceIn(0f, 1f)
            val shade = lerp(0.56f, 1.08f, (upLight * 0.62f + puff.sunBias * 0.38f).coerceIn(0f, 1f))
            val lr = srgbToLinear((0.88f * shade).coerceIn(0.08f, 1.0f))
            val lg = srgbToLinear((0.98f * shade).coerceIn(0.10f, 1.0f))
            val lb = srgbToLinear((0.72f * shade).coerceIn(0.05f, 1.0f))

            // Primary fan quad
            addTuftQuad(
                mesh,
                anchorX, anchorY, anchorZ,
                rx * halfW, 0f, rz * halfW,
                upX * cardH, upY * cardH, upZ * cardH,
                snx, sny, snz,
                lr, lg, lb,
            )
            // Crossed perpendicular fan quad (75 deg) for lush 3D volume from all 360-deg orbit angles
            val rx2 = rx * 0.26f + snx * 0.96f
            val rz2 = rz * 0.26f + snz * 0.96f
            addTuftQuad(
                mesh,
                anchorX, anchorY, anchorZ,
                rx2 * halfW * 0.92f, 0.06f, rz2 * halfW * 0.92f,
                upX * cardH * 0.95f, upY * cardH * 0.95f, upZ * cardH * 0.95f,
                snx, sny, snz,
                lr, lg, lb,
            )
        }
    }

    private fun addTuftQuad(
        mesh: MeshAccumulator,
        cx: Float,
        cy: Float,
        cz: Float,
        hx: Float,
        hy: Float,
        hz: Float,
        ux: Float,
        uy: Float,
        uz: Float,
        nx: Float,
        ny: Float,
        nz: Float,
        lr: Float,
        lg: Float,
        lb: Float,
    ) {
        val baseOffsetY = -0.18f
        val v0 = mesh.addVertex(cx - hx, cy + baseOffsetY - hy, cz - hz, 0f, 1f, lr, lg, lb, nx, ny, nz, hx, hy, hz)
        val v1 = mesh.addVertex(cx + hx, cy + baseOffsetY + hy, cz + hz, 1f, 1f, lr, lg, lb, nx, ny, nz, hx, hy, hz)
        val v2 = mesh.addVertex(cx + hx + ux, cy + baseOffsetY + hy + uy, cz + hz + uz, 1f, 0f, lr, lg, lb, nx, ny, nz, hx, hy, hz)
        val v3 = mesh.addVertex(cx - hx + ux, cy + baseOffsetY - hy + uy, cz - hz + uz, 0f, 0f, lr, lg, lb, nx, ny, nz, hx, hy, hz)
        mesh.addTriangle(v0, v1, v2)
        mesh.addTriangle(v0, v2, v3)
    }

    /**
     * Hand-painted warm chocolate/chestnut bark with flowing brush striations and carved oval tree knots.
     */
    private fun generateHandPaintedBarkMaps(size: Int): Triple<ByteArray, ByteArray, ByteArray> {
        val count = size * size
        val hBuf = FloatArray(count)
        val alb = ByteArray(count * 4)
        val nrm = ByteArray(count * 4)
        val mr = ByteArray(count * 4)

        for (y in 0 until size) {
            val fy = y.toFloat() / size.toFloat()
            for (x in 0 until size) {
                val fx = x.toFloat() / size.toFloat()

                // Flowing hand-painted vertical bark strokes
                val flowWarp = periodicFbm(fx, fy, baseFreq = 4, octaves = 3)
                var groove = sin(fx * 2f * PI.toFloat() * 9f + flowWarp * 4.4f) * 0.5f + 0.5f
                val brushBands = periodicValueNoise(fx * 24f + flowWarp * 2.5f, fy * 6f, 24)
                val fineStroke = periodicValueNoise(fx * 48f, fy * 12f, 48)

                // Paint 2 stylistic oval wood knots wrapping softly around the mid-trunk
                val knot1 = evalBarkKnot(fx, fy, kx = 0.28f, ky = 0.44f, rx = 0.068f, ry = 0.125f)
                val knot2 = evalBarkKnot(fx, fy, kx = 0.72f, ky = 0.64f, rx = 0.058f, ry = 0.110f)
                val knotRing = max(knot1.first, knot2.first)
                val knotHollow = max(knot1.second, knot2.second)

                val ridge = (groove * 0.58f + brushBands * 0.30f + fineStroke * 0.12f).coerceIn(0f, 1f)
                val h = (ridge * 0.68f + knotRing * 0.42f - knotHollow * 0.55f).coerceIn(0f, 1f)
                val idx = y * size + x
                hBuf[idx] = h

                // Painterly gouache chestnut palette (warm umber darks -> golden cinnamon highlights)
                var r = lerp(0.24f, 0.58f, ridge)
                var g = lerp(0.13f, 0.34f, ridge)
                var b = lerp(0.07f, 0.18f, ridge)

                if (knotRing > 0.05f) {
                    r = lerp(r, 0.62f, knotRing * 0.65f)
                    g = lerp(g, 0.38f, knotRing * 0.65f)
                    b = lerp(b, 0.20f, knotRing * 0.65f)
                }
                if (knotHollow > 0.05f) {
                    r = lerp(r, 0.15f, knotHollow * 0.85f)
                    g = lerp(g, 0.08f, knotHollow * 0.85f)
                    b = lerp(b, 0.05f, knotHollow * 0.85f)
                }

                val p4 = idx * 4
                alb[p4] = (r * 255f).toInt().coerceIn(0, 255).toByte()
                alb[p4 + 1] = (g * 255f).toInt().coerceIn(0, 255).toByte()
                alb[p4 + 2] = (b * 255f).toInt().coerceIn(0, 255).toByte()
                alb[p4 + 3] = 255.toByte()

                // Strictly matte painted wood
                val rough = ((0.88f + (1f - ridge) * 0.09f).coerceIn(0.82f, 0.98f) * 255f).toInt()
                mr[p4] = 0; mr[p4 + 1] = rough.toByte(); mr[p4 + 2] = 0; mr[p4 + 3] = 255.toByte()
            }
        }

        computeWrappedNormalMap(hBuf, nrm, size, strength = 2.6f)
        return Triple(alb, nrm, mr)
    }

    /** Returns Pair(outerRaisedRim, darkInnerHollow) for hand-painted oval bark knots. */
    private fun evalBarkKnot(fx: Float, fy: Float, kx: Float, ky: Float, rx: Float, ry: Float): Pair<Float, Float> {
        var dx = abs(fx - kx)
        if (dx > 0.5f) dx = 1f - dx
        var dy = abs(fy - ky)
        if (dy > 0.5f) dy = 1f - dy
        val dist = hypot(dx / rx, dy / ry)
        val hollow = (1f - (dist / 0.52f)).coerceIn(0f, 1f).pow(1.5f)
        val rim = exp(-(((dist - 0.85f) / 0.28f) * ((dist - 0.85f) / 0.28f)))
        return Pair(rim, hollow)
    }

    /**
     * Hand-painted overlapping olive-moss leaf brushstroke texture for solid canopy puffs.
     */
    private fun generateHandPaintedCanopyMaps(size: Int): Triple<ByteArray, ByteArray, ByteArray> {
        val count = size * size
        val hBuf = FloatArray(count)
        val alb = ByteArray(count * 4)
        val nrm = ByteArray(count * 4)
        val mr = ByteArray(count * 4)

        // Base soft dark olive-forest wash
        for (i in 0 until count) {
            hBuf[i] = 0.25f
            val p4 = i * 4
            alb[p4] = 54
            alb[p4 + 1] = 68
            alb[p4 + 2] = 26
            alb[p4 + 3] = 255.toByte()
        }

        // Paint 220 layered broad gouache leaf petals wrapping seamlessly across UV edges
        val strokeCount = 220
        for (s in 0 until strokeCount) {
            val h0 = hash2(s * 7 + 1, 13)
            val h1 = hash2(s * 11 + 3, 29)
            val h2 = hash2(s * 17 + 5, 43)
            val h3 = hash2(s * 23 + 7, 59)

            val cx = h0
            val cy = h1
            val layerFrac = s.toFloat() / strokeCount.toFloat()
            val leafAngle = (h2 - 0.5f) * 1.45f + PI.toFloat() * 0.5f
            val leafLen = lerp(0.055f, 0.088f, h3)
            val leafWid = leafLen * 0.44f

            // Transition from deep moss olive underneath strokes to warm sunlit chartreuse on top strokes
            val tone = (layerFrac * 0.72f + h3 * 0.28f).coerceIn(0f, 1f)
            val baseR = lerp(0.24f, 0.58f, tone)
            val baseG = lerp(0.32f, 0.68f, tone)
            val baseB = lerp(0.10f, 0.22f, tone)

            paintPeriodicLeafStroke(
                alb = alb,
                hBuf = hBuf,
                size = size,
                cxNorm = cx,
                cyNorm = cy,
                angleRad = leafAngle,
                lenNorm = leafLen,
                widNorm = leafWid,
                r = baseR,
                g = baseG,
                b = baseB,
                heightLift = 0.28f + layerFrac * 0.68f,
                alphaSoft = false,
            )
        }

        for (i in 0 until count) {
            val p4 = i * 4
            val rough = (232 + ((hBuf[i] - 0.5f) * 14f).toInt()).coerceIn(212, 248)
            mr[p4] = 0; mr[p4 + 1] = rough.toByte(); mr[p4 + 2] = 0; mr[p4 + 3] = 255.toByte()
        }

        computeWrappedNormalMap(hBuf, nrm, size, strength = 1.6f)
        return Triple(alb, nrm, mr)
    }

    /**
     * Generates a crisp RGBA hand-painted botanical leaf-cluster cutout texture for alpha-masked cards.
     * RGB is pre-filled everywhere with painted olive pigment so mipmapping/bilinear filtering never shows black rims.
     */
    private fun generateHandPaintedLeafSprayRgba(size: Int): ByteArray {
        val count = size * size
        val alb = ByteArray(count * 4)
        val alphaMask = FloatArray(count)
        val hDummy = FloatArray(count)

        // Pre-fill rich olive RGB everywhere (alpha starts at 0)
        for (i in 0 until count) {
            val p4 = i * 4
            alb[p4] = 98
            alb[p4 + 1] = 118
            alb[p4 + 2] = 42
            alb[p4 + 3] = 0
        }

        // Compose an organic fan spray of 15 overlapping pointed hand-painted leaves
        val leafFan = listOf(
            floatArrayOf(0.50f, 0.80f, -1.57f, 0.28f, 0.11f, 0.25f),
            floatArrayOf(0.36f, 0.76f, -1.96f, 0.26f, 0.105f, 0.32f),
            floatArrayOf(0.64f, 0.76f, -1.18f, 0.26f, 0.105f, 0.34f),
            floatArrayOf(0.24f, 0.68f, -2.35f, 0.24f, 0.10f, 0.38f),
            floatArrayOf(0.76f, 0.68f, -0.78f, 0.24f, 0.10f, 0.40f),
            floatArrayOf(0.32f, 0.56f, -2.05f, 0.26f, 0.11f, 0.52f),
            floatArrayOf(0.68f, 0.56f, -1.08f, 0.26f, 0.11f, 0.55f),
            floatArrayOf(0.50f, 0.58f, -1.57f, 0.28f, 0.115f, 0.60f),
            floatArrayOf(0.22f, 0.46f, -2.42f, 0.22f, 0.095f, 0.64f),
            floatArrayOf(0.78f, 0.46f, -0.72f, 0.22f, 0.095f, 0.66f),
            floatArrayOf(0.38f, 0.40f, -1.85f, 0.25f, 0.105f, 0.78f),
            floatArrayOf(0.62f, 0.40f, -1.28f, 0.25f, 0.105f, 0.80f),
            floatArrayOf(0.50f, 0.34f, -1.57f, 0.25f, 0.11f, 0.90f),
            floatArrayOf(0.42f, 0.24f, -1.75f, 0.19f, 0.09f, 0.95f),
            floatArrayOf(0.58f, 0.24f, -1.38f, 0.19f, 0.09f, 0.98f),
        )

        for (spec in leafFan) {
            val tone = spec[5]
            paintLeafSprayPetal(
                alb = alb,
                alphaMask = alphaMask,
                hBuf = hDummy,
                size = size,
                cxNorm = spec[0],
                cyNorm = spec[1],
                angleRad = spec[2],
                lenNorm = spec[3],
                widNorm = spec[4],
                r = lerp(0.26f, 0.62f, tone),
                g = lerp(0.34f, 0.72f, tone),
                b = lerp(0.11f, 0.23f, tone),
            )
        }

        for (i in 0 until count) {
            alb[i * 4 + 3] = (alphaMask[i].coerceIn(0f, 1f) * 255f).toInt().toByte()
        }
        return alb
    }

    private fun paintPeriodicLeafStroke(
        alb: ByteArray,
        hBuf: FloatArray,
        size: Int,
        cxNorm: Float,
        cyNorm: Float,
        angleRad: Float,
        lenNorm: Float,
        widNorm: Float,
        r: Float,
        g: Float,
        b: Float,
        heightLift: Float,
        alphaSoft: Boolean,
    ) {
        val cosA = cos(angleRad)
        val sinA = sin(angleRad)
        val halfSpanPx = ((max(lenNorm, widNorm) * 1.15f) * size).toInt().coerceAtLeast(3)
        val cxPx = (cxNorm * size).toInt()
        val cyPx = (cyNorm * size).toInt()

        for (dy in -halfSpanPx..halfSpanPx) {
            val py = ((cyPx + dy) % size + size) % size
            val vy = dy.toFloat() / size.toFloat()
            for (dx in -halfSpanPx..halfSpanPx) {
                val px = ((cxPx + dx) % size + size) % size
                val vx = dx.toFloat() / size.toFloat()

                val u = (vx * cosA + vy * sinA) / lenNorm
                val v = (-vx * sinA + vy * cosA) / widNorm
                // Tapered pointed leaf almond silhouette
                val taper = (1f - u * u * 0.55f).coerceAtLeast(0.12f)
                val distSq = u * u + (v / taper) * (v / taper)
                if (distSq <= 1.0f) {
                    val idx = py * size + px
                    val p4 = idx * 4
                    // Subtle painted midrib & brighter tip gradient along u
                    val tipHighlight = ((u + 1f) * 0.5f).coerceIn(0f, 1f)
                    val edgeDark = if (distSq > 0.72f) 0.84f else 1.0f
                    val boost = (0.86f + tipHighlight * 0.24f) * edgeDark
                    val blend = if (alphaSoft) (1f - distSq).coerceIn(0.35f, 1f) else 1f
                    val nr = (r * boost * 255f).coerceIn(0f, 255f)
                    val ng = (g * boost * 255f).coerceIn(0f, 255f)
                    val nb = (b * boost * 255f).coerceIn(0f, 255f)

                    alb[p4] = lerp((alb[p4].toInt() and 0xFF).toFloat(), nr, blend).toInt().toByte()
                    alb[p4 + 1] = lerp((alb[p4 + 1].toInt() and 0xFF).toFloat(), ng, blend).toInt().toByte()
                    alb[p4 + 2] = lerp((alb[p4 + 2].toInt() and 0xFF).toFloat(), nb, blend).toInt().toByte()
                    hBuf[idx] = max(hBuf[idx], heightLift * (1f - distSq * 0.35f))
                }
            }
        }
    }

    private fun paintLeafSprayPetal(
        alb: ByteArray,
        alphaMask: FloatArray,
        hBuf: FloatArray,
        size: Int,
        cxNorm: Float,
        cyNorm: Float,
        angleRad: Float,
        lenNorm: Float,
        widNorm: Float,
        r: Float,
        g: Float,
        b: Float,
    ) {
        val cosA = cos(angleRad)
        val sinA = sin(angleRad)
        val halfSpanPx = ((max(lenNorm, widNorm) * 1.15f) * size).toInt().coerceAtLeast(3)
        val cxPx = (cxNorm * size).toInt()
        val cyPx = (cyNorm * size).toInt()

        for (dy in -halfSpanPx..halfSpanPx) {
            val py = cyPx + dy
            if (py !in 0 until size) continue
            val vy = dy.toFloat() / size.toFloat()
            for (dx in -halfSpanPx..halfSpanPx) {
                val px = cxPx + dx
                if (px !in 0 until size) continue
                val vx = dx.toFloat() / size.toFloat()

                val u = (vx * cosA + vy * sinA) / lenNorm
                val v = (-vx * sinA + vy * cosA) / widNorm
                val taper = (1f - abs(u) * 0.65f).coerceAtLeast(0.15f)
                val distSq = u * u + (v / taper) * (v / taper)
                if (distSq <= 1.0f) {
                    val idx = py * size + px
                    val p4 = idx * 4
                    val tipGrad = ((u + 1f) * 0.5f).coerceIn(0f, 1f)
                    val rimAo = if (distSq > 0.78f) 0.88f else 1.0f
                    val mult = (0.85f + tipGrad * 0.28f) * rimAo

                    alb[p4] = (r * mult * 255f).toInt().coerceIn(0, 255).toByte()
                    alb[p4 + 1] = (g * mult * 255f).toInt().coerceIn(0, 255).toByte()
                    alb[p4 + 2] = (b * mult * 255f).toInt().coerceIn(0, 255).toByte()
                    alphaMask[idx] = 1.0f
                    hBuf[idx] = max(hBuf[idx], 1f - distSq * 0.4f)
                }
            }
        }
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
            add(Pair(barkAlbedoPng, null))   // bv 18
            add(Pair(barkNormalPng, null))   // bv 19
            add(Pair(barkMrPng, null))       // bv 20
            add(Pair(canopyAlbedoPng, null)) // bv 21
            add(Pair(canopyNormalPng, null)) // bv 22
            add(Pair(canopyMrPng, null))     // bv 23
            add(Pair(leafTuftAlbedoPng, null)) // bv 24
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
                            .put("wrapS", 33071) // CLAMP_TO_EDGE for cutout tufts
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
                            put("normalTexture", JSONObject().put("index", 4).put("scale", 0.45))
                        },
                    )
                    .put(
                        JSONObject().apply {
                            put("name", "TreeLeafTuftMat")
                            put("alphaMode", "MASK")
                            put("alphaCutoff", 0.45)
                            put("doubleSided", true)
                            put(
                                "pbrMetallicRoughness",
                                JSONObject().apply {
                                    put("baseColorTexture", JSONObject().put("index", 6))
                                    put("metallicFactor", 0.0)
                                    put("roughnessFactor", 0.92)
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
            put(
                "accessors",
                JSONArray().apply { putMeshAccessors(this, mesh, baseIdx = 0) },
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

    private fun wrapAngleDiff(raw: Float): Float {
        var d = raw % (2f * PI.toFloat())
        if (d > PI.toFloat()) d -= 2f * PI.toFloat()
        if (d < -PI.toFloat()) d += 2f * PI.toFloat()
        return d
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
