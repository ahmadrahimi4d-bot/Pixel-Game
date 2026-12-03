package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameRepository
import com.example.data.InventoryEntryDoc
import com.example.data.PlayerProfileDoc
import com.example.game.GameItemCatalog
import com.example.game.ItemCategory
import com.example.ui.components.GameDarkBronzeSlotTile
import com.example.ui.components.GamePaintedInsetPlate
import com.example.ui.components.GamePaintedTabPlate
import com.example.ui.components.GamePaintedTrackBar
import com.example.ui.components.GameSurvivalHubWindowFrame
import com.example.ui.components.GameTexturedButton
import com.example.ui.components.ItemArtIcon
import com.example.ui.components.PixelModelPreview3D
import com.example.ui.components.TexturedButtonStyle
import com.example.ui.theme.CopperBright
import com.example.ui.theme.CyanEnergy
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.ObsidianForest
import com.example.ui.theme.OilGold
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.CarcassLootSession
import kotlin.math.roundToInt

private enum class InventoryFilter(val titleFa: String) {
    ALL("همه"),
    GEAR("ابزار/سلاح"),
    RESOURCES("منابع"),
}

private enum class DragSource {
    BACKPACK,
    CHAR_TOOL,
    CHAR_WEAPON,
    LOOT,
}

private data class ActiveItemDrag(
    val itemId: String,
    val source: DragSource,
    val pointerRootPos: Offset,
)

private data class ToolSlotSpec(
    val itemId: String,
    val titleFa: String,
    val emptyIcon: String,
)

private val CHARACTER_TOOL_SPECS = listOf(
    ToolSlotSpec("stone_axe", "تبر سنگی", "SLOT_AXE"),
    ToolSlotSpec("stone_pickaxe", "کلنگ سنگی", "SLOT_PICKAXE"),
    ToolSlotSpec("stone_shovel", "بیل سنگی", "SLOT_SHOVEL"),
    ToolSlotSpec("stone_sickle", "داس سنگی", "SLOT_SICKLE"),
)

private const val PAGE_SLOT_COUNT = 25

/**
 * Unified Full-Width Survival Hub (Westland Survival UI/UX):
 * - 2-Panel Mode (HUD Bag): Character Paper-Doll + Square 5x5 Backpack + Inspector & Capacity Sidebar
 * - 3-Panel Mode (Carcass w/ Sickle): Character + Backpack + Carcass Loot
 * Supports free persistent slotIndex drag-and-drop inside Backpack, bidirectional Character <-> Backpack drag,
 * one-way Loot -> Backpack drag, and direct Backpack Capacity upgrades (`25 -> 50`).
 */
@Composable
fun InventoryThreePanelModal(
    profile: PlayerProfileDoc,
    inventory: List<InventoryEntryDoc>,
    carcassSession: CarcassLootSession?,
    onSlotEquipment: (itemId: String, targetWeaponSlot: Int?) -> Unit,
    onUnslotEquipment: (itemId: String, targetBackpackSlot: Int?) -> Unit,
    onMoveBackpackItem: (itemId: String, targetSlotIndex: Int) -> Unit,
    onExpandCapacity: () -> Unit,
    onLootOneItem: (itemId: String, takeAllStack: Boolean, targetBackpackSlot: Int?) -> Unit,
    onLootAll: () -> Unit,
    onDeployTrap: () -> Unit,
    onDropOne: (String) -> Unit,
    onBlockedLootDrop: () -> Unit,
    onClose: () -> Unit,
) {
    val showLootPanel = carcassSession != null
    val invMap = remember(inventory) { inventory.associateBy { it.itemId } }
    val invQtyMap = remember(inventory) { inventory.associate { it.itemId to it.quantity } }

    val slottedToolsSet = remember(profile.slottedToolIds, invMap) {
        profile.slottedToolIds
            .filter { (invMap[it]?.quantity ?: 0L) > 0L }
            .toSet()
    }
    val slottedWeaponSlots = remember(profile.slottedWeaponSlots, invMap) {
        List(3) { idx ->
            val id = profile.slottedWeaponSlots.getOrNull(idx) ?: ""
            if (id.isNotBlank() && (invMap[id]?.quantity ?: 0L) > 0L) id else ""
        }
    }
    val allSlottedSet = remember(slottedToolsSet, slottedWeaponSlots) {
        (slottedToolsSet + slottedWeaponSlots.filter { it.isNotBlank() }).toSet()
    }

    val capacity = profile.backpackCapacity.coerceIn(
        GameRepository.BASE_BACKPACK_CAPACITY,
        GameRepository.MAX_BACKPACK_CAPACITY,
    )
    val totalPages = ((capacity - 1) / PAGE_SLOT_COUNT) + 1

    var activeFilter by remember { mutableStateOf(InventoryFilter.ALL) }
    var backpackPage by remember { mutableIntStateOf(0) }
    val safePage = backpackPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    val pageOffset = safePage * PAGE_SLOT_COUNT

    // Map unslotted items strictly by persistent user-chosen slotIndex (never auto-compact/re-sort!)
    val slotItemsMap = remember(inventory, allSlottedSet, activeFilter, capacity) {
        val unslotted = inventory.filter { it.quantity > 0L && !allSlottedSet.contains(it.itemId) }
        val resolved = LinkedHashMap<Int, InventoryEntryDoc>()
        val unplaced = mutableListOf<InventoryEntryDoc>()

        for (entry in unslotted) {
            val s = entry.slotIndex
            if (s in 0 until GameRepository.MAX_BACKPACK_CAPACITY && !resolved.containsKey(s)) {
                resolved[s] = entry
            } else {
                unplaced.add(entry)
            }
        }
        var nextFree = 0
        for (entry in unplaced) {
            while (resolved.containsKey(nextFree)) nextFree++
            resolved[nextFree] = entry
        }

        if (activeFilter == InventoryFilter.ALL) {
            resolved
        } else {
            resolved.filterValues { entry ->
                val def = GameItemCatalog.getItem(entry.itemId)
                when (activeFilter) {
                    InventoryFilter.GEAR -> def?.category == ItemCategory.TOOL || def?.category == ItemCategory.WEAPON
                    InventoryFilter.RESOURCES -> def?.category == ItemCategory.RESOURCE || def == null
                    InventoryFilter.ALL -> true
                }
            }
        }
    }

    val totalBackpackCount = remember(inventory, allSlottedSet) {
        inventory.count { it.quantity > 0L && !allSlottedSet.contains(it.itemId) }
    }

    var selectedBackpackId by remember { mutableStateOf<String?>(null) }

    val activeBackpackSelection = remember(inventory, allSlottedSet, selectedBackpackId) {
        val id = selectedBackpackId ?: return@remember null
        if (allSlottedSet.contains(id)) null
        else inventory.firstOrNull { it.itemId == id && it.quantity > 0L }
    }

    val lootEntries = remember(carcassSession) {
        carcassSession?.drops?.entries
            ?.filter { it.value > 0L }
            ?.map { it.key to it.value }
            ?: emptyList()
    }
    var selectedLootId by remember(carcassSession?.carcassId) {
        mutableStateOf(lootEntries.firstOrNull()?.first)
    }
    val activeLootItemId = remember(lootEntries, selectedLootId) {
        lootEntries.firstOrNull { it.first == selectedLootId }?.first ?: lootEntries.firstOrNull()?.first
    }

    var selectedUtilityHint by remember { mutableStateOf<String?>(null) }

    // Cross-panel Drag & Drop state (Root window coordinate space)
    var overlayRootOrigin by remember { mutableStateOf(Offset.Zero) }
    var activeDrag by remember { mutableStateOf<ActiveItemDrag?>(null) }
    val toolSlotBounds = remember { mutableStateMapOf<String, Rect>() }
    val weaponSlotBounds = remember { mutableStateMapOf<Int, Rect>() }
    val backpackCellBounds = remember { mutableStateMapOf<Int, Rect>() }
    var backpackDropBounds by remember { mutableStateOf<Rect?>(null) }
    var lootDropBounds by remember { mutableStateOf<Rect?>(null) }

    LaunchedEffect(safePage) {
        backpackCellBounds.clear()
    }

    val latestSlotEquipment by rememberUpdatedState(onSlotEquipment)
    val latestUnslotEquipment by rememberUpdatedState(onUnslotEquipment)
    val latestMoveBackpack by rememberUpdatedState(onMoveBackpackItem)
    val latestLootOne by rememberUpdatedState(onLootOneItem)
    val latestBlockedLoot by rememberUpdatedState(onBlockedLootDrop)

    fun findHoveredBackpackSlot(pt: Offset): Int? {
        val pageEnd = minOf(capacity, pageOffset + PAGE_SLOT_COUNT)
        return backpackCellBounds.entries
            .firstOrNull { (slot, rect) -> slot in pageOffset until pageEnd && rect.contains(pt) }
            ?.key
    }

    fun finishDrag(drag: ActiveItemDrag) {
        val pt = drag.pointerRootPos
        val def = GameItemCatalog.getItem(drag.itemId)
        val hoveredSlot = findHoveredBackpackSlot(pt)

        when (drag.source) {
            DragSource.BACKPACK -> {
                if (def?.isTool == true) {
                    val matchedTool = toolSlotBounds.entries.firstOrNull { (_, rect) -> rect.contains(pt) }?.key
                    if (matchedTool == drag.itemId) {
                        latestSlotEquipment(drag.itemId, null)
                        return
                    }
                }
                if (def?.isWeapon == true) {
                    val matchedWeaponSlot = weaponSlotBounds.entries.firstOrNull { (_, rect) -> rect.contains(pt) }?.key
                    if (matchedWeaponSlot != null) {
                        latestSlotEquipment(drag.itemId, matchedWeaponSlot)
                        return
                    }
                }
                if (showLootPanel && lootDropBounds?.contains(pt) == true) {
                    latestBlockedLoot()
                    return
                }
                if (hoveredSlot != null) {
                    latestMoveBackpack(drag.itemId, hoveredSlot)
                }
            }
            DragSource.CHAR_TOOL -> {
                if (hoveredSlot != null) {
                    latestUnslotEquipment(drag.itemId, hoveredSlot)
                } else if (backpackDropBounds?.contains(pt) == true) {
                    latestUnslotEquipment(drag.itemId, null)
                } else if (showLootPanel && lootDropBounds?.contains(pt) == true) {
                    latestBlockedLoot()
                }
            }
            DragSource.CHAR_WEAPON -> {
                val targetWeaponSlot = weaponSlotBounds.entries.firstOrNull { (_, rect) -> rect.contains(pt) }?.key
                if (targetWeaponSlot != null) {
                    latestSlotEquipment(drag.itemId, targetWeaponSlot)
                } else if (hoveredSlot != null) {
                    latestUnslotEquipment(drag.itemId, hoveredSlot)
                } else if (backpackDropBounds?.contains(pt) == true) {
                    latestUnslotEquipment(drag.itemId, null)
                } else if (showLootPanel && lootDropBounds?.contains(pt) == true) {
                    latestBlockedLoot()
                }
            }
            DragSource.LOOT -> {
                if (hoveredSlot != null) {
                    latestLootOne(drag.itemId, true, hoveredSlot)
                } else if (backpackDropBounds?.contains(pt) == true) {
                    latestLootOne(drag.itemId, true, null)
                }
            }
        }
    }

    val dragTargetItemId = activeDrag?.itemId
    val dragTargetDef = dragTargetItemId?.let { GameItemCatalog.getItem(it) }
    val dragPoint = activeDrag?.pointerRootPos
    val hoveredBackpackSlot = dragPoint?.let(::findHoveredBackpackSlot)
    val nextUpgradeSpec = remember(capacity) { GameRepository.nextBackpackUpgradeSpec(capacity) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    overlayRootOrigin = coords.boundsInRoot().topLeft
                }
                .testTag("inventory_three_panel_modal"),
            contentAlignment = Alignment.Center,
        ) {
            GameSurvivalHubWindowFrame(
                onClose = onClose,
                modifier = Modifier
                    .fillMaxWidth(0.97f)
                    .fillMaxHeight(0.95f),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // =========================================================================
                    // TOP SURVIVAL HUB HEADER BAR (Status Chips Left + Title & Level Right)
                    // =========================================================================
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .padding(end = 28.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Left: Live Survival Resource & Status Counters
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                HubStatusChip(
                                    iconId = "coin",
                                    label = "${profile.coins} سکه",
                                    accentColor = OilGold,
                                )
                                HubStatusChip(
                                    iconId = null,
                                    label = "جان ${profile.hp.toInt()}/${profile.maxHp.toInt()}",
                                    accentColor = HealthCrimson,
                                )
                                HubStatusChip(
                                    iconId = null,
                                    label = "انرژی ${profile.energy.toInt()}/${profile.maxEnergy.toInt()}",
                                    accentColor = CyanEnergy,
                                )
                            }
                        }

                        // Right: Level Badge + Window Title
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (showLootPanel && carcassSession != null) {
                                        "غارت لاشه • ${carcassSession.speciesTitleFa}"
                                    } else {
                                        "شخصیت و کوله‌پشتی"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        shadow = Shadow(ObsidianForest, Offset(0f, 1.5f), 3f),
                                    ),
                                    color = IvoryCream,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF152026).copy(alpha = 0.88f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "سطح ${profile.level}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = CyanEnergy,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    // Painted Horizontal Bronze Seam Divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .drawBehind {
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color(0xFF8C5B32).copy(alpha = 0.85f),
                                            CopperBright.copy(alpha = 0.65f),
                                            Color(0xFF8C5B32).copy(alpha = 0.85f),
                                            Color.Transparent,
                                        )
                                    )
                                )
                            },
                    )

                    // =========================================================================
                    // MAIN HUB BODY (2-Panel Mode vs 3-Panel Carcass Mode)
                    // =========================================================================
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // ---------------------------------------------------------------------
                        // ZONE 1 (LEFT): CHARACTER PAPER-DOLL
                        // ---------------------------------------------------------------------
                        CharacterPaperDollPane(
                            profile = profile,
                            invMap = invMap,
                            slottedToolsSet = slottedToolsSet,
                            slottedWeaponSlots = slottedWeaponSlots,
                            activeDragSource = activeDrag?.source,
                            dragTargetItemId = dragTargetItemId,
                            dragTargetIsWeapon = dragTargetDef?.isWeapon == true,
                            dragPoint = dragPoint,
                            toolSlotBounds = toolSlotBounds,
                            weaponSlotBounds = weaponSlotBounds,
                            selectedUtilityHint = selectedUtilityHint,
                            onSelectUtilityHint = { selectedUtilityHint = it },
                            onClickEquipment = { itemId, wSlot -> latestSlotEquipment(itemId, wSlot) },
                            onStartDrag = { itemId, src, pos ->
                                activeDrag = ActiveItemDrag(itemId, src, pos)
                            },
                            onDragMove = { pos ->
                                activeDrag = activeDrag?.copy(pointerRootPos = pos)
                            },
                            onDragFinish = {
                                activeDrag?.let(::finishDrag)
                                activeDrag = null
                            },
                            onDragCancel = { activeDrag = null },
                            modifier = Modifier
                                .weight(if (showLootPanel) 0.31f else 0.40f)
                                .fillMaxHeight()
                                .testTag("inventory_character_panel"),
                        )

                        // Sculpted Vertical Bronze Divider
                        PaintedVerticalBronzeDivider(modifier = Modifier.fillMaxHeight(0.94f))

                        // ---------------------------------------------------------------------
                        // ZONE 2 (CENTER / RIGHT): BACKPACK + INSPECTOR SIDEBAR
                        // ---------------------------------------------------------------------
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(
                                modifier = Modifier
                                    .weight(if (showLootPanel) 0.39f else 0.60f)
                                    .fillMaxHeight()
                                    .onGloballyPositioned { coords ->
                                        backpackDropBounds = coords.boundsInRoot()
                                    }
                                    .testTag("inventory_backpack_panel"),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                // Top Filter Tabs + Page Switch
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(26.dp),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    InventoryFilter.entries.forEach { filter ->
                                        val selected = activeFilter == filter
                                        GamePaintedTabPlate(
                                            selected = selected,
                                            accentAmber = true,
                                            onClick = { activeFilter = filter },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                        ) {
                                            Text(
                                                text = filter.titleFa,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                                color = if (selected) IvoryCream else TextSecondary,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    if (totalPages > 1) {
                                        GamePaintedTabPlate(
                                            selected = true,
                                            onClick = { backpackPage = (safePage + 1) % totalPages },
                                            modifier = Modifier
                                                .width(64.dp)
                                                .fillMaxHeight()
                                                .testTag("inventory_page_switch"),
                                        ) {
                                            Text(
                                                text = "${safePage + 1} / $totalPages",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                fontWeight = FontWeight.Bold,
                                                color = OilGold,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }

                                if (!showLootPanel) {
                                    // 2-Panel Mode: Square 5x5 Persistent Grid + Westland Inspector & Capacity Sidebar
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        // 5x5 Strictly Square Persistent Grid
                                        BackpackFiveByFiveGrid(
                                            pageOffset = pageOffset,
                                            capacity = capacity,
                                            slotItemsMap = slotItemsMap,
                                            hoveredBackpackSlot = hoveredBackpackSlot,
                                            selectedItemId = activeBackpackSelection?.itemId,
                                            backpackCellBounds = backpackCellBounds,
                                            onSelectItem = { itemId ->
                                                selectedBackpackId = if (selectedBackpackId == itemId) null else itemId
                                            },
                                            onStartDrag = { itemId, pos ->
                                                activeDrag = ActiveItemDrag(itemId, DragSource.BACKPACK, pos)
                                            },
                                            onDragMove = { pos ->
                                                activeDrag = activeDrag?.copy(pointerRootPos = pos)
                                            },
                                            onDragFinish = {
                                                activeDrag?.let(::finishDrag)
                                                activeDrag = null
                                            },
                                            onDragCancel = { activeDrag = null },
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .aspectRatio(1f),
                                        )

                                        // Westland Survival Right Inspector & Capacity Column
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            // Top Card: Selected Item Inspector + Actions
                                            GamePaintedInsetPlate(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(1f),
                                                contentAlignment = Alignment.TopStart,
                                            ) {
                                                val chosen = activeBackpackSelection
                                                if (chosen == null) {
                                                    Column(
                                                        modifier = Modifier.fillMaxSize(),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                    ) {
                                                        ItemArtIcon(
                                                            itemId = "BACKPACK",
                                                            contentDescription = "راهنمای کوله‌پشتی",
                                                            modifier = Modifier.size(28.dp),
                                                        )
                                                        Text(
                                                            text = "بازرس کوله‌پشتی",
                                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = OilGold,
                                                            maxLines = 1,
                                                        )
                                                        Text(
                                                            text = "روی هر آیتم بزنید تا جزئیات و دکمه‌هایش باز شود یا آزادانه در خانه‌ها جابه‌جا کنید.",
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                fontSize = 8.5.sp,
                                                                lineHeight = 12.sp,
                                                            ),
                                                            color = TextSecondary,
                                                            textAlign = TextAlign.Center,
                                                        )
                                                    }
                                                } else {
                                                    val def = GameItemCatalog.getItem(chosen.itemId)
                                                    Column(
                                                        modifier = Modifier.fillMaxSize(),
                                                        verticalArrangement = Arrangement.SpaceBetween,
                                                    ) {
                                                        Column(
                                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                            ) {
                                                                GameDarkBronzeSlotTile(
                                                                    selected = true,
                                                                    modifier = Modifier.size(36.dp),
                                                                ) {
                                                                    ItemArtIcon(
                                                                        itemId = chosen.itemId,
                                                                        contentDescription = def?.titleFa ?: chosen.itemId,
                                                                        modifier = Modifier.fillMaxSize(0.78f),
                                                                    )
                                                                }
                                                                Column(
                                                                    modifier = Modifier.weight(1f),
                                                                    verticalArrangement = Arrangement.spacedBy(1.dp),
                                                                ) {
                                                                    Text(
                                                                        text = def?.titleFa ?: chosen.itemId,
                                                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 10.5.sp),
                                                                        fontWeight = FontWeight.ExtraBold,
                                                                        color = CopperBright,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                    )
                                                                    val statLine = if (def != null && def.hasDurability) {
                                                                        "تعداد: ${chosen.quantity} • دوام ${chosen.durability}/${def.maxDurability}"
                                                                    } else {
                                                                        "تعداد موجود: ${chosen.quantity}"
                                                                    }
                                                                    Text(
                                                                        text = statLine,
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                                                        color = CyanEnergy,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                    )
                                                                }
                                                            }

                                                            if (def != null && def.hasDurability) {
                                                                GamePaintedTrackBar(
                                                                    fraction = chosen.durability.toFloat() / def.maxDurability,
                                                                    fillColor = durabilityColor(chosen.durability, def.maxDurability),
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .height(6.dp),
                                                                )
                                                            }

                                                            Text(
                                                                text = def?.descriptionFa ?: def?.subtitleFa ?: "",
                                                                style = MaterialTheme.typography.bodySmall.copy(
                                                                    fontSize = 8.5.sp,
                                                                    lineHeight = 11.5.sp,
                                                                ),
                                                                color = IvoryCream.copy(alpha = 0.88f),
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                        }

                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(26.dp),
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            if (chosen.itemId == "rope_trap" && chosen.quantity > 0L) {
                                                                GamePaintedTabPlate(
                                                                    selected = true,
                                                                    accentAmber = true,
                                                                    onClick = onDeployTrap,
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .fillMaxHeight()
                                                                        .testTag("inventory_deploy_trap_button"),
                                                                ) {
                                                                    Text(
                                                                        text = "کاشت تله",
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.8.sp),
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = IvoryCream,
                                                                        maxLines = 1,
                                                                    )
                                                                }
                                                            } else if (def != null && (def.isTool || def.isWeapon) && chosen.durability > 0L) {
                                                                GamePaintedTabPlate(
                                                                    selected = true,
                                                                    onClick = { onSlotEquipment(chosen.itemId, null) },
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .fillMaxHeight()
                                                                        .testTag("inventory_equip_button"),
                                                                ) {
                                                                    Text(
                                                                        text = "تجهیز",
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.8.sp),
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = CyanEnergy,
                                                                        maxLines = 1,
                                                                    )
                                                                }
                                                            }
                                                            GamePaintedTabPlate(
                                                                selected = true,
                                                                onClick = { onDropOne(chosen.itemId) },
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .fillMaxHeight()
                                                                    .testTag("inventory_drop_button"),
                                                            ) {
                                                                Text(
                                                                    text = "حذف ۱",
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.8.sp),
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = HealthCrimson,
                                                                    maxLines = 1,
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            // Bottom Card: Backpack Capacity & Direct '+' Upgrade
                                            GamePaintedInsetPlate(
                                                modifier = Modifier.fillMaxWidth(),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Column(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Row(
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            ItemArtIcon(
                                                                itemId = "BACKPACK",
                                                                contentDescription = "ظرفیت کوله‌پشتی",
                                                                modifier = Modifier.size(16.dp),
                                                            )
                                                            Text(
                                                                text = "ظرفیت کوله‌پشتی",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.8.sp),
                                                                fontWeight = FontWeight.Bold,
                                                                color = IvoryCream,
                                                                maxLines = 1,
                                                            )
                                                        }
                                                        Text(
                                                            text = "$totalBackpackCount / $capacity",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.2.sp),
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = OilGold,
                                                            maxLines = 1,
                                                        )
                                                    }

                                                    GamePaintedTrackBar(
                                                        fraction = (totalBackpackCount.toFloat() / capacity.toFloat()).coerceIn(0f, 1f),
                                                        fillColor = EmeraldGlow,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(10.dp),
                                                    )

                                                    if (nextUpgradeSpec == null) {
                                                        Text(
                                                            text = "حداکثر ظرفیت ($capacity خانه) باز شده است",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.2.sp),
                                                            fontWeight = FontWeight.Bold,
                                                            color = EmeraldGlow,
                                                            maxLines = 1,
                                                        )
                                                    } else {
                                                        val hasCoins = profile.coins >= nextUpgradeSpec.coinCost
                                                        val hasItems = nextUpgradeSpec.itemCosts.all { (id, req) -> (invQtyMap[id] ?: 0L) >= req }
                                                        val canAfford = hasCoins && hasItems
                                                        val costSummary = buildString {
                                                            append("${nextUpgradeSpec.toCapacity} خانه: ${nextUpgradeSpec.coinCost} سکه")
                                                            nextUpgradeSpec.itemCosts.forEach { (id, req) ->
                                                                append(" + $req ${GameItemCatalog.titleOf(id)}")
                                                            }
                                                        }
                                                        Text(
                                                            text = costSummary,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                                            color = if (canAfford) OilGold else TextSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        GamePaintedTabPlate(
                                                            selected = canAfford,
                                                            accentAmber = canAfford,
                                                            onClick = onExpandCapacity,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(25.dp)
                                                                .testTag("inventory_expand_capacity_button"),
                                                        ) {
                                                            Text(
                                                                text = "+ افزایش ظرفیت (+۵)",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.8.sp),
                                                                fontWeight = FontWeight.ExtraBold,
                                                                color = if (canAfford) IvoryCream else IvoryCream.copy(alpha = 0.72f),
                                                                maxLines = 1,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    // 3-Panel Carcass Mode: Compact Backpack Grid + Micro Action Bar + Bottom Capacity Bar
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        BackpackFiveByFiveGrid(
                                            pageOffset = pageOffset,
                                            capacity = capacity,
                                            slotItemsMap = slotItemsMap,
                                            hoveredBackpackSlot = hoveredBackpackSlot,
                                            selectedItemId = activeBackpackSelection?.itemId,
                                            backpackCellBounds = backpackCellBounds,
                                            onSelectItem = { itemId ->
                                                selectedBackpackId = if (selectedBackpackId == itemId) null else itemId
                                            },
                                            onStartDrag = { itemId, pos ->
                                                activeDrag = ActiveItemDrag(itemId, DragSource.BACKPACK, pos)
                                            },
                                            onDragMove = { pos ->
                                                activeDrag = activeDrag?.copy(pointerRootPos = pos)
                                            },
                                            onDragFinish = {
                                                activeDrag?.let(::finishDrag)
                                                activeDrag = null
                                            },
                                            onDragCancel = { activeDrag = null },
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .aspectRatio(1f),
                                        )
                                    }

                                    // Micro Selected Item Strip in 3-Panel Mode
                                    activeBackpackSelection?.let { chosen ->
                                        val def = GameItemCatalog.getItem(chosen.itemId)
                                        GamePaintedInsetPlate(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(28.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = def?.titleFa ?: chosen.itemId,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                                    fontWeight = FontWeight.Bold,
                                                    color = CopperBright,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    if (chosen.itemId == "rope_trap" && chosen.quantity > 0L) {
                                                        GamePaintedTabPlate(
                                                            selected = true,
                                                            onClick = onDeployTrap,
                                                            modifier = Modifier
                                                                .width(56.dp)
                                                                .height(20.dp)
                                                                .testTag("inventory_deploy_trap_button"),
                                                        ) {
                                                            Text(
                                                                text = "کاشت تله",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.8.sp),
                                                                color = EmeraldGlow,
                                                                maxLines = 1,
                                                            )
                                                        }
                                                    } else if (def != null && (def.isTool || def.isWeapon) && chosen.durability > 0L) {
                                                        GamePaintedTabPlate(
                                                            selected = true,
                                                            onClick = { onSlotEquipment(chosen.itemId, null) },
                                                            modifier = Modifier
                                                                .width(46.dp)
                                                                .height(20.dp)
                                                                .testTag("inventory_equip_button"),
                                                        ) {
                                                            Text(
                                                                text = "تجهیز",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.8.sp),
                                                                color = CyanEnergy,
                                                                maxLines = 1,
                                                            )
                                                        }
                                                    }
                                                    GamePaintedTabPlate(
                                                        selected = true,
                                                        onClick = { onDropOne(chosen.itemId) },
                                                        modifier = Modifier
                                                            .width(44.dp)
                                                            .height(20.dp)
                                                            .testTag("inventory_drop_button"),
                                                    ) {
                                                        Text(
                                                            text = "حذف ۱",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.8.sp),
                                                            color = HealthCrimson,
                                                            maxLines = 1,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Compact Bottom Capacity Bar + '+' Upgrade Button in 3-Panel Mode
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(26.dp),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        ItemArtIcon(
                                            itemId = "BACKPACK",
                                            contentDescription = "ظرفیت کوله‌پشتی",
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "$totalBackpackCount/$capacity",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = IvoryCream,
                                            maxLines = 1,
                                        )
                                        GamePaintedTrackBar(
                                            fraction = (totalBackpackCount.toFloat() / capacity.toFloat()).coerceIn(0f, 1f),
                                            fillColor = EmeraldGlow,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(10.dp),
                                        )
                                        GameDarkBronzeSlotTile(
                                            selected = nextUpgradeSpec != null,
                                            onClick = onExpandCapacity,
                                            modifier = Modifier
                                                .size(25.dp)
                                                .testTag("inventory_expand_capacity_button"),
                                        ) {
                                            Text(
                                                text = "+",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                ),
                                                color = OilGold,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // ---------------------------------------------------------------------
                        // ZONE 3 (FAR RIGHT, ONLY WITH SICKLE ON CARCASS): CARCASS LOOT
                        // ---------------------------------------------------------------------
                        if (showLootPanel && carcassSession != null) {
                            PaintedVerticalBronzeDivider(modifier = Modifier.fillMaxHeight(0.94f))

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Column(
                                    modifier = Modifier
                                        .weight(0.30f)
                                        .fillMaxHeight()
                                        .onGloballyPositioned { coords ->
                                            lootDropBounds = coords.boundsInRoot()
                                        }
                                        .testTag("inventory_loot_panel"),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(7.dp)),
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_loot_carcass_forest),
                                            contentDescription = carcassSession.speciesTitleFa,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        Text(
                                            text = carcassSession.speciesTitleFa,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                shadow = Shadow(ObsidianForest, Offset(0f, 1.5f), 3f),
                                            ),
                                            color = IvoryCream,
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(horizontal = 6.dp, vertical = 3.dp),
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (lootEntries.isEmpty()) {
                                            Text(
                                                text = "همه غنایم برداشته شد",
                                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.5.sp),
                                                color = EmeraldGlow,
                                                textAlign = TextAlign.Center,
                                            )
                                        } else {
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                                            ) {
                                                for (r in 0 until 3) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .weight(1f),
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                                    ) {
                                                        for (c in 0 until 3) {
                                                            val itemPair = lootEntries.getOrNull(r * 3 + c)
                                                            if (itemPair == null) {
                                                                GameDarkBronzeSlotTile(
                                                                    dimmed = true,
                                                                    modifier = Modifier
                                                                        .fillMaxHeight()
                                                                        .aspectRatio(1f)
                                                                        .alpha(0.62f),
                                                                ) {}
                                                            } else {
                                                                val (itemId, qty) = itemPair
                                                                val isChosen = activeLootItemId == itemId
                                                                var slotCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

                                                                GameDarkBronzeSlotTile(
                                                                    selected = isChosen,
                                                                    onClick = { selectedLootId = itemId },
                                                                    modifier = Modifier
                                                                        .fillMaxHeight()
                                                                        .aspectRatio(1f)
                                                                        .onGloballyPositioned { slotCoords = it }
                                                                        .pointerInput(itemId, qty) {
                                                                            detectDragGestures(
                                                                                onDragStart = { start ->
                                                                                    val pos = slotCoords?.localToRoot(start) ?: Offset.Zero
                                                                                    activeDrag = ActiveItemDrag(itemId, DragSource.LOOT, pos)
                                                                                },
                                                                                onDrag = { change, _ ->
                                                                                    change.consume()
                                                                                    val pos = slotCoords?.localToRoot(change.position) ?: Offset.Zero
                                                                                    activeDrag = activeDrag?.copy(pointerRootPos = pos)
                                                                                },
                                                                                onDragEnd = {
                                                                                    activeDrag?.let(::finishDrag)
                                                                                    activeDrag = null
                                                                                },
                                                                                onDragCancel = { activeDrag = null },
                                                                            )
                                                                        }
                                                                        .testTag("loot_slot_$itemId"),
                                                                ) {
                                                                    Box(modifier = Modifier.fillMaxSize()) {
                                                                        ItemArtIcon(
                                                                            itemId = itemId,
                                                                            contentDescription = GameItemCatalog.titleOf(itemId),
                                                                            modifier = Modifier
                                                                                .fillMaxSize(0.74f)
                                                                                .align(Alignment.Center),
                                                                        )
                                                                        Text(
                                                                            text = "×$qty",
                                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                                fontSize = 8.sp,
                                                                                fontWeight = FontWeight.ExtraBold,
                                                                                shadow = Shadow(ObsidianForest, Offset(0f, 1f), 2f),
                                                                            ),
                                                                            color = IvoryCream,
                                                                            modifier = Modifier.align(Alignment.BottomEnd),
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(40.dp),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier.weight(1f),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            GameTexturedButton(
                                                onClick = onLootAll,
                                                style = TexturedButtonStyle.EMERALD,
                                                enabled = lootEntries.isNotEmpty(),
                                                modifier = Modifier
                                                    .height(36.dp)
                                                    .testTag("loot_all_button"),
                                            ) {
                                                Text(
                                                    text = "برداشت همه",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier.weight(1f),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            GameTexturedButton(
                                                onClick = {
                                                    activeLootItemId?.let { id -> onLootOneItem(id, false, null) }
                                                },
                                                style = TexturedButtonStyle.COPPER,
                                                enabled = activeLootItemId != null,
                                                modifier = Modifier
                                                    .height(36.dp)
                                                    .testTag("loot_one_button"),
                                            ) {
                                                Text(
                                                    text = "برداشت یکی",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Floating Dragged Item Ghost following finger smoothly across panels
            activeDrag?.let { drag ->
                val density = LocalDensity.current
                val ghostHalfPx = with(density) { 23.dp.toPx() }
                val localOffset = drag.pointerRootPos - overlayRootOrigin
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset {
                            IntOffset(
                                (localOffset.x - ghostHalfPx).roundToInt(),
                                (localOffset.y - ghostHalfPx).roundToInt(),
                            )
                        }
                        .size(46.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    GameDarkBronzeSlotTile(
                        selected = true,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        ItemArtIcon(
                            itemId = drag.itemId,
                            contentDescription = GameItemCatalog.titleOf(drag.itemId),
                            modifier = Modifier.fillMaxSize(0.82f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HubStatusChip(
    iconId: String?,
    label: String,
    accentColor: Color,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF10171C).copy(alpha = 0.88f))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconId != null) {
            ItemArtIcon(
                itemId = iconId,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 8.8.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = accentColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun PaintedVerticalBronzeDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(3.dp)
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color(0xFF7B4E2A).copy(alpha = 0.85f),
                            CopperBright.copy(alpha = 0.60f),
                            Color(0xFF7B4E2A).copy(alpha = 0.85f),
                            Color.Transparent,
                        )
                    )
                )
            },
    )
}

@Composable
private fun CharacterPaperDollPane(
    profile: PlayerProfileDoc,
    invMap: Map<String, InventoryEntryDoc>,
    slottedToolsSet: Set<String>,
    slottedWeaponSlots: List<String>,
    activeDragSource: DragSource?,
    dragTargetItemId: String?,
    dragTargetIsWeapon: Boolean,
    dragPoint: Offset?,
    toolSlotBounds: MutableMap<String, Rect>,
    weaponSlotBounds: MutableMap<Int, Rect>,
    selectedUtilityHint: String?,
    onSelectUtilityHint: (String) -> Unit,
    onClickEquipment: (itemId: String, weaponSlotIdx: Int?) -> Unit,
    onStartDrag: (itemId: String, source: DragSource, rootPos: Offset) -> Unit,
    onDragMove: (rootPos: Offset) -> Unit,
    onDragFinish: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // LEFT COLUMN: 4 Tool Slots (Axe, Pickaxe, Shovel, Sickle)
            Column(
                modifier = Modifier
                    .weight(0.23f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CHARACTER_TOOL_SPECS.forEach { spec ->
                    val isSlotted = slottedToolsSet.contains(spec.itemId)
                    val entry = if (isSlotted) invMap[spec.itemId] else null
                    val def = GameItemCatalog.getItem(spec.itemId)
                    val canAcceptDrop = activeDragSource == DragSource.BACKPACK && dragTargetItemId == spec.itemId
                    val isHovered = canAcceptDrop && dragPoint != null && toolSlotBounds[spec.itemId]?.contains(dragPoint) == true
                    var slotCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        GameDarkBronzeSlotTile(
                            equipped = isSlotted && profile.equippedToolId == spec.itemId,
                            dropHighlighted = isHovered || canAcceptDrop,
                            dimmed = !isSlotted,
                            onClick = if (isSlotted) {
                                { onClickEquipment(spec.itemId, null) }
                            } else null,
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(1f)
                                .onGloballyPositioned { coords ->
                                    slotCoords = coords
                                    toolSlotBounds[spec.itemId] = coords.boundsInRoot()
                                }
                                .then(
                                    if (isSlotted) {
                                        Modifier.pointerInput(spec.itemId) {
                                            detectDragGestures(
                                                onDragStart = { start ->
                                                    val pos = slotCoords?.localToRoot(start) ?: Offset.Zero
                                                    onStartDrag(spec.itemId, DragSource.CHAR_TOOL, pos)
                                                },
                                                onDrag = { change, _ ->
                                                    change.consume()
                                                    val pos = slotCoords?.localToRoot(change.position) ?: Offset.Zero
                                                    onDragMove(pos)
                                                },
                                                onDragEnd = onDragFinish,
                                                onDragCancel = onDragCancel,
                                            )
                                        }
                                    } else Modifier
                                )
                                .testTag("char_tool_slot_${spec.itemId}"),
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                ItemArtIcon(
                                    itemId = if (isSlotted) spec.itemId else spec.emptyIcon,
                                    contentDescription = spec.titleFa,
                                    modifier = Modifier
                                        .fillMaxSize(0.76f)
                                        .align(Alignment.Center),
                                )
                                if (entry != null && def != null && def.hasDurability) {
                                    GamePaintedTrackBar(
                                        fraction = entry.durability.toFloat() / def.maxDurability,
                                        fillColor = durabilityColor(entry.durability, def.maxDurability),
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // CENTER: Interactive 3D Filament Pixel Model (horizontal drag to rotate)
            Box(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .drawBehind {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF1D2C36),
                                    Color(0xFF0C1216),
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.45f),
                                radius = size.maxDimension * 0.72f,
                            )
                        )
                    }
                    .testTag("character_3d_preview"),
                contentAlignment = Alignment.BottomCenter,
            ) {
                PixelModelPreview3D(modifier = Modifier.fillMaxSize())
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = selectedUtilityHint ?: "برای چرخش افقی بکشید",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            shadow = Shadow(ObsidianForest, Offset(0f, 1f), 2f),
                        ),
                        color = CyanEnergy.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 5.dp, start = 4.dp, end = 4.dp),
                    )
                }
            }

            // RIGHT COLUMN: 3 Weapon Slots
            Column(
                modifier = Modifier
                    .weight(0.23f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                for (wSlotIdx in 0..2) {
                    val weaponId = slottedWeaponSlots.getOrNull(wSlotIdx) ?: ""
                    val isPopulated = weaponId.isNotBlank()
                    val entry = if (isPopulated) invMap[weaponId] else null
                    val def = if (isPopulated) GameItemCatalog.getItem(weaponId) else null
                    val canAcceptDrop = (activeDragSource == DragSource.BACKPACK || activeDragSource == DragSource.CHAR_WEAPON) &&
                        dragTargetIsWeapon
                    val isHovered = canAcceptDrop && dragPoint != null && weaponSlotBounds[wSlotIdx]?.contains(dragPoint) == true
                    var slotCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        GameDarkBronzeSlotTile(
                            equipped = isPopulated && profile.equippedWeaponId == weaponId,
                            dropHighlighted = isHovered || canAcceptDrop,
                            dimmed = !isPopulated,
                            onClick = if (isPopulated) {
                                { onClickEquipment(weaponId, wSlotIdx) }
                            } else null,
                            modifier = Modifier
                                .fillMaxHeight(0.86f)
                                .aspectRatio(1f)
                                .onGloballyPositioned { coords ->
                                    slotCoords = coords
                                    weaponSlotBounds[wSlotIdx] = coords.boundsInRoot()
                                }
                                .then(
                                    if (isPopulated) {
                                        Modifier.pointerInput(weaponId, wSlotIdx) {
                                            detectDragGestures(
                                                onDragStart = { start ->
                                                    val pos = slotCoords?.localToRoot(start) ?: Offset.Zero
                                                    onStartDrag(weaponId, DragSource.CHAR_WEAPON, pos)
                                                },
                                                onDrag = { change, _ ->
                                                    change.consume()
                                                    val pos = slotCoords?.localToRoot(change.position) ?: Offset.Zero
                                                    onDragMove(pos)
                                                },
                                                onDragEnd = onDragFinish,
                                                onDragCancel = onDragCancel,
                                            )
                                        }
                                    } else Modifier
                                )
                                .testTag("char_weapon_slot_$wSlotIdx"),
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                ItemArtIcon(
                                    itemId = if (isPopulated) weaponId else "SLOT_WEAPON",
                                    contentDescription = def?.titleFa ?: "جایگاه سلاح",
                                    modifier = Modifier
                                        .fillMaxSize(0.76f)
                                        .align(Alignment.Center),
                                )
                                if (entry != null && def != null && def.hasDurability) {
                                    GamePaintedTrackBar(
                                        fraction = entry.durability.toFloat() / def.maxDurability,
                                        fillColor = durabilityColor(entry.durability, def.maxDurability),
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // BOTTOM ROW: 3 Utility Tool Slots (1 = Scanner, 2 & 3 = Future Tools)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GameDarkBronzeSlotTile(
                equipped = true,
                onClick = { onSelectUtilityHint("اسکنر زیستی فعال") },
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(1f)
                    .testTag("char_utility_scanner"),
            ) {
                ItemArtIcon(
                    itemId = "SCANNER",
                    contentDescription = "اسکنر",
                    modifier = Modifier.fillMaxSize(0.76f),
                )
            }
            GameDarkBronzeSlotTile(
                dimmed = true,
                onClick = { onSelectUtilityHint("جایگاه ابزار آینده") },
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(1f)
                    .testTag("char_utility_future_1"),
            ) {
                ItemArtIcon(
                    itemId = "SLOT_UTILITY",
                    contentDescription = "ابزار آینده",
                    modifier = Modifier.fillMaxSize(0.72f),
                )
            }
            GameDarkBronzeSlotTile(
                dimmed = true,
                onClick = { onSelectUtilityHint("جایگاه ابزار آینده") },
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(1f)
                    .testTag("char_utility_future_2"),
            ) {
                ItemArtIcon(
                    itemId = "SLOT_UTILITY",
                    contentDescription = "ابزار آینده",
                    modifier = Modifier.fillMaxSize(0.72f),
                )
            }
        }
    }
}

@Composable
private fun BackpackFiveByFiveGrid(
    pageOffset: Int,
    capacity: Int,
    slotItemsMap: Map<Int, InventoryEntryDoc>,
    hoveredBackpackSlot: Int?,
    selectedItemId: String?,
    backpackCellBounds: MutableMap<Int, Rect>,
    onSelectItem: (String) -> Unit,
    onStartDrag: (itemId: String, rootPos: Offset) -> Unit,
    onDragMove: (rootPos: Offset) -> Unit,
    onDragFinish: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        for (rowIdx in 0 until 5) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (colIdx in 0 until 5) {
                    val absSlot = pageOffset + rowIdx * 5 + colIdx
                    val isUnlocked = absSlot < capacity
                    val entry = if (isUnlocked) slotItemsMap[absSlot] else null
                    val isHoveredCell = hoveredBackpackSlot == absSlot

                    if (!isUnlocked) {
                        GameDarkBronzeSlotTile(
                            dimmed = true,
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(1f)
                                .alpha(0.42f),
                        ) {
                            ItemArtIcon(
                                itemId = "LOCKED",
                                contentDescription = "قفل",
                                modifier = Modifier.fillMaxSize(0.52f),
                            )
                        }
                    } else if (entry == null) {
                        GameDarkBronzeSlotTile(
                            dropHighlighted = isHoveredCell,
                            dimmed = !isHoveredCell,
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(1f)
                                .alpha(if (isHoveredCell) 1f else 0.72f)
                                .onGloballyPositioned { coords ->
                                    backpackCellBounds[absSlot] = coords.boundsInRoot()
                                }
                                .testTag("inventory_empty_slot_$absSlot"),
                        ) {}
                    } else {
                        val def = GameItemCatalog.getItem(entry.itemId)
                        val isChosen = selectedItemId == entry.itemId
                        var slotCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

                        GameDarkBronzeSlotTile(
                            selected = isChosen,
                            dropHighlighted = isHoveredCell,
                            onClick = { onSelectItem(entry.itemId) },
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(1f)
                                .onGloballyPositioned { coords ->
                                    slotCoords = coords
                                    backpackCellBounds[absSlot] = coords.boundsInRoot()
                                }
                                .pointerInput(entry.itemId, absSlot) {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            val pos = slotCoords?.localToRoot(start) ?: Offset.Zero
                                            onStartDrag(entry.itemId, pos)
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val pos = slotCoords?.localToRoot(change.position) ?: Offset.Zero
                                            onDragMove(pos)
                                        },
                                        onDragEnd = onDragFinish,
                                        onDragCancel = onDragCancel,
                                    )
                                }
                                .testTag("inventory_slot_${entry.itemId}"),
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                ItemArtIcon(
                                    itemId = entry.itemId,
                                    contentDescription = def?.titleFa ?: entry.itemId,
                                    modifier = Modifier
                                        .fillMaxSize(0.74f)
                                        .align(Alignment.Center),
                                )
                                Text(
                                    text = "×${entry.quantity}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        shadow = Shadow(ObsidianForest, Offset(0f, 1f), 2f),
                                    ),
                                    color = IvoryCream,
                                    modifier = Modifier.align(Alignment.BottomEnd),
                                )
                                if (def != null && def.hasDurability) {
                                    GamePaintedTrackBar(
                                        fraction = entry.durability.toFloat() / def.maxDurability,
                                        fillColor = durabilityColor(entry.durability, def.maxDurability),
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(3.5.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

fun durabilityColor(durability: Long, maxDurability: Long): Color {
    if (durability <= 0L) return HealthCrimson
    val frac = durability.toFloat() / maxDurability.coerceAtLeast(1L).toFloat()
    return when {
        frac <= 0.25f -> HealthCrimson
        frac <= 0.55f -> OilGold
        else -> EmeraldGlow
    }
}
