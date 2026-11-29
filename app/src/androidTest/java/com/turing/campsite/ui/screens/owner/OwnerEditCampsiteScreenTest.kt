package com.turing.campsite.ui.screens.owner

import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.turing.campsite.ui.viewmodel.CampsiteViewModel
import org.junit.Assert.assertTrue




/**
 * OwnerEditCampsiteScreen UI tests
 *
 * Tests pretty much all buttons on the screen
 */
class OwnerEditCampsiteScreenTest {



    @get:Rule
    val composeTestRule = createComposeRule()

    private val dummyCampsiteId = "test_campsite_123"
    private val realViewModel = CampsiteViewModel()

    /**
     * Tests back button
     */
    @Test
    fun ownerEditCampsiteScreen_backButtonClicks() {

        var backClicked = false


        composeTestRule.setContent {



            OwnerEditCampsiteScreen(

                onBackClick = { backClicked = true },
                campsiteId = dummyCampsiteId,
                campsiteViewModel = realViewModel
            )
        }


        composeTestRule.onNodeWithContentDescription("Back").performClick()


        assertTrue(backClicked)
    }



    /**
     * Tests update button
     */
    @Test
    fun ownerEditCampsiteScreen_updateButtonClicks() {

        var updateClicked = false


        composeTestRule.setContent {

            OwnerEditCampsiteScreen(
                onBackClick = {},
                campsiteId = dummyCampsiteId,
                campsiteViewModel = realViewModel,
            )

        }


        composeTestRule.onNodeWithText("Update").performClick()


        assertTrue(updateClicked)
    }



    /**
     * Tests cancel button
     */
    @Test
    fun ownerEditCampsiteScreen_cancelButtonClicks() {

        var cancelClicked = false



        composeTestRule.setContent {

            OwnerEditCampsiteScreen(
                onBackClick = { cancelClicked = true },
                campsiteId = dummyCampsiteId,
                campsiteViewModel = realViewModel
            )
        }



        // find cancel and click it
        composeTestRule.onNodeWithText("Cancel").performClick()



        assertTrue(cancelClicked)

    }

}