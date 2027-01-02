package com.cartman.scanner.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cartman.scanner.data.CartItemEntity
import com.cartman.scanner.data.MoneyFormatter
import com.cartman.scanner.data.TripEntity
import com.cartman.scanner.ui.theme.CartmanColors
import com.cartman.scanner.ui.theme.JetBrainsMono

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveCartSheet(
    trip: TripEntity?,
    items: List<CartItemEntity>,
    runningTotalCents: Long,
    itemCount: Int,
    currencySymbol: String,
    deletedToast: ToastState.ItemDeleted?,
    onUndoDelete: () -> Unit,
    onUpdateQuantity: (CartItemEntity, Int) -> Unit,
    onRemoveItem: (CartItemEntity) -> Unit,
    onUpdateBudget: (Long?) -> Unit,
    onUpdateTitle: (String) -> Unit,
    onOpenManualFromEmpty: () -> Unit,
    onFinishTrip: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showTitleDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CartmanColors.BgObsidian,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(CartmanColors.BgSurfaceAlt),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header: Active cart + editable trip title | Running Total
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showTitleDialog = true },
                ) {
                    Text(
                        text = "Active cart",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = CartmanColors.TextOnDark,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "${trip?.title ?: "Current trip"} · $itemCount ${if (itemCount == 1) "item" else "items"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CartmanColors.TextOnDarkMuted,
                        )
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Rename trip",
                            tint = CartmanColors.TextOnDarkMuted,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
                Text(
                    text = MoneyFormatter.formatCents(runningTotalCents, currencySymbol),
                    style = MaterialTheme.typography.headlineMedium,
                    color = CartmanColors.TextOnDark,
                )
            }

            // Elevated Budget Card (tap to set/edit cap)
            BudgetCapCard(
                runningTotalCents = runningTotalCents,
                budgetCents = trip?.budgetCents,
                currencySymbol = currencySymbol,
                onClick = { showBudgetDialog = true },
            )

            // Itemized Cart List
            if (items.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CartmanLogoMark(size = 44.dp)
                    Text(
                        text = "Your cart is empty",
                        style = MaterialTheme.typography.titleMedium,
                        color = CartmanColors.TextOnDark,
                    )
                    Text(
                        text = "Point at a shelf tag or enter a price manually.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CartmanColors.TextOnDarkMuted,
                        textAlign = TextAlign.Center,
                    )
                    Surface(
                        onClick = onOpenManualFromEmpty,
                        shape = RoundedCornerShape(14.dp),
                        color = CartmanColors.BgSurface,
                        border = BorderStroke(1.dp, CartmanColors.WhisperRimStrong),
                    ) {
                        Text(
                            text = "Enter price manually",
                            style = MaterialTheme.typography.labelLarge,
                            color = CartmanColors.AccentTagYellow,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(items = items, key = { it.id }) { item ->
                        val dismissState = rememberSwipeToDismissBoxState()
                        SwipeToDismissBox(
                            state = dismissState,
                            modifier = Modifier.animateItem(),
                            enableDismissFromStartToEnd = false,
                            onDismiss = { direction ->
                                if (direction == SwipeToDismissBoxValue.EndToStart) {
                                    onRemoveItem(item)
                                }
                            },
                            backgroundContent = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(CartmanColors.SemanticDangerRed.copy(alpha = 0.22f))
                                        .padding(horizontal = 20.dp),
                                    contentAlignment = Alignment.CenterEnd,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete item",
                                        tint = CartmanColors.SemanticDangerRed,
                                    )
                                }
                            },
                        ) {
                            CartItemCard(
                                item = item,
                                currencySymbol = currencySymbol,
                                onDecrement = { onUpdateQuantity(item, item.quantity - 1) },
                                onIncrement = { onUpdateQuantity(item, item.quantity + 1) },
                            )
                        }
                    }
                }

                Text(
                    text = "Swipe left to remove · Undo for 4s",
                    style = MaterialTheme.typography.labelMedium,
                    color = CartmanColors.TextOnDarkMuted.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Inline Undo banner so swipe-to-delete undo is reachable while the modal sheet is open
            AnimatedVisibility(
                visible = deletedToast != null,
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(140)),
            ) {
                deletedToast?.let { toast ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = CartmanColors.BgSurfaceAlt,
                        border = BorderStroke(1.dp, CartmanColors.WhisperRimStrong),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Removed ${MoneyFormatter.formatCents(toast.item.unitPriceCents, currencySymbol)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = CartmanColors.TextOnDark,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = onUndoDelete) {
                                Text(
                                    text = "Undo",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CartmanColors.AccentTagYellow,
                                )
                            }
                        }
                    }
                }
            }

            // Sticky Finish CTA
            Button(
                onClick = onFinishTrip,
                enabled = items.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CartmanColors.AccentTagYellow,
                    contentColor = CartmanColors.TextOnIvory,
                    disabledContainerColor = CartmanColors.BgSurfaceAlt,
                    disabledContentColor = CartmanColors.TextOnDarkMuted,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Finish & save trip",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }

    if (showBudgetDialog) {
        BudgetCapDialog(
            currentBudgetCents = trip?.budgetCents,
            currencySymbol = currencySymbol,
            onSave = { cents ->
                onUpdateBudget(cents)
                showBudgetDialog = false
            },
            onDismiss = { showBudgetDialog = false },
        )
    }

    if (showTitleDialog) {
        RenameTripDialog(
            currentTitle = trip?.title.orEmpty(),
            onSave = { title ->
                onUpdateTitle(title)
                showTitleDialog = false
            },
            onDismiss = { showTitleDialog = false },
        )
    }
}

@Composable
private fun BudgetCapCard(
    runningTotalCents: Long,
    budgetCents: Long?,
    currencySymbol: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = CartmanColors.BgSurface,
        border = BorderStroke(1.dp, CartmanColors.WhisperRim),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            if (budgetCents == null || budgetCents <= 0L) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "No budget cap set",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = CartmanColors.TextOnDarkMuted,
                    )
                    Text(
                        text = "Set cap",
                        style = MaterialTheme.typography.labelLarge,
                        color = CartmanColors.AccentTagYellow,
                    )
                }
            } else {
                val progress = runningTotalCents.toFloat() / budgetCents.toFloat()
                val animatedProgress by animateFloatAsState(
                    targetValue = progress.coerceIn(0f, 1f),
                    animationSpec = tween(320),
                    label = "BudgetBarWidth",
                )
                val accent by animateColorAsState(
                    targetValue = budgetAccentColor(progress),
                    animationSpec = tween(260),
                    label = "BudgetBarColor",
                )
                val diff = budgetCents - runningTotalCents
                val statusLabel = if (diff >= 0L) {
                    "${MoneyFormatter.formatCents(diff, currencySymbol)} left of ${MoneyFormatter.formatWhole(budgetCents, currencySymbol)}"
                } else {
                    "Over by ${MoneyFormatter.formatCents(-diff, currencySymbol)}"
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (diff < 0L) accent else CartmanColors.TextOnDark,
                    )
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = accent,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(CartmanColors.BgSurfaceAlt),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(accent),
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetCapDialog(
    currentBudgetCents: Long?,
    currencySymbol: String,
    onSave: (Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember {
        mutableStateOf(
            if (currentBudgetCents != null && currentBudgetCents > 0L) {
                val whole = currentBudgetCents / 100L
                val frac = currentBudgetCents % 100L
                if (frac == 0L) whole.toString() else "$whole.${frac.toString().padStart(2, '0')}"
            } else {
                ""
            }
        )
    }
    val parsedBudget = MoneyFormatter.parseManualInputToCents(input)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CartmanColors.BgSurface,
        title = { Text("Trip budget cap", color = CartmanColors.TextOnDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Top bar turns amber at 85% and red at 100%.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CartmanColors.TextOnDarkMuted,
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { v -> input = v.filter { it.isDigit() || it == '.' }.take(9) },
                    label = { Text("Amount ($currencySymbol)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(parsedBudget) },
                enabled = parsedBudget != null,
            ) {
                Text(
                    text = "Save",
                    color = if (parsedBudget != null) CartmanColors.AccentTagYellow else CartmanColors.TextOnDarkMuted,
                )
            }
        },
        dismissButton = {
            Row {
                if (currentBudgetCents != null) {
                    TextButton(onClick = { onSave(null) }) {
                        Text("Clear", color = CartmanColors.SemanticDangerRed)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = CartmanColors.TextOnDarkMuted)
                }
            }
        },
    )
}

@Composable
private fun RenameTripDialog(
    currentTitle: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(currentTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CartmanColors.BgSurface,
        title = { Text("Trip name", color = CartmanColors.TextOnDark) },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(40) },
                label = { Text("Store or trip title") },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(title) }) {
                Text("Save", color = CartmanColors.AccentTagYellow)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = CartmanColors.TextOnDarkMuted)
            }
        },
    )
}
