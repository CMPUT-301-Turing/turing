package com.turing.campsite.ui.screens.admin

import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import com.turing.campsite.data.model.Message
import com.turing.campsite.data.model.Reservation
import com.turing.campsite.data.model.ReservationStatus
import com.turing.campsite.ui.viewmodel.MessageLog


/**
 * AdminMessageLogScreen UI test
 *
 * Testing the functionality of buttons and the reservation filters
 */
class AdminMessageLogScreenTest {

    // one chat about an active reservation and one about a finished stay
    private val logs = listOf(
        MessageLog(
            reservation = Reservation(id = "r1", status = ReservationStatus.ACTIVE),
            ownerName = "John Smith",
            entrantName = "Jane Doe",
            campsiteName = "Banff Campsite",
            lastMessage = Message(id = "m1", body = "Perfect, see you at 3 PM tomorrow! Thanks for your help."),
            messageCount = 4
        ),
        MessageLog(
            reservation = Reservation(id = "r2", status = ReservationStatus.COMPLETED),
            ownerName = "Ann Lee",
            entrantName = "Bob Ray",
            campsiteName = "Lake Camp",
            lastMessage = Message(id = "m2", body = "Glad you enjoyed your stay."),
            messageCount = 2
        )
    )

    // ...
    @get:Rule
    val composeTestRule = createComposeRule()

    /**
     * Test if screen show the important text from sample data
     */
    @Test
    fun adminMessageLogScreen_displaysCorrectText() {
        composeTestRule.setContent {

            AdminMessageLogScreen(
                onBackClick = {},

                onConversationClick = {},
                logs = logs
            )
        }

        // check header and search bar
        composeTestRule.onNodeWithText("Message Logs").assertIsDisplayed()

        composeTestRule.onNodeWithText("Search sender or receiver").assertIsDisplayed()



        // check sample data visible

        // every card shows the owner line, so look at the first one
        composeTestRule.onAllNodesWithText("Owner: John Smith →").onFirst().assertIsDisplayed()

        composeTestRule.onAllNodesWithText("Entrant: Jane Doe").onFirst().assertIsDisplayed()

        // the newest message text
        composeTestRule.onNodeWithText("Perfect, see you at 3 PM tomorrow! Thanks for your help.").assertIsDisplayed()
    }



    /**
     * Tests if back button triggers the callback correctly
     */
    @Test
    fun adminMessageLogScreen_backButtonClicks() {

        var backWasClicked = false

        composeTestRule.setContent {

            AdminMessageLogScreen(
                onBackClick = { backWasClicked = true },
                onConversationClick = {},
                logs = logs
            )
        }

        // Click back arrow
        composeTestRule.onNodeWithContentDescription("Back to admin home").performClick()

        assertTrue(backWasClicked)
    }



    /**
     * Tests if clicking a message box trigger onConversationClick with correct ID
     */
    @Test
    fun adminMessageLogScreen_boxClickPassesCorrectId() {

        var clickedId = ""

        composeTestRule.setContent {
            AdminMessageLogScreen(
                onBackClick = {},

                onConversationClick = { id -> clickedId = id },
                logs = logs
            )
        }

        // click first owner
        composeTestRule.onNodeWithText("Perfect, see you at 3 PM tomorrow! Thanks for your help.").performClick()

        // check if it passed the reservation id
        assertEquals("r1", clickedId)
    }

    /**
     * Test that the filters show chats by reservation status
     */
    @Test
    fun adminMessageLogScreen_filterButtonsCanBeClicked() {

        composeTestRule.setContent {
            AdminMessageLogScreen(
                onBackClick = {},
                onConversationClick = {},
                logs = logs
            )
        }

        // active only shows the active reservation's chat
        composeTestRule.onNodeWithText("Active Reservations").performClick()
        composeTestRule.onNodeWithText("Perfect, see you at 3 PM tomorrow! Thanks for your help.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Glad you enjoyed your stay.").assertDoesNotExist()

        // inactive only shows the finished stay's chat
        composeTestRule.onNodeWithText("Inactive Reservations").performClick()
        composeTestRule.onNodeWithText("Glad you enjoyed your stay.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Perfect, see you at 3 PM tomorrow! Thanks for your help.").assertDoesNotExist()
    }
}