package com.emm.justchill.shell

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import androidx.navigation3.runtime.serialization.NavKeySerializer
import androidx.savedstate.SavedState
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.navigation.BottomBarRoute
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
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.reflect.KClass
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class RouteSerializationTest {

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
    fun `exactly the four tab roots carry the bottom bar`() {
        val tabRoots: Set<KClass<out AppRoute>> = registries.flatten()
            .filter { BottomBarRoute::class.java.isAssignableFrom(it.java) }
            .toSet()

        assertEquals(
            setOf(HomeRoute::class, ReportRoute::class, AccountsRoute::class, ProfileRoute::class),
            tabRoots,
            "the bar has five slots, four of them tabs: a new BottomBarRoute swaps a tab out or it is a pushed screen",
        )
    }

    @Test
    fun `every route survives a round trip through the Android reflection serializer`() {
        val serializer: KSerializer<NavBackStack<NavKey>> =
            NavBackStackSerializer(elementSerializer = NavKeySerializer())

        samplesWithNonDefaultFields.forEach { (routeClass, route) ->
            val encoded: String = Json.encodeToString(serializer, NavBackStack<NavKey>(route))
            val decoded: NavBackStack<NavKey> = Json.decodeFromString(serializer, encoded)

            assertEquals(
                listOf<NavKey>(route),
                decoded.toList(),
                "${routeClass.render()} does not survive the reflective NavKey round trip, so " +
                    "rememberNavBackStack will fail on process-death restore. Encoded as $encoded.",
            )
        }
    }

    @Test
    fun `a pad saved while the route carried an account still restores`() {
        val serializer: KSerializer<NavBackStack<NavKey>> =
            NavBackStackSerializer(elementSerializer = NavKeySerializer())
        val pad = AddTransactionRoute(preselectedType = TransactionType.Income)
        val savedByOlderVersion: SavedState = encodeToSavedState(serializer, NavBackStack<NavKey>(pad))
        val savedFields: SavedState = checkNotNull(savedByOlderVersion.getBundle("0")?.getBundle("value"))
        savedFields.putString("preselectedAccountId", "acc-1")
        savedFields.putString("preselectedCategoryId", "cat-1")

        val restored: NavBackStack<NavKey> = decodeFromSavedState(serializer, savedByOlderVersion)

        assertEquals(listOf<NavKey>(pad), restored.toList())
    }

    @Test
    fun `a person's page saved before the route carried a name still restores`() {
        val serializer: KSerializer<NavBackStack<NavKey>> =
            NavBackStackSerializer(elementSerializer = NavKeySerializer())
        val savedByOlderVersion: String =
            """[{"type":"com.emm.justchill.feature.loan.PersonLoansRoute","value":{"personKey":"person-1"}}]"""

        val restored: NavBackStack<NavKey> = Json.decodeFromString(serializer, savedByOlderVersion)

        assertEquals(listOf<NavKey>(PersonLoansRoute(personKey = "person-1", personName = "")), restored.toList())
    }

    @Test
    fun `a person's page saved before the route carried a direction restores what they owe`() {
        val serializer: KSerializer<NavBackStack<NavKey>> =
            NavBackStackSerializer(elementSerializer = NavKeySerializer())
        val savedByOlderVersion: String =
            """[{"type":"com.emm.justchill.feature.loan.PersonLoansRoute",""" +
                """"value":{"personKey":"person-1","personName":"Ana"}}]"""

        val restored: NavBackStack<NavKey> = Json.decodeFromString(serializer, savedByOlderVersion)

        assertEquals(listOf<NavKey>(PersonLoansRoute("person-1", "Ana", LoanDirection.Lent)), restored.toList())
    }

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
