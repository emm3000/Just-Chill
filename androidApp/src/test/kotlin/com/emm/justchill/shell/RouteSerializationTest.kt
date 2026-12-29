package com.emm.justchill.shell

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.CaptureRoute
import com.emm.justchill.core.ui.navigation.NoticeFreeRoute
import com.emm.justchill.core.ui.navigation.TabBackStacks
import com.emm.justchill.core.ui.navigation.rememberTabBackStacks
import com.emm.justchill.feature.account.AccountsRoute
import com.emm.justchill.feature.account.AddAccountRoute
import com.emm.justchill.feature.account.accountRoutes
import com.emm.justchill.feature.auth.AuthRoute
import com.emm.justchill.feature.auth.authRoutes
import com.emm.justchill.feature.category.CategoriesListRoute
import com.emm.justchill.feature.category.CategoryRoute
import com.emm.justchill.feature.category.EditCategoryRoute
import com.emm.justchill.feature.category.MovementToSave
import com.emm.justchill.feature.category.categoryRoutes
import com.emm.justchill.feature.home.HomeRoute
import com.emm.justchill.feature.home.LimitPadRoute
import com.emm.justchill.feature.home.SearchRoute
import com.emm.justchill.feature.home.homeRoutes
import com.emm.justchill.feature.loan.AddLoanRoute
import com.emm.justchill.feature.loan.AddPaymentRoute
import com.emm.justchill.feature.loan.EditLoanRoute
import com.emm.justchill.feature.loan.EditPaymentRoute
import com.emm.justchill.feature.loan.LoansRoute
import com.emm.justchill.feature.loan.PersonLoansRoute
import com.emm.justchill.feature.loan.TakenBackLoan
import com.emm.justchill.feature.loan.TakenBackPayment
import com.emm.justchill.feature.loan.loanRoutes
import com.emm.justchill.feature.onboarding.WelcomeRoute
import com.emm.justchill.feature.onboarding.onboardingRoutes
import com.emm.justchill.feature.profile.BringCopyRoute
import com.emm.justchill.feature.profile.ProfileRoute
import com.emm.justchill.feature.profile.choose.ChooseCopyRoute
import com.emm.justchill.feature.profile.cloud.CloudCopyRoute
import com.emm.justchill.feature.profile.identity.IdentityRoute
import com.emm.justchill.feature.profile.privacy.PrivacyPolicyRoute
import com.emm.justchill.feature.profile.profileRoutes
import com.emm.justchill.feature.report.CategoryReportRoute
import com.emm.justchill.feature.report.ReportRoute
import com.emm.justchill.feature.report.reportRoutes
import com.emm.justchill.feature.transaction.AddTransactionRoute
import com.emm.justchill.feature.transaction.EditTransactionRoute
import com.emm.justchill.feature.transaction.SplitSpendRoute
import com.emm.justchill.feature.transaction.TakenBackMovement
import com.emm.justchill.feature.transaction.transactionRoutes
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.serialization.Serializable
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.reflect.KClass
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@Serializable
internal data object NothingRestored : NavKey

@RunWith(RobolectricTestRunner::class)
class RouteSerializationTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var open: OpenTabs? by mutableStateOf(null)
    private lateinit var stacks: TabBackStacks
    private val captures: Set<KClass<out AppRoute>> = setOf(
        AddTransactionRoute::class,
        EditTransactionRoute::class,
        AddLoanRoute::class,
        AddPaymentRoute::class,
    )

    @Before
    fun setTheTabs() {
        composeRule.setContent { open?.let { current: OpenTabs -> Tabs(current) } }
    }

    @Test
    fun `every registered route has a sample`() {
        val registered: Set<KClass<out AppRoute>> = registries.flatten().toSet()
        val missing: Set<KClass<out AppRoute>> = registered - samplesWithNonDefaultFields.keys
        val extra: Set<KClass<out AppRoute>> = samplesWithNonDefaultFields.keys - registered

        assertTrue(
            missing.isEmpty() && extra.isEmpty(),
            "samplesWithNonDefaultFields must hold exactly one instance per registered AppRoute.\n" +
                "  missing (in a route registry but not sampled here): ${missing.render()}\n" +
                "  extra (sampled here but in no route registry): ${extra.render()}",
        )
    }

    @Test
    fun `exactly the three places carry the bottom bar`() {
        val tabRoots: Set<KClass<out AppRoute>> = registries.flatten()
            .filter { BottomBarRoute::class.java.isAssignableFrom(it.java) }
            .toSet()

        assertEquals(
            setOf(HomeRoute::class, ReportRoute::class, LoansRoute::class),
            tabRoots,
            "the bar has three places: a new BottomBarRoute swaps one out or it is a pushed screen",
        )
    }

    @Test
    fun `exactly the pages with a pad or a button pinned to the bottom are free of notices`() {
        val noticeFree: Set<KClass<out AppRoute>> = registries.flatten()
            .filter { NoticeFreeRoute::class.java.isAssignableFrom(it.java) }
            .toSet()

        assertEquals(
            captures + setOf(
                LimitPadRoute::class,
                EditLoanRoute::class,
                EditPaymentRoute::class,
                CategoryRoute::class,
                EditCategoryRoute::class,
                SplitSpendRoute::class,
                CloudCopyRoute::class,
                ChooseCopyRoute::class,
            ),
            noticeFree,
        )
    }

    @Test
    fun `exactly the forms that can be come back to are captures`() {
        val marked: Set<KClass<out AppRoute>> = registries.flatten()
            .filter { CaptureRoute::class.java.isAssignableFrom(it.java) }
            .toSet()

        assertEquals(captures, marked)
    }

    @Test
    fun `every route survives being saved and restored by the tabs`() {
        samplesWithNonDefaultFields.forEach { [routeClass, route] ->
            assertEquals(
                listOf<NavKey>(route),
                restoreAfterSaving(route),
                "${routeClass.render()} does not survive a save and a restore, so the app loses it on process death.",
            )
        }
    }

    @Test
    fun `a pad saved while the route carried an account still restores`() {
        val pad = AddTransactionRoute(preselectedType = TransactionType.Income)

        val restored: List<NavKey> = restoreAfterSaving(pad) { fields: Bundle ->
            fields.putString("preselectedAccountId", "acc-1")
            fields.putString("preselectedCategoryId", "cat-1")
        }

        assertEquals(listOf<NavKey>(pad), restored)
    }

    @Test
    fun `a person's page saved before the route carried a name still restores`() {
        val restored: List<NavKey> = restoreAfterSaving(PersonLoansRoute("person-1", "Ana")) { fields: Bundle ->
            fields.remove("personName")
        }

        assertEquals(listOf<NavKey>(PersonLoansRoute(personKey = "person-1", personName = "")), restored)
    }

    @Test
    fun `a person's page saved before the route carried a direction restores what they owe`() {
        val page = PersonLoansRoute("person-1", "Ana", LoanDirection.Borrowed)

        val restored: List<NavKey> = restoreAfterSaving(page) { fields: Bundle -> fields.remove("direction") }

        assertEquals(listOf<NavKey>(PersonLoansRoute("person-1", "Ana", LoanDirection.Lent)), restored)
    }

    private fun restoreAfterSaving(route: NavKey, changeFields: (Bundle) -> Unit = {}): List<NavKey> {
        val home: BottomBarRoute = route as? BottomBarRoute ?: HOME_ROUTE
        show(OpenTabs(home, firstRoute = route, SaveableStateRegistry(emptyMap()) { true }))
        val saved: Map<String, List<Any?>> = composeRule.runOnIdle { checkNotNull(open).registry.performSave() }
        val stack: Bundle = saved.values.flatten().filterIsInstance<Bundle>().single()
        changeFields(checkNotNull(stack.getBundle("0")?.getBundle("value")))
        show(null)
        show(OpenTabs(home, firstRoute = NothingRestored, SaveableStateRegistry(saved) { true }))
        return composeRule.runOnIdle { stacks.currentStack.toList() }.also { show(null) }
    }

    private fun show(tabs: OpenTabs?) {
        composeRule.runOnIdle { open = tabs }
        composeRule.waitForIdle()
    }

    @Composable
    private fun Tabs(tabs: OpenTabs) {
        CompositionLocalProvider(LocalSaveableStateRegistry provides tabs.registry) {
            stacks = rememberTabBackStacks(tabs.home, listOf(tabs.home), tabs.firstRoute)
        }
    }

    private class OpenTabs(val home: BottomBarRoute, val firstRoute: NavKey, val registry: SaveableStateRegistry)

    private val registries: List<List<KClass<out AppRoute>>> =
        listOf(
            homeRoutes,
            accountRoutes,
            authRoutes,
            categoryRoutes,
            reportRoutes,
            loanRoutes,
            onboardingRoutes,
            transactionRoutes,
            profileRoutes,
        )

    private val samplesWithNonDefaultFields: Map<KClass<out AppRoute>, AppRoute> = listOf<AppRoute>(
        WelcomeRoute,
        PrivacyPolicyRoute,
        CloudCopyRoute,
        BringCopyRoute,
        ChooseCopyRoute(isAfterSignIn = true),
        IdentityRoute,
        HomeRoute,
        SearchRoute,
        LimitPadRoute,
        AccountsRoute,
        ProfileRoute,
        AuthRoute,
        AddTransactionRoute(
            preselectedType = TransactionType.Income,
            takenBack = TakenBackMovement(
                transactionId = "tx-1",
                type = TransactionType.Spend,
                cents = 1_800L,
                accountId = "acc-1",
                occurredAt = LocalDateTime(2026, Month.DECEMBER, 27, 14, 30, 5, 123_000_000),
                note = "Menú",
            ),
        ),
        EditTransactionRoute(transactionId = "tx-1"),
        SplitSpendRoute(transactionId = "tx-1"),
        AddAccountRoute,
        CategoriesListRoute,
        CategoryRoute(
            initialType = CategoryType.Income,
            initialName = "Sueldo",
            forMovement = MovementToSave(cents = 1_800L),
        ),
        EditCategoryRoute(categoryId = "cat-1"),
        ReportRoute,
        CategoryReportRoute(categoryId = "cat-1", categoryName = "Comida", year = 2026, monthNumber = 12),
        LoansRoute,
        PersonLoansRoute(personKey = "person-1", personName = "Ana", direction = LoanDirection.Borrowed),
        AddPaymentRoute(
            personKey = "person-1",
            personName = "Ana",
            direction = LoanDirection.Borrowed,
            takenBack = TakenBackPayment(
                paymentId = "payment-1",
                cents = 5_000L,
                method = PaymentMethod.Transfer,
                paidAt = LocalDateTime(2026, Month.DECEMBER, 28, 12, 30),
                note = "Yape",
            ),
        ),
        AddLoanRoute(
            takenBack = TakenBackLoan(
                loanId = "loan-1",
                direction = LoanDirection.Borrowed,
                personName = "Ana",
                cents = 5_000L,
                interestBps = 1_000,
                lentAt = LocalDateTime(2026, Month.DECEMBER, 28, 12, 30),
                note = "Pasajes",
            ),
        ),
        EditLoanRoute(loanId = "loan-1"),
        EditPaymentRoute(paymentId = "payment-1"),
    ).associateBy { it::class }

    private fun KClass<*>.render(): String = simpleName ?: qualifiedName ?: toString()

    private fun Set<KClass<*>>.render(): String =
        if (isEmpty()) "none" else joinToString(separator = ", ") { it.render() }
}
