/* AI Assistance Disclosure: OpenAI, ChatGPT (GPT-6), 2026-11-26.
 * Scope: Role-aware view switching using the signed-in profile and shared navigation guards.
 */
package com.turing.campsite.navigation


import com.turing.campsite.data.auth.LocalCurrentUser
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.turing.campsite.data.model.UserRole
import androidx.navigation.NavGraphBuilder
import androidx.navigation.navigation

import com.turing.campsite.ui.viewmodel.CampsiteViewModel
import com.turing.campsite.ui.viewmodel.MessageViewModel
import com.turing.campsite.ui.viewmodel.UserViewModel

import android.net.Uri
import com.turing.campsite.ui.screens.admin.AdminCampsiteDetailsScreen
import com.turing.campsite.ui.screens.admin.AdminHomeScreen
import com.turing.campsite.ui.screens.admin.AdminProfileScreen
import com.turing.campsite.ui.screens.admin.AdminBrowseProfilesScreen
import com.turing.campsite.ui.screens.admin.AdminBrowseCampsiteScreen
import com.turing.campsite.ui.screens.admin.AdminMessageLogScreen
import com.turing.campsite.ui.screens.admin.AdminBrowseImageScreen
import com.turing.campsite.ui.screens.admin.ImageType
import com.turing.campsite.ui.screens.admin.UploadedImage
import com.turing.campsite.ui.screens.admin.AdminNotificationAuditRoute
import com.turing.campsite.ui.screens.admin.AdminConversationHistoryScreen

/**
 * Registers all administrator navigation destinations.
 */
fun NavGraphBuilder.adminGraph(
    navController: NavHostController,
    onDeleteSelf: () -> Unit
) {
    navigation(
        route = Routes.ADMIN_GRAPH,
        startDestination = Routes.ADMIN_HOME
    ) {
        roleComposable(requiredRole = UserRole.ADMIN, navController = navController, route = Routes.ADMIN_HOME) {
            AdminHomeScreen(
                onSettingsClick = {
                    navController.navigate(Routes.ADMIN_PROFILE)
                },
                onCampsitesClick = {
                    navController.navigate(Routes.ADMIN_BROWSE_CAMPSITE)
                },
                onProfilesClick = {
                    navController.navigate(Routes.ADMIN_BROWSE_PROFILE)
                },
                onImagesClick = {
                    navController.navigate(Routes.ADMIN_BROWSE_IMAGE)
                },
                onMessageLogsClick = {
                    navController.navigate(Routes.ADMIN_MESSAGE_LOG)
                },
                onNotificationLogsClick = {
                    navController.navigate(Routes.ADMIN_NOTIFICATION_LOG)
                }
            )
        }

        // Administrator's own profile and settings
        roleComposable(requiredRole = UserRole.ADMIN, navController = navController, route = Routes.ADMIN_PROFILE) {
            val user = LocalCurrentUser.current
            val switchToOwner: (() -> Unit)? = if (user?.hasRole(UserRole.OWNER) == true) {
                { navController.switchView(Routes.OWNER_HOME) }
            } else null
            val switchToEntrant: (() -> Unit)? = if (user?.hasRole(UserRole.ENTRANT) == true) {
                { navController.switchView(Routes.ENTRANT_HOME) }
            } else null
            AdminProfileScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onSwitchToOwnerClick = switchToOwner,
                onSwitchToEntrantClick = switchToEntrant
            )
        }

        // Browse all user profiles
        roleComposable(requiredRole = UserRole.ADMIN, navController = navController, route = Routes.ADMIN_BROWSE_PROFILE) {
            // Every user document is read from the database.
            backStackEntry ->
            val parent = remember(backStackEntry) {
                navController.getBackStackEntry(Routes.ADMIN_GRAPH)
            }
            val userViewModel: UserViewModel = viewModel(parent)

            LaunchedEffect(Unit) {
                userViewModel.loadAll()
            }

            ErrorToast(userViewModel)

            AdminBrowseProfilesScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                profiles = userViewModel.users,
                isLoading = userViewModel.isLoading,
                currentUid = com.turing.campsite.data.auth.LocalCurrentUid.current,
                onDeleteProfile = { uid ->
                    if (uid == com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid) onDeleteSelf()
                    else userViewModel.delete(uid)
                }
            )
        }

        roleComposable(requiredRole = UserRole.ADMIN, navController = navController, route = Routes.ADMIN_BROWSE_CAMPSITE) {
            backStackEntry ->
            // Every campsite is read from the database, paused ones included.
            val parent = remember(backStackEntry) {
                navController.getBackStackEntry(Routes.ADMIN_GRAPH)
            }
            val campsiteViewModel: CampsiteViewModel = viewModel(parent)

            LaunchedEffect(Unit) {
                campsiteViewModel.loadAll()
            }
            ErrorToast(campsiteViewModel)

            AdminBrowseCampsiteScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                campsites = campsiteViewModel.campsites,
                isLoading = campsiteViewModel.isLoading,
                onDeleteCampsite = { campsiteId ->
                    campsiteViewModel.delete(campsiteId)
                },
                onCampsiteClick = { campsiteId ->
                    navController.navigate("${Routes.ADMIN_CAMPSITE_DETAILS}/${Uri.encode(campsiteId)}")
                }
            )
        }

        roleComposable(
            requiredRole = UserRole.ADMIN,
            navController = navController,
            route = "${Routes.ADMIN_CAMPSITE_DETAILS}/{campsiteId}"
        ) { backStackEntry ->
            val campsiteId = backStackEntry.arguments?.getString("campsiteId").orEmpty()
            val parent = remember(backStackEntry) { navController.getBackStackEntry(Routes.ADMIN_GRAPH) }
            val campsiteViewModel: CampsiteViewModel = viewModel(parent)
            LaunchedEffect(campsiteId) { campsiteViewModel.select(campsiteId) }
            val campsite = campsiteViewModel.selectedCampsite?.takeIf { it.id == campsiteId }
            AdminCampsiteDetailsScreen(
                campsite = campsite,
                reviews = if (campsite == null) emptyList() else campsiteViewModel.reviews,
                isLoading = campsiteViewModel.isLoading,
                errorMessage = campsiteViewModel.errorMessage,
                onBackClick = { navController.popBackStack() },
                onRetry = { campsiteViewModel.select(campsiteId) },
                onRemoveReview = { reviewId -> campsiteViewModel.removeReview(campsiteId, reviewId) }
            )
        }

        roleComposable(requiredRole = UserRole.ADMIN, navController = navController, route = Routes.ADMIN_MESSAGE_LOG) { backStackEntry ->
            // Every reservation chat is read from the database
            val parent = remember(backStackEntry) {
                navController.getBackStackEntry(Routes.ADMIN_GRAPH)
            }
            val messageViewModel: MessageViewModel = viewModel(parent)

            LaunchedEffect(Unit) {
                messageViewModel.loadLogs()
            }
            ErrorToast(messageViewModel)

            AdminMessageLogScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onConversationClick = { reservationId ->
                    navController.navigate(
                        "${Routes.ADMIN_CONVERSATION_HISTORY}/${Uri.encode(reservationId)}"
                    )
                },
                logs = messageViewModel.logs
            )
        }

        roleComposable(requiredRole = UserRole.ADMIN, navController = navController, route = Routes.ADMIN_BROWSE_IMAGE) { backStackEntry ->
            // Photos are read from every campsite and user document.
            val parent = remember(backStackEntry) {
                navController.getBackStackEntry(Routes.ADMIN_GRAPH)
            }
            val campsiteViewModel: CampsiteViewModel = viewModel(parent)
            val userViewModel: UserViewModel = viewModel(parent)

            LaunchedEffect(Unit) {
                campsiteViewModel.loadAll()
                userViewModel.loadAll()
            }
            ErrorToast(campsiteViewModel)
            ErrorToast(userViewModel)

            val campsitePhotos = campsiteViewModel.campsites
                .filter { it.imageUrl.isNotBlank() }
                .map { UploadedImage(it.id, ImageType.CAMPSITE, it.name.ifBlank { "Unnamed campsite" }, it.imageUrl) }
            val profilePhotos = userViewModel.users
                .filter { it.profileImage.isNotBlank() }
                .map { UploadedImage(it.id, ImageType.PROFILE, it.name.ifBlank { "Unnamed user" }, it.profileImage) }

            AdminBrowseImageScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                images = campsitePhotos + profilePhotos,
                onRemoveClick = { selected ->
                    // Removing a photo clears it on the campsite or profile it belongs to
                    selected.forEach { image ->
                        if (image.type == ImageType.CAMPSITE) {
                            campsiteViewModel.setImage(image.id, "")
                        } else {
                            userViewModel.setProfileImage(image.id, "")
                        }
                    }
                }
            )
        }

        roleComposable(requiredRole = UserRole.ADMIN, navController = navController, route = Routes.ADMIN_NOTIFICATION_LOG) {
            AdminNotificationAuditRoute(
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        roleComposable(requiredRole = UserRole.ADMIN, navController = navController, route = "${Routes.ADMIN_CONVERSATION_HISTORY}/{conversationId}") { backStackEntry ->
            // The conversation id is the reservation id; names come from the loaded log
            val reservationId = backStackEntry.arguments?.getString("conversationId").orEmpty()
            val parent = remember(backStackEntry) {
                navController.getBackStackEntry(Routes.ADMIN_GRAPH)
            }
            val messageViewModel: MessageViewModel = viewModel(parent)

            LaunchedEffect(reservationId) {
                messageViewModel.loadConversation(reservationId)
            }

            AdminConversationHistoryScreen(
                messages = messageViewModel.messages.filter { it.reservationId == reservationId },
                onBackClick = {
                    navController.popBackStack()
                },
                log = messageViewModel.conversationLog,
                isLoading = messageViewModel.isConversationLoading,
                errorMessage = messageViewModel.conversationError,
                onRetry = { messageViewModel.loadConversation(reservationId) }
            )
        }
    }
}
