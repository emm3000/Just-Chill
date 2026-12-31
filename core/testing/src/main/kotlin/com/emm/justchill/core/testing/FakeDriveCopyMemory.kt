package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.shared.backup.DriveCopyFailure
import com.emm.justchill.core.domain.shared.backup.DriveCopyMemory
import kotlin.time.Instant

class FakeDriveCopyMemory(override val phoneCode: String = "this-phone") : DriveCopyMemory {

    override var isOn: Boolean = false
        private set
    override var ledgerReadAt: Instant? = null
        private set
    override var lastFailure: DriveCopyFailure? = null
        private set

    override fun turnOn() {
        isOn = true
        lastFailure = null
    }

    override fun turnOff() {
        isOn = false
    }

    override fun recordCopy(ledgerReadAt: Instant) {
        this.ledgerReadAt = ledgerReadAt
        lastFailure = null
    }

    override fun recordFailure(failure: DriveCopyFailure) {
        lastFailure = failure
    }

    override fun forgetLastCopy() {
        ledgerReadAt = null
    }
}
