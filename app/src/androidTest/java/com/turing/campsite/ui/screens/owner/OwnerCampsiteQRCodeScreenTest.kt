package com.turing.campsite.ui.screens.owner

import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.turing.campsite.ui.viewmodel.CampsiteViewModel

/**
 * OwnerCampsiteQRCodeScreen UI tests
 */
class OwnerCampsiteQRCodeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val realViewModel = CampsiteViewModel()

    private val dummyCampsiteId = "test_campsite_123"

    /**
     * Tests back button
     */
    @Test
    fun ownerCampsiteQRCodeScreen_backButtonClicks() {
        var backClicked = false

        composeTestRule.setContent {
            OwnerCampsiteQRCodeScreen(
                onBackClick = { backClicked = true },
                campsiteViewModel = realViewModel, // 👈 Pass the real ViewModel
                campsiteId = dummyCampsiteId // 👈 Pass the dummy string
            )
        }

        composeTestRule.onNodeWithContentDescription("Back to campsite details").performClick()
        assertTrue(backClicked)
    }

}
