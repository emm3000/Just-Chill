package com.emm.justchill.core

import com.emm.justchill.core.backup.startSnapshotBackup
import com.emm.justchill.core.di.coreModules
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import com.emm.justchill.core.presentation.mvi.DefectReports
import com.emm.justchill.wiring.featureWirings
import org.koin.core.Koin
import org.koin.core.module.Module

fun appModules(platformModule: Module): List<Module> = coreModules + featureWirings + platformModule

fun bootstrapAppGraph(koin: Koin) {
    DefectReports.sendTo(koin.get<DiagnosticsLogger>())
    startSnapshotBackup(koin)
}
