package com.emm.justchill.core.di

import com.emm.justchill.core.DefaultUniqueIdProvider
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.time.ClockTodayFlow
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.lifecycle.resumeEvents
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module

val clockAndIdModule: Module = module {
    factory { DefaultUniqueIdProvider } bind UniqueIdProvider::class

    factory<TodayFlow> { ClockTodayFlow(clock = get(), zone = get(), resumeEvents = resumeEvents()) }

    factory { kotlinx.datetime.TimeZoneContext.System.currentTimeZone() }
    factory<kotlin.time.Clock> { kotlin.time.Clock.System }
}
