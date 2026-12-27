package com.evenledger.app.ui

import android.app.UiAutomation
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.evenledger.app.EvenLedgerApplication
import com.evenledger.app.MainActivity
import com.evenledger.app.domain.model.ThemeMode
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class ScreenshotAndAdaptiveUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetState() = runBlocking {
        InstrumentationRegistry.getInstrumentation().uiAutomation.setRotation(UiAutomation.ROTATION_UNFREEZE)
        val app = composeRule.activity.application as EvenLedgerApplication
        app.container.database.clearAllTables()
        app.container.preferencesRepository.setThemeMode(ThemeMode.LIGHT)
        app.container.preferencesRepository.setUseDynamicColor(false)
    }

    private fun snap(filename: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        composeRule.waitForIdle()
        composeRule.activity.runOnUiThread {
            composeRule.activity.window.decorView.invalidate()
        }
        instrumentation.waitForIdleSync()
        Thread.sleep(800)
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
            ?: error("takeScreenshot returned null for $filename")
        val dir = File(composeRule.activity.getExternalFilesDir(null), "screenshots").apply {
            mkdirs()
        }
        val outFile = File(dir, "$filename.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        bitmap.recycle()
        android.util.Log.i("EvenLedgerShot", "Saved ${outFile.absolutePath} (${outFile.length()} bytes)")
    }

    @Test
    fun walkthroughAndCaptureScreenshots() {
        // 1. Empty State (Light)
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithText("Sample Trip").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Split fairly, stay offline").assertIsDisplayed()
        snap("01_empty_light")

        // 2. Load Sample Trip -> Home Hub (Light)
        composeRule.onNodeWithText("Sample Trip").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithText("Goa Weekend Trip").fetchSemanticsNodes().isNotEmpty()
        }
        val config = composeRule.activity.resources.configuration
        if (config.screenWidthDp >= 840 && config.screenHeightDp >= 480) {
            composeRule.waitUntil(timeoutMillis = 8_000) {
                composeRule.onAllNodesWithText("North Goa Villa Stay").fetchSemanticsNodes().isNotEmpty()
            }
        }
        snap("02_home_light")

        // 3. Group Detail -> Expenses Tab (on dual-pane it is already displayed)
        if (composeRule.onAllNodesWithText("North Goa Villa Stay").fetchSemanticsNodes().isEmpty()) {
            composeRule.onNodeWithText("Goa Weekend Trip").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithText("North Goa Villa Stay").fetchSemanticsNodes().isNotEmpty()
        }
        snap("03_ledger_expenses_light")

        // 4. Balances Tab
        composeRule.onNodeWithText("Balances").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Suggested Transfers").fetchSemanticsNodes().isNotEmpty()
        }
        snap("04_balances_light")

        // Extra verification: Settle Up modal with blurred backdrop + UPI Copy Helper
        composeRule.onAllNodesWithText("Settle").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Record Settlement").fetchSemanticsNodes().isNotEmpty()
        }
        // Select Aarav as recipient so his sample UPI ID (aarav@upi) displays Copy UPI / Copy Amt
        composeRule.onAllNodesWithText("Aarav").onLast().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Copy UPI").fetchSemanticsNodes().isNotEmpty()
        }
        snap("11_settle_upi_blur_light")
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()

        // 5. Charts & FX Tab
        composeRule.onNodeWithText("Charts & FX").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Spending by Category").fetchSemanticsNodes().isNotEmpty()
        }
        snap("05_charts_fx_light")

        // 6. Add Expense Form (ExtendedFloatingActionButton text sits in unmerged subtree on Material3 1.4)
        composeRule.onNodeWithText("Add Expense", useUnmergedTree = true).performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithText("Title").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("Paid By").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Title").assertIsDisplayed()
        composeRule.onNodeWithText("Paid By").assertIsDisplayed()
        composeRule.onNodeWithText("Save").assertIsEnabled()
        composeRule.waitForIdle()
        Thread.sleep(900)
        snap("06_add_expense_light")

        // Return to top destination and switch to Dark Mode via Settings
        composeRule.onNodeWithContentDescription("Cancel").performClick()
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithText("Settings").fetchSemanticsNodes().isEmpty()) {
            composeRule.onNodeWithContentDescription("Back").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Settings").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Settings").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Settings & Backups").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Dark").performClick()
        composeRule.waitForIdle()
        snap("07_settings_dark")

        // 8. Switch back to Groups in Dark Mode (Portrait)
        composeRule.onAllNodesWithText("Groups").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Goa Weekend Trip").fetchSemanticsNodes().isNotEmpty()
        }
        snap("08_home_dark")

        // Extra verification: New Group modal with blurred dark backdrop + frosted high-opacity card
        composeRule.onNodeWithText("New Group", useUnmergedTree = true).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("New Shared Group").fetchSemanticsNodes().isNotEmpty()
        }
        snap("10_new_group_blur_dark")
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()

        // 9. Rotate to opposite orientation using UiAutomation (works even on API 36 sw>=600dp)
        val uiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val isCurrentlyLandscape =
            composeRule.activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val targetOrientation = if (isCurrentlyLandscape) {
            Configuration.ORIENTATION_PORTRAIT
        } else {
            Configuration.ORIENTATION_LANDSCAPE
        }
        try {
            uiAutomation.setRotation(UiAutomation.ROTATION_FREEZE_90)
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.activity.resources.configuration.orientation == targetOrientation
            }
            composeRule.waitUntil(timeoutMillis = 8_000) {
                composeRule.onAllNodesWithText("Goa Weekend Trip").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.waitForIdle()
            Thread.sleep(700)
            snap("09_rotated_dark")
        } finally {
            uiAutomation.setRotation(UiAutomation.ROTATION_UNFREEZE)
        }
    }
}
