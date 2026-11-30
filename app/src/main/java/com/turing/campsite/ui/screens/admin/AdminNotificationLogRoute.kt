/* Connects the admin notification log to the signed-in account and its data. */
package com.turing.campsite.ui.screens.admin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.turing.campsite.data.auth.LocalCurrentUid
import com.turing.campsite.ui.viewmodel.AdminNotificationLogViewModel

@Composable
internal fun AdminNotificationAuditRoute(onBackClick: () -> Unit) {
    val uid = LocalCurrentUid.current
    if (uid.isBlank()) {
        AdminNotificationLogScreen(onBackClick, status = "Sign in as an administrator.")
        return
    }
    val model: AdminNotificationLogViewModel = viewModel(key = "notifications:$uid")
    LaunchedEffect(model, uid) { model.loadNotifications(uid) }
    val status = when {
        model.isLoading -> "Loading notifications."
        model.errorMessage != null -> "Could not load notifications. Reopen this screen to retry."
        else -> model.statusMessage
    }
    AdminNotificationLogScreen(
        onBackClick = onBackClick,
        notifications = model.notifications,
        status = status,
        recipientNames = model.recipientNames
    )
}
