package com.turing.campsite.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.turing.campsite.PrimaryColor
import com.turing.campsite.ui.components.FilterChip
import com.turing.campsite.data.model.Reservation
import com.turing.campsite.data.model.ReservationStatus
import com.turing.campsite.ui.viewmodel.MessageLog
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale
import com.turing.campsite.ui.theme.Fraunces

private val PageBackground = Color(0xFFF6F4ED)
private val CardBackground = Color(0xFFFCFBF7)
private val CardBorder = Color(0xFFDFE2D8)
private val SecondaryText = Color(0xFF7A8079)
private val ChipBackground = Color(0xFFE8EFE3)

/**
 * Available message log filters.
 */
private enum class MessageLogFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active Reservations"),
    INACTIVE("Inactive Reservations")
}

private fun formatTime(timestamp: Timestamp?): String {
    if (timestamp == null) return ""
    return SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(timestamp.toDate())
}

/**
 * The campsite name and stay dates of a reservation, for example
 * "Banff Campsite · 25 Oct – 27 Oct".
 */
internal fun reservationLabel(campsiteName: String, reservation: Reservation): String {
    val format = SimpleDateFormat("d MMM", Locale.getDefault())
    val dates = listOfNotNull(reservation.startDate, reservation.endDate)
        .joinToString(" – ") { format.format(it.toDate()) }
    return listOf(campsiteName.ifBlank { "Unknown campsite" }, dates)
        .filter { it.isNotBlank() }
        .joinToString(" · ")
}

/**
 * Administrator's read-only message log.
 *
 * Displays one card per reservation chat, newest first (US 03.12.01).
 * Active Reservations shows chats about reservations that still stand.
 * Selecting a conversation passes its reservation id to the callback.
 *
 * @param logs the reservation chats to show
 */
@Composable
fun AdminMessageLogScreen(
    onBackClick: () -> Unit,
    onConversationClick: (String) -> Unit,
    logs: List<MessageLog> = emptyList()
) {
    var selectedFilter by remember {
        mutableStateOf(MessageLogFilter.ALL)
    }

    val visibleLogs = logs.filter { log ->
        val active = log.reservation.status == ReservationStatus.ACTIVE
        when (selectedFilter) {
            MessageLogFilter.ALL -> true
            MessageLogFilter.ACTIVE -> active
            MessageLogFilter.INACTIVE -> !active
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
            .padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        // Header and back navigation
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
                    contentDescription = "Back to admin home",
                    modifier = Modifier.size(22.dp),
                    tint = PrimaryColor
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "Message Logs",
                fontSize = 24.sp,
                fontFamily = Fraunces,
                fontWeight = FontWeight.Bold,
                color = PrimaryColor
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Reservation filters
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MessageLogFilter.entries.forEach { filter ->
                FilterChip(
                    label = filter.label,
                    selected = selectedFilter == filter,
                    onClick = {
                        selectedFilter = filter
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Search bar (visual placeholder)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(10.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = PrimaryColor
                )

                Text(
                    text = "Search sender or receiver",
                    fontSize = 12.sp,
                    color = SecondaryText
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Date and sorting information
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (visibleLogs.size == 1) "1 conversation" else "${visibleLogs.size} conversations",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = PrimaryColor
            )

            Text(
                text = "Newest first",
                fontSize = 11.sp,
                color = SecondaryText
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Start at the newest chat, also when a new one arrives on top
        val listState = rememberLazyListState()
        LaunchedEffect(visibleLogs.firstOrNull()?.reservation?.id) {
            listState.scrollToItem(0)
        }

        // Conversation list
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = visibleLogs,
                key = { it.reservation.id }
            ) { log ->
                MessageLogCard(
                    log = log,
                    onClick = {
                        onConversationClick(log.reservation.id)
                    }
                )
            }

            if (visibleLogs.isEmpty()) {
                item {
                    Text(
                        text = "No messages yet",
                        fontSize = 12.sp,
                        color = SecondaryText
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "All conversations · Read-only audit log",
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = 11.sp,
                    color = SecondaryText,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

/**
 * Displays a clickable conversation summary in the message log.
 *
 * Clicking the card opens the full conversation history.
 */
@Composable
private fun MessageLogCard(
    log: MessageLog,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.ChatBubbleOutline,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = PrimaryColor
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Owner and conversation timestamp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Owner: ${log.ownerName.ifBlank { "Unknown" }} →",
                        modifier = Modifier.weight(1f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = formatTime(log.lastMessage.createdAt),
                        fontSize = 10.sp,
                        color = SecondaryText
                    )
                }

                Text(
                    text = "Entrant: ${log.entrantName.ifBlank { "Unknown" }}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = PrimaryColor
                )

                // Associated campsite and reservation dates
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = ChipBackground
                ) {
                    Text(
                        text = reservationLabel(log.campsiteName, log.reservation),
                        modifier = Modifier.padding(
                            horizontal = 6.dp,
                            vertical = 3.dp
                        ),
                        fontSize = 10.sp,
                        color = PrimaryColor
                    )
                }

                // Most recent message
                Text(
                    text = log.lastMessage.body,
                    fontSize = 11.sp,
                    color = SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}