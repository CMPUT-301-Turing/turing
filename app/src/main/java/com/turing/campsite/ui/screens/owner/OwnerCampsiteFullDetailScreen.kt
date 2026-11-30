package com.turing.campsite.ui.screens.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.compose.ui.platform.LocalConfiguration

import com.turing.campsite.ui.components.CampsiteCover
import com.turing.campsite.ui.components.CampsiteInformationCard
import com.turing.campsite.ui.components.CampsitePoliciesCard
import com.turing.campsite.ui.components.CampsiteReviewsSection
import com.turing.campsite.ui.components.CampsiteDetailCard
import com.turing.campsite.PrimaryColor

import com.turing.campsite.data.model.Review
import com.turing.campsite.data.model.Campsite
import com.turing.campsite.data.model.Lottery
import com.turing.campsite.data.model.Reservation
import com.turing.campsite.data.model.ReservationStatus
import com.turing.campsite.ui.viewmodel.CampsiteViewModel
import com.turing.campsite.ui.viewmodel.LotteryViewModel
import com.turing.campsite.ui.viewmodel.ReservationViewModel

import java.text.SimpleDateFormat
import java.util.Calendar
import com.turing.campsite.ui.theme.Fraunces

private val PageBackground = Color(0xFFF6F4ED)
private val CardBackground = Color(0xFFFCFBF7)
private val CardBorder = Color(0xFFDFE2D8)
private val ChipBackground = Color(0xFFE8EFE3)
private val SecondaryText = Color(0xFF7A8079)

/**
 * Detailed campsite information for the owner, loaded from Firestore.
 *
 * Loads the campsite, lottery and reservations for [campsiteId],
 * then shows them with the stateless overload below.
 */
@Composable
fun OwnerCampsiteFullDetailScreen(
    onBackClick: () -> Unit,
    onEditClick: () -> Unit,
    onQRCodeClick: () -> Unit,
    onEditLotteryClick: (String) -> Unit,
    onLotteryClick: (String) -> Unit,
    onReservationsClick: () -> Unit,
    campsiteViewModel: CampsiteViewModel,
    lotteryViewModel: LotteryViewModel,
    reservationViewModel: ReservationViewModel,
    campsiteId: String
) {

    LaunchedEffect(campsiteId) {
        campsiteViewModel.select(campsiteId)
    }

    LaunchedEffect(campsiteId) {
        reservationViewModel.loadActiveForCampsite(campsiteId)
    }

    LaunchedEffect(campsiteId) {
        lotteryViewModel.selectWithCampID(campsiteId)
    }

    OwnerCampsiteFullDetailScreen(
        campsite = campsiteViewModel.selectedCampsite,
        lotteries = listOfNotNull(lotteryViewModel.selectedLottery),
        onBackClick = onBackClick,
        onEditClick = onEditClick,
        onQRCodeClick = onQRCodeClick,
        onEditLotteryClick = onEditLotteryClick,
        onLotteryClick = onLotteryClick,
        onReservationsClick = onReservationsClick,
        reviews = campsiteViewModel.reviews,
        reservations = reservationViewModel.reservations
    )
}

/**
 * Detailed campsite information for the owner.
 *
 * Stateless: shows the given campsite and reservations.
 */
@Composable
fun OwnerCampsiteFullDetailScreen(
    campsite: Campsite?,
    lotteries: List<Lottery>,
    onBackClick: () -> Unit,
    onEditClick: () -> Unit,
    onQRCodeClick: () -> Unit,
    onEditLotteryClick: (String) -> Unit,
    onLotteryClick: (String) -> Unit,
    onReservationsClick: () -> Unit,
    reviews: List<Review> = emptyList(),
    reservations: List<Reservation> = emptyList()
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to owner home",
                    tint = PrimaryColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "Campsite Details",
                fontSize = 20.sp,
                fontFamily = Fraunces,
                fontWeight = FontWeight.Bold,
                color = PrimaryColor
            )
        }

        if (campsite == null) {
            Text(
                text = "Campsite details not found.",
                modifier = Modifier.padding(20.dp)
            )
        } else {
            // Scrollable campsite details
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                CampsiteCover(campsite.name, campsite.location, campsite.imageUrl)

                Column(
                    modifier = Modifier.padding(
                        horizontal = 20.dp,
                        vertical = 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Main campsite actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        CampsiteAction(
                            label = "Edit Campsite",
                            icon = Icons.Outlined.Edit,
                            onClick = onEditClick,
                            modifier = Modifier.weight(1f)
                        )

                        CampsiteAction(
                            label = "QR Code",
                            icon = Icons.Outlined.QrCode2,
                            onClick = onQRCodeClick,
                            modifier = Modifier.weight(1f)
                        )
                    }


                    BookedDatesSection(reservations)

                    CampsiteInformationCard(
                        campsite.maxOccupancy,
                        campsite.description,
                        campsite.tags
                    )

                    CampsiteReviewsSection(
                        rating = "%.2f".format(campsite.ratingAverage),
                        reviewCount = campsite.ratingCount,
                        reviews = reviews
                    )

                    CampsitePoliciesCard(
                        rulesText = campsite.rulesText,
                        cancellationPolicy = campsite.cancellationPolicy,
                        confirmationRequired = campsite.confirmationRequired
                    )

                    CampsiteViewSection(
                        lotteries = lotteries,
                        onLotteryClick = onLotteryClick,
                        onEditLotteryClick = onEditLotteryClick,
                        onReservationsClick = onReservationsClick
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

/**
 * Circular action shortcut displayed below the cover image.
 */
@Composable
private fun CampsiteAction(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .background(ChipBackground, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = PrimaryColor
            )
        }

        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            color = PrimaryColor
        )
    }
}

/**
 * Read-only calendar showing actual active reservation dates.
 */
@Composable
private fun BookedDatesSection(reservations: List<Reservation>) {
    val calendar = Calendar.getInstance()
    val year = calendar.get(Calendar.YEAR)
    val month = calendar.get(Calendar.MONTH)

    val configuration = LocalConfiguration.current
    val locale = configuration.locales[0]

    val firstDay = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    val offset = (firstDay.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val daysInMonth = firstDay.getActualMaximum(Calendar.DAY_OF_MONTH)
    val totalCells = ((offset + daysInMonth + 6) / 7) * 7

    val calendarDays: List<Int?> = List(totalCells) { index ->
        val day = index - offset + 1
        if (day in 1..daysInMonth) day else null
    }

    val bookedDates = mutableSetOf<Int>()

    reservations
        .filter { it.status == ReservationStatus.ACTIVE }
        .forEach { reservation ->
            val start = reservation.startDate?.toDate() ?: return@forEach
            val end = reservation.endDate?.toDate() ?: start

            val current = Calendar.getInstance().apply {
                time = start
            }

            val last = Calendar.getInstance().apply {
                time = end
            }

            while (!current.after(last)) {
                if (
                    current.get(Calendar.YEAR) == year &&
                    current.get(Calendar.MONTH) == month
                ) {
                    bookedDates.add(current.get(Calendar.DAY_OF_MONTH))
                }

                current.add(Calendar.DAY_OF_MONTH, 1)
            }
        }

    val weekdays = listOf("M", "T", "W", "T", "F", "S", "S")

    CampsiteDetailCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = null,
                modifier = Modifier.size(19.dp),
                tint = PrimaryColor
            )

            Text(
                text = "Currently Booked Dates",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryColor
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = SimpleDateFormat(
                    "MMMM yyyy",
                    locale
                ).format(firstDay.time),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = PrimaryColor
            )

            Text(
                text = "${bookedDates.size} booked dates",
                fontSize = 11.sp,
                color = SecondaryText
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // Weekday headings
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdays.forEach { day ->
                    Text(
                        text = day,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontSize = 11.sp,
                        color = SecondaryText
                    )
                }
            }

            // Calendar weeks
            calendarDays.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        val isBooked = day != null && day in bookedDates

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(2.dp)
                                .aspectRatio(1f)
                                .background(
                                    color = if (isBooked) {
                                        PrimaryColor
                                    } else {
                                        Color.Transparent
                                    },
                                    shape = RoundedCornerShape(6.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (day != null) {
                                Text(
                                    text = day.toString(),
                                    fontSize = 12.sp,
                                    fontWeight = if (isBooked) {
                                        FontWeight.SemiBold
                                    } else {
                                        FontWeight.Normal
                                    },
                                    color = if (isBooked) {
                                        Color.White
                                    } else {
                                        PrimaryColor
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Calendar legend
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .background(
                        PrimaryColor,
                        RoundedCornerShape(2.dp)
                    )
            )

            Text(
                text = "Booked / reserved",
                fontSize = 11.sp,
                color = SecondaryText
            )
        }

        HorizontalDivider(color = CardBorder)

        Text(
            text = if (bookedDates.isEmpty()) {
                "No active reservations this month."
            } else {
                "Dates are loaded from actual campsite reservations."
            },
            fontSize = 11.sp,
            color = PrimaryColor
        )
    }
}

/**
 * Links to lottery and reservation information.
 */
@Composable
private fun CampsiteViewSection(
    onLotteryClick: (String) -> Unit,
    onEditLotteryClick: (String) -> Unit,
    onReservationsClick: () -> Unit,
    lotteries: List<Lottery>
) {
    CampsiteDetailCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Visibility,
                contentDescription = null,
                modifier = Modifier.size(19.dp),
                tint = PrimaryColor
            )

            Text(
                text = "View",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryColor
            )
        }

        // Lottery and waitlist details
        Text(
            text = "Lotteries (${lotteries.size})",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = PrimaryColor
        )

        if (lotteries.isEmpty()){
            Text(
                text = "No Lotteries available",
                fontSize = 12.sp,
                color = SecondaryText
            )
        } else {
            lotteries.forEach { lottery ->
                OwnerDetailLink(
                    icon = Icons.Outlined.Groups,
                    title = lottery.name,
                    subtitle = "View Lottery and Waitlist details",
                    onClick = {
                        onLotteryClick(lottery.id)
                    }
                )

                TextButton(
                    onClick = {
                        onEditLotteryClick(lottery.id)
                    }
                ) {
                    Text("Edit Lottery")
                }
            }
        }
        HorizontalDivider(color = CardBorder)

        // Reservations
        OwnerDetailLink(
            icon = Icons.Outlined.CalendarMonth,
            title = "Reservations",
            subtitle = "Review campsite reservations",
            onClick = onReservationsClick
        )
    }
}

/**
 * Clickable link displayed in the campsite detail card.
 */
@Composable
private fun OwnerDetailLink(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    count: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = PrimaryColor
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryColor
            )

            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = SecondaryText
            )
        }

        if (count != null) {
            Surface(
                shape = CircleShape,
                color = ChipBackground
            ) {
                Text(
                    text = count,
                    modifier = Modifier.padding(
                        horizontal = 10.dp,
                        vertical = 6.dp
                    ),
                    fontSize = 11.sp,
                    color = PrimaryColor
                )
            }
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = PrimaryColor
        )
    }
}