package com.turing.campsite.ui.viewmodel

import com.turing.campsite.data.model.Lottery
import com.turing.campsite.data.repository.LotteryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.*

@OptIn(ExperimentalCoroutinesApi::class)
class LotteryParticipationViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = mock(LotteryRepository::class.java)
    private lateinit var model: LotteryViewModel
    @Before fun setup() { Dispatchers.setMain(dispatcher); model = LotteryViewModel(repository) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun browseDoesNotOverwriteGeneralLotteries() = runTest(dispatcher) {
        val general = Lottery(id = "general")
        val multi = Lottery(id = "multi", multi = true)
        doReturn(listOf(general)).`when`(repository).listOpen()
        doReturn(listOf(multi)).`when`(repository).listMultiLotteries()
        model.loadOpen(); runCurrent()
        model.loadMulti(); runCurrent()
        assertEquals(listOf(general), model.lotteries)
        assertEquals(listOf(multi), model.multiLotteries)
    }
    @Test fun repeatedPendingSubmit_performsOneParticipationWriteAndNoFullUpdate() = runTest(dispatcher) {
        val saved = Lottery(id = "lottery", ownerId = "organizer", ownerList = listOf("participant"), campsiteID = listOf("site-a", "site-b"))
        doReturn(saved).`when`(repository).getLottery("lottery")
        doReturn(emptyList<Any>()).`when`(repository).listEntries("lottery")
        model.select("lottery", "participant"); runCurrent()
        doReturn(saved).`when`(repository).updateParticipation("lottery", "participant", listOf("site-b"))
        var completions = 0
        model.updateParticipation("lottery", "participant", listOf("site-b")) { completions++ }
        model.updateParticipation("lottery", "participant", listOf("site-b")) { completions++ }
        assertTrue(model.isLoading)
        runCurrent()
        verify(repository, times(1)).updateParticipation("lottery", "participant", listOf("site-b"))
        verify(repository, never()).update(any(Lottery::class.java) ?: Lottery())
        assertEquals(saved, model.selectedLottery)
        assertEquals(1, completions)
        assertFalse(model.isLoading)
    }
    @Test fun failedParticipation_showsErrorAndDoesNotNavigateAway() = runTest(dispatcher) {
        doThrow(IllegalStateException("Campsite deletion is in progress")).`when`(repository)
            .updateParticipation("lottery", "participant", emptyList())
        var navigated = false
        model.updateParticipation("lottery", "participant", emptyList()) { navigated = true }
        runCurrent()
        assertFalse(navigated)
        assertFalse(model.isLoading)
        assertEquals("Campsite deletion is in progress", model.errorMessage)
    }
}
