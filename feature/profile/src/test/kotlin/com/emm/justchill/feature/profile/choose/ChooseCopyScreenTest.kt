package com.emm.justchill.feature.profile.choose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import com.emm.justchill.core.testing.cloudSnapshotTakenAt
import com.emm.justchill.feature.profile.LARGE_FONT_SCALE
import com.emm.justchill.feature.profile.SMALL_PHONE
import com.emm.justchill.feature.profile.WithFontScale
import com.emm.justchill.feature.profile.assertEveryTextIsWhole
import com.emm.justchill.feature.profile.cloud.dec27
import com.emm.justchill.feature.profile.cloud.decemberAt
import com.emm.justchill.feature.profile.cloud.momentOn
import com.emm.justchill.feature.profile.identity.SessionUiState
import com.emm.justchill.feature.profile.replace.fullLoss
import com.emm.justchill.feature.profile.replace.questionOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = SMALL_PHONE)
class ChooseCopyScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val copies: List<CloudSnapshot> =
        listOf(27, 26, 25, 20, 1).map { day: Int -> cloudSnapshotTakenAt(decemberAt(day)) }
    private val listed: ChooseCopyUiState = pageOf(AccountCopies.Listed(copies))
    private val afterSignIn: ChooseCopyUiState = listed.copy(isAfterSignIn = true)

    private var pressed: List<Any> = emptyList()
    private var drawn: Pair<ChooseCopyUiState, Boolean> by mutableStateOf(pageOf(AccountCopies.Loading) to true)

    @Test
    fun `no text is cut or broken on a small phone with large letters`() {
        render()

        for (state: ChooseCopyUiState in everyState()) {
            for (isDark: Boolean in listOf(true, false)) {
                draw(state, isDark)
                composeRule.assertEveryTextIsWhole("$state, dark: $isDark")
            }
        }
    }

    @Test
    fun `the action of each state stays in sight on a small phone with large letters`() {
        val labelByState: Map<ChooseCopyUiState, String> = mapOf(
            pageOf(AccountCopies.NeedsSession) to "Entrar",
            pageOf(AccountCopies.None) to "Cambiar de cuenta",
            pageOf(AccountCopies.NotRead(CopyRefusal.NoConnection)) to "Reintentar",
            afterSignIn to KEEP_THE_PHONE,
        )
        render()

        for ((state: ChooseCopyUiState, label: String) in labelByState) {
            draw(state)

            composeRule.onNode(hasText(label) and hasClickAction()).assertIsDisplayed().performClick()
        }

        assertEquals(
            listOf<Any>(
                "sign in",
                "change account",
                ChooseCopyIntent.ReadAgainClicked,
                ChooseCopyIntent.KeepPhoneClicked,
            ),
            pressed,
        )
    }

    @Test
    fun `each copy can be chosen`() {
        render()
        draw(listed)

        composeRule.onNodeWithText("Ayer").performScrollTo().performClick()

        assertEquals(listOf<Any>(ChooseCopyIntent.CopyChosen(copies[1])), pressed)
    }

    @Test
    fun `no copy can be chosen while one is on its way`() {
        render()
        draw(listed)
        composeRule.onAllNodes(hasText("Ayer") and hasClickAction()).assertCountEquals(1)

        draw(listed.copy(copyOnItsWay = copies.first()))

        composeRule.onNodeWithText("Trayendo esta copia…").assertExists()
        composeRule.onAllNodes(hasText("Ayer") and hasClickAction()).assertCountEquals(0)
    }

    @Test
    fun `the list says that one phone does not follow the other`() {
        render()
        for (state: ChooseCopyUiState in listOf(listed, afterSignIn)) {
            draw(state)

            composeRule.onNodeWithText("Anota en un solo teléfono: lo que anotes en otro no llega a este.")
                .performScrollTo()
                .assertIsDisplayed()
        }
    }

    @Test
    fun `only after signing in the phone can be kept, with its cost`() {
        val cost: String = "La copia de hoy pasa a ser la de este teléfono. Las de antes se quedan."
        render()
        draw(afterSignIn)
        composeRule.onNodeWithText("Tu cuenta ya tiene copias").assertExists()
        composeRule.onNodeWithText(cost).assertIsDisplayed()

        draw(listed)

        composeRule.onAllNodesWithText(KEEP_THE_PHONE).assertCountEquals(0)
        composeRule.onAllNodesWithText(cost).assertCountEquals(0)
    }

    @Test
    fun `each refusal has its way out`() {
        val answers: Map<CopyRefusal, List<Any>> = mapOf(
            CopyRefusal.Damaged to listOf(ChooseCopyIntent.SheetDismissed),
            CopyRefusal.FromANewerApp to listOf(ChooseCopyIntent.SheetDismissed, "update"),
            CopyRefusal.NoConnection to
                listOf(ChooseCopyIntent.SheetDismissed, ChooseCopyIntent.CopyChosen(copies.first())),
        )
        render()

        for ((reason: CopyRefusal, expected: List<Any>) in answers) {
            pressed = emptyList()
            val refused: RefusedCopy = refusalOf(reason)
            draw(listed.copy(sheet = ChooseCopySheet.Refused(refused)))

            composeRule.onNodeWithText(refused.wayOut().label).assertIsDisplayed().performClick()

            assertEquals(expected, pressed, "$reason")
        }
    }

    private fun everyState(): List<ChooseCopyUiState> {
        val pages: List<ChooseCopyUiState> = listOf(
            pageOf(AccountCopies.Loading),
            pageOf(AccountCopies.NeedsSession),
            pageOf(AccountCopies.None),
            listed,
            listed.copy(copyOnItsWay = copies.first()),
            afterSignIn,
        )
        val unread: List<ChooseCopyUiState> =
            CopyRefusal.entries.map { reason: CopyRefusal -> pageOf(AccountCopies.NotRead(reason)) }
        val refusals: List<ChooseCopySheet> =
            CopyRefusal.entries.map { reason: CopyRefusal -> ChooseCopySheet.Refused(refusalOf(reason)) }
        val sheets: List<ChooseCopySheet> =
            refusals + ChooseCopySheet.Replace(questionOf(onlyOnPhone = fullLoss)) + ChooseCopySheet.CloudConsent
        return pages + unread + sheets.map { sheet: ChooseCopySheet -> afterSignIn.copy(sheet = sheet) }
    }

    private fun refusalOf(reason: CopyRefusal): RefusedCopy =
        RefusedCopy(copy = copies.first(), reason = reason, before = momentOn(day = 26), hasOthers = true)

    private fun pageOf(copies: AccountCopies): ChooseCopyUiState = ChooseCopyUiState(
        isAfterSignIn = false,
        today = dec27,
        session = SessionUiState.SignedIn("ana@example.com"),
        copies = copies,
    )

    private fun draw(state: ChooseCopyUiState, isDark: Boolean = true) {
        drawn = state to isDark
        composeRule.waitForIdle()
    }

    private fun render() {
        RuntimeEnvironment.setFontScale(LARGE_FONT_SCALE)
        composeRule.setContent {
            val (state: ChooseCopyUiState, isDark: Boolean) = drawn
            key(drawn) {
                WithFontScale(LARGE_FONT_SCALE, isDark) {
                    ChooseCopyScreen(
                        state = state,
                        actions = ChooseCopyActions(
                            onBack = { pressed += "back" },
                            onSignIn = { pressed += "sign in" },
                            onChangeIdentity = { pressed += "change account" },
                            onUpdateApp = { pressed += "update" },
                            onIntent = { intent: ChooseCopyIntent -> pressed += intent },
                        ),
                    )
                }
            }
        }
    }
}
