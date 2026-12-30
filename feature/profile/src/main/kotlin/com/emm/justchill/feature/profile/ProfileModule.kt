package com.emm.justchill.feature.profile

import com.emm.justchill.feature.profile.choose.ChooseCopyRoute
import com.emm.justchill.feature.profile.choose.ChooseCopyViewModel
import com.emm.justchill.feature.profile.cloud.CloudCopyReader
import com.emm.justchill.feature.profile.cloud.CloudCopyViewModel
import com.emm.justchill.feature.profile.identity.IdentityViewModel
import com.emm.justchill.feature.profile.replace.PhoneFileWriter
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

val profileModule: Module = module {
    factoryOf(::CloudCopyReader)

    factoryOf(::ProfileRowsReader)

    factoryOf(::PhoneFileExport)

    factory {
        PhoneFileWriter(
            backupRepository = get(),
            todayFlow = get(),
            clock = get(),
            appVersion = get(named("appVersion")),
        )
    }

    viewModelOf(::CloudCopyViewModel)

    viewModelOf(::IdentityViewModel)

    viewModel { [route: ChooseCopyRoute] ->
        ChooseCopyViewModel(
            route = route,
            getSessionStatus = get(),
            cloudSnapshots = get(),
            previewRestore = get(),
            restoreCloudSnapshot = get(),
            backupController = get(),
            backupRepository = get(),
            exportHistory = get(),
            todayFlow = get(),
            clock = get(),
            appVersion = get(named("appVersion")),
        )
    }

    viewModelOf(::ProfileViewModel)

    viewModelOf(::BringCopyViewModel)
}
