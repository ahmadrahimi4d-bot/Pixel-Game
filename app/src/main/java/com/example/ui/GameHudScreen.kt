package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.GameRepository
import com.example.data.InventoryEntryDoc
import com.example.data.PlayerProfileDoc
import com.example.scene3d.FilamentForestSceneView
import com.example.scene3d.FloatingPopupKind
import com.example.scene3d.FocusedResourceHud
import com.example.scene3d.ForestLandmarkId
import com.example.scene3d.ForestWorldSimulation
import com.example.scene3d.RadarBlip
import com.example.scene3d.ScenePerfStats
import com.example.scene3d.WorldAlertBadge
import com.example.scene3d.WorldFloatingPopup
import com.example.ui.components.GameBagXpPlate
import com.example.ui.components.GameCodexWindowFrame
import com.example.ui.components.GameImageMedallion
import com.example.ui.components.GamePaintedTabPlate
import com.example.ui.components.GamePaintedTrackBar
import com.example.ui.components.GameResourceHpPlaque
import com.example.ui.components.GameTexturedButton
import com.example.ui.components.ItemArtIcon
import com.example.ui.components.SculptedPortraitStatusPlate
import com.example.ui.components.TexturedButtonStyle
import com.example.ui.theme.AmberCopper
import com.example.ui.theme.BorderCopper
import com.example.ui.theme.CopperBright
import com.example.ui.theme.CyanEnergy
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.ObsidianForest
import com.example.ui.theme.OilGold
import com.example.viewmodel.GameUiSettings
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.HudWeaponSlot
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

// TEST-ONLY FPS BAR: Set to false or remove this block before production release.
private const val SHOW_DEBUG_FPS_BAR = true

/**
 * Step 1-2 Lush Forest HUD layered seamlessly over the live Google Filament PBR 3D world.
 */
@Composable
fun GameHudScreen(
    profile: PlayerProfileDoc,
    settings: GameUiSettings,
    viewModel: GameViewModel,
) {
    val hud by viewModel.hudState.collectAsStateWithLifecycle()
    val worldSnapshot by viewModel.worldSnapshot.collectAsStateWithLifecycle()
    val inventory by viewModel.inventory.collectAsStateWithLifecycle()
    val weaponSlots by viewModel.weaponSlots.collectAsStateWithLifecycle()
    val toolCombatState by viewModel.toolCombatState.collectAsStateWithLifecycle()
    val showHohoDialogue by viewModel.showHohoDialogue.collectAsStateWithLifecycle()
    val hohoDialogueIndex by viewModel.hohoDialogueIndex.collectAsStateWithLifecycle()
    val inspectedLandmark by viewModel.inspectedLandmark.collectAsStateWithLifecycle()
    val showInventoryModal by viewModel.showInventoryModal.collectAsStateWithLifecycle()
    val carcassLootSession by viewModel.carcassLootSession.collectAsStateWithLifecycle()
    val carcassSyncCommand by viewModel.carcassSyncCommand.collectAsStateWithLifecycle()
    val showWorkshopModal by viewModel.showWorkshopModal.collectAsStateWithLifecycle()
    val workshopHandCraftOnly by viewModel.workshopHandCraftOnly.collectAsStateWithLifecycle()

    val worldSimulation = remember { ForestWorldSimulation() }
    var perfStats by remember { mutableStateOf(ScenePerfStats()) }
    var drawerExpanded by remember { mutableStateOf(false) }
    var showCodexModal by remember { mutableStateOf(false) }

    LaunchedEffect(carcassSyncCommand?.seq) {
        carcassSyncCommand?.let { cmd ->
            worldSimulation.applyCarcassLootUpdate(cmd.carcassId, cmd.remainingDrops)
        }
    }

    BackHandler {
        when {
            showWorkshopModal -> viewModel.dismissWorkshop()
            showInventoryModal -> viewModel.dismissInventory()
            showHohoDialogue -> viewModel.dismissHohoDialogue()
            inspectedLandmark != null -> viewModel.dismissLandmarkInspect()
            showCodexModal -> showCodexModal = false
            drawerExpanded -> drawerExpanded = false
            else -> viewModel.returnToMainMenu()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        FilamentForestSceneView(
            simulation = worldSimulation,
            joystickX = hud.joystickX,
            joystickY = hud.joystickY,
            dashTriggerSeq = hud.dashTriggerSeq,
            attackTriggerSeq = hud.attackTriggerSeq,
            attackIsHeavy = hud.attackIsHeavy,
            pickupTriggerSeq = hud.pickupTriggerSeq,
            placeTrapTriggerSeq = hud.placeTrapTriggerSeq,
            openCarcassTriggerSeq = hud.openCarcassTriggerSeq,
            pauseRendering = showInventoryModal,
            selectedWeaponSlot = hud.selectedWeaponSlot,
            toolState = toolCombatState,
            shielding = hud.shielding,
            beltLampActive = hud.beltLampActive,
            ambientParticles = settings.ambientParticles,
            onHudSnapshot = { snapshot -> viewModel.updateWorldSnapshot(snapshot) },
            onGatherReward = { deltas, xpGain, durUsed, smallPrey, predators, skinned, dmgTaken ->
                viewModel.recordGatherReward(
                    itemDeltas = deltas,
                    xpGain = xpGain,
                    durabilityUsed = durUsed,
                    smallPreyDelta = smallPrey,
                    predatorsDelta = predators,
                    carcassesSkinnedDelta = skinned,
                    playerDamageTaken = dmgTaken,
                )
            },
            onOpenCarcassLoot = { carcassId, speciesFa, drops ->
                viewModel.openCarcassLoot(carcassId, speciesFa, drops)
            },
            onPerfStats = { stats -> perfStats = stats },
            modifier = Modifier.fillMaxSize(),
        )

        // World-space resource HP bar, animal ! alert badges + floating combat/gather numbers above 3D world
        WorldSpaceCombatAndGatherLayer(
            focusedResource = worldSnapshot.focusedResource,
            alertBadges = worldSnapshot.alertBadges,
            incomingPopups = worldSnapshot.newPopups,
            modifier = Modifier.fillMaxSize(),
        )

        if (hud.beltLampActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(OilGold.copy(alpha = 0.14f), Color.Transparent)
                        )
                    ),
            )
        }

        if (hud.shielding) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(CyanEnergy.copy(alpha = 0.22f), Color.Transparent)
                        )
                    ),
            )
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // TOP ROW
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.alpha(settings.hudOpacity),
                        ) {
                            SculptedPortraitStatusPlate(
                                level = profile.level,
                                hpFraction = (profile.hp / profile.maxHp).toFloat(),
                                hpText = "${profile.hp.toInt()}/${profile.maxHp.toInt()}",
                                energyFraction = (profile.energy / profile.maxEnergy).toFloat(),
                                energyText = "${profile.energy.toInt()}/${profile.maxEnergy.toInt()}",
                                oilFraction = (profile.oil / 100.0).toFloat(),
                                oilText = "${profile.oil.toInt()}%",
                                modifier = Modifier.testTag("hud_portrait_plate"),
                            )
                            CompactGatherBagStrip(
                                profile = profile,
                                inventory = inventory,
                                modifier = Modifier.testTag("hud_gather_bag_strip"),
                            )
                        }

                        Row(
                            modifier = Modifier.alpha(settings.hudOpacity),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            AnimatedVisibility(
                                visible = drawerExpanded,
                                enter = fadeIn() + expandHorizontally(expandFrom = Alignment.End),
                                exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.End),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GameImageMedallion(
                                        drawableRes = R.drawable.ui_hud_medallion_codex,
                                        contentDescription = "کدکس داستان",
                                        size = 52.dp,
                                        modifier = Modifier.testTag("hud_codex_button"),
                                        onTap = { showCodexModal = true },
                                    )
                                    GameImageMedallion(
                                        drawableRes = R.drawable.ui_hud_medallion_home,
                                        contentDescription = "منوی اصلی",
                                        size = 52.dp,
                                        modifier = Modifier.testTag("hud_main_menu_button"),
                                        onTap = { viewModel.returnToMainMenu() },
                                    )
                                }
                            }

                            GameImageMedallion(
                                drawableRes = R.drawable.ui_hud_medallion_bag,
                                contentDescription = "کوله‌پشتی",
                                size = 52.dp,
                                isActive = showInventoryModal,
                                modifier = Modifier.testTag("hud_bag_button"),
                                onTap = { viewModel.openInventory() },
                            )

                            GameImageMedallion(
                                drawableRes = if (drawerExpanded) {
                                    R.drawable.ui_hud_medallion_close
                                } else {
                                    R.drawable.ui_hud_medallion_tools
                                },
                                contentDescription = if (drawerExpanded) "بستن منو" else "ابزارها",
                                size = 52.dp,
                                isActive = drawerExpanded,
                                modifier = Modifier.testTag("hud_drawer_toggle"),
                                onTap = { drawerExpanded = !drawerExpanded },
                            )

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                TexturedCompassRadar(
                                    blips = worldSnapshot.radarBlips,
                                    playerYaw = worldSnapshot.pixelYaw,
                                    modifier = Modifier
                                        .size(88.dp)
                                        .testTag("hud_mini_radar"),
                                )
                                Text(
                                    text = "جنگل انبوه",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IvoryCream.copy(alpha = 0.88f),
                                )
                            }
                        }
                    }
                }

                // BOTTOM ROW
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    TexturedAnalogJoystick(
                        onMove = { dx, dy -> viewModel.setJoystickVector(dx, dy) },
                        modifier = Modifier
                            .size(124.dp)
                            .testTag("hud_joystick"),
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val nearby = worldSnapshot.nearbyLandmark
                        val nearbyCarcass = worldSnapshot.nearbyCarcass
                        val trapQty = inventory.firstOrNull { it.itemId == "rope_trap" }?.quantity ?: 0L
                        AnimatedVisibility(
                            visible = (nearby != null || nearbyCarcass != null) &&
                                !showHohoDialogue &&
                                !showCodexModal &&
                                !showInventoryModal &&
                                !showWorkshopModal &&
                                inspectedLandmark == null,
                            enter = fadeIn() + scaleIn(initialScale = 0.90f),
                            exit = fadeOut() + scaleOut(targetScale = 0.90f),
                        ) {
                            when {
                                nearbyCarcass != null -> {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        GameTexturedButton(
                                            onClick = { viewModel.triggerOpenNearbyCarcass() },
                                            style = TexturedButtonStyle.EMERALD,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("hud_inspect_carcass"),
                                        ) {
                                            ItemArtIcon(
                                                itemId = "stone_sickle",
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = "برداشت ${nearbyCarcass.carcassTitleFa}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.sp),
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                nearby != null -> {
                                    nearby.let { lm ->
                                        val workshopLabel = if (profile.workshopRepaired) {
                                            "ورود به کارگاه"
                                        } else {
                                            "بررسی کارگاه ویران"
                                        }
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            GameTexturedButton(
                                                onClick = { viewModel.interactWithNearbyLandmark() },
                                                style = TexturedButtonStyle.EMERALD,
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("hud_interact_landmark"),
                                            ) {
                                                if (lm == ForestLandmarkId.HOHO_ROCK) {
                                                    Image(
                                                        painter = painterResource(id = R.drawable.hoho_portrait),
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .size(20.dp)
                                                            .clip(CircleShape)
                                                            .border(1.dp, BorderCopper, CircleShape),
                                                    )
                                                    Text(
                                                        text = "هوهو",
                                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                    )
                                                } else {
                                                    if (lm == ForestLandmarkId.RUINED_WORKSHOP) {
                                                        ItemArtIcon(
                                                            itemId = "WORKSHOP_TOOLS",
                                                            contentDescription = null,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    } else {
                                                        Image(
                                                            painter = painterResource(id = R.drawable.ui_icon_codex_book),
                                                            contentDescription = null,
                                                            contentScale = ContentScale.Fit,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                    }
                                                    Text(
                                                        text = if (lm == ForestLandmarkId.RUINED_WORKSHOP) {
                                                            workshopLabel
                                                        } else {
                                                            "بررسی"
                                                        },
                                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.sp),
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (trapQty > 0L &&
                            !showHohoDialogue &&
                            !showCodexModal &&
                            !showInventoryModal &&
                            !showWorkshopModal
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                GamePaintedTabPlate(
                                    selected = true,
                                    onClick = { viewModel.deployRopeTrap() },
                                    modifier = Modifier
                                        .width(122.dp)
                                        .height(30.dp)
                                        .testTag("hud_quick_deploy_trap"),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        ItemArtIcon(
                                            itemId = "rope_trap",
                                            contentDescription = "کاشت تله",
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "کاشت تله ($trapQty)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = OilGold,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        TexturedWeaponDock3Slots(
                            slots = weaponSlots,
                            selectedSlot = hud.selectedWeaponSlot,
                            onSelectSlot = { viewModel.selectWeaponSlot(it) },
                            modifier = Modifier.alpha(settings.hudOpacity),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(width = 182.dp, height = 146.dp)
                            .alpha(settings.hudOpacity),
                    ) {
                        GameImageMedallion(
                            drawableRes = R.drawable.ui_hud_lamp,
                            contentDescription = "چراغ کمری",
                            size = 48.dp,
                            isActive = hud.beltLampActive,
                            onTap = { viewModel.toggleBeltLamp() },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(end = 10.dp)
                                .testTag("hud_lamp_button"),
                        )

                        GameImageMedallion(
                            drawableRes = R.drawable.ui_hud_dash,
                            contentDescription = "جهش",
                            size = 52.dp,
                            cooldownProgress = hud.dashCooldownProgress,
                            onTap = { viewModel.triggerDash() },
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 16.dp, bottom = 34.dp)
                                .testTag("hud_dash_button"),
                        )

                        GameImageMedallion(
                            drawableRes = R.drawable.ui_hud_shield,
                            contentDescription = "سپر دفاعی",
                            size = 48.dp,
                            isActive = hud.shielding,
                            onPressHoldChange = { active -> viewModel.setShielding(active) },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(end = 36.dp)
                                .testTag("hud_shield_button"),
                        )

                        val pickupTarget = worldSnapshot.nearbyPickup
                        val isPickupMode = pickupTarget != null
                        GameImageMedallion(
                            drawableRes = if (isPickupMode) R.drawable.ui_hud_pickup else R.drawable.ui_hud_attack,
                            contentDescription = if (isPickupMode) {
                                "برداشت ${pickupTarget?.kind?.labelFa ?: ""}"
                            } else {
                                "ضربه سریع و سنگین"
                            },
                            size = 76.dp,
                            isActive = isPickupMode,
                            onTap = {
                                if (isPickupMode) {
                                    viewModel.triggerPickup()
                                } else {
                                    viewModel.triggerAttack(isHeavy = false)
                                }
                            },
                            onLongPress = if (isPickupMode) null else { { viewModel.triggerAttack(isHeavy = true) } },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .testTag("hud_attack_button"),
                        )
                    }
                }
            }
        }

        if (showCodexModal) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianForest.copy(alpha = 0.80f))
                        .clickable { showCodexModal = false }
                        .safeDrawingPadding()
                        .padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    MenuCodexDialog(profile = profile) { showCodexModal = false }
                }
            }
        }

        AnimatedVisibility(
            visible = showHohoDialogue,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianForest.copy(alpha = 0.78f))
                        .clickable { viewModel.dismissHohoDialogue() }
                        .safeDrawingPadding()
                        .padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    HohoSanctuaryAndQuestsModal(
                        profile = profile,
                        inventory = inventory,
                        dialogueIndex = hohoDialogueIndex,
                        onNextDialogue = { viewModel.advanceHohoDialogue() },
                        onClaimQuest = { questId -> viewModel.claimHohoQuest(questId) },
                        onDismiss = { viewModel.dismissHohoDialogue() },
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = inspectedLandmark != null,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f),
        ) {
            inspectedLandmark?.let { landmark ->
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ObsidianForest.copy(alpha = 0.80f))
                            .clickable { viewModel.dismissLandmarkInspect() }
                            .safeDrawingPadding()
                            .padding(10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        LandmarkInspectModal(
                            landmark = landmark,
                            onClose = { viewModel.dismissLandmarkInspect() },
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showInventoryModal,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianForest.copy(alpha = 0.80f))
                        .clickable { viewModel.dismissInventory() }
                        .safeDrawingPadding()
                        .padding(4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {},
                    ) {
                        InventoryThreePanelModal(
                            profile = profile,
                            inventory = inventory,
                            carcassSession = carcassLootSession,
                            onSlotEquipment = { itemId, targetWeaponSlot ->
                                viewModel.slotEquipmentItem(itemId, targetWeaponSlot)
                            },
                            onUnslotEquipment = { itemId, targetBackpackSlot ->
                                viewModel.unslotEquipmentItem(itemId, targetBackpackSlot)
                            },
                            onMoveBackpackItem = { itemId, targetSlotIndex ->
                                viewModel.moveBackpackItem(itemId, targetSlotIndex)
                            },
                            onExpandCapacity = { viewModel.expandBackpackCapacity() },
                            onLootOneItem = { itemId, takeAllStack, targetBackpackSlot ->
                                viewModel.lootCarcassItem(itemId, takeAllStack, targetBackpackSlot)
                            },
                            onLootAll = { viewModel.lootAllCarcass() },
                            onDeployTrap = { viewModel.deployRopeTrap() },
                            onDropOne = { itemId -> viewModel.dropOneItem(itemId) },
                            onBlockedLootDrop = {
                                viewModel.postHudFeedback("انتقال از کوله‌پشتی به لاشه ممکن نیست!")
                            },
                            onClose = { viewModel.dismissInventory() },
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showWorkshopModal,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianForest.copy(alpha = 0.80f))
                        .clickable { viewModel.dismissWorkshop() }
                        .safeDrawingPadding()
                        .padding(6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {},
                    ) {
                        WorkshopCraftingModal(
                            profile = profile,
                            inventory = inventory,
                            handCraftOnly = workshopHandCraftOnly,
                            onCraftRecipe = { recipe -> viewModel.craftRecipe(recipe) },
                            onRepairWorkshop = { viewModel.repairWorkshop() },
                            onRepairTool = { itemId -> viewModel.repairTool(itemId) },
                            onClose = { viewModel.dismissWorkshop() },
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = hud.feedbackMessage != null,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(top = if (SHOW_DEBUG_FPS_BAR) 36.dp else 8.dp),
        ) {
            hud.feedbackMessage?.let { msg ->
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    GamePaintedTabPlate(
                        selected = true,
                        onClick = {},
                        modifier = Modifier
                            .widthIn(min = 180.dp, max = 380.dp)
                            .height(34.dp)
                            .testTag("hud_feedback_pill"),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = OilGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        )
                    }
                }
            }
        }

        // TEST-ONLY: Transparent top FPS bar for performance testing (removed before release)
        if (SHOW_DEBUG_FPS_BAR) {
            val fpsColor = when {
                perfStats.fps >= 50 -> EmeraldGlow
                perfStats.fps >= 35 -> OilGold
                else -> Color(0xFFFF6B57)
            }
            val frameMsFormatted = ((perfStats.frameTimeMs * 10f).roundToInt() / 10f).toString()
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .safeDrawingPadding()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianForest.copy(alpha = 0.42f))
                        .border(1.dp, IvoryCream.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("debug_fps_bar"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(fpsColor),
                    )
                    Text(
                        text = "FPS ${perfStats.fps}  •  ${frameMsFormatted}ms  •  ${perfStats.modelInstances} inst",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = IvoryCream.copy(alpha = 0.92f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private class ActiveFloatingPopup(
    val popup: WorldFloatingPopup,
    val progress: Animatable<Float, *> = Animatable(0f),
)

@Composable
private fun WorldSpaceCombatAndGatherLayer(
    focusedResource: FocusedResourceHud?,
    alertBadges: List<WorldAlertBadge>,
    incomingPopups: List<WorldFloatingPopup>,
    modifier: Modifier = Modifier,
) {
    val activePopups = remember { mutableStateListOf<ActiveFloatingPopup>() }
    val seenIds = remember { HashSet<Long>() }

    LaunchedEffect(incomingPopups) {
        for (p in incomingPopups) {
            if (seenIds.add(p.id)) {
                if (activePopups.size >= 7) {
                    activePopups.removeAt(0)
                }
                activePopups.add(ActiveFloatingPopup(p))
            }
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        // 0. World-space ! warning badges above startled or charging animals
        alertBadges.forEach { badge ->
            val isWide = badge.text.length > 2
            val badgeW = if (isWide) 64.dp else 26.dp
            val badgeH = 26.dp
            val bx = (badge.normX * widthPx - with(density) { badgeW.toPx() } * 0.5f).roundToInt()
            val by = (badge.normY * heightPx - with(density) { badgeH.toPx() }).roundToInt()
            val rimColor = if (badge.isDanger) Color(0xFFFF4D43) else OilGold
            Box(
                modifier = Modifier
                    .offset { IntOffset(bx, by) }
                    .size(width = badgeW, height = badgeH)
                    .testTag("world_alert_${badge.id}"),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val corner = size.height * 0.5f
                    drawRoundRect(
                        color = ObsidianForest.copy(alpha = 0.90f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner),
                    )
                    drawRoundRect(
                        color = rimColor,
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6.dp.toPx()),
                    )
                }
                Text(
                    text = badge.text,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = if (isWide) 10.sp else 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = rimColor,
                    maxLines = 1,
                )
            }
        }

        // 1. World-space painted resource HP plaque over struck/focused harvestable node
        focusedResource?.let { res ->
            val barW = 136.dp
            val barWpx = with(density) { barW.toPx() }
            val barX = (res.normX * widthPx - barWpx * 0.5f).roundToInt()
            val barY = (res.normY * heightPx).roundToInt()

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                GameResourceHpPlaque(
                    titleFa = res.titleFa,
                    hp = res.hp,
                    maxHp = res.maxHp,
                    modifier = Modifier
                        .offset { IntOffset(barX, barY) }
                        .testTag("world_resource_hp_bar"),
                )
            }
        }

        // 2. Floating combat damage & gather numbers
        activePopups.forEach { entry ->
            key(entry.popup.id) {
                LaunchedEffect(entry.popup.id) {
                    entry.progress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 880, easing = FastOutSlowInEasing),
                    )
                    activePopups.remove(entry)
                    seenIds.remove(entry.popup.id)
                }
                val p = entry.progress.value
                val alpha = when {
                    p < 0.14f -> (p / 0.14f).coerceIn(0f, 1f)
                    p > 0.65f -> (1f - (p - 0.65f) / 0.35f).coerceIn(0f, 1f)
                    else -> 1f
                }
                val popScale = if (p < 0.20f) 1.24f - 0.24f * (p / 0.20f) else 1f
                val risePx = with(density) { (44.dp * p).toPx() }
                val px = (entry.popup.normX * widthPx - with(density) { 78.dp.toPx() }).roundToInt()
                val py = (entry.popup.normY * heightPx - risePx).roundToInt()

                val textColor = when (entry.popup.kind) {
                    FloatingPopupKind.DAMAGE -> IvoryCream
                    FloatingPopupKind.HEAVY_DAMAGE -> OilGold
                    FloatingPopupKind.RESOURCE -> EmeraldGlow
                    FloatingPopupKind.XP -> CyanEnergy
                    FloatingPopupKind.ALERT -> Color(0xFFFF5A4E)
                }
                val fontSize = when (entry.popup.kind) {
                    FloatingPopupKind.HEAVY_DAMAGE -> 15.sp
                    FloatingPopupKind.ALERT -> 16.sp
                    FloatingPopupKind.RESOURCE -> 13.sp
                    else -> 14.sp
                }

                Box(
                    modifier = Modifier
                        .offset { IntOffset(px, py) }
                        .width(156.dp)
                        .scale(popScale)
                        .alpha(alpha),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = entry.popup.text,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = fontSize,
                            fontWeight = FontWeight.ExtraBold,
                            shadow = Shadow(
                                color = ObsidianForest,
                                offset = Offset(0f, 2f),
                                blurRadius = 5f,
                            ),
                        ),
                        color = textColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactGatherBagStrip(
    profile: PlayerProfileDoc,
    inventory: List<InventoryEntryDoc>,
    modifier: Modifier = Modifier,
) {
    val flintQty = inventory.firstOrNull { it.itemId == "flint" }?.quantity ?: 0L
    val branchQty = inventory.firstOrNull { it.itemId == "branch" }?.quantity ?: 0L
    val woodQty = inventory.firstOrNull { it.itemId == "wood" }?.quantity ?: 0L
    val xpNeeded = GameRepository.xpNeededForLevel(profile.level)
    val xpFrac = (profile.xp.toFloat() / xpNeeded.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        GameBagXpPlate(
            xpFraction = xpFrac,
            modifier = modifier,
        ) {
            Text(
                text = "چخماق $flintQty",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = CyanEnergy,
                maxLines = 1,
            )
            Text(
                text = "شاخه $branchQty",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = CopperBright,
                maxLines = 1,
            )
            Text(
                text = "چوب $woodQty",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = EmeraldGlow,
                maxLines = 1,
            )
            Text(
                text = "${profile.coins} سکه",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = OilGold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LandmarkInspectModal(
    landmark: ForestLandmarkId,
    onClose: () -> Unit,
) {
    val (subtitle, bodyText) = when (landmark) {
        ForestLandmarkId.CRASH_POD -> "لاشه سفینه و نشانه‌های پیرامون" to
            "کپسول فرود پیکسل میان سرخس‌ها و خزه‌های جنگل آرام گرفته است. بدنه‌ی عاجی و مس آن آسیب دیده و هنوز دود خفیفی از دریچه‌ی بالایی بلند می‌شود؛ در سمت دیگر محوطه نیز پورتال باستانی خاموش دیده می‌شود."
        ForestLandmarkId.BROKEN_PORTAL -> "سنگ‌افراشت رونی و کپسول فرود" to
            "پورتال خاموش با رون‌های فیروزه‌ای کم‌نور در لبه‌ی شرقی محوطه ایستاده و با مسیر خاکی به کپسول فرود پیکسل متصل است. برای بیدار کردن کامل این دروازه باید انرژی جنگل و هسته‌های گمشده را بازیابی کنید."
        ForestLandmarkId.RUINED_WORKSHOP -> "میز کار باستانی جنگل" to
            "کارگاه ویران هنوز سندان سنگی، چرخ‌دنده‌های مسی و چراغ قدیمی خود را حفظ کرده است. در گام‌های بعدی می‌توانی ابزارها و سلاح‌های تازه را همین‌جا ارتقا دهی."
        ForestLandmarkId.HOHO_ROCK -> landmark.titleFa to landmark.hintFa
    }

    GameCodexWindowFrame(
        modifier = Modifier
            .fillMaxHeight(0.88f)
            .widthIn(max = 720.dp)
            .testTag("landmark_inspect_modal"),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ui_icon_codex_book),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = landmark.titleFa,
                        style = MaterialTheme.typography.titleMedium,
                        color = CopperBright,
                    )
                }
                GameImageMedallion(
                    drawableRes = R.drawable.ui_hud_medallion_close,
                    contentDescription = "بستن",
                    size = 42.dp,
                    onTap = onClose,
                    modifier = Modifier.testTag("landmark_inspect_close_button"),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_inspect_pod_portal),
                    contentDescription = "نمای کپسول فرود و پورتال خاموش",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxHeight(0.95f)
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.5.dp, BorderCopper.copy(alpha = 0.85f), RoundedCornerShape(10.dp)),
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                ) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanEnergy,
                    )
                    Text(
                        text = bodyText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 20.sp,
                        ),
                        color = IvoryCream,
                    )
                }
            }
        }
    }
}

@Composable
private fun TexturedWeaponDock3Slots(
    slots: List<HudWeaponSlot>,
    selectedSlot: Int,
    onSelectSlot: (HudWeaponSlot) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Exact pixel-measured slot centers in ui_hud_weapon_dock.png (560x263) in LTR coordinates:
    // Left square = 21.07%, Middle square = 49.73%, Right square = 78.57%; Y center = 49.62%.
    // Slots are ordered RTL (slot 0 on the right, slot 1 middle, slot 2 left).
    val slotCentersX = remember { listOf(0.7857f, 0.4973f, 0.2107f) }
    val slotCenterY = 0.4962f

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = modifier
                .width(210.dp)
                .aspectRatio(560f / 263f),
        ) {
            val dockW = maxWidth
            val dockH = maxHeight
            val touchW = dockW * 0.22f
            val touchH = dockH * 0.56f

            Image(
                painter = painterResource(id = R.drawable.ui_hud_weapon_dock),
                contentDescription = "جایگاه سلاح‌ها",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )

            slots.take(3).forEachIndexed { idx, slot ->
                val centerX = slotCentersX[idx]
                val selected = slot.index == selectedSlot && slot.unlocked
                val iconKey = when {
                    !slot.unlocked -> "LOCKED"
                    slot.index == 0 -> "FIST"
                    else -> slot.itemId ?: slot.weaponId
                }
                Box(
                    modifier = Modifier
                        .offset(
                            x = dockW * centerX - touchW / 2f,
                            y = dockH * slotCenterY - touchH / 2f,
                        )
                        .size(width = touchW, height = touchH)
                        .clickable { onSelectSlot(slot) }
                        .testTag("weapon_slot_${slot.index}"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(
                                    Brush.radialGradient(
                                        listOf(CyanEnergy.copy(alpha = 0.45f), Color.Transparent)
                                    ),
                                    CircleShape,
                                ),
                        )
                    }
                    ItemArtIcon(
                        itemId = iconKey,
                        contentDescription = slot.titleFa,
                        modifier = Modifier
                            .size(if (selected) 26.dp else 22.dp)
                            .alpha(if (slot.unlocked) 1f else 0.48f),
                    )
                    if (slot.unlocked && slot.maxDurability > 0L) {
                        GamePaintedTrackBar(
                            fraction = slot.durability.toFloat() / slot.maxDurability.toFloat(),
                            fillColor = durabilityColor(slot.durability, slot.maxDurability),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 2.dp)
                                .width(28.dp)
                                .height(4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TexturedCompassRadar(
    blips: List<RadarBlip>,
    playerYaw: Float,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(id = R.drawable.ui_hud_radar_frame),
            contentDescription = "قطب‌نما",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Canvas(modifier = Modifier.fillMaxSize(0.54f)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * 0.44f

            blips.forEach { blip ->
                var bx = blip.normX
                var bz = blip.normZ
                val mag = hypot(bx, bz)
                if (mag > 0.92f && mag > 0.001f) {
                    bx = bx / mag * 0.92f
                    bz = bz / mag * 0.92f
                }
                val dotColor = when (blip.kind) {
                    ForestLandmarkId.HOHO_ROCK -> EmeraldGlow
                    ForestLandmarkId.BROKEN_PORTAL -> CyanEnergy
                    ForestLandmarkId.CRASH_POD -> OilGold
                    ForestLandmarkId.RUINED_WORKSHOP -> AmberCopper
                }
                drawCircle(
                    color = dotColor,
                    radius = 2.8.dp.toPx(),
                    center = Offset(c.x + bx * radius, c.y + bz * radius),
                )
            }

            // Pixel forward heading pointer
            val hx = sin(playerYaw) * (radius * 0.42f)
            val hz = cos(playerYaw) * (radius * 0.42f)
            drawLine(
                color = IvoryCream.copy(alpha = 0.85f),
                start = c,
                end = Offset(c.x + hx, c.y + hz),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(IvoryCream, 3.3.dp.toPx(), c)
        }
    }
}

@Composable
private fun TexturedAnalogJoystick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragTarget by remember { mutableStateOf(Offset.Zero) }
    var isTouching by remember { mutableStateOf(false) }

    val knobOffset by animateOffsetAsState(
        targetValue = dragTarget,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = if (isTouching) 2400f else 520f),
        label = "joystick_knob_offset",
    )
    val activeAlpha by animateFloatAsState(
        targetValue = if (isTouching) 0.98f else 0.60f,
        animationSpec = spring(stiffness = 480f),
        label = "joystick_alpha",
    )

    BoxWithConstraints(
        modifier = modifier
            .alpha(activeAlpha)
            .pointerInput(Unit) {
                val maxRadius = size.width * 0.30f
                detectDragGestures(
                    onDragStart = { isTouching = true },
                    onDragEnd = {
                        isTouching = false
                        dragTarget = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        isTouching = false
                        dragTarget = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val candidate = dragTarget + dragAmount
                        val dist = hypot(candidate.x, candidate.y)
                        val clamped = if (dist > maxRadius && dist > 0.01f) {
                            Offset(candidate.x / dist * maxRadius, candidate.y / dist * maxRadius)
                        } else candidate
                        dragTarget = clamped
                        onMove(clamped.x / maxRadius, clamped.y / maxRadius)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ui_hud_joystick_base),
            contentDescription = "پایه جوی‌استیک",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Image(
            painter = painterResource(id = R.drawable.ui_hud_joystick_knob),
            contentDescription = "دسته جوی‌استیک",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(maxWidth * 0.44f)
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) },
        )
    }
}
