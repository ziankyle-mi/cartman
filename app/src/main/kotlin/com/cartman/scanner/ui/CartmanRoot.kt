package com.cartman.scanner.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cartman.scanner.ui.theme.CartmanColors
import kotlinx.coroutines.launch

private enum class RootDestination { ONBOARDING, SCANNER, HISTORY }

private val M3EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)

@Composable
fun CartmanRoot(viewModel: CartmanViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedTripItems by viewModel.selectedTripItems.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current

    // Smooth single-shot entrance animation on app open (M3 Emphasized Decelerate).
    val entranceAlpha = remember { Animatable(0f) }
    val entranceOffsetPx = remember { Animatable(1f) }
    val slideDistancePx = with(LocalDensity.current) { 18.dp.toPx() }

    LaunchedEffect(Unit) {
        launch {
            entranceAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = M3EmphasizedDecelerate),
            )
        }
        launch {
            entranceOffsetPx.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 420, easing = M3EmphasizedDecelerate),
            )
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                UiEvent.HapticConfirm -> haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                UiEvent.HapticReject -> haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    val destination = when {
        state.showOnboarding -> RootDestination.ONBOARDING
        state.showHistory -> RootDestination.HISTORY
        else -> RootDestination.SCANNER
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CartmanColors.BgObsidian)
            .graphicsLayer {
                alpha = entranceAlpha.value
                translationY = entranceOffsetPx.value * slideDistancePx
            },
    ) {
        AnimatedContent(
            targetState = destination,
            transitionSpec = {
                when {
                    targetState == RootDestination.HISTORY ->
                        (slideInHorizontally(tween(280, easing = M3EmphasizedDecelerate)) { it / 5 } + fadeIn(tween(220))) togetherWith
                            fadeOut(tween(180))
                    initialState == RootDestination.HISTORY ->
                        fadeIn(tween(220)) togetherWith
                            (slideOutHorizontally(tween(260, easing = M3EmphasizedDecelerate)) { it / 5 } + fadeOut(tween(180)))
                    else ->
                        fadeIn(tween(260, easing = M3EmphasizedDecelerate)) togetherWith fadeOut(tween(180))
                }
            },
            label = "RootDestination",
        ) { target ->
            when (target) {
                RootDestination.ONBOARDING -> {
                    OnboardingScreen(
                        initialCurrency = state.currencySymbol,
                        onFinish = viewModel::completeOnboarding,
                    )
                }

                RootDestination.HISTORY -> {
                    BackHandler(onBack = viewModel::closeHistory)
                    TripHistoryScreen(
                        trips = state.completedTrips,
                        selectedTrip = state.selectedHistoryTrip,
                        selectedTripItems = selectedTripItems,
                        currencySymbol = state.currencySymbol,
                        onCycleCurrency = { viewModel.setCurrencySymbol(nextCurrency(state.currencySymbol)) },
                        onSelectTrip = viewModel::selectHistoryTrip,
                        onDismissTripDetail = viewModel::dismissHistoryTripDetail,
                        onDeleteTrip = viewModel::deleteHistoryTrip,
                        onBack = viewModel::closeHistory,
                    )
                }

                RootDestination.SCANNER -> {
                    ScannerScreen(
                        state = state,
                        onOcrResult = viewModel::onOcrFrameResult,
                        onAddLocked = viewModel::addLockedPrice,
                        onDecrementQty = viewModel::decrementPendingQty,
                        onIncrementQty = viewModel::incrementPendingQty,
                        onToggleTorch = viewModel::toggleTorch,
                        onOpenCart = viewModel::openCartSheet,
                        onOpenManual = viewModel::openManualSheet,
                        onOpenHistory = viewModel::openHistory,
                        onToastPlusOne = viewModel::incrementLastAddedToastItem,
                        onToastUndo = viewModel::undoToastAction,
                    )
                }
            }
        }

        if (destination == RootDestination.SCANNER && state.showCartSheet) {
            ActiveCartSheet(
                trip = state.activeTrip,
                items = state.activeItems,
                runningTotalCents = state.runningTotalCents,
                itemCount = state.activeItemCount,
                currencySymbol = state.currencySymbol,
                deletedToast = state.toast as? ToastState.ItemDeleted,
                onUndoDelete = viewModel::undoToastAction,
                onUpdateQuantity = viewModel::updateCartItemQuantity,
                onRemoveItem = viewModel::removeCartItem,
                onUpdateBudget = viewModel::updateBudgetCap,
                onUpdateTitle = viewModel::updateActiveTripTitle,
                onOpenManualFromEmpty = { viewModel.openManualSheet(false) },
                onFinishTrip = viewModel::finishActiveTrip,
                onDismiss = viewModel::closeCartSheet,
            )
        }

        if (destination == RootDestination.SCANNER && state.showManualSheet) {
            ManualPriceSheet(
                currencySymbol = state.currencySymbol,
                rawInput = state.manualInputRaw,
                quantity = state.manualQuantity,
                note = state.manualNote,
                onKeyPress = viewModel::onKeypadPress,
                onDecrementQty = viewModel::decrementManualQty,
                onIncrementQty = viewModel::incrementManualQty,
                onNoteChange = viewModel::onManualNoteChange,
                onConfirm = viewModel::confirmManualEntry,
                onDismiss = viewModel::closeManualSheet,
            )
        }
    }
}
