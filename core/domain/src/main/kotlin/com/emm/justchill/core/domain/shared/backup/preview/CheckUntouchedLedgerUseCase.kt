package com.emm.justchill.core.domain.shared.backup.preview

import com.emm.justchill.core.domain.shared.backup.LiveLedger

class CheckUntouchedLedgerUseCase(private val liveLedger: LiveLedger, private val seeds: LedgerSeeds) {

    suspend operator fun invoke(): Boolean = seeds.isUntouched(liveLedger.export())
}
