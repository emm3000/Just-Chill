package com.emm.justchill.feature.profile.choose

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode

enum class CopyRefusal { Damaged, FromANewerApp, NoConnection, CloudRefused, Unexplained }

internal fun DomainException.toCopyRefusal(): CopyRefusal = when (this) {
    is DomainException.ValidationError ->
        if (code == ValidationCode.BackupVersionUnsupported) CopyRefusal.FromANewerApp else CopyRefusal.Damaged

    is DomainException.NetworkUnavailable -> CopyRefusal.NoConnection

    is DomainException.RemoteRejected -> CopyRefusal.CloudRefused

    else -> CopyRefusal.Unexplained
}
