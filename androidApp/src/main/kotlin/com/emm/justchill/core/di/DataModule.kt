package com.emm.justchill.core.di

import com.emm.justchill.core.backup.DefaultBackupEraser
import com.emm.justchill.core.backup.DefaultBackupPruner
import com.emm.justchill.core.backup.DefaultBackupRepository
import com.emm.justchill.core.backup.DefaultBackupUploader
import com.emm.justchill.core.backup.DefaultBackupVerifier
import com.emm.justchill.core.backup.DefaultCloudSnapshots
import com.emm.justchill.core.backup.DefaultSnapshotFileReader
import com.emm.justchill.core.backup.DefaultSnapshotReader
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.account.AccountLocalDataSource
import com.emm.justchill.core.database.account.AccountMovementCountsLocalDataSource
import com.emm.justchill.core.database.account.DefaultAccountMovementCountsRepository
import com.emm.justchill.core.database.account.DefaultAccountRepository
import com.emm.justchill.core.database.backup.SqlDelightSnapshotStore
import com.emm.justchill.core.database.category.CategoryLocalDataSource
import com.emm.justchill.core.database.category.CategoryUsageLocalDataSource
import com.emm.justchill.core.database.category.DefaultCategoryRepository
import com.emm.justchill.core.database.category.DefaultCategoryUsageRepository
import com.emm.justchill.core.database.category.DefaultMovementCountsRepository
import com.emm.justchill.core.database.category.MovementCountsLocalDataSource
import com.emm.justchill.core.database.limit.DefaultMonthlyLimitRepository
import com.emm.justchill.core.database.limit.MonthlyLimitLocalDataSource
import com.emm.justchill.core.database.loan.DefaultLoanPaymentRepository
import com.emm.justchill.core.database.loan.DefaultLoanPaymentUndoRepository
import com.emm.justchill.core.database.loan.DefaultLoanRepository
import com.emm.justchill.core.database.loan.DefaultLoanUndoRepository
import com.emm.justchill.core.database.loan.DefaultPersonBalanceRepository
import com.emm.justchill.core.database.loan.DefaultPersonLoansRepository
import com.emm.justchill.core.database.loan.DefaultPersonPaymentRepository
import com.emm.justchill.core.database.loan.LoanLocalDataSource
import com.emm.justchill.core.database.loan.LoanPaymentLocalDataSource
import com.emm.justchill.core.database.loan.LoanPaymentUndoLocalDataSource
import com.emm.justchill.core.database.loan.LoanUndoLocalDataSource
import com.emm.justchill.core.database.loan.PersonBalanceLocalDataSource
import com.emm.justchill.core.database.loan.PersonLoansLocalDataSource
import com.emm.justchill.core.database.loan.PersonPaymentLocalDataSource
import com.emm.justchill.core.database.seed.shippedLedgerSeeds
import com.emm.justchill.core.database.split.DefaultSpendSplitRepository
import com.emm.justchill.core.database.split.SpendSplitLocalDataSource
import com.emm.justchill.core.database.transaction.DefaultMonthLedgerRepository
import com.emm.justchill.core.database.transaction.DefaultTransactionRepository
import com.emm.justchill.core.database.transaction.DefaultTransactionSearchRepository
import com.emm.justchill.core.database.transaction.DefaultTransactionStatsRepository
import com.emm.justchill.core.database.transaction.DefaultTransactionUndoRepository
import com.emm.justchill.core.database.transaction.MonthLedgerLocalDataSource
import com.emm.justchill.core.database.transaction.TransactionLocalDataSource
import com.emm.justchill.core.database.transaction.TransactionStatsLocalDataSource
import com.emm.justchill.core.database.transaction.TransactionUndoLocalDataSource
import com.emm.justchill.core.domain.account.AccountMovementCountsRepository
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryUsageRepository
import com.emm.justchill.core.domain.category.GetCategoryOrderUseCase
import com.emm.justchill.core.domain.category.MovementCountsRepository
import com.emm.justchill.core.domain.limit.MonthlyLimitRepository
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.LoanPaymentUndoRepository
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.LoanUndoRepository
import com.emm.justchill.core.domain.loan.PersonBalanceRepository
import com.emm.justchill.core.domain.loan.PersonLoansRepository
import com.emm.justchill.core.domain.loan.PersonPaymentRepository
import com.emm.justchill.core.domain.shared.backup.BackupEraser
import com.emm.justchill.core.domain.shared.backup.BackupPruner
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.BackupUploader
import com.emm.justchill.core.domain.shared.backup.BackupVerifier
import com.emm.justchill.core.domain.shared.backup.LiveLedger
import com.emm.justchill.core.domain.shared.backup.SnapshotFileReader
import com.emm.justchill.core.domain.shared.backup.SnapshotReader
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshots
import com.emm.justchill.core.domain.split.SpendSplitRepository
import com.emm.justchill.core.domain.transaction.MonthLedgerRepository
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionSearchRepository
import com.emm.justchill.core.domain.transaction.TransactionStatsRepository
import com.emm.justchill.core.domain.transaction.TransactionUndoRepository
import com.emm.justchill.core.ioDispatcher
import com.emm.justchill.core.preferences.AppPreferences
import com.emm.justchill.core.preferences.FirstLaunchSeenOnRestore
import com.emm.justchill.core.preferences.ThemePreference
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val dataModule: Module = module {
    single { LedgerDatabase(database = get(), io = ioDispatcher) }
    single { AppPreferences(get()) }
    single { ThemePreference(get()) }

    factoryOf(::CategoryLocalDataSource)
    factoryOf(::CategoryUsageLocalDataSource)
    factoryOf(::MovementCountsLocalDataSource)
    factoryOf(::TransactionLocalDataSource)
    factoryOf(::MonthLedgerLocalDataSource)
    factoryOf(::TransactionUndoLocalDataSource)
    factoryOf(::TransactionStatsLocalDataSource)
    factoryOf(::AccountLocalDataSource)
    factoryOf(::AccountMovementCountsLocalDataSource)
    factoryOf(::LoanLocalDataSource)
    factoryOf(::LoanUndoLocalDataSource)
    factoryOf(::LoanPaymentLocalDataSource)
    factoryOf(::LoanPaymentUndoLocalDataSource)
    factoryOf(::PersonBalanceLocalDataSource)
    factoryOf(::PersonLoansLocalDataSource)
    factoryOf(::PersonPaymentLocalDataSource)
    factoryOf(::SpendSplitLocalDataSource)
    factoryOf(::MonthlyLimitLocalDataSource)

    factoryOf(::DefaultTransactionRepository) { bind<TransactionRepository>() }
    factoryOf(::DefaultTransactionSearchRepository) { bind<TransactionSearchRepository>() }
    factoryOf(::DefaultMonthLedgerRepository) { bind<MonthLedgerRepository>() }
    factoryOf(::DefaultTransactionUndoRepository) { bind<TransactionUndoRepository>() }
    factoryOf(::DefaultTransactionStatsRepository) { bind<TransactionStatsRepository>() }
    factoryOf(::DefaultCategoryRepository) { bind<CategoryRepository>() }
    factoryOf(::DefaultCategoryUsageRepository) { bind<CategoryUsageRepository>() }
    factoryOf(::GetCategoryOrderUseCase)
    factoryOf(::DefaultMovementCountsRepository) { bind<MovementCountsRepository>() }
    factoryOf(::DefaultAccountRepository) { bind<AccountRepository>() }
    factoryOf(::DefaultAccountMovementCountsRepository) { bind<AccountMovementCountsRepository>() }
    factoryOf(::DefaultLoanRepository) { bind<LoanRepository>() }
    factoryOf(::DefaultLoanUndoRepository) { bind<LoanUndoRepository>() }
    factoryOf(::DefaultLoanPaymentRepository) { bind<LoanPaymentRepository>() }
    factoryOf(::DefaultLoanPaymentUndoRepository) { bind<LoanPaymentUndoRepository>() }
    factoryOf(::DefaultPersonBalanceRepository) { bind<PersonBalanceRepository>() }
    factoryOf(::DefaultPersonLoansRepository) { bind<PersonLoansRepository>() }
    factoryOf(::DefaultPersonPaymentRepository) { bind<PersonPaymentRepository>() }
    factoryOf(::DefaultSpendSplitRepository) { bind<SpendSplitRepository>() }
    factoryOf(::DefaultMonthlyLimitRepository) { bind<MonthlyLimitRepository>() }
    factoryOf(::SqlDelightSnapshotStore) { bind<LiveLedger>() }
    factory<SnapshotStore> { FirstLaunchSeenOnRestore(store = get<SqlDelightSnapshotStore>(), preferences = get()) }
    factoryOf(::DefaultSnapshotReader) { bind<SnapshotReader>() }
    factoryOf(::DefaultSnapshotFileReader) { bind<SnapshotFileReader>() }
    single { shippedLedgerSeeds() }
    factoryOf(::DefaultBackupRepository) { bind<BackupRepository>() }

    factory<BackupUploader> { DefaultBackupUploader(get()) }
    factory<BackupVerifier> { DefaultBackupVerifier(get()) }
    factory<BackupPruner> { DefaultBackupPruner(get(), get(), get()) }
    factory<CloudSnapshots> { DefaultCloudSnapshots(get(), get(), get()) }
    factory<BackupEraser> { DefaultBackupEraser(get(), get()) }
}
