/* AI Assistance Disclosure: OpenAI, ChatGPT (GPT-6), 2026-11-28.
 * Scope: Existing leave test covers campsite-based membership loading and preserving other entrants.
 */
package com.turing.campsite.ui.viewmodel

import com.google.firebase.firestore.DocumentReference
import com.google.firebase.Timestamp
import com.turing.campsite.data.model.Lottery
import com.turing.campsite.data.model.LotteryEntry
import com.turing.campsite.data.model.LotteryStatus
import com.turing.campsite.data.repository.LotteryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.doReturn
import org.mockito.Mockito.doThrow
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify

@OptIn(ExperimentalCoroutinesApi::class)
class LotteryViewModelTest {

    private lateinit var repository: LotteryRepository
    private lateinit var viewModel: LotteryViewModel
    private lateinit var lottery: Lottery
    private lateinit var entry: LotteryEntry


    // Set up a fake repository, one open lottery and one entry before every single test
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher()) // run background calls right away
        repository = mock(LotteryRepository::class.java)
        viewModel = LotteryViewModel(repository)
        lottery = Lottery(
            name = "Test Lottery",
            id = "l1",
            ownerId = "owner1",
            campsiteID = listOf("TestCampsite"),
            registrationStart = Timestamp(1000L, 0),
            registrationEnd = Timestamp(2000L, 0),
            bookingStart = Timestamp(3000L, 0),
            bookingEnd = Timestamp(4000L, 0),
            winnerCount = 2,
            capOn = false,
            lotteryCap = 0,
            status = "closed"
        )
        entry = LotteryEntry(id = "u1", entrantId = "u1")
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadOpen_oneLottery_fillsList() = runBlocking<Unit> {
        doReturn(listOf(lottery)).`when`(repository).listOpen()

        viewModel.loadOpen()

        assertEquals(listOf(lottery), viewModel.lotteries)
    }

    @Test
    fun loadOpen_repositoryFails_setsErrorMessage() = runBlocking<Unit> {
        doThrow(IllegalStateException("no internet")).`when`(repository).listOpen()

        viewModel.loadOpen()

        assertEquals("no internet", viewModel.errorMessage)
        assertTrue(viewModel.lotteries.isEmpty())
    }

    @Test
    fun loadForOwner_ownerHasOne_fillsList() = runBlocking<Unit> {
        val owner = mock(DocumentReference::class.java)
        doReturn("owner1").`when`(owner).id
        doReturn(listOf(lottery)).`when`(repository).listByOwner(owner)

        viewModel.loadForOwner(owner)

        assertEquals(listOf(lottery), viewModel.ownerLot)
        verify(repository).listByOwner(owner)
    }

    @Test
    fun loadForOwner_repositoryFails_setsErrorMessage() = runBlocking<Unit> {
        val owner = mock(DocumentReference::class.java)
        doReturn("owner1").`when`(owner).id
        doThrow(IllegalStateException("no internet")).`when`(repository).listByOwner(owner)

        viewModel.loadForOwner(owner)

        assertEquals("no internet", viewModel.errorMessage)
        assertTrue(viewModel.ownerLot.isEmpty())
    }

    @Test
    fun loadForOwner_byUid_fillsOwnerList() = runBlocking<Unit> {
        doReturn(listOf(lottery)).`when`(repository).listByOwner("owner1")
        viewModel.loadForOwner("owner1")
        assertEquals(listOf(lottery), viewModel.ownerLot)
        verify(repository).listByOwner("owner1")
    }

    @Test
    fun select_entrantOnWaitlist_hasJoinedTrue() = runBlocking<Unit> {
        doReturn(lottery).`when`(repository).getLottery("l1")
        doReturn(listOf(entry)).`when`(repository).listEntries("l1")

        viewModel.select("l1", "u1")

        assertEquals(lottery, viewModel.selectedLottery)
        assertEquals(1, viewModel.entries.size)
        assertTrue(viewModel.hasJoined) // u1 is on the waitlist
    }

    @Test
    fun select_entrantNotOnWaitlist_hasJoinedFalse() = runBlocking<Unit> {
        doReturn(lottery).`when`(repository).getLottery("l1")
        doReturn(listOf(entry)).`when`(repository).listEntries("l1")

        viewModel.select("l1", "someoneElse")

        assertFalse(viewModel.hasJoined)
    }

    @Test
    fun select_lotteryMissing_setsErrorMessage() = runBlocking<Unit> {
        doReturn(null).`when`(repository).getLottery("gone")

        viewModel.select("gone", "u1")

        assertNull(viewModel.selectedLottery)
        assertEquals("Lottery not found", viewModel.errorMessage)
    }

    @Test
    fun add_newLottery_savedAndAddedToList() = runBlocking<Unit> {
        doReturn("l1").`when`(repository).add(lottery)

        viewModel.add(lottery)

        verify(repository).add(lottery)
        assertEquals(listOf(lottery), viewModel.lotteries)
    }

    @Test
    fun update_lotteryInList_replacesOldCopy() = runBlocking<Unit> {
        doReturn(listOf(lottery)).`when`(repository).listOpen()
        viewModel.loadOpen()
        val edited = lottery.copy(winnerCount = 5)

        doReturn(edited).`when`(repository).update(edited)
        viewModel.update(edited)

        verify(repository).update(edited)
        assertEquals(5, viewModel.lotteries[0].winnerCount) // was 2
    }

    @Test
    fun setStatus_closed_updatesList() = runBlocking<Unit> {
        doReturn(listOf(lottery)).`when`(repository).listOpen()
        viewModel.loadOpen()

        viewModel.setStatus("l1", LotteryStatus.CLOSED)

        verify(repository).setStatus("l1", "closed") // stored in lower case
        assertEquals("closed", viewModel.lotteries[0].status)
    }

    @Test
    fun join_waitlistHasRoom_successful() = runBlocking<Unit> {
        doReturn(true).`when`(repository).join("l1", "u1")
        doReturn(listOf(entry)).`when`(repository).listEntries("l1")

        viewModel.join("l1", "u1")

        assertTrue(viewModel.hasJoined)
        assertEquals(1, viewModel.entries.size)
        assertNull(viewModel.errorMessage)
    }

    @Test
    fun join_waitlistFull_unsuccessful() = runBlocking<Unit> {
        doReturn(false).`when`(repository).join("l1", "u1")

        viewModel.join("l1", "u1")

        assertFalse(viewModel.hasJoined)
        assertEquals("Could not join, the waitlist is full", viewModel.errorMessage)
    }

    @Test
    fun leave_entrantOnWaitlist_removedFromEntries() = runBlocking<Unit> {
        val otherEntry = entry.copy(id = "u2", entrantId = "u2")
        doReturn(lottery).`when`(repository).findLot("campsite-1")
        doReturn(listOf(entry, otherEntry)).`when`(repository).listEntries("l1")
        viewModel.selectWithCampID("campsite-1", "u1")
        assertTrue(viewModel.hasJoined)

        viewModel.leave("l1", "u1")

        verify(repository).leave("l1", "u1")
        assertFalse(viewModel.hasJoined)
        assertEquals(listOf(otherEntry), viewModel.entries)
        assertNull(viewModel.errorMessage)
    }
}
