package com.example.scene3d

import android.opengl.Matrix
import com.google.android.filament.Engine
import com.google.android.filament.Texture
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

object FilamentMath {

    fun setTrsRadians(
        out: FloatArray,
        tx: Float = 0f,
        ty: Float = 0f,
        tz: Float = 0f,
        rxRad: Float = 0f,
        ryRad: Float = 0f,
        rzRad: Float = 0f,
        sx: Float = 1f,
        sy: Float = 1f,
        sz: Float = 1f,
    ) {
        Matrix.setIdentityM(out, 0)
        Matrix.translateM(out, 0, tx, ty, tz)
        if (ryRad != 0f) Matrix.rotateM(out, 0, rxDeg(ryRad), 0f, 1f, 0f)
        if (rxRad != 0f) Matrix.rotateM(out, 0, rxDeg(rxRad), 1f, 0f, 0f)
        if (rzRad != 0f) Matrix.rotateM(out, 0, rxDeg(rzRad), 0f, 0f, 1f)
        if (sx != 1f || sy != 1f || sz != 1f) Matrix.scaleM(out, 0, sx, sy, sz)
    }

    fun computeViewProjection(
        outVp: FloatArray,
        tempProj: FloatArray,
        tempView: FloatArray,
        fovYDeg: Float,
        aspect: Float,
        near: Float,
        far: Float,
        eyeX: Float,
        eyeY: Float,
        eyeZ: Float,
        targetX: Float,
        targetY: Float,
        targetZ: Float,
    ) {
        Matrix.perspectiveM(tempProj, 0, fovYDeg, aspect, near, far)
        Matrix.setLookAtM(tempView, 0, eyeX, eyeY, eyeZ, targetX, targetY, targetZ, 0f, 1f, 0f)
        Matrix.multiplyMM(outVp, 0, tempProj, 0, tempView, 0)
    }

    /**
     * Generates a prefiltered RGBA8 cubemap matching an [AtmosphereLightingState].
     * Used for Filament IBL specular reflections and skybox backdrop across Dawn / Day / Dusk / Night.
     */
    fun createAtmosphereCubemap(
        engine: Engine,
        state: AtmosphereLightingState,
        isSkybox: Boolean,
        baseSize: Int = 32,
    ): Texture {
        val texSize = Integer.highestOneBit(baseSize.coerceIn(8, 128))
        val levels = if (isSkybox) 1 else (31 - Integer.numberOfLeadingZeros(texSize) + 1)
        val tex = Texture.Builder()
            .width(texSize)
            .height(texSize)
            .levels(levels)
            .sampler(Texture.Sampler.SAMPLER_CUBEMAP)
            .format(Texture.InternalFormat.RGBA8)
            .usage(Texture.Usage.SAMPLEABLE or Texture.Usage.UPLOADABLE)
            .build(engine)

        val sx = -state.keyLightDirX
        val sy = -state.keyLightDirY
        val sz = -state.keyLightDirZ
        val sLen = sqrt(sx * sx + sy * sy + sz * sz).coerceAtLeast(0.001f)
        val sunX = sx / sLen
        val sunY = sy / sLen
        val sunZ = sz / sLen

        val top = state.iblSkyTopColor
        val hor = state.iblHorizonColor
        val gnd = state.iblGroundColor
        val key = state.keyLightColor
        val night = state.nightFactor

        val maxRoughDenom = (levels - 1).coerceAtLeast(1).toFloat()
        for (level in 0 until levels) {
            val dim = max(1, texSize shr level)
            val roughness = level.toFloat() / maxRoughDenom
            val faceBytes = dim * dim * 4
            val buf = ByteBuffer.allocateDirect(faceBytes * 6).order(ByteOrder.nativeOrder())
            val offsets = IntArray(6) { it * faceBytes }

            for (face in 0 until 6) {
                for (py in 0 until dim) {
                    val v = ((py + 0.5f) / dim) * 2f - 1f
                    for (px in 0 until dim) {
                        val u = ((px + 0.5f) / dim) * 2f - 1f
                        var dx: Float
                        var dy: Float
                        var dz: Float
                        when (face) {
                            0 -> { dx = 1f; dy = -v; dz = -u }
                            1 -> { dx = -1f; dy = -v; dz = u }
                            2 -> { dx = u; dy = 1f; dz = v }
                            3 -> { dx = u; dy = -1f; dz = -v }
                            4 -> { dx = u; dy = -v; dz = 1f }
                            else -> { dx = -u; dy = -v; dz = -1f }
                        }
                        val inv = 1f / sqrt(dx * dx + dy * dy + dz * dz)
                        dx *= inv; dy *= inv; dz *= inv

                        val up = dy.coerceIn(-1f, 1f)
                        val skyMix = ((up + 0.08f) / 1.08f).coerceIn(0f, 1f)
                        val gndMix = ((-up + 0.08f) / 1.08f).coerceIn(0f, 1f)
                        val horizonMask = (1f - abs(up) * 2.2f).coerceIn(0f, 1f)

                        var r = gnd[0] * gndMix + top[0] * skyMix + hor[0] * horizonMask * 0.72f
                        var g = gnd[1] * gndMix + top[1] * skyMix + hor[1] * horizonMask * 0.72f
                        var b = gnd[2] * gndMix + top[2] * skyMix + hor[2] * horizonMask * 0.72f

                        val sunDot = (dx * sunX + dy * sunY + dz * sunZ).coerceAtLeast(0f)
                        val exp = (44f * (1f - roughness * 0.88f)).coerceAtLeast(2f)
                        val disc = sunDot.pow(exp) * (1f - roughness * 0.6f) * (1f - night * 0.45f)
                        val halo = sunDot.pow(3.2f) * (0.26f - night * 0.14f)

                        val gain = if (isSkybox) 0.85f else 1.0f
                        r = ((r + (disc * 0.75f + halo) * key[0]) * gain).coerceIn(0f, 1f)
                        g = ((g + (disc * 0.75f + halo) * key[1]) * gain).coerceIn(0f, 1f)
                        b = ((b + (disc * 0.75f + halo) * key[2]) * gain).coerceIn(0f, 1f)

                        buf.put((r * 255f).toInt().toByte())
                        buf.put((g * 255f).toInt().toByte())
                        buf.put((b * 255f).toInt().toByte())
                        buf.put(255.toByte())
                    }
                }
            }
            buf.rewind()
            val pbd = Texture.PixelBufferDescriptor(buf, Texture.Format.RGBA, Texture.Type.UBYTE)
            @Suppress("DEPRECATION")
            tex.setImage(engine, level, pbd, offsets)
        }
        return tex
    }

    /**
     * Uploads a square power-of-two RGBA8 image and explicitly generates & uploads all mip levels on CPU.
     * When [linearizeSrgb] is true, converts sRGB input bytes into linear light before downsampling
     * and uploads as standard RGBA8 so GPU sampling matches glTF linear color space on every driver.
     */
    fun createMipmappedTexture2D(
        engine: Engine,
        size: Int,
        rgbaBytes: ByteArray,
        linearizeSrgb: Boolean,
    ): Texture {
        val texSize = Integer.highestOneBit(size.coerceIn(16, 1024))
        val levels = 31 - Integer.numberOfLeadingZeros(texSize) + 1
        val tex = Texture.Builder()
            .width(texSize)
            .height(texSize)
            .levels(levels)
            .sampler(Texture.Sampler.SAMPLER_2D)
            .format(Texture.InternalFormat.RGBA8)
            .usage(Texture.Usage.DEFAULT)
            .build(engine)

        val pixelCount = texSize * texSize
        var currentFloats = FloatArray(pixelCount * 4)
        for (i in 0 until pixelCount) {
            val p4 = i * 4
            val r = (rgbaBytes.getOrElse(p4) { 0 }.toInt() and 0xFF) / 255f
            val g = (rgbaBytes.getOrElse(p4 + 1) { 0 }.toInt() and 0xFF) / 255f
            val b = (rgbaBytes.getOrElse(p4 + 2) { 0 }.toInt() and 0xFF) / 255f
            val a = (rgbaBytes.getOrElse(p4 + 3) { 255.toByte() }.toInt() and 0xFF) / 255f
            if (linearizeSrgb) {
                currentFloats[p4] = r.pow(2.2f)
                currentFloats[p4 + 1] = g.pow(2.2f)
                currentFloats[p4 + 2] = b.pow(2.2f)
            } else {
                currentFloats[p4] = r
                currentFloats[p4 + 1] = g
                currentFloats[p4 + 2] = b
            }
            currentFloats[p4 + 3] = a
        }

        var currentDim = texSize
        for (level in 0 until levels) {
            val expectedLen = currentDim * currentDim * 4
            val buf = ByteBuffer.allocateDirect(expectedLen).order(ByteOrder.nativeOrder())
            for (k in 0 until expectedLen) {
                buf.put((currentFloats[k].coerceIn(0f, 1f) * 255f + 0.5f).toInt().coerceIn(0, 255).toByte())
            }
            buf.rewind()
            val pbd = Texture.PixelBufferDescriptor(buf, Texture.Format.RGBA, Texture.Type.UBYTE)
            tex.setImage(engine, level, pbd)

            if (currentDim > 1) {
                val nextDim = currentDim / 2
                val nextFloats = FloatArray(nextDim * nextDim * 4)
                for (ny in 0 until nextDim) {
                    val sy = ny * 2
                    for (nx in 0 until nextDim) {
                        val sx = nx * 2
                        val i00 = (sy * currentDim + sx) * 4
                        val i10 = (sy * currentDim + sx + 1) * 4
                        val i01 = ((sy + 1) * currentDim + sx) * 4
                        val i11 = ((sy + 1) * currentDim + sx + 1) * 4
                        val outIdx = (ny * nextDim + nx) * 4
                        for (c in 0 until 4) {
                            nextFloats[outIdx + c] = 0.25f * (
                                currentFloats[i00 + c] +
                                    currentFloats[i10 + c] +
                                    currentFloats[i01 + c] +
                                    currentFloats[i11 + c]
                                )
                        }
                    }
                }
                currentFloats = nextFloats
                currentDim = nextDim
            }
        }
        return tex
    }

    private fun rxDeg(rad: Float): Float = (rad * (180.0 / PI)).toFloat()
}
