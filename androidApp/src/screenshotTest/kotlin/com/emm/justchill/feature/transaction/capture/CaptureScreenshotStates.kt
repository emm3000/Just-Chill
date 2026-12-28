package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryOrder
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.presentation.category.CategoryIcon
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

private const val PREVIEW_YEAR: Int = 2026
private const val PREVIEW_DAY: Int = 23

private val spendCategories: List<Category> = listOf(
    spend("Comida", CategoryIcon.Food, "orange"),
    spend("Transporte", CategoryIcon.Bus, "blue"),
    spend("Mercado", CategoryIcon.Groceries, "green"),
    spend("Salidas", CategoryIcon.Party, "pink"),
    spend("Casa", CategoryIcon.Home, "purple"),
    spend("Salud", CategoryIcon.Hospital, "red"),
    spend("Servicios básicos", CategoryIcon.Utilities, "yellow"),
    spend("Ropa", CategoryIcon.Clothes, "teal"),
    spend("Estudios", CategoryIcon.Books, "brown"),
    spend("Regalos", CategoryIcon.Gift, "gray"),
)

private fun spend(name: String, icon: CategoryIcon, colorId: String): Category = Category(
    categoryId = CategoryId(name),
    name = name,
    icon = icon.id,
    color = colorId,
    categoryType = CategoryType.Spend,
)

internal fun populatedCaptureState(): AddTransactionUiState = AddTransactionUiState(
    today = LocalDate(PREVIEW_YEAR, Month.SEPTEMBER, PREVIEW_DAY),
    typed = TypedAmount("18"),
    catalog = PadCatalog.Loaded(
        accounts = listOf(Account(accountId = AccountId("yape"), name = "Yape", type = AccountType.Wallet)),
        lastUsedAccountId = null,
        categoryOrders = mapOf(CategoryType.Spend to CategoryOrder(spendCategories, lastSavedFirst = emptyList())),
    ),
)

internal fun noAccountsCaptureState(): AddTransactionUiState = populatedCaptureState().copy(
    catalog = PadCatalog.Loaded(
        accounts = emptyList(),
        lastUsedAccountId = null,
        categoryOrders = mapOf(CategoryType.Spend to CategoryOrder(spendCategories, lastSavedFirst = emptyList())),
    ),
)
