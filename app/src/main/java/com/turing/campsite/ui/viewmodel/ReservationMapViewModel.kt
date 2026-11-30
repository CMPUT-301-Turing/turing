package com.turing.campsite.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.turing.campsite.data.model.Campsite
import com.turing.campsite.data.model.Reservation
import com.turing.campsite.data.model.ReservationStatus
import com.turing.campsite.data.repository.CampsiteRepository
import com.turing.campsite.data.repository.ReservationRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.util.Date

/** Which reservations the map shows. */
enum class ReservationMapFilter { ALL, ACTIVE, PAST }

/**
 * One pin on the reservation map: a campsite and the entrant's reservations there.
 *
 * @property campsite the campsite the pin is for
 * @property latitude the pin's latitude
 * @property longitude the pin's longitude
 * @property reservations the entrant's reservations at this campsite, newest first
 * @property isActive true if any of those reservations is still upcoming or ongoing
 */
data class ReservationPin(
    val campsite: Campsite,
    val latitude: Double,
    val longitude: Double,
    val reservations: List<Reservation>,
    val isActive: Boolean
)

/**
 * The logic behind the reservation map, kept separate from Firestore so it can be unit tested.
 */
object ReservationMapPins {

    /**
     * Reads a campsite's mapLocation string, which is saved as "lat,lng".
     *
     * @param mapLocation the saved location text
     * @return the latitude and longitude, or null if it's missing or not a real coordinate
     */
    fun parseLocation(mapLocation: String): Pair<Double, Double>? {
        val parts = mapLocation.split(",")
        if (parts.size != 2) return null
        val lat = parts[0].trim().toDoubleOrNull() ?: return null
        val lng = parts[1].trim().toDoubleOrNull() ?: return null
        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return null
        return lat to lng
    }

    /**
     * Whether a reservation counts as active (upcoming or ongoing).
     *
     * An ACTIVE reservation whose end date has already passed counts as past,
     * the same rule the campsite lists screen uses.
     *
     * @param reservation the reservation to check
     * @param now the current time
     * @return true if it's active
     */
    fun isActive(reservation: Reservation, now: Date = Date()): Boolean {
        if (reservation.status != ReservationStatus.ACTIVE) return false
        val end = reservation.endDate?.toDate() ?: return true
        return !end.before(startOfDay(now))
    }

    /**
     * Groups reservations into one pin per campsite.
     *
     * Campsites without a valid location are left out, so a pin never shows
     * up in the wrong place.
     *
     * @param reservations the entrant's reservations
     * @param campsites the campsites those reservations are for, by id
     * @param now the current time
     * @return one pin per campsite that has a location
     */
    fun build(
        reservations: List<Reservation>,
        campsites: Map<String, Campsite>,
        now: Date = Date()
    ): List<ReservationPin> =
        reservations.groupBy { it.campsiteId }.mapNotNull { (campsiteId, stays) ->
            val campsite = campsites[campsiteId] ?: return@mapNotNull null
            val (lat, lng) = parseLocation(campsite.mapLocation) ?: return@mapNotNull null
            ReservationPin(
                campsite = campsite,
                latitude = lat,
                longitude = lng,
                reservations = stays.sortedByDescending { it.startDate?.toDate()?.time ?: 0L },
                isActive = stays.any { isActive(it, now) }
            )
        }

    /**
     * Keeps only the pins the selected filter should show.
     *
     * @param pins every pin
     * @param filter the selected filter
     * @return the pins to show
     */
    fun filter(pins: List<ReservationPin>, filter: ReservationMapFilter): List<ReservationPin> =
        when (filter) {
            ReservationMapFilter.ALL -> pins
            ReservationMapFilter.ACTIVE -> pins.filter { it.isActive }
            ReservationMapFilter.PAST -> pins.filter { !it.isActive }
        }

    /**
     * Counts reservations whose campsite has no valid location, so the screen
     * can say how many are missing from the map.
     *
     * @param reservations the entrant's reservations
     * @param pins the pins built from them
     * @return how many reservations aren't on the map
     */
    fun countMissing(reservations: List<Reservation>, pins: List<ReservationPin>): Int =
        reservations.size - pins.sumOf { it.reservations.size }

    private fun startOfDay(date: Date): Date {
        val calendar = java.util.Calendar.getInstance()
        calendar.time = date
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
        calendar.set(java.util.Calendar.MINUTE, 0)
        calendar.set(java.util.Calendar.SECOND, 0)
        calendar.set(java.util.Calendar.MILLISECOND, 0)
        return calendar.time
    }
}

/**
 * Loads an entrant's reservations and their campsites for the reservation map.
 *
 * @property pins one pin per campsite the entrant has a reservation at
 * @property missingCount how many reservations couldn't be placed on the map
 * @property hasLoaded true once the first load has finished
 */
class ReservationMapViewModel(
    private val reservationRepository: ReservationRepository = ReservationRepository(),
    private val campsiteRepository: CampsiteRepository = CampsiteRepository()
) : BaseViewModel() {

    var pins by mutableStateOf<List<ReservationPin>>(emptyList())
        private set

    var missingCount by mutableStateOf(0)
        private set

    var hasLoaded by mutableStateOf(false)
        private set

    /**
     * Loads the entrant's reservations and the campsites they're at.
     *
     * @param entrantId the uid of the signed-in entrant
     */
    fun load(entrantId: String) {
        launchCall {
            try {
                val reservations = reservationRepository.listByEntrant(entrantId)
                // Load each campsite once, all at the same time.
                val campsites = coroutineScope {
                    reservations.map { it.campsiteId }.distinct()
                        .map { id -> async { id to runCatching { campsiteRepository.get(id) }.getOrNull() } }
                        .awaitAll()
                }.mapNotNull { (id, campsite) -> campsite?.let { id to it } }.toMap()

                pins = ReservationMapPins.build(reservations, campsites)
                missingCount = ReservationMapPins.countMissing(reservations, pins)
            } finally {
                hasLoaded = true
            }
        }
    }
}
