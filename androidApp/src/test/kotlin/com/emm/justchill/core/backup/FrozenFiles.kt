package com.emm.justchill.core.backup

internal fun frozenFileOf(version: Int): String = when (version) {
    1 -> BackupV1CompatibilityTest.V1_BACKUP
    2 -> BackupV2CompatibilityTest.V2_BACKUP
    3 -> BackupV3CompatibilityTest.V3_BACKUP
    4 -> goldenFile("snapshot-v4-trunk.json")
    5 -> goldenFile("snapshot-v5.json")
    6 -> goldenFile("snapshot-v6.json")
    else -> error("No file is kept of version $version")
}

private fun goldenFile(name: String): String =
    checkNotNull(FileCopies::class.java.getResource("/backup/$name")).readText()
