package com.example.scene3d

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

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
        hintFa = "میز کار باستانی — در گام‌های بعد تعمیر می‌شود",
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
) {
    FLINT(itemId = "flint", labelFa = "چخماق", xpReward = 8L),
    BRANCH(itemId = "branch", labelFa = "شاخه", xpReward = 6L),
}

enum class FloatingPopupKind {
    DAMAGE,
    HEAVY_DAMAGE,
    RESOURCE,
    XP,
}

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
    val worldX: Float,
    val worldZ: Float,
    val yaw: Float,
    val scale: Float = 1f,
    val maxHp: Int = 80,
    var hp: Int = 80,
    var active: Boolean = true,
    var hitShakeSec: Float = 0f,
    var respawnSec: Float = 0f,
)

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

data class PendingGatherReward(
    val itemDeltas: Map<String, Long>,
    val xpGain: Long,
)

data class RadarBlip(
    val normX: Float, // -1..1 relative to Pixel
    val normZ: Float, // -1..1 relative to Pixel
    val kind: ForestLandmarkId,
)

data class WorldHudSnapshot(
    val pixelX: Float = -1.8f,
    val pixelZ: Float = 0.9f,
    val pixelYaw: Float = 0.25f,
    val nearbyLandmark: ForestLandmarkId? = null,
    val nearbyPickup: NearbyPickupTarget? = null,
    val radarBlips: List<RadarBlip> = emptyList(),
    val focusedResource: FocusedResourceHud? = null,
    val newPopups: List<WorldFloatingPopup> = emptyList(),
)

/**
 * Deterministic 60fps world simulation for Step 1-3 ("حس کنترل، کمبوی مبارزه، برداشت واقعی"):
 * - Smooth 8-directional locomotion, Dash burst & micro-lunge
 * - 3-hit melee combo + heavy strike with distinct Fist/Club damage & camera impact trauma
 * - Real ground gathering (flint & fallen branches) and multi-hit harvestable trees with HP bars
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
    private var nextPopupId: Long = 1L

    private val clearingLimitRadius = 10.2f
    private val pickupReachRadius = 1.55f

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

    // Harvestable timber trees around clearing edges (distinct from outer perimeter ancient pines)
    val harvestTrees: List<HarvestTreeNode> = listOf(
        HarvestTreeNode("tree_0", "درخت کاج جوان", -4.4f, 3.5f, 0.35f, scale = 0.96f),
        HarvestTreeNode("tree_1", "درخت کاج جوان", 4.4f, 3.4f, 1.55f, scale = 1.02f),
        HarvestTreeNode("tree_2", "درخت بلوط جنگلی", -6.9f, -4.4f, 2.40f, scale = 1.05f),
        HarvestTreeNode("tree_3", "درخت بلوط جنگلی", 6.8f, -4.5f, 0.85f, scale = 1.00f),
        HarvestTreeNode("tree_4", "درخت جنگلی", 0.3f, 5.4f, 2.05f, scale = 0.94f),
    )

    private var focusedTreeId: String? = null
    private var focusTimerSec: Float = 0f
    private var targetedPickupId: String? = null

    private val pendingPopups = ArrayList<PendingWorldPopup>(8)
    private val pendingRewards = ArrayList<PendingGatherReward>(4)

    fun step(
        dtSec: Float,
        joyX: Float,
        joyY: Float,
        dashTriggerSeq: Int,
        attackTriggerSeq: Int,
        attackIsHeavy: Boolean,
        pickupTriggerSeq: Int,
        selectedWeaponSlot: Int,
    ) {
        val dt = dtSec.coerceIn(0.001f, 0.05f)
        elapsedSec += dt
        activeWeaponSlot = selectedWeaponSlot

        if (cameraShakeTrauma > 0f) {
            cameraShakeTrauma = (cameraShakeTrauma - dt * 2.6f).coerceAtLeast(0f)
        }
        if (focusTimerSec > 0f) {
            focusTimerSec = (focusTimerSec - dt).coerceAtLeast(0f)
            if (focusTimerSec <= 0f) focusedTreeId = null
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
            performAttack(isHeavy = attackIsHeavy, weaponSlot = selectedWeaponSlot)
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

        // Resolve soft circle colliders against landmarks, living trees & perimeter
        for (lm in ForestLandmarkId.entries) {
            pushCircleOut(lm.worldX, lm.worldZ, lm.collisionRadius + 0.32f)
        }
        for (tree in harvestTrees) {
            if (tree.active) {
                pushCircleOut(tree.worldX, tree.worldZ, 0.56f)
            }
            if (tree.hitShakeSec > 0f) {
                tree.hitShakeSec = (tree.hitShakeSec - dt).coerceAtLeast(0f)
            }
            if (!tree.active && tree.respawnSec > 0f) {
                tree.respawnSec -= dt
                if (tree.respawnSec <= 0f) {
                    tree.respawnSec = 0f
                    tree.hp = tree.maxHp
                    tree.active = true
                }
            }
        }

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
                pendingPopups.add(
                    PendingWorldPopup(
                        id = nextPopupId++,
                        text = "+${bestPickup.kind.xpReward} XP",
                        kind = FloatingPopupKind.XP,
                        worldX = bestPickup.worldX + 0.25f,
                        worldY = groundY + 0.98f,
                        worldZ = bestPickup.worldZ,
                    )
                )
                pendingRewards.add(
                    PendingGatherReward(
                        itemDeltas = mapOf(bestPickup.kind.itemId to 1L),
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

    private fun performAttack(isHeavy: Boolean, weaponSlot: Int) {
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
        attackTimerSec = attackDurationSec

        // Snappy forward micro-lunge on strike
        val lunge = if (isHeavy) 0.26f else 0.14f
        pixelX += sin(pixelYaw) * lunge
        pixelZ += cos(pixelYaw) * lunge

        val reach = if (weaponSlot == 1) 2.25f else 1.85f
        val fwdX = sin(pixelYaw)
        val fwdZ = cos(pixelYaw)

        // Find best active harvest tree inside melee arc
        var bestTree: HarvestTreeNode? = null
        var bestScore = Float.MAX_VALUE
        for (tree in harvestTrees) {
            if (!tree.active) continue
            val dx = tree.worldX - pixelX
            val dz = tree.worldZ - pixelZ
            val dist = hypot(dx, dz)
            if (dist > reach) continue
            val dot = if (dist > 0.001f) (dx * fwdX + dz * fwdZ) / dist else 1f
            if (dist < 1.30f || dot >= -0.05f) {
                if (dist < bestScore) {
                    bestScore = dist
                    bestTree = tree
                }
            }
        }

        if (bestTree != null) {
            // Auto-orient gently toward struck tree
            val targetYaw = atan2(bestTree.worldX - pixelX, bestTree.worldZ - pixelZ)
            pixelYaw = lerpAngle(pixelYaw, targetYaw, 0.65f)

            val baseDmg = if (weaponSlot == 1) 22f else 12f
            val mult = when {
                isHeavy -> 1.95f
                activeComboStep == 1 -> 1.0f
                activeComboStep == 2 -> 1.20f
                else -> 1.55f
            }
            val dmg = (baseDmg * mult).roundToInt().coerceAtLeast(1)
            bestTree.hp = (bestTree.hp - dmg).coerceAtLeast(0)
            bestTree.hitShakeSec = if (isHeavy || activeComboStep == 3) 0.30f else 0.20f

            focusedTreeId = bestTree.id
            focusTimerSec = 3.6f

            // Subtle tactile camera impact trauma
            cameraShakeTrauma = maxOf(
                cameraShakeTrauma,
                if (isHeavy || activeComboStep == 3) 0.56f else 0.32f,
            )

            val ty = terrainHeightAt(bestTree.worldX, bestTree.worldZ)
            pendingPopups.add(
                PendingWorldPopup(
                    id = nextPopupId++,
                    text = if (isHeavy || activeComboStep == 3) "-$dmg!" else "-$dmg",
                    kind = if (isHeavy || activeComboStep == 3) FloatingPopupKind.HEAVY_DAMAGE else FloatingPopupKind.DAMAGE,
                    worldX = bestTree.worldX,
                    worldY = ty + 1.45f,
                    worldZ = bestTree.worldZ,
                )
            )

            if (bestTree.hp <= 0) {
                bestTree.active = false
                bestTree.respawnSec = 32f
                focusedTreeId = null
                focusTimerSec = 0f

                pendingPopups.add(
                    PendingWorldPopup(
                        id = nextPopupId++,
                        text = "+۳ چوب",
                        kind = FloatingPopupKind.RESOURCE,
                        worldX = bestTree.worldX,
                        worldY = ty + 1.95f,
                        worldZ = bestTree.worldZ,
                    )
                )
                pendingPopups.add(
                    PendingWorldPopup(
                        id = nextPopupId++,
                        text = "+۲۰ XP",
                        kind = FloatingPopupKind.XP,
                        worldX = bestTree.worldX + 0.35f,
                        worldY = ty + 2.35f,
                        worldZ = bestTree.worldZ,
                    )
                )
                pendingRewards.add(
                    PendingGatherReward(
                        itemDeltas = mapOf("wood" to 3L),
                        xpGain = 20L,
                    )
                )
            }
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

    /** Normalized `0..1` progression across the current attack animation, or `0f` when idle. */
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

    fun getFocusedTree(): HarvestTreeNode? {
        val id = focusedTreeId ?: return null
        return harvestTrees.firstOrNull { it.id == id && it.active }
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

    fun buildHudSnapshot(
        focusedHud: FocusedResourceHud? = null,
        projectedPopups: List<WorldFloatingPopup> = emptyList(),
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
        return WorldHudSnapshot(
            pixelX = pixelX,
            pixelZ = pixelZ,
            pixelYaw = pixelYaw,
            nearbyLandmark = nearest,
            nearbyPickup = pickupTarget,
            radarBlips = blips,
            focusedResource = focusedHud,
            newPopups = projectedPopups,
        )
    }

    private fun lerpAngle(from: Float, to: Float, t: Float): Float {
        var diff = (to - from) % (2f * PI.toFloat())
        if (diff > PI.toFloat()) diff -= 2f * PI.toFloat()
        if (diff < -PI.toFloat()) diff += 2f * PI.toFloat()
        return from + diff * t
    }
}
