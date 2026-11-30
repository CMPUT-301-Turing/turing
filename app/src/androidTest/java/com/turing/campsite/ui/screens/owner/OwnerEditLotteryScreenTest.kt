package com.turing.campsite.ui.screens.owner

import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsDisplayed
import com.turing.campsite.ui.viewmodel.LotteryViewModel
import org.junit.Assert.assertTrue
import com.turing.campsite.data.model.Campsite
import com.turing.campsite.ui.components.LotteryFormData
import org.junit.Assert.assertEquals

/**
 * OwnerEditLotteryScreen UI tests
 *
 * Tests the buttons to make sure they work
 */
class OwnerEditLotteryScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()



    /**
     * Tests back button
     */
    @Test
    fun ownerEditLotteryScreen_backButtonClicks() {

        var backClicked = false
        val lotteryViewModel = LotteryViewModel()


        composeTestRule.setContent {

            OwnerEditLotteryScreen(
                currentOwnerId = "owner1",
                onBackClick = { backClicked = true },
                lotteryViewModel = lotteryViewModel
            )
        }


        // find back button and click it
        composeTestRule.onNodeWithContentDescription("Back").performClick()


        assertTrue(backClicked)
    }



    /**
     * Tests update button
     */
    @Test
    fun ownerEditLotteryScreen_updateButtonClicks() {

        var submitted: LotteryFormData? = null
        val lotteryViewModel = LotteryViewModel()
        val initialData = LotteryFormData(
            ownerId = "owner1", selectedCampsiteIds = setOf("c1"), numberOfWinners = "2"
        )


        composeTestRule.setContent {

            OwnerEditLotteryScreen(
                currentOwnerId = "owner1",
                campsites = listOf(Campsite(id = "c1", ownerId = "owner1", name = "Riverbend")),
                initialData = initialData,
                onBackClick = {},

                onUpdateClick = { submitted = it },
                lotteryViewModel = lotteryViewModel

            )
        //
        }


        composeTestRule.onNodeWithText("Update Lottery").performClick()


        assertEquals(initialData, submitted)
    }



    /**
     * Tests title on screen
     */
    @Test
    fun ownerEditLotteryScreen_rendersTitle() {
        val lotteryViewModel = LotteryViewModel()

        composeTestRule.setContent {


            OwnerEditLotteryScreen(
                currentOwnerId = "owner1",

                onBackClick = {},
                lotteryViewModel = lotteryViewModel
            )
        }



        //c
        composeTestRule.onNodeWithText("Edit Lottery").assertIsDisplayed()


    }
}
