package com.cartman.scanner.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CartmanDao {
    @Query("SELECT * FROM trips WHERE isCompleted = 0 ORDER BY createdAt DESC LIMIT 1")
    fun observeActiveTrip(): Flow<TripEntity?>

    @Query("SELECT * FROM trips WHERE isCompleted = 0 ORDER BY createdAt DESC LIMIT 1")
    suspend fun getActiveTrip(): TripEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrip(trip: TripEntity): Long

    @Query("UPDATE trips SET budgetCents = :budgetCents WHERE id = :tripId")
    suspend fun updateTripBudget(tripId: Long, budgetCents: Long?)

    @Query("UPDATE trips SET title = :title WHERE id = :tripId")
    suspend fun updateTripTitle(tripId: Long, title: String)

    @Query("UPDATE trips SET isCompleted = 1, title = :title WHERE id = :tripId")
    suspend fun completeTrip(tripId: Long, title: String)

    @Query("DELETE FROM trips WHERE id = :tripId")
    suspend fun deleteTrip(tripId: Long)

    @Query("SELECT * FROM cart_items WHERE tripId = :tripId ORDER BY createdAt DESC, id DESC")
    fun observeItemsForTrip(tripId: Long): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items WHERE tripId = :tripId ORDER BY createdAt DESC, id DESC")
    suspend fun getItemsForTrip(tripId: Long): List<CartItemEntity>

    @Query("SELECT * FROM cart_items WHERE id = :itemId LIMIT 1")
    suspend fun getItemById(itemId: Long): CartItemEntity?

    @Query("SELECT COALESCE(SUM(unitPriceCents * quantity), 0) FROM cart_items WHERE tripId = :tripId")
    fun observeRunningTotal(tripId: Long): Flow<Long>

    @Query("SELECT COALESCE(SUM(quantity), 0) FROM cart_items WHERE tripId = :tripId")
    fun observeItemCount(tripId: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: CartItemEntity): Long

    @Query("UPDATE cart_items SET quantity = :quantity WHERE id = :itemId")
    suspend fun updateItemQuantity(itemId: Long, quantity: Int)

    @Query("DELETE FROM cart_items WHERE id = :itemId")
    suspend fun deleteItem(itemId: Long)

    @Query(
        """
        SELECT t.id, t.title, t.createdAt, t.budgetCents,
               COALESCE(SUM(c.quantity), 0) AS itemCount,
               COALESCE(SUM(c.unitPriceCents * c.quantity), 0) AS totalCents
        FROM trips t
        LEFT JOIN cart_items c ON t.id = c.tripId
        WHERE t.isCompleted = 1
        GROUP BY t.id
        ORDER BY t.createdAt DESC
        """
    )
    fun observeCompletedTrips(): Flow<List<TripSummary>>
}
