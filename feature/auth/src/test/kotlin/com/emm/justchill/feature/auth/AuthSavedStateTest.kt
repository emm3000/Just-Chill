package com.emm.justchill.feature.auth

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.Parcel
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.nio.charset.Charset
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val EMAIL: String = "ana@example.com"
private const val PASSWORD: String = "clave-segura-1"
private const val RECREATIONS_COUNTED_BY_ANDROID: String = "android:lastAutofillId"
private val LONGER_THAN_ITS_FIELD: String = PASSWORD.repeat(10)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AuthSavedStateTest {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val viewModel: AuthViewModel = buildAuthViewModel(
        RefusingAuthRepository(DomainException.ValidationError("refused", ValidationCode.CredentialsMismatch)),
    )

    @Test
    fun `the text of neither field is in what the page saves`() {
        val saved: ByteArray = savedWith(password = PASSWORD)

        assertTrue(saved.holds("email"), "the saved state of the page was not read")
        assertFalse(saved.holds(PASSWORD), "the password is saved")
        assertFalse(saved.holds(EMAIL), "the email is saved")
    }

    @Test
    fun `what the page saves is the same whatever the length of the password`() {
        val savedWithAShortOne: ByteArray = savedWith(password = PASSWORD)

        assertContentEquals(savedWithAShortOne, savedWith(password = LONGER_THAN_ITS_FIELD))
    }

    private fun savedWith(password: String): ByteArray {
        composeRule.activityRule.scenario.onActivity { activity: ComponentActivity ->
            activity.setContent {
                EmmTheme { AuthScreen(onBack = {}, onOpenEmailApp = {}, vm = viewModel) }
            }
        }
        composeRule.emailField().performTextReplacement(EMAIL)
        composeRule.passwordField().performTextReplacement(password)
        composeRule.waitForIdle()
        val state: Bundle = savedByARecreation()
        state.remove(RECREATIONS_COUNTED_BY_ANDROID)
        val parcel: Parcel = Parcel.obtain()
        parcel.writeBundle(state)
        return parcel.marshall().also { parcel.recycle() }
    }

    private fun savedByARecreation(): Bundle {
        val saved: MutableList<Bundle> = mutableListOf()
        val onSave = object : NoLifecycleCallbacks() {
            override fun onActivityPostSaveInstanceState(activity: Activity, outState: Bundle) {
                saved += Bundle(outState)
            }
        }
        val application: Application = RuntimeEnvironment.getApplication()
        application.registerActivityLifecycleCallbacks(onSave)
        composeRule.activityRule.scenario.recreate()
        application.unregisterActivityLifecycleCallbacks(onSave)
        return saved.single()
    }

    private fun ByteArray.holds(text: String): Boolean {
        val saved: String = toString(Charsets.ISO_8859_1)
        return listOf(Charsets.UTF_8, Charsets.UTF_16LE).any { charset: Charset ->
            text.toByteArray(charset).toString(Charsets.ISO_8859_1) in saved
        }
    }
}

private open class NoLifecycleCallbacks : Application.ActivityLifecycleCallbacks {
    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?): Unit = Unit
    override fun onActivityStarted(activity: Activity): Unit = Unit
    override fun onActivityResumed(activity: Activity): Unit = Unit
    override fun onActivityPaused(activity: Activity): Unit = Unit
    override fun onActivityStopped(activity: Activity): Unit = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle): Unit = Unit
    override fun onActivityDestroyed(activity: Activity): Unit = Unit
}
