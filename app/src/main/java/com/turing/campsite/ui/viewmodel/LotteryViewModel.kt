/* AI Assistance Disclosure: OpenAI, ChatGPT (GPT-6), 2026-11-28.
 * Scope: Load entrant membership for join/leave actions.
 */
package com.turing.campsite.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.firestore.DocumentReference
import com.turing.campsite.data.model.Lottery
import com.turing.campsite.data.model.LotteryEntry
import com.turing.campsite.data.model.LotteryStatus
import com.turing.campsite.data.repository.LotteryRepository

/**
 * Holds lottery data for the owner lottery screens and the entrant waitlist.
 *
 * A list screen calls loadOpen() or loadForOwner() and reads lotteries. A
 * details screen calls select() and reads selectedLottery and entries.
 *
 * @property lotteries the list being shown
 * @property selectedLottery the lottery opened in a details screen, or null
 * @property entries the waitlist of the selected lottery
 * @property hasJoined whether the entrant passed to select() is on the waitlist
 * @property multiLotteries are the lotteries with multi enabled
 * @property ownerLot is the lotteries owned by a specific owner
 */
class LotteryViewModel(
    private val repository: LotteryRepository = LotteryRepository()
) : BaseViewModel() {

    var lotteries by mutableStateOf<List<Lottery>>(emptyList())
        private set

    var multiLotteries by mutableStateOf<List<Lottery>>(emptyList())
        private set

    var selectedLottery by mutableStateOf<Lottery?>(null)
        private set

    var entries by mutableStateOf<List<LotteryEntry>>(emptyList())
        private set

    var hasJoined by mutableStateOf(false)
        private set

    var campsiteList by mutableStateOf<List<String>>(emptyList())
        private set

    var ownerLot by mutableStateOf<List<Lottery>>(emptyList())

    /**
     * Loads the lotteries entrants can currently join.
     */
    fun loadOpen() {
        launchCall {
            lotteries = repository.listOpen()
        }
    }

    /**
     * Loads the lotteries created by one owner.
     *
     * @param ownerId the uid of the owner
     */
    fun loadForOwner(ownerReference: DocumentReference) {
        launchCall {
            ownerLot = repository.listByOwner(ownerReference)
        }
    }

    /**
     * @param ownerId the uid of the owner/user
     * lists lotteries owned by this user
     */
    fun loadForOwner(ownerId: String) {
        launchCall {
            ownerLot = repository.listByOwner(ownerId)
        }
    }

    /** Load the linked lottery and, for entrant screens, the user's waitlist membership. */
    fun selectWithCampID(campsiteId: String, entrantId: String? = null) {
        selectedLottery = null
        entries = emptyList()
        hasJoined = false
        launchCall {
            val lottery = repository.findLot(campsiteId)
            if (lottery == null) {
                errorMessage = "Lottery not found"
                return@launchCall
            }
            if (entrantId != null) {
                entries = repository.listEntries(lottery.id)
                hasJoined = entries.any { it.entrantId == entrantId }
            }
            selectedLottery = lottery
        }
    }

    /**
     * Loads one lottery and its waitlist for a details screen.
     *
     * Also checks whether the given entrant is already on the waitlist, so
     * the screen can show Join or Leave.
     *
     * @param lotteryId the Firestore document id of the lottery
     * @param entrantId the uid of the user looking at the lottery
     */
    fun select(lotteryId: String, entrantId: String, onDone: () -> Unit = {}) {
        selectedLottery = null
        entries = emptyList()
        hasJoined = false

        launchCall {
            try {
                val lottery = repository.getLottery(lotteryId)
                selectedLottery = lottery

                if (lottery == null) {
                    entries = emptyList()
                    hasJoined = false
                    errorMessage = "Lottery not found"
                } else {
                    entries = repository.listEntries(lotteryId)
                    hasJoined = entries.any { it.entrantId == entrantId }
                }
            } finally {
                onDone()
            }
        }
    }
    /**
     * Saves a new lottery and adds it to lotteries.
     *
     * @param lottery the lottery to add; its id is filled in by the repository
     */
    fun add(lottery: Lottery,  onDone: () -> Unit ={}) {
        if (lottery.name.isBlank()){
            errorMessage = "Lottery needs a name"
            return
        }
        if (lottery.campsiteID.isEmpty()) {
            errorMessage = "Must select at least 1 campsite"
            return
        }
        if (lottery.campsiteID.any { it.isBlank() }) {
            errorMessage = "Campsite IDs cannot be blank"
            return
        }
        if (lottery.campsiteID.distinct().size != lottery.campsiteID.size) {
            errorMessage = "Select each campsite only once"
            return
        }
        if (lottery.bookingStart == null || lottery.bookingEnd == null){
            errorMessage = "Must select a booking range"
            return
        }
        if (lottery.registrationStart == null || lottery.registrationEnd == null){
            errorMessage = "Must select a registration range"
            return
        }
        if(lottery.registrationEnd!!.toDate().after(lottery.bookingStart!!.toDate())){
            errorMessage = "Please select a booking range after registration ends"
            return
        }
        if (lottery.winnerCount < 1){
            errorMessage = "At least 1 winner must be selected"
            return
        }
        if (lottery.capOn && lottery.lotteryCap < 1){
            errorMessage = "Please set a maximum amount of entries"
            return
        }
        launchCall {
            repository.add(lottery)
            lotteries = lotteries + lottery
            onDone()
        }
    }

    /**
     * Saves changes to a lottery and replaces the old copy in lotteries.
     *
     * @param lottery the edited lottery; its id must already be set
     */
    fun update(lottery: Lottery, onDone: () -> Unit = {}){
        if (isLoading) return
        isLoading = true
        launchCall {
            val saved = repository.update(lottery)
            acceptSavedLottery(saved)


            onDone()
        }
    }

    /**
     * Moves a lottery to a new stage, for example OPEN to CLOSED.
     *
     * @param lotteryId the Firestore document id of the lottery
     * @param status the new status
     */
    fun setStatus(lotteryId: String, status: LotteryStatus) {
        launchCall {
            val newStatus = status.name.lowercase()

            repository.setStatus(lotteryId, newStatus)

            lotteries = lotteries.map {
                if (it.id == lotteryId) it.copy(status = newStatus) else it
            }
            if (selectedLottery?.id == lotteryId) {
                selectedLottery = selectedLottery?.copy(status = newStatus)
            }
        }
    }

    /**
     * Puts an entrant on the waitlist of a lottery.
     *
     * If the waitlist is full nothing changes and an error message is set.
     *
     * @param lotteryId the Firestore document id of the lottery
     * @param entrantId the uid of the entrant joining
     */
    fun join(lotteryId: String, entrantId: String) {
        launchCall {
            val joined = repository.join(lotteryId, entrantId)
            if (joined) {
                hasJoined = true
                entries = repository.listEntries(lotteryId)
            } else {
                errorMessage = "Could not join, the waitlist is full"
            }
        }
    }

    /**
     * Removes an entrant from the waitlist of a lottery.
     *
     * @param lotteryId the Firestore document id of the lottery
     * @param entrantId the uid of the entrant leaving
     */
    fun leave(lotteryId: String, entrantId: String) {
        launchCall {
            repository.leave(lotteryId, entrantId)
            hasJoined = false
            entries = entries.filter { it.entrantId != entrantId }
        }
    }

    /**
    * loads lotteries with the multi field enabled.
    * connected to the repo function that pulls those lotteries from the database
     */
    fun loadMulti() {
        multiLotteries = emptyList()
        launchCall { multiLotteries = repository.listMultiLotteries() }
    }

    fun updateParticipation(lotteryId: String, actorUid: String, desiredOwnedIds: List<String>, onDone: () -> Unit = {}) {
        if (isLoading) return
        // Set synchronously so repeated taps cannot enqueue two saves before launch starts.
        isLoading = true
        launchCall {
            val saved = repository.updateParticipation(lotteryId, actorUid, desiredOwnedIds)
            acceptSavedLottery(saved)
            onDone()
        }
    }

    private fun acceptSavedLottery(saved: Lottery) {
        lotteries = lotteries.map { if (it.id == saved.id) saved else it }
        ownerLot = ownerLot.map { if (it.id == saved.id) saved else it }
        multiLotteries = multiLotteries.map { if (it.id == saved.id) saved else it }
        if (selectedLottery?.id == saved.id) selectedLottery = saved
    }
}
