package com.emm.justchill.core.domain.shared.backup

import kotlin.time.Instant

interface DriveCopyMemory {

    val phoneCode: String

    val isOn: Boolean

    val ledgerReadAt: Instant?

    val lastFailure: DriveCopyFailure?

    fun turnOn()

    fun turnOff()

    fun recordCopy(ledgerReadAt: Instant)

    fun recordFailure(failure: DriveCopyFailure)

    fun forgetLastCopy()
}
