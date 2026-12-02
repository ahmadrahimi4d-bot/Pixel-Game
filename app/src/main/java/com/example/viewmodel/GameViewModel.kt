package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.GameRepository
import com.example.data.InventoryEntryDoc
import com.example.data.PlayerProfileDoc
import com.example.game.StoryCatalog
import com.example.scene3d.ForestLandmarkId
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
)

data class HudWeaponSlot(
    val index: Int,
    val weaponId: String,
    val titleFa: String,
    val unlocked: Boolean,
)

data class HudPreviewState(
    val selectedWeaponSlot: Int = 0,
    val dashCooldownProgress: Float = 0f,
    val dashTriggerSeq: Int = 0,
    val attackTriggerSeq: Int = 0,
    val attackIsHeavy: Boolean = false,
    val pickupTriggerSeq: Int = 0,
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

    val weaponSlots = listOf(
        HudWeaponSlot(0, "FIST", "مشت", unlocked = true),
        HudWeaponSlot(1, "CLUB", "چماق", unlocked = true),
        HudWeaponSlot(2, "LOCKED", "قفل", unlocked = false),
    )

    private val _showMainMenu = MutableStateFlow(true)
    val showMainMenu: StateFlow<Boolean> = _showMainMenu.asStateFlow()

    private val _uiSettings = MutableStateFlow(
        GameUiSettings(
            hapticsEnabled = repository.loadHapticsEnabled(),
            ambientParticles = repository.loadAmbientParticles(),
            hudOpacity = repository.loadHudOpacity(),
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
                val savedSlot = weaponSlots.firstOrNull { it.unlocked && it.weaponId == safe.activeWeapon }?.index ?: 0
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
        val clamped = next.copy(hudOpacity = next.hudOpacity.coerceIn(0.45f, 1.0f))
        _uiSettings.value = clamped
        repository.saveUiPreferences(
            hapticsEnabled = clamped.hapticsEnabled,
            ambientParticles = clamped.ambientParticles,
            hudOpacity = clamped.hudOpacity,
        )
    }

    fun setJoystickVector(dx: Float, dy: Float) {
        _hudState.value = _hudState.value.copy(joystickX = dx, joystickY = dy)
    }

    fun updateWorldSnapshot(snapshot: WorldHudSnapshot) {
        _worldSnapshot.value = snapshot
    }

    fun recordGatherReward(itemDeltas: Map<String, Long>, xpGain: Long) {
        if (itemDeltas.isEmpty() && xpGain <= 0L) return
        viewModelScope.launch {
            repository.awardGatherAndXp(itemDeltas = itemDeltas, xpGain = xpGain)
        }
    }

    fun interactWithNearbyLandmark() {
        val landmark = _worldSnapshot.value.nearbyLandmark ?: return
        if (landmark == ForestLandmarkId.HOHO_ROCK) {
            _hohoDialogueIndex.value = 0
            _showHohoDialogue.value = true
        } else {
            _inspectedLandmark.value = landmark
        }
    }

    fun dismissLandmarkInspect() {
        _inspectedLandmark.value = null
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
