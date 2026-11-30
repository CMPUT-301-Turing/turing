/* AI Assistance Disclosure: OpenAI, ChatGPT (GPT-6), 2026-11-30.
 * Scope: Preserve lottery operation feedback while integrating winner booking and waitlist actions.
 */

/*
 * AI Assistance Disclosure
 *
 * Company: DeepSeek
 * Tool: Deepseek
 * Date: 2026-11-28
 * Subject: functionality of slider.
 *
 * Scope: AI assist in exploring functionality of slider
 *
 *
 */
package com.turing.campsite.ui.screens.entrant

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.turing.campsite.data.auth.LocalCurrentUid
import com.turing.campsite.ui.components.CampsiteDetailsContent
import com.turing.campsite.PrimaryColor
import com.turing.campsite.data.model.Campsite
import com.turing.campsite.data.model.Lottery
import com.turing.campsite.data.model.Review
import com.turing.campsite.ui.viewmodel.CampsiteViewModel
import com.turing.campsite.ui.viewmodel.LotteryViewModel
import kotlinx.coroutines.launch

import com.turing.campsite.data.model.EntryResult
import com.turing.campsite.ui.theme.Fraunces


private val PageBackground = Color(0xFFF6F4ED)
private val CardBackground = Color(0xFFFCFBF7)
private val CardBorder = Color(0xFFDFE2D8)
private val ChipBackground = Color(0xFFE8EFE3)
private val SecondaryText = Color(0xFF7A8079)
private val StarColor = Color(0xFFC19A49)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntrantCampsiteDetailsScreen(
    campsiteViewModel: CampsiteViewModel,
    lotteryViewModel: LotteryViewModel,
    campsiteId: String,
    onBackClick: () -> Unit,
    onEnterLotteryClick: (String) -> Unit = {}
) {
    val campsite = campsiteViewModel.selectedCampsite
    val currentEntrantId = LocalCurrentUid.current
    val currentLot = lotteryViewModel.selectedLottery
    val currentEntry = lotteryViewModel.entries.firstOrNull {
        it.entrantId == currentEntrantId
    }
    var showLeaveCommentBox by remember { mutableStateOf(false) }
    var campsite_comment by remember { mutableStateOf("") }
    var campsite_rating by remember { mutableStateOf(0) } // 0 until a star is tapped
    val sheetState = rememberModalBottomSheetState()//
    val scope = rememberCoroutineScope()//

    LaunchedEffect(campsiteId, currentEntrantId) {
        campsiteViewModel.select(campsiteId)
        lotteryViewModel.selectWithCampID(campsiteId, currentEntrantId)
    }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
    ) {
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
                    contentDescription = "Back to campsites",
                    modifier = Modifier.size(22.dp),
                    tint = PrimaryColor
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "Campsites",
                fontSize = 20.sp,
                fontFamily = Fraunces,
                fontWeight = FontWeight.Bold,
                color = PrimaryColor
            )
        }

        if (campsite == null) {
            Text(
                text = "Campsite details not found.",
                modifier = Modifier.padding(20.dp),
                color = SecondaryText
            )
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    CampsiteDetailsContent(
                        campsite = campsite,
                        onLeaveReviewClick = { showLeaveCommentBox = true },
                        reviews = campsiteViewModel.reviews
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            EntrantLotterySection(
                onEnterLotteryClick = {
                    val actualLotteryId = currentLot?.id

                    if (actualLotteryId != null) {
                        if (currentEntry?.result == EntryResult.WON) {
                            onEnterLotteryClick(actualLotteryId)
                        } else if (currentEntry == null && currentEntrantId.isNotBlank()) {
                            lotteryViewModel.join(
                                lotteryId = actualLotteryId,
                                entrantId = currentEntrantId
                            )
                        }
                    }
                },
                selected = campsite,
                selectedlot = currentLot,
                entryResult = currentEntry?.result,
                isLoading = lotteryViewModel.isLoading,
                errorMessage = lotteryViewModel.errorMessage,
                onLeaveClick = { currentLot?.let { lotteryViewModel.leave(it.id, currentEntrantId) } }
            )
        }
    }
    if (showLeaveCommentBox){
        ModalBottomSheet(
            onDismissRequest = { showLeaveCommentBox=false },
            sheetState = sheetState,
            containerColor = PageBackground,
            contentColor = SecondaryText
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Leave a review",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(bottom = 16.dp),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryColor
                    )
                }
                // Tap a star to pick a rating from 1 to 5
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Rating: ")
                    (1..5).forEach { star ->
                        IconButton(onClick = { campsite_rating = star }) {
                            Icon(
                                imageVector = if (star <= campsite_rating) {
                                    Icons.Filled.Star
                                } else {
                                    Icons.Outlined.StarBorder
                                },
                                contentDescription = "$star star" + if (star == 1) "" else "s",
                                tint = StarColor
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Comment: ")
                    OutlinedTextField(
                        value = campsite_comment,
                        onValueChange = { campsite_comment = it },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        placeholder = {
                            Text(
                                text = "Enter comment",
                                fontSize = 12.sp,
                                color = SecondaryText
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),

                        colors = OutlinedTextFieldDefaults.colors(

                            focusedContainerColor = CardBackground,
                            unfocusedContainerColor = CardBackground,

                            focusedBorderColor = PrimaryColor,
                            unfocusedBorderColor = CardBorder
                        )
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))

                // Apply Button
                Button(
                    onClick = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            if (!sheetState.isVisible) {
                                showLeaveCommentBox = false
                            }
                        }

                        // connected
                        campsiteViewModel.addReview(
                            campsiteId = campsiteId,
                            review = Review(
                                entrantId = currentEntrantId,
                                rating = campsite_rating,
                                comment = campsite_comment
                            )
                        )

                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = campsite_rating > 0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryColor,
                        contentColor = Color.White
                    )
                ) {
                    Text("Leave Comment")
                }

            }//end of column
        }
    }
}//end of screen function

@Composable
private fun EntrantLotterySection(
    onEnterLotteryClick: () -> Unit,
    selected: Campsite?,
    selectedlot: Lottery?,
    entryResult: EntryResult?,
    isLoading: Boolean,
    errorMessage: String?,
    onLeaveClick: () -> Unit
) {
    val lotteryIsOpen = selectedlot?.isRegistrationOpen() == true
    val hasWon = entryResult == EntryResult.WON
    val canJoin = selected != null &&
            lotteryIsOpen &&
            selectedlot != null &&
            entryResult == null

    val buttonText = when (entryResult) {
        EntryResult.WON -> "Book reservation"
        EntryResult.PENDING -> "Waiting for results"
        EntryResult.LOST -> "Not selected"
        EntryResult.DECLINED -> "Entry declined"
        null -> if (lotteryIsOpen) "Enter lottery" else "Lottery closed"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(PageBackground)
    ) {
        HorizontalDivider(color = CardBorder)

        Column(
            modifier = Modifier.padding(
                horizontal = 20.dp,
                vertical = 14.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (lotteryIsOpen) {
                    Text(
                        text = "•  Lottery open",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryColor
                    )

                    val registrationEnd = selectedlot?.registrationEnd

                    if (registrationEnd == null) {
                        Text(
                            text = "No current Deadline set",
                            fontSize = 11.sp,
                            color = SecondaryText
                        )
                    } else {
                        val formattedDate = remember(registrationEnd) {
                            val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                            formatter.format(registrationEnd.toDate())
                        }

                        Text(
                            text = "Closes $formattedDate",
                            fontSize = 11.sp,
                            color = SecondaryText
                        )
                    }
                } else {
                    Text(
                        text = "No lottery currently open.",
                        fontSize = 11.sp,
                        color = SecondaryText
                    )
                }
            }

            Text(
                text = when (entryResult) {
                    EntryResult.WON -> "Congratulations! You can now book your campsite."
                    EntryResult.PENDING -> "Your entry has been submitted. Wait for the lottery results."
                    EntryResult.LOST -> "Your lottery entry was not selected."
                    EntryResult.DECLINED -> "You declined this lottery reservation."
                    null -> "Enter for a chance to book your woodland stay."
                },
                fontSize = 12.sp,
                color = SecondaryText
            )

            errorMessage?.let { message ->
                Text(text = message, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = onEnterLotteryClick,
                enabled = !isLoading && (canJoin || hasWon),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(9.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryColor
                )
            ) {
                Text(
                    text = if (isLoading) "Please wait..." else buttonText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.width(8.dp))

                Icon(
                    imageVector = Icons.Outlined.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
            }

            // Entrants can leave the waitlist until registration closes (US 01.02.02)
            if (entryResult == EntryResult.PENDING && lotteryIsOpen) {
                OutlinedButton(
                    onClick = onLeaveClick,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(9.dp)
                ) {
                    Text("Leave waitlist", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = PrimaryColor)
                }
            }

            Text(
                text = "No lottery open next time? Join the waitlist to hear when entries reopen.",
                modifier = Modifier.fillMaxWidth(),
                fontSize = 11.sp,
                lineHeight = 15.sp,
                textAlign = TextAlign.Center,
                color = SecondaryText
            )
        }
    }
}
