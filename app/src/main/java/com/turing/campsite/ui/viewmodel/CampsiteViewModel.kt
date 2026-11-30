/*
 * AI Assistance Disclosure
 *
 * Company: OpenAI
 * Tool: ChatGPT (GPT-6)
 * Date: 2026-11-25
 * Subject: Admin campsite deletion integration and result handling.
 *
 * Scope: AI-assisted integration of CampsiteDeletionService into the
 * CampsiteViewModel, including blocked-deletion feedback and UI state updates.
 */

package com.turing.campsite.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.turing.campsite.data.model.Campsite
import com.turing.campsite.data.model.Review
import com.turing.campsite.data.repository.CampsiteRepository
import com.turing.campsite.data.repository.ImageStorage
import com.turing.campsite.data.service.ReviewDeletionService
import com.turing.campsite.data.service.CampsiteDeletionResult
import com.turing.campsite.data.service.CampsiteDeletionService

/**
 * Holds campsite data for the owner, entrant and admin campsite screens.
 *
 * A list screen calls loadAll() or listByOwner() and reads campsites. A
 * details screen calls select() and reads selectedCampsite and reviews.
 *
 * @property campsites the list being shown
 * @property selectedCampsite the campsite opened in a details screen, or null
 * @property reviews the reviews of the selected campsite
 */
class CampsiteViewModel(
    private val repository: CampsiteRepository = CampsiteRepository(),
    deletionService: CampsiteDeletionService? = null,
    reviewDeletionService: ReviewDeletionService? = null
) : BaseViewModel() {

    // Create the default service only when deletion is requested. This lets
    // other ViewModel operations and existing tests avoid initializing the
    // additional Firestore repositories.
    private val campsiteDeletionService by lazy {
        deletionService ?: CampsiteDeletionService(campsiteRepository = repository)
    }

    private val reviewDeletionService by lazy {
        reviewDeletionService ?: ReviewDeletionService(campsites = repository)
    }

    var campsites by mutableStateOf<List<Campsite>>(emptyList())
        private set

    var ownerCampsites by mutableStateOf<List<Campsite>>(emptyList())
        private set

    var selectedCampsite by mutableStateOf<Campsite?>(null)
        private set

    var reviews by mutableStateOf<List<Review>>(emptyList())
        private set

    /**
     * Loads every campsite, for the entrant browse screen and the admin list.
     */
    fun loadAll() {
        launchCall {
            campsites = repository.listAll()
        }
    }

    /**
     * Loads the campsites that belong to one owner, for the owner home screen.
     *
     * @param ownerId the uid of the owner
     */
    fun listByOwner(ownerId: String?) {
        launchCall {
            ownerCampsites = repository.listByOwner(ownerId)
        }
    }

    /**
     * Loads one campsite and its reviews for a details screen.
     *
     * If no campsite has that id, selectedCampsite stays null and an error
     * message is set.
     *
     * @param campsiteId the Firestore document id of the campsite
     */
    fun select(campsiteId: String) {
        launchCall {
            val campsite = repository.get(campsiteId)
            selectedCampsite = campsite
            if (campsite == null) {
                reviews = emptyList()
                errorMessage = "Campsite not found"
            } else {
                reviews = repository.listReviews(campsiteId)
            }
        }
    }

    /**
     * Saves a new campsite and adds it to campsites.
     *
     * A campsite with a blank name is not saved and errorMessage is set instead.
     *
     * @param campsite the campsite to add; its id is filled in by the repository
     * @param onDone called after the campsite has been saved, for example to go back
     */
    fun add(campsite: Campsite, onDone: () -> Unit = {}) {
        if (campsite.name.isBlank()) {
            errorMessage = "Campsite needs a name"
            return
        }
        launchCall {
            val generatedId = repository.add(campsite)
            ownerCampsites = repository.listByOwner(campsite.ownerId)
            campsites = campsites + campsite
            onDone()
        }
    }

    /**
     * Saves changes to a campsite and replaces the old copy in campsites.
     *
     * @param campsite the edited campsite; its id must already be set
     */
    fun update(campsite: Campsite, onSuccess: () -> Unit = {}) {
        launchCall {
            val oldImage = loadedImage(campsite.id)
            repository.update(campsite)
            if (oldImage != campsite.imageUrl) ImageStorage.delete(oldImage)
            campsites = campsites.map { if (it.id == campsite.id) campsite else it }
            ownerCampsites = ownerCampsites.map { if (it.id == campsite.id) campsite else it }
            if (selectedCampsite?.id == campsite.id) selectedCampsite = campsite
            onSuccess()
        }
    }

    /**
     * Saves a new campsite photo, or removes it when image is empty, and
     * updates every loaded copy of that campsite.
     *
     * @param campsiteId the Firestore document id of the campsite
     * @param image the photo as a Base64 JPEG, or empty to remove it
     */
    fun setImage(campsiteId: String, image: String) {
        launchCall {
            val oldImage = loadedImage(campsiteId)
            repository.setImage(campsiteId, image)
            if (oldImage != image) ImageStorage.delete(oldImage)
            campsites = campsites.map { if (it.id == campsiteId) it.copy(imageUrl = image) else it }
            ownerCampsites = ownerCampsites.map { if (it.id == campsiteId) it.copy(imageUrl = image) else it }
            if (selectedCampsite?.id == campsiteId) {
                selectedCampsite = selectedCampsite?.copy(imageUrl = image)
            }
        }
    }

    /** The photo of a loaded campsite, so a replaced photo can be deleted from Storage. */
    private fun loadedImage(campsiteId: String): String =
        (listOfNotNull(selectedCampsite) + campsites + ownerCampsites)
            .firstOrNull { it.id == campsiteId }?.imageUrl.orEmpty()

    /**
     * Requests campsite deletion through the deletion service.
     *
     * A blocked deletion leaves all campsite state untouched and sets an
     * explanatory error message. A successful deletion updates the loaded lists
     * and clears the selected campsite and reviews, if applicable.
     *
     * @param campsiteId the Firestore document ID of the campsite
     */
    fun delete(campsiteId: String) {
        launchCall {
            when (campsiteDeletionService.delete(campsiteId)) {
                CampsiteDeletionResult.Deleted -> {
                    campsites = campsites.filterNot { it.id == campsiteId }
                    ownerCampsites = ownerCampsites.filterNot { it.id == campsiteId }
                    if (selectedCampsite?.id == campsiteId) {
                        selectedCampsite = null
                        reviews = emptyList()
                    }
                }
                CampsiteDeletionResult.BlockedByLottery -> {
                    errorMessage = "Cannot delete campsite while it has an active lottery or booking period."
                }
                CampsiteDeletionResult.BlockedByReservation -> {
                    errorMessage = "Cannot delete campsite while it has active reservations."
                }
            }
        }
    }

    /** Remove the entire submission, then refresh details and the shared browse list. */
    fun removeReview(campsiteId: String, reviewId: String) {
        if (isLoading) return
        launchCall {
            reviewDeletionService.delete(campsiteId, reviewId)
            val updated = repository.get(campsiteId)
            reviews = repository.listReviews(campsiteId)
            selectedCampsite = updated
            if (updated != null) {
                campsites = campsites.map { if (it.id == campsiteId) updated else it }
                ownerCampsites = ownerCampsites.map { if (it.id == campsiteId) updated else it }
            }
        }
    }

    /**
     * Adds a review, then reloads the campsite so the new rating shows.
     *
     * @param campsiteId the Firestore document id of the campsite
     * @param review the review to add
     */
    fun addReview(campsiteId: String, review: Review) {
        launchCall {
            repository.addReview(campsiteId, review)
            selectedCampsite = repository.get(campsiteId)
            reviews = repository.listReviews(campsiteId)
        }
    }

    fun loadByIds(campsiteIds: List<String>){
        launchCall {
            campsites = campsiteIds.distinct()
                .mapNotNull { id ->
                    repository.get(id)
                }
        }
    }
}