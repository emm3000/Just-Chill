package com.emm.justchill.feature.profile

import androidx.compose.runtime.Composable
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import org.koin.compose.koinInject

@Composable
fun BringCopyHost(
    bindings: NavHostBindings,
    page: @Composable (isBringing: Boolean, onBringCopy: () -> Unit) -> Unit,
) {
    val backupAvailability: BackupAvailability = koinInject()
    if (backupAvailability.isAvailable) {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        page(false) { nav.push(BringCopyRoute) }
    } else {
        BringFileHost(bindings = bindings, onLand = {}, isTold = ProfileEffect::isAboutTheCopy, page = page)
    }
}
