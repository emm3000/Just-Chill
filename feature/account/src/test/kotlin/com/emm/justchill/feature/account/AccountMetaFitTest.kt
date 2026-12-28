package com.emm.justchill.feature.account

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmType
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertFalse

private const val AMOUNT: String = "S/ 9.00"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class AccountMetaFitTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val rowWidth: Dp = 295.dp
    private val metas: List<String> = AccountType.entries.flatMap { type: AccountType ->
        listOf(1, 12).map { count: Int -> accountSubtitle(type.toLabel(), count) }
    }

    @Test
    fun `no account type breaks a word of its meta`() {
        assertNoWordIsBroken()
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `no account type breaks a word of its meta at font scale 1_3`() {
        assertNoWordIsBroken()
    }

    @Test
    @Config(fontScale = 2f)
    fun `no account type breaks a word of its meta at the largest font`() {
        assertNoWordIsBroken()
    }

    private fun assertNoWordIsBroken() {
        composeRule.setContent { EmmTheme { Column { metas.forEach { meta: String -> MetaRow(meta) } } } }

        metas.forEach { meta: String -> assertFalse(isWordBroken(meta), meta) }
    }

    @Composable
    private fun MetaRow(meta: String) {
        AccountsRowLayout(
            icon = { Box(modifier = Modifier.size(20.dp)) },
            title = { Text(text = "BCP", style = LocalEmmType.current.bodyL) },
            amount = { Text(text = AMOUNT, style = LocalEmmType.current.amountM, softWrap = false) },
            subtitle = { Text(text = meta, style = LocalEmmType.current.labelM) },
            caption = { Text(text = "este mes", style = LocalEmmType.current.labelM) },
            modifier = Modifier.width(rowWidth),
        )
    }

    private fun isWordBroken(meta: String): Boolean {
        val layouts: MutableList<TextLayoutResult> = mutableListOf()
        composeRule.onNodeWithText(meta).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { read ->
            val _: Boolean = read(layouts)
        }
        val layout: TextLayoutResult = layouts.single()
        return (0 until layout.lineCount - 1).any { line: Int -> !meta[layout.getLineEnd(line) - 1].isWhitespace() }
    }
}
