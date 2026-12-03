package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.InventoryEntryDoc
import com.example.data.PlayerProfileDoc
import com.example.game.GameItemCatalog
import com.example.game.ItemCategory
import com.example.ui.components.GameBackpackPanelFrame
import com.example.ui.components.GameCharacterPanelFrame
import com.example.ui.components.GameDarkBronzeSlotTile
import com.example.ui.components.GameImageMedallion
import com.example.ui.components.GameLootPanelFrame
import com.example.ui.components.GamePaintedTabPlate
import com.example.ui.components.GamePaintedTrackBar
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

private const val BACKPACK_CAPACITY = 25

/**
 * 2-Panel (HUD Bag: Character + Backpack) / 3-Panel (Carcass w/ Sickle: Character + Backpack + Loot)
 * modal built with bespoke carved stone/copper frames, rotatable 3D Pixel preview, and
 * cross-panel drag-and-drop:
 * - Character <-> Backpack: bidirectional tool/weapon slotting
 * - Loot -> Backpack: one-way ONLY (Backpack -> Loot is blocked)
 */
@Composable
fun InventoryThreePanelModal(
    profile: PlayerProfileDoc,
    inventory: List<InventoryEntryDoc>,
    carcassSession: CarcassLootSession?,
    onSlotEquipment: (itemId: String, targetWeaponSlot: Int?) -> Unit,
    onUnslotEquipment: (itemId: String) -> Unit,
    onLootOneItem: (itemId: String, takeAllStack: Boolean) -> Unit,
    onLootAll: () -> Unit,
    onDeployTrap: () -> Unit,
    onDropOne: (String) -> Unit,
    onOpenHandCraft: () -> Unit,
    onBlockedLootDrop: () -> Unit,
    onClose: () -> Unit,
) {
    val showLootPanel = carcassSession != null
    val invMap = remember(inventory) { inventory.associateBy { it.itemId } }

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

    var activeFilter by remember { mutableStateOf(InventoryFilter.ALL) }
    var backpackPage by remember { mutableIntStateOf(0) }

    val backpackItems = remember(inventory, allSlottedSet, activeFilter) {
        inventory
            .filter { it.quantity > 0L && !allSlottedSet.contains(it.itemId) }
            .filter { entry ->
                val def = GameItemCatalog.getItem(entry.itemId)
                when (activeFilter) {
                    InventoryFilter.ALL -> true
                    InventoryFilter.GEAR -> def?.category == ItemCategory.TOOL || def?.category == ItemCategory.WEAPON
                    InventoryFilter.RESOURCES -> def?.category == ItemCategory.RESOURCE || def == null
                }
            }
            .sortedWith(
                compareBy<InventoryEntryDoc>(
                    {
                        when (GameItemCatalog.getItem(it.itemId)?.category) {
                            ItemCategory.TOOL -> 0
                            ItemCategory.WEAPON -> 1
                            else -> 2
                        }
                    },
                    { it.itemId }
                )
            )
    }

    val totalBackpackCount = remember(inventory, allSlottedSet) {
        inventory.count { it.quantity > 0L && !allSlottedSet.contains(it.itemId) }
    }

    var selectedBackpackId by remember { mutableStateOf<String?>(null) }
    val activeBackpackSelection = remember(backpackItems, selectedBackpackId) {
        backpackItems.firstOrNull { it.itemId == selectedBackpackId }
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
    var backpackDropBounds by remember { mutableStateOf<Rect?>(null) }
    var lootDropBounds by remember { mutableStateOf<Rect?>(null) }

    val latestSlotEquipment by rememberUpdatedState(onSlotEquipment)
    val latestUnslotEquipment by rememberUpdatedState(onUnslotEquipment)
    val latestLootOne by rememberUpdatedState(onLootOneItem)
    val latestBlockedLoot by rememberUpdatedState(onBlockedLootDrop)

    fun finishDrag(drag: ActiveItemDrag) {
        val pt = drag.pointerRootPos
        val def = GameItemCatalog.getItem(drag.itemId)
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
                }
            }
            DragSource.CHAR_TOOL -> {
                if (backpackDropBounds?.contains(pt) == true) {
                    latestUnslotEquipment(drag.itemId)
                } else if (showLootPanel && lootDropBounds?.contains(pt) == true) {
                    latestBlockedLoot()
                }
            }
            DragSource.CHAR_WEAPON -> {
                val targetWeaponSlot = weaponSlotBounds.entries.firstOrNull { (_, rect) -> rect.contains(pt) }?.key
                if (targetWeaponSlot != null) {
                    latestSlotEquipment(drag.itemId, targetWeaponSlot)
                } else if (backpackDropBounds?.contains(pt) == true) {
                    latestUnslotEquipment(drag.itemId)
                } else if (showLootPanel && lootDropBounds?.contains(pt) == true) {
                    latestBlockedLoot()
                }
            }
            DragSource.LOOT -> {
                if (backpackDropBounds?.contains(pt) == true) {
                    latestLootOne(drag.itemId, true)
                }
            }
        }
    }

    val dragTargetItemId = activeDrag?.itemId
    val dragTargetDef = dragTargetItemId?.let { GameItemCatalog.getItem(it) }
    val dragPoint = activeDrag?.pointerRootPos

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
            val spacing = 6.dp
            val combinedAspect = if (showLootPanel) {
                (651f / 893f) + (641f / 871f) + (698f / 924f)
            } else {
                (651f / 893f) + (641f / 871f)
            }
            val availW = (maxWidth - if (showLootPanel) spacing * 2 else spacing).coerceAtLeast(240.dp)
            val panelHeight = min(maxHeight * 0.94f, availW / combinedAspect)

            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // =========================================================================
                // PANEL 1 (LEFT): CHARACTER ("شخصیت")
                // =========================================================================
                GameCharacterPanelFrame(
                    titleFa = "شخصیت",
                    modifier = Modifier
                        .height(panelHeight)
                        .testTag("inventory_character_panel"),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // LEFT COLUMN: 4 Tool Slots (Axe, Pickaxe, Shovel, Sickle)
                            Column(
                                modifier = Modifier
                                    .weight(0.24f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.SpaceEvenly,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                CHARACTER_TOOL_SPECS.forEach { spec ->
                                    val isSlotted = slottedToolsSet.contains(spec.itemId)
                                    val entry = if (isSlotted) invMap[spec.itemId] else null
                                    val def = GameItemCatalog.getItem(spec.itemId)
                                    val canAcceptDrop = activeDrag?.source == DragSource.BACKPACK &&
                                        dragTargetItemId == spec.itemId
                                    val isHovered = canAcceptDrop && dragPoint != null &&
                                        toolSlotBounds[spec.itemId]?.contains(dragPoint) == true
                                    var slotCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

                                    GameDarkBronzeSlotTile(
                                        equipped = isSlotted && profile.equippedToolId == spec.itemId,
                                        dropHighlighted = isHovered || canAcceptDrop,
                                        dimmed = !isSlotted,
                                        onClick = if (isSlotted) {
                                            { latestSlotEquipment(spec.itemId, null) }
                                        } else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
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
                                                                activeDrag = ActiveItemDrag(spec.itemId, DragSource.CHAR_TOOL, pos)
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

                            // CENTER: Live Interactive 3D Filament Pixel Model (horizontal drag to rotate)
                            Box(
                                modifier = Modifier
                                    .weight(0.52f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF111619))
                                    .testTag("character_3d_preview"),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                PixelModelPreview3D(modifier = Modifier.fillMaxSize())
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = selectedUtilityHint ?: "برای چرخش بکشید • سطح ${profile.level}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 7.5.sp,
                                            shadow = Shadow(ObsidianForest, Offset(0f, 1f), 2f),
                                        ),
                                        color = CyanEnergy.copy(alpha = 0.88f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(bottom = 3.dp, start = 2.dp, end = 2.dp),
                                    )
                                }
                            }

                            // RIGHT COLUMN: 3 Weapon Slots
                            Column(
                                modifier = Modifier
                                    .weight(0.24f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.SpaceEvenly,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                for (wSlotIdx in 0..2) {
                                    val weaponId = slottedWeaponSlots.getOrNull(wSlotIdx) ?: ""
                                    val isPopulated = weaponId.isNotBlank()
                                    val entry = if (isPopulated) invMap[weaponId] else null
                                    val def = if (isPopulated) GameItemCatalog.getItem(weaponId) else null
                                    val canAcceptDrop = (activeDrag?.source == DragSource.BACKPACK || activeDrag?.source == DragSource.CHAR_WEAPON) &&
                                        dragTargetDef?.isWeapon == true
                                    val isHovered = canAcceptDrop && dragPoint != null &&
                                        weaponSlotBounds[wSlotIdx]?.contains(dragPoint) == true
                                    var slotCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

                                    GameDarkBronzeSlotTile(
                                        equipped = isPopulated && profile.equippedWeaponId == weaponId,
                                        dropHighlighted = isHovered || canAcceptDrop,
                                        dimmed = !isPopulated,
                                        onClick = if (isPopulated) {
                                            { latestSlotEquipment(weaponId, wSlotIdx) }
                                        } else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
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
                                                                activeDrag = ActiveItemDrag(weaponId, DragSource.CHAR_WEAPON, pos)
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

                        // BOTTOM ROW: 3 Utility Tool Slots (1 = Scanner, 2 & 3 = Future Tools)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GameDarkBronzeSlotTile(
                                equipped = true,
                                onClick = { selectedUtilityHint = "اسکنر زیستی فعال" },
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
                                onClick = { selectedUtilityHint = "جایگاه ابزار آینده" },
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
                                onClick = { selectedUtilityHint = "جایگاه ابزار آینده" },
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

                // =========================================================================
                // PANEL 2 (CENTER/RIGHT): BACKPACK ("کوله‌پشتی")
                // =========================================================================
                Box(
                    modifier = Modifier.height(panelHeight),
                ) {
                    val backpackDropActive = activeDrag != null && activeDrag?.source != DragSource.BACKPACK &&
                        dragPoint != null && backpackDropBounds?.contains(dragPoint) == true

                    GameBackpackPanelFrame(
                        titleFa = "کوله‌پشتی",
                        modifier = Modifier
                            .fillMaxHeight()
                            .onGloballyPositioned { coords ->
                                backpackDropBounds = coords.boundsInRoot()
                            }
                            .testTag("inventory_backpack_panel"),
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                // Compact Filter Tabs
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(21.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    InventoryFilter.entries.forEach { filter ->
                                        val selected = activeFilter == filter
                                        GamePaintedTabPlate(
                                            selected = selected,
                                            onClick = {
                                                activeFilter = filter
                                                backpackPage = 0
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                        ) {
                                            Text(
                                                text = filter.titleFa,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) IvoryCream else TextSecondary,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }

                                // 5x5 Grid (non-scrolling static grid -> immediate 1-finger drag!)
                                val totalPages = ((backpackItems.size - 1).coerceAtLeast(0) / BACKPACK_CAPACITY) + 1
                                val safePage = backpackPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
                                val pageOffset = safePage * BACKPACK_CAPACITY

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                                    ) {
                                        for (rowIdx in 0 until 5) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(1f),
                                                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                for (colIdx in 0 until 5) {
                                                    val idx = pageOffset + rowIdx * 5 + colIdx
                                                    val entry = backpackItems.getOrNull(idx)
                                                    if (entry == null) {
                                                        GameDarkBronzeSlotTile(
                                                            dropHighlighted = backpackDropActive,
                                                            dimmed = true,
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .aspectRatio(1f)
                                                                .alpha(0.65f),
                                                        ) {}
                                                    } else {
                                                        val def = GameItemCatalog.getItem(entry.itemId)
                                                        val isChosen = activeBackpackSelection?.itemId == entry.itemId
                                                        var slotCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

                                                        GameDarkBronzeSlotTile(
                                                            selected = isChosen,
                                                            dropHighlighted = backpackDropActive,
                                                            onClick = {
                                                                selectedBackpackId = if (isChosen) null else entry.itemId
                                                            },
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .aspectRatio(1f)
                                                                .onGloballyPositioned { slotCoords = it }
                                                                .pointerInput(entry.itemId) {
                                                                    detectDragGestures(
                                                                        onDragStart = { start ->
                                                                            val pos = slotCoords?.localToRoot(start) ?: Offset.Zero
                                                                            activeDrag = ActiveItemDrag(entry.itemId, DragSource.BACKPACK, pos)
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
                                                                        fontSize = 7.5.sp,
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

                                // Selected item micro-action strip (when tapped in Backpack)
                                activeBackpackSelection?.let { chosen ->
                                    val def = GameItemCatalog.getItem(chosen.itemId)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(22.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF10171C).copy(alpha = 0.90f))
                                            .padding(horizontal = 5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = def?.titleFa ?: chosen.itemId,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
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
                                                        .height(19.dp)
                                                        .testTag("inventory_deploy_trap_button"),
                                                ) {
                                                    Text(
                                                        text = "کاشت تله",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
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
                                                        .height(19.dp)
                                                        .testTag("inventory_equip_button"),
                                                ) {
                                                    Text(
                                                        text = "تجهیز",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
                                                        color = CyanEnergy,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                            GamePaintedTabPlate(
                                                selected = true,
                                                onClick = { onDropOne(chosen.itemId) },
                                                modifier = Modifier
                                                    .width(42.dp)
                                                    .height(19.dp)
                                                    .testTag("inventory_drop_button"),
                                            ) {
                                                Text(
                                                    text = "حذف ۱",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
                                                    color = HealthCrimson,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }

                                // Bottom Capacity Bar + Hand Craft '+' Button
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
                                        text = "$totalBackpackCount/$BACKPACK_CAPACITY",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = IvoryCream,
                                        maxLines = 1,
                                    )
                                    GamePaintedTrackBar(
                                        fraction = (totalBackpackCount.toFloat() / BACKPACK_CAPACITY.toFloat()).coerceIn(0f, 1f),
                                        fillColor = EmeraldGlow,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(11.dp),
                                    )
                                    GameDarkBronzeSlotTile(
                                        selected = true,
                                        onClick = onOpenHandCraft,
                                        modifier = Modifier
                                            .size(25.dp)
                                            .testTag("inventory_open_hand_craft"),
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

                    // Close Button at top outer corner when in 2-panel HUD Bag mode
                    if (!showLootPanel) {
                        GameImageMedallion(
                            drawableRes = R.drawable.ui_hud_medallion_close,
                            contentDescription = "بستن کوله‌پشتی",
                            size = 38.dp,
                            onTap = onClose,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 8.dp, y = (-4).dp)
                                .testTag("inventory_close_button"),
                        )
                    }
                }

                // =========================================================================
                // PANEL 3 (RIGHT): CARCASS LOOT ("لاشه") - ONLY OPEN WITH SICKLE ON CARCASS
                // =========================================================================
                if (showLootPanel && carcassSession != null) {
                    Box(
                        modifier = Modifier.height(panelHeight),
                    ) {
                        GameLootPanelFrame(
                            titleFa = "لاشه",
                            modifier = Modifier
                                .fillMaxHeight()
                                .onGloballyPositioned { coords ->
                                    lootDropBounds = coords.boundsInRoot()
                                }
                                .testTag("inventory_loot_panel"),
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    // Top Carcass Banner Artwork
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .clip(RoundedCornerShape(6.dp)),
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
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                shadow = Shadow(ObsidianForest, Offset(0f, 1.5f), 3f),
                                            ),
                                            color = IvoryCream,
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(horizontal = 6.dp, vertical = 3.dp),
                                        )
                                    }

                                    // 3x3 Carcass Drops Grid (Drag Loot -> Backpack ONLY)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (lootEntries.isEmpty()) {
                                            Text(
                                                text = "همه غنایم برداشته شد",
                                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                                color = EmeraldGlow,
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
                                                                        .weight(1f)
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
                                                                        .weight(1f)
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

                                    // Bottom Loot Action Buttons ("برداشت همه" & "برداشت یکی")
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
                                                    activeLootItemId?.let { id -> onLootOneItem(id, false) }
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

                        // Close Button at top outer corner of Loot Panel in 3-panel mode
                        GameImageMedallion(
                            drawableRes = R.drawable.ui_hud_medallion_close,
                            contentDescription = "بستن لاشه",
                            size = 38.dp,
                            onTap = onClose,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 6.dp, y = (-2).dp)
                                .testTag("inventory_close_button"),
                        )
                    }
                }
            }

            // Floating Dragged Item Ghost following finger smoothly across panels
            activeDrag?.let { drag ->
                val density = LocalDensity.current
                val ghostHalfPx = with(density) { 22.dp.toPx() }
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
                        .size(44.dp),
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

fun durabilityColor(durability: Long, maxDurability: Long): Color {
    if (durability <= 0L) return HealthCrimson
    val frac = durability.toFloat() / maxDurability.coerceAtLeast(1L).toFloat()
    return when {
        frac <= 0.25f -> HealthCrimson
        frac <= 0.55f -> OilGold
        else -> EmeraldGlow
    }
}
