package com.cartman.scanner.ui

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cartman.scanner.data.CartItemEntity
import com.cartman.scanner.data.CartRepository
import com.cartman.scanner.data.MoneyFormatter
import com.cartman.scanner.data.PreferencesStore
import com.cartman.scanner.data.TripEntity
import com.cartman.scanner.data.TripSummary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ReticleState { SEARCHING, LOCKED, LOW_LIGHT }

sealed interface ToastState {
    data class ItemAdded(
        val itemId: Long,
        val unitPriceCents: Long,
        val quantity: Int,
    ) : ToastState

    data class ItemDeleted(
        val item: CartItemEntity,
    ) : ToastState

    data class Info(val message: String) : ToastState
}

sealed interface UiEvent {
    data object HapticConfirm : UiEvent
    data object HapticReject : UiEvent
}

data class CartmanUiState(
    val showOnboarding: Boolean = false,
    val currencySymbol: String = "₱",
    val activeTrip: TripEntity? = null,
    val activeItems: List<CartItemEntity> = emptyList(),
    val runningTotalCents: Long = 0L,
    val activeItemCount: Int = 0,
    val completedTrips: List<TripSummary> = emptyList(),
    val lockedPriceCents: Long? = null,
    val reticleState: ReticleState = ReticleState.SEARCHING,
    val pendingQuantity: Int = 1,
    val isTorchOn: Boolean = false,
    val showCartSheet: Boolean = false,
    val showManualSheet: Boolean = false,
    val manualInputRaw: String = "",
    val manualQuantity: Int = 1,
    val manualNote: String = "",
    val showHistory: Boolean = false,
    val selectedHistoryTrip: TripSummary? = null,
    val toast: ToastState? = null,
) {
    val isCameraAnalysisPaused: Boolean
        get() = showOnboarding || showCartSheet || showManualSheet || showHistory

    val budgetProgress: Float?
        get() {
            val budget = activeTrip?.budgetCents ?: return null
            if (budget <= 0L) return null
            return runningTotalCents.toFloat() / budget.toFloat()
        }
}

class CartmanViewModel(
    private val repository: CartRepository,
    private val preferences: PreferencesStore,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {

    private data class LocalUiState(
        val showOnboarding: Boolean,
        val currencySymbol: String,
        val lockedPriceCents: Long? = null,
        val isLowLight: Boolean = false,
        val pendingQuantity: Int = 1,
        val isTorchOn: Boolean = false,
        val showCartSheet: Boolean = false,
        val showManualSheet: Boolean = false,
        val manualInputRaw: String = "",
        val manualQuantity: Int = 1,
        val manualNote: String = "",
        val showHistory: Boolean = false,
        val selectedHistoryTrip: TripSummary? = null,
        val toast: ToastState? = null,
    )

    private val local = MutableStateFlow(
        LocalUiState(
            showOnboarding = !preferences.onboardingCompleted,
            currencySymbol = preferences.currencySymbol,
        )
    )

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private var lastAddTimestampMs: Long = 0L
    private var toastJob: Job? = null
    private var pendingDeletedThumbPath: String? = null

    private val _selectedTripItems = MutableStateFlow<List<CartItemEntity>>(emptyList())
    val selectedTripItems: StateFlow<List<CartItemEntity>> = _selectedTripItems.asStateFlow()
    private var selectedTripJob: Job? = null

    val uiState: StateFlow<CartmanUiState> = combine(
        local,
        repository.activeTrip,
        repository.activeItems,
        repository.runningTotalCents,
        repository.activeItemCount,
    ) { loc, trip, items, total, count ->
        val reticle = when {
            loc.lockedPriceCents != null -> ReticleState.LOCKED
            loc.isLowLight && !loc.isTorchOn -> ReticleState.LOW_LIGHT
            else -> ReticleState.SEARCHING
        }
        CartmanUiState(
            showOnboarding = loc.showOnboarding,
            currencySymbol = loc.currencySymbol,
            activeTrip = trip,
            activeItems = items,
            runningTotalCents = total,
            activeItemCount = count,
            lockedPriceCents = loc.lockedPriceCents,
            reticleState = reticle,
            pendingQuantity = loc.pendingQuantity,
            isTorchOn = loc.isTorchOn,
            showCartSheet = loc.showCartSheet,
            showManualSheet = loc.showManualSheet,
            manualInputRaw = loc.manualInputRaw,
            manualQuantity = loc.manualQuantity,
            manualNote = loc.manualNote,
            showHistory = loc.showHistory,
            selectedHistoryTrip = loc.selectedHistoryTrip,
            toast = loc.toast,
        )
    }.combine(repository.completedTrips) { state, history ->
        state.copy(completedTrips = history)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CartmanUiState(
            showOnboarding = !preferences.onboardingCompleted,
            currencySymbol = preferences.currencySymbol,
        ),
    )

    fun completeOnboarding(currency: String, initialBudgetCents: Long? = null) {
        preferences.currencySymbol = currency
        preferences.onboardingCompleted = true
        local.update { it.copy(showOnboarding = false, currencySymbol = currency) }
        if (initialBudgetCents != null && initialBudgetCents > 0L) {
            viewModelScope.launch { repository.setActiveBudget(initialBudgetCents) }
        }
    }

    fun setCurrencySymbol(symbol: String) {
        preferences.currencySymbol = symbol
        local.update { it.copy(currencySymbol = symbol) }
    }

    fun onOcrFrameResult(lockedPriceCents: Long?, isLowLight: Boolean) {
        local.update { state ->
            if (state.lockedPriceCents == lockedPriceCents && state.isLowLight == isLowLight) {
                state
            } else {
                state.copy(
                    lockedPriceCents = lockedPriceCents,
                    isLowLight = isLowLight,
                )
            }
        }
    }

    fun incrementPendingQty() {
        local.update { it.copy(pendingQuantity = (it.pendingQuantity + 1).coerceAtMost(99)) }
    }

    fun decrementPendingQty() {
        local.update { it.copy(pendingQuantity = (it.pendingQuantity - 1).coerceAtLeast(1)) }
    }

    fun toggleTorch() {
        local.update { it.copy(isTorchOn = !it.isTorchOn) }
    }

    fun addLockedPrice(thumbnail: Bitmap?) {
        val now = nowMs()
        if (now - lastAddTimestampMs < ADD_DEBOUNCE_MS) return
        val current = local.value
        val cents = current.lockedPriceCents
        if (cents == null || cents <= 0L) {
            _events.tryEmit(UiEvent.HapticReject)
            return
        }
        lastAddTimestampMs = now
        val qty = current.pendingQuantity.coerceAtLeast(1)
        viewModelScope.launch {
            val inserted = repository.addItem(
                unitPriceCents = cents,
                quantity = qty,
                thumbnail = thumbnail,
            )
            local.update { it.copy(pendingQuantity = 1) }
            _events.tryEmit(UiEvent.HapticConfirm)
            showToast(
                ToastState.ItemAdded(
                    itemId = inserted.id,
                    unitPriceCents = inserted.unitPriceCents,
                    quantity = inserted.quantity,
                )
            )
        }
    }

    fun incrementLastAddedToastItem() {
        val currentToast = local.value.toast as? ToastState.ItemAdded ?: return
        viewModelScope.launch {
            val updated = repository.incrementItem(currentToast.itemId, delta = 1) ?: return@launch
            _events.tryEmit(UiEvent.HapticConfirm)
            showToast(
                ToastState.ItemAdded(
                    itemId = updated.id,
                    unitPriceCents = updated.unitPriceCents,
                    quantity = updated.quantity,
                )
            )
        }
    }

    fun undoToastAction() {
        val currentToast = local.value.toast ?: return
        toastJob?.cancel()
        local.update { it.copy(toast = null) }
        viewModelScope.launch {
            when (currentToast) {
                is ToastState.ItemAdded -> {
                    val deleted = repository.deleteItemRowOnly(currentToast.itemId)
                    repository.deleteThumbnailFile(deleted?.cropImagePath)
                }
                is ToastState.ItemDeleted -> {
                    pendingDeletedThumbPath = null
                    repository.restoreItem(currentToast.item)
                }
                is ToastState.Info -> Unit
            }
        }
    }

    fun openCartSheet() {
        local.update { it.copy(showCartSheet = true, showManualSheet = false) }
    }

    fun closeCartSheet() {
        local.update { it.copy(showCartSheet = false) }
    }

    fun openManualSheet(prefillLockedPrice: Boolean = false) {
        val current = local.value
        val prefill = if (prefillLockedPrice && current.lockedPriceCents != null) {
            val whole = current.lockedPriceCents / 100
            val frac = current.lockedPriceCents % 100
            if (frac == 0L) whole.toString() else "$whole.${frac.toString().padStart(2, '0')}"
        } else {
            ""
        }
        local.update {
            it.copy(
                showManualSheet = true,
                showCartSheet = false,
                manualInputRaw = prefill,
                manualQuantity = current.pendingQuantity,
                manualNote = "",
            )
        }
    }

    fun closeManualSheet() {
        local.update { it.copy(showManualSheet = false) }
    }

    fun onKeypadPress(key: String) {
        local.update { state ->
            val raw = state.manualInputRaw
            val next = when (key) {
                "BACK" -> raw.dropLast(1)
                "." -> if (raw.contains('.')) raw else if (raw.isEmpty()) "0." else "$raw."
                else -> {
                    if (key.length != 1 || !key[0].isDigit()) {
                        raw
                    } else if (raw.contains('.')) {
                        val afterDot = raw.substringAfter('.')
                        if (afterDot.length >= 2) raw else raw + key
                    } else {
                        if (raw == "0") key else if (raw.length >= 6) raw else raw + key
                    }
                }
            }
            state.copy(manualInputRaw = next)
        }
    }

    fun onManualNoteChange(note: String) {
        local.update { it.copy(manualNote = note.take(40)) }
    }

    fun incrementManualQty() {
        local.update { it.copy(manualQuantity = (it.manualQuantity + 1).coerceAtMost(99)) }
    }

    fun decrementManualQty() {
        local.update { it.copy(manualQuantity = (it.manualQuantity - 1).coerceAtLeast(1)) }
    }

    fun confirmManualEntry() {
        val current = local.value
        if (!current.showManualSheet) return
        val now = nowMs()
        if (now - lastAddTimestampMs < ADD_DEBOUNCE_MS) return
        val cents = MoneyFormatter.parseManualInputToCents(current.manualInputRaw)
        if (cents == null) {
            _events.tryEmit(UiEvent.HapticReject)
            return
        }
        lastAddTimestampMs = now
        val qty = current.manualQuantity.coerceAtLeast(1)
        val note = current.manualNote
        local.update {
            it.copy(
                showManualSheet = false,
                manualInputRaw = "",
                manualQuantity = 1,
                manualNote = "",
                pendingQuantity = 1,
            )
        }
        viewModelScope.launch {
            val inserted = repository.addItem(
                unitPriceCents = cents,
                quantity = qty,
                note = note,
                thumbnail = null,
            )
            _events.tryEmit(UiEvent.HapticConfirm)
            showToast(
                ToastState.ItemAdded(
                    itemId = inserted.id,
                    unitPriceCents = inserted.unitPriceCents,
                    quantity = inserted.quantity,
                )
            )
        }
    }

    fun updateCartItemQuantity(item: CartItemEntity, newQuantity: Int) {
        if (newQuantity <= 0) {
            removeCartItem(item)
            return
        }
        viewModelScope.launch {
            repository.setItemQuantity(item.id, newQuantity.coerceAtMost(99))
        }
    }

    fun removeCartItem(item: CartItemEntity) {
        viewModelScope.launch {
            flushPendingDeletedThumb()
            val deleted = repository.deleteItemRowOnly(item.id) ?: return@launch
            pendingDeletedThumbPath = deleted.cropImagePath
            showToast(ToastState.ItemDeleted(deleted))
        }
    }

    fun updateBudgetCap(budgetCents: Long?) {
        viewModelScope.launch {
            repository.setActiveBudget(budgetCents)
        }
    }

    fun updateActiveTripTitle(title: String) {
        viewModelScope.launch {
            repository.updateActiveTitle(title)
        }
    }

    fun finishActiveTrip() {
        if (!local.value.showCartSheet) return
        local.update { it.copy(showCartSheet = false, lockedPriceCents = null) }
        viewModelScope.launch {
            flushPendingDeletedThumb()
            repository.finishActiveTrip()
            _events.tryEmit(UiEvent.HapticConfirm)
            showToast(ToastState.Info("Trip saved to history"))
        }
    }

    fun openHistory() {
        local.update {
            it.copy(
                showHistory = true,
                showCartSheet = false,
                showManualSheet = false,
                lockedPriceCents = null,
                isTorchOn = false,
            )
        }
    }

    fun closeHistory() {
        selectedTripJob?.cancel()
        _selectedTripItems.value = emptyList()
        local.update { it.copy(showHistory = false, selectedHistoryTrip = null) }
    }

    fun selectHistoryTrip(trip: TripSummary) {
        selectedTripJob?.cancel()
        local.update { it.copy(selectedHistoryTrip = trip) }
        selectedTripJob = viewModelScope.launch {
            repository.observeTripItems(trip.id).collect { items ->
                _selectedTripItems.value = items
            }
        }
    }

    fun dismissHistoryTripDetail() {
        selectedTripJob?.cancel()
        _selectedTripItems.value = emptyList()
        local.update { it.copy(selectedHistoryTrip = null) }
    }

    fun deleteHistoryTrip(tripId: Long) {
        viewModelScope.launch {
            repository.deleteTrip(tripId)
            dismissHistoryTripDetail()
        }
    }

    private fun showToast(state: ToastState) {
        toastJob?.cancel()
        local.update { it.copy(toast = state) }
        toastJob = viewModelScope.launch {
            delay(TOAST_DURATION_MS)
            local.update { it.copy(toast = null) }
            flushPendingDeletedThumb()
        }
    }

    private suspend fun flushPendingDeletedThumb() {
        val path = pendingDeletedThumbPath ?: return
        pendingDeletedThumbPath = null
        repository.deleteThumbnailFile(path)
    }

    companion object {
        private const val ADD_DEBOUNCE_MS = 500L
        private const val TOAST_DURATION_MS = 4_000L

        fun factory(
            repository: CartRepository,
            preferences: PreferencesStore,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                CartmanViewModel(repository, preferences) as T
        }
    }
}
