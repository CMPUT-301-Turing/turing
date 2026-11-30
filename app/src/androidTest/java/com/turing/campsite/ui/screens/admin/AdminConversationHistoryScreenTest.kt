package com.turing.campsite.ui.screens.admin

import com.turing.campsite.data.model.Message
import com.turing.campsite.data.model.Reservation
import com.turing.campsite.ui.viewmodel.MessageLog
import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription



/**
 * AdminConversationHistoryScreen UI tests
 *
 * Tests back button and null case
 */
class AdminConversationHistoryScreenTest {

    @get:Rule

    val composeTestRule = createComposeRule()

    /**
     * Tests the back button
     */
    @Test
    fun adminConversationHistoryScreen_backButtonClicks() {

        var clicked = false

        composeTestRule.setContent {

            AdminConversationHistoryScreen(
                onBackClick = { clicked = true }
            )
        }

        // find back button and click
        composeTestRule.onNodeWithContentDescription("Back to message logs").performClick()
        assertTrue(clicked)
    }


    /**
     * Tests that no messages shows the not found message
     */
    @Test
    fun adminConversationHistoryScreen_showsNotFoundForBadId() {

        composeTestRule.setContent {

            // pass no messages to trigger the not found message
            AdminConversationHistoryScreen(

                messages = emptyList(),
                onBackClick = {}
            )
        }

        // check error text
        composeTestRule.onNodeWithText("Conversation not found.").assertIsDisplayed()
    }

    @Test
    fun loading_doesNotShowNotFound() {
        composeTestRule.setContent {
            AdminConversationHistoryScreen(onBackClick = {}, isLoading = true)
        }
        composeTestRule.onNodeWithText("Loading conversation…").assertIsDisplayed()
        composeTestRule.onNodeWithText("Conversation not found.").assertDoesNotExist()
    }

    @Test
    fun missingMetadata_doesNotAttributeMessageToEntrant() {
        composeTestRule.setContent {
            AdminConversationHistoryScreen(
                messages = listOf(Message(id = "m1", fromUserId = "owner1", body = "Hello")),
                onBackClick = {}
            )
        }
        composeTestRule.onNodeWithText("Unknown sender").assertIsDisplayed()
        composeTestRule.onNodeWithText("Entrant · Unknown").assertDoesNotExist()
    }

    @Test
    fun unexpectedSender_doesNotImpersonateEntrant() {
        val message = Message(id = "m1", fromUserId = "someoneElse", body = "Hello")
        composeTestRule.setContent {
            AdminConversationHistoryScreen(
                messages = listOf(message), onBackClick = {},
                log = MessageLog(Reservation(ownerId = "owner", entrantId = "entrant"),
                    "Owner", "Entrant", "Campsite", message, 1)
            )
        }
        composeTestRule.onNodeWithText("Unknown sender").assertIsDisplayed()
    }

    @Test
    fun failure_showsRetryInsteadOfNotFound() {
        var retried = false
        composeTestRule.setContent {
            AdminConversationHistoryScreen(onBackClick = {}, errorMessage = "offline", onRetry = { retried = true })
        }
        composeTestRule.onNodeWithText("Conversation not found.").assertDoesNotExist()
        composeTestRule.onNodeWithText("Retry").performClick()
        assertTrue(retried)
    }
}
