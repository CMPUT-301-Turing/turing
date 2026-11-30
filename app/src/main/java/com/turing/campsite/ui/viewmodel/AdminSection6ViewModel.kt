package com.turing.campsite.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.turing.campsite.data.model.Notification
import com.turing.campsite.data.model.UserRole
import com.turing.campsite.data.repository.NotificationRepository
import com.turing.campsite.data.repository.UserRepository

/**
 * Loads the read-only notification log for an administrator.
 */
internal class AdminSection6ViewModel : BaseViewModel() {
    private val userRepository by lazy { UserRepository() }
    private val notificationRepository by lazy { NotificationRepository() }

    var notifications by mutableStateOf<List<Notification>>(emptyList())
        private set
    var statusMessage by mutableStateOf<String?>(null)
        private set

    /** Loads stored notifications after verifying the account's administrator role. */
    fun loadNotifications(uid: String) {
        statusMessage = null
        notifications = emptyList()
        launchCall {
            if (userRepository.get(uid)?.hasRole(UserRole.ADMIN) != true) {
                statusMessage = "Administrator access required."
                return@launchCall
            }
            notifications = notificationRepository.listAll()
        }
    }
}
