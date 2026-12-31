package com.emm.justchill.core.backup.drive

import com.emm.justchill.core.domain.shared.backup.DriveCopyFailure
import com.emm.justchill.core.domain.shared.backup.DriveCopyMemory
import kotlin.time.Instant

internal class FakeDriveCopyMemory(override val phoneCode: String) : DriveCopyMemory {

    override var isOn: Boolean = false
        private set
    override var ledgerReadAt: Instant? = null
        private set
    override var lastFailure: DriveCopyFailure? = null
        private set

    override fun turnOn() {
        isOn = true
    }

    override fun recordCopy(ledgerReadAt: Instant) {
        this.ledgerReadAt = ledgerReadAt
        lastFailure = null
    }

    override fun recordFailure(failure: DriveCopyFailure) {
        lastFailure = failure
    }
}
