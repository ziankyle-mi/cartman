package com.cartman.scanner.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val createdAt: Long = System.currentTimeMillis(),
    val budgetCents: Long? = null,
    val isCompleted: Boolean = false,
)

@Entity(
    tableName = "cart_items",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["tripId"])],
)
data class CartItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val tripId: Long,
    val unitPriceCents: Long,
    val quantity: Int = 1,
    val note: String? = null,
    val cropImagePath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

data class TripSummary(
    val id: Long,
    val title: String,
    val createdAt: Long,
    val budgetCents: Long?,
    val itemCount: Int,
    val totalCents: Long,
)
