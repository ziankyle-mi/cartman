package com.cartman.scanner.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TripEntity::class, CartItemEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class CartmanDatabase : RoomDatabase() {
    abstract fun cartmanDao(): CartmanDao

    companion object {
        fun build(context: Context): CartmanDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                CartmanDatabase::class.java,
                "cartman.db",
            ).build()
    }
}
