package com.turing.campsite.ui.screens.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.turing.campsite.PrimaryColor
import com.turing.campsite.data.auth.LocalCurrentUid
import com.turing.campsite.data.model.Reservation
import com.turing.campsite.data.model.ReservationStatus
import com.turing.campsite.ui.viewmodel.ReservationViewModel

import java.text.SimpleDateFormat
import java.util.Locale
import com.turing.campsite.ui.theme.Fraunces

private val PageBackground = Color(0xFFF6F4ED)
private val CardBackground = Color(0xFFFCFBF7)
private val CardBorder = Color(0xFFDFE2D8)
private val ChipBackground = Color(0xFFE8EFE3)
private val SecondaryText = Color(0xFF7A8079)
private val RejectBackground = Color(0xFFF7E9E5)
private val RejectColor = Color(0xFFB45345)
private val CancelledBackground = Color(0xFFF7E9E5)
private val CompletedBackground = Color(0xFFE9EBE5)

private enum class ReservationSection(
    val label: String,
    val heading: String,
    val description: String
) {
    ACTIVE(
        label = "Active",
        heading = "Upcoming stays",
        description = "Reject cancels the booking and issues a refund to the entrant."
    ),
    PAST(
        label = "Past",
        heading = "Completed stays",
        description = "These stays have ended. You can still message each entrant."
    ),
    CANCELLED(
        label = "Cancelled",
        heading = "Cancelled bookings",
        description = "These bookings are no longer active. Message entrants for any follow-up."
    )
}

private fun formatDate(timestamp: com.google.firebase.Timestamp?): String {
    if (timestamp == null) return "No date"

    val date = timestamp.toDate()

    val format = SimpleDateFormat("dd MMM", Locale.getDefault())
    return format.format(date)
}

/**
 * Displays reservations for campsites owned by the user.
 *
 * @param reservations the reservations to list
 * @param entrantNames entrant names by uid, so cards show names instead of uids
 * @param campsiteName the campsite the reservations are for, or null for samples
 */
@Composable
fun OwnerCampsiteHistoryScreen(
    reservationViewModel: ReservationViewModel,
    onBackClick: () -> Unit,
    onMessageClick: (String) -> Unit,
    onRejectClick: (String) -> Unit,

    reservations: List<Reservation>,

    entrantNames: Map<String, String> = emptyMap(),
    campsiteName: String? = null
) {
    var selectedSection by rememberSaveable {
        mutableStateOf(ReservationSection.ACTIVE)
    }

    val currentOwnerId = LocalCurrentUid.current

    LaunchedEffect(currentOwnerId) {
        if (currentOwnerId.isNotEmpty()) {
            reservationViewModel.loadForOwner(currentOwnerId)
        }
    }

    val visibleReservations = reservations.filter {
        when (selectedSection) {
            ReservationSection.ACTIVE -> it.status == ReservationStatus.ACTIVE
            ReservationSection.PAST -> it.status == ReservationStatus.COMPLETED
            ReservationSection.CANCELLED -> it.status == ReservationStatus.CANCELLED || it.status == ReservationStatus.REJECTED
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
            .padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to campsite details",
                    modifier = Modifier.size(22.dp),
                    tint = PrimaryColor
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "Campsite Details",
                fontSize = 22.sp,
                fontFamily = Fraunces,
                fontWeight = FontWeight.Bold,
                color = PrimaryColor
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        ReservationSectionTabs(
            selectedSection = selectedSection,
            onSectionSelected = {
                selectedSection = it
            }
        )

        Spacer(modifier = Modifier.height(22.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selectedSection.heading,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryColor
            )

            Text(
                text = "${visibleReservations.size} bookings",
                fontSize = 11.sp,
                color = SecondaryText
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = campsiteName ?: "All campsites · As of 20 Oct 2026",
            fontSize = 11.sp,
            color = SecondaryText
        )

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(
                items = visibleReservations,
                key = { it.id }
            ) { reservation ->
                OwnerReservationCard(
                    reservation = reservation,
                    entrantName = entrantNames[reservation.entrantId] ?: reservation.entrantId,
                    campsiteName = campsiteName ?: reservation.campsiteId,
                    onMessageClick = {
                        onMessageClick(reservation.id)
                    },
                    onRejectClick = {

                        onRejectClick(reservation.id)
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = SecondaryText
                    )

                    Text(
                        text = selectedSection.description,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = SecondaryText
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun ReservationSectionTabs(
    selectedSection: ReservationSection,
    onSectionSelected: (ReservationSection) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ReservationSection.entries.forEach { section ->
            val selected = selectedSection == section

            Surface(
                onClick = {
                    onSectionSelected(section)
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                color = if (selected) {
                    PrimaryColor
                } else {
                    CardBackground
                },
                border = if (selected) {
                    null
                } else {
                    BorderStroke(1.dp, CardBorder)
                }
            ) {
                Text(
                    text = section.label,
                    modifier = Modifier.padding(
                        horizontal = 8.dp,
                        vertical = 10.dp
                    ),
                    fontSize = 12.sp,
                    fontWeight = if (selected) {
                        FontWeight.SemiBold
                    } else {
                        FontWeight.Normal
                    },
                    color = if (selected) {
                        Color.White
                    } else {
                        PrimaryColor
                    },
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun OwnerReservationCard(
    reservation: Reservation,
    entrantName: String,
    campsiteName: String,
    onMessageClick: () -> Unit,
    onRejectClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = entrantName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryColor
                    )

                    Text(
                        text = campsiteName,
                        fontSize = 12.sp,
                        color = PrimaryColor
                    )

                    Text(
                        text = "${formatDate(reservation.startDate)} - ${formatDate(reservation.endDate)}",
                        fontSize = 11.sp,
                        color = SecondaryText
                    )
                }

                ReservationStatusBadge(reservation.status)
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp),
                color = CardBorder
            ) {}

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReservationActionButton(
                    label = "Message",
                    icon = Icons.Outlined.ChatBubbleOutline,
                    onClick = onMessageClick,
                    modifier = Modifier.weight(1f)
                )


                if (reservation.status == ReservationStatus.ACTIVE) {
                    ReservationActionButton(
                        label = "Reject",
                        icon = Icons.Outlined.Close,
                        onClick = onRejectClick,
                        destructive = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReservationStatusBadge(
    status: ReservationStatus
) {
    val label: String
    val backgroundColor: Color
    val textColor: Color

    when (status) {
        ReservationStatus.ACTIVE -> {
            label = "Confirmed"
            backgroundColor = ChipBackground
            textColor = PrimaryColor
        }
        ReservationStatus.COMPLETED -> {
            label = "Completed"
            backgroundColor = CompletedBackground
            textColor = PrimaryColor
        }
        else -> {
            label = "Cancelled"
            backgroundColor = CancelledBackground
            textColor = RejectColor
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = backgroundColor
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(
                horizontal = 9.dp,
                vertical = 5.dp
            ),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = textColor
        )
    }
}

@Composable
private fun ReservationActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false
) {
    val backgroundColor = if (destructive) {
        RejectBackground
    } else {
        ChipBackground
    }

    val contentColor = if (destructive) {
        RejectColor
    } else {
        PrimaryColor
    }

    Surface(
        onClick = onClick,
        modifier = modifier.height(36.dp),
        shape = RoundedCornerShape(7.dp),
        color = backgroundColor
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(
                7.dp,
                Alignment.CenterHorizontally
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = contentColor
            )

            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = contentColor
            )
        }
    }
}