package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.GameRepository
import com.example.data.InventoryEntryDoc
import com.example.data.PlayerProfileDoc
import com.example.game.GameItemCatalog
import com.example.ui.components.ChamferedHudSurface
import com.example.ui.components.HudOutlinedText
import com.example.ui.theme.HudIvory
import com.example.ui.theme.LocalGameHapticsEnabled
import com.example.ui.theme.VazirmatnFontFamily
import com.example.viewmodel.GameViewModel

enum class CharacterHubTab(
    val titleFa: String,
    @DrawableRes val iconRes: Int,
    val testTagName: String,
) {
    BACKPACK("کوله‌پشتی", R.drawable.ic_hud_backpack, "hub_tab_backpack"),
    CRAFT("ساخت وسایل", R.drawable.ic_hud_craft, "hub_tab_craft"),
    WORKSHOP("ساخت کارگاه", R.drawable.ic_hud_workshop, "hub_tab_workshop"),
    MISSIONS("مأموریت‌ها", R.drawable.ic_hud_scroll, "hub_tab_missions"),
    SHOP("فروشگاه", R.drawable.ic_hud_shop, "hub_tab_shop"),
}

@Composable
fun CharacterBackpackHubScreen(
    profile: PlayerProfileDoc,
    initialTab: CharacterHubTab,
    viewModel: GameViewModel,
    onClose: () -> Unit,
) {
    val inventory by viewModel.inventory.collectAsStateWithLifecycle()
    val hud by viewModel.hudState.collectAsStateWithLifecycle()

    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var selectedSlotIndex by remember { mutableStateOf<Int?>(null) }
    var showNameEditor by remember { mutableStateOf(false) }

    val slottedSet = remember(profile.slottedToolIds, profile.slottedWeaponSlots) {
        (profile.slottedToolIds + profile.slottedWeaponSlots.filter { it.isNotBlank() }).toSet()
    }

    val inventoryById = remember(inventory) {
        val map = LinkedHashMap<String, InventoryEntryDoc>()
        inventory.forEach { entry ->
            if (entry.quantity > 0L && !map.containsKey(entry.itemId)) {
                map[entry.itemId] = entry
            }
        }
        map
    }

    val inventoryCounts = remember(inventory) {
        val map = LinkedHashMap<String, Long>()
        inventory.forEach { entry ->
            if (entry.quantity > 0L) {
                map[entry.itemId] = (map[entry.itemId] ?: 0L) + entry.quantity
            }
        }
        map
    }

    val backpackSlots = remember(inventory, slottedSet, profile.backpackCapacity) {
        val cap = profile.backpackCapacity.coerceIn(
            GameRepository.BASE_BACKPACK_CAPACITY,
            GameRepository.MAX_BACKPACK_CAPACITY,
        )
        val map = LinkedHashMap<Int, InventoryEntryDoc>()
        inventory.forEach { entry ->
            if (entry.quantity > 0L && !slottedSet.contains(entry.itemId) && entry.slotIndex in 0 until cap) {
                map[entry.slotIndex] = entry
            }
        }
        map
    }

    BackHandler {
        if (showNameEditor) {
            showNameEditor = false
        } else {
            onClose()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("character_backpack_fullscreen_hub"),
    ) {
        // Fixed static scenic backdrop image (always remains fixed beneath the full-screen window)
        Image(
            painter = painterResource(id = R.drawable.img_forest_menu_backdrop),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Full-screen deep obsidian-slate glass overlay matching PDF moody forest silhouettes
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xDC080B0F), Color(0xE806080B)),
                    )
                ),
        )

        // Physical LTR frame matching exact PDF left-to-right arrangement
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
            ) {
                val scale = minOf(maxWidth / 760.dp, maxHeight / 365.dp).coerceIn(0.78f, 1.38f)
                var activeTabCenterRootY by remember { mutableFloatStateOf(-1f) }
                var railDividerTopRootY by remember { mutableFloatStateOf(0f) }

                Row(modifier = Modifier.fillMaxSize()) {
                    // Left Vertical Tab Rail (Close X + 5 vertical tabs)
                    LeftVerticalTabRail(
                        activeTab = activeTab,
                        scale = scale,
                        onActiveTabCenterRootY = { activeTabCenterRootY = it },
                        onClose = onClose,
                        onSelectTab = { activeTab = it },
                    )

                    // Vertical Divider between Rail & Content with Diamond aligned on active tab
                    val localDiamondY = if (activeTabCenterRootY >= 0f) {
                        (activeTabCenterRootY - railDividerTopRootY).coerceAtLeast(0f)
                    } else null
                    VerticalDiamondDivider(
                        diamondRadius = 2.3.dp * scale,
                        diamondCenterYOverridePx = localDiamondY,
                        onRootTopY = { railDividerTopRootY = it },
                    )

                    // Main Content Area
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        when (activeTab) {
                            CharacterHubTab.BACKPACK -> {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    // Left Panel: Character Window
                                    CharacterWindowPanel(
                                        profile = profile,
                                        inventoryById = inventoryById,
                                        scale = scale,
                                        onEditNameClick = { showNameEditor = true },
                                        onToolSlotClick = { _, itemId ->
                                            if (itemId != null) {
                                                viewModel.unslotEquipmentItem(itemId)
                                                viewModel.postHudFeedback("${GameItemCatalog.titleOf(itemId)} به کوله‌پشتی بازگشت")
                                            }
                                        },
                                        onWeaponSlotClick = { _, itemId ->
                                            if (itemId != null) {
                                                viewModel.unslotEquipmentItem(itemId)
                                                viewModel.postHudFeedback("${GameItemCatalog.titleOf(itemId)} به کوله‌پشتی بازگشت")
                                            }
                                        },
                                        modifier = Modifier.weight(0.505f),
                                    )

                                    VerticalDiamondDivider(diamondRadius = 2.6.dp * scale)

                                    // Right Panel: Backpack Window
                                    BackpackWindowPanel(
                                        profile = profile,
                                        backpackSlots = backpackSlots,
                                        selectedSlotIndex = selectedSlotIndex,
                                        scale = scale,
                                        onSortClick = {
                                            selectedSlotIndex = null
                                            viewModel.sortBackpackInventory()
                                        },
                                        onAddCoinsClick = {
                                            activeTab = CharacterHubTab.SHOP
                                        },
                                        onSlotClick = { slotIdx, _, unlocked ->
                                            if (!unlocked) {
                                                viewModel.postHudFeedback("این خانه قفل است — با «افزایش فضا» باز می‌شود")
                                            } else {
                                                selectedSlotIndex = if (selectedSlotIndex == slotIdx) null else slotIdx
                                            }
                                        },
                                        onUseClick = {
                                            val entry = selectedSlotIndex?.let { backpackSlots[it] }
                                            if (entry == null) {
                                                viewModel.postHudFeedback("ابتدا یک آیتم از کوله‌پشتی انتخاب کنید")
                                            } else {
                                                val key = entry.id.ifBlank { entry.itemId }
                                                selectedSlotIndex = null
                                                viewModel.useBackpackEntry(key)
                                            }
                                        },
                                        onSplitClick = {
                                            val entry = selectedSlotIndex?.let { backpackSlots[it] }
                                            if (entry == null) {
                                                viewModel.postHudFeedback("ابتدا یک آیتم قابل تقسیم انتخاب کنید")
                                            } else {
                                                val key = entry.id.ifBlank { entry.itemId }
                                                viewModel.splitBackpackSlot(key)
                                            }
                                        },
                                        onDeleteClick = {
                                            val entry = selectedSlotIndex?.let { backpackSlots[it] }
                                            if (entry == null) {
                                                viewModel.postHudFeedback("ابتدا یک آیتم برای حذف انتخاب کنید")
                                            } else {
                                                val key = entry.id.ifBlank { entry.itemId }
                                                selectedSlotIndex = null
                                                viewModel.deleteBackpackEntry(key)
                                            }
                                        },
                                        onExpandClick = { viewModel.expandBackpackCapacity() },
                                        modifier = Modifier.weight(0.495f),
                                    )
                                }
                            }

                            CharacterHubTab.CRAFT -> {
                                CraftBlueprintsPanel(
                                    profile = profile,
                                    inventoryCounts = inventoryCounts,
                                    scale = scale,
                                    onAddCoinsClick = {
                                        activeTab = CharacterHubTab.SHOP
                                    },
                                    onCraftClick = { recipe ->
                                        viewModel.craftRecipe(recipe)
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            CharacterHubTab.WORKSHOP -> {
                                WorkbenchesListPanel(
                                    profile = profile,
                                    scale = scale,
                                    onBuildWorkbenchClick = { /* 3D scene placement will be wired after scene setup */ },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            CharacterHubTab.MISSIONS -> {
                                MissionsPanel(
                                    profile = profile,
                                    inventory = inventory,
                                    scale = scale,
                                    onToggleTrack = { missionId, track ->
                                        viewModel.setTrackedMission(if (track) missionId else "")
                                    },
                                    onClaimReward = { mission ->
                                        viewModel.claimMissionReward(mission)
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            CharacterHubTab.SHOP -> {
                                HubTabStagePlaceholder(
                                    tab = activeTab,
                                    scale = scale,
                                    onSwitchToBackpack = { activeTab = CharacterHubTab.BACKPACK },
                                )
                            }
                        }
                    }
                }

                // Inline non-blocking feedback pill positioned below the top header row
                AnimatedVisibility(
                    visible = hud.feedbackMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 34.dp * scale),
                ) {
                    ChamferedHudSurface(
                        chamfer = 6.dp,
                        fillColor = Color(0xE810151B),
                        recessedGutterColor = null,
                        outerBorderColor = HudIvory.copy(alpha = 0.42f),
                        outerBorderWidth = 1.dp,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .testTag("hub_feedback_pill"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            HudOutlinedText(
                                text = hud.feedbackMessage ?: "",
                                style = TextStyle(
                                    fontFamily = VazirmatnFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 10.5.sp,
                                ),
                                color = HudIvory,
                                outlineWidthDp = 0.7.dp,
                                layoutDirection = LayoutDirection.Rtl,
                            )
                        }
                    }
                }
            }
        }

        // Player Rename Overlay (triggered by Pencil / Name tap)
        if (showNameEditor) {
            PlayerRenameOverlay(
                currentName = profile.displayName.ifBlank { "پیکسل" },
                onDismiss = { showNameEditor = false },
                onConfirm = { nextName ->
                    showNameEditor = false
                    viewModel.renamePlayer(nextName)
                },
            )
        }
    }
}

@Composable
private fun LeftVerticalTabRail(
    activeTab: CharacterHubTab,
    scale: Float,
    onActiveTabCenterRootY: (Float) -> Unit,
    onClose: () -> Unit,
    onSelectTab: (CharacterHubTab) -> Unit,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val closeInteraction = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .width(47.dp * scale)
            .fillMaxHeight()
            .background(Color(0xA606080B))
            .padding(top = 8.dp * scale, bottom = 14.dp * scale)
            .testTag("character_backpack_tab_rail"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top-Left Bare Close X (NO circular background, sculpted ivory native shading)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp * scale)
                .clickable(
                    interactionSource = closeInteraction,
                    indication = ripple(bounded = false, radius = 20.dp),
                ) {
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClose()
                }
                .testTag("close_character_backpack_button"),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_cb_close),
                contentDescription = stringResource(R.string.cb_cd_close),
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(16.5.dp * scale),
            )
        }

        Spacer(modifier = Modifier.height(10.dp * scale))

        // 5 Vertical Tabs cleanly distributed
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CharacterHubTab.entries.forEach { tab ->
                val selected = tab == activeTab
                val tabInteraction = remember(tab) { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .onGloballyPositioned { coords ->
                            if (selected) {
                                onActiveTabCenterRootY(coords.positionInRoot().y + coords.size.height / 2f)
                            }
                        }
                        .clickable(
                            interactionSource = tabInteraction,
                            indication = ripple(bounded = false, radius = 20.dp),
                        ) {
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTab(tab)
                        }
                        .testTag(tab.testTagName),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier.size(36.dp * scale),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ui_cb_slot_selected),
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Image(
                                painter = painterResource(id = tab.iconRes),
                                contentDescription = tab.titleFa,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(19.5.dp * scale),
                            )
                        }
                    } else {
                        Image(
                            painter = painterResource(id = tab.iconRes),
                            contentDescription = tab.titleFa,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(19.dp * scale)
                                .alpha(0.56f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun VerticalDiamondDivider(
    diamondRadius: Dp,
    diamondCenterYOverridePx: Float? = null,
    onRootTopY: ((Float) -> Unit)? = null,
) {
    Canvas(
        modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .padding(vertical = 10.dp)
            .onGloballyPositioned { coords ->
                onRootTopY?.invoke(coords.positionInRoot().y)
            },
    ) {
        val x = size.width / 2f
        val cy = (diamondCenterYOverridePx ?: (size.height / 2f)).coerceIn(8f, size.height - 8f)
        drawLine(
            color = HudIvory.copy(alpha = 0.16f),
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = 0.75.dp.toPx(),
        )
        val r = diamondRadius.toPx()
        val diamond = Path().apply {
            moveTo(x, cy - r)
            lineTo(x + r, cy)
            lineTo(x, cy + r)
            lineTo(x - r, cy)
            close()
        }
        drawPath(diamond, color = HudIvory.copy(alpha = 0.80f))
    }
}

@Composable
private fun HubTabStagePlaceholder(
    tab: CharacterHubTab,
    scale: Float,
    onSwitchToBackpack: () -> Unit,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp * scale)
                .testTag("hub_tab_placeholder_${tab.name.lowercase()}"),
            contentAlignment = Alignment.Center,
        ) {
            ChamferedHudSurface(
                chamfer = 10.dp * scale,
                fillColor = Color(0xBD11171D),
                recessedGutterColor = null,
                outerBorderColor = HudIvory.copy(alpha = 0.34f),
                outerBorderWidth = 1.1.dp,
                innerPlateBorderColor = HudIvory.copy(alpha = 0.12f),
                modifier = Modifier
                    .widthIn(max = 400.dp)
                    .padding(14.dp),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp * scale, vertical = 20.dp * scale),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp * scale),
                ) {
                    Image(
                        painter = painterResource(id = tab.iconRes),
                        contentDescription = tab.titleFa,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(32.dp * scale),
                    )
                    HudOutlinedText(
                        text = tab.titleFa,
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (15f * scale).sp,
                        ),
                        color = HudIvory,
                        outlineWidthDp = 0.8.dp * scale,
                        layoutDirection = LayoutDirection.Rtl,
                    )
                    Text(
                        text = "طراحی و پیاده‌سازی جزئیات «${tab.titleFa}» در مرحله بعدی انجام می‌شود.",
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = (11.5f * scale).sp,
                        ),
                        color = HudIvory.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(4.dp * scale))
                    ChamferedHudSurface(
                        chamfer = 7.dp,
                        fillColor = Color(0xE1272F38),
                        recessedGutterColor = null,
                        outerBorderColor = HudIvory.copy(alpha = 0.75f),
                        outerBorderWidth = 1.2.dp,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 140.dp, minHeight = 48.dp)
                            .clickable {
                                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSwitchToBackpack()
                            },
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            HudOutlinedText(
                                text = "بازگشت به کوله‌پشتی",
                                style = TextStyle(
                                    fontFamily = VazirmatnFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                ),
                                color = HudIvory,
                                outlineWidthDp = 0.75.dp,
                                layoutDirection = LayoutDirection.Rtl,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerRenameOverlay(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var draftName by remember(currentName) { mutableStateOf(currentName) }
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x9906090D))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .testTag("player_rename_overlay"),
            contentAlignment = Alignment.Center,
        ) {
            ChamferedHudSurface(
                chamfer = 10.dp,
                fillColor = Color(0xF2121820),
                recessedGutterColor = null,
                outerBorderColor = HudIvory.copy(alpha = 0.65f),
                outerBorderWidth = 1.3.dp,
                innerPlateBorderColor = HudIvory.copy(alpha = 0.16f),
                modifier = Modifier
                    .widthIn(min = 280.dp, max = 350.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HudOutlinedText(
                        text = "ویرایش نام بازیکن",
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        ),
                        color = HudIvory,
                        outlineWidthDp = 0.8.dp,
                        layoutDirection = LayoutDirection.Rtl,
                    )

                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { if (it.length <= 24) draftName = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = HudIvory,
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = HudIvory.copy(alpha = 0.85f),
                            unfocusedBorderColor = HudIvory.copy(alpha = 0.35f),
                            focusedContainerColor = Color(0xFF0C1015),
                            unfocusedContainerColor = Color(0xFF0C1015),
                            cursorColor = HudIvory,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_name_input"),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ChamferedHudSurface(
                            chamfer = 8.dp,
                            fillColor = Color(0xE6272F38),
                            recessedGutterColor = null,
                            outerBorderColor = HudIvory.copy(alpha = 0.85f),
                            outerBorderWidth = 1.4.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable {
                                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onConfirm(draftName)
                                }
                                .testTag("confirm_player_name_button"),
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "تایید",
                                    style = TextStyle(
                                        fontFamily = VazirmatnFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                    ),
                                    color = HudIvory,
                                )
                            }
                        }

                        ChamferedHudSurface(
                            chamfer = 8.dp,
                            fillColor = Color(0xD8161C23),
                            recessedGutterColor = null,
                            outerBorderColor = HudIvory.copy(alpha = 0.36f),
                            outerBorderWidth = 1.1.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable {
                                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDismiss()
                                }
                                .testTag("cancel_player_name_button"),
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "انصراف",
                                    style = TextStyle(
                                        fontFamily = VazirmatnFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                    ),
                                    color = HudIvory.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
