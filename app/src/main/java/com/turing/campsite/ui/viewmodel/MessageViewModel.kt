/* AI Assistance Disclosure: Anthropic, Claude (Opus 5.5), 2026-11-29.
 * Scope: Opening and replying to a reservation chat (US 01.14.01, US 02.12.01),
 *        and the admin message log (US 03.12.01).
 * References: https://firebase.google.com/docs/firestore/security/rules-query
 */
package com.turing.campsite.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.turing.campsite.data.model.Message
import com.turing.campsite.data.model.Reservation
import com.turing.campsite.data.model.ReservationStatus
import com.turing.campsite.data.repository.CampsiteRepository
import com.turing.campsite.data.repository.MessageRepository
import com.turing.campsite.data.repository.ReservationRepository
import com.turing.campsite.data.repository.UserRepository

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

            // Sent and received come back separately, and a message to
            // yourself would be in both
            val sent = repository.listSent(reservationId, uid)
            val received = repository.listReceived(reservationId, uid)
            messages = (sent + received).distinctBy { it.id }.sortedBy { it.createdAt }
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
            // Each person and campsite is only read once
            val userNames = mutableMapOf<String, String>()
            val campsiteNames = mutableMapOf<String, String>()
            suspend fun nameOfUser(uid: String) =
                userNames.getOrPut(uid) { if (uid.isBlank()) "" else userRepository.get(uid)?.name.orEmpty() }
            suspend fun nameOfCampsite(id: String) =
                campsiteNames.getOrPut(id) { if (id.isBlank()) "" else campsiteRepository.get(id)?.name.orEmpty() }

            // listAll is newest first, so the first message of each group is the newest
            logs = repository.listAll().groupBy { it.reservationId }.map { (reservationId, chat) ->
                // A deleted reservation still shows its messages, as an inactive chat
                val found = reservationRepository.get(reservationId)
                    ?: Reservation(id = reservationId, status = ReservationStatus.CANCELLED)
                MessageLog(
                    reservation = found,
                    ownerName = nameOfUser(found.ownerId),
                    entrantName = nameOfUser(found.entrantId),
                    campsiteName = nameOfCampsite(found.campsiteId),
                    lastMessage = chat.first(),
                    messageCount = chat.size
                )
            }
        }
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
            messages = messages + message
        }
    }
}
