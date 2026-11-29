package com.turing.campsite.ui.screens.entrant

import android.app.DatePickerDialog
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

private val PageBackground = Color(0xFFF6F4ED)
private val CardBackground = Color(0xFFFCFBF7)
private val CardBorder = Color(0xFFDFE2D8)
private val SecondaryText = Color(0xFF7A8079)

fun formatDate(timestamp: Timestamp?): String {
    if (timestamp == null) return "N/A"
    val formatter = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
    return formatter.format(timestamp.toDate())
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

    LaunchedEffect(campsiteId) {
        campsiteViewModel.select(campsiteId)
    }

    val campsite = campsiteViewModel.selectedCampsite

    var startDate by remember { mutableStateOf<Timestamp?>(null) }
    var endDate by remember { mutableStateOf<Timestamp?>(null) }
    var rulesAccepted by remember { mutableStateOf(false) }

    fun showDatePicker(isStart: Boolean) {
        val calendar = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val cal = Calendar.getInstance()
                cal.set(year, month, day, 0, 0, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val timestamp = Timestamp(cal.time)
                if (isStart) startDate = timestamp else endDate = timestamp
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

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
                if (startDate != null && endDate != null && (campsite?.confirmationRequired == false || rulesAccepted)) {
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
                    navController.popBackStack()
                }
            },
            enabled = startDate != null && endDate != null && (campsite?.confirmationRequired == false || rulesAccepted),
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(9.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
        ) {
            Text("Confirm Booking", fontSize = 14.sp)
        }

        OutlinedButton(
            onClick = { navController.popBackStack() },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(9.dp),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Text("Decline Reservation", fontSize = 14.sp, color = SecondaryText)
        }
    }
}