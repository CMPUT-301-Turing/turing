package com.turing.campsite.data.repository

import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.StorageReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.MockedStatic
import org.mockito.Mockito.*

class ImageStorageTest {
    private val storage = mock(FirebaseStorage::class.java)
    private val reference = mock(StorageReference::class.java)
    private val metadata = mock(StorageMetadata::class.java)
    private lateinit var singleton: MockedStatic<FirebaseStorage>
    private val image = "https://firebasestorage.googleapis.com/v0/b/bucket/o/photo"

    @Before fun setUp() {
        singleton = mockStatic(FirebaseStorage::class.java)
        singleton.`when`<FirebaseStorage> { FirebaseStorage.getInstance() }.thenReturn(storage)
        doReturn(reference).`when`(storage).getReferenceFromUrl(image)
        doReturn("/images/campsites/photo.jpg").`when`(reference).path
        doReturn("owner").`when`(metadata).getCustomMetadata("ownerId")
        doReturn(completed(metadata)).`when`(reference).metadata
        doReturn(completed<Void?>(null)).`when`(reference).delete()
    }

    @After fun tearDown() { singleton.close() }

    @Test fun ownedCampsitePhoto_isDeleted() = runBlocking<Unit> {
        ImageStorage.deleteCampsiteForDeletion("owner", image)
        verify(reference).delete()
    }

    @Test fun ownedProfilePhoto_isDeleted() = runBlocking<Unit> {
        doReturn("/images/profiles/owner/photo.jpg").`when`(reference).path
        ImageStorage.deleteProfileForDeletion("owner", image)
        verify(reference).delete()
    }

    @Test fun legacyPhotos_doNotUseStorage() = runBlocking<Unit> {
        for (value in listOf("", "base64photo", "https://example.com/photo")) {
            ImageStorage.deleteCampsiteForDeletion("owner", value)
        }
        verifyNoInteractions(storage)
    }

    @Test fun copiedPhotoFromAnotherOwner_isNotDeleted() = runBlocking<Unit> {
        doReturn("someone-else").`when`(metadata).getCustomMetadata("ownerId")
        ImageStorage.deleteCampsiteForDeletion("owner", image)
        verify(reference, never()).delete()
    }

    @Test fun wrongPhotoFolder_isNotDeleted() = runBlocking<Unit> {
        ImageStorage.deleteProfileForDeletion("owner", image)
        verify(reference, never()).delete()
    }

    @Test fun missingPhoto_isAlreadyClean() = runBlocking<Unit> {
        val missing = mock(StorageException::class.java)
        doReturn(StorageException.ERROR_OBJECT_NOT_FOUND).`when`(missing).errorCode
        doReturn(failed<StorageMetadata>(missing)).`when`(reference).metadata
        ImageStorage.deleteCampsiteForDeletion("owner", image)
        verify(reference, never()).delete()
    }

    @Test fun deletionFailure_isPropagated() = runBlocking<Unit> {
        val denied = mock(StorageException::class.java)
        doReturn(StorageException.ERROR_NOT_AUTHORIZED).`when`(denied).errorCode
        doReturn(failed<Void>(denied)).`when`(reference).delete()
        try {
            ImageStorage.deleteCampsiteForDeletion("owner", image)
            fail("Expected Storage failure")
        } catch (actual: StorageException) { assertSame(denied, actual) }
    }

    @Test fun cancellation_isPropagated() = runBlocking<Unit> {
        val cancelled = CancellationException("cancelled")
        doReturn(failed<StorageMetadata>(cancelled)).`when`(reference).metadata
        try {
            ImageStorage.deleteCampsiteForDeletion("owner", image)
            fail("Expected cancellation")
        } catch (actual: CancellationException) { assertSame(cancelled, actual) }
    }
}
