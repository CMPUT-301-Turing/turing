package com.turing.campsite.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.turing.campsite.data.model.Notification
import com.turing.campsite.data.model.UserRole
import com.turing.campsite.data.repository.NotificationRepository
import com.turing.campsite.data.repository.UserRepository
import kotlinx.coroutines.CancellationException

/**
 * Loads the read-only notification log for an administrator.
 */
internal class AdminNotificationLogViewModel : BaseViewModel() {
    private val userRepository by lazy { UserRepository() }
    private val notificationRepository by lazy { NotificationRepository() }

    var notifications by mutableStateOf<List<Notification>>(emptyList())
        private set
    var recipientNames by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    var statusMessage by mutableStateOf<String?>(null)
        private set

    /** Loads stored notifications after verifying the account's administrator role. */
    fun loadNotifications(uid: String) {
        statusMessage = null
        notifications = emptyList()
        recipientNames = emptyMap()
        launchCall {
            if (userRepository.get(uid)?.hasRole(UserRole.ADMIN) != true) {
                statusMessage = "Administrator access required."
                return@launchCall
            }
            notifications = notificationRepository.listAll()
            val recipientIds = notifications.mapNotNull { it.toUserId.takeIf(String::isNotBlank) }.toSet()
            if (recipientIds.isEmpty()) return@launchCall
            try {
                recipientNames = userRepository.listAll()
                    .filter { it.id in recipientIds && it.name.isNotBlank() }
                    .associate { it.id to it.name.trim() }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage = "Could not load recipient names. Showing user IDs."
            }
        }
    }
}
