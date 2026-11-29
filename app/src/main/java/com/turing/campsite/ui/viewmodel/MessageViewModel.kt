/* AI Assistance Disclosure: Anthropic, Claude (Opus 5.5), 2026-11-29.
 * Scope: Opening and replying to a reservation chat (US 01.14.01, US 02.12.01).
 * References: https://firebase.google.com/docs/firestore/security/rules-query
 */
package com.turing.campsite.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.turing.campsite.data.model.Message
import com.turing.campsite.data.model.Reservation
import com.turing.campsite.data.repository.CampsiteRepository
import com.turing.campsite.data.repository.MessageRepository
import com.turing.campsite.data.repository.ReservationRepository
import com.turing.campsite.data.repository.UserRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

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
