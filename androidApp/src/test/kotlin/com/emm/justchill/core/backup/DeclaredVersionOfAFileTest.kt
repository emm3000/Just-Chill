package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import org.junit.runners.Parameterized.Parameters
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@RunWith(Parameterized::class)
class DeclaredVersionOfAFileTest(private val version: Int) {

    private val file: String = frozenFileOf(version)

    @Test
    fun `a file is read as the version it declares`() {
        assertEquals(version, decodeBackupPayload(file).declaredVersion)
    }

    @Test
    fun `a file of any version reaches the import in the current shape`() {
        assertEquals(BACKUP_SCHEMA_VERSION, decodeBackupPayload(file).payload.schemaVersion)
    }

    @Test
    fun `a sound file of any version has no unread row`() = runTest {
        assertEquals(0, DefaultSnapshotReader().read(file).unreadRows)
    }

    @Test
    fun `a file that declares the version after the last one is refused`() = runTest {
        assertEquals(ValidationCode.BackupVersionUnsupported, refusalOfTheFileDeclaring(7))
    }

    @Test
    fun `a file that declares a version far in the future is refused`() = runTest {
        assertEquals(ValidationCode.BackupVersionUnsupported, refusalOfTheFileDeclaring(99))
    }

    private suspend fun refusalOfTheFileDeclaring(neverWritten: Int): ValidationCode {
        val relabelled: String = file.replace("\"schemaVersion\": $version", "\"schemaVersion\": $neverWritten")
        return assertFailsWith<DomainException.ValidationError> { DefaultSnapshotReader().read(relabelled) }.code
    }

    companion object {
        @JvmStatic
        @Parameters(name = "version {0}")
        fun versions(): List<Int> = listOf(1, 2, 3, 4, 5, 6)
    }
}
