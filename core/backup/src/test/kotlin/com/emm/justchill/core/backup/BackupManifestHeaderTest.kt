package com.emm.justchill.core.backup

import org.junit.Test
import kotlin.test.assertEquals

class BackupManifestHeaderTest {

    @Test
    fun `a manifest with a file name and row counts still reads`() {
        assertEquals(
            BackupManifestHeader(payloadSha256 = "abc123", payloadSchemaVersion = 3),
            readBackupManifestHeader(MANIFEST_WITH_ROW_COUNTS.encodeToByteArray()),
        )
    }

    @Test
    fun `a manifest with only its version, the digest and the version of the payload reads`() {
        assertEquals(
            BackupManifestHeader(payloadSha256 = "abc123", payloadSchemaVersion = 6),
            readBackupManifestHeader(MANIFEST.encodeToByteArray()),
        )
    }
}

private const val MANIFEST_WITH_ROW_COUNTS: String = """
    {
      "manifestVersion": 1,
      "fileName": "backup-v3-2026-08-14T03-00-00Z.json",
      "payloadSha256": "abc123",
      "payloadSchemaVersion": 3,
      "rowCounts": { "accounts": 1, "categories": 2, "transactions": 3, "recurringMovements": 4 }
    }
"""

private const val MANIFEST: String = """
    {
      "manifestVersion": 1,
      "payloadSha256": "abc123",
      "payloadSchemaVersion": 6
    }
"""
