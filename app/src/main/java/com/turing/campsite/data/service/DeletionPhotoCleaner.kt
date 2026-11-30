package com.turing.campsite.data.service

import com.turing.campsite.data.repository.ImageStorage

/** Storage failures stop the cascade before its Firestore photo reference is removed. */
interface DeletionPhotoCleaner {
    suspend fun deleteProfile(uid: String, image: String)
    suspend fun deleteCampsite(ownerId: String, image: String)
}

object FirebaseDeletionPhotoCleaner : DeletionPhotoCleaner {
    override suspend fun deleteProfile(uid: String, image: String) =
        ImageStorage.deleteProfileForDeletion(uid, image)

    override suspend fun deleteCampsite(ownerId: String, image: String) =
        ImageStorage.deleteCampsiteForDeletion(ownerId, image)
}
