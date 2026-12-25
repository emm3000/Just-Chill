package com.emm.justchill.feature.transaction.capture

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertNull

class LoadOrNullTest {

    @Test
    fun `a failed read answers null instead of crashing the screen`() = runTest {
        assertNull(loadOrNull<String> { error("the row could not be read") })
    }
}
