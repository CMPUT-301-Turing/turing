package com.turing.campsite.ui.screens.entrant

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment

import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController

import com.turing.campsite.data.auth.DeviceAuthManager
import com.turing.campsite.data.model.Reservation
import com.turing.campsite.ui.viewmodel.CampsiteViewModel
import com.turing.campsite.ui.viewmodel.ReservationViewModel
import java.util.Calendar
import androidx.compose.foundation.background
import com.google.firebase.Timestamp
import com.turing.campsite.PrimaryColor
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import com.turing.campsite.ui.viewmodel.LotteryViewModel
import java.io.File

import android.content.ContentValues
import android.os.Environment
import android.provider.MediaStore



import android.os.Build


import com.turing.campsite.data.model.Notification
import com.turing.campsite.data.model.NotificationType
import com.turing.campsite.ui.viewmodel.NotificationViewModel


import com.turing.campsite.data.model.EntryResult
import com.turing.campsite.ui.theme.Fraunces

private val PageBackground = Color(0xFFF6F4ED)
private val CardBackground = Color(0xFFFCFBF7)
private val CardBorder = Color(0xFFDFE2D8)
private val SecondaryText = Color(0xFF7A8079)

fun formatDate(timestamp: Timestamp?): String {
    if (timestamp == null) return "N/A"
    val formatter = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
    return formatter.format(timestamp.toDate())
}

fun exportReservationToCsv(context: android.content.Context, reservation: Reservation) {

    val nameOfTheCsv = "yourReservation_${reservation.id}.csv"

    val theHeader = "ID,Entrant,Owner,Campsite,Start,End,Status\n"

    val theDetailsOftheReservation = "${reservation.id},${reservation.entrantId},${reservation.ownerId},${reservation.campsiteId}," +
                "${formatDate(reservation.startDate)},${formatDate(reservation.endDate)},${reservation.status}"

    val theFilePutTogether = theHeader + theDetailsOftheReservation

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
    {

        val andTheContentValues = ContentValues().apply{put(MediaStore.MediaColumns.DISPLAY_NAME, nameOfTheCsv)
            put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")

            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.MediaColumns.IS_PENDING, 1)}


        val theIdentifierOfTheFile = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            andTheContentValues
        )


        // identifier create check
        if (theIdentifierOfTheFile ==null) {Toast.makeText(context, "identifier error",
                    Toast.LENGTH_LONG).show()


            return

        }

        val resWriteCsv = context.contentResolver.openOutputStream(theIdentifierOfTheFile)


        // check for file open
        if (resWriteCsv == null)
        {
            context.contentResolver.delete(theIdentifierOfTheFile, null, null)
            Toast.makeText(context, "cant open the file in order to write to it", Toast.LENGTH_LONG).show()


            return

        }


        resWriteCsv.use{it.write(theFilePutTogether.toByteArray())}

        val completedValues = ContentValues().apply{put(MediaStore.MediaColumns.IS_PENDING, 0)}

        context.contentResolver.update(theIdentifierOfTheFile, completedValues, null, null)
    }


    else {


        val theDownloadsDirectory = Environment.getExternalStoragePublicDirectory(
            Environment.DIRECTORY_DOWNLOADS)

        // make the folder
        if (!theDownloadsDirectory.exists()){theDownloadsDirectory.mkdirs() }


        val theFileItself = File(theDownloadsDirectory, nameOfTheCsv)


        //write
        theFileItself.writeText(theFilePutTogether)
    }

    Toast.makeText(context, "Download Completed!", Toast.LENGTH_LONG).show()
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntrantAcceptReservationScreen(
    navController: NavController,
    campsiteId: String,
    lotteryId: String
) {
    val context = LocalContext.current
    val reservationViewModel: ReservationViewModel = viewModel()
    val campsiteViewModel: CampsiteViewModel = viewModel()

    val notificationViewModel: NotificationViewModel = viewModel()

    val lotteryViewModel: LotteryViewModel = viewModel()
    var lotteryCheckComplete by remember { mutableStateOf(false)}

    val entrantId = DeviceAuthManager().currentUid.orEmpty()

    LaunchedEffect(campsiteId, lotteryId, entrantId){
        lotteryCheckComplete = false
        campsiteViewModel.select(campsiteId)

        if (lotteryId.isNotBlank() && entrantId.isNotBlank()) {
            lotteryViewModel.select(lotteryId, entrantId) {
                lotteryCheckComplete = true
            }
        }

        else{lotteryCheckComplete = true}

    }

    val campsite = campsiteViewModel.selectedCampsite
    val lottery = lotteryViewModel.selectedLottery

    val isLotteryWinner = lottery?.id == lotteryId &&
            lotteryViewModel.entries.any{
                it.entrantId == entrantId && it.result == EntryResult.WON
            }

    var startDate by remember { mutableStateOf<Timestamp?>(null)}
    var endDate by remember { mutableStateOf<Timestamp?>(null)}
    var rulesAccepted by remember { mutableStateOf(false)}

    fun showDatePicker(isStart: Boolean){
        if (!isStart && startDate == null) return

        val today = Calendar.getInstance().apply{
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val bookingStartCalendar = Calendar.getInstance().apply{
            time =lottery?.bookingStart?.toDate()?:today.time
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val minBookingDate = maxOf(today.timeInMillis, bookingStartCalendar.timeInMillis)

        val minimumDate = if (!isStart && startDate != null){
            maxOf(minBookingDate, startDate!!.toDate().time)

        }

        else{minBookingDate }

        val calendar = Calendar.getInstance().apply {timeInMillis = minimumDate}

        val theDialog = DatePickerDialog(
            context,
            { _, year, month, day ->
                val cal = Calendar.getInstance()
                cal.set(year, month, day, 0, 0, 0)
                cal.set(Calendar.MILLISECOND, 0)

                val timestamp = Timestamp(cal.time)

                if (isStart) {
                    startDate = timestamp

                    if (endDate != null && endDate!!.toDate().before(timestamp.toDate())) {
                        endDate = null
                    }
                } else if (startDate != null && !timestamp.toDate().before(startDate!!.toDate())) {
                    endDate = timestamp
                }
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )

        theDialog.datePicker.minDate = minimumDate

        lottery?.bookingEnd?.toDate()?.let {
            val maximumDate = Calendar.getInstance().apply {
                time = it
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }

            theDialog.datePicker.maxDate = maximumDate.timeInMillis
        }

        theDialog.show()
    }

    val validDateRange= startDate?.let{start->endDate?.let{end->!end.toDate().before(start.toDate())}}== true

    val canConfirm =isLotteryWinner &&validDateRange &&(campsite?.confirmationRequired == false || rulesAccepted)

    if (!lotteryCheckComplete) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
    } else if (!isLotteryWinner) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Only lottery winners can make a reservation.",
                color = PrimaryColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedButton(
                onClick = { navController.popBackStack() }
            ) {
                Text("Exit")
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PageBackground)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        Text(
            text = "Reserve Campsite",
            fontSize = 24.sp,
            fontFamily = Fraunces,
            fontWeight = FontWeight.Bold,
            color = PrimaryColor
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = campsite?.name ?: "Campsite",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryColor
                )

                Button(
                    onClick = { showDatePicker(true) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                ) {
                    Text(if (startDate == null) "Select Start Date" else "Start: ${formatDate(startDate)}")
                }

                Button(
                    onClick = { showDatePicker(false) },
                    enabled = startDate != null,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                ) {
                    Text(if (endDate == null) "Select End Date" else "End: ${formatDate(endDate)}")
                }
            }
        }

        if (campsite != null && campsite.confirmationRequired) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        text = "Campsite Rules:\n",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryColor
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = campsite.rulesText,
                        fontSize = 12.sp,
                        color = SecondaryText,
                        lineHeight = 16.sp
                    )



                    Spacer(modifier = Modifier.height(8.dp))


                    Text(text = "\nCancellation Policy:\n${campsite.cancellationPolicy}",
                        fontSize = 12.sp,
                        color = SecondaryText,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = CardBorder)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = rulesAccepted,
                            onCheckedChange = { rulesAccepted = it },
                            colors = CheckboxDefaults.colors(checkedColor = PrimaryColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "I have read and understood the rules of this campsite. I am aware that not following these rules could lead to eviction from the campsite.",
                            fontSize = 12.sp,
                            color = SecondaryText,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = {

                if(canConfirm){

                    val newReservation = Reservation(
                        entrantId = DeviceAuthManager().currentUid.orEmpty(),
                        ownerId = campsite?.ownerId ?: "",
                        campsiteId = campsiteId,
                        lotteryId = lotteryId,
                        startDate = startDate,
                        endDate = endDate,
                        rulesAccepted = rulesAccepted
                    )
                    reservationViewModel.add(newReservation)

                    notificationViewModel.send(
                        Notification(
                            toUserId = newReservation.entrantId,
                            fromUserId = "",
                            type = NotificationType.RESERVATION_CONFIRMED,
                            title = "Reservation confirmed",
                            body = "Your reservation for ${campsite?.name ?: "the campsite"} has been confirmed."
                        )
                    )

                    Toast.makeText(context, "Booking Confirmed!", Toast.LENGTH_SHORT).show()
                    exportReservationToCsv(context, newReservation)
                    navController.popBackStack()
                }
            },
            enabled = canConfirm,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(9.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
        ) {
            Text("Confirm Booking", fontSize = 14.sp)
        }

        OutlinedButton(
            onClick = {Toast.makeText(context, "Reservation Declined", Toast.LENGTH_SHORT).show()
                navController.popBackStack() },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(9.dp),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Text("Decline Reservation", fontSize = 14.sp, color = SecondaryText)
        }
    }
}}