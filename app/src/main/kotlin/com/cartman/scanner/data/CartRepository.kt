package com.cartman.scanner.data

import android.content.Context
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class CartRepository(
    private val dao: CartmanDao,
    private val thumbsDir: File,
) {
    constructor(dao: CartmanDao, context: Context) : this(
        dao = dao,
        thumbsDir = File(context.applicationContext.filesDir, "thumbs"),
    )

    private val activeTripMutex = Mutex()

    val activeTrip: Flow<TripEntity?> = dao.observeActiveTrip()

    val activeItems: Flow<List<CartItemEntity>> = activeTrip.flatMapLatest { trip ->
        if (trip == null) flowOf(emptyList()) else dao.observeItemsForTrip(trip.id)
    }

    val runningTotalCents: Flow<Long> = activeTrip.flatMapLatest { trip ->
        if (trip == null) flowOf(0L) else dao.observeRunningTotal(trip.id)
    }

    val activeItemCount: Flow<Int> = activeTrip.flatMapLatest { trip ->
        if (trip == null) flowOf(0) else dao.observeItemCount(trip.id)
    }

    val completedTrips: Flow<List<TripSummary>> = dao.observeCompletedTrips()

    fun observeTripItems(tripId: Long): Flow<List<CartItemEntity>> = dao.observeItemsForTrip(tripId)

    /**
     * Lazily creates an active trip on first Add so launching the app never leaves empty trips.
     */
    suspend fun addItem(
        unitPriceCents: Long,
        quantity: Int = 1,
        note: String? = null,
        thumbnail: Bitmap? = null,
    ): CartItemEntity {
        val safeQty = quantity.coerceAtLeast(1)
        val trip = getOrCreateActiveTrip()
        val thumbPath = thumbnail?.let { saveThumbnail(it) }
        val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }
        val entity = CartItemEntity(
            tripId = trip.id,
            unitPriceCents = unitPriceCents,
            quantity = safeQty,
            note = cleanNote,
            cropImagePath = thumbPath,
        )
        val id = dao.insertItem(entity)
        return entity.copy(id = id)
    }

    suspend fun restoreItem(item: CartItemEntity) {
        dao.insertItem(item)
    }

    suspend fun incrementItem(itemId: Long, delta: Int = 1): CartItemEntity? {
        val current = dao.getItemById(itemId) ?: return null
        val updatedQty = (current.quantity + delta).coerceAtLeast(1)
        dao.updateItemQuantity(itemId, updatedQty)
        return current.copy(quantity = updatedQty)
    }

    suspend fun setItemQuantity(itemId: Long, quantity: Int) {
        if (quantity <= 0) {
            val existing = dao.getItemById(itemId)
            dao.deleteItem(itemId)
            deleteThumbnailFile(existing?.cropImagePath)
        } else {
            dao.updateItemQuantity(itemId, quantity)
        }
    }

    suspend fun deleteItemRowOnly(itemId: Long): CartItemEntity? {
        val existing = dao.getItemById(itemId) ?: return null
        dao.deleteItem(itemId)
        return existing
    }

    suspend fun deleteThumbnailFile(path: String?) {
        if (path.isNullOrBlank()) return
        withContext(Dispatchers.IO) {
            runCatching { File(path).delete() }
        }
    }

    suspend fun setActiveBudget(budgetCents: Long?) {
        val trip = getOrCreateActiveTrip()
        dao.updateTripBudget(trip.id, budgetCents)
    }

    suspend fun updateActiveTitle(title: String) {
        val trip = getOrCreateActiveTrip()
        val trimmed = title.trim().ifEmpty { defaultTripTitle() }
        dao.updateTripTitle(trip.id, trimmed)
    }

    suspend fun finishActiveTrip(customTitle: String? = null) {
        val trip = dao.getActiveTrip() ?: return
        val items = dao.getItemsForTrip(trip.id)
        if (items.isEmpty()) {
            dao.deleteTrip(trip.id)
            return
        }
        val finalTitle = customTitle?.trim()?.takeIf { it.isNotEmpty() } ?: trip.title.ifBlank { defaultTripTitle() }
        dao.completeTrip(trip.id, finalTitle)
    }

    suspend fun deleteTrip(tripId: Long) {
        val items = dao.getItemsForTrip(tripId)
        dao.deleteTrip(tripId)
        withContext(Dispatchers.IO) {
            items.forEach { item ->
                item.cropImagePath?.let { runCatching { File(it).delete() } }
            }
        }
    }

    private suspend fun getOrCreateActiveTrip(): TripEntity = activeTripMutex.withLock {
        val existing = dao.getActiveTrip()
        if (existing != null) return@withLock existing
        val created = TripEntity(title = defaultTripTitle())
        val id = dao.insertTrip(created)
        created.copy(id = id)
    }

    private suspend fun saveThumbnail(bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
        runCatching {
            if (!thumbsDir.exists()) thumbsDir.mkdirs()
            val file = File(thumbsDir, "tag_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            file.absolutePath
        }.getOrNull()
    }

    private fun defaultTripTitle(): String {
        val fmt = SimpleDateFormat("MMM d", Locale.getDefault())
        return "Grocery Trip · ${fmt.format(Date())}"
    }
}
