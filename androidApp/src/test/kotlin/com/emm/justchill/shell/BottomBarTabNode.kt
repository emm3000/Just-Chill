package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.ComposeTestRule

internal fun ComposeTestRule.tab(label: String): SemanticsNodeInteraction {
    val isTheTab: SemanticsMatcher = hasContentDescription(label) and isSelectable()
    return onNode(isTheTab)
}
