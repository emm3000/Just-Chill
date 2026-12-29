package com.emm.justchill.core

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import app.cash.sqldelight.Transacter
import app.cash.sqldelight.db.SqlDriver
import com.emm.justchill.core.backup.BackupOrchestrator
import com.emm.justchill.core.backup.BackupRecord
import com.emm.justchill.core.backup.BackupRecordLock
import com.emm.justchill.core.backup.PublishedHealth
import com.emm.justchill.core.backup.SignedInAccount
import com.emm.justchill.core.backup.SnapshotCycle
import com.emm.justchill.core.backup.auth.SessionBoundWork
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.domain.auth.DeleteUserAccountUseCase
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import com.emm.justchill.core.presentation.mvi.DefectReports
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.UiEffect
import com.emm.justchill.core.presentation.mvi.UiIntent
import com.emm.justchill.core.presentation.mvi.UiState
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.feature.category.addcategory.AddCategoryViewModel
import com.emm.justchill.feature.category.editcategory.EditCategoryViewModel
import com.emm.justchill.feature.loan.AddPaymentRoute
import com.emm.justchill.feature.loan.addloan.AddLoanViewModel
import com.emm.justchill.feature.loan.addpayment.AddPaymentViewModel
import com.emm.justchill.feature.loan.editloan.EditLoanViewModel
import com.emm.justchill.feature.loan.editpayment.EditPaymentViewModel
import com.emm.justchill.feature.loan.personloans.PersonLoansViewModel
import com.emm.justchill.feature.profile.choose.ChooseCopyRoute
import com.emm.justchill.feature.profile.choose.ChooseCopyViewModel
import com.emm.justchill.feature.report.CategoryReportRoute
import com.emm.justchill.feature.report.categoryreport.CategoryReportViewModel
import com.emm.justchill.feature.transaction.capture.AddTransactionViewModel
import com.emm.justchill.feature.transaction.edit.EditTransactionViewModel
import com.emm.justchill.feature.transaction.split.SplitSpendViewModel
import com.russhwolf.settings.SettingsInitializer
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.core.Koin
import org.koin.core.annotation.KoinInternalApi
import org.koin.core.definition.BeanDefinition
import org.koin.core.parameter.ParametersDefinition
import org.koin.core.parameter.parametersOf
import org.koin.core.qualifier.Qualifier
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.lang.reflect.Field
import kotlin.reflect.KClass
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(KoinInternalApi::class)
class AppGraphKoinTest {

    private lateinit var koin: Koin

    private val mainThatOnlyQueues: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(mainThatOnlyQueues)

    @Before
    fun setUp() {
        SettingsInitializer().create(mockk<Context>(relaxed = true))
        koin = koinApplication { modules(appModules(testPlatformModule)) }.koin
    }

    @After
    fun tearDown() {
        DefectReports.sendTo(null)
        koin.closeGraph()
    }

    @Test
    fun `every definition in the app graph resolves`() {
        val boundTypes: List<Pair<KClass<*>, Qualifier?>> = koin.boundTypes()
        val failures: MutableList<String> = mutableListOf()

        for ([type, qualifier] in boundTypes) {
            @Suppress("TooGenericExceptionCaught")
            try {
                koin.get<Any>(type, qualifier, runtimeParametersFor(type))
            } catch (e: Exception) {
                failures += "${describe(type, qualifier)} -> ${e.rootCauseMessage()}"
            }
        }

        assertTrue(
            failures.isEmpty(),
            "${failures.size} of ${boundTypes.size} bindings failed to resolve:\n" +
                failures.joinToString("\n") { "  - $it" },
        )
        assertTrue(
            boundTypes.size >= MIN_EXPECTED_BINDINGS,
            "Only ${boundTypes.size} bindings were discovered; the registry sweep looks broken.",
        )
    }

    @Test
    fun `every ViewModel is registered and resolves with its navigation parameters`() {
        val registered: Set<String> = koin.definitions()
            .filter { ViewModel::class.java.isAssignableFrom(it.primaryType.java) }
            .mapNotNull { it.primaryType.simpleName }
            .toSet()

        assertEquals(
            EXPECTED_VIEW_MODELS,
            registered.toSortedSet(),
            "The set of ViewModels registered in appModules() changed.",
        )

        registered.forEach { name ->
            val definition: BeanDefinition<*> = koin.definitions().first { it.primaryType.simpleName == name }
            val viewModel: Any = koin.get(
                definition.primaryType,
                definition.qualifier,
                runtimeParametersFor(definition.primaryType),
            )
            assertTrue(viewModel is ViewModel, "$name did not resolve to a ViewModel.")
        }
    }

    @Test
    fun `every single bootstrapAppGraph resolves is bound`() {
        koin.get<BackupOrchestrator>()
    }

    @Test
    fun `the start of the app sends the defects of its ViewModels to the logger of the graph`() {
        val defects: MutableList<Throwable?> = mutableListOf()
        val logger: DiagnosticsLogger = object : DiagnosticsLogger {
            override fun warn(message: String, throwable: Throwable?) {
                defects += throwable
            }
        }
        koin.loadModules(
            listOf(
                module {
                    single<DiagnosticsLogger> { logger }
                    single<BackupAvailability> { FakeBackupAvailability(isAvailable = false) }
                },
            ),
        )

        bootstrapAppGraph(koin)
        FailingViewModel().onIntent(Fail)
        mainThatOnlyQueues.scheduler.advanceUntilIdle()

        assertEquals("a defect", defects.single()?.message)
    }

    @Test
    fun `the backup controller port is the orchestrator single, not a second instance`() {
        assertSame(koin.get<BackupOrchestrator>(), koin.get<BackupController>())
    }

    @Test
    fun `a sign-out ends the same work that a backup registers`() {
        assertSame(koin.get<SessionBoundWork>(), koin.get<SessionBoundWork>())
    }

    @Test
    fun `an upload and an account deletion wait on the same lock`() {
        assertSame(
            remoteWriteMutexOf(koin.get<SnapshotCycle>()),
            remoteWriteMutexOf(koin.get<DeleteUserAccountUseCase>()),
        )
    }

    private fun remoteWriteMutexOf(owner: Any): Any? = owner::class.java.declaredFields
        .single { it.type == RemoteWriteMutex::class.java }
        .apply { isAccessible = true }
        .get(owner)

    @Test
    fun `every part of the backup shares one account, one health, one record and one lock`() {
        val shared: Set<Class<*>> = setOf(
            SignedInAccount::class.java,
            PublishedHealth::class.java,
            BackupRecord::class.java,
            BackupRecordLock::class.java,
        )

        val holders: List<Pair<Any, Field>> = koin.ownFields { type: Class<*> -> type in shared }

        assertEquals(shared, holders.map { [_, field] -> field.type }.toSet())
        holders.forEach { [owner, field] ->
            assertSame(
                koin.get<Any>(field.type.kotlin),
                field.get(owner),
                "${owner::class.java.simpleName}.${field.name}",
            )
        }
    }

    @Test
    fun `every graph-built class holds the Clock and TimeZone the graph bound`() {
        val boundClock: Clock = object : Clock {
            override fun now(): Instant = Instant.parse("2026-08-11T15:04:05Z")
        }
        val boundZone: TimeZone = TimeZoneContext.System.get("Asia/Karachi")

        val overridden: Koin = koinApplication {
            modules(
                appModules(testPlatformModule) + module {
                    factory<Clock> { boundClock }
                    factory { boundZone }
                },
            )
        }.koin

        val timeFields: List<Pair<Any, Field>> = try {
            overridden.ownTimeFields()
        } finally {
            overridden.closeGraph()
        }

        val mismatches: List<String> = timeFields
            .filter { [owner, field] -> field.get(owner) !== expectedFor(field, boundClock, boundZone) }
            .map { [owner, field] ->
                "${owner::class.java.simpleName}.${field.name} holds " +
                    "${field.get(owner)?.let { it::class.java.name }} instead of the bound instance"
            }

        assertTrue(
            mismatches.isEmpty(),
            "${mismatches.size} class(es) did not receive the bound Clock/TimeZone — the Koin block " +
                "that builds them passes a default or its own instance instead of get():\n" +
                mismatches.joinToString("\n") { "  - $it" },
        )
        assertTrue(
            timeFields.size >= MIN_EXPECTED_TIME_FIELDS,
            "Only ${timeFields.size} Clock/TimeZone fields were inspected; the reflection sweep looks broken.",
        )
    }

    @Test
    fun `only the ledger database holds the generated database, so no data source leaves its dispatcher`() {
        val holders: Set<String> = koin.definitions()
            .map { definition ->
                koin.get<Any>(
                    definition.primaryType,
                    definition.qualifier,
                    runtimeParametersFor(definition.primaryType),
                )::class.java
            }
            .filter { type: Class<*> -> type.name.startsWith(OWN_PACKAGE_PREFIX) && type != generatedDatabase }
            .filter { type: Class<*> -> type.declaredFields.any { field: Field -> field.reachesTheDatabase() } }
            .map { type: Class<*> -> type.simpleName }
            .toSet()

        assertEquals(setOf("LedgerDatabase"), holders)
    }

    @Test
    fun `the ledger database reads on the I O dispatcher`() {
        val dispatcher: Any? = LedgerDatabase::class.java.declaredFields
            .single { field: Field -> field.type == CoroutineDispatcher::class.java }
            .apply { isAccessible = true }
            .get(koin.get<LedgerDatabase>())

        assertSame<Any?>(Dispatchers.IO, dispatcher)
    }

    private val generatedDatabase: Class<*>
        get() = koin.get<JustChillDatabase>()::class.java

    private fun Field.reachesTheDatabase(): Boolean =
        Transacter::class.java.isAssignableFrom(type) || SqlDriver::class.java.isAssignableFrom(type)

    private fun Koin.ownTimeFields(): List<Pair<Any, Field>> =
        ownFields { type: Class<*> -> type == Clock::class.java || type == TimeZone::class.java }

    private fun Koin.ownFields(isWanted: (Class<*>) -> Boolean): List<Pair<Any, Field>> = definitions()
        .map { definition: BeanDefinition<*> ->
            get<Any>(definition.primaryType, definition.qualifier, runtimeParametersFor(definition.primaryType))
        }
        .filter { instance: Any -> instance::class.java.name.startsWith(OWN_PACKAGE_PREFIX) }
        .flatMap { instance: Any ->
            instance::class.java.declaredFields
                .filter { field: Field -> isWanted(field.type) }
                .onEach { field: Field -> field.isAccessible = true }
                .map { field: Field -> instance to field }
        }

    private fun expectedFor(field: Field, boundClock: Clock, boundZone: TimeZone): Any =
        if (field.type == Clock::class.java) boundClock else boundZone

    private fun Koin.boundTypes(): List<Pair<KClass<*>, Qualifier?>> = definitions()
        .flatMap { definition ->
            (listOf(definition.primaryType) + definition.secondaryTypes).map { it to definition.qualifier }
        }
        .distinct()

    private fun Koin.definitions(): List<BeanDefinition<*>> = instanceRegistry.instances.values
        .distinct()
        .map { it.beanDefinition }

    private fun runtimeParametersFor(type: KClass<*>): ParametersDefinition? = RUNTIME_PARAMETERS[type]

    private fun describe(type: KClass<*>, qualifier: Qualifier?): String =
        if (qualifier == null) type.simpleName.orEmpty() else "${type.simpleName}(${qualifier.value})"

    private fun Exception.rootCauseMessage(): String {
        var root: Throwable = this
        while (root.cause != null && root.cause !== root) {
            root = checkNotNull(root.cause)
        }
        return (root.message ?: root::class.simpleName.orEmpty()).lineSequence().first().trim()
    }

    private companion object {

        const val MIN_EXPECTED_BINDINGS: Int = 80

        const val OWN_PACKAGE_PREFIX: String = "com.emm."

        const val MIN_EXPECTED_TIME_FIELDS: Int = 20

        val EXPECTED_VIEW_MODELS: Set<String> = sortedSetOf(
            "AccountsViewModel",
            "AddCategoryViewModel",
            "AddLoanViewModel",
            "AddPaymentViewModel",
            "AddTransactionViewModel",
            "AuthViewModel",
            "CategoriesViewModel",
            "CategoryReportViewModel",
            "ChooseCopyViewModel",
            "CloudCopyViewModel",
            "EditCategoryViewModel",
            "EditLoanViewModel",
            "EditPaymentViewModel",
            "EditTransactionViewModel",
            "HomeViewModel",
            "IdentityViewModel",
            "LimitPadViewModel",
            "LoansViewModel",
            "PersonLoansViewModel",
            "ProfileViewModel",
            "ReportViewModel",
            "SearchViewModel",
            "SplitSpendViewModel",
        )

        val RUNTIME_PARAMETERS: Map<KClass<*>, ParametersDefinition> = mapOf(
            AddTransactionViewModel::class to { parametersOf(SavedStateHandle()) },
            AddCategoryViewModel::class to { parametersOf(CategoryType.Spend, "Test Category") },
            CategoryReportViewModel::class to {
                parametersOf(CategoryReportRoute("test-category-id", "Test Category", year = 2026, monthNumber = 12))
            },
            ChooseCopyViewModel::class to { parametersOf(ChooseCopyRoute()) },
            EditCategoryViewModel::class to { parametersOf("test-category-id") },
            EditTransactionViewModel::class to { parametersOf("test-transaction-id") },
            SplitSpendViewModel::class to { parametersOf("test-transaction-id") },
            PersonLoansViewModel::class to { parametersOf("test-person-key", "Test Person", LoanDirection.Lent) },
            EditPaymentViewModel::class to { parametersOf("test-payment-id") },
            AddLoanViewModel::class to { parametersOf(SavedStateHandle()) },
            AddPaymentViewModel::class to {
                parametersOf(AddPaymentRoute("test-person-key", "Test Person", LoanDirection.Lent), SavedStateHandle())
            },
            EditLoanViewModel::class to { parametersOf("test-loan-id") },
        )
    }
}

private object NoState : UiState

private object Fail : UiIntent

private object NoEffect : UiEffect

private class FailingViewModel : MviViewModel<NoState, Fail, NoEffect>(NoState) {

    override fun onIntent(intent: Fail) {
        launchSafe(onError = { null }) { error("a defect") }
    }
}
