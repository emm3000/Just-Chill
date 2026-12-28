package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.shared.backup.LiveLedger
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot

class FakeLiveLedger(var ledger: LocalSnapshot) : LiveLedger {

    override suspend fun export(): LocalSnapshot = ledger
}
