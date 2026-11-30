package com.turing.campsite.ui.screens.owner

import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText

import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertTrue
import com.turing.campsite.data.model.Campsite
import com.turing.campsite.data.model.Lottery
import org.junit.Assert.assertEquals



/**
 * OwnerCampsiteFullDetailScreen UI tests
 *
 * Tests pretty much all buttons on the screen
 */

class OwnerCampsiteFullDetailScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testCampsite = Campsite(
        id = "c1",
        name = "Riverbend Glade",
        location = "Dartmoor, Devon",
        maxOccupancy = 10,
        description = "Beautiful riverside cabin with a lot room for your friends.",
        tags = listOf("Riverside", "Party Friendly", "Pets Allowed"),
        rulesText = "Don't leave the doors unlocked"
    )



    /**
     * Tests back button
     */

    @Test
    fun ownerCampsiteFullDetailScreen_backButtonClicks()
    {

        var backClicked = false


        composeTestRule.setContent {

            OwnerCampsiteFullDetailScreen(
                campsite = testCampsite,
                lotteries = emptyList(),


                onBackClick = { backClicked = true },


                onEditClick = {},
                onQRCodeClick = {},
                onEditLotteryClick = {},
                
                onLotteryClick = {},
                onReservationsClick = {}
            )

        }


        // click button
        composeTestRule.onNodeWithContentDescription("Back to owner home").performClick()



        // check if clicked
        assertTrue(backClicked)
    }





    /**
     * Tests edit campsite button
     */

    @Test
    fun ownerCampsiteFullDetailScreen_editCampsiteClicks()
    {

        var editClicked = false



        composeTestRule.setContent {

            OwnerCampsiteFullDetailScreen(
                campsite = testCampsite,
                lotteries = emptyList(),
                onBackClick = {},

                onEditClick = { editClicked = true },

                onQRCodeClick = {},
                onEditLotteryClick = {},

                onLotteryClick = {},
                onReservationsClick = {}
            )

        }


        // click
        composeTestRule.onNodeWithText("Edit Campsite").performClick()



        //check if clicked
        assertTrue(editClicked)
    }



    /**
     * Tests lottery link button
     */

    @Test
    fun ownerCampsiteFullDetailScreen_lotteryLinkClicks()
    {

        var clickedLotteryId: String? = null
        val lottery = Lottery(id = "lottery1", name = "Riverbend Lottery", campsiteID = listOf(testCampsite.id))



        composeTestRule.setContent {


            OwnerCampsiteFullDetailScreen(
                campsite = testCampsite,
                lotteries = listOf(lottery),

                onBackClick = {},
                onEditClick = {},
                onQRCodeClick = {},
                onEditLotteryClick = {},

                onLotteryClick = { clickedLotteryId = it },

                onReservationsClick = {}
            )

        }


        // the link is at the bottom of the page, so scroll down to it first
        composeTestRule.onNodeWithText(lottery.name).performScrollTo()

        // click the button
        composeTestRule.onNodeWithText(lottery.name).performClick()

        // check if clicked
        assertEquals(lottery.id, clickedLotteryId)
    }
}
