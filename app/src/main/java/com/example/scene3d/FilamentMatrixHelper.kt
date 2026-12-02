package com.example.scene3d

import android.content.Context
import android.opengl.Matrix
import com.google.android.filament.Engine
import com.google.android.filament.Texture
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Column-major 4x4 matrix helpers compatible with Filament TransformManager.setTransform(),
 * AssetManager ByteBuffer loader for bundled `.glb` 3D assets, and procedural IBL cubemap generation.
 */
object FilamentMatrixHelper {

    fun loadGlbBuffer(context: Context, assetPath: String): ByteBuffer {
        val bytes = context.assets.open(assetPath).use { it.readBytes() }
        return ByteBuffer.allocateDirect(bytes.size)
            .order(ByteOrder.nativeOrder())
            .apply {
                put(bytes)
                rewind()
            }
    }

    /**
     * Generates a prefiltered RGBA8 cubemap for Filament IBL specular reflections or Skybox.
     * Simulates golden morning sunlight streaming through a deep emerald forest canopy.
     */
    fun createForestCubemapTexture(engine: Engine, isSkybox: Boolean): Texture {
        val baseSize = 64
        val levels = 7 // 64, 32, 16, 8, 4, 2, 1
        val tex = Texture.Builder()
            .width(baseSize)
            .height(baseSize)
            .levels(levels)
            .sampler(Texture.Sampler.SAMPLER_CUBEMAP)
            .format(Texture.InternalFormat.RGBA8)
            .usage(Texture.Usage.SAMPLEABLE or Texture.Usage.UPLOADABLE)
            .build(engine)

        // Sun direction matching the main directional light: (-0.44, -0.78, -0.44) -> towards (+0.44, +0.78, +0.44)
        val sunLen = sqrt(0.44f * 0.44f + 0.78f * 0.78f + 0.44f * 0.44f)
        val sx = 0.44f / sunLen
        val sy = 0.78f / sunLen
        val sz = 0.44f / sunLen

        for (level in 0 until levels) {
            val dim = max(1, baseSize shr level)
            val roughness = level.toFloat() / (levels - 1).toFloat()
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
                            0 -> { dx = 1f; dy = -v; dz = -u }  // +X
                            1 -> { dx = -1f; dy = -v; dz = u }  // -X
                            2 -> { dx = u; dy = 1f; dz = v }    // +Y
                            3 -> { dx = u; dy = -1f; dz = -v }  // -Y
                            4 -> { dx = u; dy = -v; dz = 1f }   // +Z
                            else -> { dx = -u; dy = -v; dz = -1f } // -Z
                        }
                        val inv = 1f / sqrt(dx * dx + dy * dy + dz * dz)
                        dx *= inv; dy *= inv; dz *= inv

                        // Forest hemisphere: warm sunlit sky above, misty emerald horizon, mossy floor below
                        val up = dy.coerceIn(-1f, 1f)
                        val skyMix = ((up + 0.15f) / 1.15f).coerceIn(0f, 1f)
                        val horizon = (1f - kotlin.math.abs(up) * 1.4f).coerceIn(0f, 1f)

                        var r = (0.06f * (1f - skyMix) + 0.34f * skyMix) + horizon * 0.10f
                        var g = (0.11f * (1f - skyMix) + 0.44f * skyMix) + horizon * 0.18f
                        var b = (0.07f * (1f - skyMix) + 0.28f * skyMix) + horizon * 0.11f

                        // Canopy dappled sun disc & warm bloom lobe (softens across mip levels for PBR roughness)
                        val sunDot = (dx * sx + dy * sy + dz * sz).coerceAtLeast(0f)
                        val exp = (42f * (1f - roughness * 0.88f)).coerceAtLeast(2f)
                        val sunLobe = sunDot.pow(exp) * (1f - roughness * 0.65f)
                        val glowLobe = sunDot.pow(3.5f) * 0.32f
                        val gain = if (isSkybox) 0.72f else 1.0f

                        r = ((r + sunLobe * 0.95f + glowLobe * 0.55f) * gain).coerceIn(0f, 1f)
                        g = ((g + sunLobe * 0.78f + glowLobe * 0.42f) * gain).coerceIn(0f, 1f)
                        b = ((b + sunLobe * 0.42f + glowLobe * 0.18f) * gain).coerceIn(0f, 1f)

                        buf.put((r * 255f).toInt().toByte())
                        buf.put((g * 255f).toInt().toByte())
                        buf.put((b * 255f).toInt().toByte())
                        buf.put(255.toByte())
                    }
                }
            }
            buf.rewind()
            val pbd = Texture.PixelBufferDescriptor(
                buf,
                Texture.Format.RGBA,
                Texture.Type.UBYTE,
            )
            tex.setImage(engine, level, pbd, offsets)
        }
        return tex
    }

    /**
     * Writes a column-major TRS matrix (`T * Ry * Rx * Rz * S`) into [out] (length 16).
     * Rotation angles are in radians.
     */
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
        if (ryRad != 0f) Matrix.rotateM(out, 0, radToDeg(ryRad), 0f, 1f, 0f)
        if (rxRad != 0f) Matrix.rotateM(out, 0, radToDeg(rxRad), 1f, 0f, 0f)
        if (rzRad != 0f) Matrix.rotateM(out, 0, radToDeg(rzRad), 0f, 0f, 1f)
        if (sx != 1f || sy != 1f || sz != 1f) Matrix.scaleM(out, 0, sx, sy, sz)
    }

    /**
     * Multiplies [baseMatrix] (from glTF node rest pose) by an incremental local TRS delta:
     * `out = baseMatrix * deltaTrs`.
     */
    fun applyLocalDelta(
        out: FloatArray,
        baseMatrix: FloatArray,
        tempDelta: FloatArray,
        dx: Float = 0f,
        dy: Float = 0f,
        dz: Float = 0f,
        rxRad: Float = 0f,
        ryRad: Float = 0f,
        rzRad: Float = 0f,
        sx: Float = 1f,
        sy: Float = 1f,
        sz: Float = 1f,
    ) {
        setTrsRadians(tempDelta, dx, dy, dz, rxRad, ryRad, rzRad, sx, sy, sz)
        Matrix.multiplyMM(out, 0, baseMatrix, 0, tempDelta, 0)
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
     * Projects world `(wx, wy, wz)` using [vpMatrix] into normalized `[0..1]` screen coordinates
     * stored in [outNormXY] (`[x, y]`). Returns false if behind the camera near plane.
     */
    fun projectWorldToNormalizedScreen(
        vpMatrix: FloatArray,
        wx: Float,
        wy: Float,
        wz: Float,
        outNormXY: FloatArray,
    ): Boolean {
        val cx = vpMatrix[0] * wx + vpMatrix[4] * wy + vpMatrix[8] * wz + vpMatrix[12]
        val cy = vpMatrix[1] * wx + vpMatrix[5] * wy + vpMatrix[9] * wz + vpMatrix[13]
        val cw = vpMatrix[3] * wx + vpMatrix[7] * wy + vpMatrix[11] * wz + vpMatrix[15]
        if (cw <= 0.05f) return false
        val ndcX = cx / cw
        val ndcY = cy / cw
        outNormXY[0] = (ndcX + 1f) * 0.5f
        outNormXY[1] = (1f - ndcY) * 0.5f
        return true
    }

    private fun radToDeg(rad: Float): Float = (rad * 180.0 / Math.PI).toFloat()
}
