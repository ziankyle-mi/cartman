package com.cartman.scanner

import android.Manifest
import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CartmanAppFlowTest {

    // Runs strictly before MainActivity launches so onboarding + Room DB start clean.
    @get:Rule(order = 0)
    val resetAppRule = object : ExternalResource() {
        override fun before() {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(
                ctx.packageName,
                Manifest.permission.CAMERA,
            )
            ctx.getSharedPreferences("cartman_prefs", Context.MODE_PRIVATE).edit().clear().commit()
            (ctx.applicationContext as CartmanApp).container.database.clearAllTables()
        }
    }

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun waitForText(text: String, timeoutMs: Long = 5_000L) {
        composeRule.waitUntil(timeoutMillis = timeoutMs) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForContentDesc(desc: String, timeoutMs: Long = 5_000L) {
        composeRule.waitUntil(timeoutMillis = timeoutMs) {
            composeRule.onAllNodesWithContentDescription(desc).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun onboardingManualAddPlusOneCartAndHistoryFlowWorks() {
        // 1. Onboarding appears on fresh launch (3 steps)
        waitForText("Point at any shelf tag")
        composeRule.onNodeWithText("Continue").performClick()
        waitForText("Built for one hand")
        composeRule.onNodeWithText("Continue").performClick()
        waitForText("Quick setup")
        composeRule.onNodeWithText("Start scanning").performClick()

        // 2. Open manual keypad and add ₱45.50
        waitForContentDesc("Open manual price keypad")
        composeRule.onNodeWithContentDescription("Open manual price keypad").performClick()
        waitForText("Enter price")
        listOf("Key 4", "Key 5", "Key .", "Key 5").forEach { key ->
            composeRule.onNodeWithContentDescription(key).performClick()
        }
        composeRule.onNodeWithText("Add ₱45.50").performClick()

        // 3. Running total updates in Room and +1 toast appears
        waitForText("₱45.50")
        waitForContentDesc("Add one more of last item")
        composeRule.onNodeWithContentDescription("Add one more of last item").performClick()
        waitForText("₱91.00")

        // 4. Open Active Cart sheet and Finish & save trip
        waitForContentDesc("Open active cart, 2 items")
        composeRule.onNodeWithContentDescription("Open active cart, 2 items").performClick()
        waitForText("Active cart")
        composeRule.onNodeWithText("Finish & save trip").performClick()

        // 5. Total resets to ₱0.00 and Trip History shows archived trip in both monthly summary and trip row
        waitForText("₱0.00")
        composeRule.onNodeWithContentDescription("Open trip history").performClick()
        waitForText("Trip history")
        waitForText("₱91.00")
        composeRule.onAllNodesWithText("₱91.00").assertCountEquals(2)
    }
}
