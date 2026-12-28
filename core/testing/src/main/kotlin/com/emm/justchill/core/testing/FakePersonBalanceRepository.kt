package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.PersonBalanceRepository
import kotlinx.coroutines.flow.Flow

class FakePersonBalanceRepository(var read: () -> Flow<List<DirectedPersonBalance>>) : PersonBalanceRepository {

    override fun balancesInBothDirections(): Flow<List<DirectedPersonBalance>> = read()
}
