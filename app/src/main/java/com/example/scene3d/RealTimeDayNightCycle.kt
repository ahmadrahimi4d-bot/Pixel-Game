package com.example.scene3d

import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class DayNightPhase(val labelFa: String) {
    DAWN("طلوع آفتاب"),
    DAY("روز روشن"),
    DUSK("غروب طلایی"),
    NIGHT("شب مهتابی"),
}

data class AtmosphereLightingState(
    val hourOfDay: Float,
    val phase: DayNightPhase,
    val keyLightDirX: Float,
    val keyLightDirY: Float,
    val keyLightDirZ: Float,
    val keyLightColor: FloatArray,
    val keyLightIntensity: Float,
    val iblIntensity: Float,
    val iblSkyTopColor: FloatArray,
    val iblHorizonColor: FloatArray,
    val iblGroundColor: FloatArray,
    val fogColor: FloatArray,
    val fogDensity: Float,
    val fogStartDistance: Float,
    val bloomStrength: Float,
    val moteColor: FloatArray,
    val moteEmissiveStrength: Float,
    val nightFactor: Float,
)

/**
 * Real-world synchronized 24-hour solar & lunar lighting model.
 * Keeps nighttime clearly readable (cool moonlit silver-blue) while delivering warm dawn/dusk
 * shadows and crisp Westland-style daylight.
 */
object RealTimeDayNightCycle {

    private data class Keyframe(
        val hour: Float,
        val sunElevationDeg: Float,
        val sunAzimuthDeg: Float,
        val keyColor: FloatArray,
        val keyIntensity: Float,
        val iblIntensity: Float,
        val skyTop: FloatArray,
        val horizon: FloatArray,
        val ground: FloatArray,
        val fog: FloatArray,
        val fogDensity: Float,
        val fogStart: Float,
        val bloom: Float,
        val moteColor: FloatArray,
        val moteGlow: Float,
        val nightWeight: Float,
    )

    private val keyframes = listOf(
        // 00:00 — Deep clear moonlit midnight (still readable terrain)
        Keyframe(
            hour = 0.0f,
            sunElevationDeg = 46f,
            sunAzimuthDeg = 225f,
            keyColor = floatArrayOf(0.58f, 0.74f, 1.00f),
            keyIntensity = 30_000f,
            iblIntensity = 10_500f,
            skyTop = floatArrayOf(0.03f, 0.06f, 0.13f),
            horizon = floatArrayOf(0.08f, 0.14f, 0.22f),
            ground = floatArrayOf(0.02f, 0.04f, 0.06f),
            fog = floatArrayOf(0.055f, 0.095f, 0.155f),
            fogDensity = 0.015f,
            fogStart = 25f,
            bloom = 0.09f,
            moteColor = floatArrayOf(0.32f, 0.88f, 0.96f),
            moteGlow = 2.4f,
            nightWeight = 1.0f,
        ),
        // 04:45 — Pre-dawn twilight
        Keyframe(
            hour = 4.75f,
            sunElevationDeg = 22f,
            sunAzimuthDeg = 72f,
            keyColor = floatArrayOf(0.60f, 0.70f, 0.95f),
            keyIntensity = 32_000f,
            iblIntensity = 11_500f,
            skyTop = floatArrayOf(0.06f, 0.10f, 0.20f),
            horizon = floatArrayOf(0.22f, 0.20f, 0.28f),
            ground = floatArrayOf(0.04f, 0.06f, 0.08f),
            fog = floatArrayOf(0.11f, 0.14f, 0.20f),
            fogDensity = 0.016f,
            fogStart = 25f,
            bloom = 0.08f,
            moteColor = floatArrayOf(0.52f, 0.88f, 0.92f),
            moteGlow = 1.8f,
            nightWeight = 0.78f,
        ),
        // 06:15 — Golden misty forest dawn
        Keyframe(
            hour = 6.25f,
            sunElevationDeg = 22f,
            sunAzimuthDeg = 55f,
            keyColor = floatArrayOf(1.00f, 0.78f, 0.56f),
            keyIntensity = 78_000f,
            iblIntensity = 20_000f,
            skyTop = floatArrayOf(0.24f, 0.36f, 0.48f),
            horizon = floatArrayOf(0.62f, 0.48f, 0.36f),
            ground = floatArrayOf(0.09f, 0.13f, 0.08f),
            fog = floatArrayOf(0.27f, 0.30f, 0.28f),
            fogDensity = 0.015f,
            fogStart = 26f,
            bloom = 0.07f,
            moteColor = floatArrayOf(1.00f, 0.88f, 0.56f),
            moteGlow = 1.6f,
            nightWeight = 0.18f,
        ),
        // 09:00 — Crisp morning forest sun (Westland standard)
        Keyframe(
            hour = 9.0f,
            sunElevationDeg = 44f,
            sunAzimuthDeg = 42f,
            keyColor = floatArrayOf(1.00f, 0.95f, 0.86f),
            keyIntensity = 108_000f,
            iblIntensity = 25_000f,
            skyTop = floatArrayOf(0.30f, 0.46f, 0.56f),
            horizon = floatArrayOf(0.42f, 0.52f, 0.46f),
            ground = floatArrayOf(0.11f, 0.16f, 0.09f),
            fog = floatArrayOf(0.20f, 0.28f, 0.24f),
            fogDensity = 0.011f,
            fogStart = 28f,
            bloom = 0.045f,
            moteColor = floatArrayOf(1.00f, 0.94f, 0.72f),
            moteGlow = 1.25f,
            nightWeight = 0.0f,
        ),
        // 13:00 — High noon sun
        Keyframe(
            hour = 13.0f,
            sunElevationDeg = 58f,
            sunAzimuthDeg = 20f,
            keyColor = floatArrayOf(1.00f, 0.97f, 0.90f),
            keyIntensity = 115_000f,
            iblIntensity = 27_000f,
            skyTop = floatArrayOf(0.34f, 0.52f, 0.64f),
            horizon = floatArrayOf(0.44f, 0.54f, 0.48f),
            ground = floatArrayOf(0.12f, 0.18f, 0.10f),
            fog = floatArrayOf(0.21f, 0.29f, 0.25f),
            fogDensity = 0.010f,
            fogStart = 30f,
            bloom = 0.04f,
            moteColor = floatArrayOf(0.98f, 0.95f, 0.78f),
            moteGlow = 1.0f,
            nightWeight = 0.0f,
        ),
        // 16:30 — Warm afternoon sun
        Keyframe(
            hour = 16.5f,
            sunElevationDeg = 36f,
            sunAzimuthDeg = -36f,
            keyColor = floatArrayOf(1.00f, 0.89f, 0.72f),
            keyIntensity = 96_000f,
            iblIntensity = 22_000f,
            skyTop = floatArrayOf(0.28f, 0.42f, 0.52f),
            horizon = floatArrayOf(0.50f, 0.45f, 0.36f),
            ground = floatArrayOf(0.11f, 0.14f, 0.08f),
            fog = floatArrayOf(0.23f, 0.26f, 0.23f),
            fogDensity = 0.012f,
            fogStart = 27f,
            bloom = 0.055f,
            moteColor = floatArrayOf(1.00f, 0.85f, 0.55f),
            moteGlow = 1.35f,
            nightWeight = 0.0f,
        ),
        // 18:15 — Copper golden sunset
        Keyframe(
            hour = 18.25f,
            sunElevationDeg = 18f,
            sunAzimuthDeg = -58f,
            keyColor = floatArrayOf(1.00f, 0.64f, 0.38f),
            keyIntensity = 70_000f,
            iblIntensity = 17_500f,
            skyTop = floatArrayOf(0.20f, 0.22f, 0.36f),
            horizon = floatArrayOf(0.68f, 0.38f, 0.26f),
            ground = floatArrayOf(0.08f, 0.09f, 0.07f),
            fog = floatArrayOf(0.26f, 0.20f, 0.22f),
            fogDensity = 0.015f,
            fogStart = 26f,
            bloom = 0.08f,
            moteColor = floatArrayOf(1.00f, 0.72f, 0.42f),
            moteGlow = 1.7f,
            nightWeight = 0.28f,
        ),
        // 19:45 — Dusk settling into moonlit night
        Keyframe(
            hour = 19.75f,
            sunElevationDeg = 32f,
            sunAzimuthDeg = 205f,
            keyColor = floatArrayOf(0.58f, 0.72f, 0.98f),
            keyIntensity = 31_000f,
            iblIntensity = 10_800f,
            skyTop = floatArrayOf(0.04f, 0.07f, 0.15f),
            horizon = floatArrayOf(0.11f, 0.15f, 0.24f),
            ground = floatArrayOf(0.03f, 0.04f, 0.06f),
            fog = floatArrayOf(0.065f, 0.10f, 0.16f),
            fogDensity = 0.015f,
            fogStart = 25f,
            bloom = 0.09f,
            moteColor = floatArrayOf(0.35f, 0.88f, 0.95f),
            moteGlow = 2.3f,
            nightWeight = 0.92f,
        ),
        // 24:00 — Wrap to 00:00
        Keyframe(
            hour = 24.0f,
            sunElevationDeg = 46f,
            sunAzimuthDeg = 225f,
            keyColor = floatArrayOf(0.58f, 0.74f, 1.00f),
            keyIntensity = 30_000f,
            iblIntensity = 10_500f,
            skyTop = floatArrayOf(0.03f, 0.06f, 0.13f),
            horizon = floatArrayOf(0.08f, 0.14f, 0.22f),
            ground = floatArrayOf(0.02f, 0.04f, 0.06f),
            fog = floatArrayOf(0.055f, 0.095f, 0.155f),
            fogDensity = 0.015f,
            fogStart = 25f,
            bloom = 0.09f,
            moteColor = floatArrayOf(0.32f, 0.88f, 0.96f),
            moteGlow = 2.4f,
            nightWeight = 1.0f,
        ),
    )

    fun currentDeviceHourOfDay(calendar: Calendar = Calendar.getInstance()): Float {
        val h = calendar.get(Calendar.HOUR_OF_DAY)
        val m = calendar.get(Calendar.MINUTE)
        val s = calendar.get(Calendar.SECOND)
        return (h + m / 60f + s / 3600f).coerceIn(0f, 23.999f)
    }

    fun resolveHour(overrideHourOfDay: Float?, calendar: Calendar = Calendar.getInstance()): Float {
        val raw = overrideHourOfDay ?: currentDeviceHourOfDay(calendar)
        val wrapped = raw % 24f
        return if (wrapped < 0f) wrapped + 24f else wrapped
    }

    fun phaseForHour(hourOfDay: Float): DayNightPhase {
        val h = ((hourOfDay % 24f) + 24f) % 24f
        return when {
            h >= 5.0f && h < 7.5f -> DayNightPhase.DAWN
            h >= 7.5f && h < 17.0f -> DayNightPhase.DAY
            h >= 17.0f && h < 19.3f -> DayNightPhase.DUSK
            else -> DayNightPhase.NIGHT
        }
    }

    fun formatPersianClock(hourOfDay: Float): String {
        val wrapped = ((hourOfDay % 24f) + 24f) % 24f
        val totalMinutes = (wrapped * 60f).toInt().coerceIn(0, 23 * 60 + 59)
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        val hh = h.toString().padStart(2, '0')
        val mm = m.toString().padStart(2, '0')
        return toPersianDigitsString("$hh:$mm")
    }

    fun evaluate(hourOfDay: Float): AtmosphereLightingState {
        val h = ((hourOfDay % 24f) + 24f) % 24f
        var a = keyframes.first()
        var b = keyframes.last()
        for (i in 0 until keyframes.size - 1) {
            if (h >= keyframes[i].hour && h <= keyframes[i + 1].hour) {
                a = keyframes[i]
                b = keyframes[i + 1]
                break
            }
        }
        val span = (b.hour - a.hour).coerceAtLeast(0.001f)
        val rawT = ((h - a.hour) / span).coerceIn(0f, 1f)
        val t = rawT * rawT * (3f - 2f * rawT)

        val elevRad = lerp(a.sunElevationDeg, b.sunElevationDeg, t) * (PI.toFloat() / 180f)
        val azimRad = lerpDeg(a.sunAzimuthDeg, b.sunAzimuthDeg, t) * (PI.toFloat() / 180f)

        // Direction FROM light source TOWARDS ground (negative Y)
        val horizontal = cos(elevRad)
        var dx = -sin(azimRad) * horizontal
        var dy = -sin(elevRad)
        var dz = -cos(azimRad) * horizontal
        val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.001f)
        dx /= len; dy /= len; dz /= len

        return AtmosphereLightingState(
            hourOfDay = h,
            phase = phaseForHour(h),
            keyLightDirX = dx,
            keyLightDirY = dy,
            keyLightDirZ = dz,
            keyLightColor = lerpColor(a.keyColor, b.keyColor, t),
            keyLightIntensity = lerp(a.keyIntensity, b.keyIntensity, t),
            iblIntensity = lerp(a.iblIntensity, b.iblIntensity, t),
            iblSkyTopColor = lerpColor(a.skyTop, b.skyTop, t),
            iblHorizonColor = lerpColor(a.horizon, b.horizon, t),
            iblGroundColor = lerpColor(a.ground, b.ground, t),
            fogColor = lerpColor(a.fog, b.fog, t),
            fogDensity = lerp(a.fogDensity, b.fogDensity, t),
            fogStartDistance = lerp(a.fogStart, b.fogStart, t),
            bloomStrength = lerp(a.bloom, b.bloom, t),
            moteColor = lerpColor(a.moteColor, b.moteColor, t),
            moteEmissiveStrength = lerp(a.moteGlow, b.moteGlow, t),
            nightFactor = lerp(a.nightWeight, b.nightWeight, t),
        )
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun lerpDeg(a: Float, b: Float, t: Float): Float {
        var diff = (b - a) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return a + diff * t
    }

    private fun lerpColor(a: FloatArray, b: FloatArray, t: Float): FloatArray = floatArrayOf(
        lerp(a[0], b[0], t),
        lerp(a[1], b[1], t),
        lerp(a[2], b[2], t),
    )

    private fun toPersianDigitsString(text: String): String {
        val digits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        return buildString(text.length) {
            for (ch in text) {
                append(if (ch in '0'..'9') digits[ch - '0'] else ch)
            }
        }
    }
}
