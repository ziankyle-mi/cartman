package com.cartman.scanner

import android.app.Application
import com.cartman.scanner.data.CartRepository
import com.cartman.scanner.data.CartmanDatabase
import com.cartman.scanner.data.PreferencesStore

class AppContainer(application: Application) {
    val database: CartmanDatabase by lazy { CartmanDatabase.build(application) }
    val repository: CartRepository by lazy { CartRepository(database.cartmanDao(), application) }
    val preferences: PreferencesStore by lazy { PreferencesStore(application) }
}

class CartmanApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
