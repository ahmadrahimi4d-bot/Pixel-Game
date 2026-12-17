package com.example.scene3d

enum class ForestLandmarkId(
    val titleFa: String,
    val hintFa: String,
    val worldX: Float,
    val worldZ: Float,
    val collisionRadius: Float,
    val interactRadius: Float,
) {
    CRASH_POD(
        titleFa = "کپسول فرود پیکسل",
        hintFa = "لاشه سفینه‌ات هنوز کمی دود می‌کند",
        worldX = -5.2f,
        worldZ = -1.6f,
        collisionRadius = 1.35f,
        interactRadius = 2.9f,
    ),
    RUINED_WORKSHOP(
        titleFa = "کارگاه ویران",
        hintFa = "میز کار باستانی — تعمیر و ساخت ابزار",
        worldX = -2.4f,
        worldZ = -4.8f,
        collisionRadius = 1.30f,
        interactRadius = 2.8f,
    ),
    HOHO_ROCK(
        titleFa = "صخره‌ی هوهو",
        hintFa = "گفتگو با هوهو (نگهبان خردمند جنگل)",
        worldX = 0.6f,
        worldZ = -4.4f,
        collisionRadius = 1.55f,
        interactRadius = 3.2f,
    ),
    BROKEN_PORTAL(
        titleFa = "پورتال خاموش",
        hintFa = "رون‌های فیروزه‌ای پورتال هنوز کم‌نور می‌تپند",
        worldX = 5.4f,
        worldZ = -1.8f,
        collisionRadius = 1.35f,
        interactRadius = 3.0f,
    ),
}

enum class FloatingPopupKind {
    DAMAGE,
    HEAVY_DAMAGE,
    RESOURCE,
    XP,
    ALERT,
}

data class ToolCombatSnapshot(
    val equippedWeaponId: String = "wooden_club",
    val equippedToolId: String = "",
    val axeDurability: Long = -1L,
    val pickaxeDurability: Long = -1L,
    val shovelDurability: Long = -1L,
    val sickleDurability: Long = -1L,
    val clubDurability: Long = 60L,
    val spearDurability: Long = -1L,
)

data class WorldFloatingPopup(
    val id: Long,
    val text: String,
    val kind: FloatingPopupKind,
    val normX: Float,
    val normY: Float,
)

data class WorldAlertBadge(
    val id: String,
    val text: String,
    val isDanger: Boolean,
    val normX: Float,
    val normY: Float,
)

data class FocusedResourceHud(
    val id: String,
    val titleFa: String,
    val hp: Int,
    val maxHp: Int,
    val normX: Float,
    val normY: Float,
    val level: Int? = null,
)

data class NearbyPickupTarget(
    val id: String,
    val labelFa: String,
    val worldX: Float,
    val worldZ: Float,
)

data class NearbyCarcassTarget(
    val id: String,
    val speciesTitleFa: String,
    val carcassTitleFa: String,
)

data class RadarBlip(
    val normX: Float,
    val normZ: Float,
    val kind: ForestLandmarkId,
)

data class WorldHudSnapshot(
    val pixelX: Float = 0f,
    val pixelZ: Float = 0f,
    val pixelYaw: Float = 0.25f,
    val nearbyLandmark: ForestLandmarkId? = null,
    val nearbyPickup: NearbyPickupTarget? = null,
    val nearbyCarcass: NearbyCarcassTarget? = null,
    val radarBlips: List<RadarBlip> = emptyList(),
    val focusedResource: FocusedResourceHud? = null,
    val newPopups: List<WorldFloatingPopup> = emptyList(),
    val alertBadges: List<WorldAlertBadge> = emptyList(),
)

data class ScenePerfStats(
    val fps: Int = 60,
    val frameTimeMs: Float = 16.6f,
    val modelInstances: Int = 1,
)
