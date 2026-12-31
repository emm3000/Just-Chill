package com.emm.justchill.feature.profile

import com.emm.justchill.feature.profile.drive.DriveCopyCatalog
import com.emm.justchill.feature.profile.drive.DriveCopyViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

val profileModule: Module = module {
    factoryOf(::ProfileRowsReader)

    factoryOf(::DriveCopyCatalog)

    factory {
        PhoneFileExport(
            backupRepository = get(),
            exportHistory = get(),
            todayFlow = get(),
            clock = get(),
            appVersion = get(named("appVersion")),
        )
    }

    viewModelOf(::ProfileViewModel)

    viewModelOf(::BringCopyViewModel)

    viewModel {
        DriveCopyViewModel(
            memory = get(),
            copier = get(),
            copies = get(),
            isUntouched = get(),
            google = get(),
            todayFlow = get(),
            zone = get(),
            scopeThatOutlivesThePage = get(named("appScope")),
        )
    }
}
