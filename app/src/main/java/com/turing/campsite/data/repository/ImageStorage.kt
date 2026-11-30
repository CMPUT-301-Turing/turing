/*References: https://firebase.google.com/docs/storage/android/upload-files
 *             https://firebase.google.com/docs/storage/android/delete-files
 */
package com.turing.campsite.data.repository

import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.StorageException
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Uploads and deletes photos in Firebase Storage.
 *
 * Users and campsites keep only the photo's download link. Older photos were
 * saved as Base64 text instead; those are left alone here.
 */
object ImageStorage {

    private const val STORAGE_HOST = "https://firebasestorage.googleapis.com/"

    /**
     * @return true if image is a link to a photo in Firebase Storage
     */
    fun isStored(image: String): Boolean = image.startsWith(STORAGE_HOST)

    /**
     * Uploads a profile photo for the signed in user.
     *
     * This waits for the upload, so call it off the main thread.
     *
     * @return the download link, or null if nobody is signed in
     */
    fun uploadProfilePhoto(jpeg: ByteArray): String? {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return null
        return upload("images/profiles/$uid", jpeg, uid)
    }

    /**
     * Uploads a campsite photo for the signed in owner.
     *
     * This waits for the upload, so call it off the main thread.
     *
     * @return the download link, or null if nobody is signed in
     */
    fun uploadCampsitePhoto(jpeg: ByteArray): String? {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return null
        return upload("images/campsites", jpeg, uid)
    }

    private fun upload(folder: String, jpeg: ByteArray, uid: String): String {
        val file = FirebaseStorage.getInstance().reference.child("$folder/${UUID.randomUUID()}.jpg")
        // The uploader is kept on the file so the Storage rules can let them delete it later
        val metadata = StorageMetadata.Builder()
            .setContentType("image/jpeg")
            .setCustomMetadata("ownerId", uid)
            .build()
        Tasks.await(file.putBytes(jpeg, metadata))
        return Tasks.await(file.downloadUrl).toString()
    }

    /**
     * Deletes a photo from Storage once nothing points to it any more.
     *
     * Old Base64 photos and empty values are skipped. A failed delete is only
     * logged, since the photo is already gone from the user or campsite.
     */
    suspend fun delete(image: String) {
        if (!isStored(image)) return
        runCatching { FirebaseStorage.getInstance().getReferenceFromUrl(image).delete().await() }
            .onFailure { Log.w("ImageStorage", "Could not delete an old photo", it) }
    }

    suspend fun deleteProfileForDeletion(uid: String, image: String) {
        deleteOwnedForDeletion(image, uid, "images/profiles/$uid/")
    }

    suspend fun deleteCampsiteForDeletion(ownerId: String, image: String) {
        deleteOwnedForDeletion(image, ownerId, "images/campsites/")
    }

    /** Keep the Firestore reference until deletion succeeds; missing files make retries safe. */
    private suspend fun deleteOwnedForDeletion(image: String, ownerId: String, prefix: String) {
        if (!isStored(image)) return
        val reference = try {
            FirebaseStorage.getInstance().getReferenceFromUrl(image)
        } catch (_: IllegalArgumentException) {
            // An external or malformed link does not identify an upload in this bucket.
            return
        }
        if (!reference.path.trimStart('/').startsWith(prefix)) return
        try {
            val metadata = reference.metadata.await()
            // A copied URL must never authorize deleting another person's upload.
            if (metadata.getCustomMetadata("ownerId") != ownerId) return
            reference.delete().await()
        } catch (failure: StorageException) {
            if (failure.errorCode != StorageException.ERROR_OBJECT_NOT_FOUND) throw failure
        }
    }
}
