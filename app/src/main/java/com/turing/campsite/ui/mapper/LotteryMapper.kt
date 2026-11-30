package com.turing.campsite.ui.mapper


import com.turing.campsite.data.model.Lottery
import com.turing.campsite.ui.components.LotteryFormData
import java.util.Date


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
    var stat = ""
    if (registrationEnd!=null && registrationStart!=null){
        if (registrationEnd.toDate().after(Date()) && Date().after(registrationStart.toDate())){
            stat = "Active"
        }
        else if(registrationStart.toDate().after(Date())){
            stat = "Upcoming"
        }
        else{
            stat = "Closed"
        }
    }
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
        multi = multi,
        status = stat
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