package com.turing.campsite.ui.mapper


import com.turing.campsite.data.model.Lottery
import com.turing.campsite.ui.components.LotteryFormData
import java.util.Date

/**
 * These functions are used to convert from the firebase representation to the app representation of "Lottery" type and vice versa
 * @param ownerId the uid of the owner
 * @param campsites is the list of campsites participating in the lottery
 * @param existing is the lottery that is being edited in the edit mode
 * @return Lottery is returned and converted from the form data used to create and edit the lottery
 */

fun LotteryFormData.toLottery(ownerId: String, campsites: List<String>): Lottery{
    var stat = ""
    if (registrationEnd!=null && registrationStart!=null){
        if (registrationEnd.toDate().after(Date()) && Date().after(registrationStart.toDate())){
            stat = "Active"
        }
        else{
            stat = "Closed"
        }
    }
    if (numberOfWinners == ""){
        return Lottery(
            name = name,
            ownerId = ownerId,
            campsiteID = campsites,
            registrationStart = registrationStart,
            registrationEnd = registrationEnd,
            bookingStart = bookingStart,
            bookingEnd = bookingEnd,
            winnerCount = "0".toInt(),
            lotteryCap = lotteryCapacity.toIntOrNull() ?: 0,
            capOn = maximumCapacityEnabled,
            status = stat
        )
    }
    return Lottery(
        name = name,
        ownerId = ownerId,
        campsiteID = campsites,
        registrationStart = registrationStart,
        registrationEnd = registrationEnd,
        bookingStart = bookingStart,
        bookingEnd = bookingEnd,
        winnerCount = numberOfWinners.toInt(),
        lotteryCap = lotteryCapacity.toIntOrNull() ?: 0,
        capOn = maximumCapacityEnabled,
        status = stat,
        multi = multi,
        ownerList = ownersList
    )
}
fun LotteryFormData.toUpdatedLottery(
    existing: Lottery
): Lottery{
    return existing.copy(
        name = name,
        campsiteID = selectedCampsiteIds.toList(),
        registrationStart = registrationStart ?: existing.registrationStart,
        registrationEnd = registrationEnd ?: existing.registrationEnd,
        bookingStart = bookingStart  ?: existing.bookingStart,
        bookingEnd = bookingEnd  ?: existing.bookingEnd,
        winnerCount = numberOfWinners.toIntOrNull() ?: existing.winnerCount,
        lotteryCap = lotteryCapacity.toIntOrNull() ?: existing.lotteryCap,
        capOn = maximumCapacityEnabled,
        ownerList = ownersList,
        multi = multi
    )
}
fun Lottery.toLotteryFormData(): LotteryFormData {
    return LotteryFormData(
        ownerId = ownerId,
        selectedCampsiteIds = campsiteID.toSet(),
        registrationStart = registrationStart,
        registrationEnd = registrationEnd,
        bookingStart = bookingStart,
        bookingEnd = bookingEnd,
        numberOfWinners = winnerCount.toString(),
        maximumCapacityEnabled = capOn,
        lotteryCapacity = lotteryCap.toString(),
        ownerList,
        name = name,
        multi = multi
    )
}