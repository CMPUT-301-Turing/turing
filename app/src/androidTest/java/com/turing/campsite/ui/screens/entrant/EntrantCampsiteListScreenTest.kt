package com.turing.campsite.ui.screens.entrant

import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue


import com.turing.campsite.ui.viewmodel.ReservationViewModel

/**
 * EntrantCampsiteListScreen UI tests
 */
class EntrantCampsiteListScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun entrantCampsiteListScreen_rendersHeader() {


        // move view model outside the setContent block
        val reservationViewModel = ReservationViewModel()

        composeTestRule.setContent {
            EntrantCampsiteListScreen(
                reservationViewModel = reservationViewModel
            )
        }

        composeTestRule.onNodeWithText("Campsite lists").assertIsDisplayed()
    }

    /**
     * Tests that the Map button opens the reservation map
     */
    @Test
    fun entrantCampsiteListScreen_mapButtonClicks() {

        var clicked = false
        val reservationViewModel = ReservationViewModel()

        composeTestRule.setContent {
            EntrantCampsiteListScreen(
                reservationViewModel = reservationViewModel,
                onMapClick = { clicked = true }
            )
        }

        composeTestRule.onNodeWithText("Map").performClick()

        assertTrue(clicked)
    }
}
