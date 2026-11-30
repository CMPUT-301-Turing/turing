package com.turing.campsite.ui.screens.entrant

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import com.turing.campsite.PrimaryColor
import com.turing.campsite.data.auth.LocalCurrentUid
import com.turing.campsite.data.model.Reservation
import com.turing.campsite.data.model.ReservationStatus
import com.turing.campsite.ui.theme.Fraunces
import com.turing.campsite.ui.viewmodel.ReservationMapFilter
import com.turing.campsite.ui.viewmodel.ReservationMapPins
import com.turing.campsite.ui.viewmodel.ReservationMapViewModel
import com.turing.campsite.ui.viewmodel.ReservationPin
import java.text.SimpleDateFormat
import java.util.Locale

private val MapCardBackground = Color(0xFFFCFBF7)
private val MapCardBorder = Color(0xFFDFE2D8)
private val MapChipBackground = Color(0xFFE8EFE3)
private val MapSecondaryText = Color(0xFF7A8079)
private val PastColor = Color(0xFF9A8F7A)

/** Where the map opens before the pins load: Alberta. */
private val DefaultCenter = LatLng(53.5461, -113.4938)

/**
 * Full-screen map of the entrant's past and active reservations.
 *
 * Shows one pin per campsite: green for active stays, faded for past ones.
 * Tapping a pin shows the stays there and a link to the campsite.
 *
 * @param viewModel loads the reservations and their campsites
 * @param onBackClick goes back to the campsite lists screen
 * @param onCampsiteClick opens a campsite's details screen
 */
@Composable
fun EntrantReservationMapScreen(
    viewModel: ReservationMapViewModel,
    onBackClick: () -> Unit,
    onCampsiteClick: (String) -> Unit
) {
    val entrantId = LocalCurrentUid.current
    LaunchedEffect(entrantId) {
        if (entrantId.isNotEmpty()) viewModel.load(entrantId)
    }

    var filter by rememberSaveable { mutableStateOf(ReservationMapFilter.ALL) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var mapLoaded by remember { mutableStateOf(false) }

    val allPins = viewModel.pins
    val visiblePins = ReservationMapPins.filter(allPins, filter)
    val selectedPin = visiblePins.firstOrNull { it.campsite.id == selectedId }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(DefaultCenter, 5f)
    }

    // Zoom the map so every visible pin fits on screen.
    LaunchedEffect(visiblePins, mapLoaded) {
        if (!mapLoaded || visiblePins.isEmpty()) return@LaunchedEffect
        val update = if (visiblePins.size == 1) {
            val pin = visiblePins.first()
            CameraUpdateFactory.newLatLngZoom(LatLng(pin.latitude, pin.longitude), 11f)
        } else {
            val bounds = LatLngBounds.builder().apply {
                visiblePins.forEach { include(LatLng(it.latitude, it.longitude)) }
            }.build()
            CameraUpdateFactory.newLatLngBounds(bounds, 160)
        }
        try {
            cameraPositionState.animate(update, 700)
        } catch (e: Exception) {
            // The map isn't laid out yet; it stays on the default view.
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            uiSettings = MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false),
            // Keeps the Google logo and pins clear of the cards on top of the map.
            contentPadding = PaddingValues(top = 120.dp, bottom = if (selectedPin != null) 210.dp else 16.dp),
            onMapLoaded = { mapLoaded = true },
            onMapClick = { selectedId = null }
        ) {
            visiblePins.forEach { pin ->
                key(pin.campsite.id) {
                    val markerState = rememberMarkerState(
                        key = pin.campsite.id,
                        position = LatLng(pin.latitude, pin.longitude)
                    )
                    Marker(
                        state = markerState,
                        title = pin.campsite.name,
                        icon = BitmapDescriptorFactory.defaultMarker(
                            if (pin.isActive) BitmapDescriptorFactory.HUE_GREEN
                            else BitmapDescriptorFactory.HUE_ORANGE
                        ),
                        alpha = if (pin.isActive) 1f else 0.7f,
                        zIndex = if (pin.isActive) 1f else 0f,
                        onClick = {
                            selectedId = pin.campsite.id
                            false // also centre the map on the pin
                        }
                    )
                }
            }
        }

        MapHeader(
            pins = allPins,
            filter = filter,
            onFilterChange = {
                filter = it
                selectedId = null
            },
            onBackClick = onBackClick,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            when {
                selectedPin != null -> SelectedPinCard(
                    pin = selectedPin,
                    onClose = { selectedId = null },
                    onViewCampsite = { onCampsiteClick(selectedPin.campsite.id) }
                )
                viewModel.hasLoaded && visiblePins.isEmpty() -> InfoCard(
                    text = when {
                        allPins.isEmpty() -> "No reservations to show on the map yet. " +
                            "Win a lottery and book a stay to see it here."
                        filter == ReservationMapFilter.ACTIVE -> "No active reservations right now."
                        else -> "No past reservations yet."
                    }
                )
                viewModel.missingCount > 0 -> InfoCard(
                    text = "${viewModel.missingCount} " +
                        (if (viewModel.missingCount == 1) "reservation isn't" else "reservations aren't") +
                        " shown because the campsite has no location set."
                )
            }
        }

        if (viewModel.isLoading && !viewModel.hasLoaded) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = PrimaryColor
            )
        }
    }
}

/**
 * Back button, title and the All / Active / Past filter chips, floating over the map.
 */
@Composable
private fun MapHeader(
    pins: List<ReservationPin>,
    filter: ReservationMapFilter,
    onFilterChange: (ReservationMapFilter) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeCount = pins.count { it.isActive }
    val stayCount = pins.sumOf { it.reservations.size }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MapCardBackground,
                shadowElevation = 4.dp,
                modifier = Modifier.size(44.dp)
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to campsite lists",
                        tint = PrimaryColor
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MapCardBackground,
                shadowElevation = 4.dp,
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text(
                        text = "Reservation map",
                        fontFamily = Fraunces,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        color = PrimaryColor
                    )
                    Text(
                        text = "${pins.size} ${if (pins.size == 1) "campsite" else "campsites"} · " +
                            "$stayCount ${if (stayCount == 1) "stay" else "stays"}",
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        color = MapSecondaryText
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChipPill("All · ${pins.size}", filter == ReservationMapFilter.ALL) {
                onFilterChange(ReservationMapFilter.ALL)
            }
            FilterChipPill("Active · $activeCount", filter == ReservationMapFilter.ACTIVE) {
                onFilterChange(ReservationMapFilter.ACTIVE)
            }
            FilterChipPill("Past · ${pins.size - activeCount}", filter == ReservationMapFilter.PAST) {
                onFilterChange(ReservationMapFilter.PAST)
            }
        }
    }
}

@Composable
private fun FilterChipPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .shadow(3.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) PrimaryColor else MapCardBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else PrimaryColor
        )
    }
}

/**
 * Card shown at the bottom when a pin is tapped.
 */
@Composable
private fun SelectedPinCard(
    pin: ReservationPin,
    onClose: () -> Unit,
    onViewCampsite: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MapCardBackground,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pin.campsite.name,
                        fontFamily = Fraunces,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        lineHeight = 24.sp,
                        color = PrimaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (pin.campsite.location.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Place,
                                contentDescription = null,
                                tint = MapSecondaryText,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = pin.campsite.location,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = MapSecondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = MapSecondaryText)
                }
            }

            // Up to 3 stays, newest first.
            pin.reservations.take(3).forEach { StayRow(it) }
            if (pin.reservations.size > 3) {
                Text(
                    text = "+${pin.reservations.size - 3} more",
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    color = MapSecondaryText
                )
            }

            Button(
                onClick = onViewCampsite,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(9.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
            ) {
                Text("View campsite", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** One reservation's dates and status. */
@Composable
private fun StayRow(reservation: Reservation) {
    val active = ReservationMapPins.isActive(reservation)
    val label = when {
        active -> "Active"
        reservation.status == ReservationStatus.CANCELLED -> "Cancelled"
        reservation.status == ReservationStatus.REJECTED -> "Rejected"
        else -> "Completed"
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = formatStay(reservation),
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = PrimaryColor
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (active) MapChipBackground else Color(0xFFF1EDE4))
                .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (active) PrimaryColor else PastColor
            )
        }
    }
}

@Composable
private fun InfoCard(text: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MapCardBackground,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MapCardBorder, RoundedCornerShape(14.dp))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(16.dp),
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = MapSecondaryText
        )
    }
}

/** Formats a stay like "12 Jul – 15 Jul 2026". */
private fun formatStay(reservation: Reservation): String {
    val start = reservation.startDate?.toDate()
    val end = reservation.endDate?.toDate()
    if (start == null || end == null) return "Dates not set"
    val dayMonth = SimpleDateFormat("d MMM", Locale.getDefault())
    val full = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
    return "${dayMonth.format(start)} – ${full.format(end)}"
}
