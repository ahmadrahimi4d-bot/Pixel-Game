package com.example.scene3d

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

internal data class TreeTextureSet(
    val barkAlbedoPng: ByteArray,
    val barkNormalPng: ByteArray,
    val barkMrPng: ByteArray,
    val canopyAlbedoPng: ByteArray,
    val canopyNormalPng: ByteArray,
    val canopyMrPng: ByteArray,
    val leafTuftAlbedoPng: ByteArray,
)

/**
 * 100% pure-Kotlin deterministic gouache texture synthesizer (zero android.graphics.Canvas
 * draw-path calls, so results are identical across every Android GPU, emulator, and JVM test).
 */
internal object TreeHandPaintedTextures {

    private data class BarkPalette(
        val deepR: Float, val deepG: Float, val deepB: Float,
        val midR: Float, val midG: Float, val midB: Float,
        val hiR: Float, val hiG: Float, val hiB: Float,
        val mossAmount: Float = 0f,
        val grooveFreq: Float = 10f,
        val seed: Int = 101,
    )

    private data class CanopyPalette(
        val darkR: Float, val darkG: Float, val darkB: Float,
        val midR: Float, val midG: Float, val midB: Float,
        val lightR: Float, val lightG: Float, val lightB: Float,
        val tipR: Float, val tipG: Float, val tipB: Float,
        val isPine: Boolean = false,
        val seed: Int = 202,
    )

    fun buildForVariant(variant: ForestTreeVariant, size: Int): TreeTextureSet {
        val texSize = size.coerceIn(128, 768)
        val barkPalette = when (variant) {
            ForestTreeVariant.BROADLEAF_OAK -> BarkPalette(
                deepR = 78f, deepG = 46f, deepB = 24f,
                midR = 132f, midG = 82f, midB = 44f,
                hiR = 170f, hiG = 112f, hiB = 64f,
                mossAmount = 0.0f,
                grooveFreq = 11f,
                seed = 3101,
            )
            ForestTreeVariant.SLENDER_YOUNG -> BarkPalette(
                deepR = 96f, deepG = 58f, deepB = 28f,
                midR = 154f, midG = 98f, midB = 52f,
                hiR = 192f, hiG = 134f, hiB = 78f,
                mossAmount = 0.0f,
                grooveFreq = 9f,
                seed = 3207,
            )
            ForestTreeVariant.LAYERED_PINE -> BarkPalette(
                deepR = 94f, deepG = 42f, deepB = 22f,
                midR = 158f, midG = 80f, midB = 44f,
                hiR = 194f, hiG = 110f, hiB = 62f,
                mossAmount = 0.0f,
                grooveFreq = 13f,
                seed = 3313,
            )
            ForestTreeVariant.GNARLED_ANCIENT_OAK -> BarkPalette(
                deepR = 72f, deepG = 54f, deepB = 34f,
                midR = 124f, midG = 94f, midB = 62f,
                hiR = 166f, hiG = 134f, hiB = 94f,
                mossAmount = 0.48f,
                grooveFreq = 12f,
                seed = 3421,
            )
        }

        val canopyPalette = when (variant) {
            ForestTreeVariant.BROADLEAF_OAK -> CanopyPalette(
                darkR = 60f, darkG = 78f, darkB = 34f,
                midR = 96f, midG = 114f, midB = 48f,
                lightR = 132f, lightG = 148f, lightB = 64f,
                tipR = 158f, tipG = 170f, tipB = 78f,
                isPine = false,
                seed = 4109,
            )
            ForestTreeVariant.SLENDER_YOUNG -> CanopyPalette(
                darkR = 72f, darkG = 90f, darkB = 38f,
                midR = 112f, midG = 128f, midB = 54f,
                lightR = 148f, lightG = 162f, lightB = 72f,
                tipR = 174f, tipG = 184f, tipB = 88f,
                isPine = false,
                seed = 4211,
            )
            ForestTreeVariant.LAYERED_PINE -> CanopyPalette(
                darkR = 40f, darkG = 62f, darkB = 46f,
                midR = 68f, midG = 96f, midB = 68f,
                lightR = 96f, lightG = 124f, lightB = 88f,
                tipR = 120f, tipG = 146f, tipB = 104f,
                isPine = true,
                seed = 4327,
            )
            ForestTreeVariant.GNARLED_ANCIENT_OAK -> CanopyPalette(
                darkR = 62f, darkG = 76f, darkB = 34f,
                midR = 108f, midG = 118f, midB = 48f,
                lightR = 152f, lightG = 152f, lightB = 62f,
                tipR = 186f, tipG = 182f, tipB = 78f,
                isPine = false,
                seed = 4441,
            )
        }

        val (barkAlb, barkNrm, barkMr) = buildSeamlessBarkMaps(texSize, barkPalette)
        val (canAlb, canNrm, canMr) = buildSeamlessCanopyMaps(texSize, canopyPalette)
        val tuftPng = buildLeafFringeCardPng(size = texSize.coerceAtMost(256), palette = canopyPalette)

        return TreeTextureSet(
            barkAlbedoPng = barkAlb,
            barkNormalPng = barkNrm,
            barkMrPng = barkMr,
            canopyAlbedoPng = canAlb,
            canopyNormalPng = canNrm,
            canopyMrPng = canMr,
            leafTuftAlbedoPng = tuftPng,
        )
    }

    private fun buildSeamlessBarkMaps(size: Int, p: BarkPalette): Triple<ByteArray, ByteArray, ByteArray> {
        val height = FloatArray(size * size)
        val albedo = ByteArray(size * size * 4)
        val mr = ByteArray(size * size * 4)
        val twoPi = (2.0 * PI).toFloat()

        for (y in 0 until size) {
            val v = y.toFloat() / size.toFloat()
            val vAng = v * twoPi
            for (x in 0 until size) {
                val u = x.toFloat() / size.toFloat()
                val uAng = u * twoPi

                val warp = sin(vAng * 2f + sin(uAng * 3f)) * 0.24f +
                    cos(vAng * 4f - uAng * 2f) * 0.10f
                val ridgeA = sin(uAng * p.grooveFreq + warp * 5.0f)
                val ridgeB = sin(uAng * (p.grooveFreq * 0.5f) - warp * 2.8f + sin(vAng * 3f))
                val fine = tileNoise(u * 12f, v * 5f, 12, 5, p.seed)
                val grain = tileNoise(u * 24f, v * 8f, 24, 8, p.seed + 77)

                val hRaw = (ridgeA * 0.44f + ridgeB * 0.26f + (fine - 0.5f) * 0.55f + (grain - 0.5f) * 0.26f)
                val h = (hRaw * 0.5f + 0.5f).coerceIn(0f, 1f)
                height[y * size + x] = h

                var r: Float
                var g: Float
                var b: Float
                if (h < 0.48f) {
                    val t = (h / 0.48f).pow(0.92f)
                    r = lerp(p.deepR, p.midR, t)
                    g = lerp(p.deepG, p.midG, t)
                    b = lerp(p.deepB, p.midB, t)
                } else {
                    val t = ((h - 0.48f) / 0.52f).pow(0.92f)
                    r = lerp(p.midR, p.hiR, t)
                    g = lerp(p.midG, p.hiG, t)
                    b = lerp(p.midB, p.hiB, t)
                }

                if (p.mossAmount > 0f) {
                    val mNoise = tileNoise(u * 5f + 1.3f, v * 3f + 0.7f, 5, 3, p.seed + 193)
                    val furrowMask = (1f - h).coerceIn(0f, 1f)
                    val moss = ((mNoise - 0.34f) * 2.2f * (0.45f + 0.55f * furrowMask)).coerceIn(0f, 1f) * p.mossAmount
                    r = lerp(r, 112f, moss)
                    g = lerp(g, 126f, moss)
                    b = lerp(b, 56f, moss)
                }

                val p4 = (y * size + x) * 4
                albedo[p4] = r.toInt().coerceIn(0, 255).toByte()
                albedo[p4 + 1] = g.toInt().coerceIn(0, 255).toByte()
                albedo[p4 + 2] = b.toInt().coerceIn(0, 255).toByte()
                albedo[p4 + 3] = 255.toByte()

                val roughByte = (lerp(0.95f, 0.85f, h) * 255f).toInt().coerceIn(0, 255).toByte()
                mr[p4] = 0; mr[p4 + 1] = roughByte; mr[p4 + 2] = 0; mr[p4 + 3] = 255.toByte()
            }
        }

        val normal = heightToNormalRgba(height, size, strength = 1.6f)
        return Triple(encodeRgbaToPng(albedo, size), encodeRgbaToPng(normal, size), encodeRgbaToPng(mr, size))
    }

    /**
     * Pure-Kotlin seamless gouache leaf/needle brush splatter renderer.
     * Stamps hundreds of soft anti-aliased almond brush strokes directly into RGB buffers
     * wrapping cleanly on all four edges (guaranteed non-black in every environment).
     */
    private fun buildSeamlessCanopyMaps(size: Int, p: CanopyPalette): Triple<ByteArray, ByteArray, ByteArray> {
        val total = size * size
        val rBuf = FloatArray(total) { p.darkR }
        val gBuf = FloatArray(total) { p.darkG }
        val bBuf = FloatArray(total) { p.darkB }
        val rng = Random(p.seed)

        // Add subtle organic painted underwash variation so no flat patches show
        for (y in 0 until size) {
            val v = y.toFloat() / size.toFloat()
            for (x in 0 until size) {
                val u = x.toFloat() / size.toFloat()
                val n = tileNoise(u * 6f, v * 6f, 6, 6, p.seed + 19)
                val i = y * size + x
                rBuf[i] = lerp(p.darkR, p.midR, n * 0.55f)
                gBuf[i] = lerp(p.darkG, p.midG, n * 0.55f)
                bBuf[i] = lerp(p.darkB, p.midB, n * 0.55f)
            }
        }

        if (p.isPine) {
            // Sweeping painterly downward pine needle tufts
            val passes = intArrayOf(340, 420, 260)
            for (pass in 0..2) {
                val count = (passes[pass] * (size / 512f).coerceIn(0.45f, 1.4f)).toInt()
                for (k in 0 until count) {
                    val cx = rng.nextFloat() * size
                    val cy = rng.nextFloat() * size
                    val rx = size * (0.018f + rng.nextFloat() * 0.015f)
                    val ry = size * (0.072f + rng.nextFloat() * 0.068f) * (1f - pass * 0.14f)
                    val ang = (rng.nextFloat() - 0.5f) * 0.58f
                    val f = rng.nextFloat()
                    val (sr, sg, sb) = when (pass) {
                        0 -> Triple(lerp(p.darkR, p.midR, 0.35f + f * 0.45f), lerp(p.darkG, p.midG, 0.35f + f * 0.45f), lerp(p.darkB, p.midB, 0.35f + f * 0.45f))
                        1 -> Triple(lerp(p.midR, p.lightR, f * 0.85f), lerp(p.midG, p.lightG, f * 0.85f), lerp(p.midB, p.lightB, f * 0.85f))
                        else -> Triple(lerp(p.lightR, p.tipR, f * 0.85f), lerp(p.lightG, p.tipG, f * 0.85f), lerp(p.lightB, p.tipB, f * 0.85f))
                    }
                    stampAlmondWrapped(rBuf, gBuf, bBuf, size, cx, cy, rx, ry, ang, sr, sg, sb, alpha = 0.82f, tipSharp = 1.6f)
                }
            }
        } else {
            // Soft layered oak gouache leaf clouds (broad pillows -> fanned leaves -> sunlit tips)
            val passes = intArrayOf(220, 320, 180)
            for (pass in 0..2) {
                val count = (passes[pass] * (size / 512f).coerceIn(0.45f, 1.4f)).toInt()
                for (k in 0 until count) {
                    val cx = rng.nextFloat() * size
                    val cy = rng.nextFloat() * size
                    val scale = when (pass) {
                        0 -> 0.062f + rng.nextFloat() * 0.044f
                        1 -> 0.042f + rng.nextFloat() * 0.036f
                        else -> 0.028f + rng.nextFloat() * 0.026f
                    }
                    val rx = size * scale * (0.58f + rng.nextFloat() * 0.24f)
                    val ry = size * scale
                    val ang = (rng.nextFloat() - 0.5f) * PI.toFloat() * 1.4f
                    val f = rng.nextFloat()
                    val (sr, sg, sb) = when (pass) {
                        0 -> Triple(lerp(p.darkR, p.midR, 0.25f + f * 0.55f), lerp(p.darkG, p.midG, 0.25f + f * 0.55f), lerp(p.darkB, p.midB, 0.25f + f * 0.55f))
                        1 -> Triple(lerp(p.midR, p.lightR, f * 0.90f), lerp(p.midG, p.lightG, f * 0.90f), lerp(p.midB, p.lightB, f * 0.90f))
                        else -> Triple(lerp(p.lightR, p.tipR, 0.22f + f * 0.72f), lerp(p.lightG, p.tipG, 0.22f + f * 0.72f), lerp(p.lightB, p.tipB, 0.22f + f * 0.72f))
                    }
                    // Stamp small 3-stroke painterly leaf cluster in pass 1 for hand-painted feel
                    if (pass == 1) {
                        for (leaf in -1..1) {
                            val la = ang + leaf * 0.58f
                            val lcx = cx + sin(la) * ry * 0.42f
                            val lcy = cy - cos(la) * ry * 0.42f
                            stampAlmondWrapped(rBuf, gBuf, bBuf, size, lcx, lcy, rx * 0.76f, ry * 0.85f, la, sr, sg, sb, alpha = 0.78f, tipSharp = 1.25f)
                        }
                    } else {
                        stampAlmondWrapped(rBuf, gBuf, bBuf, size, cx, cy, rx, ry, ang, sr, sg, sb, alpha = 0.72f, tipSharp = 1.15f)
                    }
                }
            }
        }

        val albedo = ByteArray(total * 4)
        val height = FloatArray(total)
        val mr = ByteArray(total * 4)
        for (i in 0 until total) {
            val r = rBuf[i].coerceIn(0f, 255f)
            val g = gBuf[i].coerceIn(0f, 255f)
            val b = bBuf[i].coerceIn(0f, 255f)
            val p4 = i * 4
            albedo[p4] = r.toInt().toByte()
            albedo[p4 + 1] = g.toInt().toByte()
            albedo[p4 + 2] = b.toInt().toByte()
            albedo[p4 + 3] = 255.toByte()
            val lum = (r * 0.30f + g * 0.55f + b * 0.15f) / 255f
            height[i] = lum
            val rough = (lerp(0.96f, 0.86f, lum) * 255f).toInt().coerceIn(0, 255).toByte()
            mr[p4] = 0; mr[p4 + 1] = rough; mr[p4 + 2] = 0; mr[p4 + 3] = 255.toByte()
        }
        val normal = heightToNormalRgba(height, size, strength = if (p.isPine) 0.90f else 0.65f)
        return Triple(encodeRgbaToPng(albedo, size), encodeRgbaToPng(normal, size), encodeRgbaToPng(mr, size))
    }

    /**
     * Pure-Kotlin alpha-masked broad scalloped leaf-tuft fan cutout matching each species palette.
     */
    private fun buildLeafFringeCardPng(size: Int, palette: CanopyPalette): ByteArray {
        val total = size * size
        val rBuf = FloatArray(total) { palette.midR }
        val gBuf = FloatArray(total) { palette.midG }
        val bBuf = FloatArray(total) { palette.midB }
        val aBuf = FloatArray(total) { 0f }
        val rng = Random(palette.seed + 555)
        val cx = size * 0.5f
        val cy = size * 0.58f

        if (palette.isPine) {
            val needles = 11
            for (i in 0 until needles) {
                val frac = i.toFloat() / (needles - 1).toFloat()
                val ang = (-1.15f + frac * 2.30f)
                val len = size * (0.28f + (1f - abs(frac - 0.5f) * 1.4f) * 0.14f)
                val t = rng.nextFloat() * 0.7f
                stampAlmondRgba(
                    rBuf, gBuf, bBuf, aBuf, size,
                    cx + sin(ang) * len * 0.48f, cy - cos(ang) * len * 0.48f,
                    size * 0.06f, len * 0.55f, ang,
                    lerp(palette.midR, palette.tipR, t),
                    lerp(palette.midG, palette.tipG, t),
                    lerp(palette.midB, palette.tipB, t),
                    tipSharp = 1.6f,
                )
            }
        } else {
            // Broad overlapping oak leaf lobes fanning into one soft plush tuft
            val lobes = 9
            for (i in 0 until lobes) {
                val frac = i.toFloat() / (lobes - 1).toFloat()
                val ang = -1.25f + frac * 2.50f + (rng.nextFloat() - 0.5f) * 0.12f
                val centerBias = 1f - abs(frac - 0.5f) * 1.2f
                val rx = size * (0.14f + centerBias * 0.045f)
                val ry = size * (0.25f + centerBias * 0.09f)
                val tCol = (0.30f + centerBias * 0.45f + rng.nextFloat() * 0.25f).coerceIn(0f, 1f)
                val lx = cx + (frac - 0.5f) * size * 0.34f + sin(ang) * ry * 0.35f
                val ly = cy + abs(frac - 0.5f) * size * 0.08f - cos(ang) * ry * 0.38f
                val colR = if (i % 3 == 0) lerp(palette.darkR, palette.midR, tCol) else lerp(palette.midR, palette.lightR, tCol)
                val colG = if (i % 3 == 0) lerp(palette.darkG, palette.midG, tCol) else lerp(palette.midG, palette.lightG, tCol)
                val colB = if (i % 3 == 0) lerp(palette.darkB, palette.midB, tCol) else lerp(palette.midB, palette.lightB, tCol)
                stampAlmondRgba(rBuf, gBuf, bBuf, aBuf, size, lx, ly, rx, ry, ang, colR, colG, colB, tipSharp = 1.25f)
            }
            for (i in 0..3) {
                val f = i - 1.5f
                val ox = f * size * 0.11f
                val oy = -size * (0.04f + (1f - abs(f) * 0.4f) * 0.08f)
                val t = 0.35f + rng.nextFloat() * 0.55f
                stampAlmondRgba(
                    rBuf, gBuf, bBuf, aBuf, size,
                    cx + ox, cy + oy,
                    size * 0.135f, size * 0.185f, f * 0.28f,
                    lerp(palette.lightR, palette.tipR, t),
                    lerp(palette.lightG, palette.tipG, t),
                    lerp(palette.lightB, palette.tipB, t),
                    tipSharp = 1.20f,
                )
            }
        }

        val rgba = ByteArray(total * 4)
        for (i in 0 until total) {
            val p4 = i * 4
            rgba[p4] = rBuf[i].toInt().coerceIn(0, 255).toByte()
            rgba[p4 + 1] = gBuf[i].toInt().coerceIn(0, 255).toByte()
            rgba[p4 + 2] = bBuf[i].toInt().coerceIn(0, 255).toByte()
            rgba[p4 + 3] = (aBuf[i].coerceIn(0f, 1f) * 255f).toInt().toByte()
        }
        return encodeRgbaToPng(rgba, size)
    }

    private fun stampAlmondWrapped(
        rBuf: FloatArray,
        gBuf: FloatArray,
        bBuf: FloatArray,
        size: Int,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        angleRad: Float,
        sr: Float,
        sg: Float,
        sb: Float,
        alpha: Float,
        tipSharp: Float,
    ) {
        val maxR = maxOf(rx, ry) * 1.15f
        val xMin = floor(cx - maxR).toInt()
        val xMax = kotlin.math.ceil(cx + maxR).toInt()
        val yMin = floor(cy - maxR).toInt()
        val yMax = kotlin.math.ceil(cy + maxR).toInt()
        val ca = cos(angleRad)
        val sa = sin(angleRad)

        for (yy in yMin..yMax) {
            val dy = yy - cy
            val wy = ((yy % size) + size) % size
            val rowOff = wy * size
            for (xx in xMin..xMax) {
                val dx = xx - cx
                val lx = (dx * ca + dy * sa) / rx
                val ly = (-dx * sa + dy * ca) / ry
                // Soft tapered almond leaf profile (slightly fuller toward base, pointed at tip)
                val taper = (1f + ly * 0.24f).coerceIn(0.45f, 1.35f)
                val d = (lx / taper) * (lx / taper) * tipSharp + ly * ly
                if (d >= 1.0f) continue
                // Soft gouache brush edge + gentle inner stroke lift
                val cov = ((1f - d) * 3.2f).coerceIn(0f, 1f) * alpha
                val lift = lerp(0.91f, 1.07f, ((ly * -0.5f + 0.5f) * 0.7f + (1f - d) * 0.3f).coerceIn(0f, 1f))
                val wx = ((xx % size) + size) % size
                val idx = rowOff + wx
                rBuf[idx] = rBuf[idx] * (1f - cov) + (sr * lift) * cov
                gBuf[idx] = gBuf[idx] * (1f - cov) + (sg * lift) * cov
                bBuf[idx] = bBuf[idx] * (1f - cov) + (sb * lift) * cov
            }
        }
    }

    private fun stampAlmondRgba(
        rBuf: FloatArray,
        gBuf: FloatArray,
        bBuf: FloatArray,
        aBuf: FloatArray,
        size: Int,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        angleRad: Float,
        sr: Float,
        sg: Float,
        sb: Float,
        tipSharp: Float,
    ) {
        val maxR = maxOf(rx, ry) * 1.15f
        val xMin = maxOf(0, floor(cx - maxR).toInt())
        val xMax = minOf(size - 1, kotlin.math.ceil(cx + maxR).toInt())
        val yMin = maxOf(0, floor(cy - maxR).toInt())
        val yMax = minOf(size - 1, kotlin.math.ceil(cy + maxR).toInt())
        val ca = cos(angleRad)
        val sa = sin(angleRad)

        for (yy in yMin..yMax) {
            val dy = yy - cy
            val rowOff = yy * size
            for (xx in xMin..xMax) {
                val dx = xx - cx
                val lx = (dx * ca + dy * sa) / rx
                val ly = (-dx * sa + dy * ca) / ry
                val taper = (1f + ly * 0.24f).coerceIn(0.45f, 1.35f)
                val d = (lx / taper) * (lx / taper) * tipSharp + ly * ly
                if (d >= 1.0f) continue
                val cov = ((1f - d) * 4.5f).coerceIn(0f, 1f)
                val lift = lerp(0.88f, 1.08f, ((ly * -0.5f + 0.5f) * 0.7f + (1f - d) * 0.3f).coerceIn(0f, 1f))
                val idx = rowOff + xx
                val prevA = aBuf[idx]
                if (prevA < 0.01f) {
                    rBuf[idx] = sr * lift; gBuf[idx] = sg * lift; bBuf[idx] = sb * lift; aBuf[idx] = cov
                } else {
                    rBuf[idx] = rBuf[idx] * (1f - cov) + (sr * lift) * cov
                    gBuf[idx] = gBuf[idx] * (1f - cov) + (sg * lift) * cov
                    bBuf[idx] = bBuf[idx] * (1f - cov) + (sb * lift) * cov
                    aBuf[idx] = maxOf(prevA, cov)
                }
            }
        }
    }

    private fun heightToNormalRgba(height: FloatArray, size: Int, strength: Float): ByteArray {
        val out = ByteArray(size * size * 4)
        for (y in 0 until size) {
            val ym = (y - 1 + size) % size
            val yp = (y + 1) % size
            for (x in 0 until size) {
                val xm = (x - 1 + size) % size
                val xp = (x + 1) % size
                val dx = (height[y * size + xp] - height[y * size + xm]) * strength
                val dy = (height[yp * size + x] - height[ym * size + x]) * strength
                val nz = 1.0f
                val invLen = 1.0f / sqrt(dx * dx + dy * dy + nz * nz)
                val p4 = (y * size + x) * 4
                out[p4] = (((-dx * invLen) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255).toByte()
                out[p4 + 1] = (((-dy * invLen) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255).toByte()
                out[p4 + 2] = (((nz * invLen) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255).toByte()
                out[p4 + 3] = 255.toByte()
            }
        }
        return out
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

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun tileNoise(x: Float, y: Float, px: Int, py: Int, seed: Int): Float {
        val xi = floor(x).toInt()
        val yi = floor(y).toInt()
        val fx = x - xi
        val fy = y - yi
        val ux = fx * fx * (3f - 2f * fx)
        val uy = fy * fy * (3f - 2f * fy)
        val x0 = ((xi % px) + px) % px
        val x1 = (x0 + 1) % px
        val y0 = ((yi % py) + py) % py
        val y1 = (y0 + 1) % py
        val a = hash(x0, y0, seed)
        val b = hash(x1, y0, seed)
        val c = hash(x0, y1, seed)
        val d = hash(x1, y1, seed)
        return lerp(lerp(a, b, ux), lerp(c, d, ux), uy)
    }

    private fun hash(ix: Int, iy: Int, seed: Int): Float {
        var n = ix * 374761393 + iy * 668265263 + seed * 1442695041
        n = (n xor (n ushr 13)) * 1274126177
        n = n xor (n ushr 16)
        return ((n and 0x7fffffff).toFloat() / 0x7fffffff.toFloat())
    }
}
