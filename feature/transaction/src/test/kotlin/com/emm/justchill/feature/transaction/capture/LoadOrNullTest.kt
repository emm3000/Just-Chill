package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class LoadOrNullTest {

    @Test
    fun `a failed read answers null instead of crashing the screen`() = runTest {
        assertNull(loadOrNull<String> { throw DomainException.DatabaseReadError(IllegalStateException("locked")) })
    }

    @Test
    fun `a defect that is no failed read is not hidden`() = runTest {
        assertFailsWith<DomainException.Unknown> {
            loadOrNull<String> { throw DomainException.Unknown(IllegalStateException("a defect")) }
        }
    }
}
