/* AI Assistance Disclosure: OpenAI, ChatGPT (GPT-6), 2026-11-26.
 * Scope: Campsite cascade integration and required ownerId compatibility updates.
 */
package com.turing.campsite.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.turing.campsite.data.model.Reservation
import com.turing.campsite.data.model.ReservationStatus
import com.turing.campsite.data.model.reservationDayStart
import com.turing.campsite.data.model.statusForOwnerHistory
import kotlinx.coroutines.tasks.await

/**
 * Reads and writes the "reservations" collection in Firestore.
 *
 * Entrants use it to make and cancel bookings, owners use it to see and
 * reject bookings on their campsites.
 */
class ReservationRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val reservations = firestore.collection("reservations")

    /**
     * Loads one reservation by id.
     *
     * @param id the Firestore document id of the reservation
     * @return the reservation, or null if there is no document with that id
     */
    suspend fun get(id: String): Reservation? {
        val doc = reservations.document(id).get().await()
        val reservation = doc.toObject(Reservation::class.java) ?: return null
        reservation.id = doc.id
        return reservation
    }

    /**
     * Loads the reservations made by one entrant.
     *
     * @param entrantId the uid of the entrant
     * @return the reservations whose entrantId matches
     */
    suspend fun listByEntrant(entrantId: String): List<Reservation> {
        val snapshot = reservations.whereEqualTo("entrantId", entrantId).get().await()
        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(Reservation::class.java)?.also { it.id = doc.id }
        }
    }

    /**
     * Loads the reservations on campsites belonging to one owner.
     *
     * @param ownerId the uid of the owner
     * @return the reservations whose ownerId matches
     */
    suspend fun listByOwner(ownerId: String): List<Reservation> {
        val snapshot = reservations.whereEqualTo("ownerId", ownerId).get().await()
        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(Reservation::class.java)?.also { it.id = doc.id }
        }
    }

    /**
     * Loads the active reservations for one campsite.
     *
     * This is how the owner sees which dates are already taken. Cancelled,
     * rejected and completed reservations are left out.
     *
     * @param campsiteId the Firestore document id of the campsite
     * @return the reservations for that campsite whose status is ACTIVE
     */
    suspend fun listActiveForCampsite(campsiteId: String): List<Reservation> {
        val snapshot = reservations
            .whereEqualTo("campsiteId", campsiteId)
            .whereEqualTo("status", ReservationStatus.ACTIVE.name)
            .get().await()
        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(Reservation::class.java)?.also { it.id = doc.id }
        }
    }

    /** Includes every status so removal cannot leave historical references behind. */
    suspend fun listByCampsite(campsiteId: String): List<Reservation> =
        listMatching("campsiteId", campsiteId)

    suspend fun listByLottery(lotteryId: String): List<Reservation> =
        listMatching("lotteryId", lotteryId)

    private suspend fun listMatching(field: String, id: String): List<Reservation> {
        val snapshot = reservations.whereEqualTo(field, id)
            .get(com.google.firebase.firestore.Source.SERVER).await()
        return snapshot.documents.map { doc ->
            requireNotNull(doc.toObject(Reservation::class.java)) { "Invalid reservation ${doc.id}" }
                .also {
                    it.id = doc.id
                    check(it.entrantId.isNotBlank()) { "Reservation ${doc.id} has no entrant" }
                }
        }
    }

    suspend fun listForUserDeletion(uid: String): List<Reservation> =
        (listMatching("entrantId", uid) + listMatching("ownerId", uid)).distinctBy { it.id }

    suspend fun getForUserDeletion(id: String): Reservation? {
        val doc = reservations.document(id).get(com.google.firebase.firestore.Source.SERVER).await()
        return if (!doc.exists()) null else requireNotNull(doc.toObject(Reservation::class.java)).also { it.id = doc.id }
    }

    suspend fun delete(id: String) {
        reservations.document(id).delete().await()
    }

    /**
     * Adds a new reservation with a generated id.
     *
     * @param reservation the reservation to add; its id is filled in by this call
     * @return the generated document id
     */
    suspend fun add(reservation: Reservation): String {
        val document = reservations.document()
        val savedReservation = reservation.copy(id = document.id)
        document.set(savedReservation).await()
        return document.id
    }

    /**
     * Re-reads the booking in a transaction and rejects it only if still active and owned by [ownerId].
     * Changes the status without deleting the record, issuing a refund, or sending a notification.
     * @param id the reservation document id
     * @param ownerId the signed-in owner expected to own the reservation
     */
    suspend fun rejectForOwner(id: String, ownerId: String) {
        require(id.isNotBlank() && ownerId.isNotBlank())
        val ref = reservations.document(id)
        firestore.runTransaction { transaction ->
            val row = transaction.get(ref).toObject(Reservation::class.java)
            check(row != null && row.ownerId == ownerId &&
                row.statusForOwnerHistory(reservationDayStart()) == ReservationStatus.ACTIVE
            ) {
                "This reservation can no longer be rejected."
            }
            transaction.update(ref, "status", ReservationStatus.REJECTED.name)
            Unit
        }.await()
    }

    /**
     * Changes the status of a reservation.
     *
     * Used for cancel by the entrant (CANCELLED) and reject by the owner
     * (REJECTED).
     *
     * @param id the Firestore document id of the reservation
     * @param status the new status
     */
    suspend fun setStatus(id: String, status: ReservationStatus) {
        reservations.document(id).update("status", status.name).await()
    }
}
