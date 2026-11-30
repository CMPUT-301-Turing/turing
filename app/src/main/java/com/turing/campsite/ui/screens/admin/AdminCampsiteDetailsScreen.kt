/* AI Assistance Disclosure: OpenAI, ChatGPT (GPT-6), 2026-11-28.
 * Scope: Admin details and confirmed removal of entire reviews and ratings (#109, #110).
 */
package com.turing.campsite.ui.screens.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.turing.campsite.PrimaryColor
import com.turing.campsite.data.model.Review
import com.turing.campsite.data.model.Campsite
import com.turing.campsite.ui.components.CampsiteCover
import com.turing.campsite.ui.components.CampsiteInformationCard
import com.turing.campsite.ui.components.CampsiteLocationCard
import com.turing.campsite.ui.components.CampsitePoliciesCard
import com.turing.campsite.ui.components.CampsiteReviewsSection

@Composable
fun AdminCampsiteDetailsScreen(
    campsite: Campsite?,
    reviews: List<Review>,
    isLoading: Boolean,
    errorMessage: String?,
    onBackClick: () -> Unit,
    onRetry: () -> Unit,
    onRemoveReview: (String) -> Unit
) {
    var pendingReviewId by rememberSaveable(campsite?.id) { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(Color(0xFFF6F4ED))) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back to campsites", tint = PrimaryColor)
            }
            Text("Campsite Details", style = MaterialTheme.typography.titleLarge, color = PrimaryColor)
        }
        if (isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (errorMessage != null) {
            Text(errorMessage, Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onRetry, enabled = !isLoading) { Text("Reload details") }
        }
        if (campsite == null) {
            if (!isLoading && errorMessage == null) {
                Text("Campsite details not found.", Modifier.padding(20.dp))
            }
        } else {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                CampsiteCover(campsite.name, campsite.location, campsite.imageUrl)
                Column(
                    Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CampsiteInformationCard(
                        maxOccupancy = campsite.maxOccupancy,
                        description = campsite.description,
                        tags = campsite.tags,
                        statusLabel = campsite.statusLabel
                    )
                    CampsiteLocationCard(campsite.location, campsite.mapLocation )
                    CampsiteReviewsSection(
                        rating = "%.2f".format(campsite.ratingAverage),
                        reviewCount = campsite.ratingCount,
                        reviews = reviews,
                        onRemoveReview = { pendingReviewId = it.id },
                        isRemoving = isLoading
                    )
                    CampsitePoliciesCard(
                        rulesText = campsite.rulesText,
                        cancellationPolicy = campsite.cancellationPolicy,
                        confirmationRequired = campsite.confirmationRequired
                    )
                }
            }
        }
    }
    pendingReviewId?.let { reviewId ->
        AlertDialog(
            onDismissRequest = { pendingReviewId = null },
            title = { Text("Remove review and rating?") },
            text = { Text("The entire review, including its rating and comment, will be permanently removed. The campsite's rating will be updated.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingReviewId = null
                    onRemoveReview(reviewId)
                }, enabled = !isLoading) { Text("Remove review") }
            },
            dismissButton = { TextButton(onClick = { pendingReviewId = null }) { Text("Cancel") } }
        )
    }

}
