
package com.turing.campsite.ui.screens.owner

import android.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.Timestamp

import com.turing.campsite.PrimaryColor
import com.turing.campsite.data.auth.LocalCurrentUid
import com.turing.campsite.data.model.Campsite
import com.turing.campsite.data.model.Lottery
import com.turing.campsite.data.model.LotteryEntry
import com.turing.campsite.ui.viewmodel.CampsiteViewModel
import com.turing.campsite.ui.viewmodel.LotteryViewModel
import com.turing.campsite.ui.theme.Fraunces

private val PageBackground = Color(0xFFF6F4ED)
private val CardBackground = Color(0xFFFCFBF7)
private val CardBorder = Color(0xFFDFE2D8)
private val ChipBackground = Color(0xFFE8EFE3)
private val SecondaryText = Color(0xFF7A8079)
private val PendingBackground = Color(0xFFF2E8D0)
private val PendingText = Color(0xFF836A3C)

/**
 * Read-only details for an owner's campsite lottery.
 *
 * Displays lottery configuration, automatic draw status,
 * and waitlist entrants.
 *
 * Loads the lottery and campsites, then delegates to the stateless overload.
 */
@Composable
fun OwnerLotteryDetailsScreen(
    campsiteViewModel: CampsiteViewModel,
    lotteryViewModel: LotteryViewModel,
    lotteryId: String,
    onBackClick: () -> Unit,
    onSendNotificationClick: () -> Unit,
    onEditLotteryClick: () -> Unit,
    entrantNames: Map<String, String> = emptyMap(),
    onMultiLotteryClick: () -> Unit = {},
    currentOwnerId: String? = null,
    isLoading: Boolean = false,
    errorMessage: String? = null
) {
    LaunchedEffect (lotteryId){
        lotteryViewModel.select(lotteryId,"")
    }
    val lottery = lotteryViewModel.selectedLottery?.takeIf { it.id == lotteryId }
    LaunchedEffect(lottery?.campsiteID) {
        lottery?.let{
            campsiteViewModel.loadByIds(it.campsiteID)
        }
    }

    OwnerLotteryDetailsScreen(
        lottery = lottery,
        campsites = campsiteViewModel.campsites,
        entries = lotteryViewModel.entries,
        entrantNames = entrantNames,
        onBackClick = onBackClick,
        onSendNotificationClick = onSendNotificationClick,
        onEditLotteryClick = onEditLotteryClick,
        onMultiLotteryClick = onMultiLotteryClick,
        currentOwnerId = LocalCurrentUid.current,
        isLoading = lotteryViewModel.isLoading,
        errorMessage = lotteryViewModel.errorMessage
    )
}

/** Displays supplied lottery data without starting repository requests. */
@Composable
fun OwnerLotteryDetailsScreen(
    lottery: Lottery?,
    campsites: List<Campsite>,
    entries: List<LotteryEntry>,
    onBackClick: () -> Unit,
    onSendNotificationClick: () -> Unit,
    onEditLotteryClick: () -> Unit,
    entrantNames: Map<String, String> = emptyMap(),
    onMultiLotteryClick: () -> Unit = {},
    currentOwnerId: String? = null,
    isLoading: Boolean = false,
    errorMessage: String? = null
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
                    contentDescription = "Back to campsite details",
                    modifier = Modifier.size(22.dp),
                    tint = PrimaryColor
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "Lottery Details",
                fontSize = 24.sp,
                fontFamily = Fraunces,
                fontWeight = FontWeight.Bold,
                color = PrimaryColor
            )
        }

        // Scrollable lottery details
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 20.dp,
                bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                lottery?.let{
                    LotteryOverviewSection(
                        lottery = it,
                        campsites = campsites)
                }
            }

            item {
                lottery?.let{
                    LotterySystemStatusSection(lottery = it) }
            }

            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        onClick = onSendNotificationClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryColor
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsNone,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = "Send Notification to Waitlist",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Text(
                        text = "Send an update to all waitlist entrants.",
                        fontSize = 11.sp,
                        color = SecondaryText
                    )
                }
            }



            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Waitlist Entrants",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryColor
                        )

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = ChipBackground
                        ) {
                            if (lottery!= null) {
                                if (lottery.capOn) {
                                    val currentCap = entries.size
                                    val maxCap = lottery.lotteryCap
                                    Text(
                                        text = "$currentCap/$maxCap",
                                        modifier = Modifier.padding(
                                            horizontal = 11.dp,
                                            vertical = 6.dp
                                        ),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = PrimaryColor
                                    )
                                } else {
                                    Text(
                                        text = "${entries.size} entrants",
                                        fontSize = 12.sp,
                                        color = PrimaryColor
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Maximum waitlist enabled · Newest first",
                        fontSize = 11.sp,
                        color = SecondaryText
                    )
                }
            }

            // Individual waitlist entrants
            items(
                items = entries,
                key = { it.id }
            ) { lotteryEntry ->
                WaitlistEntrantCard(lotteryEntry, entrantNames[lotteryEntry.entrantId])
            }
            item {
                if (isLoading) Text("Loading lottery…")
                errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
            if (!isLoading && !currentOwnerId.isNullOrBlank() && currentOwnerId == lottery?.ownerId && lottery.removingCampsiteIds.isEmpty()) {
                item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Button(
                            onClick = onEditLotteryClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryColor
                            )
                        ) {
                            Text(
                                text = "Edit Lottery",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
            else if (!isLoading && !currentOwnerId.isNullOrBlank() && currentOwnerId != lottery?.ownerId && lottery?.isOwnerParticipationOpen() == true) {
                item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Button(
                            onClick = onMultiLotteryClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryColor
                            )
                        ) {
                            Text(
                                text = "Add Campsites",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

        }
    }
}

/**
 * Displays participating campsites and lottery dates.
 */
@Composable
private fun LotteryOverviewSection(
    lottery: Lottery,
    campsites: List<Campsite>
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Title and status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Lottery Overview",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryColor
                )

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ChipBackground
                ) {
                    Text(
                        text = "• ${lottery.status}",
                        modifier = Modifier.padding(
                            horizontal = 11.dp,
                            vertical = 6.dp
                        ),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = PrimaryColor
                    )
                }
            }
            lottery.campsiteID.forEach{ campsiteId ->
                val campsite = campsites.find{
                    it.id == campsiteId
                }
                LotteryCampsiteRow(
                    name = campsite?.name ?: "loading campsite",
                    location = "Participating campsite"
                )

            }

            HorizontalDivider(color = CardBorder)

            // Registration period
            Text(
                text = "${lottery.winnerCount} winners",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryColor
            )

            // Number of winners
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = ChipBackground
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ConfirmationNumber,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp),
                            tint = PrimaryColor
                        )

                        Text(
                            text = "${lottery.winnerCount} winners",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryColor
                        )
                    }

                    Text(
                        text = "Across both campsites",
                        fontSize = 11.sp,
                        color = SecondaryText
                    )
                }
            }
        }
    }
}

/**
 * A campsite participating in the lottery.
 */
@Composable
private fun LotteryCampsiteRow(
    name: String,
    location: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .background(
                    ChipBackground,
                    RoundedCornerShape(9.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Terrain,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = PrimaryColor
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = name,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryColor
            )

            Text(
                text = location,
                fontSize = 11.sp,
                color = SecondaryText
            )
        }
    }
}

/**
 * Displays the current automatic lottery draw status.
 */
@Composable
private fun LotterySystemStatusSection(
    lottery: Lottery
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Section heading
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(21.dp),
                    tint = PrimaryColor
                )

                Text(
                    text = "System Status",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryColor
                )
            }

            Text(
                text = "Lottery Status: ${lottery.status}",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryColor
            )

            // Pending status badge
            if (lottery.status.lowercase() == "active"){
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = PendingBackground
                ) {
                    Text(
                        text = "• Awaiting registration close",
                        modifier = Modifier.padding(
                            horizontal = 10.dp,
                            vertical = 6.dp
                        ),
                        fontSize = 11.sp,
                        color = PendingText
                    )
                }
            }
            else{
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = PendingBackground
                ) {
                    Text(
                        text = "• Registration closed",
                        modifier = Modifier.padding(
                            horizontal = 10.dp,
                            vertical = 6.dp
                        ),
                        fontSize = 11.sp,
                        color = PendingText
                    )
                }
            }

            // Timeline dates
            lottery.registrationStart?.let{regStart ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Registration opens:",
                        fontSize = 12.sp,
                        color = SecondaryText
                    )

                    Text(
                        text = formatDate(regStart),
                        fontSize = 12.sp,
                        color = SecondaryText
                    )
                }
            }

            lottery.registrationEnd?.let{regEnd ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Registration closes:",
                        fontSize = 12.sp,
                        color = SecondaryText
                    )

                    Text(
                        text = formatDate(regEnd),
                        fontSize = 12.sp,
                        color = SecondaryText
                    )
                }
            }
            Text(
                text = "System will select ${lottery.winnerCount} winners after registration period ends",
                fontSize = 12.sp,
                color = SecondaryText
            )
        }
    }
}

/**
 * Displays a participant currently on the lottery waitlist.
 */
@Composable
internal fun WaitlistEntrantCard(
    entrant: LotteryEntry,
    displayName: String?
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = displayName?.takeIf { it.isNotBlank() } ?: entrant.entrantId,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryColor
                )

                Text(
                    text = "Joined ${formatDate(entrant.joinedAt)}",
                    fontSize = 11.sp,
                    color = SecondaryText
                )
            }
        }
    }
}

private fun formatDate(timestamp: Timestamp): String{
    return java.text.SimpleDateFormat(
        "dd MMM yyyy",
        java.util.Locale.getDefault()
    ).format(timestamp.toDate())
}
