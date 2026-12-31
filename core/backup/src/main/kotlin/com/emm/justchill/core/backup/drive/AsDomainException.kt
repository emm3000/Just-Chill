package com.emm.justchill.core.backup.drive

import com.emm.justchill.core.domain.shared.error.DomainException
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

@Suppress("TooGenericExceptionCaught")
internal suspend fun <T> asDomainException(call: suspend () -> T): T = try {
    call()
} catch (e: CancellationException) {
    throw e
} catch (e: DomainException) {
    throw e
} catch (e: Exception) {
    throw if (e.isNoNetwork()) DomainException.NoNetwork(e) else DomainException.Unknown(e)
}

private fun Exception.isNoNetwork(): Boolean =
    this is IOException || (this is ApiException && statusCode == CommonStatusCodes.NETWORK_ERROR)
