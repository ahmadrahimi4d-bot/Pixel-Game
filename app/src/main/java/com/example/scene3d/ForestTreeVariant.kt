package com.example.scene3d

/**
 * The four approved hand-painted gouache 3D forest tree species
 * matching the concept sheet (`/src/assets/images/tree_models_concept_1797616891934.jpg`).
 */
enum class ForestTreeVariant(
    val titleFa: String,
    val specFa: String,
    val heightMeters: Float,
    val focusHeightMeters: Float,
    val defaultOrbitDistance: Float,
    val defaultYawDeg: Float,
) {
    BROADLEAF_OAK(
        titleFa = "بلوط تنومند",
        specFa = "سبک نقاشی با دست · ارتفاع ۴.۸ متر",
        heightMeters = 4.8f,
        focusHeightMeters = 2.25f,
        defaultOrbitDistance = 9.6f,
        defaultYawDeg = 22f,
    ),
    SLENDER_YOUNG(
        titleFa = "درخت جوان",
        specFa = "سبک نقاشی با دست · ارتفاع ۴.۶ متر",
        heightMeters = 4.6f,
        focusHeightMeters = 2.20f,
        defaultOrbitDistance = 9.2f,
        defaultYawDeg = 18f,
    ),
    LAYERED_PINE(
        titleFa = "کاج چندطبقه",
        specFa = "سبک نقاشی با دست · ارتفاع ۵.۷ متر",
        heightMeters = 5.7f,
        focusHeightMeters = 2.65f,
        defaultOrbitDistance = 10.8f,
        defaultYawDeg = 24f,
    ),
    GNARLED_ANCIENT_OAK(
        titleFa = "بلوط کهنسال",
        specFa = "سبک نقاشی با دست · ارتفاع ۴.۹ متر",
        heightMeters = 4.9f,
        focusHeightMeters = 2.25f,
        defaultOrbitDistance = 10.4f,
        defaultYawDeg = 20f,
    ),
}
