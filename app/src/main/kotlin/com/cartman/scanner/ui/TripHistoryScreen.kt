package com.cartman.scanner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cartman.scanner.data.CartItemEntity
import com.cartman.scanner.data.MoneyFormatter
import com.cartman.scanner.data.PreferencesStore
import com.cartman.scanner.data.TripSummary
import com.cartman.scanner.ui.theme.CartmanColors
import com.cartman.scanner.ui.theme.JetBrainsMono
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun TripHistoryScreen(
    trips: List<TripSummary>,
    selectedTrip: TripSummary?,
    selectedTripItems: List<CartItemEntity>,
    currencySymbol: String,
    onCycleCurrency: () -> Unit,
    onSelectTrip: (TripSummary) -> Unit,
    onDismissTripDetail: () -> Unit,
    onDeleteTrip: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val nowCal = remember { Calendar.getInstance() }
    val currentYear = nowCal.get(Calendar.YEAR)
    val currentMonth = nowCal.get(Calendar.MONTH)
    val monthlyTrips = remember(trips, currentYear, currentMonth) {
        val cal = Calendar.getInstance()
        trips.filter { trip ->
            cal.timeInMillis = trip.createdAt
            cal.get(Calendar.YEAR) == currentYear && cal.get(Calendar.MONTH) == currentMonth
        }
    }
    val totalSpend = monthlyTrips.sumOf { it.totalCents }
    val totalItems = monthlyTrips.sumOf { it.itemCount }
    val avgSpend = if (monthlyTrips.isNotEmpty()) totalSpend / monthlyTrips.size else 0L
    val monthLabel = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CartmanColors.BgObsidian)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        // Top Nav Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = "Back to scanner" },
                    shape = CircleShape,
                    color = CartmanColors.BgSurface,
                    border = BorderStroke(1.dp, CartmanColors.WhisperRim),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            tint = CartmanColors.TextOnDark,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Text(
                    text = "Trip history",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = CartmanColors.TextOnDark,
                )
            }

            // Currency switcher pill (48dp touch target)
            Surface(
                onClick = onCycleCurrency,
                modifier = Modifier
                    .height(48.dp)
                    .semantics { contentDescription = "Currency $currencySymbol. Tap to switch currency." },
                shape = RoundedCornerShape(999.dp),
                color = CartmanColors.BgSurface,
                border = BorderStroke(1.dp, CartmanColors.WhisperRim),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = currencySymbol,
                        style = MaterialTheme.typography.labelLarge,
                        color = CartmanColors.AccentTagYellow,
                    )
                    Text(
                        text = "${trips.size} ${if (trips.size == 1) "trip" else "trips"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CartmanColors.TextOnDarkMuted,
                    )
                }
            }
        }

        // Warm-ivory Monthly Spend Summary Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = CartmanColors.CardIvory,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = CartmanColors.TextOnIvoryMuted,
                )
                Text(
                    text = MoneyFormatter.formatCents(totalSpend, currencySymbol),
                    style = MaterialTheme.typography.displaySmall,
                    color = CartmanColors.TextOnIvory,
                )
                HorizontalDivider(color = CartmanColors.CardIvoryBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SummaryMetric(label = "Trips", value = monthlyTrips.size.toString(), modifier = Modifier.weight(1f))
                    SummaryMetric(label = "Items", value = totalItems.toString(), modifier = Modifier.weight(1f))
                    SummaryMetric(
                        label = "Avg / trip",
                        value = MoneyFormatter.formatWhole(avgSpend, currencySymbol),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            text = "Archived trips",
            style = MaterialTheme.typography.labelLarge,
            color = CartmanColors.TextOnDarkMuted,
        )
        Spacer(Modifier.height(10.dp))

        if (trips.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CartmanLogoMark(size = 44.dp)
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Finished trips appear here.\nAll receipts stay 100% offline on this phone.",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Normal),
                    color = CartmanColors.TextOnDarkMuted,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(9.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(items = trips, key = { it.id }) { trip ->
                    TripHistoryRow(
                        trip = trip,
                        currencySymbol = currencySymbol,
                        onClick = { onSelectTrip(trip) },
                    )
                }
            }
        }
    }

    if (selectedTrip != null) {
        TripDetailSheet(
            trip = selectedTrip,
            items = selectedTripItems,
            currencySymbol = currencySymbol,
            onDelete = { onDeleteTrip(selectedTrip.id) },
            onDismiss = onDismissTripDetail,
        )
    }
}

@Composable
private fun SummaryMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
            color = CartmanColors.TextOnIvoryMuted,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = CartmanColors.TextOnIvory,
        )
    }
}

@Composable
private fun TripHistoryRow(
    trip: TripSummary,
    currencySymbol: String,
    onClick: () -> Unit,
) {
    val monthStr = remember(trip.createdAt) {
        SimpleDateFormat("MMM", Locale.getDefault()).format(Date(trip.createdAt)).uppercase(Locale.getDefault())
    }
    val dayStr = remember(trip.createdAt) {
        SimpleDateFormat("dd", Locale.getDefault()).format(Date(trip.createdAt))
    }

    val (budgetLabel, isOverBudget) = when {
        trip.budgetCents == null || trip.budgetCents <= 0L -> "No cap set" to false
        trip.totalCents > trip.budgetCents ->
            "Over by ${MoneyFormatter.formatWhole(trip.totalCents - trip.budgetCents, currencySymbol)}" to true
        else -> "Under budget" to false
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = CartmanColors.BgSurface,
        border = BorderStroke(1.dp, CartmanColors.WhisperRim),
    ) {
        Row(
            modifier = Modifier.padding(start = 13.dp, top = 13.dp, bottom = 13.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Tactile Calendar Date Tile (DEC / 27)
            Surface(
                modifier = Modifier.size(width = 44.dp, height = 46.dp),
                shape = RoundedCornerShape(12.dp),
                color = CartmanColors.BgSurfaceAlt,
                border = BorderStroke(1.dp, CartmanColors.WhisperRim),
            ) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = monthStr,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                        ),
                        color = CartmanColors.AccentTagYellow,
                    )
                    Text(
                        text = dayStr,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        color = CartmanColors.TextOnDark,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = trip.title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = CartmanColors.TextOnDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${trip.itemCount} ${if (trip.itemCount == 1) "item" else "items"} · $budgetLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isOverBudget) CartmanColors.SemanticAmberWarn else CartmanColors.TextOnDarkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val cap = trip.budgetCents
                if (cap != null && cap > 0L) {
                    val ratio = (trip.totalCents.toFloat() / cap.toFloat()).coerceIn(0f, 1f)
                    val barColor = if (isOverBudget) CartmanColors.SemanticAmberWarn else CartmanColors.SemanticLockGreen
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(width = 104.dp, height = 3.dp)
                            .clip(CircleShape)
                            .background(CartmanColors.BgSurfaceAlt),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(barColor),
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = MoneyFormatter.formatCents(trip.totalCents, currencySymbol),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = CartmanColors.TextOnDark,
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = CartmanColors.TextOnDarkMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TripDetailSheet(
    trip: TripSummary,
    items: List<CartItemEntity>,
    currencySymbol: String,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showConfirmDelete by remember { mutableStateOf(false) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trip.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = CartmanColors.TextOnDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${trip.itemCount} ${if (trip.itemCount == 1) "item" else "items"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CartmanColors.TextOnDarkMuted,
                    )
                }
                Text(
                    text = MoneyFormatter.formatCents(trip.totalCents, currencySymbol),
                    style = MaterialTheme.typography.headlineMedium,
                    color = CartmanColors.TextOnDark,
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                items(items = items, key = { it.id }) { item ->
                    CartItemCard(
                        item = item,
                        currencySymbol = currencySymbol,
                        readOnly = true,
                    )
                }
            }

            TextButton(
                onClick = { showConfirmDelete = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = CartmanColors.SemanticDangerRed,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.size(6.dp))
                Text(
                    text = "Delete trip",
                    style = MaterialTheme.typography.labelLarge,
                    color = CartmanColors.SemanticDangerRed,
                )
            }
        }
    }

    if (showConfirmDelete) {
        AlertDialog(
            onDismissRequest = { showConfirmDelete = false },
            containerColor = CartmanColors.BgSurface,
            title = { Text("Delete archived trip?", color = CartmanColors.TextOnDark) },
            text = {
                Text(
                    text = "This removes \"${trip.title}\" and its saved shelf tag thumbnails permanently.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CartmanColors.TextOnDarkMuted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmDelete = false
                        onDelete()
                    }
                ) {
                    Text("Delete", color = CartmanColors.SemanticDangerRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDelete = false }) {
                    Text("Cancel", color = CartmanColors.TextOnDarkMuted)
                }
            },
        )
    }
}

fun nextCurrency(current: String): String {
    val list = PreferencesStore.SUPPORTED_CURRENCIES
    val idx = list.indexOf(current)
    return list[(idx + 1).mod(list.size)]
}
