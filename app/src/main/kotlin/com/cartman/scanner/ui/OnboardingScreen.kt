package com.cartman.scanner.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cartman.scanner.data.PreferencesStore
import com.cartman.scanner.ui.theme.CartmanColors
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    initialCurrency: String,
    onFinish: (currency: String, budgetCents: Long?) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    var selectedCurrency by remember { mutableStateOf(initialCurrency) }
    var selectedPresetBudget by remember { mutableStateOf<Long?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CartmanColors.BgObsidian)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        // Top row: Brand + Skip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CartmanLogoMark(size = 28.dp)
                Text(
                    text = "Cartman",
                    style = MaterialTheme.typography.titleLarge,
                    color = CartmanColors.TextOnDark,
                )
            }
            TextButton(
                onClick = { onFinish(selectedCurrency, selectedPresetBudget) },
            ) {
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.labelLarge,
                    color = CartmanColors.TextOnDarkMuted,
                )
            }
        }

        // Pager
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { page ->
            when (page) {
                0 -> OnboardingPageAim(currency = selectedCurrency)
                1 -> OnboardingPageThumbSpeed(currency = selectedCurrency)
                else -> OnboardingPageSetup(
                    selectedCurrency = selectedCurrency,
                    onCurrencySelect = { selectedCurrency = it },
                    selectedBudget = selectedPresetBudget,
                    onBudgetSelect = { selectedPresetBudget = it },
                )
            }
        }

        // Animated page indicator pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(3) { idx ->
                val active = pagerState.currentPage == idx
                val pillWidth by animateDpAsState(
                    targetValue = if (active) 26.dp else 6.dp,
                    animationSpec = tween(220),
                    label = "PageDot",
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(6.dp)
                        .width(pillWidth)
                        .clip(CircleShape)
                        .background(
                            if (active) CartmanColors.AccentTagYellow else CartmanColors.BgSurfaceAlt
                        ),
                )
            }
        }

        // Primary bottom CTA (thumb zone, 60dp height, tactile spring press)
        val isLast = pagerState.currentPage == 2
        val ctaInteraction = remember { MutableInteractionSource() }
        Button(
            onClick = {
                if (isLast) {
                    onFinish(selectedCurrency, selectedPresetBudget)
                } else {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                }
            },
            interactionSource = ctaInteraction,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .tactilePressScale(ctaInteraction),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CartmanColors.AccentTagYellow,
                contentColor = CartmanColors.TextOnIvory,
            ),
        ) {
            if (isLast) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = if (isLast) "Start scanning" else "Continue",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}

@Composable
private fun OnboardingPageAim(currency: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Tactile shelf-tag lock preview card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = CartmanColors.BgSurface,
            border = BorderStroke(1.dp, CartmanColors.WhisperRim),
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CartmanColors.BgObsidian,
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
                                .background(CartmanColors.SemanticLockGreen),
                        )
                        Text(
                            text = "Price locked",
                            style = MaterialTheme.typography.labelMedium,
                            color = CartmanColors.TextOnDark,
                        )
                    }
                }

                val scanTransition = rememberInfiniteTransition(label = "DemoScan")
                val scanY by scanTransition.animateFloat(
                    initialValue = 0.18f,
                    targetValue = 0.82f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1900, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "ScanLineY",
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .border(2.dp, CartmanColors.SemanticLockGreen, RoundedCornerShape(18.dp))
                        .background(CartmanColors.CardIvory),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${currency}45.00",
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp),
                        color = CartmanColors.TextOnIvory,
                        modifier = Modifier.padding(vertical = 26.dp, horizontal = 20.dp),
                    )
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val y = size.height * scanY
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    CartmanColors.SemanticLockGreen.copy(alpha = 0.72f),
                                    Color.Transparent,
                                )
                            ),
                            start = Offset(12.dp.toPx(), y),
                            end = Offset(size.width - 12.dp.toPx(), y),
                            strokeWidth = 2.dp.toPx(),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = CartmanColors.TextOnDarkMuted,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "100% on-device OCR · zero internet needed",
                        style = MaterialTheme.typography.labelMedium,
                        color = CartmanColors.TextOnDarkMuted,
                    )
                }
            }
        }

        Spacer(Modifier.height(32.dp))
        Text(
            text = "Point at any shelf tag",
            style = MaterialTheme.typography.headlineMedium,
            color = CartmanColors.TextOnDark,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Align the price inside the frame. Cartman reads the retail price automatically and ignores unit noise.",
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Normal),
            color = CartmanColors.TextOnDarkMuted,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun OnboardingPageThumbSpeed(currency: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = CartmanColors.BgSurface,
            border = BorderStroke(1.dp, CartmanColors.WhisperRim),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Floating +1 / Undo preview
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CartmanColors.BgObsidian,
                    border = BorderStroke(1.dp, CartmanColors.WhisperRimStrong),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Added ${currency}64.00 · ×1",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CartmanColors.TextOnDark,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(
                                text = "+1",
                                style = MaterialTheme.typography.labelLarge,
                                color = CartmanColors.AccentTagYellow,
                            )
                            Text(
                                text = "Undo",
                                style = MaterialTheme.typography.labelMedium,
                                color = CartmanColors.TextOnDarkMuted,
                            )
                        }
                    }
                }

                // Punched tag + Add preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = CartmanColors.CardIvory,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(CartmanColors.BgObsidian),
                            )
                            Text(
                                text = "${currency}64.00",
                                style = MaterialTheme.typography.titleLarge,
                                color = CartmanColors.TextOnIvory,
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = CartmanColors.AccentTagYellow,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = CartmanColors.TextOnIvory,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Add",
                                style = MaterialTheme.typography.labelLarge,
                                color = CartmanColors.TextOnIvory,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(32.dp))
        Text(
            text = "Built for one hand",
            style = MaterialTheme.typography.headlineMedium,
            color = CartmanColors.TextOnDark,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Every control sits in your thumb zone. Grabbing 3 packs? Tap +1 right on the toast or use the inline stepper.",
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Normal),
            color = CartmanColors.TextOnDarkMuted,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun OnboardingPageSetup(
    selectedCurrency: String,
    onCurrencySelect: (String) -> Unit,
    selectedBudget: Long?,
    onBudgetSelect: (Long?) -> Unit,
) {
    val budgetPresets = listOf(
        null to "No limit",
        100_000L to "${selectedCurrency}1,000",
        200_000L to "${selectedCurrency}2,000",
        500_000L to "${selectedCurrency}5,000",
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Quick setup",
            style = MaterialTheme.typography.headlineMedium,
            color = CartmanColors.TextOnDark,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "You can change these anytime. No account required.",
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Normal),
            color = CartmanColors.TextOnDarkMuted,
        )

        Spacer(Modifier.height(28.dp))
        Text(
            text = "Currency",
            style = MaterialTheme.typography.labelLarge,
            color = CartmanColors.TextOnDarkMuted,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PreferencesStore.SUPPORTED_CURRENCIES.forEach { sym ->
                val isSelected = sym == selectedCurrency
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clickable(role = Role.RadioButton) { onCurrencySelect(sym) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) CartmanColors.CardIvory else CartmanColors.BgSurface,
                    border = if (isSelected) null else BorderStroke(1.dp, CartmanColors.WhisperRim),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = sym,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) CartmanColors.TextOnIvory else CartmanColors.TextOnDark,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            text = "Optional first-trip budget cap",
            style = MaterialTheme.typography.labelLarge,
            color = CartmanColors.TextOnDarkMuted,
        )
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            budgetPresets.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { (cents, label) ->
                        val isSelected = selectedBudget == cents
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clickable(role = Role.RadioButton) { onBudgetSelect(cents) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) CartmanColors.BgSurfaceAlt else CartmanColors.BgSurface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) CartmanColors.AccentTagYellow else CartmanColors.WhisperRim,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = CartmanColors.TextOnDark,
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = CartmanColors.AccentTagYellow,
                                        modifier = Modifier.size(16.dp),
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
