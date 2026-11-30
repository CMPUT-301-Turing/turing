package com.turing.campsite.ui.viewmodel

import com.google.firebase.Timestamp
import com.turing.campsite.data.model.Message
import com.turing.campsite.data.model.Reservation
import com.turing.campsite.data.model.User
import com.turing.campsite.data.repository.CampsiteRepository
import com.turing.campsite.data.repository.MessageRepository
import com.turing.campsite.data.repository.ReservationRepository
import com.turing.campsite.data.repository.UserRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.doReturn
import org.mockito.Mockito.doThrow
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.junit.Assert.assertNull
import org.mockito.Mockito.verify

@OptIn(ExperimentalCoroutinesApi::class)
class MessageViewModelTest {

    private lateinit var repository: MessageRepository
    private lateinit var reservationRepository: ReservationRepository
    private lateinit var userRepository: UserRepository
    private lateinit var viewModel: MessageViewModel
    private lateinit var question: Message
    private lateinit var answer: Message

    // Set up a fake repository and a two message chat before every single test
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher()) // run background calls right away
        repository = mock(MessageRepository::class.java)
        reservationRepository = mock(ReservationRepository::class.java)
        userRepository = mock(UserRepository::class.java)
        viewModel = MessageViewModel(
            repository,
            reservationRepository,
            userRepository,
            mock(CampsiteRepository::class.java)
        )
        question = Message(id = "m1", reservationId = "r1", fromUserId = "u1", body = "Is there parking?")
        answer = Message(id = "m2", reservationId = "r1", fromUserId = "owner1", body = "Yes, two spots.")
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadForReservation_twoMessages_fillsList() = runBlocking<Unit> {
        doReturn(listOf(question, answer)).`when`(repository).listForReservation("r1")

        viewModel.loadForReservation("r1")

        assertEquals(listOf(question, answer), viewModel.messages)
    }

    @Test
    fun loadForReservation_repositoryFails_setsErrorMessage() = runBlocking<Unit> {
        doThrow(IllegalStateException("no internet")).`when`(repository).listForReservation("r1")

        viewModel.loadForReservation("r1")

        assertEquals("no internet", viewModel.errorMessage)
        assertTrue(viewModel.messages.isEmpty())
    }

    @Test
    fun loadAll_twoMessages_fillsList() = runBlocking<Unit> {
        doReturn(listOf(answer, question)).`when`(repository).listAll()

        viewModel.loadAll()

        assertEquals(2, viewModel.messages.size)
    }

    @Test
    fun send_newMessage_addedToEndOfChat() = runBlocking<Unit> {
        doReturn(listOf(question)).`when`(repository).listForReservation("r1")
        doReturn("m2").`when`(repository).add(answer)
        viewModel.loadForReservation("r1")

        viewModel.send(answer)

        verify(repository).add(answer)
        assertEquals(2, viewModel.messages.size) // 1 loaded + 1 sent
        assertEquals(answer, viewModel.messages.last())
    }

    @Test
    fun openChat_asEntrant_mergesSentAndReceivedInOrder() = runBlocking<Unit> {
        val reservation = Reservation(id = "r1", entrantId = "u1", ownerId = "owner1")
        question.createdAt = Timestamp(100, 0)
        answer.createdAt = Timestamp(200, 0)
        doReturn(reservation).`when`(reservationRepository).get("r1")
        doReturn(flowOf(listOf(question))).`when`(repository).observeSent("r1", "u1")
        doReturn(flowOf(listOf(answer, question))).`when`(repository).observeReceived("r1", "u1")

        viewModel.openChat("r1", "u1")

        assertEquals("owner1", viewModel.otherUserId)
        assertEquals(listOf(question, answer), viewModel.messages) // oldest first, no repeats
    }

    @Test
    fun reply_afterOpenChat_sentToOwner() = runBlocking<Unit> {
        doReturn(Reservation(id = "r1", entrantId = "u1", ownerId = "owner1"))
            .`when`(reservationRepository).get("r1")
        doReturn(flowOf(emptyList<Message>())).`when`(repository).observeSent("r1", "u1")
        doReturn(flowOf(emptyList<Message>())).`when`(repository).observeReceived("r1", "u1")
        viewModel.openChat("r1", "u1")

        viewModel.reply("u1", "What time is check in?")

        val captor = ArgumentCaptor.forClass(Message::class.java)
        verify(repository).add(captor.capture() ?: Message())
        assertEquals("owner1", captor.value.toUserId)
        assertEquals("r1", captor.value.reservationId)
    }

    @Test
    fun loadLogs_twoChats_oneEntryEachWithNames() = runBlocking<Unit> {
        val other = Message(id = "m3", reservationId = "r2", fromUserId = "u9", body = "Hi")
        doReturn(listOf(answer, question, other)).`when`(repository).listAll() // newest first
        doReturn(Reservation(id = "r1", entrantId = "u1", ownerId = "owner1")).`when`(reservationRepository).get("r1")
        doReturn(User(id = "owner1", name = "John")).`when`(userRepository).get("owner1")

        viewModel.loadLogs()

        assertEquals(2, viewModel.logs.size)
        assertEquals("John", viewModel.logs[0].ownerName)
        assertEquals(answer, viewModel.logs[0].lastMessage) // newest message of r1
        assertEquals(2, viewModel.logs[0].messageCount)
        assertEquals("r2", viewModel.logs[1].reservation.id) // reservation not found, still listed
    }

    @Test
    fun loadLogs_invalidIds_doNotHideValidChats() = runBlocking<Unit> {
        doReturn(listOf(question.copy(reservationId = ""), answer, question.copy(reservationId = "bad/path")))
            .`when`(repository).listAll()
        viewModel.loadLogs()
        assertEquals(listOf("r1"), viewModel.logs.map { it.reservation.id })
        assertTrue(viewModel.errorMessage != null)
        verify(reservationRepository, never()).get("")
        verify(reservationRepository, never()).get("bad/path")
    }

    @Test
    fun loadLogs_failedLookup_retainsOtherChatsAndReportsWarning() = runBlocking<Unit> {
        doReturn(listOf(question, answer.copy(reservationId = "r2"))).`when`(repository).listAll()
        doThrow(IllegalStateException("unavailable")).`when`(reservationRepository).get("r1")
        doReturn(Reservation(id = "r2", ownerId = "owner2")).`when`(reservationRepository).get("r2")
        doThrow(IllegalStateException("profile unavailable")).`when`(userRepository).get("owner2")
        viewModel.loadLogs()
        assertEquals(2, viewModel.logs.size)
        assertTrue(viewModel.errorMessage != null)
    }

    @Test
    fun loadConversation_withoutCachedLogs_loadsMetadataAndSortedMessages() = runBlocking<Unit> {
        question.createdAt = Timestamp(100, 0)
        answer.createdAt = Timestamp(200, 0)
        doReturn(listOf(answer, question)).`when`(repository).listForReservation("r1")
        doReturn(Reservation(id = "r1", ownerId = "owner1", entrantId = "u1"))
            .`when`(reservationRepository).get("r1")
        doReturn(User(name = "Owner")).`when`(userRepository).get("owner1")
        viewModel.loadConversation("r1")
        assertTrue(viewModel.logs.isEmpty())
        assertEquals("Owner", viewModel.conversationLog?.ownerName)
        assertEquals(listOf(question, answer), viewModel.messages)
        assertNull(viewModel.conversationError)
        assertTrue(!viewModel.isConversationLoading)
    }

    @Test
    fun loadConversation_missingReservation_keepsMessagesWithoutInventingParticipants() = runBlocking<Unit> {
        doReturn(listOf(question)).`when`(repository).listForReservation("r1")
        viewModel.loadConversation("r1")
        assertEquals(listOf(question), viewModel.messages)
        assertEquals("", viewModel.conversationLog?.reservation?.ownerId)
        assertEquals("", viewModel.conversationLog?.reservation?.entrantId)
    }

    @Test
    fun loadConversation_failure_clearsPreviousConversation() = runBlocking<Unit> {
        doReturn(listOf(question)).`when`(repository).listForReservation("r1")
        viewModel.loadConversation("r1")
        doThrow(IllegalStateException("offline")).`when`(repository).listForReservation("r2")
        viewModel.loadConversation("r2")
        assertTrue(viewModel.messages.isEmpty())
        assertNull(viewModel.conversationLog)
        assertEquals("offline", viewModel.conversationError)
        assertTrue(!viewModel.isConversationLoading)
    }
}
