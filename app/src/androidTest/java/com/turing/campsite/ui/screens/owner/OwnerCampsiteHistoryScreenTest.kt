package com.turing.campsite.ui.screens.owner

import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText

//import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue


import com.turing.campsite.ui.viewmodel.ReservationViewModel


/**
 * OwnerCampsiteHistoryScreen UI tests
 *
 * Tests pretty much all buttons on the screen
 */

class OwnerCampsiteHistoryScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()


    /**
     * Tests back button
     */
    @Test
    fun ownerCampsiteHistoryScreen_backButtonClicks() {

        var backClicked = false

        val reservationViewModel = ReservationViewModel()

        composeTestRule.setContent {

            OwnerCampsiteHistoryScreen(
                reservationViewModel = reservationViewModel,
                onBackClick = { backClicked = true },

                onMessageClick = {},
                onRejectClick = {},
                reservations = emptyList()
            )
        }



        composeTestRule.onNodeWithContentDescription("Back to campsite details").performClick()

        assertTrue(backClicked)
    }


    /**
     * Tests switching tab to past
     */
    @Test
    fun ownerCampsiteHistoryScreen_pastTabClicks() {

        val reservationViewModel = ReservationViewModel()

        composeTestRule.setContent {

            OwnerCampsiteHistoryScreen(

                reservationViewModel = reservationViewModel,
                onBackClick = {},
                onMessageClick = {},

                onRejectClick = {},
                reservations = emptyList()
            )

        }



        composeTestRule.onNodeWithText("Past").performClick()

    }

}
