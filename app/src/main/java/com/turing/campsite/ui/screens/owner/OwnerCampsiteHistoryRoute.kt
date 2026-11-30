package com.turing.campsite.ui.screens.owner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.auth.FirebaseAuth
import com.turing.campsite.data.model.ReservationStatus
import com.turing.campsite.data.model.reservationDayStart
import com.turing.campsite.data.model.statusForOwnerHistory
import com.turing.campsite.data.auth.LocalCurrentUid
import com.turing.campsite.ui.viewmodel.ReservationViewModel
import com.turing.campsite.ui.viewmodel.UserViewModel

/**
 * Connects the history screen to the authenticated owner's reservation query.
 * @param campsiteId the campsite selected on the owner details screen
 */
@Composable
fun OwnerCampsiteHistoryRoute(
    onBackClick: () -> Unit,
    onMessageClick: (String) -> Unit,
    campsiteId: String,
    campsiteName: String?
) {
    val uid = LocalCurrentUid.current.takeIf { it.isNotBlank() }
    if (uid == null) {
        OwnerCampsiteHistoryScreen(
            onBackClick = onBackClick,
            onMessageClick = onMessageClick,
            onRejectClick = {},
            reservations = emptyList(),
            statusMessage = "Sign in to see your reservations."
        )
        return
    }

    key(uid) {
        val reservationsViewModel: ReservationViewModel = viewModel(key = "owner-reservations:$uid")
        LaunchedEffect(uid) { reservationsViewModel.loadOwnerHistory(uid) }

        val users: UserViewModel = viewModel(key = "owner-reservation-names:$uid")
        LaunchedEffect(uid) { users.loadAll() }
        val entrantNames = users.users.associate { it.id to it.name }

        val ownedReservations = reservationsViewModel.reservations.ownedBy(uid)
            .filter { it.campsiteId == campsiteId }
        OwnerCampsiteHistoryScreen(
            onBackClick = onBackClick,
            onMessageClick = onMessageClick,
            onRejectClick = { reservationId ->
                val dayStart = reservationDayStart()
                if (FirebaseAuth.getInstance().currentUser?.uid == uid &&
                    !reservationsViewModel.isLoading &&
                    ownedReservations.any {
                        it.id == reservationId &&
                            it.statusForOwnerHistory(dayStart) == ReservationStatus.ACTIVE
                    }
                ) {
                    reservationsViewModel.rejectOwned(reservationId, uid)
                }
            },
            reservations = ownedReservations,
            campsiteName = campsiteName,
            entrantNames = entrantNames,
            isLoading = reservationsViewModel.isLoading,
            statusMessage = reservationsViewModel.errorMessage?.let {
                "Couldn’t load or update reservations. Reopen this screen to retry."
            }
        )
    }
}
