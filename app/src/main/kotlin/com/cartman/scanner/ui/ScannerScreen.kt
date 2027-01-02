package com.cartman.scanner.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cartman.scanner.data.MoneyFormatter
import com.cartman.scanner.ocr.ReticleAnalyzer
import com.cartman.scanner.ocr.ReticleCropMath
import com.cartman.scanner.ui.theme.CartmanColors
import com.cartman.scanner.ui.theme.JetBrainsMono
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

private data class FocusTapPoint(val x: Float, val y: Float, val id: Long)

@Composable
fun ScannerScreen(
    state: CartmanUiState,
    onOcrResult: (Long?, Boolean) -> Unit,
    onAddLocked: (Bitmap?) -> Unit,
    onDecrementQty: () -> Unit,
    onIncrementQty: () -> Unit,
    onToggleTorch: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenManual: (Boolean) -> Unit,
    onOpenHistory: () -> Unit,
    onToastPlusOne: () -> Unit,
    onToastUndo: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = remember(context) { context.findActivity() }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }
    var focusTap by remember { mutableStateOf<FocusTapPoint?>(null) }

    // Re-check camera permission when returning from App Settings
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCameraPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA,
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permanentlyDenied = permissionRequestedOnce && !hasCameraPermission &&
        activity != null &&
        !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        permissionRequestedOnce = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val analyzer = remember {
        ReticleAnalyzer(onResult = onOcrResult)
    }
    LaunchedEffect(state.isCameraAnalysisPaused, hasCameraPermission) {
        analyzer.setPaused(state.isCameraAnalysisPaused || !hasCameraPermission)
    }
    DisposableEffect(analyzer) {
        onDispose { analyzer.close() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CartmanColors.BgObsidian),
    ) {
        // 1. Live CameraX Preview + Optical Reticle OR Permission Fallback
        if (hasCameraPermission) {
            CameraPreviewHost(
                analyzer = analyzer,
                isTorchOn = state.isTorchOn,
                onFocusTap = { x, y -> focusTap = FocusTapPoint(x, y, System.nanoTime()) },
                modifier = Modifier.fillMaxSize(),
            )
            ReticleScrimOverlay(
                reticleState = state.reticleState,
                isScanningActive = !state.isCameraAnalysisPaused,
                modifier = Modifier.fillMaxSize(),
            )
            focusTap?.let { tap ->
                TapToFocusRing(
                    tap = tap,
                    onFinished = {
                        if (focusTap?.id == tap.id) focusTap = null
                    },
                )
            }
        } else {
            CameraPermissionFallback(
                permanentlyDeniedHint = permanentlyDenied,
                onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onOpenSettings = {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    )
                    context.startActivity(intent)
                },
                onManualFallback = { onOpenManual(false) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 260.dp),
            )
        }

        // 2. Top Floating HUD with smooth dark gradient scrim (4.5:1+ contrast)
        TopScannerHud(
            runningTotalCents = state.runningTotalCents,
            itemCount = state.activeItemCount,
            budgetProgress = state.budgetProgress,
            currencySymbol = state.currencySymbol,
            isTorchOn = state.isTorchOn,
            hasCamera = hasCameraPermission,
            onToggleTorch = onToggleTorch,
            onOpenHistory = onOpenHistory,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(),
        )

        // 3. Bottom Stack: Floating 4-second Toast + Sculpted 35% Thumb Control Deck
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) {
            AnimatedVisibility(
                visible = state.toast != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                state.toast?.let { toast ->
                    FloatingActionToast(
                        toast = toast,
                        currencySymbol = state.currencySymbol,
                        onPlusOne = onToastPlusOne,
                        onUndo = onToastUndo,
                    )
                }
            }

            ThumbControlDeck(
                lockedPriceCents = state.lockedPriceCents,
                pendingQuantity = state.pendingQuantity,
                activeItemCount = state.activeItemCount,
                currencySymbol = state.currencySymbol,
                onTagClick = { onOpenManual(state.lockedPriceCents != null) },
                onDecrementQty = onDecrementQty,
                onIncrementQty = onIncrementQty,
                onAddClick = { onAddLocked(analyzer.snapshotThumbnail()) },
                onKeypadClick = { onOpenManual(false) },
                onOpenCart = onOpenCart,
            )
        }
    }
}

@Composable
private fun CameraPreviewHost(
    analyzer: ReticleAnalyzer,
    isTorchOn: Boolean,
    onFocusTap: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    LaunchedEffect(boundCamera, isTorchOn) {
        boundCamera?.cameraControl?.enableTorch(isTorchOn)
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { cameraProviderRef?.unbindAll() }
            boundCamera = null
            analysisExecutor.shutdown()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                    analyzer.updateViewportSize(v.width, v.height)
                }
            }

            previewView.setOnTouchListener { v, event ->
                if (event.action == MotionEvent.ACTION_UP) {
                    onFocusTap(event.x, event.y)
                    val point = previewView.meteringPointFactory.createPoint(event.x, event.y)
                    val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                        .build()
                    boundCamera?.cameraControl?.startFocusAndMetering(action)
                    v.performClick()
                }
                true
            }

            val providerFuture = ProcessCameraProvider.getInstance(ctx)
            providerFuture.addListener(
                {
                    runCatching {
                        val cameraProvider = providerFuture.get()
                        cameraProviderRef = cameraProvider
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also {
                                it.setAnalyzer(analysisExecutor, analyzer)
                            }
                        cameraProvider.unbindAll()
                        boundCamera = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analysis,
                        )
                        boundCamera?.cameraControl?.enableTorch(isTorchOn)
                    }
                },
                ContextCompat.getMainExecutor(ctx),
            )
            previewView
        },
    )
}

@Composable
private fun TapToFocusRing(
    tap: FocusTapPoint,
    onFinished: () -> Unit,
) {
    val scale = remember(tap.id) { Animatable(1.35f) }
    val alpha = remember(tap.id) { Animatable(1f) }
    val ringSizePx = with(LocalDensity.current) { 54.dp.toPx() }

    LaunchedEffect(tap.id) {
        scale.animateTo(1f, animationSpec = tween(220))
        alpha.animateTo(0f, animationSpec = tween(420))
        onFinished()
    }

    Canvas(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (tap.x - ringSizePx / 2f).roundToInt(),
                    y = (tap.y - ringSizePx / 2f).roundToInt(),
                )
            }
            .size(54.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha.value
            },
    ) {
        drawCircle(
            color = CartmanColors.AccentTagYellow,
            style = Stroke(width = 2.dp.toPx()),
        )
        drawCircle(
            color = CartmanColors.AccentTagYellow.copy(alpha = 0.65f),
            radius = 2.5.dp.toPx(),
        )
    }
}

@Composable
private fun ReticleScrimOverlay(
    reticleState: ReticleState,
    isScanningActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val targetColor = when (reticleState) {
        ReticleState.LOCKED -> CartmanColors.SemanticLockGreen
        ReticleState.LOW_LIGHT -> CartmanColors.SemanticAmberWarn
        ReticleState.SEARCHING -> CartmanColors.TextOnDark.copy(alpha = 0.88f)
    }
    val bracketColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(200),
        label = "BracketColor",
    )
    val statusText = when (reticleState) {
        ReticleState.LOCKED -> "Price locked"
        ReticleState.LOW_LIGHT -> "Low light · tap torch"
        ReticleState.SEARCHING -> "Aim at price tag"
    }

    // Functional scan sweep line while actively searching; stops immediately on lock.
    val sweepTransition = rememberInfiniteTransition(label = "ReticleSweep")
    val sweepProgress by sweepTransition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.86f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1650, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "SweepY",
    )

    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val rectWPx = wPx * ReticleCropMath.RETICLE_WIDTH_FRACTION
        val rectHPx = (rectWPx / ReticleCropMath.RETICLE_ASPECT_RATIO)
            .coerceAtMost(hPx * ReticleCropMath.RETICLE_MAX_HEIGHT_FRACTION)
        val topPx = (hPx * ReticleCropMath.RETICLE_CENTER_Y_FRACTION) - rectHPx / 2f
        val pillTopDp = with(density) { (topPx - 40.dp.toPx()).coerceAtLeast(100.dp.toPx()).toDp() }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
        ) {
            val left = (size.width - rectWPx) / 2f
            val reticleRect = Rect(Offset(left, topPx), Size(rectWPx, rectHPx))

            // 65% dark scrim outside reticle (WCAG contrast for overlays)
            drawRect(color = Color.Black.copy(alpha = 0.65f))

            // Clear center window
            drawRoundRect(
                color = Color.Transparent,
                topLeft = reticleRect.topLeft,
                size = reticleRect.size,
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                blendMode = BlendMode.Clear,
            )

            // Crisp optical corner brackets
            val strokePx = 2.5.dp.toPx()
            val arm = 22.dp.toPx()
            val r = reticleRect
            drawLine(bracketColor, Offset(r.left, r.top + arm), Offset(r.left, r.top), strokePx, StrokeCap.Round)
            drawLine(bracketColor, Offset(r.left, r.top), Offset(r.left + arm, r.top), strokePx, StrokeCap.Round)
            drawLine(bracketColor, Offset(r.right - arm, r.top), Offset(r.right, r.top), strokePx, StrokeCap.Round)
            drawLine(bracketColor, Offset(r.right, r.top), Offset(r.right, r.top + arm), strokePx, StrokeCap.Round)
            drawLine(bracketColor, Offset(r.left, r.bottom - arm), Offset(r.left, r.bottom), strokePx, StrokeCap.Round)
            drawLine(bracketColor, Offset(r.left, r.bottom), Offset(r.left + arm, r.bottom), strokePx, StrokeCap.Round)
            drawLine(bracketColor, Offset(r.right - arm, r.bottom), Offset(r.right, r.bottom), strokePx, StrokeCap.Round)
            drawLine(bracketColor, Offset(r.right, r.bottom), Offset(r.right, r.bottom - arm), strokePx, StrokeCap.Round)

            if (reticleState == ReticleState.LOCKED) {
                drawRoundRect(
                    color = bracketColor.copy(alpha = 0.28f),
                    topLeft = r.topLeft,
                    size = r.size,
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            } else if (isScanningActive) {
                val beamY = r.top + r.height * sweepProgress
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            CartmanColors.SemanticLockGreen.copy(alpha = 0.72f),
                            Color.Transparent,
                        ),
                        startX = r.left + 14.dp.toPx(),
                        endX = r.right - 14.dp.toPx(),
                    ),
                    start = Offset(r.left + 14.dp.toPx(), beamY),
                    end = Offset(r.right - 14.dp.toPx(), beamY),
                    strokeWidth = 1.75.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        // Status pill anchored cleanly 14dp directly above the reticle edge
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = pillTopDp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            shape = RoundedCornerShape(999.dp),
            color = CartmanColors.BgObsidian.copy(alpha = 0.86f),
            border = BorderStroke(1.dp, CartmanColors.WhisperRimStrong),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(bracketColor),
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = CartmanColors.TextOnDark,
                )
            }
        }
    }
}

@Composable
private fun TopScannerHud(
    runningTotalCents: Long,
    itemCount: Int,
    budgetProgress: Float?,
    currencySymbol: String,
    isTorchOn: Boolean,
    hasCamera: Boolean,
    onToggleTorch: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        CartmanColors.BgObsidian.copy(alpha = 0.92f),
                        CartmanColors.BgObsidian.copy(alpha = 0.45f),
                        Color.Transparent,
                    )
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                // Rolling vertical odometer transition on total updates
                AnimatedContent(
                    targetState = runningTotalCents,
                    transitionSpec = {
                        val up = targetState >= initialState
                        (slideInVertically(tween(220)) { if (up) it / 3 else -it / 3 } + fadeIn(tween(180))) togetherWith
                            (slideOutVertically(tween(180)) { if (up) -it / 3 else it / 3 } + fadeOut(tween(140)))
                    },
                    label = "RunningTotal",
                ) { cents ->
                    Text(
                        text = MoneyFormatter.formatCents(cents, currencySymbol),
                        style = MaterialTheme.typography.displaySmall,
                        color = CartmanColors.TextOnDark,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (itemCount == 1) "1 item" else "$itemCount items",
                        style = MaterialTheme.typography.labelMedium,
                        color = CartmanColors.TextOnDark.copy(alpha = 0.78f),
                    )
                    if (budgetProgress != null) {
                        val animatedFill by animateFloatAsState(
                            targetValue = budgetProgress.coerceIn(0f, 1f),
                            animationSpec = tween(280),
                            label = "HudBudgetFill",
                        )
                        val accent by animateColorAsState(
                            targetValue = budgetAccentColor(budgetProgress),
                            animationSpec = tween(220),
                            label = "HudBudgetColor",
                        )
                        Box(
                            modifier = Modifier
                                .size(width = 68.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.24f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedFill)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(accent),
                            )
                        }
                        Text(
                            text = "${(budgetProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = accent,
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (hasCamera) {
                    Surface(
                        onClick = onToggleTorch,
                        modifier = Modifier
                            .size(48.dp)
                            .semantics {
                                contentDescription = if (isTorchOn) "Turn flashlight off" else "Turn flashlight on"
                            },
                        shape = CircleShape,
                        color = if (isTorchOn) {
                            CartmanColors.AccentTagYellow
                        } else {
                            CartmanColors.BgObsidian.copy(alpha = 0.78f)
                        },
                        border = BorderStroke(1.dp, CartmanColors.WhisperRimStrong),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isTorchOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                contentDescription = null,
                                tint = if (isTorchOn) CartmanColors.TextOnIvory else CartmanColors.TextOnDark,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                Surface(
                    onClick = onOpenHistory,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = "Open trip history" },
                    shape = CircleShape,
                    color = CartmanColors.BgObsidian.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, CartmanColors.WhisperRimStrong),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = CartmanColors.TextOnDark,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingActionToast(
    toast: ToastState,
    currencySymbol: String,
    onPlusOne: () -> Unit,
    onUndo: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(16.dp),
        color = CartmanColors.BgSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, CartmanColors.WhisperRimStrong),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val label = when (toast) {
                is ToastState.ItemAdded ->
                    "Added ${MoneyFormatter.formatCents(toast.unitPriceCents, currencySymbol)} · ×${toast.quantity}"
                is ToastState.ItemDeleted ->
                    "Removed ${MoneyFormatter.formatCents(toast.item.unitPriceCents, currencySymbol)}"
                is ToastState.Info -> toast.message
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = CartmanColors.TextOnDark,
                modifier = Modifier.weight(1f),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (toast is ToastState.ItemAdded) {
                    Box(
                        modifier = Modifier
                            .size(width = 48.dp, height = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClick = onPlusOne)
                            .semantics { contentDescription = "Add one more of last item" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "+1",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                            color = CartmanColors.AccentTagYellow,
                        )
                    }
                }
                if (toast !is ToastState.Info) {
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClick = onUndo)
                            .padding(horizontal = 12.dp)
                            .semantics { contentDescription = "Undo last action" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Undo",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (toast is ToastState.ItemDeleted) {
                                CartmanColors.AccentTagYellow
                            } else {
                                CartmanColors.TextOnDarkMuted
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThumbControlDeck(
    lockedPriceCents: Long?,
    pendingQuantity: Int,
    activeItemCount: Int,
    currencySymbol: String,
    onTagClick: () -> Unit,
    onDecrementQty: () -> Unit,
    onIncrementQty: () -> Unit,
    onAddClick: () -> Unit,
    onKeypadClick: () -> Unit,
    onOpenCart: () -> Unit,
) {
    val isLocked = lockedPriceCents != null
    val formattedUnit = lockedPriceCents?.let { MoneyFormatter.formatCents(it, currencySymbol) }
    val formattedLine = lockedPriceCents?.let { MoneyFormatter.formatCents(it * pendingQuantity, currencySymbol) }
    val addInteraction = remember { MutableInteractionSource() }
    val keypadInteraction = remember { MutableInteractionSource() }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount < -28f) onOpenCart()
                }
            },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = CartmanColors.BgObsidian,
        border = BorderStroke(1.dp, CartmanColors.WhisperRim),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.045f),
                            Color.Transparent,
                        ),
                        endY = 80f,
                    )
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Row 1: Punched-hole warm-ivory Price Tag Pill + Dark Qty Stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PunchedPriceTagPill(
                        priceText = formattedUnit ?: "Aim at shelf tag",
                        isLocked = isLocked,
                        trailingHint = if (isLocked) "Edit" else "Type",
                        onClick = onTagClick,
                        modifier = Modifier.weight(1f),
                    )
                    DarkQtyStepper(
                        quantity = pendingQuantity,
                        onDecrement = onDecrementQty,
                        onIncrement = onIncrementQty,
                    )
                }

                // Row 2: 60dp Golden-Yellow Primary CTA + 60dp Keypad Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onAddClick,
                        enabled = isLocked,
                        interactionSource = addInteraction,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 60.dp)
                            .tactilePressScale(addInteraction)
                            .semantics {
                                contentDescription = if (formattedLine != null) {
                                    "Add $formattedLine to cart"
                                } else {
                                    "Scan a price tag or tap keypad to add"
                                }
                            },
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(start = 18.dp, end = 14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CartmanColors.AccentTagYellow,
                            contentColor = CartmanColors.TextOnIvory,
                            disabledContainerColor = CartmanColors.BgSurfaceAlt,
                            disabledContentColor = CartmanColors.TextOnDarkMuted,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(19.dp),
                                )
                                Text(
                                    text = "Add to cart",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                            if (formattedLine != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CartmanColors.TextOnIvory.copy(alpha = 0.12f))
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = formattedLine,
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                        color = CartmanColors.TextOnIvory,
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = onKeypadClick,
                        interactionSource = keypadInteraction,
                        modifier = Modifier
                            .size(60.dp)
                            .tactilePressScale(keypadInteraction)
                            .semantics { contentDescription = "Open manual price keypad" },
                        shape = RoundedCornerShape(16.dp),
                        color = CartmanColors.BgSurface,
                        border = BorderStroke(1.dp, CartmanColors.WhisperRim),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Dialpad,
                                contentDescription = null,
                                tint = CartmanColors.TextOnDark,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                // Row 3: Full-width tactile Active Cart Bar with solid gold item count badge
                Surface(
                    onClick = onOpenCart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .semantics { contentDescription = "Open active cart, $activeItemCount items" },
                    shape = RoundedCornerShape(14.dp),
                    color = CartmanColors.BgSurface,
                    border = BorderStroke(1.dp, CartmanColors.WhisperRim),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (activeItemCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(CartmanColors.AccentTagYellow)
                                        .padding(horizontal = 9.dp, vertical = 3.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = activeItemCount.toString(),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                        ),
                                        color = CartmanColors.TextOnIvory,
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.ShoppingCart,
                                    contentDescription = null,
                                    tint = CartmanColors.AccentTagYellow,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Text(
                                text = if (activeItemCount == 0) "Active cart · empty" else "Active cart",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = CartmanColors.TextOnDark,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (activeItemCount > 0) {
                                Text(
                                    text = "View",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CartmanColors.TextOnDarkMuted,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = null,
                                tint = CartmanColors.TextOnDarkMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraPermissionFallback(
    permanentlyDeniedHint: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onManualFallback: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CartmanColors.BgSurface,
            border = BorderStroke(1.dp, CartmanColors.WhisperRim),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    tint = CartmanColors.AccentTagYellow,
                    modifier = Modifier.size(32.dp),
                )
                Text(
                    text = "Camera needed to scan tags",
                    style = MaterialTheme.typography.titleLarge,
                    color = CartmanColors.TextOnDark,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "All scanning runs 100% on-device. You can also enter prices manually anytime.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CartmanColors.TextOnDarkMuted,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = if (permanentlyDeniedHint) onOpenSettings else onRequestPermission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CartmanColors.AccentTagYellow,
                        contentColor = CartmanColors.TextOnIvory,
                    ),
                ) {
                    Text(
                        text = if (permanentlyDeniedHint) "Open app settings" else "Allow camera",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                OutlinedButton(
                    onClick = onManualFallback,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CartmanColors.WhisperRimStrong),
                ) {
                    Text(
                        text = "Enter price manually",
                        style = MaterialTheme.typography.labelLarge,
                        color = CartmanColors.TextOnDark,
                    )
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
