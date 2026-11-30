package com.turing.campsite.ui.screens.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.turing.campsite.PrimaryColor
import com.turing.campsite.ui.components.ConversationBubbleStyle
import com.turing.campsite.ui.components.ConversationMessageBubble

import com.turing.campsite.data.model.Message

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale
import com.turing.campsite.ui.theme.Fraunces

private val PageBackground = Color(0xFFF6F4ED)
private val ChipBackground = Color(0xFFE8EFE3)
private val CardBorder = Color(0xFFDFE2D8)
private val SecondaryText = Color(0xFF7A8079)

private fun formatTime(timestamp: Timestamp?): String {
    if (timestamp == null) return ""
    val date = timestamp.toDate()
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(date)
}

private fun formatDay(timestamp: Timestamp?): String {
    if (timestamp == null) return ""
    return SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(timestamp.toDate())
}

/**
 * Chat between an entrant and a campsite owner about one reservation.
 *
 * Used by both roles: messages from currentUserId are on the right.
 *
 * @param otherUserName the name shown at the top
 * @param campsiteName the reserved campsite, shown under the name
 * @param reservationDates the dates of the stay, shown under the name
 * @param messages the chat, oldest first
 * @param onSend called with the typed text when Send is pressed
 */
@Composable
fun OwnerMessageScreen(
    onBackClick: () -> Unit,
    currentUserId: String = "",
    otherUserName: String = "",
    campsiteName: String = "",
    reservationDates: String = "",
    messages: List<Message> = emptyList(),
    onSend: (String) -> Unit = {}
) {
    var messageInput by rememberSaveable {
        mutableStateOf("")
    }

    val listState = rememberLazyListState()

    // Scroll to the most recent message.
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun sendMessage() {
        val text = messageInput.trim()

        if (text.isNotEmpty()) {
            onSend(text)
            messageInput = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
            .imePadding()
    ) {
        // Conversation header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 12.dp,
                    vertical = 18.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to reservations",
                    modifier = Modifier.size(22.dp),
                    tint = PrimaryColor
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = otherUserName,
                fontSize = 23.sp,
                fontFamily = Fraunces,
                fontWeight = FontWeight.Bold,
                color = PrimaryColor
            )
        }

        // Reservation information
        val regarding = listOf(campsiteName, reservationDates)
            .filter { it.isNotBlank() }
            .joinToString(" • ")

        if (regarding.isNotEmpty()) Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            shape = RoundedCornerShape(9.dp),
            color = ChipBackground
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = 12.dp,
                    vertical = 12.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = PrimaryColor
                )

                Text(
                    text = "Regarding: $regarding",
                    fontSize = 12.sp,
                    color = PrimaryColor
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Date separator, the day the chat started
        val firstDay = formatDay(messages.firstOrNull()?.createdAt)

        if (firstDay.isNotEmpty()) Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = CardBorder
            )

            Text(
                text = firstDay,
                fontSize = 11.sp,
                color = SecondaryText
            )

            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = CardBorder
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Conversation history
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            state = listState,
            contentPadding = PaddingValues(
                horizontal = 18.dp,
                vertical = 8.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            items(
                items = messages,
                key = { it.id }
            ) { message ->
                val isFromOwner = message.fromUserId == currentUserId

                ConversationMessageBubble(
                    message = message.body,
                    timestamp = formatTime(message.createdAt),
                    senderLabel = "",
                    alignRight = isFromOwner,
                    style = ConversationBubbleStyle.CHAT
                )
            }
        }

        // Bottom message composer
        OwnerMessageComposer(
            message = messageInput,
            onMessageChange = {
                messageInput = it
            },
            onSendClick = {
                sendMessage()
            }
        )
    }
}

@Composable
private fun OwnerMessageComposer(
    message: String,
    onMessageChange: (String) -> Unit,
    onSendClick: () -> Unit
) {
    Column {
        HorizontalDivider(color = CardBorder)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 18.dp,
                    vertical = 12.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Message input field
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                shape = RoundedCornerShape(24.dp),
                color = PageBackground,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 15.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = message,
                        onValueChange = onMessageChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 13.sp,
                            color = PrimaryColor
                        ),
                        cursorBrush = SolidColor(PrimaryColor),
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                onSendClick()
                            }
                        ),
                        decorationBox = { innerTextField ->
                            Box {
                                if (message.isEmpty()) {
                                    Text(
                                        text = "Type a message...",
                                        fontSize = 13.sp,
                                        color = SecondaryText
                                    )
                                }

                                innerTextField()
                            }
                        }
                    )
                }
            }

            // Send button
            IconButton(
                onClick = onSendClick,
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        PrimaryColor,
                        CircleShape
                    )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send message",
                    modifier = Modifier.size(22.dp),
                    tint = Color.White
                )
            }
        }
    }
}