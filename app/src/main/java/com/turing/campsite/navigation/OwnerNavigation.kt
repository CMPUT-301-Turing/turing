/*
 * AI Assistance Disclosure: OpenAI, ChatGPT (GPT-6), 2026-11-26.
 * Scope: Role-aware view switching using the signed-in profile and shared navigation guards.
 */
package com.turing.campsite.navigation

import android.net.Uri
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.turing.campsite.data.model.Notification
import com.turing.campsite.data.model.NotificationType
import com.turing.campsite.data.model.UserRole
import androidx.navigation.NavGraphBuilder
import androidx.navigation.navigation
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import com.turing.campsite.data.auth.DeviceAuthManager

import com.turing.campsite.data.auth.LocalCurrentUid
import com.turing.campsite.ui.components.LotteryFormData
import com.turing.campsite.ui.mapper.toCampsite
import com.turing.campsite.ui.mapper.toLottery
import com.turing.campsite.ui.mapper.toLotteryFormData
import com.turing.campsite.ui.mapper.toUpdatedLottery
import com.turing.campsite.ui.screens.owner.OwnerActiveLotteriesScreen
import com.turing.campsite.ui.viewmodel.CampsiteViewModel
import com.turing.campsite.ui.screens.owner.OwnerHomeScreen
import com.turing.campsite.ui.screens.owner.OwnerRegisterNewCampsiteScreen
import com.turing.campsite.ui.screens.owner.OwnerCampsiteFullDetailScreen
import com.turing.campsite.ui.screens.owner.OwnerCampsiteHistoryRoute
import com.turing.campsite.ui.screens.owner.OwnerLotteryDetailsScreen
import com.turing.campsite.ui.screens.owner.OwnerEditLotteryScreen
import com.turing.campsite.ui.screens.owner.OwnerCreateLotteryScreen
import com.turing.campsite.ui.screens.owner.OwnerCampsiteQRCodeScreen
import com.turing.campsite.ui.screens.owner.OwnerEditCampsiteScreen
import com.turing.campsite.ui.screens.owner.OwnerNotificationScreen
import com.turing.campsite.ui.viewmodel.LotteryViewModel
import com.turing.campsite.ui.viewmodel.MessageViewModel
import com.turing.campsite.ui.viewmodel.NotificationViewModel
import com.turing.campsite.ui.viewmodel.ReservationViewModel
import com.turing.campsite.ui.viewmodel.UserViewModel

import com.turing.campsite.ui.screens.owner.OwnerMessageScreen
import com.turing.campsite.ui.screens.owner.OwnerMultiLotteryScreen
import com.turing.campsite.ui.screens.owner.OwnerOpenLotteriesScreen

/**
 * Registers all campsite owner navigation destinations.
 */
fun NavGraphBuilder.ownerGraph(
    navController: NavHostController
) {
    navigation(
        route = "ownerGraph",
        startDestination = Routes.OWNER_HOME
    ) {
        roleComposable(requiredRole = UserRole.OWNER, navController = navController, route = Routes.OWNER_HOME) { backStackEntry ->
            // The owner's campsites are read from the database every time this screen opens.
            val parent = remember(backStackEntry) {
                navController.getBackStackEntry("ownerGraph")
            }

            val campsiteViewModel: CampsiteViewModel = viewModel(parent)

            val ownerId = LocalCurrentUid.current
            LaunchedEffect(backStackEntry, ownerId) {
                if (ownerId.isNotBlank()){
                    campsiteViewModel.listByOwner(ownerId)
                }
            }

            OwnerHomeScreen(
                campsiteViewModel = campsiteViewModel,
                onNotificationsClick = {
                    navController.navigate(Routes.OWNER_NOTIFICATION)
                },
                onProfileClick = {
                    navController.navigate(Routes.OWNER_PROFILE)
                },
                onRegisterCampsiteClick = {
                    navController.navigate(Routes.OWNER_REGISTER_NEW_CAMPSITE)
                },
                onCreateLotteryClick = {
                    navController.navigate(Routes.OWNER_CREATE_LOTTERY)
                },
                onActiveLotteryClick = {
                    navController.navigate(Routes.OWNER_ACTIVE_LOTTERIES)

                },
                onOpenLotteryClick = {
                    navController.navigate(Routes.OWNER_OPEN_LOTTERIES)

                },
                onCampsiteClick = { campsiteId: String ->
                    navController.navigate(
                        "${Routes.OWNER_CAMPSITE_FULL_DETAIL}/${
                            Uri.encode(
                                campsiteId
                            )
                        }"
                    )
                },
            )
        }

        roleComposable(requiredRole = UserRole.OWNER, navController = navController, route = Routes.OWNER_REGISTER_NEW_CAMPSITE) { backStackEntry ->
            val parent = remember(backStackEntry) {
                navController.getBackStackEntry("ownerGraph")
            }
            val shared: CampsiteViewModel = viewModel(parent)
            val ownerId = LocalCurrentUid.current
            OwnerRegisterNewCampsiteScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onPublishClick = { formData ->
                    // Ignore extra taps while the first save is still running.
                    if (!shared.isLoading && ownerId.isNotBlank()) {
                        shared.add(formData.toCampsite(ownerId)) {
                            navController.popBackStack()
                        }
                    }
                }
            )
        }

        roleComposable(
            requiredRole = UserRole.OWNER,
            navController = navController,
            route = "${Routes.OWNER_EDIT_CAMPSITE}/{campsiteId}"
        ) { backStackEntry ->
            val campsiteId = backStackEntry.arguments?.getString("campsiteId").orEmpty()

            val parent = remember(backStackEntry) {
                navController.getBackStackEntry("ownerGraph")
            }
            val shared: CampsiteViewModel = viewModel(parent)

            OwnerEditCampsiteScreen(
                campsiteId = campsiteId,
                campsiteViewModel = shared,
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        roleComposable(requiredRole = UserRole.OWNER, navController = navController, route = "${Routes.OWNER_CAMPSITE_FULL_DETAIL}/{campsiteId}") { backStackEntry ->
            val campsiteId =
                backStackEntry.arguments?.getString("campsiteId").orEmpty()

            val parent = remember(backStackEntry) {
                navController.getBackStackEntry("ownerGraph")
            }
            val shared: CampsiteViewModel = viewModel(parent)
            val sharedLV: LotteryViewModel = viewModel(parent)
            val reservationViewModel: ReservationViewModel = viewModel(parent)

            OwnerCampsiteFullDetailScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onEditClick = {
                    navController.navigate("${Routes.OWNER_EDIT_CAMPSITE}/${Uri.encode(campsiteId)}")
                },
                onQRCodeClick = {
                    // Append the campsiteId to the route
                    navController.navigate("${Routes.OWNER_CAMPSITE_QR_CODE}/$campsiteId")
                },
                onEditLotteryClick = {lotteryId ->
                    navController.navigate("${Routes.OWNER_EDIT_LOTTERY}/${Uri.encode(lotteryId)}")
                },
                onLotteryClick = { lotteryId ->
                    navController.navigate("${Routes.OWNER_LOTTERY_DETAILS}/${Uri.encode(lotteryId)}")
                },
                onReservationsClick = {
                    navController.navigate("${Routes.OWNER_CAMPSITE_HISTORY}/${Uri.encode(campsiteId)}")
                },
                shared,
                sharedLV,
                reservationViewModel,
                campsiteId = campsiteId,
            )
        }

        roleComposable(
            requiredRole = UserRole.OWNER,
            navController = navController,
            route = "${Routes.OWNER_CAMPSITE_HISTORY}/{campsiteId}"
        ) { entry ->
            val campsiteId = entry.arguments?.getString("campsiteId").orEmpty()
            val parent = remember(entry) { navController.getBackStackEntry("ownerGraph") }
            val campsites: CampsiteViewModel = viewModel(parent)
            OwnerCampsiteHistoryRoute(
                campsiteId = campsiteId,
                campsiteName = campsites.selectedCampsite?.takeIf { it.id == campsiteId }?.name,
                onBackClick = { navController.popBackStack() },
                onMessageClick = { reservationId ->
                    navController.navigate("${Routes.OWNER_MESSAGE}/${Uri.encode(reservationId)}")
                }
            )
        }

        roleComposable(requiredRole = UserRole.OWNER, navController = navController, route = "${Routes.OWNER_MESSAGE}/{reservationId}") { backStackEntry ->
            ReservationChat(
                reservationId = backStackEntry.arguments?.getString("reservationId").orEmpty(),
                onBackClick = { navController.popBackStack() }
            )
        }

        roleComposable(requiredRole = UserRole.OWNER, navController = navController, route = "${Routes.OWNER_LOTTERY_DETAILS}/{lotteryId}") { backStackEntry ->
            val lotteryId = backStackEntry.arguments?.getString("lotteryId").orEmpty()
            val parent = remember(backStackEntry) {
                navController.getBackStackEntry("ownerGraph")
            }
            val sharedLV: LotteryViewModel = viewModel(parent)
            val shared: CampsiteViewModel = viewModel(parent)
            val ownerId = LocalCurrentUid.current
            val names: UserViewModel = viewModel(key = "waitlist-names:$ownerId:$lotteryId")
            val lottery = sharedLV.selectedLottery
            val canViewNames = ownerId.isNotBlank() && lottery != null && lottery.id == lotteryId &&
                (lottery.ownerId == ownerId || ownerId in lottery.ownerList)
            val entrantIds = if (canViewNames) {
                sharedLV.entries.map { it.entrantId }.filter { it.isNotBlank() }.toSet()
            } else {
                emptySet()
            }
            LaunchedEffect(names, entrantIds) { names.loadDisplayNames(entrantIds) }
            OwnerLotteryDetailsScreen(
                entrantNames = names.displayNames,
                lotteryViewModel = sharedLV,
                campsiteViewModel = shared,
                lotteryId = lotteryId,
                onBackClick = {
                    navController.popBackStack()
                },
                onSendNotificationClick = {
                    navController.navigate(Routes.OWNER_NOTIFICATION)
                },
                onEditLotteryClick = {
                    navController.navigate("${Routes.OWNER_EDIT_LOTTERY}/${Uri.encode(lotteryId)}")
                },
                onMultiLotteryClick = {
                    navController.navigate("${Routes.OWNER_MULTI_LOTTERIES}/${Uri.encode(lotteryId)}")
                }
            )
        }

        // Create Lottery
        roleComposable(requiredRole = UserRole.OWNER, navController = navController, route = Routes.OWNER_CREATE_LOTTERY) { backStackEntry ->
            val parent = remember(backStackEntry) {
                navController.getBackStackEntry("ownerGraph")
            }
            val shared: CampsiteViewModel = viewModel(parent)
            val sharedLV: LotteryViewModel = viewModel(parent)
            val ownerId = LocalCurrentUid.current

            OwnerCreateLotteryScreen(
                lotteryViewModel = sharedLV,
                campsites = shared.ownerCampsites,
                onBackClick = {
                    navController.popBackStack()
                },
                onPublishClick = { formData ->
                    if (!shared.isLoading && !sharedLV.isLoading && ownerId.isNotBlank()) {
                        sharedLV.add(
                            formData.toLottery(ownerId,formData.selectedCampsiteIds.toList() )
                        ) {
                            navController.popBackStack()
                        }
                    }
                }
            )
        }
        /*
        composable(Routes.OWNER_ACTIVE_LOTTERIES) { backStackEntry ->
        val parent = remember(backStackEntry) {
        navController.getBackStackEntry("ownerGraph")
        }
        val sharedLV: LotteryViewModel = viewModel(parent)
        LaunchedEffect(backStackEntry) {
        val ownerId = TempUser.UID
        if (ownerId.isNotBlank()){
        sharedLV.loadForOwner(Firebase.firestore.collection("users").document(ownerId))
        }
        }
        OwnerActiveLotteriesScreen(
        sharedLV,
        lotteryViewModel = sharedLV,
        onBackClick = {
        navController.popBackStack()
        },
        onLotteryClick = {
        navController.navigate(Routes.OWNER_LOTTERY_DETAILS)
        }
        )
        }

        // Edit Lottery
        roleComposable(requiredRole = UserRole.OWNER, navController = navController, route = Routes.OWNER_EDIT_LOTTERY) { backStackEntry ->
        val parent = remember(backStackEntry) {
        navController.getBackStackEntry("ownerGraph")
        }
        val shared: CampsiteViewModel = viewModel(parent)
        val sharedLV: LotteryViewModel = viewModel(parent)

        OwnerEditLotteryScreen(
        lotteryViewModel = sharedLV,
        campsites = shared.ownerCampsites,
        onBackClick = {
        navController.popBackStack()
        },
        onUpdateClick = { formData ->
        val ownerId = TempUser.UID
        if (!shared.isLoading && !sharedLV.isLoading && ownerId.isNotBlank()) {
        sharedLV.add(
        formData.toLottery(ownerId, sharedLV.campsiteList)
        ) {
        navController.popBackStack()
        }
        }
        }
        )
        }
        */

        composable(Routes.OWNER_ACTIVE_LOTTERIES) { backStackEntry ->
            val parent = remember(backStackEntry) {
                navController.getBackStackEntry("ownerGraph")
            }
            val sharedLV: LotteryViewModel = viewModel(parent)
            val ownerId = LocalCurrentUid.current
            LaunchedEffect(backStackEntry, ownerId) {
                if(ownerId.isNotBlank()){sharedLV.loadForOwner(Firebase.firestore.collection("users").document(ownerId))}
            }
            OwnerActiveLotteriesScreen(
                ownerId = ownerId,
                lotteryViewModel = sharedLV,
                onBackClick = {
                    navController.popBackStack()
                },
                onLotteryClick = { lotteryId: String ->
                    navController.navigate(
                        "${Routes.OWNER_LOTTERY_DETAILS}/${Uri.encode(lotteryId)}")
                }
            )
        }

        roleComposable(requiredRole = UserRole.OWNER, navController = navController, route = Routes.OWNER_OPEN_LOTTERIES) { backStackEntry ->
            val parent = remember(backStackEntry) {
                navController.getBackStackEntry("ownerGraph")
            }
            val sharedLV: LotteryViewModel = viewModel(parent)
            val ownerId = LocalCurrentUid.current
            LaunchedEffect(backStackEntry, ownerId) { sharedLV.loadMulti() }
            OwnerOpenLotteriesScreen(
                ownerId = ownerId,
                lotteryViewModel = sharedLV,
                onBackClick = {
                    navController.popBackStack()
                },
                onLotteryClick = { lotteryId: String ->
                    navController.navigate(
                        "${Routes.OWNER_LOTTERY_DETAILS}/${Uri.encode(lotteryId)}")
                }
            )
        }

        // Edit Lottery
        roleComposable(requiredRole = UserRole.OWNER, navController = navController, route = "${Routes.OWNER_EDIT_LOTTERY}/{lotteryId}") { backStackEntry ->
            val lotteryId = backStackEntry.arguments?.getString("lotteryId").orEmpty()
            val parent = remember(backStackEntry) {
                navController.getBackStackEntry("ownerGraph")
            }
            val shared: CampsiteViewModel = viewModel(parent)
            val sharedLV: LotteryViewModel = viewModel(parent)
            val ownerId = LocalCurrentUid.current

            LaunchedEffect(ownerId) { if (ownerId.isNotBlank()) shared.listByOwner(ownerId) }
            LaunchedEffect(lotteryId) {
                if (lotteryId.isNotBlank()){
                    sharedLV.select(lotteryId, ownerId)
                }
            }
            val lottery = sharedLV.selectedLottery
            if (lottery != null && lottery.id == lotteryId && lottery.ownerId == ownerId) {

                OwnerEditLotteryScreen(
                    currentOwnerId = ownerId,
                    initialData = sharedLV.selectedLottery?.toLotteryFormData() ?: LotteryFormData(),
                    lotteryViewModel = sharedLV,
                    campsites = shared.ownerCampsites,
                    onBackClick = { navController.popBackStack() },
                    onUpdateClick = { formData ->
                        val currentLottery = sharedLV.selectedLottery

                        if (
                            currentLottery != null &&
                            !shared.isLoading &&
                            !sharedLV.isLoading &&
                            ownerId.isNotBlank()
                        ) {
                            val updatedLottery = formData.toUpdatedLottery(
                                existing = currentLottery
                            )
                            sharedLV.update(updatedLottery){
                                navController.popBackStack()
                            }
                        }
                    }
                )
            } else if (sharedLV.isLoading) {
                CircularProgressIndicator()
            } else {
                androidx.compose.material3.Text(sharedLV.errorMessage ?: "Only the current organizer can edit this lottery")
            }
        }

        roleComposable(requiredRole = UserRole.OWNER, navController = navController, route = "${Routes.OWNER_MULTI_LOTTERIES}/{lotteryId}") { entry ->
            val lotteryId = entry.arguments?.getString("lotteryId").orEmpty()
            val parent = remember(entry) { navController.getBackStackEntry("ownerGraph") }
            val shared: CampsiteViewModel = viewModel(parent)
            val sharedLV: LotteryViewModel = viewModel(parent)
            val ownerId = LocalCurrentUid.current
            LaunchedEffect(entry, ownerId) {
                sharedLV.select(lotteryId, ownerId)
                shared.listByOwner(ownerId)
            }
            val lottery = sharedLV.selectedLottery?.takeIf { it.id == lotteryId }
            if (lottery != null) {
                OwnerMultiLotteryScreen(
                    currentOwnerId = ownerId,
                    initialData = lottery.toLotteryFormData(),
                    lotteryViewModel = sharedLV,
                    campsites = shared.ownerCampsites,
                    isSaving = sharedLV.isLoading || shared.isLoading,
                    canSubmit = lottery.isOwnerParticipationOpen() && lottery.ownerId != ownerId && shared.errorMessage == null,
                    errorMessage = sharedLV.errorMessage ?: shared.errorMessage ?: if (!lottery.isOwnerParticipationOpen()) "This lottery is unavailable for participation." else null,
                    onBackClick = { navController.popBackStack() },
                    onUpdateClick = { formData ->
                        val ownIds = shared.ownerCampsites.filter { it.ownerId == ownerId }.map { it.id }.toSet()
                        sharedLV.updateParticipation(lotteryId, ownerId,
                            formData.selectedCampsiteIds.filter { it in ownIds }) {
                            navController.popBackStack()
                        }
                    }
                )
            } else if (sharedLV.isLoading) {
                CircularProgressIndicator()
            } else {
                androidx.compose.material3.Text(sharedLV.errorMessage ?: "Lottery not found")
            }
        }

        roleComposable(
            requiredRole = UserRole.OWNER,
            navController = navController,
            route = "${Routes.OWNER_CAMPSITE_QR_CODE}/{campsiteId}"
        ) { backStackEntry ->
            val campsiteId = backStackEntry.arguments?.getString("campsiteId").orEmpty()
            val parent = remember(backStackEntry) {
                navController.getBackStackEntry("ownerGraph")
            }
            val shared: CampsiteViewModel = viewModel(parent)

            OwnerCampsiteQRCodeScreen(
                campsiteViewModel = shared,
                campsiteId = campsiteId,
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        roleComposable(requiredRole = UserRole.OWNER, navController = navController, route = Routes.OWNER_NOTIFICATION) {
            val notificationViewModel: NotificationViewModel = viewModel()
            val lotteryViewModel: LotteryViewModel = viewModel()
            val ownerId = LocalCurrentUid.current
            LaunchedEffect(ownerId) {
                if (ownerId.isNotBlank()) {
                    notificationViewModel.loadSentBy(ownerId)
                    lotteryViewModel.loadForOwner(Firebase.firestore.collection("users").document(ownerId))}}
            OwnerNotificationScreen(
                notifications = notificationViewModel.notifications,
                lotteries = lotteryViewModel.ownerLot,
                waitlistSize = lotteryViewModel.entries.size,
                onLotterySelected = { lottery -> lotteryViewModel.select(lottery.id, ownerId) },
                onSend = { lottery, message ->
                    notificationViewModel.sendToMany(
                        lotteryViewModel.entries.map { it.entrantId },
                        Notification(
                            fromUserId = ownerId,
                            type = NotificationType.OWNER_MESSAGE,
                            title = lottery.name,
                            body = message
                        )
                    )
                },
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }
    }
}