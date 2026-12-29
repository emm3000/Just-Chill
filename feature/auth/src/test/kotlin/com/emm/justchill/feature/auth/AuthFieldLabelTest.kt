package com.emm.justchill.feature.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.AnnotatedString
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class AuthFieldLabelTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var form: AuthUiState.Form by mutableStateOf(AuthUiState.Form())

    @Test
    fun `every field carries its label whatever it holds`() {
        renderForm()

        FORMS.forEach { [description: String, shown: AuthUiState.Form] ->
            form = shown

            val labels: List<List<String>?> = composeRule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes()
                .map { it.config.getOrNull(SemanticsProperties.ContentDescription) }

            assertEquals(LABELS.map(::listOf), labels, description)
        }
    }

    @Test
    fun `no label is said a second time beside its field`() {
        renderForm()

        FORMS.forEach { [description: String, shown: AuthUiState.Form] ->
            form = shown

            val spoken: List<String> =
                composeRule.onAllNodes(readByTalkBack, useUnmergedTree = true)
                    .fetchSemanticsNodes()
                    .flatMap(::spokenBy)
                    .filter { it in LABELS }

            assertEquals(LABELS, spoken, description)
        }
    }

    private fun spokenBy(node: SemanticsNode): List<String> {
        val config: SemanticsConfiguration = node.config
        val texts: List<AnnotatedString> = config.getOrNull(SemanticsProperties.Text).orEmpty()
        val descriptions: List<String> = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
        return texts.map { it.text } + descriptions
    }

    private fun renderForm() {
        composeRule.setContent {
            EmmTheme {
                key(form) {
                    AuthFormStep(
                        state = form,
                        onIntent = {},
                        showGoogleSignIn = true,
                        onBack = {},
                    )
                }
            }
        }
    }

    private companion object {
        val LABELS: List<String> = listOf("Correo", "Contraseña")
        val readByTalkBack: SemanticsMatcher =
            SemanticsMatcher.keyNotDefined(SemanticsProperties.HideFromAccessibility)
        val FORMS: Map<String, AuthUiState.Form> = mapOf(
            "empty" to AuthUiState.Form(),
            "filled" to AuthUiState.Form(email = "ana@ejemplo.com", password = "clave-segura-1"),
            "refused email" to AuthUiState.Form(
                email = "ana@",
                failure = AuthFailure(AuthFailurePlace.Email, "Revisa el correo"),
            ),
            "refused password" to AuthUiState.Form(
                password = "corta",
                failure = AuthFailure(AuthFailurePlace.Password, "Muy corta"),
            ),
        )
    }
}
