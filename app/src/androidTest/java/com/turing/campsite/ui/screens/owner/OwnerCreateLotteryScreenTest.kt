package com.turing.campsite.ui.screens.owner

import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.turing.campsite.data.model.Campsite
import com.turing.campsite.ui.components.LotteryFormData
import com.turing.campsite.ui.viewmodel.LotteryViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue




/**
 * OwnerCreateLotteryScreen UI tests
 *
 * Tests the buttons to make sure they work
 */
class OwnerCreateLotteryScreenTest {


    @get:Rule


    val composeTestRule = createComposeRule()



    /**
     * Tests back button
     */
    @Test
    fun ownerCreateLotteryScreen_backButtonClicks()
    {

        var backClicked = false
        val lotteryViewModel = LotteryViewModel()


        composeTestRule.setContent {


            OwnerCreateLotteryScreen(
                onBackClick = { backClicked = true },
                lotteryViewModel = lotteryViewModel

            )
        }


        composeTestRule.onNodeWithContentDescription("Back").performClick()


        assertTrue(backClicked)
    }



    /**
     * Tests publish button
     */
    @Test
    fun ownerCreateLotteryScreen_publishButtonClicks() {


        //
        var published: LotteryFormData? = null
        val lotteryViewModel = LotteryViewModel()
        val campsite = Campsite(id = "c1", ownerId = "owner1", name = "Riverbend")


        composeTestRule.setContent {

            OwnerCreateLotteryScreen(

                onBackClick = {},
                onPublishClick = { published = it },
                campsites = listOf(campsite),
                lotteryViewModel = lotteryViewModel

            )

        }


        composeTestRule.onNodeWithText(campsite.name).performScrollTo().performClick()
        composeTestRule.onNodeWithText("Publish Lottery").performClick()


        assertEquals(setOf(campsite.id), published?.selectedCampsiteIds)
    }

    @Test
    fun ownerCreateLotteryScreen_withoutSelectedCampsite_doesNotPublish() {
        var published = false
        val lotteryViewModel = LotteryViewModel()
        composeTestRule.setContent {
            OwnerCreateLotteryScreen(
                lotteryViewModel = lotteryViewModel,
                onBackClick = {},
                onPublishClick = { published = true }
            )
        }
        composeTestRule.onNodeWithText("Publish Lottery").performClick()
        assertFalse(published)
    }
}
