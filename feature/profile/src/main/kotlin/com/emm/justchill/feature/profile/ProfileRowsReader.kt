package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.limit.MonthlyLimitRepository
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.DriveCopyMemory
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.feature.profile.drive.rowLine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone

class ProfileRowsReader(
    private val todayFlow: TodayFlow,
    private val monthlyLimitRepository: MonthlyLimitRepository,
    private val categoryRepository: CategoryRepository,
    private val accountRepository: AccountRepository,
    private val driveAvailability: BackupAvailability,
    private val driveCopyMemory: DriveCopyMemory,
    private val zone: TimeZone,
) {

    @OptIn(ExperimentalCoroutinesApi::class)
    fun limitOfThisMonth(): Flow<Money?> = todayFlow()
        .map(YearMonth::of)
        .distinctUntilChanged()
        .flatMapLatest(monthlyLimitRepository::inForceIn)

    fun driveCopyLine(): String? =
        if (driveAvailability.isAvailable) driveCopyMemory.rowLine(todayFlow.today(), zone) else null

    fun categoryCount(): Flow<Int> = categoryRepository.all().map { categories: List<Category> -> categories.size }

    fun accountNames(): Flow<List<String>> =
        accountRepository.all().map { accounts: List<Account> -> accounts.map(Account::name) }
}
