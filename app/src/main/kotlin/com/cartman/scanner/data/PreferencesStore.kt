package com.cartman.scanner.data

import android.content.Context

class PreferencesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var onboardingCompleted: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
        set(value) {
            prefs.edit().putBoolean(KEY_ONBOARDING_DONE, value).apply()
        }

    var currencySymbol: String
        get() = prefs.getString(KEY_CURRENCY_SYMBOL, "₱") ?: "₱"
        set(value) {
            prefs.edit().putString(KEY_CURRENCY_SYMBOL, value).apply()
        }

    companion object {
        private const val PREFS_NAME = "cartman_prefs"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_CURRENCY_SYMBOL = "currency_symbol"
        val SUPPORTED_CURRENCIES = listOf("₱", "$", "€", "£")
    }
}
