package com.emm.justchill.core.backup

import com.russhwolf.settings.MapSettings
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DefaultCopyDecisionStoreTest {

    private val settings = MapSettings()
    private val store = DefaultCopyDecisionStore(settings)

    @Test
    fun `a phone that never answered has decided nothing and waits for nothing`() {
        assertFalse(store.hasKeptThisPhone("ana"))
        assertFalse(store.isAwaitingDecision("ana"))
        assertEquals(emptySet(), store.namesWrittenHere("ana"))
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
        }

        store.clear("ana")

        assertFalse(store.hasKeptThisPhone("ana"))
        assertFalse(store.isAwaitingDecision("ana"))
        assertEquals(emptySet(), store.namesWrittenHere("ana"))
        assertTrue(store.hasKeptThisPhone("beto"))
        assertTrue(store.isAwaitingDecision("beto"))
        assertEquals(setOf("one.json"), store.namesWrittenHere("beto"))
    }
}
