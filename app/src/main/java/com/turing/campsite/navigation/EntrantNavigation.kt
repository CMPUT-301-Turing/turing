/*
 * AI Assistance Disclosure: OpenAI, ChatGPT (GPT-6), 2026-11-26.
 * Scope: Role-aware view switching using the signed-in profile and shared navigation guards.
 */
package com.turing.campsite.navigation

import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.turing.campsite.data.model.UserRole
import androidx.navigation.NavGraphBuilder
import android.net.Uri

import com.turing.campsite.ui.viewmodel.CampsiteViewModel
import com.turing.campsite.ui.viewmodel.LotteryViewModel
import com.turing.campsite.ui.viewmodel.ReservationViewModel
import com.turing.campsite.ui.viewmodel.NotificationViewModel
import com.turing.campsite.ui.viewmodel.ReservationMapViewModel

import com.turing.campsite.ui.screens.entrant.EntrantHomeScreen
import com.turing.campsite.ui.screens.entrant.EntrantCampsiteListScreen
import com.turing.campsite.ui.screens.entrant.EntrantSelectCampsiteScreen
import com.turing.campsite.ui.screens.entrant.EntrantQRCodeScreen
import com.turing.campsite.ui.screens.entrant.EntrantNotificationScreen
import com.turing.campsite.ui.screens.entrant.EntrantAcceptReservationScreen
import com.turing.campsite.ui.screens.entrant.EntrantCampsiteDetailsScreen
import com.turing.campsite.ui.screens.entrant.EntrantReservationMapScreen

/**
 * Registers all entrant navigation destinations.
 */
fun NavGraphBuilder.entrantGraph(
    navController: NavHostController
) {
    roleComposable(
        requiredRole = UserRole.ENTRANT,
        navController = navController,
        route = Routes.ENTRANT_HOME
    ) {
        val campsiteViewModel: CampsiteViewModel = viewModel()
        val lotteryViewModel: LotteryViewModel = viewModel()
        ErrorToast(campsiteViewModel)

        EntrantHomeScreen(
            campsiteViewModel = campsiteViewModel,
            lotteryViewModel = lotteryViewModel,
        ) { campsiteId ->
            navController.navigate(
                "${Routes.ENTRANT_CAMPSITE_DETAILS}/${Uri.encode(campsiteId)}"
            )
        }
    }

    roleComposable(
        requiredRole = UserRole.ENTRANT, navController = navController, route =
            "${Routes.ENTRANT_CAMPSITE_DETAILS}/{campsiteId}"
    ) { backStackEntry ->

        val campsiteId =
            backStackEntry.arguments?.getString("campsiteId").orEmpty()

        val campsiteViewModel: CampsiteViewModel = viewModel()
        val lotteryViewModel: LotteryViewModel = viewModel()

        EntrantCampsiteDetailsScreen(
            campsiteViewModel = campsiteViewModel,
            lotteryViewModel = lotteryViewModel,
            campsiteId = campsiteId,
            onBackClick = {
                navController.popBackStack()
            },
            onEnterLotteryClick = { lotteryId ->navController.navigate("${Routes.ENTRANT_ACCEPT_RESERVATION}/$campsiteId/${Uri.encode(lotteryId)}")})}

    roleComposable(
        requiredRole = UserRole.ENTRANT,
        navController = navController,
        route = Routes.ENTRANT_CAMPSITE_LIST
    ) {
        val reservationViewModel: ReservationViewModel = viewModel()
        EntrantCampsiteListScreen(
            reservationViewModel = reservationViewModel,
            onMapClick = { navController.navigate(Routes.ENTRANT_RESERVATION_MAP) }
        )
    }

    // Full-screen map of the entrant's past and active reservations (no bottom bar).
    roleComposable(
        requiredRole = UserRole.ENTRANT,
        navController = navController,
        route = Routes.ENTRANT_RESERVATION_MAP
    ) {
        val reservationMapViewModel: ReservationMapViewModel = viewModel()
        ErrorToast(reservationMapViewModel)
        EntrantReservationMapScreen(
            viewModel = reservationMapViewModel,
            onBackClick = { navController.popBackStack() },
            onCampsiteClick = { campsiteId ->
                navController.navigate(
                    "${Routes.ENTRANT_CAMPSITE_DETAILS}/${Uri.encode(campsiteId)}"
                )
            }
        )
    }

    roleComposable(
        requiredRole = UserRole.ENTRANT,
        navController = navController,
        route = Routes.ENTRANT_SELECT_CAMPSITE
    ) {
        EntrantSelectCampsiteScreen(navController)
    }

    roleComposable(
        requiredRole = UserRole.ENTRANT,
        navController = navController,
        route = Routes.ENTRANT_QR_CODE
    ) {
        EntrantQRCodeScreen(
            onCampsiteScanned = { campsiteId ->
                navController.navigate(
                    "${Routes.ENTRANT_CAMPSITE_DETAILS}/${Uri.encode(campsiteId)}"
                ) {
                    popUpTo(Routes.ENTRANT_HOME) {
                        inclusive = false
                    }
                    launchSingleTop = true
                }
            }
        )
    }

    roleComposable(
        requiredRole = UserRole.ENTRANT,
        navController = navController,
        route = Routes.ENTRANT_NOTIFICATION
    ) {
        val notificationViewModel: NotificationViewModel = viewModel()
        EntrantNotificationScreen(
            notificationViewModel = notificationViewModel
        )
    }

    roleComposable(
        requiredRole = UserRole.ENTRANT,
        navController = navController,
        route = "${Routes.ENTRANT_ACCEPT_RESERVATION}/{campsiteId}/{lotteryId}"
    ) { backStackEntry ->
        val campsiteId = backStackEntry.arguments?.getString("campsiteId").orEmpty()
        val lotteryId = backStackEntry.arguments?.getString("lotteryId").orEmpty()

        EntrantAcceptReservationScreen(
            navController = navController,
            campsiteId = campsiteId,
            lotteryId = lotteryId
        )
    }
}