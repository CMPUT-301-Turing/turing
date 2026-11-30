/* AI Assistance Disclosure: OpenAI, ChatGPT (GPT-6), 2026-11-26.
 * Scope: Campsite cascade integration and required ownerId compatibility updates.
 */
package com.turing.campsite.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.turing.campsite.PrimaryColor
import com.turing.campsite.ui.components.FilterChip
import com.turing.campsite.data.model.Notification
import com.turing.campsite.data.model.NotificationType
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale
import com.turing.campsite.ui.theme.Fraunces

private val PageBackground = Color(0xFFF6F4ED)
private val CardBackground = Color(0xFFFCFBF7)
private val CardBorder = Color(0xFFDFE2D8)
private val SecondaryText = Color(0xFF7A8079)
private val IconBackground = Color(0xFFE8EFE3)

/**
 * Notification filters shown in the UI.
 */
private enum class NotificationLogFilter(val label: String) {
    ALL("All"),
    LOTTERY("Lottery"),
    RESERVATIONS("Reservations"),
    CANCELLATIONS("Cancellations"),
    ANNOUNCEMENTS("Announcements")
}

/**
 * Sample notification history matching the Figma design.
 */
private fun getIconForType(type: NotificationType): ImageVector {
    return when (type) {
        NotificationType.LOTTERY_WON -> Icons.Outlined.EmojiEvents
        NotificationType.LOTTERY_LOST -> Icons.Outlined.Close
        NotificationType.RESERVATION_CONFIRMED -> Icons.Outlined.EventAvailable
        NotificationType.RESERVATION_CANCELLED, NotificationType.CAMPSITE_REMOVED, NotificationType.USER_REMOVED -> Icons.Outlined.EventBusy
        NotificationType.OWNER_MESSAGE -> Icons.Outlined.NotificationsNone
    }
}

private fun formatDate(timestamp: Timestamp?): String {
    if (timestamp == null) return ""
    val date = timestamp.toDate()
    return SimpleDateFormat("MMM dd, yyyy · h:mm a", Locale.getDefault()).format(date)
}

/**
 * Admin notification history screen.
 *
 * Displays a read-only notification audit log.
 * Receives live records from the admin route.
 */
@Composable
fun AdminNotificationLogScreen(
    onBackClick: () -> Unit,
    notifications: List<Notification> = emptyList(),
    status: String? = null,
    recipientNames: Map<String, String> = emptyMap()
) {
    var selectedFilter by remember {
        mutableStateOf(NotificationLogFilter.ALL)
    }

    val visibleLogs = notifications.sortedByDescending { it.createdAt }.filter { notification ->
        when (selectedFilter) {
            NotificationLogFilter.ALL -> true

            NotificationLogFilter.LOTTERY ->
                notification.type == NotificationType.LOTTERY_WON || notification.type == NotificationType.LOTTERY_LOST

            NotificationLogFilter.RESERVATIONS ->
                notification.type == NotificationType.RESERVATION_CONFIRMED

            NotificationLogFilter.CANCELLATIONS ->
                notification.type == NotificationType.RESERVATION_CANCELLED

            NotificationLogFilter.ANNOUNCEMENTS ->
                notification.type == NotificationType.OWNER_MESSAGE
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
            .padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        // Header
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

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = "Notification Logs",
                fontSize = 24.sp,
                fontFamily = Fraunces,
                fontWeight = FontWeight.Bold,
                color = PrimaryColor
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Category filters
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NotificationLogFilter.entries.forEach { filter ->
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

        // Date and sort order
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${visibleLogs.size} notifications",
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

        // Notification timeline
        LazyColumn(
            modifier = Modifier.weight(1f)
        ) {
            if (status != null || visibleLogs.isEmpty()) {
                item { Text(status ?: "No notifications in this category.") }
            }
            items(
                items = visibleLogs,
                key = { it.id }
            ) { notification ->
                val recipient = recipientNames[notification.toUserId]
                    ?: notification.toUserId.ifBlank { "Unknown recipient" }
                NotificationLogEntry(notification, recipient)
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Sent notifications · Read-only audit log",
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = 11.sp,
                    color = SecondaryText,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

/**
 * Displays one notification entry on the timeline.
 */
@Composable
private fun NotificationLogEntry(
    notification: Notification,
    recipient: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Timeline icon and connecting line
        Box(
            modifier = Modifier
                .width(24.dp)
                .fillMaxHeight()
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(CardBorder)
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(24.dp)
                    .background(IconBackground, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = getIconForType(notification.type),
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = PrimaryColor
                )
            }
        }

        // Notification card
        Surface(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 7.dp),
            shape = RoundedCornerShape(9.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(
                modifier = Modifier.padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "To: $recipient",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryColor
                )

                Text(
                    text = listOf(notification.title, notification.body).filter { it.isNotBlank() }.joinToString("\n"),
                    fontSize = 12.sp,
                    color = PrimaryColor,
                    lineHeight = 16.sp
                )

                Text(
                    text = formatDate(notification.createdAt),
                    fontSize = 10.sp,
                    color = SecondaryText
                )
            }
        }
    }
}