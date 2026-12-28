package com.emm.justchill.feature.loan.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.text.TextLayoutResult
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.loan.isBroken
import com.emm.justchill.feature.loan.textLayout
import com.emm.justchill.feature.loan.words
import kotlin.test.assertEquals

internal class EditorWindow(private val composeRule: ComposeContentTestRule) {

    private var isDark: Boolean by mutableStateOf(true)

    fun show(page: @Composable () -> Unit) {
        composeRule.setContent { EmmTheme(isDark = isDark) { page() } }
        composeRule.waitForIdle()
    }

    fun assertWholeInBothThemes(vararg expected: String, where: String = "") {
        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            val layouts: List<TextLayoutResult> = layouts()
            val missing: List<String> = expected.toList() - layouts.map { it.words() }.toSet()

            assertEquals(emptyList(), missing, "missing, $where, dark is $dark")
            assertEquals(emptyList(), layouts.filter { it.isBroken() }.map { it.words() }, "$where, dark is $dark")
        }
    }

    private fun layouts(): List<TextLayoutResult> = composeRule
        .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .map { node: SemanticsNode -> node.textLayout() }
}
