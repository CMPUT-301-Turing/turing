package com.turing.campsite.ui.screens.owner

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performClick
import com.turing.campsite.data.model.Campsite
import org.junit.Assert.assertNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Tests edit-form actions with local data, without reading or writing Firestore. */
class OwnerEditCampsiteScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val campsite = Campsite(
        id = "test_campsite_123",
        ownerId = "test_owner",
        name = "Test Campsite",
        maxOccupancy = 4,
        description = "A quiet campsite",
        location = "Edmonton",
        mapLocation = "53.5, -113.5",
        tags = listOf("Forest"),
        rulesText = "No fires",
        cancellationPolicy = "24 hours",
        confirmationRequired = false,
        active = true
    )

    @Test
    fun ownerEditCampsiteScreen_backButtonClicks() {
        var backClicked = false
        composeTestRule.setContent {
            OwnerEditCampsiteScreen(
                currentCampsite = campsite,
                onBackClick = { backClicked = true },
                onUpdate = { error("Back must not save changes") }
            )
        }

        composeTestRule.onNodeWithContentDescription("Back").performClick()
        assertTrue(backClicked)
    }

    @Test
    fun ownerEditCampsiteScreen_updateButtonClicks() {
        var updatedCampsite: Campsite? = null
        composeTestRule.setContent {
            OwnerEditCampsiteScreen(
                currentCampsite = campsite,
                onBackClick = { error("The form must wait for persistence before navigating") },
                onUpdate = { updatedCampsite = it }
            )
        }

        composeTestRule.onNodeWithText(campsite.name).assertIsDisplayed()
        composeTestRule.onNodeWithText(campsite.name).performTextReplacement("Updated Campsite")
        composeTestRule.onNodeWithText("Update").performClick()
        assertEquals(campsite.copy(name = "Updated Campsite"), updatedCampsite)
    }

    @Test
    fun ownerEditCampsiteScreen_cancelButtonClicks() {
        var cancelClicked = false
        composeTestRule.setContent {
            OwnerEditCampsiteScreen(
                currentCampsite = campsite,
                onBackClick = { cancelClicked = true },
                onUpdate = { error("Cancel must not save changes") }
            )
        }

        composeTestRule.onNodeWithText("Cancel").performClick()
        assertTrue(cancelClicked)
    }

    @Test
    fun ownerEditCampsiteScreen_blankName_doesNotSubmit() {
        var submitted: Campsite? = null
        composeTestRule.setContent {
            OwnerEditCampsiteScreen(campsite, onBackClick = {}, onUpdate = { submitted = it })
        }

        composeTestRule.onNodeWithText(campsite.name).performTextReplacement("   ")
        composeTestRule.onNodeWithText("Update").performClick()
        composeTestRule.onNodeWithText("Campsite needs a name").assertIsDisplayed()
        assertNull(submitted)
    }

    @Test
    fun ownerEditCampsiteScreen_invalidOccupancy_requiresCorrection() {
        var submitted: Campsite? = null
        composeTestRule.setContent {
            OwnerEditCampsiteScreen(campsite, onBackClick = {}, onUpdate = { submitted = it })
        }

        val occupancyField = composeTestRule.onNode(hasSetTextAction() and hasText("people"))
        for (value in listOf("", "0", "-1", "abc", "2147483648")) {
            occupancyField.performScrollTo().performTextReplacement(value)
            composeTestRule.onNodeWithText("Update").performClick()
            composeTestRule.onNodeWithText("Maximum occupancy must be a positive whole number").assertIsDisplayed()
            assertNull(submitted)
        }
        occupancyField.performTextReplacement("6")
        composeTestRule.onNodeWithText("Update").performClick()
        assertEquals(campsite.copy(maxOccupancy = 6), submitted)
    }
}
