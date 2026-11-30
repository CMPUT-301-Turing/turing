/* AI Assistance Disclosure: OpenAI, ChatGPT (GPT-6), 2026-11-26.
 * Scope: Scalar/array lottery discovery, participant capture and transactional campsite removal.
 */

/*
 * AI Assistance Disclosure
 *
 * Company: OpenAI
 * Tool: ChatGPT (GPT-6)
 * Date: 2026-11-25
 * Subject: Lottery repository queries for campsite deletion
 *          dependency checking.
 *
 * Scope: AI-assisted implementation of listByCampsite()
 * and review of the repository.
 */

package com.turing.campsite.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import com.turing.campsite.data.model.EntryResult
import com.turing.campsite.data.model.Lottery
import com.turing.campsite.data.model.LotteryEntry
import com.turing.campsite.data.model.LotteryStatus
import kotlinx.coroutines.tasks.await

/**
 * Reads and writes the "lotteries" collection and its "entries" sub-collection.
 *
 * Owners use it to create and draw lotteries, entrants use it to join and
 * leave waitlists. Each entry document is keyed by the entrant's uid so an
 * entrant can only be on a waitlist once.
 */
/** Deliberately independent of Lottery's scalar/list schema during lottery-system integration. */
data class CampsiteLotteryLink(val id: String, val campsiteIds: List<String>)

enum class CampsiteLotteryRemoval { RETAINED, DELETE_LOTTERY, ALREADY_REMOVED }

data class UserLotteryInfo(
    val id: String,
    val ownerId: String,
    val ownerIds: List<String>,
    val campsiteIds: List<String>,
    val participantIds: List<String>
)

class LotteryRepository(
    private val signedInUid: () -> String? = { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid },
    private val now: () -> Timestamp = { Timestamp.now() }
) {
    private val lotteries = FirebaseFirestore.getInstance().collection("lotteries")

    private fun entries(lotteryId: String) =
        lotteries.document(lotteryId).collection("entries")

    /**
     * Loads one lottery by id.
     *
     * @param id the Firestore document id of the lottery
     * @return the lottery, or null if there is no document with that id
     */
    suspend fun getLottery(id: String): Lottery? {
        val doc = lotteries.document(id).get().await()
        val lottery = doc.toObject(Lottery::class.java) ?: return null
        lottery.id = doc.id
        return lottery
    }

    /**
     * Finds a lottery ID using a given campsiteID
     * @param campsiteId the campsiteID field value
     * @return the lotteryID with this campsiteID
     */
    suspend fun findLot(campsiteId: String): Lottery? {
        val db = Firebase.firestore
        val snapshot = db.collection("lotteries")
            .whereArrayContains("campsiteID", campsiteId)
            .get()
            .await()
        val document = snapshot.documents.firstOrNull()
        if (document ==  null){
            return document
        }
        val lottery = getLottery(document.id)
        return lottery
    }

    /**
     * Loads all lotteries associated with a campsite.
     *
     * Includes lotteries regardless of their status. The caller is
     * responsible for coordinating lifecycle cleanup.
     *
     * @param campsiteId the Firestore ID of the campsite
     * @return all matching lotteries, or an empty list if none exist
     */
    suspend fun listByCampsite(campsiteId: String): List<Lottery> {
        val snapshot = lotteries
            .whereArrayContains("campsiteID", campsiteId)
            .get()
            .await()

        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(Lottery::class.java)?.also {
                it.id = doc.id
            }
        }
    }

    /** Supports today's scalar link and lottery_system's array without deserializing Lottery. */
    suspend fun listByCampsiteForDeletion(campsiteId: String): List<CampsiteLotteryLink> {
        val scalar = lotteries.whereEqualTo("campsiteID", campsiteId)
            .get(com.google.firebase.firestore.Source.SERVER).await()
        val multiple = lotteries.whereArrayContains("campsiteID", campsiteId)
            .get(com.google.firebase.firestore.Source.SERVER).await()
        return (scalar.documents + multiple.documents).distinctBy { it.id }.map { doc ->
            CampsiteLotteryLink(doc.id, doc.campsiteIds())
        }
    }

    /** Freeze participation before taking the notification recipient snapshot. */
    suspend fun beginCampsiteRemoval(lotteryId: String, campsiteId: String) {
        val ref = lotteries.document(lotteryId)
        FirebaseFirestore.getInstance().runTransaction { tx ->
            val snapshot = tx.get(ref)
            check(snapshot.exists() && campsiteId in snapshot.campsiteIds()) {
                "Lottery changed before participant capture; retry campsite deletion"
            }
            tx.update(ref, "removingCampsiteIds",
                com.google.firebase.firestore.FieldValue.arrayUnion(campsiteId))
        }.await()
    }

    /** Includes entries and the embedded participant lists present on lottery_system. */
    suspend fun listParticipantIdsForRemoval(lotteryId: String): List<String> {
        val doc = lotteries.document(lotteryId)
            .get(com.google.firebase.firestore.Source.SERVER).await()
        check(doc.exists()) { "Lottery disappeared before participant capture" }
        val embedded = listOf("lotteryList", "waitlist").flatMap { field ->
            val raw = doc.get(field) ?: return@flatMap emptyList<String>()
            check(raw is List<*>) { "Invalid lottery $field" }
            raw.map { value ->
                val entrantId = (value as? Map<*, *>)?.get("entrantId")
                check(entrantId is String && entrantId.isNotBlank()) { "Invalid participant in $field" }
                entrantId
            }
        }
        return (listEntriesForDeletion(lotteryId).map { it.entrantId } + embedded).distinct()
    }

    /** Transactions prevent concurrent removals from overwriting each other's campsite lists. */
    suspend fun removeCampsite(lotteryId: String, campsiteId: String): CampsiteLotteryRemoval {
        val ref = lotteries.document(lotteryId)
        return FirebaseFirestore.getInstance().runTransaction { tx ->
            val snapshot = tx.get(ref)
            if (!snapshot.exists() || campsiteId !in snapshot.campsiteIds()) {
                CampsiteLotteryRemoval.ALREADY_REMOVED
            } else {
                val locked = snapshot.get("removingCampsiteIds") as? List<*> ?: emptyList<Any>()
                check(campsiteId in locked) { "Lottery removal gate is missing" }
                val remaining = snapshot.campsiteIds().filterNot { it == campsiteId }
                if (remaining.isEmpty()) {
                    // Keep the last link and gate until entries are explicitly deleted.
                    CampsiteLotteryRemoval.DELETE_LOTTERY
                } else {
                    val firestore = FirebaseFirestore.getInstance()
                    val survivingOwners = remaining.map { id ->
                        val site = tx.get(firestore.collection("campsites").document(id))
                        check(site.exists()) { "Surviving campsite $id is missing; retry after related cleanup" }
                        val owner = site.getString("ownerId")
                        check(!owner.isNullOrBlank()) { "Surviving campsite $id has no owner" }
                        owner
                    }.distinct()
                    val deletionStates = survivingOwners.associateWith { owner ->
                        tx.get(firestore.collection("deletedUsers").document(owner))
                    }
                    val activeOwners = survivingOwners.filterNot { deletionStates.getValue(it).exists() }
                    val previousOwner = snapshot.getString("ownerId")
                    val knownOwners = (snapshot.get("ownerList") as? List<*> ?: emptyList<Any>()) + listOfNotNull(previousOwner)
                    check(activeOwners.all { it in knownOwners }) {
                        "Lottery ownership metadata is incomplete; refresh its owners before retrying deletion"
                    }
                    // Profile cleanup already removed deleting co-owners: do not add them back.
                    // Keep an active organizer, or choose the first active surviving site owner.
                    val organizer = if (previousOwner in activeOwners) previousOwner else activeOwners.firstOrNull()
                        ?: previousOwner?.takeIf { owner ->
                            // An all-owned-sites profile cascade removes sites one at a time.
                            // Retain its blocked organizer until the last-site deletion path runs.
                            val state = deletionStates[owner]
                            state?.getString("status") == "DELETING" && state.getBoolean("planCaptured") == true &&
                                (state.get("lotteryIds") as? List<*>)?.contains(lotteryId) == true
                        }
                    check(organizer != null) { "No available surviving organizer; retry after related account cleanup" }
                    tx.update(ref, mapOf(
                        "campsiteID" to remaining,
                        "removingCampsiteIds" to locked.filterNot { it == campsiteId },
                        "ownerId" to organizer,
                        "ownerList" to activeOwners.filterNot { it == organizer }
                    ))
                    CampsiteLotteryRemoval.RETAINED
                }
            }
        }.await()
    }

    /** Recheck the last link before finalizing removal of a now-empty lottery. */
    suspend fun deleteForCampsiteRemoval(lotteryId: String, campsiteId: String) {
        val ref = lotteries.document(lotteryId)
        FirebaseFirestore.getInstance().runTransaction { tx ->
            val snapshot = tx.get(ref)
            if (snapshot.exists()) {
                check(snapshot.campsiteIds() == listOf(campsiteId)) { "Lottery still contains other campsites" }
                check(campsiteId in (snapshot.get("removingCampsiteIds") as? List<*> ?: emptyList<Any>())) {
                    "Lottery removal gate is missing"
                }
                tx.delete(ref)
            }
        }.await()
    }

    private fun com.google.firebase.firestore.DocumentSnapshot.campsiteIds(): List<String> {
        val value = get("campsiteID")
        val ids = when (value) {
            is String -> listOf(value)
            is List<*> -> value.map {
                check(it is String && it.isNotBlank()) { "Invalid lottery campsite ID" }
                it
            }
            else -> error("Invalid lottery campsite links")
        }
        check(ids.isNotEmpty() && ids.all { it.isNotBlank() } && ids.distinct().size == ids.size) {
            "Lottery campsite links are empty or duplicated"
        }
        return ids
    }

    suspend fun listEntriesForDeletion(lotteryId: String): List<LotteryEntry> {
        return entries(lotteryId).get(com.google.firebase.firestore.Source.SERVER).await().documents.map { doc ->
            requireNotNull(doc.toObject(LotteryEntry::class.java)) { "Invalid entry ${doc.id}" }
                .also {
                    it.id = doc.id
                    check(it.entrantId.isNotBlank()) { "Entry ${doc.id} has no entrant" }
                }
        }
    }

    /**
     * Loads the lotteries entrants can currently see and join.
     *
     * @return the lotteries whose status is OPEN
     */
    suspend fun listOpen(): List<Lottery> {
        val snapshot = lotteries
            .whereEqualTo("status", "Active")
            .get()
            .await()

        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(Lottery::class.java)?.also {
                it.id = doc.id
            }
        }
    }

    /**
     * Loads the lotteries created by one owner.
     *
     * @param owner the uid of the owner
     * @return the lotteries whose owner matches
     */
    suspend fun listByOwner(ownerReference: DocumentReference): List<Lottery> =
        listByOwner(ownerReference.id)

    suspend fun listByOwner(ownerId: String): List<Lottery> {
        val snapshot = lotteries
            .whereEqualTo("ownerId", ownerId)
            .get()
            .await()

        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(Lottery::class.java)?.also {
                it.id = doc.id
            }
        }
    }

    /**
     * Adds a new lottery with a generated id.
     *
     * @param lottery the lottery to add; its id is filled in by this call
     * @return the generated document id
     */
    suspend fun add(lottery: Lottery): String {
        val doc = lotteries.document()
        lottery.id = doc.id
        doc.set(lottery).await()
        return doc.id
    }

    /**
     * Edits organizer settings and own campsites against current transaction state.
     *
     * @param lottery the lottery to save; its id must already be set
     */
    suspend fun update(lottery: Lottery): Lottery =
        updateOwnedCampsites(lottery.id, requireNotNull(signedInUid()) { "Sign in to edit a lottery" },
            lottery.campsiteID, edit = lottery)

    /** The only participation write path: inputs describe this actor's desired own sites. */
    suspend fun updateParticipation(lotteryId: String, actorUid: String, desiredOwnedIds: List<String>): Lottery =
        updateOwnedCampsites(lotteryId, actorUid, desiredOwnedIds)

    /** Compatibility entry point; a supplied owner list is never authoritative. */
    @Deprecated("Use updateParticipation with only the actor's desired campsite IDs")
    @Suppress("UNUSED_PARAMETER")
    suspend fun updateMulti(lotteryId: String, campsiteIds: List<String>, ownerList: List<String>): Lottery =
        updateOwnedCampsites(lotteryId, requireNotNull(signedInUid()) { "Sign in to participate" },
            campsiteIds, completeSelection = true)

    private suspend fun updateOwnedCampsites(
        lotteryId: String, actorUid: String, desiredIds: List<String>, edit: Lottery? = null,
        completeSelection: Boolean = false
    ): Lottery {
        require(actorUid.isNotBlank() && signedInUid() == actorUid) { "Sign in as the participating owner" }
        require(desiredIds.all { it.isNotBlank() && '/' !in it } && desiredIds.distinct().size == desiredIds.size) {
            "Select each valid campsite only once"
        }
        val db = FirebaseFirestore.getInstance()
        val ref = lotteries.document(lotteryId)
        return db.runTransaction { tx ->
            val snapshot = tx.get(ref)
            check(snapshot.exists()) { "Lottery not found; reopen the list" }
            val current = requireNotNull(snapshot.toObject(Lottery::class.java)).copy(id = lotteryId)
            check((snapshot.get("removingCampsiteIds") as? List<*>).isNullOrEmpty()) {
                "Campsite deletion is in progress; reopen the lottery after cleanup"
            }
            if (edit == null) {
                check(current.isOwnerParticipationOpen(now())) { "This lottery is not open for owner participation" }
            } else {
                check(current.ownerId == actorUid) { "Only the current organizer can edit lottery settings" }
            }
            val currentIds = snapshot.campsiteIds()
            val siteOwners = (currentIds + desiredIds).distinct().associateWith { id ->
                val site = tx.get(db.collection("campsites").document(id))
                check(site.exists() && !site.contains("deletion")) { "A selected campsite was removed or is being deleted; reopen the form" }
                requireNotNull(site.getString("ownerId")?.takeIf { it.isNotBlank() }) { "Campsite owner is missing" }
            }
            (siteOwners.values + actorUid + current.ownerId).distinct().forEach { uid ->
                check(!tx.get(db.collection("deletedUsers").document(uid)).exists()) {
                    "A participating account is unavailable; retry after account cleanup"
                }
                val user = tx.get(db.collection("users").document(uid))
                check(user.exists() && (user.get("roles") as? List<*>)?.contains("OWNER") == true) {
                    "An active campsite owner is required"
                }
            }
            val desiredOwned = if (edit == null && !completeSelection) {
                require(desiredIds.all { siteOwners[it] == actorUid }) { "You can select only your own campsites" }
                desiredIds
            } else {
                require(desiredIds.all { siteOwners[it] == actorUid || it in currentIds }) { "You cannot add another owner's campsite" }
                desiredIds.filter { siteOwners[it] == actorUid }
            }
            val resultIds = (currentIds.filterNot { siteOwners[it] == actorUid } + desiredOwned).distinct()
            check(resultIds.isNotEmpty()) { "A lottery must retain at least one campsite" }
            val owners = resultIds.map { siteOwners.getValue(it) }.distinct()
            check(current.ownerId in owners) { "The organizer must keep a participating campsite" }
            val coowners = owners.filterNot { it == current.ownerId }
            val result = if (edit == null) current.copy(campsiteID = resultIds, ownerList = coowners) else current.copy(
                campsiteID = resultIds, ownerList = coowners, name = edit.name,
                registrationStart = edit.registrationStart, registrationEnd = edit.registrationEnd,
                bookingStart = edit.bookingStart, bookingEnd = edit.bookingEnd,
                winnerCount = edit.winnerCount, lotteryCap = edit.lotteryCap, capOn = edit.capOn
            )
            val changes = mutableMapOf<String, Any?>("campsiteID" to resultIds, "ownerList" to coowners)
            if (edit != null) changes.putAll(mapOf(
                "name" to result.name, "registrationStart" to result.registrationStart, "registrationEnd" to result.registrationEnd,
                "bookingStart" to result.bookingStart, "bookingEnd" to result.bookingEnd,
                "winnerCount" to result.winnerCount, "lotteryCap" to result.lotteryCap, "capOn" to result.capOn
            ))
            tx.update(ref, changes)
            result
        }.await()
    }

    /**
     * Moves a lottery to a new stage, for example OPEN to DRAWN.
     *
     * @param lotteryId the Firestore document id of the lottery
     * @param status the new status
     */
    suspend fun setStatus(lotteryId: String, status: String) {
        lotteries.document(lotteryId)
            .update("status", status.lowercase())
            .await()
    }

    /**
     * Puts an entrant on the lottery waitlist.
     *
     * If the lottery has a waitlistCapacity and the waitlist is already full,
     * nothing is written and false is returned.
     *
     * @param lotteryId the Firestore document id of the lottery
     * @param entrantId the uid of the entrant joining
     * @return true if the entrant was added, false if the lottery was missing or full
     */
    suspend fun join(lotteryId: String, entrantId: String): Boolean {
        val lottery = getLottery(lotteryId) ?: return false

        if (!lottery.isRegistrationOpen()){
            return false
        }

        if(lottery.lotteryCap > 0){
            val currentEntries = listEntries(lotteryId)
            if (currentEntries.size >= lottery.lotteryCap){
                return false
            }
        }

        if (hasJoined(lotteryId, entrantId)) {
            return false
        }

        val entry = LotteryEntry(
            id = entrantId,
            entrantId = entrantId,
            result = EntryResult.PENDING
        )

        entries(lotteryId)
            .document(entrantId)
            .set(entry)
            .await()

        return true
    }

    /**
     * Removes an entrant from the lottery waitlist.
     *
     * @param lotteryId the Firestore document id of the lottery
     * @param entrantId the uid of the entrant leaving
     */
    suspend fun leave(lotteryId: String, entrantId: String) {
        entries(lotteryId).document(entrantId).delete().await()
    }

    /**
     * Loads the whole waitlist for one lottery.
     *
     * @param lotteryId the Firestore document id of the lottery
     * @return every entry in the lottery's "entries" sub-collection
     */
    suspend fun listEntries(lotteryId: String): List<LotteryEntry> {
        val snapshot = entries(lotteryId).get().await()

        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(LotteryEntry::class.java)?.also {
                it.id = doc.id
            }
        }
    }

    /** Deletes entries explicitly; deleting a lottery never deletes its subcollections. */
    suspend fun deleteEntries(lotteryId: String) {
        while (true) {
            val documents = entries(lotteryId).limit(400)
                .get(com.google.firebase.firestore.Source.SERVER).await().documents
            if (documents.isEmpty()) return
            val batch = FirebaseFirestore.getInstance().batch()
            documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
    }

    suspend fun delete(lotteryId: String) {
        lotteries.document(lotteryId).delete().await()
    }

/**
    suspend fun openParticipant(owner: String?): List<Lottery>{
        val snapshot= lotteries.whereArrayContains(ownerList, owner).get.await()
        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(Lottery::class.java)?.also {it.id = doc.id}
        }
    }
    **/

    suspend fun userDeletionInfo(lotteryId: String): UserLotteryInfo? {
        val doc = lotteries.document(lotteryId).get(com.google.firebase.firestore.Source.SERVER).await()
        if (!doc.exists()) return null
        val raw = doc.get("campsiteID")
        val campsiteIds = when (raw) {
            is String -> listOf(raw)
            is List<*> -> raw.map { require(it is String && it.isNotBlank()); it }
            else -> error("Invalid lottery campsite links")
        }
        val owners = (doc.get("ownerList") as? List<*> ?: emptyList<Any>()).map {
            require(it is String && it.isNotBlank()); it
        }
        return UserLotteryInfo(doc.id, doc.getString("ownerId") ?: error("Lottery owner is missing"),
            owners, campsiteIds, listParticipantIdsForRemoval(lotteryId))
    }

    suspend fun listForUserDeletion(uid: String, campsiteIds: List<String>, bookingLotteryIds: List<String>): List<UserLotteryInfo> {
        val documents = lotteries.get(com.google.firebase.firestore.Source.SERVER).await().documents
        return documents.mapNotNull { doc ->
            val rawSites = doc.get("campsiteID")
            val sites = if (rawSites is String) listOf(rawSites) else rawSites as? List<*> ?: emptyList<Any>()
            val embedded = listOf("waitlist", "lotteryList").any { field ->
                (doc.get(field) as? List<*>)?.any { (it as? Map<*, *>)?.get("entrantId") == uid } == true
            }
            val isRelated = doc.getString("ownerId") == uid ||
                (doc.get("ownerList") as? List<*>)?.contains(uid) == true ||
                sites.any { it in campsiteIds } || doc.id in bookingLotteryIds || embedded ||
                entries(doc.id).document(uid).get(com.google.firebase.firestore.Source.SERVER).await().exists()
            if (isRelated) userDeletionInfo(doc.id) else null
        }
    }

    /** Change organizer/membership only; the shared lottery's campsites and other entrants survive. */
    suspend fun removeUserOwnership(lotteryId: String, uid: String, successor: String?) {
        val ref = lotteries.document(lotteryId)
        FirebaseFirestore.getInstance().runTransaction { tx ->
            val doc = tx.get(ref)
            if (doc.exists()) {
                val owner = doc.getString("ownerId")
                val owners = doc.get("ownerList") as? List<*> ?: emptyList<Any>()
                val updates = mutableMapOf<String, Any>()
                if (owner == uid && successor != null) updates["ownerId"] = successor
                if (uid in owners) updates["ownerList"] = owners.filterNot { it == uid }
                if (updates.isNotEmpty()) tx.update(ref, updates)
            }
        }.await()
    }

    suspend fun removeUserParticipation(lotteryId: String, uid: String) {
        val ref = lotteries.document(lotteryId)
        if (!ref.get(com.google.firebase.firestore.Source.SERVER).await().exists()) return
        val entry = entries(lotteryId).document(uid)
        if (entry.get(com.google.firebase.firestore.Source.SERVER).await().exists()) entry.delete().await()
        // Remove exact embedded records individually so rules can verify their entrantId.
        for (field in listOf("waitlist", "lotteryList")) {
            while (true) {
                val removed = FirebaseFirestore.getInstance().runTransaction { tx ->
                    val doc = tx.get(ref)
                    val list = doc.get(field) as? List<*> ?: emptyList<Any>()
                    val record = list.firstOrNull { (it as? Map<*, *>)?.get("entrantId") == uid }
                    if (record == null) false else {
                        tx.update(ref, field, com.google.firebase.firestore.FieldValue.arrayRemove(record))
                        true
                    }
                }.await()
                if (!removed) break
            }
        }
    }

    suspend fun deleteEmptyOwnedLottery(lotteryId: String, uid: String) {
        val info = userDeletionInfo(lotteryId) ?: return
        check(info.ownerId == uid && info.campsiteIds.isEmpty()) { "Lottery still has campsites" }
        deleteEntries(lotteryId)
        val ref = lotteries.document(lotteryId)
        FirebaseFirestore.getInstance().runTransaction { tx ->
            val doc = tx.get(ref)
            if (doc.exists()) {
                check(doc.getString("ownerId") == uid && (doc.get("campsiteID") as? List<*>)?.isEmpty() == true)
                tx.delete(ref)
            }
        }.await()
    }

    /**
     * Checks whether an entrant is already on the waitlist.
     *
     * @param lotteryId the Firestore document id of the lottery
     * @param entrantId the uid of the entrant
     * @return true if the entrant has an entry document
     */
    suspend fun hasJoined(lotteryId: String, entrantId: String): Boolean {
        return entries(lotteryId)
            .document(entrantId)
            .get()
            .await()
            .exists()
    }

    /**
     * Records the draw result for one entrant.
     *
     * @param lotteryId the Firestore document id of the lottery
     * @param entrantId the uid of the entrant
     * @param result the new result, for example WON or LOST
     */
    suspend fun setEntryResult(
        lotteryId: String,
        entrantId: String,
        result: EntryResult
    ) {
        entries(lotteryId)
            .document(entrantId)
            .update("result", result.name)
            .await()
    }

    /**
     * loads lotteries with multi enabled
     */
    suspend fun listMultiLotteries(): List<Lottery> {
        val documents = lotteries.whereEqualTo("multi", true).get().await().documents
        val candidates = documents.mapNotNull { doc ->
            doc.toObject(Lottery::class.java)?.copy(id = doc.id)
        }.filter { it.isOwnerParticipationOpen(now()) }
        val db = FirebaseFirestore.getInstance()
        val availableOwners = mutableMapOf<String, Boolean>()
        return candidates.filter { lottery ->
            availableOwners[lottery.ownerId] ?: run {
                val available = lottery.ownerId.isNotBlank() &&
                    !db.collection("deletedUsers").document(lottery.ownerId).get().await().exists() &&
                    db.collection("users").document(lottery.ownerId).get().await().exists()
                availableOwners[lottery.ownerId] = available
                available
            }
        }
    }
}
