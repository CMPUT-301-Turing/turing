/* AI Assistance Disclosure: OpenAI, ChatGPT (GPT-6), 2026-11-26.
 * Scope: Campsite cascade integration and required ownerId compatibility updates.
 */
package com.turing.campsite.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.*
import com.turing.campsite.data.model.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.*

/**
 * Tests [LotteryRepository] against mocked Firebase boundaries.
 *
 * Covers local mapping, branching and error behavior; does not verify live persistence or security rules.
 */
class LotteryRepositoryTest : FirestoreTestFixture("lotteries") {

    private val ownerUid = "K8n2mP4rT6vW0xY3zA5bC7dE9fG1"
    private val coownerUid = "H2j4kL6mN8pQ0rS3tU5vW7xY9zA1"
    private val thirdUid = "B2c4dE6fG8hJ0kL3mN5pQ7rS9tU1"

    private fun removalTransaction(
        sites: List<String>, owners: Map<String, String?>,
        organizer: String = ownerUid, ownerList: List<String> = listOf(coownerUid),
        gates: List<String> = listOf("campsite-to-remove"), blocked: Set<String> = emptySet()
    ): Transaction {
        val tx = mock(Transaction::class.java)
        val lottery = mock(DocumentSnapshot::class.java)
        doReturn(true).`when`(lottery).exists()
        doReturn(sites).`when`(lottery).get("campsiteID")
        doReturn(gates).`when`(lottery).get("removingCampsiteIds")
        doReturn(organizer).`when`(lottery).getString("ownerId")
        doReturn(ownerList).`when`(lottery).get("ownerList")
        doReturn(lottery).`when`(tx).get(doc)
        for ((name, values) in listOf("campsites" to owners, "deletedUsers" to
                (owners.values.filterNotNull() + organizer).associateWith { it })) {
            val group = mock(CollectionReference::class.java)
            doReturn(group).`when`(db).collection(name)
            for ((id, owner) in values) {
                val ref = mock(DocumentReference::class.java)
                val data = mock(DocumentSnapshot::class.java)
                doReturn(ref).`when`(group).document(id)
                doReturn(data).`when`(tx).get(ref)
                doReturn(if (name == "deletedUsers") id in blocked else owner != null).`when`(data).exists()
                doReturn(owner).`when`(data).getString("ownerId")
                if (name == "deletedUsers" && id in blocked) {
                    doReturn("DELETING").`when`(data).getString("status")
                    doReturn(true).`when`(data).getBoolean("planCaptured")
                    doReturn(listOf("id")).`when`(data).get("lotteryIds")
                }
            }
        }
        doAnswer { call ->
            try { completed(call.getArgument<Transaction.Function<Any>>(0).apply(tx)) }
            catch (failure: Exception) { failed<Any>(failure) }
        }.`when`(db).runTransaction(any<Transaction.Function<Any>>() ?: Transaction.Function { Unit })
        return tx
    }

    private fun assertRetained(tx: Transaction, sites: List<String>, organizer: String, owners: List<String>, gates: List<String> = emptyList()) {
        verify(tx).update(doc, mapOf("campsiteID" to sites, "ownerId" to organizer,
            "ownerList" to owners, "removingCampsiteIds" to gates))
        val calls = mockingDetails(tx).invocations
        val write = calls.single { it.method.name == "update" }
        assertTrue(calls.filter { it.method.name == "get" }.all { it.sequenceNumber < write.sequenceNumber })
    }

    @Test fun removeCampsite_lastCoownerSite_cleansLegacyOwnersAndPreservesOtherGate() = runBlocking<Unit> {
        val tx = removalTransaction(listOf("campsite-to-remove", "survivor", "third-site"),
            mapOf("survivor" to ownerUid, "third-site" to thirdUid),
            ownerList = listOf(ownerUid, coownerUid, thirdUid, thirdUid),
            gates = listOf("campsite-to-remove", "third-site"))
        assertEquals(CampsiteLotteryRemoval.RETAINED, LotteryRepository().removeCampsite("id", "campsite-to-remove"))
        assertRetained(tx, listOf("survivor", "third-site"), ownerUid, listOf(thirdUid), listOf("third-site"))
    }

    @Test fun removeCampsite_ownerHasAnotherSite_keepsOrganizerAndCoowners() = runBlocking<Unit> {
        val tx = removalTransaction(listOf("campsite-to-remove", "survivor", "coowner-site"),
            mapOf("survivor" to ownerUid, "coowner-site" to coownerUid))
        assertEquals(CampsiteLotteryRemoval.RETAINED, LotteryRepository().removeCampsite("id", "campsite-to-remove"))
        assertRetained(tx, listOf("survivor", "coowner-site"), ownerUid, listOf(coownerUid))
    }

    @Test fun removeCampsite_lastOrganizerSite_promotesFirstSurvivingOwner() = runBlocking<Unit> {
        val tx = removalTransaction(listOf("campsite-to-remove", "survivor", "third-site"),
            mapOf("survivor" to coownerUid, "third-site" to thirdUid), ownerList = listOf(thirdUid, coownerUid))
        assertEquals(CampsiteLotteryRemoval.RETAINED, LotteryRepository().removeCampsite("id", "campsite-to-remove"))
        assertRetained(tx, listOf("survivor", "third-site"), coownerUid, listOf(thirdUid))
    }

    @Test fun removeCampsite_coownerHasAnotherSite_keepsThemInOwnerList() = runBlocking<Unit> {
        val tx = removalTransaction(listOf("campsite-to-remove", "survivor", "coowner-site"),
            mapOf("survivor" to ownerUid, "coowner-site" to coownerUid))
        assertEquals(CampsiteLotteryRemoval.RETAINED, LotteryRepository().removeCampsite("id", "campsite-to-remove"))
        assertRetained(tx, listOf("survivor", "coowner-site"), ownerUid, listOf(coownerUid))
    }

    @Test fun removeCampsite_blockedSuccessor_usesNextSurvivingOwner() = runBlocking<Unit> {
        val tx = removalTransaction(listOf("campsite-to-remove", "survivor", "third-site"),
            mapOf("survivor" to coownerUid, "third-site" to thirdUid),
            ownerList = listOf(coownerUid, thirdUid), blocked = setOf(coownerUid))
        assertEquals(CampsiteLotteryRemoval.RETAINED, LotteryRepository().removeCampsite("id", "campsite-to-remove"))
        assertRetained(tx, listOf("survivor", "third-site"), thirdUid, emptyList())
    }

    @Test fun removeCampsite_profileCleanup_doesNotRestoreDeletingCoowner() = runBlocking<Unit> {
        val tx = removalTransaction(listOf("campsite-to-remove", "another-deleting-site", "survivor"),
            mapOf("another-deleting-site" to coownerUid, "survivor" to ownerUid),
            ownerList = emptyList(), blocked = setOf(coownerUid))
        assertEquals(CampsiteLotteryRemoval.RETAINED, LotteryRepository().removeCampsite("id", "campsite-to-remove"))
        assertRetained(tx, listOf("another-deleting-site", "survivor"), ownerUid, emptyList())
    }

    @Test fun removeCampsite_allOwnedSitesProfileCleanup_keepsBlockedOrganizerUntilLastSite() = runBlocking<Unit> {
        val tx = removalTransaction(listOf("campsite-to-remove", "survivor"),
            mapOf("survivor" to ownerUid), ownerList = emptyList(), blocked = setOf(ownerUid))
        assertEquals(CampsiteLotteryRemoval.RETAINED, LotteryRepository().removeCampsite("id", "campsite-to-remove"))
        assertRetained(tx, listOf("survivor"), ownerUid, emptyList())
    }

    @Test fun removeCampsite_lastSite_leavesLastLinkAndGateForEntryCleanup() = runBlocking<Unit> {
        val tx = removalTransaction(listOf("campsite-to-remove"), emptyMap())
        assertEquals(CampsiteLotteryRemoval.DELETE_LOTTERY, LotteryRepository().removeCampsite("id", "campsite-to-remove"))
        verify(tx, never()).update(eq(doc), anyMap<String, Any>())
        verify(tx, never()).delete(any(DocumentReference::class.java))
    }

    @Test fun removeCampsite_alreadyDetached_doesNotWrite() = runBlocking<Unit> {
        val tx = removalTransaction(listOf("survivor"), emptyMap())
        assertEquals(CampsiteLotteryRemoval.ALREADY_REMOVED, LotteryRepository().removeCampsite("id", "campsite-to-remove"))
        verify(tx, never()).update(eq(doc), anyMap<String, Any>())
    }

    @Test fun removeCampsite_missingSiteOrIncompleteOwnership_failsBeforeWriting() = runBlocking<Unit> {
        for (owner in listOf(null, "", thirdUid)) {
            val tx = removalTransaction(listOf("campsite-to-remove", "survivor"), mapOf("survivor" to owner))
            try {
                LotteryRepository().removeCampsite("id", "campsite-to-remove")
                fail("Expected incomplete survivor metadata to prevent detachment")
            } catch (_: IllegalStateException) { }
            verify(tx, never()).update(eq(doc), anyMap<String, Any>())
        }
    }

    private fun ownershipTransaction(owner: String, owners: List<String>, exists: Boolean = true): Transaction {
        val transaction = mock(Transaction::class.java)
        val snapshot = mock(DocumentSnapshot::class.java)
        doReturn(exists).`when`(snapshot).exists()
        doReturn(owner).`when`(snapshot).getString("ownerId")
        doReturn(owners).`when`(snapshot).get("ownerList")
        doReturn(snapshot).`when`(transaction).get(doc)
        doAnswer { call ->
            val action = call.getArgument<Transaction.Function<Unit>>(0)
            completed(action.apply(transaction))
        }.`when`(db).runTransaction(any<Transaction.Function<Unit>>() ?: Transaction.Function { Unit })
        return transaction
    }

    @Test fun ownerDeletion_removesEveryOccurrenceAndPreservesOtherOwners() = runBlocking<Unit> {
        val tx = ownershipTransaction("organizer", listOf("departing", "other", "departing"))
        LotteryRepository().removeUserOwnership("id", "departing", null)
        verify(tx).update(doc, mapOf("ownerList" to listOf("other")))
    }

    @Test fun organizerDeletion_transfersOrganizerAndRemovesOldOwnerListEntry() = runBlocking<Unit> {
        val tx = ownershipTransaction("departing", listOf("departing", "successor", "other"))
        LotteryRepository().removeUserOwnership("id", "departing", "successor")
        verify(tx).update(doc, mapOf("ownerId" to "successor", "ownerList" to listOf("successor", "other")))
    }

    @Test fun ownerDeletion_alreadyCleanOrDeletedLotteryDoesNotWrite() = runBlocking<Unit> {
        val tx = ownershipTransaction("other", listOf("other"))
        LotteryRepository().removeUserOwnership("id", "departing", null)
        verify(tx, never()).update(eq(doc), anyMap<String, Any>())
        val missing = ownershipTransaction("other", emptyList(), exists = false)
        LotteryRepository().removeUserOwnership("id", "departing", null)
        verify(missing, never()).update(eq(doc), anyMap<String, Any>())
    }

    /**
     * Given a mapped document with a stale model ID, expects the returned object to use the snapshot ID.
     */
    @Test fun getRestoresDocumentId() = runBlocking<Unit> {
        val value = Lottery(id = "stale")
        doReturn(completed(row(Lottery::class.java, value, "canonical"))).`when`(doc).get()
        val result = LotteryRepository().getLottery("id")
        assertSame(value, result)
        assertEquals("canonical", result!!.id)
    }
    /**
     * Given a snapshot that cannot map to a model, expects a null result.
     */
    @Test fun getMissingDocumentReturnsNull() = runBlocking<Unit> {
        doReturn(completed(row(Lottery::class.java, null))).`when`(doc).get()
        assertNull(LotteryRepository().getLottery("id"))
    }
    /**
     * Given a failed document read, expects the same exception to reach the caller.
     */
    @Test fun getPropagatesFailure() = runBlocking<Unit> {
        val failure = IllegalStateException("read failed")
        doReturn(failed<DocumentSnapshot>(failure)).`when`(doc).get()
        try { LotteryRepository().getLottery("id"); fail("Expected read failure") }
        catch (actual: IllegalStateException) { assertSame(failure, actual) }
    }

    /**
     * Given a successful write, expects the generated document ID on the input model and as the return value.
     */
    @Test fun addAssignsAndReturnsGeneratedId() = runBlocking<Unit> {
        val value = Lottery(id = "previous")
        assertEquals("generated", LotteryRepository().add(value))
        assertEquals("generated", value.id)
        verify(generatedDoc).set(value)
        verify(collection).document()
        verify(collection, never()).document(anyString())
        verify(doc, never()).set(anyPayload())
    }
    /**
     * Given a failed write, expects the same exception without promising when the input ID changes.
     */
    @Test fun addPropagatesWriteFailure() = runBlocking<Unit> {
        val value = Lottery()
        val failure = IllegalStateException("write failed")
        doReturn(failed<Void>(failure)).`when`(generatedDoc).set(value)
        try { LotteryRepository().add(value); fail("Expected write failure") }
        catch (actual: IllegalStateException) { assertSame(failure, actual) }
    }

    /**
     * Given mapped and unmappable results from the open-lotteries query, expects only mapped records with snapshot IDs.
     */
    @Test fun listOpenMapsIdsAndSkipsNullObjects() = runBlocking<Unit> {
        val query = mock(Query::class.java)
        doReturn(query).`when`(collection).whereEqualTo("status", "Active")
        val value = Lottery(id = "stale")
        doReturn(completed(snapshot(row(Lottery::class.java, null), row(Lottery::class.java, value, "canonical")))).`when`(query).get()
        val result = LotteryRepository().listOpen()
        assertEquals(listOf(value), result)
        assertEquals("canonical", result.single().id)
    }
    /**
     * Given no results from the open-lotteries query, expects an empty list.
     */
    @Test fun listOpenReturnsEmptyList() = runBlocking<Unit> {
        val query = mock(Query::class.java)
        doReturn(query).`when`(collection).whereEqualTo("status", "Active")
        doReturn(completed(snapshot())).`when`(query).get()
        assertTrue(LotteryRepository().listOpen().isEmpty())
    }
    /**
     * Given failure of the open-lotteries query, expects the same exception to propagate.
     */
    @Test fun listOpenPropagatesQueryFailure() = runBlocking<Unit> {
        val query = mock(Query::class.java)
        doReturn(query).`when`(collection).whereEqualTo("status", "Active")
        val failure = IllegalStateException("query failed")
        doReturn(failed<QuerySnapshot>(failure)).`when`(query).get()
        try { LotteryRepository().listOpen(); fail("Expected query failure") }
        catch (actual: IllegalStateException) { assertSame(failure, actual) }
    }

    /**
     * Given mapped and unmappable results from the owner-filtered query, expects only mapped records with snapshot IDs.
     */
    @Test fun listByOwnerMapsIdsAndSkipsNullObjects() = runBlocking<Unit> {
        val query = mock(Query::class.java)
        val ownerId = mock(DocumentReference::class.java)
        doReturn("owner-1").`when`(ownerId).id
        doReturn(query).`when`(collection).whereEqualTo("ownerId", "owner-1")
        val value = Lottery(id = "stale")
        doReturn(completed(snapshot(row(Lottery::class.java, null), row(Lottery::class.java, value, "canonical")))).`when`(query).get()
        val result = LotteryRepository().listByOwner(ownerId)
        assertEquals(listOf(value), result)
        assertEquals("canonical", result.single().id)
    }
    /**
     * Given no results from the owner-filtered query, expects an empty list.
     */
    @Test fun listByOwnerReturnsEmptyList() = runBlocking<Unit> {
        val query = mock(Query::class.java)
        val ownerId = mock(DocumentReference::class.java)
        doReturn("owner-1").`when`(ownerId).id
        doReturn(query).`when`(collection).whereEqualTo("ownerId", "owner-1")
        doReturn(completed(snapshot())).`when`(query).get()
        assertTrue(LotteryRepository().listByOwner(ownerId).isEmpty())
    }
    /**
     * Given failure of the owner-filtered query, expects the same exception to propagate.
     */
    @Test fun listByOwnerPropagatesQueryFailure() = runBlocking<Unit> {
        val query = mock(Query::class.java)
        val ownerId = mock(DocumentReference::class.java)
        doReturn("owner-1").`when`(ownerId).id
        doReturn(query).`when`(collection).whereEqualTo("ownerId", "owner-1")
        val failure = IllegalStateException("query failed")
        doReturn(failed<QuerySnapshot>(failure)).`when`(query).get()
        try { LotteryRepository().listByOwner(ownerId); fail("Expected query failure") }
        catch (actual: IllegalStateException) { assertSame(failure, actual) }
    }

    /**
     * Given an existing model ID, expects a full document set using that model.
     */
    @Test fun updateReplacesDocument() = runBlocking<Unit> {
        val value = Lottery(id = "id")
        LotteryRepository().update(value)
        verify(doc).set(value)
    }
    /**
     * Given a failed replacement write, expects the same exception to propagate.
     */
    @Test fun updatePropagatesFailure() = runBlocking<Unit> {
        val value = Lottery(id = "id")
        val failure = IllegalStateException("write failed")
        doReturn(failed<Void>(failure)).`when`(doc).set(value)
        try { LotteryRepository().update(value); fail("Expected write failure") }
        catch (actual: IllegalStateException) { assertSame(failure, actual) }
    }

    /**
     * For each status, expects an update of the status field using its name in lower case.
     */
    @Test fun setStatusWritesEveryStatusInLowerCase() = runBlocking<Unit> {
        for (status in LotteryStatus.values()) {
            val stored = status.name.lowercase()
            doReturn(completed<Void?>(null)).`when`(doc).update("status", stored)
            LotteryRepository().setStatus("id", status.name)
            verify(doc).update("status", stored)
        }
    }
    /**
     * Given a failed status update, expects the same exception to propagate.
     */
    @Test fun setStatusPropagatesFailure() = runBlocking<Unit> {
        val status = "active"
        val failure = IllegalStateException("update failed")
        doReturn(failed<Void>(failure)).`when`(doc).update("status", status)
        try { LotteryRepository().setStatus("id", status); fail("Expected update failure") }
        catch (actual: IllegalStateException) { assertSame(failure, actual) }
    }

    /** Stubs the current lottery document’s entries subcollection. */
    private fun entries(): CollectionReference {
        val entries = mock(CollectionReference::class.java)
        doReturn(entries).`when`(doc).collection("entries")
        return entries
    }
    /** Stubs a readable lottery with the supplied waitlist capacity. */
    private fun lottery(capacity: Int?) {
        val now = Timestamp.now()
        doReturn(completed(row(Lottery::class.java, Lottery(
            ownerId = "owner", campsiteID = listOf("site-1"), winnerCount = 1,
            registrationStart = Timestamp(now.seconds - 86_400, now.nanoseconds),
            registrationEnd = Timestamp(now.seconds + 86_400, now.nanoseconds),
            status = "Active", lotteryCap = (capacity ?: 0))))).`when`(doc).get()
    }
    /**
     * Given a missing lottery, expects false without accessing its entries collection.
     */
    @Test fun joinMissingLotteryReturnsFalse() = runBlocking<Unit> {
        doReturn(completed(row(Lottery::class.java, null))).`when`(doc).get()
        assertFalse(LotteryRepository().join("id", "entrant"))
        verify(doc, never()).collection("entries")
    }
    /**
     * Given one entry and capacity one, expects false without requesting an entrant document.
     */
    @Test fun joinAtCapacityReturnsFalseWithoutWritingEntry() = runBlocking<Unit> {
        lottery(1)
        val entries = entries()
        doReturn(completed(snapshot(row(LotteryEntry::class.java, LotteryEntry())))).`when`(entries).get()
        assertFalse(LotteryRepository().join("id", "entrant"))
        verify(entries, never()).document("entrant")
    }
    /**
     * Given a zero or negative capacity, which means no limit, expects the join to succeed.
     */
    @Test fun joinZeroOrNegativeCapacityMeansNoLimit() = runBlocking<Unit> {
        val entries = entries()
        val entryDoc = mock(DocumentReference::class.java)
        doReturn(entryDoc).`when`(entries).document("entrant")
        doReturn(completed(mock(DocumentSnapshot::class.java))).`when`(entryDoc).get() // not joined yet
        doReturn(completed<Void?>(null)).`when`(entryDoc).set(anyPayload())
        for (capacity in listOf(0, -1)) {
            lottery(capacity)
            assertTrue(LotteryRepository().join("id", "entrant"))
        }
    }
    /**
     * Given an entrant who is already on the waitlist, expects false without writing a second entry.
     */
    @Test fun joinAlreadyJoinedReturnsFalseWithoutWritingEntry() = runBlocking<Unit> {
        lottery(null)
        val entries = entries()
        val entryDoc = mock(DocumentReference::class.java)
        doReturn(entryDoc).`when`(entries).document("entrant")
        val existing = mock(DocumentSnapshot::class.java)
        doReturn(true).`when`(existing).exists()
        doReturn(completed(existing)).`when`(entryDoc).get()
        assertFalse(LotteryRepository().join("id", "entrant"))
        verify(entryDoc, never()).set(anyPayload())
    }
    /**
     * Given remaining capacity, expects a successful join and an entrant-keyed entry with a pending result.
     */
    @Test fun joinBelowCapacityWritesEntrantKeyAndPendingResult() = runBlocking<Unit> {
        lottery(2)
        val entries = entries()
        doReturn(completed(snapshot(row(LotteryEntry::class.java, LotteryEntry())))).`when`(entries).get()
        val entryDoc = mock(DocumentReference::class.java)
        doReturn(entryDoc).`when`(entries).document("entrant")
        doReturn(completed(mock(DocumentSnapshot::class.java))).`when`(entryDoc).get() // not joined yet
        doReturn(completed<Void?>(null)).`when`(entryDoc).set(anyPayload())
        assertTrue(LotteryRepository().join("id", "entrant"))
        val captor = ArgumentCaptor.forClass(LotteryEntry::class.java)
        verify(entryDoc).set(captor.capture() ?: LotteryEntry())
        assertEquals("entrant", captor.value.id)
        assertEquals("entrant", captor.value.entrantId)
        assertEquals(EntryResult.PENDING, captor.value.result)
    }
    /**
     * Given an open lottery with no capacity set, expects a successful entry write.
     */
    @Test fun unlimitedJoinAllowsEntry() = runBlocking<Unit> {
        lottery(null)
        val entries = entries()
        val entryDoc = mock(DocumentReference::class.java)
        doReturn(entryDoc).`when`(entries).document("entrant")
        doReturn(completed(mock(DocumentSnapshot::class.java))).`when`(entryDoc).get() // not joined yet
        doReturn(completed<Void?>(null)).`when`(entryDoc).set(anyPayload())
        assertTrue(LotteryRepository().join("id", "entrant"))
    }
    /**
     * Given an entry-write failure during an unlimited join, expects the same exception to propagate.
     */
    @Test fun joinPropagatesEntryWriteFailure() = runBlocking<Unit> {
        lottery(null)
        val entries = entries()
        val entryDoc = mock(DocumentReference::class.java)
        doReturn(entryDoc).`when`(entries).document("entrant")
        doReturn(completed(mock(DocumentSnapshot::class.java))).`when`(entryDoc).get() // not joined yet
        val failure = IllegalStateException("join write failed")
        doReturn(failed<Void>(failure)).`when`(entryDoc).set(anyPayload())
        try { LotteryRepository().join("id", "entrant"); fail("Expected join failure") }
        catch (actual: IllegalStateException) { assertSame(failure, actual) }
    }
    /**
     * Given lottery and entrant IDs, expects deletion of the corresponding entry document.
     */
    @Test fun leaveDeletesEntrantDocument() = runBlocking<Unit> {
        val entries = entries()
        val entryDoc = mock(DocumentReference::class.java)
        doReturn(entryDoc).`when`(entries).document("entrant")
        doReturn(completed<Void?>(null)).`when`(entryDoc).delete()
        LotteryRepository().leave("id", "entrant")
        verify(entryDoc).delete()
    }
    /**
     * Given mapped and unmappable entry snapshots, expects only mapped entries with snapshot IDs.
     */
    @Test fun listEntriesMapsIdsAndSkipsNullObjects() = runBlocking<Unit> {
        val entries = entries()
        val value = LotteryEntry()
        doReturn(completed(snapshot(row(LotteryEntry::class.java, null), row(LotteryEntry::class.java, value, "canonical")))).`when`(entries).get()
        assertEquals(listOf(value), LotteryRepository().listEntries("id"))
        assertEquals("canonical", value.id)
    }
    /**
     * For existing and absent entry snapshots, expects the returned Boolean to match document existence.
     */
    @Test fun hasJoinedReturnsDocumentExistence() = runBlocking<Unit> {
        val entries = entries()
        val entryDoc = mock(DocumentReference::class.java)
        doReturn(entryDoc).`when`(entries).document("entrant")
        val snapshot = mock(DocumentSnapshot::class.java)
        doReturn(completed(snapshot)).`when`(entryDoc).get()
        for (exists in listOf(true, false)) {
            doReturn(exists).`when`(snapshot).exists()
            assertEquals(exists, LotteryRepository().hasJoined("id", "entrant"))
        }
    }
    /**
     * For each entry-result enum, expects an update of the result field using its name.
     */
    @Test fun setEntryResultWritesEveryEnumByName() = runBlocking<Unit> {
        val entries = entries()
        val entryDoc = mock(DocumentReference::class.java)
        doReturn(entryDoc).`when`(entries).document("entrant")
        for (result in EntryResult.values()) {
            doReturn(completed<Void?>(null)).`when`(entryDoc).update("result", result.name)
            LotteryRepository().setEntryResult("id", "entrant", result)
            verify(entryDoc).update("result", result.name)
        }
    }
    /** Rejects an already over-capacity list, catching equality-only capacity checks. */
    @Test fun joinAboveCapacityReturnsFalseWithoutWriting() = runBlocking<Unit> {
        lottery(1)
        val entries = entries()
        doReturn(completed(snapshot(
            row(LotteryEntry::class.java, LotteryEntry(entrantId = "a"), "a"),
            row(LotteryEntry::class.java, LotteryEntry(entrantId = "b"), "b")
        ))).`when`(entries).get()
        assertFalse(LotteryRepository().join("id", "entrant"))
        verify(entries, never()).document(anyString())
        verify(entries, never()).document()
    }

    /** Does not attempt any entry operation when loading the parent lottery fails. */
    @Test fun joinReadFailureDoesNotWriteEntry() = runBlocking<Unit> {
        val failure = IllegalStateException("lottery read failed")
        doReturn(failed<DocumentSnapshot>(failure)).`when`(doc).get()
        try { LotteryRepository().join("id", "entrant"); fail("Expected lottery read failure") }
        catch (actual: IllegalStateException) { assertSame(failure, actual) }
        verify(doc, never()).collection("entries")
    }

    /** Does not write an entry when the limited waitlist cannot be read reliably. */
    @Test fun joinWaitlistReadFailureDoesNotWriteEntry() = runBlocking<Unit> {
        lottery(2)
        val entries = entries()
        val failure = IllegalStateException("waitlist read failed")
        doReturn(failed<QuerySnapshot>(failure)).`when`(entries).get()
        try { LotteryRepository().join("id", "entrant"); fail("Expected waitlist read failure") }
        catch (actual: IllegalStateException) { assertSame(failure, actual) }
        verify(entries, never()).document(anyString())
        verify(entries, never()).document()
    }

    /** Propagates a failed leave operation rather than reporting that the entrant was removed. */
    @Test fun leavePropagatesFailure() = runBlocking<Unit> {
        val entries = entries()
        val entryDoc = mock(DocumentReference::class.java)
        doReturn(entryDoc).`when`(entries).document("entrant")
        val failure = IllegalStateException("leave failed")
        doReturn(failed<Void>(failure)).`when`(entryDoc).delete()
        try { LotteryRepository().leave("id", "entrant"); fail("Expected leave failure") }
        catch (actual: IllegalStateException) { assertSame(failure, actual) }
    }

    /** Maps an empty waitlist to an empty result. */
    @Test fun listEntriesReturnsEmptyList() = runBlocking<Unit> {
        val entries = entries()
        doReturn(completed(snapshot())).`when`(entries).get()
        assertTrue(LotteryRepository().listEntries("id").isEmpty())
    }

    /** Propagates failure when checking whether an entrant has joined. */
    @Test fun hasJoinedPropagatesFailure() = runBlocking<Unit> {
        val entries = entries()
        val entryDoc = mock(DocumentReference::class.java)
        doReturn(entryDoc).`when`(entries).document("entrant")
        val failure = IllegalStateException("membership read failed")
        doReturn(failed<DocumentSnapshot>(failure)).`when`(entryDoc).get()
        try { LotteryRepository().hasJoined("id", "entrant"); fail("Expected membership failure") }
        catch (actual: IllegalStateException) { assertSame(failure, actual) }
    }

    /** Propagates a failed draw-result update. */
    @Test fun setEntryResultPropagatesFailure() = runBlocking<Unit> {
        val entries = entries()
        val entryDoc = mock(DocumentReference::class.java)
        doReturn(entryDoc).`when`(entries).document("entrant")
        val failure = IllegalStateException("result write failed")
        doReturn(failed<Void>(failure)).`when`(entryDoc).update("result", EntryResult.WON.name)
        try {
            LotteryRepository().setEntryResult("id", "entrant", EntryResult.WON)
            fail("Expected result failure")
        } catch (actual: IllegalStateException) { assertSame(failure, actual) }
    }

}
