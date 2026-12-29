package com.emm.justchill.feature.profile

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.profile.choose.ChooseCopyRoute

internal fun EntryProviderScope<NavKey>.bringCopyEntry(bindings: NavHostBindings) {
    entry<BringCopyRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)

        BringFileHost(
            bindings = bindings,
            onLand = nav::startOverAtHome,
            isTold = { true },
        ) { isBringing: Boolean, onPick: () -> Unit ->
            BringCopyScreen(
                isBringing = isBringing,
                onBack = { nav.pop() },
                onFromIdentityClick = { nav.push(ChooseCopyRoute()) },
                onFromFileClick = onPick,
            )
        }
    }
}
