package com.emm.justchill.feature.profile

import com.emm.justchill.feature.profile.cloud.CloudCopyReader
import com.emm.justchill.feature.profile.cloud.CloudCopyViewModel
import com.emm.justchill.feature.profile.identity.IdentityViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

val profileModule: Module = module {
    factoryOf(::CloudCopyReader)

    viewModelOf(::CloudCopyViewModel)

    viewModelOf(::IdentityViewModel)

    viewModel {
        ProfileViewModel(
            backupRepository = get(),
            fileReader = get(),
            previewRestore = get(),
            restoreSnapshot = get(),
            backupController = get(),
            cloudCopyReader = get(),
            localExportHistory = get(),
            todayFlow = get(),
            categoryRepository = get(),
            accountRepository = get(),
            getSessionStatus = get(),
            backupAvailability = get(),
            exportTransactionsCsv = get(),
            appVersion = get(named("appVersion")),
            clock = get(),
            themeSetting = get(),
        )
    }
}
