package com.cartman.scanner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cartman.scanner.data.MoneyFormatter
import com.cartman.scanner.ui.theme.CartmanColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualPriceSheet(
    currencySymbol: String,
    rawInput: String,
    quantity: Int,
    note: String,
    onKeyPress: (String) -> Unit,
    onDecrementQty: () -> Unit,
    onIncrementQty: () -> Unit,
    onNoteChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current
    val parsedCents = MoneyFormatter.parseManualInputToCents(rawInput)
    val displayText = if (rawInput.isEmpty()) "${currencySymbol}0.00" else "$currencySymbol$rawInput"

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
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Enter price",
                    style = MaterialTheme.typography.headlineSmall,
                    color = CartmanColors.TextOnDark,
                )
                Surface(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = "Close manual entry" },
                    shape = CircleShape,
                    color = CartmanColors.BgSurface,
                    border = BorderStroke(1.dp, CartmanColors.WhisperRim),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = CartmanColors.TextOnDarkMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Punched-hole warm-ivory input display + Stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = CartmanColors.CardIvory,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(CartmanColors.BgObsidian),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = displayText,
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 25.sp),
                                color = if (rawInput.isEmpty()) {
                                    CartmanColors.TextOnIvoryMuted.copy(alpha = 0.5f)
                                } else {
                                    CartmanColors.TextOnIvory
                                },
                                maxLines = 1,
                            )
                            Spacer(Modifier.width(3.dp))
                            Box(
                                modifier = Modifier
                                    .size(width = 2.5.dp, height = 24.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(CartmanColors.AccentTagYellow),
                            )
                        }
                    }
                }
                DarkQtyStepper(
                    quantity = quantity,
                    onDecrement = onDecrementQty,
                    onIncrement = onIncrementQty,
                    height = 54.dp,
                )
            }

            // Optional note input (CartItemEntity.note)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CartmanColors.BgSurface,
                border = BorderStroke(1.dp, CartmanColors.WhisperRim),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalOffer,
                        contentDescription = null,
                        tint = CartmanColors.TextOnDarkMuted,
                        modifier = Modifier.size(16.dp),
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (note.isEmpty()) {
                            Text(
                                text = "Add optional note (e.g. Milk, Bread)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CartmanColors.TextOnDarkMuted,
                            )
                        }
                        BasicTextField(
                            value = note,
                            onValueChange = onNoteChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = CartmanColors.TextOnDark),
                            cursorBrush = SolidColor(CartmanColors.AccentTagYellow),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // 3x4 Tactile Numeric Keypad
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf(".", "0", "BACK"),
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowKeys.forEach { key ->
                            val isSpecial = key == "." || key == "BACK"
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clickable(role = Role.Button) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onKeyPress(key)
                                    }
                                    .semantics {
                                        contentDescription = if (key == "BACK") "Backspace" else "Key $key"
                                    },
                                shape = RoundedCornerShape(15.dp),
                                color = if (isSpecial) CartmanColors.BgKeyRecessed else CartmanColors.BgSurface,
                                border = BorderStroke(1.dp, CartmanColors.WhisperRim),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (key == "BACK") {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = null,
                                            tint = CartmanColors.TextOnDarkMuted,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    } else {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontSize = 21.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = CartmanColors.TextOnDark,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Primary Add CTA
            val ctaText = if (parsedCents != null) {
                "Add ${MoneyFormatter.formatCents(parsedCents * quantity, currencySymbol)}"
            } else {
                "Enter a price"
            }
            Button(
                onClick = onConfirm,
                enabled = parsedCents != null,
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
                Text(
                    text = ctaText,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}
