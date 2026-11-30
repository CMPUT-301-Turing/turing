package com.turing.campsite.ui.viewmodel

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.turing.campsite.data.model.Reservation
import com.turing.campsite.data.model.ReservationStatus
import com.turing.campsite.data.repository.ReservationRepository
import java.util.Calendar

class ReservationViewModel(
    private val repository: ReservationRepository = ReservationRepository()
) : BaseViewModel() {

    var reservations by mutableStateOf<List<Reservation>>(emptyList())
        private set

    private suspend fun updateExpiredReservations(
        items: List<Reservation>
    ):List<Reservation>{


        val today = Calendar.getInstance().apply{
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)

            set(Calendar.MILLISECOND, 0)}.time

        return items.map { reservation ->
            val endDate = reservation.endDate?.toDate()

            if(
                reservation.status == ReservationStatus.ACTIVE &&
                endDate != null &&
                endDate.before(today)
            )


            {
                repository.setStatus(reservation.id,ReservationStatus.COMPLETED)
                reservation.copy(status = ReservationStatus.COMPLETED)
            }


            else
            {
                reservation
            }


        }

    }

    fun loadForEntrant(entrantId: String) {
        launchCall {
            reservations = updateExpiredReservations(
                repository.listByEntrant(entrantId)
            )
        }
    }

    fun loadForOwner(ownerId: String) {
        launchCall {
            reservations = updateExpiredReservations(
                repository.listByOwner(ownerId)
            )
        }
    }

    /** Reads owner history without persisting date-derived status changes. */
    fun loadOwnerHistory(ownerId: String) {
        launchCall { reservations = repository.listByOwner(ownerId) }
    }

    fun loadActiveForCampsite(campsiteId: String) {
        launchCall {
            reservations = updateExpiredReservations(
                repository.listActiveForCampsite(campsiteId)
            ).filter { it.status == ReservationStatus.ACTIVE }
        }
    }

    fun add(
        reservation: Reservation,
        onSuccess: (Reservation) -> Unit = {}
    ) {
        launchCall {
            val savedId = repository.add(reservation)
            val savedReservation = reservation.copy(id = savedId)

            reservations = reservations + savedReservation
            onSuccess(savedReservation)
        }
    }

    fun cancel(reservationId: String) {
        setStatus(reservationId, ReservationStatus.CANCELLED)
    }

    fun reject(reservationId: String) {
        setStatus(reservationId, ReservationStatus.REJECTED)
    }

    /**
     * Updates the on-screen status only after the guarded Firestore transaction succeeds.
     * @param reservationId the id of the active booking
     * @param ownerId the signed-in owner authorized to reject it
     */
    fun rejectOwned(reservationId: String, ownerId: String) {
        launchCall {
            repository.rejectForOwner(reservationId, ownerId)
            reservations = reservations.map {
                if (it.id == reservationId) it.copy(status = ReservationStatus.REJECTED) else it
            }
        }
    }

    private fun setStatus(
        reservationId: String,
        status: ReservationStatus
    ) {
        launchCall {
            repository.setStatus(reservationId, status)

            reservations = reservations.map {
                if (it.id == reservationId) {
                    it.copy(status = status)
                } else {
                    it
                }
            }
        }
    }
}