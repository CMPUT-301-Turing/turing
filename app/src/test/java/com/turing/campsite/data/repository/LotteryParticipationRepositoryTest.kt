package com.turing.campsite.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.*
import com.turing.campsite.data.model.Lottery
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.*

/** Executes the transaction callback against mutable Firestore boundaries, including retry rebases. */
class LotteryParticipationRepositoryTest : FirestoreTestFixture("lotteries") {
    private val organizer = "K8n2mP4rT6vW0xY3zA5bC7dE9fG1"
    private val participant = "H2j4kL6mN8pQ0rS3tU5vW7xY9zA1"
    private val third = "B2c4dE6fG8hJ0kL3mN5pQ7rS9tU1"
    private var actor = participant
    private lateinit var current: Lottery
    private lateinit var tx: Transaction
    private val owners = mutableMapOf<String, String>()
    private val deletingSites = mutableSetOf<String>()
    private val blocked = mutableSetOf<String>()
    private var retry: (() -> Unit)? = null
    private var lastChanges: Map<String, Any?>? = null
    private var transactionFailure: Exception? = null
    private fun repository() = LotteryRepository({ actor }, { Timestamp(1500, 0) })

    @Before fun prepareParticipation() {
        current = Lottery(id = "id", ownerId = organizer, campsiteID = listOf("site-a1"), multi = true,
            registrationStart = Timestamp(1000, 0), registrationEnd = Timestamp(2000, 0),
            bookingStart = Timestamp(3000, 0), bookingEnd = Timestamp(4000, 0),
            status = "active", winnerCount = 3, name = "Shared")
        owners.putAll(mapOf("site-a1" to organizer, "site-a2" to organizer,
            "site-b1" to participant, "site-b2" to participant, "site-c1" to third))
        tx = mock(Transaction::class.java)
        val snapshot = mock(DocumentSnapshot::class.java)
        doReturn(true).`when`(snapshot).exists()
        doAnswer { current.copy() }.`when`(snapshot).toObject(Lottery::class.java)
        doAnswer { current.campsiteID }.`when`(snapshot).get("campsiteID")
        doAnswer { current.removingCampsiteIds }.`when`(snapshot).get("removingCampsiteIds")
        doReturn(snapshot).`when`(tx).get(doc)
        for (name in listOf("campsites", "users", "deletedUsers")) {
            val group = mock(CollectionReference::class.java)
            doReturn(group).`when`(db).collection(name)
            doAnswer { call ->
                val id = call.getArgument<String>(0)
                val reference = mock(DocumentReference::class.java)
                val data = mock(DocumentSnapshot::class.java)
                doAnswer { when(name) {
                    "campsites" -> id in owners
                    "users" -> id in listOf(organizer, participant, third)
                    else -> id in blocked
                } }.`when`(data).exists()
                doAnswer { owners[id] }.`when`(data).getString("ownerId")
                doAnswer { id in deletingSites }.`when`(data).contains("deletion")
                doReturn(listOf("OWNER")).`when`(data).get("roles")
                doReturn(data).`when`(tx).get(reference)
                doReturn(completed(data)).`when`(reference).get()
                reference
            }.`when`(group).document(anyString())
        }
        doAnswer { call ->
            @Suppress("UNCHECKED_CAST")
            lastChanges = call.getArgument<Map<String, Any?>>(1)
            null
        }.`when`(tx).update(eq(doc), anyMap<String, Any?>())
        doAnswer { call ->
            try {
                transactionFailure?.let { throw it }
                val action = call.getArgument<Transaction.Function<Lottery>>(0)
                var result = action.apply(tx)
                retry?.let { rebase ->
                    rebase()
                    lastChanges = null
                    clearInvocations(tx)
                    result = action.apply(tx)
                }
                completed(result)
            } catch (failure: Exception) { failed<Lottery>(failure) }
        }.`when`(db).runTransaction(any<Transaction.Function<Lottery>>() ?: Transaction.Function { current })
    }

    private fun assertMembership(result: Lottery, sites: List<String>, coowners: List<String>) {
        assertEquals(sites, result.campsiteID)
        assertEquals(organizer, result.ownerId)
        assertEquals(coowners, result.ownerList)
        assertEquals(setOf("campsiteID", "ownerList"), lastChanges!!.keys)
        assertEquals(current.status, result.status)
        assertEquals(current.winnerCount, result.winnerCount)
        val invocations = mockingDetails(tx).invocations
        val write = invocations.single { it.method.name == "update" }
        assertTrue(invocations.filter { it.method.name == "get" }.all { it.sequenceNumber < write.sequenceNumber })
        verify(doc, never()).set(anyPayload())
    }
    private suspend fun rejected(desired: List<String>) {
        try { repository().updateParticipation("id", participant, desired); fail("Expected invalid participation to fail") }
        catch (_: IllegalArgumentException) { }
        catch (_: IllegalStateException) { }
        assertNull(lastChanges)
    }

    @Test fun join_addsActorOnceAndKeepsOrganizerSite() = runBlocking<Unit> {
        assertMembership(repository().updateParticipation("id", participant, listOf("site-b1")),
            listOf("site-a1", "site-b1"), listOf(participant))
    }
    @Suppress("DEPRECATION")
    @Test fun legacyMultiEntryPoint_ignoresSuppliedOwnersAndPreservesUnseenSites() = runBlocking<Unit> {
        current = current.copy(campsiteID = listOf("site-a1", "site-c1"), ownerList = listOf(third))
        assertMembership(repository().updateMulti("id", listOf("site-a1", "site-b1"), listOf("forged-owner")),
            listOf("site-a1", "site-c1", "site-b1"), listOf(third, participant))
    }
    @Test fun addingSecondSite_doesNotDuplicateOwner() = runBlocking<Unit> {
        current = current.copy(campsiteID = listOf("site-a1", "site-b1"), ownerList = listOf(participant, participant))
        assertMembership(repository().updateParticipation("id", participant, listOf("site-b1", "site-b2")),
            listOf("site-a1", "site-b1", "site-b2"), listOf(participant))
    }
    @Test fun removingOneOfTwoSites_keepsMembership() = runBlocking<Unit> {
        current = current.copy(campsiteID = listOf("site-a1", "site-b1", "site-b2"), ownerList = listOf(participant))
        assertMembership(repository().updateParticipation("id", participant, listOf("site-b2")),
            listOf("site-a1", "site-b2"), listOf(participant))
    }
    @Test fun lastSiteWithdrawal_preservesUnseenThirdOwner() = runBlocking<Unit> {
        current = current.copy(campsiteID = listOf("site-a1", "site-b1", "site-c1"), ownerList = listOf(participant, third))
        assertMembership(repository().updateParticipation("id", participant, emptyList()),
            listOf("site-a1", "site-c1"), listOf(third))
    }
    @Test fun invalidSelectedSite_isRejectedWithoutWrite() = runBlocking<Unit> {
        rejected(listOf("site-a1"))
        rejected(listOf("missing-site"))
        deletingSites += "site-b1"
        rejected(listOf("site-b1"))
    }
    @Test fun blockedActorOrOrganizer_isRejectedWithoutWrite() = runBlocking<Unit> {
        blocked += participant; rejected(listOf("site-b1"))
        blocked.clear(); blocked += organizer; rejected(listOf("site-b1"))
    }
    @Test fun gateOrClosedOrSingleOwnerLottery_isRejected() = runBlocking<Unit> {
        current = current.copy(removingCampsiteIds = listOf("site-a1")); rejected(listOf("site-b1"))
        current = current.copy(removingCampsiteIds = emptyList(), status = "drawn"); rejected(listOf("site-b1"))
        current = current.copy(status = "active", multi = false); rejected(listOf("site-b1"))
    }
    @Test fun staleForm_rebasesOnNewestThirdOwnerAndDoesNotRestoreDeletedForeignLink() = runBlocking<Unit> {
        current = current.copy(campsiteID = listOf("site-a1", "site-b1"), ownerList = listOf(participant))
        retry = { current = current.copy(campsiteID = listOf("site-a1", "site-c1"), ownerList = listOf(third)) }
        assertMembership(repository().updateParticipation("id", participant, listOf("site-b2")),
            listOf("site-a1", "site-c1", "site-b2"), listOf(third, participant))
    }
    @Test fun transactionRetry_afterDeletionNeverRestoresDesiredDeletedSite() = runBlocking<Unit> {
        retry = { owners.remove("site-b1") }
        rejected(listOf("site-b1"))
    }
    @Test fun repeatedSave_isIdempotent() = runBlocking<Unit> {
        current = repository().updateParticipation("id", participant, listOf("site-b1"))
        clearInvocations(tx)
        assertMembership(repository().updateParticipation("id", participant, listOf("site-b1")),
            listOf("site-a1", "site-b1"), listOf(participant))
    }
    @Test fun organizerCannotWithdrawLastParticipatingSite() = runBlocking<Unit> {
        actor = organizer
        current = current.copy(campsiteID = listOf("site-a1", "site-b1"), ownerList = listOf(participant))
        try { repository().updateParticipation("id", organizer, emptyList()); fail("Expected organizer withdrawal rejection") }
        catch (_: IllegalStateException) { }
        assertNull(lastChanges)
    }
    @Test fun organizerEdit_preservesLatestCoownersStatusAndUnrelatedFields() = runBlocking<Unit> {
        actor = organizer
        val staleEdit = current.copy(campsiteID = listOf("site-a2"), name = "Updated", winnerCount = 7, status = "Closed")
        current = current.copy(campsiteID = listOf("site-a1", "site-c1"), ownerList = listOf(third), status = "drawn")
        val saved = repository().update(staleEdit)
        assertEquals(listOf("site-c1", "site-a2"), saved.campsiteID)
        assertEquals(listOf(third), saved.ownerList)
        assertEquals("drawn", saved.status)
        assertEquals(7, saved.winnerCount)
        assertEquals(current.bookingEnd, saved.bookingEnd)
        assertFalse(lastChanges!!.keys.any { it in listOf("status", "ownerId", "multi", "removingCampsiteIds", "waitlist") })
        verify(doc, never()).set(anyPayload())
    }
    @Test fun organizerEdit_transactionFailurePropagates() = runBlocking<Unit> {
        actor = organizer
        val failure = IllegalStateException("Network failed")
        transactionFailure = failure
        try { repository().update(current); fail("Expected transaction failure") }
        catch (actual: IllegalStateException) { assertSame(failure, actual) }
        assertNull(lastChanges)
    }
    @Test fun discovery_usesDedicatedMultiQueryAndFiltersUnavailableOrganizers() = runBlocking<Unit> {
        val query = mock(Query::class.java)
        doReturn(query).`when`(collection).whereEqualTo("multi", true)
        val closed = current.copy(status = "closed")
        val gated = current.copy(removingCampsiteIds = listOf("site-a1"))
        val blockedOwner = current.copy(ownerId = third)
        blocked += third
        doReturn(completed(snapshot(row(Lottery::class.java, current, "available"),
            row(Lottery::class.java, closed, "closed"), row(Lottery::class.java, gated, "gated"),
            row(Lottery::class.java, blockedOwner, "blocked")))).`when`(query).get()
        assertEquals(listOf("available"), repository().listMultiLotteries().map { it.id })
    }
}
