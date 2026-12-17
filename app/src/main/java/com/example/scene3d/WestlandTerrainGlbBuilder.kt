package com.example.scene3d

import android.graphics.Bitmap
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure analytical terrain heightfield for the Westland-style forest clearing.
 * Keeps the central playable clearing level (~±7.5m) while rolling into gentle mossy berms outward.
 */
object WestlandTerrainField {
    const val WORLD_HALF_EXTENT = 38f

    fun heightAt(x: Float, z: Float): Float {
        val r = hypot(x, z)
        // Smooth radial ramp: playable flat central clearing (r <= 4.5m), gentle rolling Westland hills outward
        val t = ((r - 4.2f) / 11.5f).coerceIn(0f, 1f)
        val clearingFade = t * t * (3f - 2f * t)

        val micro = (sin(x * 0.45f + 0.5f) * cos(z * 0.41f - 0.3f)) * 0.028f
        val macro1 = sin(x * 0.16f + 0.3f) * cos(z * 0.14f - 0.5f) * 0.78f
        val macro2 = cos((x * 0.10f - z * 0.11f) + 1.1f) * 0.48f
        // Subtle dry creek hollow along East-South flank for organic landform contrast
        val creekDist = kotlin.math.abs((x - 7.5f) * 0.72f + (z - 3.5f) * 0.69f)
        val creekDip = -0.36f * exp(-(creekDist * creekDist) / (3.2f * 3.2f)) * clearingFade
        val outerRise = ((r - 20f).coerceAtLeast(0f) / 16f).let { u -> u * u * 1.45f }

        return micro * (0.35f + 0.65f * clearingFade) + (macro1 + macro2) * clearingFade + creekDip + outerRise
    }

    /** Natural compacted frontier campsite patch (~3.1m) and two winding forest footpaths. */
    fun pathFactorAt(x: Float, z: Float, organicJitter: Float = 0f): Float {
        val dCenter = hypot(x, z) + organicJitter * 0.75f
        val clearing = exp(-(dCenter * dCenter) / (3.15f * 3.15f))

        // Winding main Westland trail (SW <-> NE)
        val trailCurveZ = sin(x * 0.18f + 0.25f) * 2.3f + cos(x * 0.08f) * 0.75f
        val dTrail1 = kotlin.math.abs(z - trailCurveZ) + organicJitter * 0.42f
        val trail1 = exp(-(dTrail1 * dTrail1) / (1.18f * 1.18f)) * exp(-(dCenter * dCenter) / (28f * 28f))

        // Secondary trail branching NW <-> SE
        val trailCurveX = sin(z * 0.20f + 0.6f) * 1.9f
        val dTrail2 = kotlin.math.abs(x - trailCurveX) + organicJitter * 0.42f
        val trail2 = if (z < 6.5f) {
            exp(-(dTrail2 * dTrail2) / (1.05f * 1.05f)) * exp(-(dCenter * dCenter) / (24f * 24f))
        } else 0f

        return max(clearing, max(trail1 * 0.92f, trail2 * 0.84f)).coerceIn(0f, 1f)
    }
}

/**
 * Generates clean, self-contained in-memory glTF 2.0 `.glb` buffers for:
 * 1) Crisp Westland-style forest terrain with seamless 512x512 isotropic PBR Albedo + Normal +
 *    Matte Roughness maps plus rich macro per-vertex meadow/trail zone tinting.
 * 2) Soft faceted ambient forest mote for floating pollen / moonlit fireflies.
 */
object WestlandTerrainGlbBuilder {

    fun buildTerrainGlb(gridResolution: Int = 112): ByteBuffer {
        val res = gridResolution.coerceIn(48, 144)
        val vertCount = (res + 1) * (res + 1)
        val indexCount = res * res * 6
        val half = WestlandTerrainField.WORLD_HALF_EXTENT
        val worldSpan = half * 2f
        val uvScale = 22.0f // 3.45m per seamless 512x512 tile -> ~0.67cm crisp ground texel sharpness

        val positions = FloatArray(vertCount * 3)
        val normals = FloatArray(vertCount * 3)
        val tangents = FloatArray(vertCount * 4)
        val uvs = FloatArray(vertCount * 2)
        val colors = FloatArray(vertCount * 4)
        val indices = IntArray(indexCount)

        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY

        val eps = 0.25f
        var vIdx = 0
        for (gz in 0..res) {
            val fz = gz.toFloat() / res.toFloat()
            val wz = -half + fz * worldSpan
            for (gx in 0..res) {
                val fx = gx.toFloat() / res.toFloat()
                val wx = -half + fx * worldSpan
                val wy = WestlandTerrainField.heightAt(wx, wz)

                val p3 = vIdx * 3
                positions[p3] = wx
                positions[p3 + 1] = wy
                positions[p3 + 2] = wz

                if (wx < minX) minX = wx
                if (wy < minY) minY = wy
                if (wz < minZ) minZ = wz
                if (wx > maxX) maxX = wx
                if (wy > maxY) maxY = wy
                if (wz > maxZ) maxZ = wz

                // Analytical finite-difference normal
                val hL = WestlandTerrainField.heightAt(wx - eps, wz)
                val hR = WestlandTerrainField.heightAt(wx + eps, wz)
                val hD = WestlandTerrainField.heightAt(wx, wz - eps)
                val hU = WestlandTerrainField.heightAt(wx, wz + eps)
                var nx = hL - hR
                var ny = 2f * eps
                var nz = hD - hU
                val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
                nx /= nLen; ny /= nLen; nz /= nLen
                normals[p3] = nx
                normals[p3 + 1] = ny
                normals[p3 + 2] = nz

                // Tangent aligned with +X, Gram-Schmidt orthogonalized against normal
                val dotTN = nx
                var tx = 1f - dotTN * nx
                var ty = -dotTN * ny
                var tz = -dotTN * nz
                val tLen = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(1e-5f)
                tx /= tLen; ty /= tLen; tz /= tLen
                val t4 = vIdx * 4
                tangents[t4] = tx
                tangents[t4 + 1] = ty
                tangents[t4 + 2] = tz
                tangents[t4 + 3] = 1f

                val u2 = vIdx * 2
                uvs[u2] = fx * uvScale
                uvs[u2 + 1] = fz * uvScale

                // Macro vertex variation (linear space multiplier on bright baseColorTexture)
                // Vivid Westland meadow grass + mossy forest pockets + warm ochre dirt trails
                val macroNoise = fbm2d(wx * 0.16f + 11.3f, wz * 0.16f - 4.7f, octaves = 3)
                val edgeJitter = (fbm2d(wx * 0.45f - 3.1f, wz * 0.45f + 8.4f, octaves = 2) - 0.5f) * 1.4f
                val litterNoise = fbm2d(wx * 0.29f - 7.1f, wz * 0.29f + 9.2f, octaves = 2)
                val pathBlend = WestlandTerrainField.pathFactorAt(wx, wz, organicJitter = edgeJitter)
                val rEdge = (hypot(wx, wz) / half).coerceIn(0f, 1f)

                // Lush sunlit forest grass & deep moss patches (bright linear multipliers)
                val grassR = lerp(0.36f, 0.54f, macroNoise)
                val grassG = lerp(0.64f, 0.88f, macroNoise)
                val grassB = lerp(0.28f, 0.40f, macroNoise)

                // Warm dry pine-needle / autumn-leaf patches scattered naturally on meadow floor
                val leafMask = ((litterNoise - 0.56f) * 2.5f).coerceIn(0f, 1f) * (1f - pathBlend * 0.8f)
                var cr = lerp(grassR, 0.78f, leafMask * 0.58f)
                var cg = lerp(grassG, 0.64f, leafMask * 0.58f)
                var cb = lerp(grassB, 0.34f, leafMask * 0.58f)

                // Crisp natural transition into warm sun-baked Westland packed earth trails
                val smoothPath = ((pathBlend - 0.18f) / 0.64f).coerceIn(0f, 1f).let { s -> s * s * (3f - 2f * s) }
                val soilR = lerp(0.84f, 1.00f, macroNoise)
                val soilG = lerp(0.64f, 0.82f, macroNoise)
                val soilB = lerp(0.42f, 0.58f, macroNoise)
                cr = lerp(cr, soilR, smoothPath)
                cg = lerp(cg, soilG, smoothPath)
                cb = lerp(cb, soilB, smoothPath)

                // Subtle outer forest canopy shadow framing toward horizon mist
                val edgeShade = 1f - (rEdge * rEdge * 0.28f)
                colors[t4] = (cr * edgeShade).coerceIn(0.24f, 1.0f)
                colors[t4 + 1] = (cg * edgeShade).coerceIn(0.24f, 1.0f)
                colors[t4 + 2] = (cb * edgeShade).coerceIn(0.24f, 1.0f)
                colors[t4 + 3] = 1.0f

                vIdx++
            }
        }

        var iPtr = 0
        val stride = res + 1
        for (gz in 0 until res) {
            for (gx in 0 until res) {
                val i0 = gz * stride + gx
                val i1 = i0 + 1
                val i2 = i0 + stride
                val i3 = i2 + 1
                indices[iPtr++] = i0
                indices[iPtr++] = i2
                indices[iPtr++] = i1
                indices[iPtr++] = i1
                indices[iPtr++] = i2
                indices[iPtr++] = i3
            }
        }

        // Generate seamless 512x512 PBR Albedo, Normal, Metallic-Roughness PNGs
        val textures = generateSeamlessTerrainTextures(size = 512)

        return packGlb(
            positions = positions,
            normals = normals,
            tangents = tangents,
            uvs = uvs,
            colors = colors,
            indices = indices,
            minPos = floatArrayOf(minX, minY, minZ),
            maxPos = floatArrayOf(maxX, maxY, maxZ),
            albedoPng = textures.albedoPng,
            normalPng = textures.normalPng,
            metallicRoughnessPng = textures.metallicRoughnessPng,
        )
    }

    /**
     * Builds a tiny faceted emissive crystal/orb used for drifting forest dust & moonlit spores.
     */
    fun buildMoteGlb(): ByteBuffer {
        val r = 0.042f
        val positions = floatArrayOf(
            0f, r, 0f,
            r, 0f, 0f,
            0f, 0f, r,
            -r, 0f, 0f,
            0f, 0f, -r,
            0f, -r, 0f,
        )
        val normals = floatArrayOf(
            0f, 1f, 0f,
            1f, 0f, 0f,
            0f, 0f, 1f,
            -1f, 0f, 0f,
            0f, 0f, -1f,
            0f, -1f, 0f,
        )
        val indices = intArrayOf(
            0, 2, 1,
            0, 3, 2,
            0, 4, 3,
            0, 1, 4,
            5, 1, 2,
            5, 2, 3,
            5, 3, 4,
            5, 4, 1,
        )

        val posBytes = floatArrayToLeBytes(positions)
        val normBytes = floatArrayToLeBytes(normals)
        val idxBytes = intArrayToLeBytes(indices)

        val posOffset = 0
        val normOffset = posBytes.size
        val idxOffset = normOffset + normBytes.size
        val binRawSize = idxOffset + idxBytes.size
        val binPadded = pad4(binRawSize)

        val json = JSONObject().apply {
            put("asset", JSONObject().put("version", "2.0").put("generator", "FGStudioWestlandBuilder"))
            put("scene", 0)
            put("scenes", JSONArray().put(JSONObject().put("nodes", JSONArray().put(0))))
            put("nodes", JSONArray().put(JSONObject().put("mesh", 0)))
            put(
                "materials",
                JSONArray().put(
                    JSONObject().apply {
                        put("name", "MoteMat")
                        put(
                            "pbrMetallicRoughness",
                            JSONObject().apply {
                                put("baseColorFactor", JSONArray(listOf(1.0, 0.96, 0.80, 1.0)))
                                put("metallicFactor", 0.0)
                                put("roughnessFactor", 0.35)
                            },
                        )
                        put("emissiveFactor", JSONArray(listOf(1.0, 0.92, 0.68)))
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
                                        .put("NORMAL", 1),
                                )
                                put("indices", 2)
                                put("material", 0)
                            },
                        ),
                    ),
                ),
            )
            put("buffers", JSONArray().put(JSONObject().put("byteLength", binPadded)))
            put(
                "bufferViews",
                JSONArray()
                    .put(bv(0, posOffset, posBytes.size, 34962))
                    .put(bv(0, normOffset, normBytes.size, 34962))
                    .put(bv(0, idxOffset, idxBytes.size, 34963)),
            )
            put(
                "accessors",
                JSONArray()
                    .put(
                        accessor(0, 5126, 6, "VEC3").apply {
                            put("min", JSONArray(listOf(-r.toDouble(), -r.toDouble(), -r.toDouble())))
                            put("max", JSONArray(listOf(r.toDouble(), r.toDouble(), r.toDouble())))
                        },
                    )
                    .put(accessor(1, 5126, 6, "VEC3"))
                    .put(accessor(2, 5125, indices.size, "SCALAR")),
            )
        }

        val jsonBytes = json.toString().toByteArray(Charsets.UTF_8)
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
            put(posBytes)
            put(normBytes)
            put(idxBytes)
            repeat(binPadded - binRawSize) { put(0.toByte()) }
            rewind()
        }
    }

    private data class TerrainTextures(
        val albedoPng: ByteArray,
        val normalPng: ByteArray,
        val metallicRoughnessPng: ByteArray,
    )

    private fun generateSeamlessTerrainTextures(size: Int): TerrainTextures {
        val count = size * size
        val heightBuf = FloatArray(count)
        val albedoPx = IntArray(count)
        val mrPx = IntArray(count)
        val normalPx = IntArray(count)

        // Precompute seamless isotropic earth/turf detail & micro-heightfield
        for (y in 0 until size) {
            val fy = y.toFloat() / size.toFloat()
            for (x in 0 until size) {
                val fx = x.toFloat() / size.toFloat()

                val nBroad = periodicFbm(fx, fy, baseFreq = 5, octaves = 4)
                val nMedium = periodicFbm(fx + 0.37f, fy + 0.61f, baseFreq = 14, octaves = 3)
                val nClump = periodicFbm(fx + 0.19f, fy + 0.83f, baseFreq = 26, octaves = 2)
                val nGrain = periodicValueNoise(fx * 56f, fy * 56f, 56)
                val nFine = periodicValueNoise(fx * 112f + 13.7f, fy * 112f + 27.3f, 112)

                // Dual-scale isotropic pebbles & stones (creates unmistakable crisp surface grit)
                val pebbleCoarse = periodicPebbleBump(fx, fy, grid = 12)
                val pebbleFine = periodicPebbleBump(fx + 0.43f, fy + 0.29f, grid = 28)
                val pebble = max(pebbleCoarse, pebbleFine * 0.72f)

                // Combine height for crisp tangent-space normal map
                val h = nBroad * 0.28f + nMedium * 0.24f + nClump * 0.16f + nGrain * 0.12f + nFine * 0.06f + pebble * 0.56f
                val idx = y * size + x
                heightBuf[idx] = h

                // Bright neutral-warm detail base (0.58..0.94) so multiplying by COLOR_0 stays vibrant & crisp
                val clodMix = (nBroad * 0.55f + nMedium * 0.45f).coerceIn(0f, 1f)
                val turfSpeck = ((nClump - 0.44f) * 2.4f).coerceIn(0f, 1f)
                val grit = (nGrain - 0.5f) * 0.20f + (nFine - 0.5f) * 0.12f

                var r = lerp(0.68f, 0.88f, clodMix) + grit
                var g = lerp(0.66f, 0.86f, clodMix) + grit
                var b = lerp(0.60f, 0.78f, clodMix) + grit * 0.85f

                // Rich organic dark soil/moss pockets between clumps (adds depth without darkening whole map)
                val pocket = (1f - turfSpeck) * (1f - clodMix * 0.65f)
                r = lerp(r, 0.54f, pocket * 0.46f)
                g = lerp(g, 0.56f, pocket * 0.42f)
                b = lerp(b, 0.48f, pocket * 0.48f)

                // Crisp river pebbles & grit stones (light warm limestone / slate accents)
                if (pebble > 0.12f) {
                    val pMix = ((pebble - 0.12f) / 0.55f).coerceIn(0f, 1f)
                    r = lerp(r, 0.86f, pMix * 0.68f)
                    g = lerp(g, 0.83f, pMix * 0.68f)
                    b = lerp(b, 0.76f, pMix * 0.68f)
                }

                // Scattered tiny fallen dry forest leaves & twigs
                val leafPulse = periodicValueNoise(fx * 24f + 5.1f, fy * 24f + 19.4f, 24)
                val leafSpot = periodicValueNoise(fx * 64f + 11.2f, fy * 64f + 3.9f, 64)
                if (leafPulse > 0.68f && leafSpot > 0.72f) {
                    val lm = (((leafPulse - 0.68f) / 0.32f) * ((leafSpot - 0.72f) / 0.28f)).coerceIn(0f, 1f)
                    r = lerp(r, 0.90f, lm * 0.80f)
                    g = lerp(g, 0.66f, lm * 0.80f)
                    b = lerp(b, 0.42f, lm * 0.80f)
                }

                // Subtle crevice micro-occlusion
                val microAo = (0.82f + h * 0.26f).coerceIn(0.70f, 1.04f)
                val ri = (r * microAo * 255f).toInt().coerceIn(0, 255)
                val gi = (g * microAo * 255f).toInt().coerceIn(0, 255)
                val bi = (b * microAo * 255f).toInt().coerceIn(0, 255)
                albedoPx[idx] = (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi

                // Matte organic ground roughness (0.84..0.97) — zero metallic glare
                val baseRough = lerp(0.86f, 0.97f, turfSpeck)
                val pebbleSmooth = if (pebble > 0.16f) -0.10f * ((pebble - 0.16f) / 0.60f).coerceIn(0f, 1f) else 0f
                val roughByte = ((baseRough + pebbleSmooth + (nFine - 0.5f) * 0.04f).coerceIn(0.72f, 0.99f) * 255f).toInt()
                mrPx[idx] = (0xFF shl 24) or (0 shl 16) or (roughByte shl 8) or 0
            }
        }

        // Compute wrapped tangent-space normal map from heightBuf
        val normalStrength = 3.1f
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

                val dx = (hL - hR) * normalStrength
                val dy = (hU - hD) * normalStrength
                val dz = 1.0f
                val inv = 1f / sqrt(dx * dx + dy * dy + dz * dz)

                val nxByte = (((dx * inv) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                val nyByte = (((dy * inv) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                val nzByte = (((dz * inv) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                normalPx[y * size + x] = (0xFF shl 24) or (nxByte shl 16) or (nyByte shl 8) or nzByte
            }
        }

        return TerrainTextures(
            albedoPng = encodePixelsToPng(albedoPx, size, size),
            normalPng = encodePixelsToPng(normalPx, size, size),
            metallicRoughnessPng = encodePixelsToPng(mrPx, size, size),
        )
    }

    private fun encodePixelsToPng(pixels: IntArray, w: Int, h: Int): ByteArray {
        val bmp = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
        return try {
            ByteArrayOutputStream(w * h).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.toByteArray()
            }
        } finally {
            bmp.recycle()
        }
    }

    private fun packGlb(
        positions: FloatArray,
        normals: FloatArray,
        tangents: FloatArray,
        uvs: FloatArray,
        colors: FloatArray,
        indices: IntArray,
        minPos: FloatArray,
        maxPos: FloatArray,
        albedoPng: ByteArray,
        normalPng: ByteArray,
        metallicRoughnessPng: ByteArray,
    ): ByteBuffer {
        val posBytes = floatArrayToLeBytes(positions)
        val normBytes = floatArrayToLeBytes(normals)
        val tanBytes = floatArrayToLeBytes(tangents)
        val uvBytes = floatArrayToLeBytes(uvs)
        val colBytes = floatArrayToLeBytes(colors)
        val idxBytes = intArrayToLeBytes(indices)

        var cursor = 0
        val posOff = cursor; cursor += posBytes.size
        val normOff = cursor; cursor += normBytes.size
        val tanOff = cursor; cursor += tanBytes.size
        val uvOff = cursor; cursor += uvBytes.size
        val colOff = cursor; cursor += colBytes.size
        val idxOff = cursor; cursor += idxBytes.size

        // Align PNG images on 4-byte boundaries inside BIN chunk
        val albOff = pad4(cursor); cursor = albOff + albedoPng.size
        val nrmOff = pad4(cursor); cursor = nrmOff + normalPng.size
        val mrOff = pad4(cursor); cursor = mrOff + metallicRoughnessPng.size
        val binRawSize = cursor
        val binPadded = pad4(binRawSize)

        val vertCount = positions.size / 3
        val json = JSONObject().apply {
            put("asset", JSONObject().put("version", "2.0").put("generator", "FGStudioWestlandBuilder"))
            put("scene", 0)
            put("scenes", JSONArray().put(JSONObject().put("nodes", JSONArray().put(0))))
            put("nodes", JSONArray().put(JSONObject().put("mesh", 0)))
            put(
                "samplers",
                JSONArray().put(
                    JSONObject()
                        .put("magFilter", 9729) // LINEAR
                        .put("minFilter", 9987) // LINEAR_MIPMAP_LINEAR
                        .put("wrapS", 10497)    // REPEAT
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
                        put("name", "WestlandForestGround")
                        put(
                            "pbrMetallicRoughness",
                            JSONObject().apply {
                                put("baseColorTexture", JSONObject().put("index", 0))
                                put("metallicFactor", 0.0)
                                put("roughnessFactor", 1.0)
                                put("metallicRoughnessTexture", JSONObject().put("index", 2))
                            },
                        )
                        put("normalTexture", JSONObject().put("index", 1).put("scale", 1.05))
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
            put(
                "bufferViews",
                JSONArray()
                    .put(bv(0, posOff, posBytes.size, 34962))
                    .put(bv(0, normOff, normBytes.size, 34962))
                    .put(bv(0, tanOff, tanBytes.size, 34962))
                    .put(bv(0, uvOff, uvBytes.size, 34962))
                    .put(bv(0, colOff, colBytes.size, 34962))
                    .put(bv(0, idxOff, idxBytes.size, 34963))
                    .put(bv(0, albOff, albedoPng.size, null))
                    .put(bv(0, nrmOff, normalPng.size, null))
                    .put(bv(0, mrOff, metallicRoughnessPng.size, null)),
            )
            put(
                "accessors",
                JSONArray()
                    .put(
                        accessor(0, 5126, vertCount, "VEC3").apply {
                            put("min", JSONArray(listOf(minPos[0].toDouble(), minPos[1].toDouble(), minPos[2].toDouble())))
                            put("max", JSONArray(listOf(maxPos[0].toDouble(), maxPos[1].toDouble(), maxPos[2].toDouble())))
                        },
                    )
                    .put(accessor(1, 5126, vertCount, "VEC3"))
                    .put(accessor(2, 5126, vertCount, "VEC4"))
                    .put(accessor(3, 5126, vertCount, "VEC2"))
                    .put(accessor(4, 5126, vertCount, "VEC4"))
                    .put(accessor(5, 5125, indices.size, "SCALAR")),
            )
        }

        val jsonBytes = json.toString().toByteArray(Charsets.UTF_8)
        val jsonPadded = pad4(jsonBytes.size)
        val totalLen = 12 + 8 + jsonPadded + 8 + binPadded

        return ByteBuffer.allocateDirect(totalLen).order(ByteOrder.LITTLE_ENDIAN).apply {
            // Header
            putInt(0x46546C67)
            putInt(2)
            putInt(totalLen)

            // JSON Chunk
            putInt(jsonPadded)
            putInt(0x4E4F534A)
            put(jsonBytes)
            repeat(jsonPadded - jsonBytes.size) { put(0x20.toByte()) }

            // BIN Chunk
            putInt(binPadded)
            putInt(0x004E4942)
            put(posBytes)
            put(normBytes)
            put(tanBytes)
            put(uvBytes)
            put(colBytes)
            put(idxBytes)

            writeAtPadding(this, albOff - idxOff - idxBytes.size)
            put(albedoPng)
            writeAtPadding(this, nrmOff - albOff - albedoPng.size)
            put(normalPng)
            writeAtPadding(this, mrOff - nrmOff - normalPng.size)
            put(metallicRoughnessPng)
            repeat(binPadded - binRawSize) { put(0.toByte()) }
            rewind()
        }
    }

    private fun writeAtPadding(buf: ByteBuffer, padBytes: Int) {
        if (padBytes > 0) repeat(padBytes) { buf.put(0.toByte()) }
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

    private fun floatArrayToLeBytes(src: FloatArray): ByteArray {
        val bb = ByteBuffer.allocate(src.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        bb.asFloatBuffer().put(src)
        return bb.array()
    }

    private fun intArrayToLeBytes(src: IntArray): ByteArray {
        val bb = ByteBuffer.allocate(src.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        bb.asIntBuffer().put(src)
        return bb.array()
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun hash2(ix: Int, iy: Int): Float {
        var n = ix * 374761393 + iy * 668265263
        n = (n xor (n ushr 13)) * 1274126177
        n = n xor (n ushr 16)
        return ((n and 0x7fffffff).toFloat() / 0x7fffffff.toFloat())
    }

    private fun valueNoise2d(x: Float, y: Float): Float {
        val ix = floor(x).toInt()
        val iy = floor(y).toInt()
        val fx = x - ix
        val fy = y - iy
        val ux = fx * fx * (3f - 2f * fx)
        val uy = fy * fy * (3f - 2f * fy)
        val a = hash2(ix, iy)
        val b = hash2(ix + 1, iy)
        val c = hash2(ix, iy + 1)
        val d = hash2(ix + 1, iy + 1)
        return lerp(lerp(a, b, ux), lerp(c, d, ux), uy)
    }

    private fun fbm2d(x: Float, y: Float, octaves: Int): Float {
        var sum = 0f
        var amp = 0.5f
        var norm = 0f
        var fx = x
        var fy = y
        for (i in 0 until octaves) {
            sum += amp * valueNoise2d(fx, fy)
            norm += amp
            amp *= 0.5f
            fx *= 2.03f
            fy *= 2.03f
        }
        return if (norm > 0f) sum / norm else 0f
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

    private fun periodicPebbleBump(fx: Float, fy: Float, grid: Int): Float {
        val gx = fx * grid
        val gy = fy * grid
        val ix = floor(gx).toInt()
        val iy = floor(gy).toInt()
        var bestDist = 1.5f
        var seedRadius = 0.2f

        for (dy in -1..1) {
            for (dx in -1..1) {
                val cx = (((ix + dx) % grid) + grid) % grid
                val cy = (((iy + dy) % grid) + grid) % grid
                val px = (ix + dx) + 0.18f + hash2(cx * 3 + 1, cy * 5 + 2) * 0.64f
                val py = (iy + dy) + 0.18f + hash2(cx * 7 + 3, cy * 11 + 4) * 0.64f
                val dist = hypot(gx - px, gy - py)
                if (dist < bestDist) {
                    bestDist = dist
                    seedRadius = 0.14f + hash2(cx * 13 + 7, cy * 17 + 9) * 0.14f
                }
            }
        }
        val activeMask = if (seedRadius > 0.215f) 1f else 0f
        val norm = (1f - (bestDist / seedRadius)).coerceIn(0f, 1f)
        return norm * norm * activeMask
    }
}
