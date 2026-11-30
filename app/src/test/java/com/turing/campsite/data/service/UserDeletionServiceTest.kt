package com.turing.campsite.data.service

import com.turing.campsite.data.model.User
import com.turing.campsite.data.repository.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.mockito.Mockito.*

class UserDeletionServiceTest {
    @Test fun ownerListIsReconciledAgainBeforeProfileFinalization() = runBlocking<Unit> {
        val users = mock(UserRepository::class.java)
        val lotteries = mock(LotteryRepository::class.java)
        val photos = mock(DeletionPhotoCleaner::class.java)
        val target = User(id = "user")
        val plan = UserDeletionPlan(lotteryIds = listOf("shared"))
        val pending = UserDeletionState("DELETING", false, plan)
        doReturn(target).`when`(users).getForDeletion("user")
        doReturn(pending).`when`(users).deletionState("user")
        doReturn(pending).`when`(users).beginDeletion("user", false)
        doReturn(UserLotteryInfo("shared", "other", listOf("user", "other"), emptyList(), emptyList()))
            .`when`(lotteries).userDeletionInfo("shared")
        val service = UserDeletionService(
            users = users, lotteries = lotteries,
            campsites = mock(CampsiteRepository::class.java),
            reservations = mock(ReservationRepository::class.java),
            messages = mock(MessageRepository::class.java),
            notifications = mock(NotificationRepository::class.java),
            notifier = mock(UserRemovalNotifier::class.java),
            photos = photos, signedInUid = { "user" }
        )

        assertEquals(UserDeletionResult.ProfileRemoved, service.delete("user"))

        val order = inOrder(lotteries, photos, users)
        order.verify(lotteries).removeUserOwnership("shared", "user", null)
        order.verify(photos).deleteProfile("user", target.profileImage)
        order.verify(lotteries).removeUserOwnership("shared", "user", null)
        order.verify(users).finishDeletion("user")
    }

    @Test fun photoFailure_keepsProfileAndRetryFinishesAfterPhotoCleanup() = runBlocking<Unit> {
        val users = mock(UserRepository::class.java)
        val photos = mock(DeletionPhotoCleaner::class.java)
        val target = User(id = "user", profileImage = "https://firebasestorage.googleapis.com/photo")
        val pending = UserDeletionState("DELETING", false, UserDeletionPlan())
        doReturn(target).`when`(users).getForDeletion("user")
        doReturn(pending).`when`(users).deletionState("user")
        doReturn(pending).`when`(users).beginDeletion("user", false)
        doThrow(IllegalStateException("Storage unavailable")).doReturn(Unit)
            .`when`(photos).deleteProfile("user", target.profileImage)
        val service = UserDeletionService(
            users = users,
            campsites = mock(CampsiteRepository::class.java),
            lotteries = mock(LotteryRepository::class.java),
            reservations = mock(ReservationRepository::class.java),
            messages = mock(MessageRepository::class.java),
            notifications = mock(NotificationRepository::class.java),
            campsiteDeletion = mock(CampsiteDeletionService::class.java),
            notifier = mock(UserRemovalNotifier::class.java),
            photos = photos,
            signedInUid = { "user" }
        )
        try {
            service.delete("user")
            fail("Expected retryable cleanup failure")
        } catch (failure: IllegalStateException) {
            assertEquals("Storage unavailable", failure.cause?.message)
        }
        verify(users, never()).finishDeletion("user")
        assertEquals(UserDeletionResult.ProfileRemoved, service.delete("user"))
        val ordered = inOrder(photos, users)
        ordered.verify(photos, times(2)).deleteProfile("user", target.profileImage)
        ordered.verify(users).finishDeletion("user")
    }
}
