package com.cartman.scanner.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cartman.scanner.data.CartItemEntity
import com.cartman.scanner.data.MoneyFormatter
import com.cartman.scanner.ui.theme.CartmanColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Subtle tactile spring scale (0.97f) on press for primary controls. */
fun Modifier.tactilePressScale(interactionSource: MutableInteractionSource): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 700f),
        label = "PressScale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Exact Logo 03 (Receipt Ticket & Scan Bar) brand mark drawn natively in Compose Canvas. */
@Composable
fun CartmanLogoMark(
    size: Dp = 28.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.25f))
            .background(CartmanColors.BgSurface),
    ) {
        val sx = this.size.width / 108f
        val sy = this.size.height / 108f
        val ticket = Path().apply {
            moveTo(37f * sx, 26f * sy)
            lineTo(71f * sx, 26f * sy)
            lineTo(71f * sx, 80f * sy)
            lineTo(65.33f * sx, 74f * sy)
            lineTo(59.67f * sx, 80f * sy)
            lineTo(54f * sx, 74f * sy)
            lineTo(48.33f * sx, 80f * sy)
            lineTo(42.67f * sx, 74f * sy)
            lineTo(37f * sx, 80f * sy)
            close()
        }
        drawPath(ticket, color = CartmanColors.CardIvory)
        drawRect(
            color = CartmanColors.AccentTagYellow,
            topLeft = Offset(37f * sx, 26f * sy),
            size = Size(34f * sx, 10f * sy),
        )
        drawRoundRect(
            color = CartmanColors.SemanticLockGreen,
            topLeft = Offset(31.5f * sx, 51f * sy),
            size = Size(45f * sx, 4.5f * sy),
            cornerRadius = CornerRadius(2.2f * sx, 2.2f * sy),
        )
        drawCircle(
            color = CartmanColors.SemanticLockGreen,
            radius = 2.25f * sx,
            center = Offset(26.5f * sx, 53.25f * sy),
        )
        drawCircle(
            color = CartmanColors.SemanticLockGreen,
            radius = 2.25f * sx,
            center = Offset(81.5f * sx, 53.25f * sy),
        )
    }
}

@Composable
fun PunchedPriceTagPill(
    priceText: String,
    isLocked: Boolean,
    trailingHint: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 52.dp)
            .semantics {
                contentDescription = if (isLocked) {
                    "Detected price $priceText. Tap to edit manually."
                } else {
                    "No price locked. Tap to enter price manually."
                }
            },
        shape = RoundedCornerShape(16.dp),
        color = if (isLocked) CartmanColors.CardIvory else CartmanColors.BgSurface,
        border = if (isLocked) null else BorderStroke(1.dp, CartmanColors.WhisperRim),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f, fill = false),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isLocked) CartmanColors.BgObsidian else CartmanColors.TextOnDarkMuted.copy(alpha = 0.5f)),
                )
                Text(
                    text = priceText,
                    style = if (isLocked) {
                        MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp)
                    } else {
                        MaterialTheme.typography.bodyLarge
                    },
                    color = if (isLocked) CartmanColors.TextOnIvory else CartmanColors.TextOnDarkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (trailingHint != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = trailingHint,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isLocked) {
                        CartmanColors.TextOnIvoryMuted.copy(alpha = 0.78f)
                    } else {
                        CartmanColors.AccentTagYellow
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun DarkQtyStepper(
    quantity: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 52.dp,
) {
    Surface(
        modifier = modifier.height(height),
        shape = RoundedCornerShape(16.dp),
        color = CartmanColors.BgSurface,
        border = BorderStroke(1.dp, CartmanColors.WhisperRim),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable(role = Role.Button, onClick = onDecrement)
                    .semantics { contentDescription = "Decrease quantity, current quantity $quantity" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = null,
                    tint = if (quantity > 1) CartmanColors.TextOnDark else CartmanColors.TextOnDarkMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = quantity.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                color = CartmanColors.TextOnDark,
                maxLines = 1,
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable(role = Role.Button, onClick = onIncrement)
                    .semantics { contentDescription = "Increase quantity, current quantity $quantity" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = CartmanColors.TextOnDark,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
fun IvoryQtyStepper(
    quantity: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(CartmanColors.CardIvoryMuted)
            .border(1.dp, CartmanColors.TextOnIvory.copy(alpha = 0.06f), RoundedCornerShape(999.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .clickable(role = Role.Button, onClick = onDecrement)
                .semantics { contentDescription = "Decrease quantity, current quantity $quantity" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = null,
                tint = CartmanColors.TextOnIvoryMuted,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = quantity.toString(),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
            color = CartmanColors.TextOnIvory,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Box(
            modifier = Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .clickable(role = Role.Button, onClick = onIncrement)
                .semantics { contentDescription = "Increase quantity, current quantity $quantity" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = CartmanColors.TextOnIvory,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
fun CartItemCard(
    item: CartItemEntity,
    currencySymbol: String,
    readOnly: Boolean = false,
    onDecrement: () -> Unit = {},
    onIncrement: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val lineSubtotal = item.unitPriceCents * item.quantity
    val unitFormatted = MoneyFormatter.formatCents(item.unitPriceCents, currencySymbol)
    val subFormatted = MoneyFormatter.formatCents(lineSubtotal, currencySymbol)
    val subtitle = item.note?.takeIf { it.isNotBlank() } ?: formatTime(item.createdAt)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = CartmanColors.CardIvory,
    ) {
        Row(
            modifier = Modifier.padding(start = 11.dp, top = 11.dp, bottom = 11.dp, end = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TagThumbnail(path = item.cropImagePath)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = unitFormatted,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = CartmanColors.TextOnIvory,
                        maxLines = 1,
                    )
                    Text(
                        text = "· $subtitle",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                        color = CartmanColors.TextOnIvoryMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (readOnly) {
                    Text(
                        text = "Qty ${item.quantity}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CartmanColors.TextOnIvoryMuted,
                    )
                } else {
                    IvoryQtyStepper(
                        quantity = item.quantity,
                        onDecrement = onDecrement,
                        onIncrement = onIncrement,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = subFormatted,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = CartmanColors.TextOnIvory,
                    maxLines = 1,
                )
                if (item.quantity > 1 && !readOnly) {
                    Text(
                        text = "×${item.quantity}",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                        color = CartmanColors.TextOnIvoryMuted,
                    )
                }
            }
        }
    }
}

@Composable
fun TagThumbnail(
    path: String?,
    modifier: Modifier = Modifier,
) {
    val bitmapState = produceState<ImageBitmap?>(initialValue = null, key1 = path) {
        value = if (path.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                val f = File(path)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
            }
        }
    }

    Box(
        modifier = modifier
            .size(width = 54.dp, height = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(CartmanColors.CardIvoryMuted)
            .border(1.dp, CartmanColors.TextOnIvory.copy(alpha = 0.08f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        val img = bitmapState.value
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = "Scanned shelf tag",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.LocalOffer,
                contentDescription = null,
                tint = CartmanColors.TextOnIvoryMuted.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

fun budgetAccentColor(progress: Float): Color = when {
    progress >= 1f -> CartmanColors.SemanticDangerRed
    progress >= 0.85f -> CartmanColors.SemanticAmberWarn
    else -> CartmanColors.AccentTagYellow
}

private fun formatTime(epochMs: Long): String {
    val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())
    return fmt.format(Date(epochMs))
}
