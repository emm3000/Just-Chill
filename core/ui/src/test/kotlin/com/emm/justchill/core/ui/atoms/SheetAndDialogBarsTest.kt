package com.emm.justchill.core.ui.atoms

import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.emmDarkColors
import com.emm.justchill.core.ui.theme.emmLightColors
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28, 35])
class SheetAndDialogBarsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var isDark: Boolean by mutableStateOf(true)

    @Test
    @Config(qualifiers = "+notnight")
    fun `the bars over a sheet follow the app on a light phone`() {
        render { Sheet() }

        assertBarsFollowTheApp()
    }

    @Test
    @Config(qualifiers = "+night")
    fun `the bars over a sheet follow the app on a dark phone`() {
        render { Sheet() }

        assertBarsFollowTheApp()
    }

    @Test
    @Config(qualifiers = "+notnight")
    fun `the bars over a dialog follow the app on a light phone`() {
        render { Question() }

        assertBarsFollowTheApp()
    }

    @Test
    @Config(qualifiers = "+night")
    fun `the bars over a dialog follow the app on a dark phone`() {
        render { Question() }

        assertBarsFollowTheApp()
    }

    @Test
    fun `the page behind a dialog is dimmed as much as behind a sheet`() {
        render { Question() }
        assertEquals(emmDarkColors.scrim.alpha, openWindow().attributes.dimAmount)

        isDark = false
        composeRule.waitForIdle()

        assertEquals(emmLightColors.scrim.alpha, openWindow().attributes.dimAmount)
    }

    private fun assertBarsFollowTheApp() {
        for (isAppDark: Boolean in listOf(true, false, true)) {
            isDark = isAppDark
            composeRule.waitForIdle()
            val bars: WindowInsetsControllerCompat =
                WindowCompat.getInsetsController(openWindow(), openWindow().decorView)

            assertEquals(!isAppDark, bars.isAppearanceLightStatusBars, "clock, dark is $isAppDark")
            assertEquals(!isAppDark, bars.isAppearanceLightNavigationBars, "navigation, dark is $isAppDark")
        }
    }

    private fun openWindow(): Window = checkNotNull(ShadowDialog.getLatestDialog().window)

    private fun render(content: @Composable () -> Unit) {
        composeRule.setContent { EmmTheme(isDark = isDark, content = content) }
        composeRule.waitForIdle()
    }

    @Composable
    private fun Sheet() {
        EmmSheet(onDismissRequest = {}) { SectionTitle(title = "Tema") }
    }

    @Composable
    private fun Question() {
        EmmDialog(
            title = "¿Borrar?",
            confirmLabel = "Borrar",
            onConfirm = {},
            dismissLabel = "Cancelar",
            onDismiss = {},
        )
    }
}
