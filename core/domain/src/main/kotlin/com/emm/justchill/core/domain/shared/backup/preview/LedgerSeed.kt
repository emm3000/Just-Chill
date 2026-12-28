package com.emm.justchill.core.domain.shared.backup.preview

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.category.Category

data class LedgerSeed(val accounts: Set<Account>, val categories: Set<Category>)
