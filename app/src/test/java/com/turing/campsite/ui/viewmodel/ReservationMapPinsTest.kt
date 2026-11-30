package com.turing.campsite.ui.viewmodel

import com.google.firebase.Timestamp
import com.turing.campsite.data.model.Campsite
import com.turing.campsite.data.model.Reservation
import com.turing.campsite.data.model.ReservationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

/**
 * Tests how reservations are turned into pins on the reservation map.
 */
class ReservationMapPinsTest {

    private val day = 86_400_000L
    private val now = Date(1_780_000_000_000L)

    private fun stay(
        id: String,
        campsiteId: String,
        startDaysFromNow: Int,
        endDaysFromNow: Int,
        status: ReservationStatus = ReservationStatus.ACTIVE
    ) = Reservation(
        id = id,
        campsiteId = campsiteId,
        startDate = Timestamp(Date(now.time + startDaysFromNow * day)),
        endDate = Timestamp(Date(now.time + endDaysFromNow * day)),
        status = status
    )

    private val lake = Campsite(id = "lake", name = "Lakeside", mapLocation = "52.87, -118.08")
    private val pine = Campsite(id = "pine", name = "Pine Ridge", mapLocation = "51.09,-115.36")
    private val noLocation = Campsite(id = "none", name = "Hidden Site", mapLocation = "")

    @Test
    fun parseLocation_readsLatLngWithOrWithoutSpaces() {
        assertEquals(52.87 to -118.08, ReservationMapPins.parseLocation("52.87, -118.08"))
        assertEquals(51.09 to -115.36, ReservationMapPins.parseLocation("51.09,-115.36"))
    }

    @Test
    fun parseLocation_rejectsMissingOrInvalidLocations() {
        assertNull(ReservationMapPins.parseLocation(""))
        assertNull(ReservationMapPins.parseLocation("Jasper, AB"))
        assertNull(ReservationMapPins.parseLocation("1,2,3"))
        assertNull(ReservationMapPins.parseLocation("95.0,10.0"))
        assertNull(ReservationMapPins.parseLocation("10.0,190.0"))
    }

    @Test
    fun isActive_upcomingActiveStay_isActive() {
        assertTrue(ReservationMapPins.isActive(stay("r1", "lake", 3, 5), now))
    }

    @Test
    fun isActive_activeStayThatAlreadyEnded_countsAsPast() {
        assertFalse(ReservationMapPins.isActive(stay("r1", "lake", -6, -2), now))
    }

    @Test
    fun isActive_cancelledOrCompleted_isPast() {
        assertFalse(ReservationMapPins.isActive(stay("r1", "lake", 3, 5, ReservationStatus.CANCELLED), now))
        assertFalse(ReservationMapPins.isActive(stay("r2", "lake", -9, -5, ReservationStatus.COMPLETED), now))
    }

    @Test
    fun build_groupsStaysIntoOnePinPerCampsite() {
        val stays = listOf(
            stay("old", "lake", -40, -37, ReservationStatus.COMPLETED),
            stay("new", "lake", 10, 12),
            stay("p1", "pine", -20, -18, ReservationStatus.COMPLETED)
        )
        val pins = ReservationMapPins.build(stays, mapOf("lake" to lake, "pine" to pine), now)

        assertEquals(2, pins.size)
        val lakePin = pins.first { it.campsite.id == "lake" }
        assertEquals(listOf("new", "old"), lakePin.reservations.map { it.id }) // newest first
        assertTrue(lakePin.isActive) // one upcoming stay makes the pin active
        assertFalse(pins.first { it.campsite.id == "pine" }.isActive)
        assertEquals(52.87, lakePin.latitude, 1e-9)
    }

    @Test
    fun build_leavesOutCampsitesWithoutALocationOrThatWereDeleted() {
        val stays = listOf(
            stay("a", "lake", 1, 2),
            stay("b", "none", 1, 2),
            stay("c", "deleted", 1, 2)
        )
        val pins = ReservationMapPins.build(stays, mapOf("lake" to lake, "none" to noLocation), now)

        assertEquals(listOf("lake"), pins.map { it.campsite.id })
        assertEquals(2, ReservationMapPins.countMissing(stays, pins))
    }

    @Test
    fun filter_showsAllActiveOrPastPins() {
        val stays = listOf(
            stay("a", "lake", 1, 2),
            stay("b", "pine", -9, -5, ReservationStatus.COMPLETED)
        )
        val pins = ReservationMapPins.build(stays, mapOf("lake" to lake, "pine" to pine), now)

        assertEquals(2, ReservationMapPins.filter(pins, ReservationMapFilter.ALL).size)
        assertEquals(listOf("lake"), ReservationMapPins.filter(pins, ReservationMapFilter.ACTIVE).map { it.campsite.id })
        assertEquals(listOf("pine"), ReservationMapPins.filter(pins, ReservationMapFilter.PAST).map { it.campsite.id })
    }
}
