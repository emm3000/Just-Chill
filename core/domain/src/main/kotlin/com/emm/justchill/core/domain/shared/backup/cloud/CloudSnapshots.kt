package com.emm.justchill.core.domain.shared.backup.cloud

interface CloudSnapshots {

    suspend fun newestFirst(): List<CloudSnapshot>

    suspend fun verify(snapshot: CloudSnapshot): VerifiedCloudSnapshot
}
