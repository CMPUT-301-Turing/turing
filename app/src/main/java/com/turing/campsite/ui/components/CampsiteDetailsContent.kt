/* AI Assistance Disclosure: OpenAI, ChatGPT (GPT-6), 2026-11-28.
 * Scope: Shared entrant/owner/admin presentation, preserving existing layouts and controls.
 */
package com.turing.campsite.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.turing.campsite.PrimaryColor
import com.turing.campsite.data.model.Review
import java.text.SimpleDateFormat
import java.util.Locale
import com.turing.campsite.data.model.Campsite
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

private val PageBackground = Color(0xFFF6F4ED)
private val CardBackground = Color(0xFFFCFBF7)
private val CardBorder = Color(0xFFDFE2D8)
private val ChipBackground = Color(0xFFE8EFE3)
private val SecondaryText = Color(0xFF7A8079)
private val StarColor = Color(0xFFC19A49)

/** Emits the existing details into the caller's Column without adding a layout wrapper. */
@Composable
fun ColumnScope.CampsiteDetailsContent(
    campsite: Campsite,
    onLeaveReviewClick: (() -> Unit)? = null,
    reviews: List<Review>? = null
) {
    Spacer(modifier = Modifier.height(2.dp))

    CampsitePhotoGallery(imageColor = Color(0xFF82967A))

    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = campsite.name,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            color = PrimaryColor
        )

        Text(
            text = campsite.location,
            fontSize = 13.sp,
            color = SecondaryText
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Groups,
            contentDescription = null,
            modifier = Modifier.size(19.dp),
            tint = PrimaryColor
        )

        Text(
            text = "Capacity: ${campsite.capacity} people",
            modifier = Modifier.weight(1f),
            fontSize = 11.sp,
            color = PrimaryColor
        )

        Column(
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = "Max ${campsite.maxOccupancy} people",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryColor
            )
        }
    }

    Text(
        text = "Status: ${campsite.statusLabel}",
        fontSize = 12.sp,
        color = PrimaryColor
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(
            text = "About Campsite",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = PrimaryColor
        )

        Text(
            text = campsite.description,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = SecondaryText
        )
    }

    CampsiteLocationCard(campsite.location, campsite.mapLocation)

    CampsiteReviewsSection(
        rating = "%.2f".format(campsite.ratingAverage),
        reviewCount = campsite.ratingCount,
        onLeaveReviewClick = onLeaveReviewClick,
        reviews = reviews
    )
}

@Composable
private fun CampsitePhotoGallery(
    imageColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CampsitePhotoPlaceholder(
            imageColor = imageColor,
            modifier = Modifier
                .weight(1.8f)
                .fillMaxHeight()
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CampsitePhotoPlaceholder(
                imageColor = Color(0xFF718C65),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            CampsitePhotoPlaceholder(
                imageColor = Color(0xFF647E68),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

@Composable
private fun CampsitePhotoPlaceholder(
    imageColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.background(
            brush = Brush.verticalGradient(
                listOf(
                    imageColor.copy(alpha = 0.75f),
                    imageColor
                )
            ),
            shape = RoundedCornerShape(8.dp)
        ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Terrain,
            contentDescription = null,
            modifier = Modifier.size(36.dp),
            tint = Color.White.copy(alpha = 0.8f)
        )
    }
}

//@Composable
//fun CampsiteLocationCard(
//    location: String
//) {
//    Surface(
//        modifier = Modifier.fillMaxWidth(),
//        shape = RoundedCornerShape(10.dp),
//        color = ChipBackground
//    ) {
//        Row(
//            modifier = Modifier.padding(14.dp),
//            verticalAlignment = Alignment.CenterVertically,
//            horizontalArrangement = Arrangement.spacedBy(12.dp)
//        ) {
//            Icon(
//                imageVector = Icons.Outlined.Place,
//                contentDescription = null,
//                modifier = Modifier.size(24.dp),
//                tint = PrimaryColor
//            )
//
//            Column(
//                modifier = Modifier.weight(1f),
//                verticalArrangement = Arrangement.spacedBy(4.dp)
//            ) {
//                Text(
//                    text = location,
//                    fontSize = 13.sp,
//                    fontWeight = FontWeight.SemiBold,
//                    color = PrimaryColor
//                )
//
//                Text(
//                    text = "View location & directions",
//                    fontSize = 11.sp,
//                    color = SecondaryText
//                )
//            }
//
//            Icon(
//                imageVector = Icons.Outlined.ArrowOutward,
//                contentDescription = null,
//                modifier = Modifier.size(20.dp),
//                tint = PrimaryColor
//            )
//        }
//    }
//}


@Composable
fun CampsiteLocationCard(
    location: String, // e.g., "Dartmoor, Devon"
    mapLocation: String // e.g., "51.5074, -0.1278" (Pass this from your Campsite data)
) {
    var showMapDialog by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showMapDialog = true }, // Open dialog on click
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFFE8EFE3) // ChipBackground
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Place,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = Color(0xFF386641) // PrimaryColor
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = location,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF386641)
                )

                Text(
                    text = "View location & directions",
                    fontSize = 11.sp,
                    color = Color(0xFF7A8079)
                )
            }

            Icon(
                imageVector = Icons.Outlined.ArrowOutward,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = Color(0xFF386641)
            )
        }
    }

    // 👇 Show the Map Dialog
    if (showMapDialog) {
        InAppMapDialog(
            locationName = location,
            coordinateString = mapLocation,
            onDismiss = { showMapDialog = false }
        )
    }
}
@Composable
fun InAppMapDialog(
    locationName: String,
    coordinateString: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    // Try to parse the "lat, lng" string. Default to London if it's empty or invalid.
    val latLng = remember(coordinateString) {
        try {
            val parts = coordinateString.split(",")
            if (parts.size == 2) {
                LatLng(parts[0].trim().toDouble(), parts[1].trim().toDouble())
            } else {
                LatLng(51.5074, -0.1278) // Default fallback
            }
        } catch (e: Exception) {
            LatLng(51.5074, -0.1278)
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(latLng, 14f)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(450.dp),
            shape = RoundedCornerShape(12.dp),
            color = Color.White
        ) {
            Column {
                // Header
                Text(
                    text = locationName,
                    modifier = Modifier.padding(16.dp),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color(0xFF386641)
                )

                // In-App Google Map
                GoogleMap(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    cameraPositionState = cameraPositionState
                ) {
                    Marker(
                        state = MarkerState(position = latLng),
                        title = locationName
                    )
                }

                // Close Button
                Text(
                    text = "Close Map",
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onDismiss() }
                        .padding(16.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = Color(0xFF7A8079),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
@Composable
fun CampsiteReviewsSection(
    rating: String,
    reviewCount: Int,
    onLeaveReviewClick: (() -> Unit)? = null,
    reviews: List<Review>? = null,
    onRemoveReview: ((Review) -> Unit)? = null,
    isRemoving: Boolean = false
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Reviews ($reviewCount)",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryColor
            )

            Text(
                text = "★ $rating",
                fontSize = 13.sp,
                color = PrimaryColor
            )

        }

        if (reviews != null) {
            CampsiteReviewList(reviews, onRemoveReview, isRemoving)
        } else if (onLeaveReviewClick != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(9.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ellie M. · Sep 2026",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryColor
                        )

                        Text(
                            text = "★★★★★",
                            fontSize = 12.sp,
                            color = StarColor
                        )
                    }

                    Text(
                        text = "\"Beautifully quiet, with lovely walks straight from our pitch. We'll be back!\"",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = SecondaryText
                    )
                }
            }

        }
        if (onLeaveReviewClick != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clickable { onLeaveReviewClick() }, // CONNECTED TO FIREBASE
                shape = RoundedCornerShape(9.dp),
                color = PageBackground,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(
                        8.dp,
                        Alignment.CenterHorizontally
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                        tint = PrimaryColor
                    )

                    Text(
                        text = "Leave a review & rating",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = PrimaryColor
                    )
                }
            }
        }
    }
}


@Composable
fun CampsiteCover(
    name: String,
    location: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF829A7A),
                        Color(0xFF59765A),
                        Color(0xFF243B30)
                    )
                )
            )
    ) {
        Icon(
            imageVector = Icons.Outlined.Terrain,
            contentDescription = null,
            modifier = Modifier
                .size(72.dp)
                .align(Alignment.Center),
            tint = Color.White.copy(alpha = 0.45f)
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = name,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Place,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = Color.White
                )

                Text(
                    text = location,
                    fontSize = 12.sp,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
fun CampsiteDetailCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
fun CampsiteInformationCard(
    maxOccupancy: Int,
    description: String,
    tags: List<String>,
    statusLabel: String = "Active"
) {
    CampsiteDetailCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Campsite Details",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryColor
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ChipBackground
            ) {
                Text(
                    text = statusLabel,
                    modifier = Modifier.padding(
                        horizontal = 10.dp,
                        vertical = 5.dp
                    ),
                    fontSize = 11.sp,
                    color = PrimaryColor
                )
            }
        }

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
                    imageVector = Icons.Outlined.Groups,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = PrimaryColor
                )
            }

            Column {
                Text(
                    text = "Maximum Occupancy",
                    fontSize = 11.sp,
                    color = SecondaryText
                )

                Text(
                    text = "$maxOccupancy people",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryColor
                )
            }
        }

        HorizontalDivider(color = CardBorder)

        Text(
            text = "Amenities / Description",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = PrimaryColor
        )

        Text(
            text = description,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = PrimaryColor
        )

        Text(
            text = "Tags",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = PrimaryColor
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tags.forEach { tag ->
                CampsiteTag(tag)
            }
        }
    }
}

/**
 * Small label for campsite tags.
 */
@Composable
private fun CampsiteTag(label: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ChipBackground
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 5.dp
            ),
            fontSize = 10.sp,
            color = PrimaryColor
        )
    }
}

/**
 * Displays the campsite's rules and policies.
 */
@Composable
fun CampsitePoliciesCard(
    rulesText: String,
    cancellationPolicy: String = "Cancellations made more than 7 days before arrival receive a full refund. Cancellations made within 7 days receive a 50% refund. No refunds are issued for same-day cancellations.",
    confirmationRequired: Boolean = true
) {
    CampsiteDetailCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = null,
                modifier = Modifier.size(19.dp),
                tint = PrimaryColor
            )

            Text(
                text = "Rules & Policies",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryColor
            )
        }

        Text(
            text = "Campsite Rules",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = PrimaryColor
        )

        Text(
            text = rulesText,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = PrimaryColor
        )

        HorizontalDivider(color = CardBorder)

        Text(
            text = "Cancellation Policy",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = PrimaryColor
        )

        Text(
            text = cancellationPolicy,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = PrimaryColor
        )

        HorizontalDivider(color = CardBorder)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Require entrant confirmation",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryColor
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PrimaryColor
            ) {
                Text(
                    text = if (confirmationRequired) "ON" else "OFF",
                    modifier = Modifier.padding(
                        horizontal = 10.dp,
                        vertical = 5.dp
                    ),
                    fontSize = 10.sp,
                    color = Color.White
                )
            }
        }

        Text(
            text = if (confirmationRequired) "Entrants must confirm they have read these rules before reserving."
                else "Entrant confirmation is not required.",
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = SecondaryText
        )
    }
}


@Composable
private fun CampsiteReviewList(
    reviews: List<Review>,
    onRemoveReview: ((Review) -> Unit)?,
    isRemoving: Boolean
) {
    var visibleCount by remember(reviews) { mutableIntStateOf(5) }
    if (reviews.isEmpty()) Text("No reviews yet.", color = SecondaryText)
    for (review in reviews.take(visibleCount)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(9.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(review.createdAt.toDate()),
                        fontSize = 11.sp, color = PrimaryColor
                    )
                    Text("★ ${review.rating}", fontSize = 12.sp, color = StarColor)
                }
                Text(review.comment.ifBlank { "No written review." }, fontSize = 12.sp, color = SecondaryText)
                if (onRemoveReview != null) {
                    TextButton(
                        onClick = { onRemoveReview(review) }, enabled = !isRemoving
                    ) { Text("Remove review", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
    if (visibleCount < reviews.size) {
        TextButton(onClick = { visibleCount = (visibleCount + 5).coerceAtMost(reviews.size) }) {
            Text("Show more")
        }
    }

}
