package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.time.TodayFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate

class FakeTodayFlow(private val dates: MutableStateFlow<LocalDate>) : TodayFlow {

    override fun today(): LocalDate = dates.value

    override fun invoke(): Flow<LocalDate> = dates
}
