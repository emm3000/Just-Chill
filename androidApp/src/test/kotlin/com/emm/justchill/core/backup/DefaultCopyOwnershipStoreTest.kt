package com.emm.justchill.core.backup

import com.russhwolf.settings.MapSettings
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DefaultCopyOwnershipStoreTest {

    private val settings = MapSettings()
    private val store = DefaultCopyOwnershipStore(settings)

    @Test
    fun `a phone that uploaded nothing accuses nobody`() {
        assertNull(store.copiesSettledUntil("ana"))
        assertEquals(emptySet(), store.unsettledUploads("ana"))
        assertFalse(store.isAnotherPhoneWriting("ana"))
    }

    @Test
    fun `a clock set back never unsettles a copy`() {
        store.settleCopiesUntil("ana", 2_000L)
        store.settleCopiesUntil("ana", 1_000L)

        assertEquals(2_000L, DefaultCopyOwnershipStore(settings).copiesSettledUntil("ana"))
    }

    @Test
    fun `settling lets go of the uploads that it covers`() {
        for (takenAt: Long in listOf(1_000L, 2_000L, 3_000L)) store.rememberUnsettledUpload("ana", takenAt)

        store.settleCopiesUntil("ana", 2_000L)

        assertEquals(setOf(3_000L), DefaultCopyOwnershipStore(settings).unsettledUploads("ana"))
    }

    @Test
    fun `a phone that never reaches the account keeps only its last thousand uploads`() {
        for (takenAt: Long in 1L..1_200L) store.rememberUnsettledUpload("ana", takenAt)

        assertEquals((201L..1_200L).toSet(), store.unsettledUploads("ana"))
    }

    @Test
    fun `an upload let go for lack of room counts as settled`() {
        for (takenAt: Long in 1L..1_200L) store.rememberUnsettledUpload("ana", takenAt)

        assertEquals(200L, store.copiesSettledUntil("ana"))
    }

    @Test
    fun `forgetting an account leaves the other one as it was`() {
        for (userId: String in listOf("ana", "beto")) {
            store.settleCopiesUntil(userId, 1_000L)
            store.rememberUnsettledUpload(userId, 2_000L)
            store.setAnotherPhoneWriting(userId, isWriting = true)
        }

        store.clear("ana")

        assertNull(store.copiesSettledUntil("ana"))
        assertEquals(emptySet(), store.unsettledUploads("ana"))
        assertFalse(store.isAnotherPhoneWriting("ana"))
        assertEquals(1_000L, store.copiesSettledUntil("beto"))
        assertEquals(setOf(2_000L), store.unsettledUploads("beto"))
        assertTrue(store.isAnotherPhoneWriting("beto"))
    }
}
