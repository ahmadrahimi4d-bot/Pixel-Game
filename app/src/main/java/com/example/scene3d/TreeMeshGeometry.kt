package com.example.scene3d

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

internal data class TreeVec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: TreeVec3) = TreeVec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: TreeVec3) = TreeVec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = TreeVec3(x * s, y * s, z * s)
    fun len(): Float = sqrt(x * x + y * y + z * z)
    fun norm(): TreeVec3 {
        val l = len()
        return if (l < 1e-6f) TreeVec3(0f, 1f, 0f) else TreeVec3(x / l, y / l, z / l)
    }
    fun dot(o: TreeVec3): Float = x * o.x + y * o.y + z * o.z
    fun cross(o: TreeVec3) = TreeVec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x,
    )
}

internal class TreeMeshAccumulator {
    val positions = ArrayList<Float>(12288)
    val normals = ArrayList<Float>(12288)
    val tangents = ArrayList<Float>(16384)
    val uvs = ArrayList<Float>(8192)
    val colors = ArrayList<Float>(16384)
    val indices = ArrayList<Int>(24576)

    var minX = Float.POSITIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var minZ = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    var maxZ = Float.NEGATIVE_INFINITY

    val vertexCount: Int get() = positions.size / 3

    fun addVertex(
        px: Float, py: Float, pz: Float,
        nx: Float, ny: Float, nz: Float,
        tx: Float, ty: Float, tz: Float, tSign: Float,
        u: Float, v: Float,
        cr: Float, cg: Float, cb: Float, ca: Float = 1f,
    ): Int {
        val idx = vertexCount
        positions.add(px); positions.add(py); positions.add(pz)
        val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-6f)
        normals.add(nx / nLen); normals.add(ny / nLen); normals.add(nz / nLen)
        val tLen = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(1e-6f)
        tangents.add(tx / tLen); tangents.add(ty / tLen); tangents.add(tz / tLen); tangents.add(tSign)
        uvs.add(u); uvs.add(v)
        colors.add(cr.coerceIn(0f, 1.3f))
        colors.add(cg.coerceIn(0f, 1.3f))
        colors.add(cb.coerceIn(0f, 1.3f))
        colors.add(ca.coerceIn(0f, 1f))
        if (px < minX) minX = px; if (py < minY) minY = py; if (pz < minZ) minZ = pz
        if (px > maxX) maxX = px; if (py > maxY) maxY = py; if (pz > maxZ) maxZ = pz
        return idx
    }

    fun addTri(a: Int, b: Int, c: Int) {
        indices.add(a); indices.add(b); indices.add(c)
    }

    fun addQuad(a: Int, b: Int, c: Int, d: Int) {
        indices.add(a); indices.add(b); indices.add(c)
        indices.add(a); indices.add(c); indices.add(d)
    }

    fun finalizeBounds() {
        if (vertexCount == 0) {
            minX = 0f; minY = 0f; minZ = 0f
            maxX = 0f; maxY = 0f; maxZ = 0f
        }
    }
}

internal data class TreeLimbSpec(
    val p0: TreeVec3,
    val p1: TreeVec3,
    val p2: TreeVec3,
    val p3: TreeVec3,
    val rStart: Float,
    val rEnd: Float,
    val rings: Int,
    val sides: Int,
    val uvRepeatU: Float = 1.0f,
    val vScale: Float = 0.85f,
    val vOffset: Float = 0f,
    val fluteAmp: Float = 0.04f,
    val fluteCount: Int = 5,
    val fluteTwist: Float = 0.85f,
    val flareBase: Float = 0f,
    val baseColor: TreeVec3 = TreeVec3(1f, 1f, 1f),
    val tipColor: TreeVec3 = TreeVec3(1f, 1f, 1f),
    val groundMossTint: TreeVec3? = null,
    val groundMossHeight: Float = 0.25f,
    val squashY: Float = 1f,
    val closeBase: Boolean = false,
    val closeTip: Boolean = true,
    val tipShade: Float = 0.96f,
    val hollowCenter: TreeVec3? = null,
    val hollowDir: TreeVec3? = null,
    val hollowRadius: Float = 0.16f,
    val knotA: TreeVec3? = null,
    val knotB: TreeVec3? = null,
    val knotRadius: Float = 0.13f,
    val radiusProfile: ((t: Float) -> Float)? = null,
)

internal data class CanopyLobeSpec(
    val center: TreeVec3,
    val rx: Float,
    val ry: Float,
    val rz: Float,
    val seed: Int,
    val topColor: TreeVec3,
    val midColor: TreeVec3,
    val bottomColor: TreeVec3,
    val latSegs: Int = 14,
    val lonSegs: Int = 18,
    val scallopAmp: Float = 0.085f,
    val flattenBottom: Float = 0.18f,
    val uvScale: Float = 0.92f,
    val fringeCount: Int = 7,
    val fringeScale: Float = 0.56f,
)

internal object TreeMeshGeometry {

    fun srgbToLin(c: Float): Float = c.coerceIn(0f, 1f).pow(2.2f)

    fun colorSrgb(r: Float, g: Float, b: Float): TreeVec3 =
        TreeVec3(srgbToLin(r), srgbToLin(g), srgbToLin(b))

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun lerpVec(a: TreeVec3, b: TreeVec3, t: Float): TreeVec3 =
        TreeVec3(lerp(a.x, b.x, t), lerp(a.y, b.y, t), lerp(a.z, b.z, t))

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun evalBezier(p0: TreeVec3, p1: TreeVec3, p2: TreeVec3, p3: TreeVec3, t: Float): TreeVec3 {
        val u = 1f - t
        val u2 = u * u
        val u3 = u2 * u
        val t2 = t * t
        val t3 = t2 * t
        return p0 * u3 + p1 * (3f * u2 * t) + p2 * (3f * u * t2) + p3 * t3
    }

    fun evalBezierDeriv(p0: TreeVec3, p1: TreeVec3, p2: TreeVec3, p3: TreeVec3, t: Float): TreeVec3 {
        val u = 1f - t
        return (p1 - p0) * (3f * u * u) + (p2 - p1) * (6f * u * t) + (p3 - p2) * (3f * t * t)
    }

    /**
     * Sweeps a continuous sculpted cubic Bezier tube using Parallel Transport (Bishop frame)
     * with right-handed bitangent `b = r x T` so tubes never twist, pinch, or turn inside-out.
     * Supports optional trunk fluting, buttress skirt flare, sculpted knots, and dark tree hollow.
     */
    fun addSculptedLimb(mesh: TreeMeshAccumulator, spec: TreeLimbSpec) {
        val ringStarts = IntArray(spec.rings + 1)
        val ringCenters = Array(spec.rings + 1) { TreeVec3(0f, 0f, 0f) }
        val twoPi = (2.0 * PI).toFloat()

        var prevT = evalBezierDeriv(spec.p0, spec.p1, spec.p2, spec.p3, 0f).norm()
        val initHint = if (abs(prevT.x) < 0.85f) TreeVec3(1f, 0f, 0f) else TreeVec3(0f, 0f, 1f)
        var rAxis = (initHint - prevT * initHint.dot(prevT)).norm()
        // Keep right-handed outward winding: b = r x T
        var bAxis = rAxis.cross(prevT).norm()

        var arcLen = 0f
        var prevCenter = spec.p0

        for (i in 0..spec.rings) {
            val t = i.toFloat() / spec.rings.toFloat()
            val center = evalBezier(spec.p0, spec.p1, spec.p2, spec.p3, t)
            ringCenters[i] = center
            if (i > 0) {
                arcLen += (center - prevCenter).len()
                prevCenter = center
            }

            val tangent = evalBezierDeriv(spec.p0, spec.p1, spec.p2, spec.p3, t).norm()
            if (i > 0) {
                // Parallel transport previous normal axis onto new tangent plane
                val projected = rAxis - tangent * rAxis.dot(tangent)
                rAxis = if (projected.len() < 1e-4f) {
                    val alt = if (abs(tangent.x) < 0.8f) TreeVec3(1f, 0f, 0f) else TreeVec3(0f, 0f, 1f)
                    (alt - tangent * alt.dot(tangent)).norm()
                } else {
                    projected.norm()
                }
                bAxis = rAxis.cross(tangent).norm()
            }

            val baseR = spec.radiusProfile?.invoke(t) ?: lerp(spec.rStart, spec.rEnd, t)
            val flare = if (spec.flareBase > 0f) {
                val ft = (1f - t / 0.42f).coerceIn(0f, 1f)
                spec.flareBase * ft * ft * (3f - 2f * ft)
            } else 0f

            val baseTint = lerpVec(spec.baseColor, spec.tipColor, t)
            val vCoord = spec.vOffset + arcLen * spec.vScale
            ringStarts[i] = mesh.vertexCount

            for (j in 0..spec.sides) {
                val uFrac = j.toFloat() / spec.sides.toFloat()
                val theta = uFrac * twoPi
                val cosT = cos(theta)
                val sinT = sin(theta)

                val radialUnit = (rAxis * cosT + bAxis * sinT).norm()
                // Organic trunk flutes growing stronger toward the base
                val fluteFade = lerp(1.0f, 0.35f, t)
                val fluteWave = sin(theta * spec.fluteCount + t * spec.fluteTwist) * 0.65f +
                    cos(theta * (spec.fluteCount + 2) - t * spec.fluteTwist * 0.7f) * 0.35f
                val fluteMul = 1f + spec.fluteAmp * fluteFade * fluteWave

                // Subtle oval squash for wide grounded buttress roots
                val localR = rAxis * cosT
                val localB = bAxis * sinT
                var radOffset = (localR + localB) * (baseR * fluteMul + flare)
                if (spec.squashY != 1f) {
                    val yComp = radOffset.y * spec.squashY
                    radOffset = TreeVec3(radOffset.x, yComp, radOffset.z)
                }

                var pos = center + radOffset
                var shadeR = baseTint.x
                var shadeG = baseTint.y
                var shadeB = baseTint.z
                var normal = radialUnit

                // Subtle ridge crest highlighting + gentle valley AO (never crushed to black)
                val ridgeShade = lerp(0.90f, 1.07f, (fluteWave * 0.5f + 0.5f))
                shadeR *= ridgeShade; shadeG *= ridgeShade; shadeB *= ridgeShade

                // Smooth mossy ground-collar tint near y = 0 (applied BEFORE knots/hollow so dark cavities stay crisp!)
                if (spec.groundMossTint != null && pos.y < spec.groundMossHeight) {
                    val mFrac = (1f - (pos.y / spec.groundMossHeight).coerceIn(0f, 1f)).pow(1.4f)
                    val upBias = (normal.y * 0.5f + 0.5f).coerceIn(0.25f, 1f)
                    val blend = mFrac * 0.48f * upBias
                    shadeR = lerp(shadeR, spec.groundMossTint.x, blend)
                    shadeG = lerp(shadeG, spec.groundMossTint.y, blend)
                    shadeB = lerp(shadeB, spec.groundMossTint.z, blend)
                }

                // Sculpted oval oak knots (warm bark rim + dark recessed core)
                val knots = listOfNotNull(spec.knotA, spec.knotB)
                for (kCenter in knots) {
                    val dVec = pos - kCenter
                    val dist = sqrt(dVec.x * dVec.x + (dVec.y * 0.65f).pow(2) + dVec.z * dVec.z)
                    if (dist < spec.knotRadius) {
                        val uK = dist / spec.knotRadius
                        val rim = smoothstep(0.35f, 0.72f, uK) * (1f - smoothstep(0.72f, 1.0f, uK))
                        val pit = (1f - smoothstep(0.0f, 0.62f, uK))
                        pos += radialUnit * (rim * 0.042f - pit * 0.046f)
                        val dark = lerp(1f, 0.22f, pit)
                        val hi = lerp(1f, 1.15f, rim)
                        shadeR *= dark * hi; shadeG *= dark * hi; shadeB *= dark * hi
                    }
                }

                // Sculpted gnarled ancient tree hollow cavity (prominent dark core + sculpted bark lip)
                if (spec.hollowCenter != null && spec.hollowDir != null) {
                    val hDir = spec.hollowDir.norm()
                    if (radialUnit.dot(hDir) > 0.02f) {
                        val dVec = pos - spec.hollowCenter
                        val dist = sqrt(dVec.x * dVec.x + (dVec.y * 0.58f).pow(2) + dVec.z * dVec.z)
                        if (dist < spec.hollowRadius * 1.55f) {
                            val uH = dist / spec.hollowRadius
                            val lip = smoothstep(0.60f, 1.00f, uH) * (1f - smoothstep(1.00f, 1.55f, uH))
                            val hole = 1f - smoothstep(0.0f, 0.92f, uH)
                            pos += radialUnit * (lip * 0.092f - hole * 0.22f)
                            val dark = lerp(1f, 0.09f, hole)
                            val lipHi = lerp(1f, 1.18f, lip)
                            shadeR *= dark * lipHi; shadeG *= dark * lipHi; shadeB *= dark * lipHi
                            if (hole > 0.25f) {
                                normal = lerpVec(normal, hDir * -0.5f + TreeVec3(0f, 0.25f, 0f), hole * 0.65f).norm()
                            }
                        }
                    }
                }

                // Soft vertical warm-sky lighting bounce (never crushed under Filament shadows)
                val upLift = lerp(0.84f, 1.08f, (normal.y * 0.5f + 0.5f))
                shadeR *= upLift; shadeG *= upLift; shadeB *= upLift
                if (i == spec.rings) {
                    shadeR *= spec.tipShade; shadeG *= spec.tipShade; shadeB *= spec.tipShade
                }

                val tan = (bAxis * cosT - rAxis * sinT).norm()
                val uCoord = uFrac * spec.uvRepeatU
                mesh.addVertex(
                    pos.x, pos.y, pos.z,
                    normal.x, normal.y, normal.z,
                    tan.x, tan.y, tan.z, 1f,
                    uCoord, vCoord,
                    shadeR, shadeG, shadeB,
                )
            }
        }

        for (i in 0 until spec.rings) {
            val row0 = ringStarts[i]
            val row1 = ringStarts[i + 1]
            for (j in 0 until spec.sides) {
                val a = row0 + j
                val b = row0 + j + 1
                val c = row1 + j + 1
                val d = row1 + j
                mesh.addQuad(a, d, c, b)
            }
        }

        if (spec.closeBase) {
            val c0 = ringCenters[0]
            val n0 = (evalBezierDeriv(spec.p0, spec.p1, spec.p2, spec.p3, 0f).norm()) * -1f
            val centerIdx = mesh.addVertex(
                c0.x, c0.y, c0.z,
                n0.x, n0.y, n0.z,
                rAxis.x, rAxis.y, rAxis.z, 1f,
                0.5f, 0.5f,
                spec.baseColor.x * 0.72f, spec.baseColor.y * 0.72f, spec.baseColor.z * 0.72f,
            )
            val row0 = ringStarts[0]
            for (j in 0 until spec.sides) {
                mesh.addTri(centerIdx, row0 + j + 1, row0 + j)
            }
        }
        if (spec.closeTip) {
            val cEnd = ringCenters[spec.rings]
            val nEnd = evalBezierDeriv(spec.p0, spec.p1, spec.p2, spec.p3, 1f).norm()
            val centerIdx = mesh.addVertex(
                cEnd.x, cEnd.y, cEnd.z,
                nEnd.x, nEnd.y, nEnd.z,
                rAxis.x, rAxis.y, rAxis.z, 1f,
                0.5f, 0.5f,
                spec.tipColor.x * spec.tipShade, spec.tipColor.y * spec.tipShade, spec.tipColor.z * spec.tipShade,
            )
            val rowN = ringStarts[spec.rings]
            for (j in 0 until spec.sides) {
                mesh.addTri(centerIdx, rowN + j, rowN + j + 1)
            }
        }
    }

    /**
     * Sweeps a plump, organic, ground-hugging root buttress that emerges seamlessly from inside
     * the trunk skirt, arches gently over the soil, and tapers softly flat into `y = 0` with zero peg spikes.
     */
    fun addGroundedButtressRoot(
        mesh: TreeMeshAccumulator,
        angleRad: Float,
        startY: Float,
        startDist: Float,
        reachDist: Float,
        rStart: Float,
        rEnd: Float,
        bendAngleDeg: Float = 0f,
        archHeight: Float = 0.14f,
        squashY: Float = 0.72f,
        mossTint: TreeVec3? = null,
        baseColor: TreeVec3 = TreeVec3(1f, 1f, 1f),
    ) {
        val dirX = cos(angleRad)
        val dirZ = sin(angleRad)
        val bendRad = Math.toRadians(bendAngleDeg.toDouble()).toFloat()
        val endAngle = angleRad + bendRad
        val endX = cos(endAngle)
        val endZ = sin(endAngle)
        val midAngle = angleRad + bendRad * 0.45f
        val midX = cos(midAngle)
        val midZ = sin(midAngle)

        val p0 = TreeVec3(dirX * startDist, startY, dirZ * startDist)
        // Smooth organic sweeping skirt curving quickly along the flat ground with rounded paw tip
        val p1 = TreeVec3(
            midX * lerp(startDist, reachDist, 0.26f),
            (startY * 0.44f).coerceAtLeast(0.06f),
            midZ * lerp(startDist, reachDist, 0.26f),
        )
        val p2 = TreeVec3(
            endX * lerp(startDist, reachDist, 0.66f),
            0.055f + archHeight * 0.25f,
            endZ * lerp(startDist, reachDist, 0.66f),
        )
        val p3 = TreeVec3(endX * reachDist, -0.055f, endZ * reachDist)

        addSculptedLimb(
            mesh,
            TreeLimbSpec(
                p0 = p0,
                p1 = p1,
                p2 = p2,
                p3 = p3,
                rStart = rStart,
                rEnd = rEnd,
                rings = 14,
                sides = 12,
                uvRepeatU = 1.0f,
                vScale = 0.85f,
                fluteAmp = 0.05f,
                fluteCount = 4,
                fluteTwist = 0.35f,
                baseColor = baseColor,
                tipColor = baseColor * 0.92f,
                groundMossTint = mossTint,
                groundMossHeight = 0.22f,
                squashY = squashY,
                closeBase = false,
                closeTip = true,
                tipShade = 0.86f,
                radiusProfile = { t ->
                    val body = lerp(rStart, rEnd, t.pow(0.88f))
                    val tipRound = if (t > 0.78f) sqrt((1f - ((t - 0.78f) / 0.22f)).coerceIn(0f, 1f)) else 1f
                    (body * tipRound).coerceAtLeast(0.020f)
                },
            ),
        )
    }

    /**
     * Adds small rounded painted pebbles seated firmly into the earth around oak root collars.
     */
    fun addSoilPebble(
        mesh: TreeMeshAccumulator,
        center: TreeVec3,
        rx: Float,
        ry: Float,
        rz: Float,
        yawRad: Float,
        color: TreeVec3,
    ) {
        val lat = 5
        val lon = 8
        val start = mesh.vertexCount
        val cy = cos(yawRad)
        val sy = sin(yawRad)
        for (i in 0..lat) {
            val v = i.toFloat() / lat.toFloat()
            val phi = v * PI.toFloat()
            val sp = sin(phi)
            val cp = cos(phi)
            for (j in 0..lon) {
                val u = j.toFloat() / lon.toFloat()
                val th = u * 2f * PI.toFloat()
                val lx = sp * cos(th) * rx
                val ly = (cp * ry).coerceAtLeast(-ry * 0.45f)
                val lz = sp * sin(th) * rz
                val wx = center.x + lx * cy - lz * sy
                val wy = center.y + ly
                val wz = center.z + lx * sy + lz * cy
                val nx = lx / rx
                val ny = (cp + 0.35f)
                val nz = lz / rz
                val shade = lerp(0.78f, 1.08f, (cp * 0.5f + 0.5f))
                mesh.addVertex(
                    wx, wy, wz,
                    nx * cy - nz * sy, ny, nx * sy + nz * cy,
                    -sin(th) * cy - cos(th) * sy, 0f, -sin(th) * sy + cos(th) * cy, 1f,
                    u * 0.35f, v * 0.35f,
                    color.x * shade, color.y * shade, color.z * shade,
                )
            }
        }
        val stride = lon + 1
        for (i in 0 until lat) {
            for (j in 0 until lon) {
                val a = start + i * stride + j
                val b = start + i * stride + j + 1
                val c = start + (i + 1) * stride + j + 1
                val d = start + (i + 1) * stride + j
                mesh.addQuad(a, b, c, d)
            }
        }
    }

    /**
     * Builds a plush, scalloped, hand-painted billowing foliage cloud lobe (NOT spiky rosettes!)
     * paired with sparse broad silhouette fringe cards whose normals match the parent cloud.
     */
    fun addPlushCanopyLobe(
        canopyMesh: TreeMeshAccumulator,
        tuftMesh: TreeMeshAccumulator,
        spec: CanopyLobeSpec,
        treeCenter: TreeVec3 = TreeVec3(0f, spec.center.y, 0f),
    ) {
        val rng = Random(spec.seed)
        val p1 = rng.nextFloat() * 6.28f
        val p2 = rng.nextFloat() * 6.28f
        val p3 = rng.nextFloat() * 6.28f
        val start = canopyMesh.vertexCount

        for (i in 0..spec.latSegs) {
            val v = i.toFloat() / spec.latSegs.toFloat()
            val phi = v * PI.toFloat()
            val sinP = sin(phi)
            val cosP = cos(phi)
            for (j in 0..spec.lonSegs) {
                val u = j.toFloat() / spec.lonSegs.toFloat()
                val th = u * 2f * PI.toFloat()
                val cosT = cos(th)
                val sinT = sin(th)

                val dx = sinP * cosT
                val dy = cosP
                val dz = sinP * sinT

                // Broad soft billowing cloud puffs (low-frequency harmonics only — never noisy spikes!)
                val puffWave =
                    sin(th * 3f + p1) * sinP * 0.48f +
                        cos(phi * 3f + th * 2f + p2) * 0.32f +
                        sin(th * 5f - phi * 2f + p3) * sinP * 0.20f
                val rMod = 1f + spec.scallopAmp * puffWave
                val bottomFlat = if (dy < 0f) 1f - spec.flattenBottom * (-dy) else 1f + 0.04f * dy

                val px = spec.center.x + dx * spec.rx * rMod
                val py = spec.center.y + dy * spec.ry * rMod * bottomFlat
                val pz = spec.center.z + dz * spec.rz * rMod

                // Blended painterly normal (softened upward like stylized gouache canopies!)
                val rawN = TreeVec3(dx / spec.rx, dy / spec.ry + 0.22f, dz / spec.rz).norm()
                val outFromTree = TreeVec3(px - treeCenter.x, (py - treeCenter.y) * 0.55f + 0.4f, pz - treeCenter.z).norm()
                val softN = lerpVec(rawN, outFromTree, 0.36f).norm()
                val tan = TreeVec3(-sinT, 0f, cosT).norm()

                // Luminous 3-band gouache color gradient (top sunlit, mid lush, bottom soft shaded sage)
                val h = ((softN.y * 0.72f + dy * 0.28f) * 0.5f + 0.5f).coerceIn(0f, 1f)
                val baseCol = if (h > 0.50f) {
                    lerpVec(spec.midColor, spec.topColor, ((h - 0.50f) / 0.50f).pow(0.85f))
                } else {
                    lerpVec(spec.bottomColor, spec.midColor, (h / 0.50f).pow(0.95f))
                }
                // Gentle sunlit lobe variation (never dark black cavities)
                val puffShade = lerp(0.91f, 1.07f, puffWave * 0.5f + 0.5f)
                canopyMesh.addVertex(
                    px, py, pz,
                    softN.x, softN.y, softN.z,
                    tan.x, tan.y, tan.z, 1f,
                    u * spec.uvScale * 2f + p1 * 0.1f,
                    v * spec.uvScale * 1.4f + p2 * 0.1f,
                    baseCol.x * puffShade, baseCol.y * puffShade, baseCol.z * puffShade,
                )
            }
        }

        val stride = spec.lonSegs + 1
        for (i in 0 until spec.latSegs) {
            for (j in 0 until spec.lonSegs) {
                val a = start + i * stride + j
                val b = start + i * stride + j + 1
                val c = start + (i + 1) * stride + j + 1
                val d = start + (i + 1) * stride + j
                canopyMesh.addQuad(a, b, c, d)
            }
        }

        // Lush broad scalloped leaf-tuft fringe cards seated RIGHT OUTSIDE the cloud surface
        // breaking every smooth oval rim into hand-painted feathery leaf clusters!
        if (spec.fringeCount > 0) {
            val goldenAngle = 2.399963f
            for (k in 0 until spec.fringeCount) {
                val frac = (k + 0.5f) / spec.fringeCount.toFloat()
                val th = k * goldenAngle + p1
                // Cover lower skirt, outer equator, and crown crest thoroughly
                val elev = lerp(-0.56f, 0.88f, frac) + (rng.nextFloat() - 0.5f) * 0.14f
                val cosE = cos(elev)
                val sinE = sin(elev)
                val dir = TreeVec3(cosE * cos(th), sinE, cosE * sin(th)).norm()
                val push = lerp(0.985f, 1.015f, rng.nextFloat())
                val anchor = TreeVec3(
                    spec.center.x + dir.x * spec.rx * push,
                    spec.center.y + dir.y * spec.ry * (push - 0.01f),
                    spec.center.z + dir.z * spec.rz * push,
                )
                val cardW = spec.fringeScale * lerp(0.92f, 1.16f, rng.nextFloat())
                val cardH = cardW * lerp(0.78f, 0.94f, rng.nextFloat())

                // Smoothly matched normal & vertex color so card blends seamlessly into the cloud
                val cardN = (dir * 0.72f + TreeVec3(0f, 0.46f, 0f)).norm()
                val h = (cardN.y * 0.5f + 0.5f).coerceIn(0f, 1f)
                val col = if (h > 0.48f) {
                    lerpVec(spec.midColor, spec.topColor, ((h - 0.48f) / 0.52f).pow(0.85f))
                } else {
                    lerpVec(spec.bottomColor, spec.midColor, (h / 0.48f).pow(0.95f))
                }
                addSoftLeafFringeCard(tuftMesh, anchor, dir, cardN, cardW, cardH, col, (rng.nextFloat() - 0.5f) * 0.55f)
            }
        }
    }

    /**
     * Adds a gently bowed 2x2 fan-leaf alpha card aligned tangentially to the lobe surface,
     * borrowing the parent cloud's smooth outward normal so it integrates as hand-painted brushwork.
     */
    private fun addSoftLeafFringeCard(
        mesh: TreeMeshAccumulator,
        anchor: TreeVec3,
        outDir: TreeVec3,
        smoothNormal: TreeVec3,
        width: Float,
        height: Float,
        color: TreeVec3,
        rollRad: Float,
    ) {
        val upHint = if (abs(outDir.y) < 0.85f) TreeVec3(0f, 1f, 0f) else TreeVec3(1f, 0f, 0f)
        val right0 = upHint.cross(outDir).norm()
        val up0 = outDir.cross(right0).norm()
        val cr = cos(rollRad)
        val sr = sin(rollRad)
        val right = (right0 * cr + up0 * sr).norm()
        val up = (up0 * cr - right0 * sr).norm()

        val start = mesh.vertexCount
        for (iy in 0..2) {
            val v = iy.toFloat() / 2f
            val yOff = (v - 0.40f) * height
            for (ix in 0..2) {
                val u = ix.toFloat() / 2f
                val xOff = (u - 0.5f) * width
                // Soft pillowy outward dome puff hugging the lobe seamlessly (zero floating gaps!)
                val puff = (1f - (u - 0.5f).pow(2) * 2.4f - (v - 0.45f).pow(2) * 1.6f).coerceAtLeast(0f) * 0.08f * width
                val p = anchor + right * xOff + up * yOff + outDir * puff
                val grad = lerp(0.94f, 1.04f, v)
                mesh.addVertex(
                    p.x, p.y, p.z,
                    smoothNormal.x, smoothNormal.y, smoothNormal.z,
                    right.x, right.y, right.z, 1f,
                    u, 1f - v,
                    color.x * grad, color.y * grad, color.z * grad,
                )
            }
        }
        for (iy in 0 until 2) {
            for (ix in 0 until 2) {
                val a = start + iy * 3 + ix
                val b = start + iy * 3 + ix + 1
                val c = start + (iy + 1) * 3 + ix + 1
                val d = start + (iy + 1) * 3 + ix
                mesh.addQuad(a, b, c, d)
            }
        }
    }

    /**
     * Builds one drooping curved stylized pine bough frond (used in overlapping layered whorls)
     * with a soft ridge down the center, thick cushy bottom skirt, and gentle feathered scallop tip.
     */
    fun addDroopingPineFrond(
        mesh: TreeMeshAccumulator,
        origin: TreeVec3,
        angleRad: Float,
        length: Float,
        baseWidth: Float,
        dropAmount: Float,
        thickness: Float,
        topColor: TreeVec3,
        midColor: TreeVec3,
        bottomColor: TreeVec3,
        phase: Float,
        tipCurl: Float = 0.08f,
    ) {
        val dir = TreeVec3(cos(angleRad), 0f, sin(angleRad))
        val side = TreeVec3(-sin(angleRad), 0f, cos(angleRad))
        val segLen = 6
        val segWid = 6

        val topStart = mesh.vertexCount
        val botStart = topStart + (segLen + 1) * (segWid + 1)

        // Build upper dome surface of frond, then matching curved lower belly (solid watertight volume!)
        for (pass in 0..1) {
            val isTop = pass == 0
            for (i in 0..segLen) {
                val t = i.toFloat() / segLen.toFloat()
                val reach = length * t
                // Classic drooping spruce/pine sweep with tiny graceful upturn at very tip
                val droopY = -dropAmount * t.pow(1.22f) + tipCurl * sin(t * PI.toFloat()).pow(2) * t
                // Broad rounded bough that tapers nicely into a scalloped feathery tip
                val widthEnv = when {
                    t < 0.25f -> lerp(0.55f, 1.0f, t / 0.25f)
                    else -> (1f - ((t - 0.25f) / 0.75f).pow(1.45f)).coerceAtLeast(0.06f)
                }
                val halfW = baseWidth * 0.5f * widthEnv
                val thickEnv = thickness * (1f - t * 0.78f).coerceAtLeast(0.02f)

                for (j in 0..segWid) {
                    val s = j.toFloat() / segWid.toFloat()
                    val uSpan = s * 2f - 1f // -1..1
                    // Subtle scalloped side notches matching hand-painted pine fronds
                    val scallop = 1f + sin(t * 14f + phase) * 0.11f * abs(uSpan)
                    val lateral = side * (uSpan * halfW * scallop)
                    // Soft arched ridge along spine, drooping edges
                    val ridge = (1f - uSpan * uSpan)
                    val yOffset = if (isTop) {
                        thickEnv * (0.18f + 0.82f * ridge) - abs(uSpan) * 0.04f * length
                    } else {
                        -thickEnv * (0.40f + 0.52f * ridge) - abs(uSpan) * 0.055f * length
                    }
                    // Tiny sweep-back curve at outer wings
                    val backPull = -0.10f * length * uSpan * uSpan * t
                    val pos = origin + dir * (reach + backPull) + lateral + TreeVec3(0f, droopY + yOffset, 0f)

                    val n = if (isTop) {
                        (TreeVec3(0f, 0.82f, 0f) + side * (uSpan * 0.34f) + dir * (0.30f + t * 0.28f)).norm()
                    } else {
                        (TreeVec3(0f, -0.70f, 0f) + side * (uSpan * 0.28f) + dir * 0.38f).norm()
                    }

                    val col = if (isTop) {
                        lerpVec(midColor, topColor, (0.35f + 0.65f * ridge) * lerp(0.86f, 1.08f, t))
                    } else {
                        lerpVec(bottomColor, midColor, 0.28f * t + 0.15f * ridge)
                    }
                    val tan = dir
                    mesh.addVertex(
                        pos.x, pos.y, pos.z,
                        n.x, n.y, n.z,
                        tan.x, tan.y, tan.z, 1f,
                        s * 0.85f, t * 1.15f,
                        col.x, col.y, col.z,
                    )
                }
            }
        }

        val stride = segWid + 1
        for (i in 0 until segLen) {
            for (j in 0 until segWid) {
                val a = topStart + i * stride + j
                val b = topStart + i * stride + j + 1
                val c = topStart + (i + 1) * stride + j + 1
                val d = topStart + (i + 1) * stride + j
                mesh.addQuad(a, b, c, d)

                val ba = botStart + i * stride + j
                val bb = botStart + i * stride + j + 1
                val bc = botStart + (i + 1) * stride + j + 1
                val bd = botStart + (i + 1) * stride + j
                mesh.addQuad(ba, bd, bc, bb)
            }
        }
        // Stitch outer side rims cleanly so zero hollow paper edges appear from any angle
        for (i in 0 until segLen) {
            val tL0 = topStart + i * stride
            val tL1 = topStart + (i + 1) * stride
            val bL0 = botStart + i * stride
            val bL1 = botStart + (i + 1) * stride
            mesh.addQuad(tL0, tL1, bL1, bL0)

            val tR0 = topStart + i * stride + segWid
            val tR1 = topStart + (i + 1) * stride + segWid
            val bR0 = botStart + i * stride + segWid
            val bR1 = botStart + (i + 1) * stride + segWid
            mesh.addQuad(tR0, bR0, bR1, tR1)
        }
    }

    /**
     * Adds the pointed tufted top crown spire of the pine tree (matching the concept sheet).
     */
    fun addPineTopSpire(
        mesh: TreeMeshAccumulator,
        baseY: Float,
        tipY: Float,
        baseRadius: Float,
        topColor: TreeVec3,
        midColor: TreeVec3,
        bottomColor: TreeVec3,
        tiltX: Float = 0.04f,
        tiltZ: Float = 0.0f,
    ) {
        val rings = 8
        val sides = 12
        val start = mesh.vertexCount
        for (i in 0..rings) {
            val t = i.toFloat() / rings.toFloat()
            val y = lerp(baseY, tipY, t)
            val r = baseRadius * (1f - t).pow(1.08f)
            val cx = tiltX * t * t
            val cz = tiltZ * t * t
            for (j in 0..sides) {
                val u = j.toFloat() / sides.toFloat()
                val th = u * 2f * PI.toFloat()
                val scallop = 1f + sin(th * 5f + t * 2f) * 0.14f * (1f - t)
                val px = cx + cos(th) * r * scallop
                val pz = cz + sin(th) * r * scallop
                val n = TreeVec3(cos(th) * 0.85f, 0.55f, sin(th) * 0.85f).norm()
                val col = lerpVec(lerpVec(bottomColor, midColor, 0.45f), topColor, t.pow(0.75f))
                mesh.addVertex(
                    px, y, pz,
                    n.x, n.y, n.z,
                    -sin(th), 0f, cos(th), 1f,
                    u * 1.4f, t * 1.2f,
                    col.x, col.y, col.z,
                )
            }
        }
        val stride = sides + 1
        for (i in 0 until rings) {
            for (j in 0 until sides) {
                val a = start + i * stride + j
                val b = start + i * stride + j + 1
                val c = start + (i + 1) * stride + j + 1
                val d = start + (i + 1) * stride + j
                mesh.addQuad(a, d, c, b)
            }
        }
    }
}
