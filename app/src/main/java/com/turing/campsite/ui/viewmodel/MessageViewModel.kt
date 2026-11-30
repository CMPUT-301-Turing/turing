/* AI Assistance Disclosure: Anthropic, Claude (Opus 5.5), 2026-11-29.
 * Scope: Opening and replying to a reservation chat (US 01.14.01, US 02.12.01),
 *        and the admin message log (US 03.12.01).
 * References: https://firebase.google.com/docs/firestore/security/rules-query
 */
package com.turing.campsite.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.turing.campsite.data.model.Message
import com.turing.campsite.data.model.Reservation
import com.turing.campsite.data.model.ReservationStatus
import com.turing.campsite.data.repository.CampsiteRepository
import com.turing.campsite.data.repository.MessageRepository
import com.turing.campsite.data.repository.ReservationRepository
import com.turing.campsite.data.repository.UserRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * One reservation chat in the admin message log.
 *
 * @property reservation the reservation the chat is about
 * @property ownerName the campsite owner's name, or empty if unknown
 * @property entrantName the entrant's name, or empty if unknown
 * @property campsiteName the reserved campsite's name, or empty if unknown
 * @property lastMessage the newest message in the chat
 * @property messageCount how many messages the chat has
 */
data class MessageLog(
    val reservation: Reservation,
    val ownerName: String,
    val entrantName: String,
    val campsiteName: String,
    val lastMessage: Message,
    val messageCount: Int
)

/**
 * Holds chat messages for the reservation chat and the admin message log.
 *
 * Screens call one of the load functions and read messages.
 *
 * @property messages the list being shown
 * @property reservation the reservation the open chat is about, or null
 * @property otherUserId the uid of the other person in the open chat
 * @property otherUserName the name of the other person in the open chat
 * @property campsiteName the name of the reserved campsite
 * @property logs one entry per reservation chat, newest first, for the admin
 */
class MessageViewModel(
    private val repository: MessageRepository = MessageRepository(),
    private val reservationRepository: ReservationRepository = ReservationRepository(),
    private val userRepository: UserRepository = UserRepository(),
    private val campsiteRepository: CampsiteRepository = CampsiteRepository()
) : BaseViewModel() {

    var messages by mutableStateOf<List<Message>>(emptyList())
        private set

    var reservation by mutableStateOf<Reservation?>(null)
        private set

    var otherUserId by mutableStateOf("")
        private set

    var otherUserName by mutableStateOf("")
        private set

    var campsiteName by mutableStateOf("")
        private set

    var logs by mutableStateOf<List<MessageLog>>(emptyList())
        private set

    var conversationLog by mutableStateOf<MessageLog?>(null)
        private set
    var isConversationLoading by mutableStateOf(true)
        private set
    var conversationError by mutableStateOf<String?>(null)
        private set
    private var conversationJob: Job? = null

    /**
     * Loads the chat for one reservation, oldest first.
     *
     * @param reservationId the Firestore document id of the reservation
     */
    fun loadForReservation(reservationId: String) {
        launchCall {
            messages = repository.listForReservation(reservationId)
        }
    }

    // The live chat that is open, stopped when another chat opens
    private var chatJob: Job? = null

    /**
     * Opens the chat about one reservation for the entrant or the owner.
     *
     * The other person is whoever on the reservation is not uid.
     *
     * @param reservationId the Firestore document id of the reservation
     * @param uid the uid of the signed in user
     */
    fun openChat(reservationId: String, uid: String) {
        launchCall {
            val found = reservationRepository.get(reservationId) ?: return@launchCall
            reservation = found
            otherUserId = if (uid == found.entrantId) found.ownerId else found.entrantId
            otherUserName = userRepository.get(otherUserId)?.name.orEmpty()
            campsiteName = campsiteRepository.get(found.campsiteId)?.name.orEmpty()

            // Keep the chat updated so replies show up without reopening.
            // Sent and received come separately, and a message to yourself
            // would be in both
            chatJob?.cancel()
            chatJob = viewModelScope.launch {
                combine(
                    repository.observeSent(reservationId, uid),
                    repository.observeReceived(reservationId, uid)
                ) { sent, received ->
                    (sent + received).distinctBy { it.id }.sortedBy { it.createdAt }
                }
                    .catch { e -> errorMessage = e.message ?: "Something went wrong" }
                    .collect { messages = it }
            }
        }
    }

    /**
     * Sends a message to the other person in the open chat.
     *
     * Does nothing if no chat is open.
     *
     * @param fromUserId the uid of the signed in user
     * @param body the message text
     */
    fun reply(fromUserId: String, body: String) {
        val found = reservation ?: return
        if (otherUserId.isBlank() || body.isBlank()) return
        send(
            Message(
                reservationId = found.id,
                fromUserId = fromUserId,
                toUserId = otherUserId,
                body = body
            )
        )
    }

    /**
     * Loads every reservation chat for the admin message log (US 03.12.01).
     *
     * Messages are grouped by reservation, newest chat first, with the names
     * of the owner, the entrant and the campsite filled in.
     */
    fun loadLogs() {
        launchCall {
            val userNames = mutableMapOf<String, String>()
            val campsiteNames = mutableMapOf<String, String>()
            var incomplete = false
            logs = repository.listAll().groupBy { it.reservationId }.mapNotNull { (id, chat) ->
                if (!validDocumentId(id)) {
                    incomplete = true
                    null
                } else {
                    buildLog(id, chat, userNames, campsiteNames) { incomplete = true }
                }
            }
            if (incomplete) errorMessage = "Some conversations or their details could not be loaded."
        }
    }

    /** Load messages and metadata together, including after navigation is restored. */
    fun loadConversation(reservationId: String) {
        conversationJob?.cancel()
        messages = emptyList()
        conversationLog = null
        conversationError = null
        isConversationLoading = true
        conversationJob = viewModelScope.launch {
            try {
                require(validDocumentId(reservationId)) { "Invalid conversation ID" }
                val chat = repository.listForReservation(reservationId).sortedBy { it.createdAt }
                val metadata = if (chat.isEmpty()) null else buildLog(
                    reservationId, chat.sortedByDescending { it.createdAt }, mutableMapOf(), mutableMapOf()
                ) { conversationError = "Some conversation details could not be loaded." }
                conversationLog = metadata
                messages = chat
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                conversationError = failure.message ?: "Conversation could not be loaded"
            } finally {
                if (isActive) isConversationLoading = false
            }
        }
    }

    private fun validDocumentId(id: String) = id.isNotBlank() && '/' !in id

    /** Missing records are expected; failed lookups are reported without hiding other chats. */
    private suspend fun <T> lookup(id: String, onFailure: () -> Unit, read: suspend () -> T?): T? {
        if (id.isBlank()) return null
        if (!validDocumentId(id)) {
            onFailure()
            return null
        }
        return try {
            read()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            onFailure()
            null
        }
    }

    private suspend fun buildLog(
        id: String,
        chat: List<Message>,
        userNames: MutableMap<String, String>,
        campsiteNames: MutableMap<String, String>,
        onFailure: () -> Unit
    ): MessageLog {
        val found = lookup(id, onFailure) { reservationRepository.get(id) }
            ?: Reservation(id = id, status = ReservationStatus.CANCELLED)
        suspend fun userName(uid: String) = userNames.getOrPut(uid) {
            lookup(uid, onFailure) { userRepository.get(uid) }?.name.orEmpty()
        }
        val campsiteName = campsiteNames.getOrPut(found.campsiteId) {
            lookup(found.campsiteId, onFailure) { campsiteRepository.get(found.campsiteId) }?.name.orEmpty()
        }
        return MessageLog(found, userName(found.ownerId), userName(found.entrantId),
            campsiteName, chat.first(), chat.size)
    }

    /**
     * Loads every message, newest first, for the admin log.
     */
    fun loadAll() {
        launchCall {
            messages = repository.listAll()
        }
    }

    /**
     * Sends a message and adds it to the end of messages.
     *
     * @param message the message to send; its id is filled in by the repository
     */
    fun send(message: Message) {
        launchCall {
            repository.add(message)
            // The live chat may already have it
            messages = (messages + message).distinctBy { it.id }
        }
    }
}
