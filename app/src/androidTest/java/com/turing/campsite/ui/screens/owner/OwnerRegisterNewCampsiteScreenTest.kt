import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue



        }

        // fill in the required fields so validation passes
        composeTestRule.onNodeWithText("Enter campsite name").performTextInput("Test Campsite")
        composeTestRule.onNodeWithText("e.g. 8").performTextInput("4")

        // find publish button by text
        composeTestRule.onNodeWithText("Publish").performClick()
        assertTrue(clicked)
    }

    /**
     * Tests that publishing an empty form is blocked by validation
     */
    @Test
    fun ownerRegisterNewCampsiteScreen_emptyFormDoesNotPublish() {

        var clicked = false

        composeTestRule.setContent {

            OwnerRegisterNewCampsiteScreen(
                onBackClick = {},

                onPublishClick = { clicked = true }
            )

        }

        composeTestRule.onNodeWithText("Publish").performClick()

        assertFalse(clicked)
        composeTestRule.onNodeWithText("Campsite needs a name").assertExists()
    }

}
