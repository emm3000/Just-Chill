package com.emm.justchill.core.backup

import com.russhwolf.settings.MapSettings
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DefaultCopyDecisionStoreTest {

    private val settings = MapSettings()
    private val store = DefaultCopyDecisionStore(settings)

    @Test
    fun `a phone that never answered has decided nothing and waits for nothing`() {
        assertFalse(store.hasKeptThisPhone("ana"))
        assertFalse(store.isAwaitingDecision("ana"))
        assertEquals(emptySet(), store.namesWrittenHere("ana"))
        assertNull(store.copiesSettledUntil("ana"))
        assertFalse(store.isAnotherPhoneWriting("ana"))
    }

    @Test
    fun `a clock set back never unsettles a copy`() {
        store.settleCopiesUntil("ana", 2_000L)
        store.settleCopiesUntil("ana", 1_000L)

        assertEquals(2_000L, DefaultCopyDecisionStore(settings).copiesSettledUntil("ana"))
    }

    @Test
    fun `every name written here is remembered after a restart`() {
        store.rememberNameWrittenHere("ana", "one.json")
        store.rememberNameWrittenHere("ana", "two.json")

        assertEquals(setOf("one.json", "two.json"), DefaultCopyDecisionStore(settings).namesWrittenHere("ana"))
    }

    @Test
    fun `forgetting an account leaves the other one as it was`() {
        for (userId: String in listOf("ana", "beto")) {
            store.keepThisPhone(userId)
            store.setAwaitingDecision(userId, isAwaiting = true)
            store.rememberNameWrittenHere(userId, "one.json")
            store.settleCopiesUntil(userId, 1_000L)
            store.setAnotherPhoneWriting(userId, isWriting = true)
        }

        store.clear("ana")

        assertFalse(store.hasKeptThisPhone("ana"))
        assertFalse(store.isAwaitingDecision("ana"))
        assertEquals(emptySet(), store.namesWrittenHere("ana"))
        assertNull(store.copiesSettledUntil("ana"))
        assertFalse(store.isAnotherPhoneWriting("ana"))
        assertTrue(store.hasKeptThisPhone("beto"))
        assertTrue(store.isAwaitingDecision("beto"))
        assertEquals(setOf("one.json"), store.namesWrittenHere("beto"))
        assertEquals(1_000L, store.copiesSettledUntil("beto"))
        assertTrue(store.isAnotherPhoneWriting("beto"))
    }
}
