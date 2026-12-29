package com.emm.justchill.core.di

import org.koin.core.qualifier.Qualifier
import org.koin.core.qualifier.named

val durableSettingsQualifier: Qualifier = named("durableSettings")
