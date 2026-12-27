package com.evenledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.evenledger.app.EvenLedgerApplication
import com.evenledger.app.MainActivity
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EvenLedgerUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun clearDatabase() = runBlocking {
        val app = composeRule.activity.application as EvenLedgerApplication
        app.container.database.clearAllTables()
    }

    @Test
    fun createGroupAddExpenseValidateAndSettleFlow() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Create Group").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Create Group").performClick()

        // Create group dialog (background empty state + dialog button both say "Create Group")
        composeRule.onNodeWithText("Group name").performTextInput("Coastal Drive")
        composeRule.onAllNodesWithText("Create Group").onLast().performClick()

        // Inside group detail empty state (dual-pane renders right pane immediately)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Coastal Drive").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Add Expense", useUnmergedTree = true).onLast().performClick()

        // Wait for Add Expense form to finish loading group members
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Expense Details").fetchSemanticsNodes().isNotEmpty()
        }

        // Trigger validation error on empty title
        composeRule.onNodeWithText("Save").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Please enter an expense title.").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Please enter an expense title.").assertIsDisplayed()

        // Enter valid expense
        composeRule.onNodeWithText("Title").performTextInput("Ferry Tickets")
        composeRule.onNodeWithText("Total amount").performTextInput("60.00")
        composeRule.onNodeWithText("Save").performClick()

        // Expense appears in ledger
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Ferry Tickets").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Ferry Tickets").assertIsDisplayed()

        // Switch to Balances tab and verify suggested transfer
        composeRule.onNodeWithText("Balances").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Alex → You").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Alex → You").assertIsDisplayed()
        composeRule.onNodeWithText("Settle").performClick()

        // Confirm settlement
        composeRule.onNodeWithText("Save Payment").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Everyone is settled up").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Everyone is settled up").assertIsDisplayed()
    }

    @Test
    fun loadSampleTripDisplaysChartsAndSettings() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Sample Trip").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Sample Trip").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Goa Weekend Trip").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("Charts & FX").fetchSemanticsNodes().isEmpty()) {
            composeRule.onAllNodesWithText("Goa Weekend Trip").onFirst().performClick()
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Charts & FX").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Charts & FX").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Spending by Category").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Spending by Category").assertIsDisplayed()
    }
}
