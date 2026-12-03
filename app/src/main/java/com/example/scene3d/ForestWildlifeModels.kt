package com.example.scene3d

import kotlin.random.Random

enum class AnimalSpecies(
    val titleFa: String,
    val carcassTitleFa: String,
    val modelFile: String,
    val maxHp: Int,
    val attackDamage: Int,
    val walkSpeed: Float,
    val chaseOrFleeSpeed: Float,
    val alertRadius: Float,
    val safeDistance: Float,
    val collisionRadius: Float,
    val barHeight: Float,
    val popupHeight: Float,
    val isPredator: Boolean,
    val isSmallTrapPrey: Boolean,
    val xpReward: Long,
) {
    RABBIT(
        titleFa = "خرگوش",
        carcassTitleFa = "لاشه خرگوش",
        modelFile = "animal_rabbit.glb",
        maxHp = 30,
        attackDamage = 0,
        walkSpeed = 1.55f,
        chaseOrFleeSpeed = 5.4f,
        alertRadius = 4.1f,
        safeDistance = 7.6f,
        collisionRadius = 0.30f,
        barHeight = 0.85f,
        popupHeight = 0.65f,
        isPredator = false,
        isSmallTrapPrey = true,
        xpReward = 14L,
    ),
    PHEASANT(
        titleFa = "قرقاول",
        carcassTitleFa = "لاشه قرقاول",
        modelFile = "animal_pheasant.glb",
        maxHp = 25,
        attackDamage = 0,
        walkSpeed = 1.45f,
        chaseOrFleeSpeed = 5.1f,
        alertRadius = 3.9f,
        safeDistance = 7.3f,
        collisionRadius = 0.28f,
        barHeight = 0.88f,
        popupHeight = 0.65f,
        isPredator = false,
        isSmallTrapPrey = true,
        xpReward = 14L,
    ),
    DEER(
        titleFa = "گوزن",
        carcassTitleFa = "لاشه گوزن",
        modelFile = "animal_deer.glb",
        maxHp = 140,
        attackDamage = 0,
        walkSpeed = 2.0f,
        chaseOrFleeSpeed = 6.2f,
        alertRadius = 4.9f,
        safeDistance = 8.6f,
        collisionRadius = 0.50f,
        barHeight = 1.65f,
        popupHeight = 1.25f,
        isPredator = false,
        isSmallTrapPrey = false,
        xpReward = 35L,
    ),
    COYOTE(
        titleFa = "کایوت",
        carcassTitleFa = "لاشه کایوت",
        modelFile = "animal_coyote.glb",
        maxHp = 90,
        attackDamage = 8,
        walkSpeed = 2.1f,
        chaseOrFleeSpeed = 4.8f,
        alertRadius = 5.2f,
        safeDistance = 9.0f,
        collisionRadius = 0.42f,
        barHeight = 1.15f,
        popupHeight = 0.90f,
        isPredator = true,
        isSmallTrapPrey = false,
        xpReward = 30L,
    ),
    BOAR(
        titleFa = "گراز وحشی",
        carcassTitleFa = "لاشه گراز",
        modelFile = "animal_boar.glb",
        maxHp = 150,
        attackDamage = 12,
        walkSpeed = 1.75f,
        chaseOrFleeSpeed = 6.4f,
        alertRadius = 2.6f,
        safeDistance = 9.2f,
        collisionRadius = 0.54f,
        barHeight = 1.25f,
        popupHeight = 0.95f,
        isPredator = true,
        isSmallTrapPrey = false,
        xpReward = 45L,
    );

    fun rollCarcassDrops(): Map<String, Long> {
        val drops = LinkedHashMap<String, Long>()
        when (this) {
            RABBIT -> {
                drops["meat_raw"] = 1L
                drops["hide"] = 1L
                if (Random.nextFloat() < 0.65f) drops["bone"] = 1L
            }
            PHEASANT -> {
                drops["meat_raw"] = 1L
                drops["feather"] = 2L + Random.nextInt(2).toLong()
            }
            DEER -> {
                drops["meat_raw"] = 3L
                drops["hide"] = 2L
                drops["sinew"] = 1L + Random.nextInt(2).toLong()
                drops["bone"] = 1L
            }
            COYOTE -> {
                drops["meat_raw"] = 2L
                drops["hide"] = 1L + Random.nextInt(2).toLong()
                drops["sinew"] = 1L
                drops["bone"] = 1L
            }
            BOAR -> {
                drops["meat_raw"] = 3L
                drops["hide"] = 2L
                drops["fat"] = 2L
                drops["bone"] = 1L + Random.nextInt(2).toLong()
            }
        }
        return drops
    }
}

enum class AnimalAiState {
    WANDER,
    ALERT,
    FLEE,
    CHASE,
    CHARGE_WINDUP,
    CHARGING,
    TRAPPED,
    DEAD,
}

data class WildAnimalEntity(
    val id: String,
    val species: AnimalSpecies,
    val homeX: Float,
    val homeZ: Float,
    var worldX: Float = homeX,
    var worldZ: Float = homeZ,
    var yaw: Float = 0f,
    var hp: Int = species.maxHp,
    var state: AnimalAiState = AnimalAiState.WANDER,
    var stateTimerSec: Float = 0f,
    var wanderTargetX: Float = homeX,
    var wanderTargetZ: Float = homeZ,
    var idlePauseSec: Float = 0.8f,
    var attackCooldownSec: Float = 0f,
    var hitShakeSec: Float = 0f,
    var respawnSec: Float = 0f,
    var walkPhase: Float = 0f,
    var speedNorm: Float = 0f,
    var chargeYaw: Float = 0f,
    var chargeDistance: Float = 4.6f,
    var chargeHitDealt: Boolean = false,
    var trappedByTrapId: String? = null,
    var alertBadgeSec: Float = 0f,
)

data class AnimalCarcassNode(
    val id: String,
    val species: AnimalSpecies,
    var worldX: Float = 0f,
    var worldZ: Float = 0f,
    var yaw: Float = 0f,
    var hp: Int = 40,
    val maxHp: Int = 40,
    var active: Boolean = false,
    var hitShakeSec: Float = 0f,
    var despawnSec: Float = 0f,
    var lootRolled: Boolean = false,
    val pendingDrops: MutableMap<String, Long> = linkedMapOf(),
)

data class WorldTrapNode(
    val id: String,
    var worldX: Float = 0f,
    var worldZ: Float = 0f,
    var active: Boolean = false,
    var triggered: Boolean = false,
    var caughtAnimalId: String? = null,
)
