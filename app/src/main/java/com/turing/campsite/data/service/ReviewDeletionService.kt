/* AI Assistance Disclosure: OpenAI, ChatGPT (GPT-6), 2026-11-28.
 * Scope: Authorize admin removal of complete review/rating documents (#109, #110).
 */
package com.turing.campsite.data.service

import com.google.firebase.auth.FirebaseAuth
import com.turing.campsite.data.model.UserRole
import com.turing.campsite.data.repository.CampsiteRepository
import com.turing.campsite.data.repository.UserRepository

class ReviewDeletionService(
    private val campsites: CampsiteRepository = CampsiteRepository(),
    private val users: UserRepository = UserRepository(),
    private val signedInUid: () -> String? = { FirebaseAuth.getInstance().currentUser?.uid }
) {
    suspend fun delete(campsiteId: String, reviewId: String) {
        require(campsiteId.isNotBlank() && reviewId.isNotBlank()) { "Campsite and review IDs are required" }
        val uid = signedInUid() ?: throw SecurityException("Sign in to remove reviews")
        if (users.deletionState(uid) != null || users.getForDeletion(uid)?.hasRole(UserRole.ADMIN) != true) {
            throw SecurityException("Only an active administrator can remove reviews")
        }
        campsites.deleteReview(campsiteId, reviewId)
    }
}
