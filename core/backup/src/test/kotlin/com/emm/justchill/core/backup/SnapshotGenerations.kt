package com.emm.justchill.core.backup

internal fun String.asGeneration(generation: Int): String {
    val currentMarker = "-v$BACKUP_SCHEMA_VERSION-"
    require(contains(currentMarker)) { "Fixture does not contain $currentMarker: $this" }
    return replace(currentMarker, "-v$generation-")
}

internal fun String.asEarlierGeneration(): String = asGeneration(BACKUP_SCHEMA_VERSION - 1)
