package com.example.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.GameRepository
import com.example.data.PlayerProfileDoc
import com.example.game.ShopSubTab
import com.example.scene3d.AtmosphereLightingState
import com.example.scene3d.ForestSceneView
import com.example.scene3d.RealTimeDayNightCycle
import com.example.scene3d.ScenePerfStats
import com.example.ui.components.HudActionCluster
import com.example.ui.components.HudAttackMode
import com.example.ui.components.HudAutoToggleButton
import com.example.ui.components.HudBareIconButton
import com.example.ui.components.HudPixelJoystick
import com.example.ui.components.HudPlayerStatusCluster
import com.example.ui.components.HudRadarMinimap
import com.example.ui.components.HudTargetHealthBar
import com.example.ui.components.HudVipBadge
import com.example.ui.components.toPersianDigits
import com.example.ui.theme.CyanEnergy
import com.example.ui.theme.HudIvory
import com.example.ui.theme.VazirmatnFontFamily
import com.example.viewmodel.GameUiSettings
import com.example.viewmodel.GameViewModel

private fun isRobolectricRuntime(): Boolean =
    Build.FINGERPRINT.equals("robolectric", ignoreCase = true) ||
        Build.HARDWARE.equals("robolectric", ignoreCase = true)

/**
 * Approved minimal #F1EDE8 Main Gameplay HUD rendered over the Forest
 * Filament 3D stage (undulating PBR terrain + 47-deg camera + real-time 24h day/night lighting).
 */
@Composable
fun GameHudScreen(
    profile: PlayerProfileDoc,
    settings: GameUiSettings,
    viewModel: GameViewModel,
    enable3DScene: Boolean = !isRobolectricRuntime(),
) {
    val hud by viewModel.hudState.collectAsStateWithLifecycle()
    val worldSnapshot by viewModel.worldSnapshot.collectAsStateWithLifecycle()
    val weaponSlots by viewModel.weaponSlots.collectAsStateWithLifecycle()

    var activeSubPage by remember { mutableStateOf(GameFullScreenPage.NONE) }
    var activeHubTab by remember { mutableStateOf(CharacterHubTab.BACKPACK) }
    var activeShopSubTab by remember { mutableStateOf(ShopSubTab.FEATURED_VIP) }
    var autoEnabled by remember { mutableStateOf(false) }
    var designGridActive by remember { mutableStateOf(false) }
    var perfStats by remember { mutableStateOf(ScenePerfStats()) }
    var atmosphereState by remember { mutableStateOf<AtmosphereLightingState?>(null) }

    val activeSlot = weaponSlots.firstOrNull { it.index == hud.selectedWeaponSlot && it.unlocked }
        ?: weaponSlots.firstOrNull()
    val attackMode = when (activeSlot?.weaponId) {
        "CLUB" -> HudAttackMode.WEAPON
        "TOOL" -> when (activeSlot.itemId) {
            "stone_axe" -> HudAttackMode.AXE
            "stone_pickaxe" -> HudAttackMode.PICKAXE
            "stone_shovel" -> HudAttackMode.SHOVEL
            else -> HudAttackMode.WEAPON
        }
        else -> HudAttackMode.FIST
    }
    val durabilityFraction = if (activeSlot != null && activeSlot.maxDurability > 0L && activeSlot.durability >= 0L) {
        (activeSlot.durability.toFloat() / activeSlot.maxDurability.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }

    val displayHp = profile.hp.toInt().coerceAtLeast(0)
    val displayMaxHp = profile.maxHp.toInt().coerceAtLeast(100)
    val displayLevel = profile.level.toInt().coerceAtLeast(1)
    val xpNeeded = GameRepository.xpNeededForLevel(profile.level).toFloat().coerceAtLeast(1f)
    val displayXpProgress = (profile.xp.toFloat() / xpNeeded).coerceIn(0f, 1f)

    val showHandAction = worldSnapshot.nearbyPickup != null ||
        worldSnapshot.nearbyLandmark != null ||
        worldSnapshot.nearbyCarcass != null

    BackHandler {
        when {
            activeSubPage != GameFullScreenPage.NONE -> activeSubPage = GameFullScreenPage.NONE
            designGridActive -> designGridActive = false
            else -> viewModel.returnToMainMenu()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (enable3DScene) {
            ForestSceneView(
                joystickX = hud.joystickX,
                joystickY = hud.joystickY,
                pauseRendering = activeSubPage != GameFullScreenPage.NONE,
                ambientParticles = settings.ambientParticles,
                timeOfDayOverrideHours = settings.timeOfDayOverrideHours,
                onHudSnapshot = { viewModel.updateWorldSnapshot(it) },
                onPerfStats = { perfStats = it },
                onDayNightState = { atmosphereState = it },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_forest_menu_backdrop),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Subtle top and bottom edge contrast gradients matching the approved HUD spec
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x6E0A0E11), Color.Transparent),
                    )
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0x7D0A0E11)),
                    )
                ),
        )

        // Optional isometric grid preview when the Design button (#10) is toggled on
        AnimatedVisibility(
            visible = designGridActive,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            IsometricGridPreviewOverlay()
        }

        // Physical LTR HUD container so Left/Right anchor placements strictly match the approved PDF
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .alpha(settings.hudOpacity)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                val scale = (maxHeight / 380.dp).coerceIn(0.84f, 1.32f)

                // 1, 2, 3: Top-Left Player HP + Thin XP Bar + Stacked Level
                HudPlayerStatusCluster(
                    hp = displayHp,
                    maxHp = displayMaxHp,
                    xpProgress = displayXpProgress,
                    level = displayLevel,
                    scale = scale,
                    modifier = Modifier.align(Alignment.TopStart),
                )

                // 4: Top-Center Dynamic Target HP Bar (only shown when a real target is focused)
                worldSnapshot.focusedResource?.let { focused ->
                    val frac = if (focused.maxHp > 0) {
                        (focused.hp.toFloat() / focused.maxHp.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    HudTargetHealthBar(
                        targetNameFa = focused.titleFa,
                        targetHpFraction = frac,
                        targetLevel = focused.level,
                        scale = scale,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                }

                // Subtle Debug FPS & Real-Time Day/Night pill (only when no target bar/feedback overlaps)
                if (BuildConfig.DEBUG && enable3DScene && worldSnapshot.focusedResource == null && hud.feedbackMessage == null) {
                    val atmo = atmosphereState
                    val clockLabel = if (atmo != null) {
                        val clock = RealTimeDayNightCycle.formatPersianClock(atmo.hourOfDay)
                        "${toPersianDigits(perfStats.fps)} FPS · ${atmo.phase.labelFa} $clock"
                    } else {
                        "${toPersianDigits(perfStats.fps)} FPS"
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 2.dp * scale)
                                .background(Color(0x990B1015), RoundedCornerShape(999.dp))
                                .border(0.6.dp, CyanEnergy.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                                .testTag("hud_scene_telemetry_pill"),
                        ) {
                            Text(
                                text = clockLabel,
                                style = TextStyle(
                                    fontFamily = VazirmatnFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 9.5.sp,
                                ),
                                color = HudIvory.copy(alpha = 0.82f),
                            )
                        }
                    }
                }

                // 5, 6, 7: Top-Right VIP (gold) + Large Radar Minimap + Bare Settings Gear
                Row(
                    modifier = Modifier.align(Alignment.TopEnd),
                    verticalAlignment = Alignment.Top,
                ) {
                    HudVipBadge(
                        scale = scale,
                        onClick = {
                            activeHubTab = CharacterHubTab.SHOP
                            activeShopSubTab = ShopSubTab.FEATURED_VIP
                            activeSubPage = GameFullScreenPage.CHARACTER_BACKPACK_HUB
                        },
                        modifier = Modifier.padding(top = 1.dp * scale),
                    )
                    Spacer(modifier = Modifier.width(14.dp * scale))
                    HudRadarMinimap(
                        scale = scale,
                        onClick = { viewModel.postHudFeedback("نقشه کامل راداری در مراحل بعدی فعال می‌شود") },
                    )
                    Spacer(modifier = Modifier.width(6.dp * scale))
                    HudBareIconButton(
                        iconRes = R.drawable.ic_hud_settings,
                        contentDescription = stringResource(R.string.hud_cd_settings),
                        iconSize = 21.dp * scale,
                        testTagName = "hud_settings_button",
                        onClick = { activeSubPage = GameFullScreenPage.SETTINGS },
                    )
                }

                // 8 & 9: Middle-Left Explorer Notebook above bare Missions Scroll
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(top = 6.dp * scale),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp * scale),
                ) {
                    HudBareIconButton(
                        iconRes = R.drawable.ic_hud_book,
                        contentDescription = stringResource(R.string.hud_cd_notebook),
                        iconSize = 26.dp * scale,
                        testTagName = "hud_notebook_button",
                        onClick = { activeSubPage = GameFullScreenPage.EXPLORER_NOTEBOOK },
                    )
                    HudBareIconButton(
                        iconRes = R.drawable.ic_hud_scroll,
                        contentDescription = stringResource(R.string.hud_cd_missions),
                        iconSize = 26.dp * scale,
                        testTagName = "hud_missions_button",
                        onClick = {
                            activeHubTab = CharacterHubTab.MISSIONS
                            activeSubPage = GameFullScreenPage.CHARACTER_BACKPACK_HUB
                        },
                    )
                }

                // 10 & 11: Middle-Right Design Grid above Build Workshop
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(top = 12.dp * scale),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp * scale),
                ) {
                    HudBareIconButton(
                        iconRes = R.drawable.ic_hud_design,
                        contentDescription = stringResource(R.string.hud_cd_design),
                        iconSize = 28.dp * scale,
                        testTagName = "hud_design_button",
                        activeHighlight = designGridActive,
                        onClick = {
                            designGridActive = !designGridActive
                            viewModel.postHudFeedback(
                                if (designGridActive) "حالت گرید دیزاین فعال شد" else "حالت گرید دیزاین بسته شد"
                            )
                        },
                    )
                    HudBareIconButton(
                        iconRes = R.drawable.ic_hud_workshop,
                        contentDescription = stringResource(R.string.hud_cd_workshop),
                        iconSize = 28.dp * scale,
                        testTagName = "hud_workshop_button",
                        onClick = {
                            activeHubTab = CharacterHubTab.WORKSHOP
                            activeSubPage = GameFullScreenPage.CHARACTER_BACKPACK_HUB
                        },
                    )
                }

                // 12 & 13: Bottom-Left Tentative Auto Toggle + Pixel Virtual Joystick
                Row(
                    modifier = Modifier.align(Alignment.BottomStart),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    HudAutoToggleButton(
                        enabled = autoEnabled,
                        scale = scale,
                        onClick = {
                            autoEnabled = !autoEnabled
                            viewModel.postHudFeedback(
                                if (autoEnabled) "حالت خودکار روشن شد" else "حالت خودکار خاموش شد"
                            )
                        },
                    )
                    Spacer(modifier = Modifier.width(6.dp * scale))
                    HudPixelJoystick(
                        scale = scale,
                        onVectorChange = { dx, dy -> viewModel.setJoystickVector(dx, dy) },
                    )
                }

                // 14, 15, 16: Bottom-Center Bare Icons (Shop, Craft, Backpack) + Bottom-Right Action Cluster
                Row(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Row(
                        modifier = Modifier.padding(bottom = 8.dp * scale),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp * scale),
                    ) {
                        HudBareIconButton(
                            iconRes = R.drawable.ic_hud_shop,
                            contentDescription = stringResource(R.string.hud_cd_shop),
                            iconSize = 28.dp * scale,
                            testTagName = "hud_shop_button",
                            onClick = {
                                activeHubTab = CharacterHubTab.SHOP
                                activeShopSubTab = ShopSubTab.FEATURED_VIP
                                activeSubPage = GameFullScreenPage.CHARACTER_BACKPACK_HUB
                            },
                        )
                        HudBareIconButton(
                            iconRes = R.drawable.ic_hud_craft,
                            contentDescription = stringResource(R.string.hud_cd_craft),
                            iconSize = 28.dp * scale,
                            testTagName = "hud_craft_button",
                            onClick = {
                                activeHubTab = CharacterHubTab.CRAFT
                                activeSubPage = GameFullScreenPage.CHARACTER_BACKPACK_HUB
                            },
                        )
                        HudBareIconButton(
                            iconRes = R.drawable.ic_hud_backpack,
                            contentDescription = stringResource(R.string.hud_cd_backpack),
                            iconSize = 29.dp * scale,
                            testTagName = "hud_backpack_button",
                            onClick = {
                                activeHubTab = CharacterHubTab.BACKPACK
                                activeSubPage = GameFullScreenPage.CHARACTER_BACKPACK_HUB
                            },
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp * scale))

                    HudActionCluster(
                        attackMode = attackMode,
                        durabilityFraction = durabilityFraction,
                        showHandButton = showHandAction,
                        scale = scale,
                        onAttackTap = {
                            viewModel.triggerAttack(isHeavy = false)
                        },
                        onSwitchWeaponTap = {
                            val unlockedSlots = weaponSlots.filter { it.unlocked }
                            if (unlockedSlots.size > 1) {
                                val currentIdx = unlockedSlots.indexOfFirst { it.index == hud.selectedWeaponSlot }
                                val nextSlot = unlockedSlots[(currentIdx + 1) % unlockedSlots.size]
                                viewModel.selectWeaponSlot(nextSlot)
                                viewModel.postHudFeedback("حالت اکشن: ${nextSlot.titleFa}")
                            } else {
                                viewModel.postHudFeedback("فقط مشت در دسترس است")
                            }
                        },
                        onHandTap = {
                            if (worldSnapshot.nearbyLandmark != null) {
                                viewModel.interactWithNearbyLandmark()
                            } else {
                                viewModel.triggerPickup()
                            }
                        },
                    )
                }

                // Subtle non-blocking feedback pill below the top-center bar
                AnimatedVisibility(
                    visible = hud.feedbackMessage != null,
                    enter = fadeIn() + scaleIn(initialScale = 0.95f),
                    exit = fadeOut() + scaleOut(targetScale = 0.95f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 24.dp * scale),
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Box(
                            modifier = Modifier
                                .background(Color(0xCC10151A), RoundedCornerShape(999.dp))
                                .border(0.8.dp, HudIvory.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 14.dp, vertical = 5.dp)
                                .testTag("hud_feedback_pill"),
                        ) {
                            Text(
                                text = hud.feedbackMessage ?: "",
                                style = TextStyle(
                                    fontFamily = VazirmatnFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.5.sp,
                                ),
                                color = HudIvory,
                            )
                        }
                    }
                }
            }
        }

        // Full-screen pages wired to Explorer Notebook (#8), Settings (#7), and Backpack Hub (no floating modals)
        AnimatedVisibility(
            visible = activeSubPage != GameFullScreenPage.NONE,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            when (activeSubPage) {
                GameFullScreenPage.EXPLORER_NOTEBOOK -> FullScreenExplorerNotebookPage(
                    profile = profile,
                    onClose = { activeSubPage = GameFullScreenPage.NONE },
                    onReplayPrologue = {
                        activeSubPage = GameFullScreenPage.NONE
                        viewModel.replayPrologue()
                    },
                )
                GameFullScreenPage.SETTINGS -> FullScreenSettingsPage(
                    profile = profile,
                    settings = settings,
                    onUpdateSettings = { viewModel.updateUiSettings(it) },
                    onReplayPrologue = {
                        activeSubPage = GameFullScreenPage.NONE
                        viewModel.replayPrologue()
                    },
                    onReturnToMainMenu = {
                        activeSubPage = GameFullScreenPage.NONE
                        viewModel.returnToMainMenu()
                    },
                    onClose = { activeSubPage = GameFullScreenPage.NONE },
                )
                GameFullScreenPage.CHARACTER_BACKPACK_HUB -> CharacterBackpackHubScreen(
                    profile = profile,
                    initialTab = activeHubTab,
                    viewModel = viewModel,
                    onClose = { activeSubPage = GameFullScreenPage.NONE },
                    initialShopSubTab = activeShopSubTab,
                )
                GameFullScreenPage.MODEL_REVIEW,
                GameFullScreenPage.NONE -> Unit
            }
        }
    }
}

@Composable
private fun IsometricGridPreviewOverlay() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cols = 10
        val rows = 6
        val tileW = size.width * 0.085f
        val tileH = tileW * 0.5f
        val originX = size.width * 0.5f
        val originY = size.height * 0.48f

        fun isoPoint(gx: Int, gy: Int): Offset {
            val x = originX + (gx - gy) * (tileW / 2f)
            val y = originY + (gx + gy) * (tileH / 2f)
            return Offset(x, y)
        }

        for (gx in -cols / 2..cols / 2) {
            drawLine(
                color = HudIvory.copy(alpha = 0.22f),
                start = isoPoint(gx, -rows / 2),
                end = isoPoint(gx, rows / 2),
                strokeWidth = 1.dp.toPx(),
            )
        }
        for (gy in -rows / 2..rows / 2) {
            drawLine(
                color = HudIvory.copy(alpha = 0.22f),
                start = isoPoint(-cols / 2, gy),
                end = isoPoint(cols / 2, gy),
                strokeWidth = 1.dp.toPx(),
            )
        }
    }
}
