/* AI Assistance Disclosure: Anthropic, Claude (Opus 5.5), 2026-11-28.
 * Scope: Profile photo add, change and remove (US 01.08.02).
 * References: https://developer.android.com/training/data-storage/shared/photopicker
 *             https://firebase.google.com/docs/firestore/quotas
 */
package com.turing.campsite.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.turing.campsite.data.model.User
import com.turing.campsite.data.repository.ImageStorage
import com.turing.campsite.data.repository.UserRepository
import com.turing.campsite.data.service.UserDeletionService
import kotlinx.coroutines.CancellationException

/**
 * Holds user data for the profile screens and the admin profile list.
 *
 * Screens read user and users, and call the functions here instead of using
 * UserRepository directly.
 *
 * @property user the user whose profile is being shown, or null before load()
 * @property users every user, filled by loadAll() for the admin screens
 */
class UserViewModel(
    private val repository: UserRepository = UserRepository(),
    deletionService: UserDeletionService? = null
) : BaseViewModel() {
    private val deletionService by lazy { deletionService ?: UserDeletionService(users = repository) }

    var user by mutableStateOf<User?>(null)
        private set

    var users by mutableStateOf<List<User>>(emptyList())
        private set

    var displayNames by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    /**
     * Loads one user's profile into user.
     *
     * @param uid the uid of the user to load
     */
    fun load(uid: String) {
        launchCall {
            user = repository.get(uid)
        }
    }

    /** Loads names for the supplied IDs without reading unrelated profiles. */
    suspend fun loadDisplayNames(uids: Set<String>) {
        displayNames = emptyMap()
        displayNames = buildMap {
            for (uid in uids) {
                val name = try {
                    repository.get(uid)?.name?.trim()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                if (!name.isNullOrEmpty()) put(uid, name)
            }
        }
    }

    /**
     * Creates or replaces a user document and shows it as the current user.
     *
     * @param newUser the user to save; its id must already be set to the uid
     */
    fun save(newUser: User) {
        launchCall {
            repository.save(newUser)
            user = newUser
        }
    }

    /**
     * Updates the profile fields of a user.
     *
     * @param uid the uid of the user to update
     * @param name the new display name
     * @param email the new contact email
     * @param phone the new contact phone number
     * @param onSaved called after the update has been saved, not called if it fails
     */
    fun updateProfile(
        uid: String,
        name: String,
        email: String,
        phone: String,
        onSaved: () -> Unit = {}
    ) {
        launchCall {
            repository.updateProfile(uid, name, email, phone)
            user = user?.copy(name = name, email = email, phone = phone)
            onSaved()
        }
    }

    /**
     * Turns notifications on or off for a user.
     *
     * @param uid the uid of the user to update
     * @param enabled true to receive notifications, false to opt out
     */
    fun setNotificationsEnabled(uid: String, enabled: Boolean) {
        launchCall {
            repository.setNotificationsEnabled(uid, enabled)
            user = user?.copy(notificationsEnabled = enabled)
        }
    }

    /**
     * Saves a new profile photo, or removes it when image is empty.
     *
     * @param uid the uid of the user to update
     * @param image the photo as a Base64 JPEG, or empty to remove it
     */
    fun setProfileImage(uid: String, image: String) {
        launchCall {
            // The old photo is deleted from Storage once nothing points to it
            val oldImage = (listOfNotNull(user) + users).firstOrNull { it.id == uid }?.profileImage.orEmpty()
            repository.setProfileImage(uid, image)
            if (oldImage != image) ImageStorage.delete(oldImage)
            if (user?.id == uid) user = user?.copy(profileImage = image)
            users = users.map { if (it.id == uid) it.copy(profileImage = image) else it }
        }
    }

    /**
     * Loads every user into users, for the admin screens.
     */
    fun loadAll() {
        launchCall {
            users = repository.listAll()
        }
    }

    /**
     * Deletes a user and removes them from users.
     *
     * @param uid the uid of the user to delete
     */
    fun delete(uid: String) {
        launchCall {
            deletionService.delete(uid)
            users = users.filter { it.id != uid }
            if (user?.id == uid) user = null
        }
    }
}
