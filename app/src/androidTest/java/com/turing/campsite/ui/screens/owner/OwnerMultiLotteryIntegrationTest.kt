package com.turing.campsite.ui.screens.owner

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.compose.*
import com.google.firebase.Timestamp
import com.turing.campsite.data.model.Campsite
import com.turing.campsite.data.model.Lottery
import com.turing.campsite.ui.components.LotteryFormData
import com.turing.campsite.ui.mapper.toLotteryFormData
import com.turing.campsite.ui.viewmodel.LotteryViewModel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.util.Date

class OwnerMultiLotteryIntegrationTest {
    @get:Rule val compose = createComposeRule()
    private fun openLottery() = Lottery(id = "shared", ownerId = "organizer", name = "River lottery", multi = true,
        campsiteID = listOf("organizer-site"), status = "active", winnerCount = 2,
        registrationStart = Timestamp(Date(System.currentTimeMillis() - 3600000)),
        registrationEnd = Timestamp(Date(System.currentTimeMillis() + 3600000)))
    private fun scrollTo(text: String) = compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
    private fun showDetails(lottery: Lottery, uid: String) {
        compose.setContent {
            OwnerLotteryDetailsScreen(lottery, emptyList(), emptyList(), {}, {}, {}, currentOwnerId = uid,
                entrantNames = mapOf("entrant" to "Name preserved"))
        }
    }
    @Test fun organizerSeesEditLottery() {
        showDetails(openLottery(), "organizer")
        scrollTo("Edit Lottery")
        compose.onNodeWithText("Edit Lottery").assertIsDisplayed()
        compose.onNodeWithText("Add Campsites").assertDoesNotExist()
    }
    @Test fun eligibleNonOrganizerSeesAddCampsites() {
        showDetails(openLottery(), "participant")
        scrollTo("Add Campsites")
        compose.onNodeWithText("Add Campsites").assertIsDisplayed()
        compose.onNodeWithText("Edit Lottery").assertDoesNotExist()
    }
    @Test fun singleOwnerLotteryDoesNotOfferParticipation() {
        showDetails(openLottery().copy(multi = false), "participant")
        compose.onNode(hasScrollToNodeAction()).performTouchInput { swipeUp() }
        compose.onNodeWithText("Add Campsites").assertDoesNotExist()
    }
    @Test fun closedOrGatedLotteryDoesNotOfferParticipation() {
        var lottery by mutableStateOf(openLottery().copy(status = "drawn"))
        compose.setContent { OwnerLotteryDetailsScreen(lottery, emptyList(), emptyList(), {}, {}, {}, currentOwnerId = "participant") }
        compose.onNode(hasScrollToNodeAction()).performTouchInput { swipeUp() }
        compose.onNodeWithText("Add Campsites").assertDoesNotExist()
        compose.runOnIdle { lottery = openLottery().copy(removingCampsiteIds = listOf("organizer-site")) }
        compose.onNodeWithText("Add Campsites").assertDoesNotExist()
    }
    @Test fun formEditsOnlyOwnSitesAndCanWithdrawWhilePreservingInvisibleLinks() {
        val initial = openLottery().copy(campsiteID = listOf("organizer-site", "own-site", "unseen-third-site"),
            ownerList = listOf("participant", "third")).toLotteryFormData()
        var submitted: LotteryFormData? = null
        compose.setContent {
            OwnerMultiLotteryScreen(LotteryViewModel(), currentOwnerId = "participant", initialData = initial,
                campsites = listOf(Campsite(id = "own-site", ownerId = "participant", name = "My site"),
                    Campsite(id = "third-site", ownerId = "third", name = "Other owner's site")),
                onBackClick = {}, onUpdateClick = { submitted = it })
        }
        compose.onNodeWithText("Other owner's site").assertDoesNotExist()
        compose.onNodeWithText("Save Changes").assertIsNotEnabled()
        compose.onNodeWithText("My site").performScrollTo().performClick()
        compose.onNodeWithText("Save Changes").assertIsEnabled().performClick()
        assertEquals(setOf("organizer-site", "unseen-third-site"), submitted?.selectedCampsiteIds)
        assertEquals(initial.ownersList, submitted?.ownersList)
    }
    @Test fun saveIsDisabledWhileSavingAndErrorsRemainVisible() {
        compose.setContent {
            OwnerMultiLotteryScreen(LotteryViewModel(), currentOwnerId = "participant", initialData = openLottery().toLotteryFormData(),
                campsites = listOf(Campsite(id = "own-site", ownerId = "participant", name = "My site")),
                onBackClick = {}, isSaving = true, errorMessage = "Campsite deletion is in progress")
        }
        compose.onNodeWithText("My site").performScrollTo().performClick()
        compose.onNodeWithText("Save Changes").assertIsNotEnabled()
        compose.onNodeWithText("Campsite deletion is in progress").assertIsDisplayed()
    }
    @Test fun openListShowsEmptyLoadingAndFailureStates() {
        var loading by mutableStateOf(true)
        var error by mutableStateOf<String?>(null)
        compose.setContent { OwnerOpenLotteriesScreen(emptyList(), {}, {}, isLoading = loading, errorMessage = error) }
        compose.onNodeWithText("No open multi-owner lotteries.").assertDoesNotExist()
        compose.runOnIdle { loading = false; error = "Could not load lotteries" }
        compose.onNodeWithText("Could not load lotteries").assertIsDisplayed()
        compose.runOnIdle { error = null }
        compose.onNodeWithText("No open multi-owner lotteries.").assertIsDisplayed()
    }
    @Test fun browseDetailsFormSaveReturnsToDetails() {
        var saved: LotteryFormData? = null
        compose.setContent {
            val nav = rememberNavController()
            val lottery = remember { openLottery() }
            NavHost(nav, startDestination = "browse") {
                composable("browse") { OwnerOpenLotteriesScreen(listOf(lottery), {}, { nav.navigate("details") }) }
                composable("details") {
                    OwnerLotteryDetailsScreen(lottery, emptyList(), emptyList(), {}, {}, {},
                        currentOwnerId = "participant", onMultiLotteryClick = { nav.navigate("participation") })
                }
                composable("participation") {
                    OwnerMultiLotteryScreen(LotteryViewModel(), currentOwnerId = "participant", initialData = lottery.toLotteryFormData(),
                        campsites = listOf(Campsite(id = "own-site", ownerId = "participant", name = "My site")),
                        onBackClick = { nav.popBackStack() }, onUpdateClick = { saved = it; nav.popBackStack() })
                }
            }
        }
        compose.onNodeWithText("River lottery").performClick()
        scrollTo("Add Campsites")
        compose.onNodeWithText("Add Campsites").performClick()
        compose.onNodeWithText("My site").performScrollTo().performClick()
        compose.onNodeWithText("Save Changes").performClick()
        compose.waitForIdle()
        assertTrue(saved?.selectedCampsiteIds?.contains("own-site") == true)
        scrollTo("Add Campsites")
        compose.onNodeWithText("Add Campsites").assertIsDisplayed()
    }
}
