package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.GameRepository
import com.example.data.InventoryEntryDoc
import com.example.data.PlayerProfileDoc
import com.example.game.CraftingRecipeDef
import com.example.game.GameItemCatalog
import com.example.game.HohoQuestCatalog
import com.example.game.MissionDef
import com.example.game.MissionRewardKind
import com.example.game.ShopOfferDef
import com.example.game.StoryCatalog
import com.example.scene3d.ForestLandmarkId
import com.example.scene3d.ToolCombatSnapshot
import com.example.scene3d.WorldHudSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class GameUiSettings(
    val hapticsEnabled: Boolean = true,
    val ambientParticles: Boolean = true,
    val hudOpacity: Float = 0.92f,
    val timeOfDayOverrideHours: Float? = null,
)

data class HudWeaponSlot(
    val index: Int,
    val weaponId: String,
    val itemId: String?,
    val titleFa: String,
    val unlocked: Boolean,
    val durability: Long = -1L,
    val maxDurability: Long = 0L,
)

data class CarcassLootSession(
    val carcassId: String,
    val speciesTitleFa: String,
    val drops: Map<String, Long>,
)

data class CarcassSyncCommand(
    val carcassId: String,
    val remainingDrops: Map<String, Long>,
    val seq: Int,
)

data class HudPreviewState(
    val selectedWeaponSlot: Int = 0,
    val dashCooldownProgress: Float = 0f,
    val dashTriggerSeq: Int = 0,
    val attackTriggerSeq: Int = 0,
    val attackIsHeavy: Boolean = false,
    val pickupTriggerSeq: Int = 0,
    val placeTrapTriggerSeq: Int = 0,
    val openCarcassTriggerSeq: Int = 0,
    val shielding: Boolean = false,
    val beltLampActive: Boolean = false,
    val joystickX: Float = 0f,
    val joystickY: Float = 0f,
    val feedbackMessage: String? = null,
)

class GameViewModel(
    private val userId: String,
    private val displayName: String,
    private val repository: GameRepository,
) : ViewModel() {

    private val _showMainMenu = MutableStateFlow(true)
    val showMainMenu: StateFlow<Boolean> = _showMainMenu.asStateFlow()

    private val _uiSettings = MutableStateFlow(
        GameUiSettings(
            hapticsEnabled = repository.loadHapticsEnabled(),
            ambientParticles = repository.loadAmbientParticles(),
            hudOpacity = repository.loadHudOpacity(),
            timeOfDayOverrideHours = repository.loadTempTimeOverrideHours(),
        )
    )
    val uiSettings: StateFlow<GameUiSettings> = _uiSettings.asStateFlow()

    private val _hudState = MutableStateFlow(HudPreviewState())
    val hudState: StateFlow<HudPreviewState> = _hudState.asStateFlow()

    private val _worldSnapshot = MutableStateFlow(WorldHudSnapshot())
    val worldSnapshot: StateFlow<WorldHudSnapshot> = _worldSnapshot.asStateFlow()

    private val _showHohoDialogue = MutableStateFlow(false)
    val showHohoDialogue: StateFlow<Boolean> = _showHohoDialogue.asStateFlow()

    private val _hohoDialogueIndex = MutableStateFlow(0)
    val hohoDialogueIndex: StateFlow<Int> = _hohoDialogueIndex.asStateFlow()

    private val _inspectedLandmark = MutableStateFlow<ForestLandmarkId?>(null)
    val inspectedLandmark: StateFlow<ForestLandmarkId?> = _inspectedLandmark.asStateFlow()

    private val _showInventoryModal = MutableStateFlow(false)
    val showInventoryModal: StateFlow<Boolean> = _showInventoryModal.asStateFlow()

    private val _carcassLootSession = MutableStateFlow<CarcassLootSession?>(null)
    val carcassLootSession: StateFlow<CarcassLootSession?> = _carcassLootSession.asStateFlow()

    private val _carcassSyncCommand = MutableStateFlow<CarcassSyncCommand?>(null)
    val carcassSyncCommand: StateFlow<CarcassSyncCommand?> = _carcassSyncCommand.asStateFlow()

    private val _showWorkshopModal = MutableStateFlow(false)
    val showWorkshopModal: StateFlow<Boolean> = _showWorkshopModal.asStateFlow()

    private val _workshopHandCraftOnly = MutableStateFlow(false)
    val workshopHandCraftOnly: StateFlow<Boolean> = _workshopHandCraftOnly.asStateFlow()

    private var syncCommandSeq = 0

    private var syncedInitialProfileWeapon = false
    private var bannerJob: Job? = null
    private var dashJob: Job? = null

    val inventory: StateFlow<List<InventoryEntryDoc>> = repository.observeInventory(userId)
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val uiState: StateFlow<UiState<PlayerProfileDoc>> = flow<UiState<PlayerProfileDoc>> {
        repository.observeProfile(userId).collect { profile ->
            val safe = profile ?: PlayerProfileDoc(id = userId, userId = userId, displayName = displayName)
            if (!syncedInitialProfileWeapon) {
                syncedInitialProfileWeapon = true
                val savedSlot = when (safe.activeWeapon) {
                    "CLUB", "WEAPON" -> 1
                    "TOOL" -> if (safe.equippedToolId.isNotBlank()) 2 else 0
                    else -> 0
                }
                _hudState.value = _hudState.value.copy(
                    selectedWeaponSlot = savedSlot,
                    beltLampActive = safe.beltLampActive,
                )
            }
            emit(UiState.Success(safe))
        }
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error(firestoreError?.localizedMessage ?: error.localizedMessage ?: "خطا در بارگذاری اطلاعات"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Loading,
        )

    val weaponSlots: StateFlow<List<HudWeaponSlot>> = combine(uiState, inventory) { state, inv ->
        val profile = (state as? UiState.Success)?.data
        val invMap = inv.associateBy { it.itemId }

        val eqWeaponId = profile?.equippedWeaponId?.takeIf { it.isNotBlank() && invMap.containsKey(it) }
            ?: listOf("stone_spear", "wooden_club").firstOrNull { invMap.containsKey(it) }
        val weaponEntry = eqWeaponId?.let { invMap[it] }
        val weaponDef = eqWeaponId?.let { GameItemCatalog.getItem(it) }

        val eqToolId = profile?.equippedToolId?.takeIf { it.isNotBlank() && invMap.containsKey(it) }
            ?: listOf("stone_axe", "stone_pickaxe", "stone_shovel", "stone_sickle").firstOrNull { invMap.containsKey(it) }
        val toolEntry = eqToolId?.let { invMap[it] }
        val toolDef = eqToolId?.let { GameItemCatalog.getItem(it) }

        listOf(
            HudWeaponSlot(
                index = 0,
                weaponId = "FIST",
                itemId = null,
                titleFa = "مشت",
                unlocked = true,
            ),
            HudWeaponSlot(
                index = 1,
                weaponId = "CLUB",
                itemId = weaponDef?.id,
                titleFa = weaponDef?.titleFa ?: "سلاح",
                unlocked = weaponEntry != null && weaponEntry.quantity > 0L,
                durability = weaponEntry?.durability ?: -1L,
                maxDurability = weaponDef?.maxDurability ?: 0L,
            ),
            HudWeaponSlot(
                index = 2,
                weaponId = "TOOL",
                itemId = toolDef?.id,
                titleFa = toolDef?.titleFa ?: "ابزار",
                unlocked = toolEntry != null && toolEntry.quantity > 0L,
                durability = toolEntry?.durability ?: -1L,
                maxDurability = toolDef?.maxDurability ?: 0L,
            ),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = listOf(
            HudWeaponSlot(0, "FIST", null, "مشت", unlocked = true),
            HudWeaponSlot(1, "CLUB", "wooden_club", "چماق چوبی", unlocked = true, durability = 60L, maxDurability = 60L),
            HudWeaponSlot(2, "TOOL", null, "ابزار", unlocked = false),
        ),
    )

    val toolCombatState: StateFlow<ToolCombatSnapshot> = combine(uiState, inventory) { state, inv ->
        val profile = (state as? UiState.Success)?.data
        val invMap = inv.associateBy { it.itemId }
        fun dur(id: String): Long = invMap[id]?.takeIf { it.quantity > 0L }?.durability ?: -1L
        ToolCombatSnapshot(
            equippedWeaponId = profile?.equippedWeaponId ?: "wooden_club",
            equippedToolId = profile?.equippedToolId ?: "",
            axeDurability = dur("stone_axe"),
            pickaxeDurability = dur("stone_pickaxe"),
            shovelDurability = dur("stone_shovel"),
            sickleDurability = dur("stone_sickle"),
            clubDurability = dur("wooden_club"),
            spearDurability = dur("stone_spear"),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ToolCombatSnapshot(),
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialProfile(displayName)
        }
    }

    fun enterGameFromMenu() {
        _showMainMenu.value = false
    }

    fun returnToMainMenu() {
        _showHohoDialogue.value = false
        _inspectedLandmark.value = null
        _showInventoryModal.value = false
        _carcassLootSession.value = null
        _showWorkshopModal.value = false
        _showMainMenu.value = true
    }

    fun markPrologueSeen() {
        viewModelScope.launch {
            repository.updateProfile(mapOf("prologueSeen" to true))
        }
    }

    fun replayPrologue() {
        viewModelScope.launch {
            repository.updateProfile(mapOf("prologueSeen" to false))
            _showMainMenu.value = false
        }
    }

    fun updateUiSettings(next: GameUiSettings) {
        val clamped = next.copy(
            hudOpacity = next.hudOpacity.coerceIn(0.45f, 1.0f),
            timeOfDayOverrideHours = next.timeOfDayOverrideHours?.coerceIn(0f, 23.95f),
        )
        _uiSettings.value = clamped
        repository.saveUiPreferences(
            hapticsEnabled = clamped.hapticsEnabled,
            ambientParticles = clamped.ambientParticles,
            hudOpacity = clamped.hudOpacity,
            timeOfDayOverrideHours = clamped.timeOfDayOverrideHours,
        )
    }

    fun setJoystickVector(dx: Float, dy: Float) {
        _hudState.value = _hudState.value.copy(joystickX = dx, joystickY = dy)
    }

    fun updateWorldSnapshot(snapshot: WorldHudSnapshot) {
        _worldSnapshot.value = snapshot
    }

    fun recordGatherReward(
        itemDeltas: Map<String, Long>,
        xpGain: Long,
        durabilityUsed: Map<String, Long> = emptyMap(),
        smallPreyDelta: Long = 0L,
        predatorsDelta: Long = 0L,
        carcassesSkinnedDelta: Long = 0L,
        playerDamageTaken: Double = 0.0,
    ) {
        viewModelScope.launch {
            if (itemDeltas.isNotEmpty() || xpGain > 0L) {
                repository.awardGatherAndXp(itemDeltas = itemDeltas, xpGain = xpGain)
            }
            durabilityUsed.forEach { (itemId, amount) ->
                repository.consumeToolDurability(itemId = itemId, amount = amount)
            }
            if (smallPreyDelta > 0L || predatorsDelta > 0L || carcassesSkinnedDelta > 0L) {
                repository.recordHuntStats(
                    smallPreyDelta = smallPreyDelta,
                    predatorsDelta = predatorsDelta,
                    carcassesSkinnedDelta = carcassesSkinnedDelta,
                )
            }
            if (playerDamageTaken > 0.0) {
                val revived = repository.applyPlayerCombatDamage(playerDamageTaken)
                if (revived) {
                    postHudFeedback("جان پیکسل تمام شد! بازیابی خودکار کنار کپسول فرود.")
                }
            }
        }
    }

    fun deployRopeTrap() {
        viewModelScope.launch {
            val res = repository.consumeRopeTrapForDeploy()
            if (res.isSuccess) {
                _showInventoryModal.value = false
                _hudState.value = _hudState.value.copy(
                    placeTrapTriggerSeq = _hudState.value.placeTrapTriggerSeq + 1,
                )
                postHudFeedback("تله ریسمانی روی زمین کار گذاشته شد!")
            } else {
                postHudFeedback(res.exceptionOrNull()?.localizedMessage ?: "تله ریسمانی ندارید")
            }
        }
    }

    fun claimHohoQuest(questId: String) {
        val quest = HohoQuestCatalog.quests.firstOrNull { it.id == questId } ?: return
        viewModelScope.launch {
            val res = repository.claimHohoQuest(quest)
            if (res.isSuccess) {
                postHudFeedback("+${quest.coinReward} سکه و +${quest.xpReward} XP دریافت شد!")
            } else {
                postHudFeedback(res.exceptionOrNull()?.localizedMessage ?: "خطا در دریافت پاداش")
            }
        }
    }

    fun setTrackedMission(missionId: String) {
        viewModelScope.launch {
            repository.updateProfile(mapOf("trackedMissionId" to missionId))
        }
    }

    fun claimMissionReward(mission: MissionDef) {
        viewModelScope.launch {
            val res = repository.claimMissionReward(mission)
            if (res.isSuccess) {
                val parts = buildList {
                    val coins = mission.rewards.filter { it.kind == MissionRewardKind.COINS }.sumOf { it.amount }
                    val xp = mission.rewards.filter { it.kind == MissionRewardKind.XP }.sumOf { it.amount }
                    val items = mission.rewards.filter { it.kind == MissionRewardKind.ITEM }
                    if (coins > 0L) add("+$coins سکه")
                    if (xp > 0L) add("+$xp XP")
                    items.forEach { add("${it.amount} ${it.labelFa}") }
                }
                val summary = if (parts.isEmpty()) "پاداش دریافت شد!" else "${parts.joinToString(" و ")} دریافت شد!"
                postHudFeedback(summary)
            } else {
                postHudFeedback(res.exceptionOrNull()?.localizedMessage ?: "خطا در دریافت پاداش")
            }
        }
    }

    fun purchaseShopOffer(offer: ShopOfferDef) {
        viewModelScope.launch {
            val res = repository.purchaseShopOffer(offer)
            if (res.isSuccess) {
                postHudFeedback(res.getOrNull() ?: "خرید انجام شد")
            } else {
                postHudFeedback(res.exceptionOrNull()?.localizedMessage ?: "امکان خرید وجود ندارد")
            }
        }
    }

    fun interactWithNearbyLandmark() {
        val landmark = _worldSnapshot.value.nearbyLandmark ?: return
        when (landmark) {
            ForestLandmarkId.HOHO_ROCK -> {
                _hohoDialogueIndex.value = 0
                _showHohoDialogue.value = true
            }
            ForestLandmarkId.RUINED_WORKSHOP -> {
                _workshopHandCraftOnly.value = false
                _showWorkshopModal.value = true
            }
            else -> {
                _inspectedLandmark.value = landmark
            }
        }
    }

    fun dismissLandmarkInspect() {
        _inspectedLandmark.value = null
    }

    fun openInventory() {
        _carcassLootSession.value = null
        _showWorkshopModal.value = false
        _showInventoryModal.value = true
    }

    fun openCarcassLoot(carcassId: String, speciesTitleFa: String, drops: Map<String, Long>) {
        val clean = drops.filterValues { it > 0L }
        if (clean.isEmpty()) return
        _carcassLootSession.value = CarcassLootSession(
            carcassId = carcassId,
            speciesTitleFa = speciesTitleFa,
            drops = clean,
        )
        _showWorkshopModal.value = false
        _showInventoryModal.value = true
    }

    fun dismissInventory() {
        _showInventoryModal.value = false
        _carcassLootSession.value = null
    }

    fun triggerOpenNearbyCarcass() {
        _hudState.value = _hudState.value.copy(
            openCarcassTriggerSeq = _hudState.value.openCarcassTriggerSeq + 1,
        )
    }

    fun openWorkshop(handCraftOnly: Boolean = false) {
        _showInventoryModal.value = false
        _carcassLootSession.value = null
        _workshopHandCraftOnly.value = handCraftOnly
        _showWorkshopModal.value = true
    }

    fun dismissWorkshop() {
        _showWorkshopModal.value = false
    }

    fun slotEquipmentItem(itemId: String, targetWeaponSlot: Int? = null) {
        val def = GameItemCatalog.getItem(itemId) ?: return
        viewModelScope.launch {
            val res = repository.slotEquipmentItem(itemId, targetWeaponSlot)
            if (res.isSuccess) {
                val targetSlot = if (def.isWeapon) 1 else 2
                _hudState.value = _hudState.value.copy(selectedWeaponSlot = targetSlot)
                repository.updateProfile(
                    mapOf("activeWeapon" to if (def.isWeapon) "CLUB" else "TOOL")
                )
            } else {
                postHudFeedback(res.exceptionOrNull()?.localizedMessage ?: "امکان تجهیز نیست")
            }
        }
    }

    fun unslotEquipmentItem(itemId: String, targetBackpackSlot: Int? = null) {
        viewModelScope.launch {
            repository.unslotEquipmentItem(itemId, targetBackpackSlot)
        }
    }

    fun moveBackpackItem(itemId: String, targetSlotIndex: Int) {
        viewModelScope.launch {
            repository.moveBackpackItem(itemId, targetSlotIndex)
        }
    }

    fun expandBackpackCapacity() {
        viewModelScope.launch {
            val res = repository.expandBackpackCapacity()
            if (res.isSuccess) {
                val nextCap = res.getOrNull() ?: GameRepository.BASE_BACKPACK_CAPACITY
                postHudFeedback("ظرفیت کوله‌پشتی به $nextCap خانه افزایش یافت")
            } else {
                postHudFeedback(res.exceptionOrNull()?.localizedMessage ?: "سکه کافی نیست")
            }
        }
    }

    fun renamePlayer(newName: String) {
        viewModelScope.launch {
            val res = repository.renamePlayer(newName)
            if (res.isSuccess) {
                postHudFeedback("نام بازیکن به «${res.getOrNull()}» تغییر یافت")
            } else {
                postHudFeedback(res.exceptionOrNull()?.localizedMessage ?: "خطا در تغییر نام")
            }
        }
    }

    fun sortBackpackInventory() {
        viewModelScope.launch {
            repository.sortBackpackInventory()
            postHudFeedback("کوله‌پشتی مرتب شد")
        }
    }

    fun splitBackpackSlot(entryId: String) {
        viewModelScope.launch {
            val res = repository.splitInventoryEntry(entryId)
            if (res.isSuccess) {
                postHudFeedback("آیتم به دو بخش تقسیم شد")
            } else {
                postHudFeedback(res.exceptionOrNull()?.localizedMessage ?: "امکان تقسیم وجود ندارد")
            }
        }
    }

    fun deleteBackpackEntry(entryId: String) {
        viewModelScope.launch {
            val res = repository.deleteInventoryEntry(entryId)
            if (res.isSuccess) {
                postHudFeedback("«${res.getOrNull()}» حذف شد")
            } else {
                postHudFeedback(res.exceptionOrNull()?.localizedMessage ?: "آیتمی انتخاب نشده است")
            }
        }
    }

    fun useBackpackEntry(entryId: String) {
        viewModelScope.launch {
            val res = repository.useInventoryEntry(entryId)
            if (res.isSuccess) {
                postHudFeedback(res.getOrNull() ?: "استفاده شد")
            } else {
                postHudFeedback(res.exceptionOrNull()?.localizedMessage ?: "امکان استفاده نیست")
            }
        }
    }

    fun equipItem(itemId: String) {
        slotEquipmentItem(itemId, targetWeaponSlot = null)
    }

    fun lootCarcassItem(itemId: String, takeAllStack: Boolean, targetBackpackSlot: Int? = null) {
        val session = _carcassLootSession.value ?: return
        val available = session.drops[itemId] ?: 0L
        if (available <= 0L) return
        val takeQty = if (takeAllStack) available else 1L

        val nextDrops = LinkedHashMap(session.drops)
        val remaining = (available - takeQty).coerceAtLeast(0L)
        if (remaining <= 0L) {
            nextDrops.remove(itemId)
        } else {
            nextDrops[itemId] = remaining
        }
        _carcassLootSession.value = session.copy(drops = nextDrops)
        _carcassSyncCommand.value = CarcassSyncCommand(
            carcassId = session.carcassId,
            remainingDrops = nextDrops,
            seq = ++syncCommandSeq,
        )

        val clearedAll = nextDrops.isEmpty()
        viewModelScope.launch {
            repository.awardLootItemToSlot(
                itemId = itemId,
                qty = takeQty,
                xpGain = if (clearedAll) 18L else 0L,
                targetBackpackSlot = targetBackpackSlot,
            )
            if (clearedAll) {
                repository.consumeToolDurability("stone_sickle", 1L)
                repository.recordHuntStats(carcassesSkinnedDelta = 1L)
                postHudFeedback("تمام غنایم لاشه برداشته شد! (+۱۸ XP)")
            }
        }
    }

    fun lootAllCarcass() {
        val session = _carcassLootSession.value ?: return
        val remaining = session.drops.filterValues { it > 0L }
        if (remaining.isEmpty()) return

        _carcassLootSession.value = session.copy(drops = emptyMap())
        _carcassSyncCommand.value = CarcassSyncCommand(
            carcassId = session.carcassId,
            remainingDrops = emptyMap(),
            seq = ++syncCommandSeq,
        )

        viewModelScope.launch {
            repository.awardGatherAndXp(itemDeltas = remaining, xpGain = 18L)
            repository.consumeToolDurability("stone_sickle", 1L)
            repository.recordHuntStats(carcassesSkinnedDelta = 1L)
            postHudFeedback("همه غنایم ${session.speciesTitleFa} به کوله‌پشتی منتقل شد (+۱۸ XP)")
        }
    }

    fun craftRecipe(recipe: CraftingRecipeDef) {
        viewModelScope.launch {
            val res = repository.craftItem(recipe)
            if (res.isSuccess) {
                val outTitle = recipe.displayTitleFa()
                postHudFeedback("ساخته شد: $outTitle ×${recipe.outputQty}")
            } else {
                postHudFeedback(res.exceptionOrNull()?.localizedMessage ?: "مواد کافی نیست")
            }
        }
    }

    fun repairWorkshop() {
        viewModelScope.launch {
            val res = repository.repairWorkshop()
            if (res.isSuccess) {
                postHudFeedback("کارگاه باستانی با موفقیت تعمیر و فعال شد!")
            } else {
                postHudFeedback(res.exceptionOrNull()?.localizedMessage ?: "مواد کافی نیست")
            }
        }
    }

    fun repairTool(itemId: String) {
        viewModelScope.launch {
            val res = repository.repairTool(itemId)
            if (res.isSuccess) {
                postHudFeedback("${GameItemCatalog.titleOf(itemId)} به طور کامل تعمیر شد")
            } else {
                postHudFeedback(res.exceptionOrNull()?.localizedMessage ?: "خطا در تعمیر")
            }
        }
    }

    fun dropOneItem(itemId: String) {
        viewModelScope.launch {
            repository.dropInventoryItem(itemId = itemId, count = 1L)
        }
    }

    fun advanceHohoDialogue() {
        val next = _hohoDialogueIndex.value + 1
        if (next >= StoryCatalog.hohoIntroDialogues.size) {
            _showHohoDialogue.value = false
            _hohoDialogueIndex.value = 0
        } else {
            _hohoDialogueIndex.value = next
        }
    }

    fun dismissHohoDialogue() {
        _showHohoDialogue.value = false
    }

    fun selectWeaponSlot(slot: HudWeaponSlot) {
        if (!slot.unlocked) return
        _hudState.value = _hudState.value.copy(selectedWeaponSlot = slot.index)
        viewModelScope.launch {
            repository.updateProfile(mapOf("activeWeapon" to slot.weaponId))
        }
    }

    fun triggerAttack(isHeavy: Boolean) {
        _hudState.value = _hudState.value.copy(
            attackTriggerSeq = _hudState.value.attackTriggerSeq + 1,
            attackIsHeavy = isHeavy,
        )
    }

    fun triggerPickup() {
        _hudState.value = _hudState.value.copy(
            pickupTriggerSeq = _hudState.value.pickupTriggerSeq + 1,
        )
    }

    fun triggerDash() {
        if (_hudState.value.dashCooldownProgress > 0.01f) return
        _hudState.value = _hudState.value.copy(dashTriggerSeq = _hudState.value.dashTriggerSeq + 1)
        dashJob?.cancel()
        dashJob = viewModelScope.launch {
            val steps = 24
            for (i in steps downTo 0) {
                _hudState.value = _hudState.value.copy(dashCooldownProgress = i / steps.toFloat())
                delay(50L)
            }
        }
    }

    fun setShielding(active: Boolean) {
        _hudState.value = _hudState.value.copy(shielding = active)
    }

    fun toggleBeltLamp() {
        val next = !_hudState.value.beltLampActive
        _hudState.value = _hudState.value.copy(beltLampActive = next)
        viewModelScope.launch {
            repository.updateProfile(mapOf("beltLampActive" to next))
        }
    }

    fun postHudFeedback(message: String) {
        _hudState.value = _hudState.value.copy(feedbackMessage = message)
        bannerJob?.cancel()
        bannerJob = viewModelScope.launch {
            delay(2_200L)
            if (_hudState.value.feedbackMessage == message) {
                _hudState.value = _hudState.value.copy(feedbackMessage = null)
            }
        }
    }

    class Factory(
        private val userId: String,
        private val displayName: String,
        private val repository: GameRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(userId, displayName, repository) as T
        }
    }
}
