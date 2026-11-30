package com.turing.campsite.ui.mapper

import com.google.firebase.Timestamp
import com.turing.campsite.data.model.Lottery
import org.junit.Assert.*
import org.junit.Test

class LotteryMapperTest {
    @Test fun ordinaryEdit_preservesStoredStatusDatesAndUnseenCoownerLinks() {
        val current = Lottery(id = "shared", ownerId = "organizer", ownerList = listOf("coowner"),
            campsiteID = listOf("own-site", "unseen-site"), status = "drawn", multi = true,
            registrationStart = Timestamp(1000,0), registrationEnd = Timestamp(2000,0),
            bookingStart = Timestamp(3000,0), bookingEnd = Timestamp(4000,0), winnerCount = 4)
        val edit = current.toLotteryFormData().copy(name = "New name", numberOfWinners = "6")
        val saved = edit.toUpdatedLottery(current)
        assertEquals("drawn", saved.status)
        assertEquals(current.campsiteID, saved.campsiteID)
        assertEquals(current.ownerList, saved.ownerList)
        assertEquals(current.ownerId, saved.ownerId)
        assertEquals(current.bookingStart, saved.bookingStart)
        assertEquals(current.registrationEnd, saved.registrationEnd)
        assertEquals(6, saved.winnerCount)
        assertEquals("New name", saved.name)
    }
}
