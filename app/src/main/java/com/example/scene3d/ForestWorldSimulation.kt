package com.example.scene3d

import com.example.game.GameItemCatalog
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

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

enum class PickupKind(
    val itemId: String,
    val labelFa: String,
    val xpReward: Long,
    val extraDeltas: Map<String, Long> = emptyMap(),
) {
    FLINT(itemId = "flint", labelFa = "چخماق", xpReward = 8L),
    BRANCH(
        itemId = "branch",
        labelFa = "شاخه",
        xpReward = 8L,
        extraDeltas = mapOf("fiber" to 1L),
    ),
}

enum class HarvestNodeKind(
    val requiredToolId: String?,
    val requiredToolLabelFa: String,
) {
    SOFT_TREE(requiredToolId = null, requiredToolLabelFa = "تبر سنگی"),
    HARD_TREE(requiredToolId = "stone_axe", requiredToolLabelFa = "تبر سنگی"),
    ORE_ROCK(requiredToolId = "stone_pickaxe", requiredToolLabelFa = "کلنگ سنگی"),
    FIBER_BUSH(requiredToolId = null, requiredToolLabelFa = "داس سنگی"),
    CLAY_SPOT(requiredToolId = "stone_shovel", requiredToolLabelFa = "بیل سنگی"),
}

enum class FloatingPopupKind {
    DAMAGE,
    HEAVY_DAMAGE,
    RESOURCE,
    XP,
    ALERT,
}

data class FocusedTargetDescriptor(
    val id: String,
    val titleFa: String,
    val hp: Int,
    val maxHp: Int,
    val worldX: Float,
    val worldY: Float,
    val worldZ: Float,
)

data class WorldPickupNode(
    val id: String,
    val kind: PickupKind,
    val worldX: Float,
    val worldZ: Float,
    val yaw: Float,
    var active: Boolean = true,
    var respawnSec: Float = 0f,
)

data class HarvestTreeNode(
    val id: String,
    val titleFa: String,
    val kind: HarvestNodeKind,
    val worldX: Float,
    val worldZ: Float,
    val yaw: Float,
    val scale: Float = 1f,
    val scaleY: Float = scale,
    val collisionRadius: Float = 0.56f,
    val popupHeight: Float = 1.55f,
    val barHeight: Float = 2.85f,
    val maxHp: Int = 60,
    var hp: Int = maxHp,
    var active: Boolean = true,
    var hitShakeSec: Float = 0f,
    var respawnSec: Float = 0f,
)

data class ToolCombatSnapshot(
    val equippedWeaponId: String = "wooden_club",
    val equippedToolId: String = "",
    val axeDurability: Long = -1L,
    val pickaxeDurability: Long = -1L,
    val shovelDurability: Long = -1L,
    val sickleDurability: Long = -1L,
    val clubDurability: Long = 60L,
    val spearDurability: Long = -1L,
) {
    fun durabilityOf(itemId: String): Long = when (itemId) {
        "stone_axe" -> axeDurability
        "stone_pickaxe" -> pickaxeDurability
        "stone_shovel" -> shovelDurability
        "stone_sickle" -> sickleDurability
        "wooden_club" -> clubDurability
        "stone_spear" -> spearDurability
        else -> -1L
    }
}

data class PendingWorldPopup(
    val id: Long,
    val text: String,
    val kind: FloatingPopupKind,
    val worldX: Float,
    val worldY: Float,
    val worldZ: Float,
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

data class ActiveAnimalAlertDescriptor(
    val id: String,
    val text: String,
    val isDanger: Boolean,
    val worldX: Float,
    val worldY: Float,
    val worldZ: Float,
)

data class FocusedResourceHud(
    val id: String,
    val titleFa: String,
    val hp: Int,
    val maxHp: Int,
    val normX: Float,
    val normY: Float,
)

data class NearbyPickupTarget(
    val id: String,
    val kind: PickupKind,
    val worldX: Float,
    val worldZ: Float,
)

data class NearbyCarcassTarget(
    val id: String,
    val speciesTitleFa: String,
    val carcassTitleFa: String,
)

data class PendingCarcassLootOpen(
    val carcassId: String,
    val speciesTitleFa: String,
    val drops: Map<String, Long>,
)

data class PendingGatherReward(
    val itemDeltas: Map<String, Long>,
    val xpGain: Long,
    val durabilityUsed: Map<String, Long> = emptyMap(),
    val smallPreyDelta: Long = 0L,
    val predatorsDelta: Long = 0L,
    val carcassesSkinnedDelta: Long = 0L,
    val playerDamageTaken: Double = 0.0,
)

data class RadarBlip(
    val normX: Float,
    val normZ: Float,
    val kind: ForestLandmarkId,
)

data class WorldHudSnapshot(
    val pixelX: Float = -1.8f,
    val pixelZ: Float = 0.9f,
    val pixelYaw: Float = 0.25f,
    val nearbyLandmark: ForestLandmarkId? = null,
    val nearbyPickup: NearbyPickupTarget? = null,
    val nearbyCarcass: NearbyCarcassTarget? = null,
    val radarBlips: List<RadarBlip> = emptyList(),
    val focusedResource: FocusedResourceHud? = null,
    val newPopups: List<WorldFloatingPopup> = emptyList(),
    val alertBadges: List<WorldAlertBadge> = emptyList(),
)

/**
 * Deterministic 60fps world simulation for Phase 1 & Phase 2 Step 2-1:
 * - 8-directional locomotion, Dash, manual pickup targeting, 3-hit melee combo + heavy strike
 * - Resource gating (Hardwood Oaks need Stone Axe, Ore Rocks need Pickaxe, Clay needs Shovel)
 * - Auto-tool selection near matching nodes, durability loss (-1/hit), and -40% speed penalty below 25%
 */
class ForestWorldSimulation {
    var pixelX: Float = -1.8f
        private set
    var pixelZ: Float = 0.9f
        private set
    var pixelYaw: Float = 0.28f
        private set
    var pixelSpeedNorm: Float = 0f
        private set
    var pixelWalkPhase: Float = 0f
        private set

    var narenjX: Float = -0.65f
        private set
    var narenjZ: Float = 1.35f
        private set
    var narenjYaw: Float = -0.15f
        private set
    var narenjSpeedNorm: Float = 0f
        private set
    var narenjWalkPhase: Float = 0f
        private set

    var hohoYaw: Float = 0.1f
        private set

    var elapsedSec: Float = 0f
        private set

    var cameraShakeTrauma: Float = 0f
        private set

    private var dashTimerSec: Float = 0f
    private var attackTimerSec: Float = 0f
    private var attackDurationSec: Float = 0.28f
    private var pickupAnimTimerSec: Float = 0f
    private var comboResetTimerSec: Float = 0f
    var activeComboStep: Int = 1
        private set
    var activeAttackHeavy: Boolean = false
        private set
    var activeWeaponSlot: Int = 0
        private set

    private var lastHandledAttackSeq: Int = 0
    private var lastHandledDashSeq: Int = 0
    private var lastHandledPickupSeq: Int = 0
    private var lastHandledTrapSeq: Int = 0
    private var lastHandledOpenCarcassSeq: Int = 0
    private var nextPopupId: Long = 1L

    private val clearingLimitRadius = 10.2f
    private val pickupReachRadius = 1.55f

    // Step 2-2 Wildlife, Carcasses & Rope Traps
    val animals: List<WildAnimalEntity> = listOf(
        WildAnimalEntity("rabbit_0", AnimalSpecies.RABBIT, -0.7f, 3.6f, yaw = 0.6f),
        WildAnimalEntity("rabbit_1", AnimalSpecies.RABBIT, 4.3f, 1.3f, yaw = -1.1f),
        WildAnimalEntity("pheasant_0", AnimalSpecies.PHEASANT, -4.4f, -1.9f, yaw = 0.9f),
        WildAnimalEntity("pheasant_1", AnimalSpecies.PHEASANT, 2.7f, -3.3f, yaw = -0.7f),
        WildAnimalEntity("boar_0", AnimalSpecies.BOAR, 6.2f, 2.2f, yaw = -1.9f),
        WildAnimalEntity("boar_1", AnimalSpecies.BOAR, -6.2f, 2.4f, yaw = 1.4f),
        WildAnimalEntity("deer_0", AnimalSpecies.DEER, 1.6f, 6.3f, yaw = 2.6f),
        WildAnimalEntity("coyote_0", AnimalSpecies.COYOTE, -6.7f, -5.8f, yaw = 0.8f),
    )

    val carcasses: List<AnimalCarcassNode> = animals.map { animal ->
        AnimalCarcassNode(id = "carcass_${animal.id}", species = animal.species)
    }

    val worldTraps: List<WorldTrapNode> = List(8) { idx ->
        WorldTrapNode(id = "trap_$idx")
    }

    // Starting flints & fallen branches placed along readable clearing paths
    val pickups: List<WorldPickupNode> = listOf(
        WorldPickupNode("flint_1", PickupKind.FLINT, -0.3f, 2.0f, 0.4f),
        WorldPickupNode("flint_2", PickupKind.FLINT, -3.4f, 0.2f, 1.3f),
        WorldPickupNode("flint_3", PickupKind.FLINT, 2.1f, 0.5f, 2.1f),
        WorldPickupNode("flint_4", PickupKind.FLINT, 3.6f, -3.1f, 0.7f),
        WorldPickupNode("flint_5", PickupKind.FLINT, -4.5f, -3.5f, 2.5f),
        WorldPickupNode("flint_6", PickupKind.FLINT, 1.2f, 4.1f, 1.8f),
        WorldPickupNode("flint_7", PickupKind.FLINT, -2.5f, 4.3f, 0.9f),
        WorldPickupNode("flint_8", PickupKind.FLINT, 5.2f, 1.8f, 2.9f),
        WorldPickupNode("branch_1", PickupKind.BRANCH, -5.6f, 1.4f, 0.5f),
        WorldPickupNode("branch_2", PickupKind.BRANCH, 4.8f, 4.1f, 1.6f),
        WorldPickupNode("branch_3", PickupKind.BRANCH, -1.3f, -2.2f, 2.4f),
        WorldPickupNode("branch_4", PickupKind.BRANCH, 6.2f, -4.1f, 0.9f),
        WorldPickupNode("branch_5", PickupKind.BRANCH, -6.5f, -3.8f, 2.0f),
    )

    // Harvestable timber trees: 3 young pines (softwood) + 2 oak hardwoods (gated behind Stone Axe)
    val harvestTrees: List<HarvestTreeNode> = listOf(
        HarvestTreeNode("tree_0", "درخت کاج جوان", HarvestNodeKind.SOFT_TREE, -4.4f, 3.5f, 0.35f, scale = 0.96f, maxHp = 60),
        HarvestTreeNode("tree_1", "درخت کاج جوان", HarvestNodeKind.SOFT_TREE, 4.4f, 3.4f, 1.55f, scale = 1.02f, maxHp = 60),
        HarvestTreeNode("tree_2", "درخت بلوط سخت", HarvestNodeKind.HARD_TREE, -6.9f, -4.4f, 2.40f, scale = 1.08f, maxHp = 100),
        HarvestTreeNode("tree_3", "درخت بلوط سخت", HarvestNodeKind.HARD_TREE, 6.8f, -4.5f, 0.85f, scale = 1.04f, maxHp = 100),
        HarvestTreeNode("tree_4", "درخت کاج جنگلی", HarvestNodeKind.SOFT_TREE, 0.3f, 5.4f, 2.05f, scale = 0.94f, maxHp = 60),
    )

    // Step 2-1 Ore Boulders (require Stone Pickaxe) + Clay Spots (require Stone Shovel)
    val harvestRocks: List<HarvestTreeNode> = listOf(
        HarvestTreeNode("rock_0", "تخته‌سنگ معدن", HarvestNodeKind.ORE_ROCK, -7.5f, -0.4f, 0.2f, scale = 0.92f, scaleY = 0.92f, collisionRadius = 0.62f, popupHeight = 0.95f, barHeight = 1.45f, maxHp = 65),
        HarvestTreeNode("rock_1", "تخته‌سنگ معدن", HarvestNodeKind.ORE_ROCK, 7.6f, -0.6f, 1.4f, scale = 0.88f, scaleY = 0.88f, collisionRadius = 0.58f, popupHeight = 0.95f, barHeight = 1.45f, maxHp = 65),
        HarvestTreeNode("rock_2", "تخته‌سنگ معدن", HarvestNodeKind.ORE_ROCK, 3.4f, -6.8f, 2.7f, scale = 0.95f, scaleY = 0.95f, collisionRadius = 0.64f, popupHeight = 0.95f, barHeight = 1.45f, maxHp = 65),
        HarvestTreeNode("clay_0", "بستر خاک رس", HarvestNodeKind.CLAY_SPOT, -3.5f, 1.9f, 0.6f, scale = 0.72f, scaleY = 0.24f, collisionRadius = 0.0f, popupHeight = 0.65f, barHeight = 1.05f, maxHp = 45),
        HarvestTreeNode("clay_1", "بستر خاک رس", HarvestNodeKind.CLAY_SPOT, 3.8f, 1.6f, 2.1f, scale = 0.72f, scaleY = 0.24f, collisionRadius = 0.0f, popupHeight = 0.65f, barHeight = 1.05f, maxHp = 45),
    )

    // Step 2-1 Fiber Fern Bushes (fast cut with Stone Sickle, slow with bare hands)
    val harvestBushes: List<HarvestTreeNode> = listOf(
        HarvestTreeNode("bush_0", "بوته الیاف", HarvestNodeKind.FIBER_BUSH, -4.1f, -3.4f, 0.5f, scale = 1.05f, collisionRadius = 0f, popupHeight = 0.75f, barHeight = 1.25f, maxHp = 30),
        HarvestTreeNode("bush_1", "بوته الیاف", HarvestNodeKind.FIBER_BUSH, 4.2f, -3.5f, 1.3f, scale = 1.05f, collisionRadius = 0f, popupHeight = 0.75f, barHeight = 1.25f, maxHp = 30),
        HarvestTreeNode("bush_2", "بوته الیاف", HarvestNodeKind.FIBER_BUSH, -0.9f, -5.8f, 2.1f, scale = 1.10f, collisionRadius = 0f, popupHeight = 0.75f, barHeight = 1.25f, maxHp = 30),
        HarvestTreeNode("bush_3", "بوته الیاف", HarvestNodeKind.FIBER_BUSH, 2.4f, -5.6f, 0.8f, scale = 1.10f, collisionRadius = 0f, popupHeight = 0.75f, barHeight = 1.25f, maxHp = 30),
    )

    private var focusedNodeId: String? = null
    private var focusedAnimalId: String? = null
    private var focusedCarcassId: String? = null
    private var focusTimerSec: Float = 0f
    private var targetedPickupId: String? = null
    var playerShielding: Boolean = false
        private set

    private val pendingPopups = ArrayList<PendingWorldPopup>(8)
    private val pendingRewards = ArrayList<PendingGatherReward>(4)
    private val pendingCarcassOpens = ArrayList<PendingCarcassLootOpen>(2)

    fun step(
        dtSec: Float,
        joyX: Float,
        joyY: Float,
        dashTriggerSeq: Int,
        attackTriggerSeq: Int,
        attackIsHeavy: Boolean,
        pickupTriggerSeq: Int,
        placeTrapTriggerSeq: Int = 0,
        openCarcassTriggerSeq: Int = 0,
        selectedWeaponSlot: Int,
        shielding: Boolean = false,
        toolState: ToolCombatSnapshot = ToolCombatSnapshot(),
    ) {
        val dt = dtSec.coerceIn(0.001f, 0.05f)
        elapsedSec += dt
        activeWeaponSlot = selectedWeaponSlot
        playerShielding = shielding

        if (cameraShakeTrauma > 0f) {
            cameraShakeTrauma = (cameraShakeTrauma - dt * 2.6f).coerceAtLeast(0f)
        }
        if (focusTimerSec > 0f) {
            focusTimerSec = (focusTimerSec - dt).coerceAtLeast(0f)
            if (focusTimerSec <= 0f) {
                focusedNodeId = null
                focusedAnimalId = null
                focusedCarcassId = null
            }
        }

        if (dashTriggerSeq != lastHandledDashSeq) {
            lastHandledDashSeq = dashTriggerSeq
            dashTimerSec = 0.22f
        }
        if (dashTimerSec > 0f) dashTimerSec = (dashTimerSec - dt).coerceAtLeast(0f)

        if (comboResetTimerSec > 0f) {
            comboResetTimerSec = (comboResetTimerSec - dt).coerceAtLeast(0f)
            if (comboResetTimerSec <= 0f) {
                activeComboStep = 1
            }
        }
        if (attackTimerSec > 0f) attackTimerSec = (attackTimerSec - dt).coerceAtLeast(0f)
        if (pickupAnimTimerSec > 0f) pickupAnimTimerSec = (pickupAnimTimerSec - dt).coerceAtLeast(0f)

        // Analog joystick in screen coordinates: +dx = +worldX, +dy (down) = +worldZ
        val rawMag = hypot(joyX, joyY)
        val clampedMag = rawMag.coerceAtMost(1f)
        val moveX = if (rawMag > 0.05f) joyX / rawMag * clampedMag else 0f
        val moveZ = if (rawMag > 0.05f) joyY / rawMag * clampedMag else 0f

        if (clampedMag > 0.08f) {
            val targetYaw = atan2(moveX, moveZ)
            pixelYaw = lerpAngle(pixelYaw, targetYaw, (dt * 12f).coerceAtMost(1f))
        }

        // Trigger attack & evaluate melee strike
        if (attackTriggerSeq != lastHandledAttackSeq) {
            lastHandledAttackSeq = attackTriggerSeq
            performAttack(isHeavy = attackIsHeavy, weaponSlot = selectedWeaponSlot, tools = toolState)
        }

        val isDashing = dashTimerSec > 0f
        val attackMoveScale = if (attackTimerSec > 0f) 0.52f else 1f
        val baseSpeed = if (isDashing) 9.6f else 4.35f * attackMoveScale

        if (isDashing && clampedMag < 0.12f) {
            pixelX += sin(pixelYaw) * baseSpeed * dt
            pixelZ += cos(pixelYaw) * baseSpeed * dt
            pixelSpeedNorm = 1f
        } else {
            pixelX += moveX * baseSpeed * dt
            pixelZ += moveZ * baseSpeed * dt
            pixelSpeedNorm = if (isDashing) 1f else clampedMag
        }

        if (pixelSpeedNorm > 0.05f) {
            pixelWalkPhase += dt * (7.5f + pixelSpeedNorm * 5.2f)
        }

        // Deploy Rope Trap onto ground in front of Pixel when requested
        if (placeTrapTriggerSeq != lastHandledTrapSeq) {
            lastHandledTrapSeq = placeTrapTriggerSeq
            deployTrapInFrontOfPixel()
        }

        // Open 3-Panel Carcass Loot Modal when player inspects a nearby carcass with Stone Sickle
        if (openCarcassTriggerSeq != lastHandledOpenCarcassSeq) {
            lastHandledOpenCarcassSeq = openCarcassTriggerSeq
            val nearestCarcass = findNearestActiveCarcass(2.25f)
            if (nearestCarcass != null) {
                openCarcassLootPanel(nearestCarcass, toolState)
            }
        }

        // Resolve soft circle colliders against landmarks, living nodes, living animals & perimeter
        for (lm in ForestLandmarkId.entries) {
            pushCircleOut(lm.worldX, lm.worldZ, lm.collisionRadius + 0.32f)
        }
        updateHarvestList(harvestTrees, dt)
        updateHarvestList(harvestRocks, dt)
        updateHarvestList(harvestBushes, dt)
        updateTrapsAndWildlife(dt)

        val rFromCenter = hypot(pixelX, pixelZ)
        if (rFromCenter > clearingLimitRadius) {
            val scale = clearingLimitRadius / rFromCenter
            pixelX *= scale
            pixelZ *= scale
        }

        // Manual ground targeting & gathering (Flint & Fallen Branches)
        var bestPickup: WorldPickupNode? = null
        var bestPickupDist = Float.MAX_VALUE
        for (p in pickups) {
            if (!p.active) {
                p.respawnSec -= dt
                if (p.respawnSec <= 0f) {
                    p.respawnSec = 0f
                    p.active = true
                }
                continue
            }
            val dist = hypot(p.worldX - pixelX, p.worldZ - pixelZ)
            if (dist <= pickupReachRadius && dist < bestPickupDist) {
                bestPickupDist = dist
                bestPickup = p
            }
        }
        targetedPickupId = bestPickup?.id

        if (pickupTriggerSeq != lastHandledPickupSeq) {
            lastHandledPickupSeq = pickupTriggerSeq
            if (bestPickup != null && bestPickup.active) {
                bestPickup.active = false
                bestPickup.respawnSec = 40f
                targetedPickupId = null
                pickupAnimTimerSec = 0.26f

                val pdx = bestPickup.worldX - pixelX
                val pdz = bestPickup.worldZ - pixelZ
                if (hypot(pdx, pdz) > 0.05f) {
                    pixelYaw = lerpAngle(pixelYaw, atan2(pdx, pdz), 0.72f)
                }

                val groundY = terrainHeightAt(bestPickup.worldX, bestPickup.worldZ)
                pendingPopups.add(
                    PendingWorldPopup(
                        id = nextPopupId++,
                        text = "+۱ ${bestPickup.kind.labelFa}",
                        kind = FloatingPopupKind.RESOURCE,
                        worldX = bestPickup.worldX,
                        worldY = groundY + 0.65f,
                        worldZ = bestPickup.worldZ,
                    )
                )
                if (bestPickup.kind == PickupKind.BRANCH) {
                    pendingPopups.add(
                        PendingWorldPopup(
                            id = nextPopupId++,
                            text = "+۱ الیاف",
                            kind = FloatingPopupKind.RESOURCE,
                            worldX = bestPickup.worldX - 0.22f,
                            worldY = groundY + 0.85f,
                            worldZ = bestPickup.worldZ,
                        )
                    )
                }
                pendingPopups.add(
                    PendingWorldPopup(
                        id = nextPopupId++,
                        text = "+${bestPickup.kind.xpReward} XP",
                        kind = FloatingPopupKind.XP,
                        worldX = bestPickup.worldX + 0.25f,
                        worldY = groundY + 1.05f,
                        worldZ = bestPickup.worldZ,
                    )
                )
                val allDeltas = LinkedHashMap<String, Long>().apply {
                    put(bestPickup.kind.itemId, 1L)
                    bestPickup.kind.extraDeltas.forEach { (k, v) -> put(k, (get(k) ?: 0L) + v) }
                }
                pendingRewards.add(
                    PendingGatherReward(
                        itemDeltas = allDeltas,
                        xpGain = bestPickup.kind.xpReward,
                    )
                )
            }
        }

        // Narenj companion follows slightly behind-right of Pixel
        val followOffsetX = cos(pixelYaw) * 1.15f - sin(pixelYaw) * 0.85f
        val followOffsetZ = -sin(pixelYaw) * 1.15f - cos(pixelYaw) * 0.85f
        val targetNx = (pixelX + followOffsetX).coerceIn(-9.8f, 9.8f)
        val targetNz = (pixelZ + followOffsetZ).coerceIn(-9.8f, 9.8f)
        val ndx = targetNx - narenjX
        val ndz = targetNz - narenjZ
        val nDist = hypot(ndx, ndz)
        if (nDist > 0.35f) {
            val foxSpeed = (2.6f + nDist * 1.8f).coerceAtMost(6.8f)
            val stepDist = (foxSpeed * dt).coerceAtMost(nDist)
            narenjX += (ndx / nDist) * stepDist
            narenjZ += (ndz / nDist) * stepDist
            val targetNYaw = atan2(ndx, ndz)
            narenjYaw = lerpAngle(narenjYaw, targetNYaw, (dt * 9.5f).coerceAtMost(1f))
            narenjSpeedNorm = (foxSpeed / 4.8f).coerceIn(0f, 1f)
            narenjWalkPhase += dt * (9.0f + narenjSpeedNorm * 5.0f)
        } else {
            narenjSpeedNorm = (narenjSpeedNorm - dt * 4f).coerceAtLeast(0f)
            val lookAtPixelYaw = atan2(pixelX - narenjX, pixelZ - narenjZ)
            narenjYaw = lerpAngle(narenjYaw, lookAtPixelYaw, (dt * 3.5f).coerceAtMost(1f))
        }

        // Push Narenj gently out of landmark colliders too
        for (lm in ForestLandmarkId.entries) {
            val dx = narenjX - lm.worldX
            val dz = narenjZ - lm.worldZ
            val dist = hypot(dx, dz)
            val minDist = lm.collisionRadius + 0.22f
            if (dist < minDist && dist > 0.001f) {
                val push = (minDist - dist) / dist
                narenjX += dx * push
                narenjZ += dz * push
            }
        }

        // HooHoo watches Pixel attentively from Sanctuary Rock
        val hdx = pixelX - ForestLandmarkId.HOHO_ROCK.worldX
        val hdz = pixelZ - ForestLandmarkId.HOHO_ROCK.worldZ
        val hDist = hypot(hdx, hdz)
        val targetHohoYaw = if (hDist < 7.5f) atan2(hdx, hdz) else 0.12f
        hohoYaw = lerpAngle(hohoYaw, targetHohoYaw, (dt * 4.2f).coerceAtMost(1f))
    }

    private fun updateHarvestList(nodes: List<HarvestTreeNode>, dt: Float) {
        for (node in nodes) {
            if (node.active && node.collisionRadius > 0.01f) {
                pushCircleOut(node.worldX, node.worldZ, node.collisionRadius)
            }
            if (node.hitShakeSec > 0f) {
                node.hitShakeSec = (node.hitShakeSec - dt).coerceAtLeast(0f)
            }
            if (!node.active && node.respawnSec > 0f) {
                node.respawnSec -= dt
                if (node.respawnSec <= 0f) {
                    node.respawnSec = 0f
                    node.hp = node.maxHp
                    node.active = true
                }
            }
        }
    }

    private fun performAttack(isHeavy: Boolean, weaponSlot: Int, tools: ToolCombatSnapshot) {
        if (isHeavy) {
            activeAttackHeavy = true
            activeComboStep = 3
            attackDurationSec = 0.44f
            comboResetTimerSec = 0f
        } else {
            activeAttackHeavy = false
            activeComboStep = if (comboResetTimerSec > 0f) {
                (activeComboStep % 3) + 1
            } else {
                1
            }
            attackDurationSec = when (activeComboStep) {
                1 -> 0.25f
                2 -> 0.27f
                else -> 0.34f
            }
            comboResetTimerSec = 0.85f
        }

        // Snappy forward micro-lunge on strike
        val lunge = if (isHeavy) 0.26f else 0.14f
        pixelX += sin(pixelYaw) * lunge
        pixelZ += cos(pixelYaw) * lunge

        val reach = when {
            weaponSlot == 1 && tools.equippedWeaponId == "stone_spear" && tools.spearDurability > 0L -> 2.45f
            weaponSlot == 1 -> 2.25f
            weaponSlot == 2 && tools.equippedToolId.isNotBlank() -> 2.15f
            else -> 1.95f
        }
        val fwdX = sin(pixelYaw)
        val fwdZ = cos(pixelYaw)

        // Priority 1: Living wild animals within melee arc
        var bestAnimal: WildAnimalEntity? = null
        var bestAnimalDist = Float.MAX_VALUE
        val animalReach = reach + 0.25f
        for (animal in animals) {
            if (animal.state == AnimalAiState.DEAD) continue
            val dx = animal.worldX - pixelX
            val dz = animal.worldZ - pixelZ
            val dist = hypot(dx, dz)
            if (dist > animalReach) continue
            val dot = if (dist > 0.001f) (dx * fwdX + dz * fwdZ) / dist else 1f
            if (dist < 1.35f || dot >= -0.15f) {
                if (dist < bestAnimalDist) {
                    bestAnimalDist = dist
                    bestAnimal = animal
                }
            }
        }
        if (bestAnimal != null) {
            strikeWildAnimal(bestAnimal, isHeavy, weaponSlot, tools)
            return
        }

        // Priority 2: Harvestable animal carcasses (skinned with Stone Sickle)
        var bestCarcass: AnimalCarcassNode? = null
        var bestCarcassDist = Float.MAX_VALUE
        for (carcass in carcasses) {
            if (!carcass.active) continue
            val dx = carcass.worldX - pixelX
            val dz = carcass.worldZ - pixelZ
            val dist = hypot(dx, dz)
            if (dist <= reach + 0.15f && dist < bestCarcassDist) {
                bestCarcassDist = dist
                bestCarcass = carcass
            }
        }
        if (bestCarcass != null) {
            harvestCarcass(bestCarcass, isHeavy, tools)
            return
        }

        // Priority 3: Harvestable nodes (trees, ore rocks, clay, fiber bushes)
        var bestNode: HarvestTreeNode? = null
        var bestScore = Float.MAX_VALUE
        fun scanList(list: List<HarvestTreeNode>) {
            for (node in list) {
                if (!node.active) continue
                val dx = node.worldX - pixelX
                val dz = node.worldZ - pixelZ
                val dist = hypot(dx, dz)
                if (dist > reach) continue
                val dot = if (dist > 0.001f) (dx * fwdX + dz * fwdZ) / dist else 1f
                if (dist < 1.35f || dot >= -0.05f) {
                    if (dist < bestScore) {
                        bestScore = dist
                        bestNode = node
                    }
                }
            }
        }
        scanList(harvestTrees)
        scanList(harvestRocks)
        scanList(harvestBushes)

        val target = bestNode
        if (target == null) {
            attackTimerSec = attackDurationSec
            return
        }

        // Auto-orient gently toward struck node
        val targetYaw = atan2(target.worldX - pixelX, target.worldZ - pixelZ)
        pixelYaw = lerpAngle(pixelYaw, targetYaw, 0.65f)

        val comboMult = when {
            isHeavy -> 1.95f
            activeComboStep == 1 -> 1.0f
            activeComboStep == 2 -> 1.20f
            else -> 1.55f
        }

        // Auto-select matching gathering tool near resource (per spec) OR fall back to equipped weapon/fist
        val matchingToolId = when (target.kind) {
            HarvestNodeKind.SOFT_TREE, HarvestNodeKind.HARD_TREE -> "stone_axe"
            HarvestNodeKind.ORE_ROCK -> "stone_pickaxe"
            HarvestNodeKind.CLAY_SPOT -> "stone_shovel"
            HarvestNodeKind.FIBER_BUSH -> "stone_sickle"
        }
        val matchingDur = tools.durabilityOf(matchingToolId)
        val hasWorkingMatchingTool = matchingDur > 0L

        val usedWeaponId: String? = when {
            hasWorkingMatchingTool -> matchingToolId
            weaponSlot == 1 && tools.equippedWeaponId.isNotBlank() && tools.durabilityOf(tools.equippedWeaponId) > 0L -> tools.equippedWeaponId
            else -> null
        }
        val usedDur = usedWeaponId?.let { tools.durabilityOf(it) } ?: -1L
        val isDull = usedWeaponId != null && usedDur in 1L..GameItemCatalog.DULL_DURABILITY_THRESHOLD

        if (isDull) {
            attackDurationSec *= 1.40f
        }
        attackTimerSec = attackDurationSec

        val ty = terrainHeightAt(target.worldX, target.worldZ)
        val gatedByTool = target.kind.requiredToolId != null && !hasWorkingMatchingTool

        val dmg: Int = if (gatedByTool) {
            val brokenMsg = if (matchingDur == 0L) {
                "${target.kind.requiredToolLabelFa} شکسته!"
            } else {
                "نیاز به ${target.kind.requiredToolLabelFa}!"
            }
            pendingPopups.add(
                PendingWorldPopup(
                    id = nextPopupId++,
                    text = brokenMsg,
                    kind = FloatingPopupKind.HEAVY_DAMAGE,
                    worldX = target.worldX,
                    worldY = ty + target.popupHeight + 0.42f,
                    worldZ = target.worldZ,
                )
            )
            0
        } else {
            val basePower = when {
                hasWorkingMatchingTool && target.kind == HarvestNodeKind.FIBER_BUSH -> 32f
                hasWorkingMatchingTool -> 28f
                target.kind == HarvestNodeKind.FIBER_BUSH -> 10f
                usedWeaponId == "stone_spear" -> 18f
                usedWeaponId == "wooden_club" -> 15f
                else -> 11f
            }
            val dullFactor = if (isDull) 0.60f else 1.0f
            (basePower * comboMult * dullFactor).roundToInt().coerceAtLeast(1)
        }

        if (dmg > 0) {
            target.hp = (target.hp - dmg).coerceAtLeast(0)
        }
        target.hitShakeSec = if (gatedByTool) 0.10f else if (isHeavy || activeComboStep == 3) 0.30f else 0.20f

        focusedNodeId = target.id
        focusedAnimalId = null
        focusedCarcassId = null
        focusTimerSec = 3.6f

        cameraShakeTrauma = maxOf(
            cameraShakeTrauma,
            if (gatedByTool) 0.12f else if (isHeavy || activeComboStep == 3) 0.56f else 0.32f,
        )

        if (dmg > 0) {
            pendingPopups.add(
                PendingWorldPopup(
                    id = nextPopupId++,
                    text = if (isHeavy || activeComboStep == 3) "-$dmg!" else "-$dmg",
                    kind = if (isHeavy || activeComboStep == 3) FloatingPopupKind.HEAVY_DAMAGE else FloatingPopupKind.DAMAGE,
                    worldX = target.worldX,
                    worldY = ty + target.popupHeight,
                    worldZ = target.worldZ,
                )
            )
        }

        if (isDull && !gatedByTool) {
            pendingPopups.add(
                PendingWorldPopup(
                    id = nextPopupId++,
                    text = "ابزار کند شد (-۴۰٪)",
                    kind = FloatingPopupKind.HEAVY_DAMAGE,
                    worldX = target.worldX - 0.30f,
                    worldY = ty + target.popupHeight + 0.36f,
                    worldZ = target.worldZ,
                )
            )
        }

        val durMap = if (!gatedByTool && usedWeaponId != null) {
            mapOf(usedWeaponId to 1L)
        } else {
            emptyMap()
        }

        if (target.hp <= 0) {
            target.active = false
            target.respawnSec = when (target.kind) {
                HarvestNodeKind.FIBER_BUSH -> 22f
                HarvestNodeKind.CLAY_SPOT -> 28f
                else -> 32f
            }
            focusedNodeId = null
            focusTimerSec = 0f

            val (drops, rewardLabel, xpGain) = when (target.kind) {
                HarvestNodeKind.SOFT_TREE -> Triple(
                    mapOf("wood" to 3L, "bark" to 1L),
                    "+۳ چوب • +۱ پوست",
                    20L,
                )
                HarvestNodeKind.HARD_TREE -> Triple(
                    mapOf("wood" to 4L, "bark" to 2L),
                    "+۴ چوب • +۲ پوست",
                    30L,
                )
                HarvestNodeKind.ORE_ROCK -> Triple(
                    mapOf("stone" to 3L, "flint" to 1L),
                    "+۳ سنگ • +۱ چخماق",
                    22L,
                )
                HarvestNodeKind.FIBER_BUSH -> Triple(
                    mapOf("fiber" to if (hasWorkingMatchingTool) 3L else 1L),
                    if (hasWorkingMatchingTool) "+۳ الیاف" else "+۱ الیاف",
                    12L,
                )
                HarvestNodeKind.CLAY_SPOT -> Triple(
                    mapOf("clay" to 3L, "flint" to 1L),
                    "+۳ خاک رس • +۱ چخماق",
                    20L,
                )
            }

            pendingPopups.add(
                PendingWorldPopup(
                    id = nextPopupId++,
                    text = rewardLabel,
                    kind = FloatingPopupKind.RESOURCE,
                    worldX = target.worldX,
                    worldY = ty + target.popupHeight + 0.45f,
                    worldZ = target.worldZ,
                )
            )
            pendingPopups.add(
                PendingWorldPopup(
                    id = nextPopupId++,
                    text = "+$xpGain XP",
                    kind = FloatingPopupKind.XP,
                    worldX = target.worldX + 0.35f,
                    worldY = ty + target.popupHeight + 0.85f,
                    worldZ = target.worldZ,
                )
            )
            pendingRewards.add(
                PendingGatherReward(
                    itemDeltas = drops,
                    xpGain = xpGain,
                    durabilityUsed = durMap,
                )
            )
        } else if (durMap.isNotEmpty()) {
            pendingRewards.add(
                PendingGatherReward(
                    itemDeltas = emptyMap(),
                    xpGain = 0L,
                    durabilityUsed = durMap,
                )
            )
        }
    }

    private fun pushCircleOut(cx: Float, cz: Float, minDist: Float) {
        val dx = pixelX - cx
        val dz = pixelZ - cz
        val dist = hypot(dx, dz)
        if (dist < minDist) {
            if (dist > 0.001f) {
                val push = (minDist - dist) / dist
                pixelX += dx * push
                pixelZ += dz * push
            } else {
                pixelZ += minDist
            }
        }
    }

    fun attackSwingProgress(): Float {
        if (attackTimerSec <= 0f || attackDurationSec <= 0.001f) return 0f
        return (1f - (attackTimerSec / attackDurationSec)).coerceIn(0f, 1f)
    }

    fun isAttacking(): Boolean = attackTimerSec > 0f

    fun pickupReachProgress(): Float {
        if (pickupAnimTimerSec <= 0f) return 0f
        return (1f - (pickupAnimTimerSec / 0.26f)).coerceIn(0f, 1f)
    }

    fun isPickingUp(): Boolean = pickupAnimTimerSec > 0f

    fun getTargetedPickup(): WorldPickupNode? {
        val id = targetedPickupId ?: return null
        return pickups.firstOrNull { it.id == id && it.active }
    }

    fun getFocusedNode(): HarvestTreeNode? {
        val id = focusedNodeId ?: return null
        return harvestTrees.firstOrNull { it.id == id && it.active }
            ?: harvestRocks.firstOrNull { it.id == id && it.active }
            ?: harvestBushes.firstOrNull { it.id == id && it.active }
    }

    fun getFocusedTargetDescriptor(): FocusedTargetDescriptor? {
        focusedAnimalId?.let { id ->
            val a = animals.firstOrNull { it.id == id && it.state != AnimalAiState.DEAD }
            if (a != null) {
                return FocusedTargetDescriptor(
                    id = a.id,
                    titleFa = a.species.titleFa,
                    hp = a.hp,
                    maxHp = a.species.maxHp,
                    worldX = a.worldX,
                    worldY = terrainHeightAt(a.worldX, a.worldZ) + a.species.barHeight,
                    worldZ = a.worldZ,
                )
            }
        }
        focusedCarcassId?.let { id ->
            val c = carcasses.firstOrNull { it.id == id && it.active }
            if (c != null) {
                return FocusedTargetDescriptor(
                    id = c.id,
                    titleFa = c.species.carcassTitleFa,
                    hp = c.hp,
                    maxHp = c.maxHp,
                    worldX = c.worldX,
                    worldY = terrainHeightAt(c.worldX, c.worldZ) + 0.95f,
                    worldZ = c.worldZ,
                )
            }
        }
        return getFocusedNode()?.let { n ->
            FocusedTargetDescriptor(
                id = n.id,
                titleFa = n.titleFa,
                hp = n.hp,
                maxHp = n.maxHp,
                worldX = n.worldX,
                worldY = terrainHeightAt(n.worldX, n.worldZ) + n.barHeight,
                worldZ = n.worldZ,
            )
        }
    }

    private fun deployTrapInFrontOfPixel() {
        val slot = worldTraps.firstOrNull { !it.active } ?: worldTraps.firstOrNull() ?: return
        val dist = 1.15f
        var tx = pixelX + sin(pixelYaw) * dist
        var tz = pixelZ + cos(pixelYaw) * dist
        val r = hypot(tx, tz)
        if (r > 9.4f && r > 0.01f) {
            tx = tx / r * 9.4f
            tz = tz / r * 9.4f
        }
        slot.worldX = tx
        slot.worldZ = tz
        slot.active = true
        slot.triggered = false
        slot.caughtAnimalId = null

        val ty = terrainHeightAt(tx, tz)
        pendingPopups.add(
            PendingWorldPopup(
                id = nextPopupId++,
                text = "تله کار گذاشته شد",
                kind = FloatingPopupKind.RESOURCE,
                worldX = tx,
                worldY = ty + 0.65f,
                worldZ = tz,
            )
        )
    }

    private fun updateTrapsAndWildlife(dt: Float) {
        // Despawn expired carcasses
        for (carcass in carcasses) {
            if (!carcass.active) continue
            if (carcass.hitShakeSec > 0f) {
                carcass.hitShakeSec = (carcass.hitShakeSec - dt).coerceAtLeast(0f)
            }
            carcass.despawnSec -= dt
            if (carcass.despawnSec <= 0f) {
                carcass.active = false
                if (focusedCarcassId == carcass.id) focusedCarcassId = null
            }
        }

        for (animal in animals) {
            if (animal.hitShakeSec > 0f) {
                animal.hitShakeSec = (animal.hitShakeSec - dt).coerceAtLeast(0f)
            }
            if (animal.attackCooldownSec > 0f) {
                animal.attackCooldownSec = (animal.attackCooldownSec - dt).coerceAtLeast(0f)
            }
            if (animal.alertBadgeSec > 0f) {
                animal.alertBadgeSec = (animal.alertBadgeSec - dt).coerceAtLeast(0f)
            }

            if (animal.state == AnimalAiState.DEAD) {
                animal.respawnSec -= dt
                if (animal.respawnSec <= 0f) {
                    animal.hp = animal.species.maxHp
                    animal.worldX = animal.homeX
                    animal.worldZ = animal.homeZ
                    animal.wanderTargetX = animal.homeX
                    animal.wanderTargetZ = animal.homeZ
                    animal.state = AnimalAiState.WANDER
                    animal.stateTimerSec = 0f
                    animal.trappedByTrapId = null
                    animal.chargeHitDealt = false
                }
                continue
            }

            // Soft separation from Pixel
            pushCircleOut(animal.worldX, animal.worldZ, animal.species.collisionRadius + 0.30f)

            val dxToPixel = pixelX - animal.worldX
            val dzToPixel = pixelZ - animal.worldZ
            val distToPixel = hypot(dxToPixel, dzToPixel)
            val ty = terrainHeightAt(animal.worldX, animal.worldZ)

            // Check armed rope traps for small catchable animals
            if (animal.species.isSmallTrapPrey && animal.state != AnimalAiState.TRAPPED) {
                for (trap in worldTraps) {
                    if (!trap.active || trap.triggered) continue
                    val td = hypot(trap.worldX - animal.worldX, trap.worldZ - animal.worldZ)
                    if (td <= 1.25f) {
                        trap.triggered = true
                        trap.caughtAnimalId = animal.id
                        animal.state = AnimalAiState.TRAPPED
                        animal.trappedByTrapId = trap.id
                        animal.worldX = trap.worldX
                        animal.worldZ = trap.worldZ
                        animal.speedNorm = 0f
                        pendingPopups.add(
                            PendingWorldPopup(
                                id = nextPopupId++,
                                text = "${animal.species.titleFa} در تله افتاد!",
                                kind = FloatingPopupKind.ALERT,
                                worldX = trap.worldX,
                                worldY = ty + 0.95f,
                                worldZ = trap.worldZ,
                            )
                        )
                        break
                    }
                }
            }

            when (animal.state) {
                AnimalAiState.TRAPPED -> {
                    animal.speedNorm = 0f
                    animal.walkPhase += dt * 7f
                    // Gentle struggle twitch while snared
                    animal.yaw += sin(elapsedSec * 6f) * 0.04f
                }

                AnimalAiState.WANDER -> {
                    // Check if Pixel startles or provokes animal
                    if (animal.species == AnimalSpecies.COYOTE && distToPixel <= animal.species.alertRadius) {
                        animal.state = AnimalAiState.ALERT
                        animal.stateTimerSec = 0.36f
                        spawnAlertBang(animal, "!")
                    } else if (animal.species == AnimalSpecies.BOAR && distToPixel <= animal.species.alertRadius) {
                        startBoarChargeWindup(animal)
                    } else if (!animal.species.isPredator && distToPixel <= animal.species.alertRadius) {
                        animal.state = AnimalAiState.ALERT
                        animal.stateTimerSec = 0.30f
                        spawnAlertBang(animal, "!")
                    } else {
                        // Also gently steer curious rabbits/pheasants toward nearby armed traps
                        if (animal.species.isSmallTrapPrey && Random.nextFloat() < 0.03f) {
                            val nearbyTrap = worldTraps.firstOrNull {
                                it.active && !it.triggered && hypot(it.worldX - animal.worldX, it.worldZ - animal.worldZ) < 3.4f
                            }
                            if (nearbyTrap != null) {
                                animal.wanderTargetX = nearbyTrap.worldX
                                animal.wanderTargetZ = nearbyTrap.worldZ
                                animal.idlePauseSec = 0f
                            }
                        }

                        if (animal.idlePauseSec > 0f) {
                            animal.idlePauseSec -= dt
                            animal.speedNorm = (animal.speedNorm - dt * 4f).coerceAtLeast(0f)
                        } else {
                            val wx = animal.wanderTargetX - animal.worldX
                            val wz = animal.wanderTargetZ - animal.worldZ
                            val wd = hypot(wx, wz)
                            if (wd < 0.35f) {
                                val angle = Random.nextFloat() * 2f * PI.toFloat()
                                val rad = 1.2f + Random.nextFloat() * 1.9f
                                animal.wanderTargetX = (animal.homeX + cos(angle) * rad).coerceIn(-9.2f, 9.2f)
                                animal.wanderTargetZ = (animal.homeZ + sin(angle) * rad).coerceIn(-9.2f, 9.2f)
                                animal.idlePauseSec = 0.9f + Random.nextFloat() * 1.6f
                            } else {
                                moveAnimalToward(animal, animal.wanderTargetX, animal.wanderTargetZ, animal.species.walkSpeed, dt)
                            }
                        }
                    }
                }

                AnimalAiState.ALERT -> {
                    animal.speedNorm = 0f
                    val faceYaw = atan2(dxToPixel, dzToPixel)
                    animal.yaw = lerpAngle(animal.yaw, faceYaw, (dt * 12f).coerceAtMost(1f))
                    animal.stateTimerSec -= dt
                    if (animal.stateTimerSec <= 0f) {
                        animal.state = when (animal.species) {
                            AnimalSpecies.COYOTE -> AnimalAiState.CHASE
                            AnimalSpecies.BOAR -> AnimalAiState.CHARGE_WINDUP
                            else -> AnimalAiState.FLEE
                        }
                    }
                }

                AnimalAiState.FLEE -> {
                    if (distToPixel >= animal.species.safeDistance) {
                        animal.state = AnimalAiState.WANDER
                        animal.idlePauseSec = 1.1f
                        animal.speedNorm = 0f
                    } else {
                        val awayX = if (distToPixel > 0.01f) -dxToPixel / distToPixel else 0f
                        val awayZ = if (distToPixel > 0.01f) -dzToPixel / distToPixel else 1f
                        val goalX = (animal.worldX + awayX * 4.0f).coerceIn(-9.4f, 9.4f)
                        val goalZ = (animal.worldZ + awayZ * 4.0f).coerceIn(-9.4f, 9.4f)
                        moveAnimalToward(animal, goalX, goalZ, animal.species.chaseOrFleeSpeed, dt)
                    }
                }

                AnimalAiState.CHASE -> {
                    if (distToPixel > animal.species.safeDistance) {
                        animal.state = AnimalAiState.WANDER
                        animal.idlePauseSec = 1.0f
                    } else if (distToPixel <= 1.38f) {
                        animal.speedNorm = 0f
                        animal.yaw = lerpAngle(animal.yaw, atan2(dxToPixel, dzToPixel), (dt * 10f).coerceAtMost(1f))
                        if (animal.attackCooldownSec <= 0f) {
                            animal.attackCooldownSec = 1.25f
                            dealAnimalHitToPixel(animal, animal.species.attackDamage)
                        }
                    } else {
                        moveAnimalToward(animal, pixelX, pixelZ, animal.species.chaseOrFleeSpeed, dt)
                    }
                }

                AnimalAiState.CHARGE_WINDUP -> {
                    animal.speedNorm = 0f
                    // Track Pixel gently during first 0.25s of telegraph, then lock line direction!
                    if (animal.stateTimerSec > 0.52f) {
                        val aimYaw = atan2(dxToPixel, dzToPixel)
                        animal.chargeYaw = aimYaw
                        animal.yaw = aimYaw
                    }
                    animal.stateTimerSec -= dt
                    if (animal.stateTimerSec <= 0f) {
                        animal.state = AnimalAiState.CHARGING
                        animal.stateTimerSec = 0.56f
                        animal.chargeHitDealt = false
                    }
                }

                AnimalAiState.CHARGING -> {
                    val step = animal.species.chaseOrFleeSpeed * dt
                    animal.worldX += sin(animal.chargeYaw) * step
                    animal.worldZ += cos(animal.chargeYaw) * step
                    animal.speedNorm = 1f
                    animal.walkPhase += dt * 15f
                    animal.yaw = animal.chargeYaw

                    val hitDist = hypot(pixelX - animal.worldX, pixelZ - animal.worldZ)
                    if (!animal.chargeHitDealt && hitDist <= 1.08f) {
                        animal.chargeHitDealt = true
                        dealAnimalHitToPixel(animal, animal.species.attackDamage)
                    }

                    animal.stateTimerSec -= dt
                    val rEdge = hypot(animal.worldX, animal.worldZ)
                    if (animal.stateTimerSec <= 0f || rEdge >= 9.6f) {
                        animal.state = AnimalAiState.CHASE
                        animal.attackCooldownSec = 1.45f
                    }
                }

                AnimalAiState.DEAD -> Unit
            }

            // Keep living animals out of landmarks & inside clearing
            for (lm in ForestLandmarkId.entries) {
                val dx = animal.worldX - lm.worldX
                val dz = animal.worldZ - lm.worldZ
                val d = hypot(dx, dz)
                val minD = lm.collisionRadius + animal.species.collisionRadius + 0.1f
                if (d < minD && d > 0.001f) {
                    val push = (minD - d) / d
                    animal.worldX += dx * push
                    animal.worldZ += dz * push
                }
            }
            val rLim = hypot(animal.worldX, animal.worldZ)
            if (rLim > 9.6f && rLim > 0.001f) {
                animal.worldX = animal.worldX / rLim * 9.6f
                animal.worldZ = animal.worldZ / rLim * 9.6f
            }
        }
    }

    private fun moveAnimalToward(animal: WildAnimalEntity, tx: Float, tz: Float, speed: Float, dt: Float) {
        val dx = tx - animal.worldX
        val dz = tz - animal.worldZ
        val d = hypot(dx, dz)
        if (d < 0.02f) {
            animal.speedNorm = 0f
            return
        }
        val step = (speed * dt).coerceAtMost(d)
        animal.worldX += (dx / d) * step
        animal.worldZ += (dz / d) * step
        animal.yaw = lerpAngle(animal.yaw, atan2(dx, dz), (dt * 10f).coerceAtMost(1f))
        animal.speedNorm = (speed / 6.4f).coerceIn(0.25f, 1f)
        animal.walkPhase += dt * (6f + animal.speedNorm * 8f)
    }

    private fun spawnAlertBang(animal: WildAnimalEntity, text: String) {
        animal.alertBadgeSec = 1.35f
        if (text.length > 2) {
            val ty = terrainHeightAt(animal.worldX, animal.worldZ)
            pendingPopups.add(
                PendingWorldPopup(
                    id = nextPopupId++,
                    text = text,
                    kind = FloatingPopupKind.ALERT,
                    worldX = animal.worldX,
                    worldY = ty + animal.species.popupHeight + 0.35f,
                    worldZ = animal.worldZ,
                )
            )
        }
    }

    private fun startBoarChargeWindup(boar: WildAnimalEntity) {
        boar.state = AnimalAiState.CHARGE_WINDUP
        boar.stateTimerSec = 0.78f
        boar.chargeYaw = atan2(pixelX - boar.worldX, pixelZ - boar.worldZ)
        boar.yaw = boar.chargeYaw
        boar.chargeDistance = 4.6f
        boar.chargeHitDealt = false
        boar.alertBadgeSec = 1.15f
        spawnAlertBang(boar, "! شارژ گراز")
    }

    private fun dealAnimalHitToPixel(animal: WildAnimalEntity, rawDamage: Int) {
        if (rawDamage <= 0) return
        val blocked = playerShielding
        val finalDmg = if (blocked) (rawDamage * 0.25f).roundToInt().coerceAtLeast(1) else rawDamage
        val ty = terrainHeightAt(pixelX, pixelZ)

        // Knockback Pixel gently away from impact
        val kx = pixelX - animal.worldX
        val kz = pixelZ - animal.worldZ
        val kd = hypot(kx, kz).coerceAtLeast(0.01f)
        val push = if (blocked) 0.25f else 0.65f
        pixelX += (kx / kd) * push
        pixelZ += (kz / kd) * push

        cameraShakeTrauma = maxOf(cameraShakeTrauma, if (blocked) 0.22f else 0.65f)
        pendingPopups.add(
            PendingWorldPopup(
                id = nextPopupId++,
                text = if (blocked) "دفاع! -$finalDmg" else "-$finalDmg",
                kind = if (blocked) FloatingPopupKind.XP else FloatingPopupKind.ALERT,
                worldX = pixelX,
                worldY = ty + 1.35f,
                worldZ = pixelZ,
            )
        )
        pendingRewards.add(
            PendingGatherReward(
                itemDeltas = emptyMap(),
                xpGain = 0L,
                playerDamageTaken = finalDmg.toDouble(),
            )
        )
    }

    private fun strikeWildAnimal(
        animal: WildAnimalEntity,
        isHeavy: Boolean,
        weaponSlot: Int,
        tools: ToolCombatSnapshot,
    ) {
        val targetYaw = atan2(animal.worldX - pixelX, animal.worldZ - pixelZ)
        pixelYaw = lerpAngle(pixelYaw, targetYaw, 0.72f)

        val usedWeaponId: String? = when {
            weaponSlot == 1 && tools.equippedWeaponId.isNotBlank() && tools.durabilityOf(tools.equippedWeaponId) > 0L -> tools.equippedWeaponId
            weaponSlot == 2 && tools.equippedToolId.isNotBlank() && tools.durabilityOf(tools.equippedToolId) > 0L -> tools.equippedToolId
            else -> null
        }
        val usedDur = usedWeaponId?.let { tools.durabilityOf(it) } ?: -1L
        val isDull = usedWeaponId != null && usedDur in 1L..GameItemCatalog.DULL_DURABILITY_THRESHOLD
        if (isDull) attackDurationSec *= 1.35f
        attackTimerSec = attackDurationSec

        val comboMult = when {
            isHeavy -> 1.85f
            activeComboStep == 1 -> 1.0f
            activeComboStep == 2 -> 1.2f
            else -> 1.5f
        }
        val baseDmg = when (usedWeaponId) {
            "stone_spear" -> 34f
            "wooden_club" -> 26f
            "stone_axe" -> 22f
            "stone_pickaxe" -> 20f
            "stone_sickle" -> 19f
            "stone_shovel" -> 17f
            else -> 15f
        }
        val dmg = (baseDmg * comboMult * (if (isDull) 0.65f else 1f)).roundToInt().coerceAtLeast(5)
        animal.hp = (animal.hp - dmg).coerceAtLeast(0)
        animal.hitShakeSec = 0.25f

        focusedAnimalId = animal.id
        focusedNodeId = null
        focusedCarcassId = null
        focusTimerSec = 4.2f
        cameraShakeTrauma = maxOf(cameraShakeTrauma, if (isHeavy || activeComboStep == 3) 0.48f else 0.28f)

        val ty = terrainHeightAt(animal.worldX, animal.worldZ)
        pendingPopups.add(
            PendingWorldPopup(
                id = nextPopupId++,
                text = if (isHeavy || activeComboStep == 3) "-$dmg!" else "-$dmg",
                kind = if (isHeavy || activeComboStep == 3) FloatingPopupKind.HEAVY_DAMAGE else FloatingPopupKind.DAMAGE,
                worldX = animal.worldX,
                worldY = ty + animal.species.popupHeight,
                worldZ = animal.worldZ,
            )
        )

        val durUsed = if (usedWeaponId != null) mapOf(usedWeaponId to 1L) else emptyMap()

        if (animal.hp <= 0) {
            // Release trap if caught
            animal.trappedByTrapId?.let { trapId ->
                worldTraps.firstOrNull { it.id == trapId }?.apply {
                    active = false
                    triggered = false
                    caughtAnimalId = null
                }
            }
            animal.trappedByTrapId = null
            animal.state = AnimalAiState.DEAD
            animal.respawnSec = 35f
            focusedAnimalId = null

            // Activate carcass at death position
            val carcass = carcasses.firstOrNull { it.id == "carcass_${animal.id}" }
            if (carcass != null) {
                carcass.worldX = animal.worldX
                carcass.worldZ = animal.worldZ
                carcass.yaw = animal.yaw
                carcass.hp = carcass.maxHp
                carcass.active = true
                carcass.despawnSec = 90f
                carcass.lootRolled = false
                carcass.pendingDrops.clear()
                focusedCarcassId = carcass.id
                focusTimerSec = 4.5f
            }

            pendingPopups.add(
                PendingWorldPopup(
                    id = nextPopupId++,
                    text = "+${animal.species.xpReward} XP",
                    kind = FloatingPopupKind.XP,
                    worldX = animal.worldX + 0.2f,
                    worldY = ty + animal.species.popupHeight + 0.4f,
                    worldZ = animal.worldZ,
                )
            )
            pendingRewards.add(
                PendingGatherReward(
                    itemDeltas = emptyMap(),
                    xpGain = animal.species.xpReward,
                    durabilityUsed = durUsed,
                    smallPreyDelta = if (animal.species.isSmallTrapPrey) 1L else 0L,
                    predatorsDelta = if (animal.species.isPredator) 1L else 0L,
                )
            )
        } else {
            // React to being struck!
            when (animal.species) {
                AnimalSpecies.BOAR -> {
                    if (animal.state != AnimalAiState.CHARGE_WINDUP && animal.state != AnimalAiState.CHARGING) {
                        startBoarChargeWindup(animal)
                    }
                }
                AnimalSpecies.COYOTE -> {
                    if (animal.state == AnimalAiState.WANDER) {
                        spawnAlertBang(animal, "!")
                        animal.state = AnimalAiState.CHASE
                    }
                }
                else -> {
                    if (animal.state != AnimalAiState.TRAPPED && animal.state != AnimalAiState.FLEE) {
                        spawnAlertBang(animal, "!")
                        animal.state = AnimalAiState.FLEE
                    }
                }
            }
            if (durUsed.isNotEmpty()) {
                pendingRewards.add(PendingGatherReward(itemDeltas = emptyMap(), xpGain = 0L, durabilityUsed = durUsed))
            }
        }
    }

    private fun findNearestActiveCarcass(maxRadius: Float): AnimalCarcassNode? {
        var best: AnimalCarcassNode? = null
        var bestDist = Float.MAX_VALUE
        for (carcass in carcasses) {
            if (!carcass.active) continue
            val d = hypot(carcass.worldX - pixelX, carcass.worldZ - pixelZ)
            if (d <= maxRadius && d < bestDist) {
                bestDist = d
                best = carcass
            }
        }
        return best
    }

    private fun openCarcassLootPanel(
        carcass: AnimalCarcassNode,
        tools: ToolCombatSnapshot,
    ) {
        val sickleDur = tools.durabilityOf("stone_sickle")
        val hasSickle = sickleDur > 0L
        val ty = terrainHeightAt(carcass.worldX, carcass.worldZ)
        if (!hasSickle) {
            carcass.hitShakeSec = 0.12f
            cameraShakeTrauma = maxOf(cameraShakeTrauma, 0.14f)
            pendingPopups.add(
                PendingWorldPopup(
                    id = nextPopupId++,
                    text = if (sickleDur == 0L) "داس سنگی شکسته!" else "برداشت لاشه: نیاز به داس سنگی!",
                    kind = FloatingPopupKind.HEAVY_DAMAGE,
                    worldX = carcass.worldX,
                    worldY = ty + 0.95f,
                    worldZ = carcass.worldZ,
                )
            )
            return
        }
        if (!carcass.lootRolled) {
            carcass.lootRolled = true
            carcass.pendingDrops.clear()
            carcass.pendingDrops.putAll(carcass.species.rollCarcassDrops())
        }
        pendingCarcassOpens.add(
            PendingCarcassLootOpen(
                carcassId = carcass.id,
                speciesTitleFa = carcass.species.titleFa,
                drops = LinkedHashMap(carcass.pendingDrops),
            )
        )
    }

    private fun harvestCarcass(
        carcass: AnimalCarcassNode,
        isHeavy: Boolean,
        tools: ToolCombatSnapshot,
    ) {
        val targetYaw = atan2(carcass.worldX - pixelX, carcass.worldZ - pixelZ)
        pixelYaw = lerpAngle(pixelYaw, targetYaw, 0.72f)
        attackTimerSec = attackDurationSec

        val sickleDur = tools.durabilityOf("stone_sickle")
        val hasSickle = sickleDur > 0L
        val ty = terrainHeightAt(carcass.worldX, carcass.worldZ)

        focusedCarcassId = carcass.id
        focusedNodeId = null
        focusedAnimalId = null
        focusTimerSec = 3.6f

        if (!hasSickle) {
            carcass.hitShakeSec = 0.12f
            cameraShakeTrauma = maxOf(cameraShakeTrauma, 0.14f)
            pendingPopups.add(
                PendingWorldPopup(
                    id = nextPopupId++,
                    text = if (sickleDur == 0L) "داس سنگی شکسته!" else "برداشت لاشه: نیاز به داس سنگی!",
                    kind = FloatingPopupKind.HEAVY_DAMAGE,
                    worldX = carcass.worldX,
                    worldY = ty + 0.95f,
                    worldZ = carcass.worldZ,
                )
            )
            return
        }

        carcass.hitShakeSec = if (isHeavy) 0.28f else 0.20f
        cameraShakeTrauma = maxOf(cameraShakeTrauma, 0.24f)
        openCarcassLootPanel(carcass, tools)
    }

    fun applyCarcassLootUpdate(carcassId: String, remainingDrops: Map<String, Long>) {
        val carcass = carcasses.firstOrNull { it.id == carcassId } ?: return
        carcass.lootRolled = true
        carcass.pendingDrops.clear()
        remainingDrops.forEach { (id, qty) ->
            if (qty > 0L) carcass.pendingDrops[id] = qty
        }
        if (carcass.pendingDrops.values.sum() <= 0L) {
            carcass.active = false
            if (focusedCarcassId == carcass.id) focusedCarcassId = null
        }
    }

    fun drainPendingCarcassOpens(out: MutableList<PendingCarcassLootOpen>) {
        if (pendingCarcassOpens.isEmpty()) return
        out.addAll(pendingCarcassOpens)
        pendingCarcassOpens.clear()
    }

    fun drainPendingPopups(out: MutableList<PendingWorldPopup>) {
        if (pendingPopups.isEmpty()) return
        out.addAll(pendingPopups)
        pendingPopups.clear()
    }

    fun drainPendingRewards(out: MutableList<PendingGatherReward>) {
        if (pendingRewards.isEmpty()) return
        out.addAll(pendingRewards)
        pendingRewards.clear()
    }

    fun terrainHeightAt(x: Float, z: Float): Float {
        val dist = sqrt(x * x + z * z)
        val rim = (dist - 10.5f).coerceAtLeast(0f)
        return (sin(x * 0.28f) * cos(z * 0.25f) * 0.08f) + rim * rim * 0.025f
    }

    fun getActiveAnimalAlerts(): List<ActiveAnimalAlertDescriptor> {
        val out = ArrayList<ActiveAnimalAlertDescriptor>(4)
        for (animal in animals) {
            if (animal.state == AnimalAiState.DEAD || animal.state == AnimalAiState.TRAPPED) continue
            val show = animal.alertBadgeSec > 0f ||
                animal.state == AnimalAiState.ALERT ||
                animal.state == AnimalAiState.CHARGE_WINDUP
            if (show) {
                val ty = terrainHeightAt(animal.worldX, animal.worldZ)
                val badgeText = if (animal.species == AnimalSpecies.BOAR && animal.state == AnimalAiState.CHARGE_WINDUP) {
                    "! شارژ"
                } else {
                    "!"
                }
                out.add(
                    ActiveAnimalAlertDescriptor(
                        id = animal.id,
                        text = badgeText,
                        isDanger = animal.species.isPredator,
                        worldX = animal.worldX,
                        worldY = ty + animal.species.barHeight + 0.35f,
                        worldZ = animal.worldZ,
                    )
                )
            }
        }
        return out
    }

    fun buildHudSnapshot(
        focusedHud: FocusedResourceHud? = null,
        projectedPopups: List<WorldFloatingPopup> = emptyList(),
        projectedAlerts: List<WorldAlertBadge> = emptyList(),
    ): WorldHudSnapshot {
        var nearest: ForestLandmarkId? = null
        var bestDist = Float.MAX_VALUE
        val blips = ArrayList<RadarBlip>(ForestLandmarkId.entries.size)
        val radarRange = 11.5f
        for (lm in ForestLandmarkId.entries) {
            val dx = lm.worldX - pixelX
            val dz = lm.worldZ - pixelZ
            val d = hypot(dx, dz)
            if (d <= lm.interactRadius && d < bestDist) {
                bestDist = d
                nearest = lm
            }
            blips.add(
                RadarBlip(
                    normX = (dx / radarRange).coerceIn(-0.92f, 0.92f),
                    normZ = (dz / radarRange).coerceIn(-0.92f, 0.92f),
                    kind = lm,
                )
            )
        }
        val pickupTarget = getTargetedPickup()?.let {
            NearbyPickupTarget(id = it.id, kind = it.kind, worldX = it.worldX, worldZ = it.worldZ)
        }
        val carcassTarget = findNearestActiveCarcass(2.25f)?.let { c ->
            NearbyCarcassTarget(
                id = c.id,
                speciesTitleFa = c.species.titleFa,
                carcassTitleFa = c.species.carcassTitleFa,
            )
        }
        return WorldHudSnapshot(
            pixelX = pixelX,
            pixelZ = pixelZ,
            pixelYaw = pixelYaw,
            nearbyLandmark = nearest,
            nearbyPickup = pickupTarget,
            nearbyCarcass = carcassTarget,
            radarBlips = blips,
            focusedResource = focusedHud,
            newPopups = projectedPopups,
            alertBadges = projectedAlerts,
        )
    }

    private fun lerpAngle(from: Float, to: Float, t: Float): Float {
        var diff = (to - from) % (2f * PI.toFloat())
        if (diff > PI.toFloat()) diff -= 2f * PI.toFloat()
        if (diff < -PI.toFloat()) diff += 2f * PI.toFloat()
        return from + diff * t
    }
}
