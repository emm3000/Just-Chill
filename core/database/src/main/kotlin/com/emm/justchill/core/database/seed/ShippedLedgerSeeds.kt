package com.emm.justchill.core.database.seed

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeed
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeeds

internal const val EVERY_SEEDED_ROW_IS_OLDER: Long = 1_736_800_001_000L

private val categoriesOfTheFirstSeed: Set<Category> = setOf(
    spend("c3c1d0a2-8f12-4b9e-9a36-1c4d2f0b2f01", "Supermercado", "groceries", "green"),
    spend("9d2a0c6e-9d3b-4a2e-9d71-1a3e8d5a6b02", "Restaurantes", "food", "orange"),
    spend("b1f7c9d4-3f2b-4f8c-a98e-6a7b8c9d0a03", "Comida rápida", "fast_food", "red"),
    spend("e2d9a7f3-1c3b-4c1a-b7a4-5c8d2f1a0b04", "Café", "coffee", "brown"),
    spend("f1a9b2d3-6c4a-4d9a-9b2c-3f1a4d5e6f05", "Bar", "bar", "purple"),
    spend("a1b2c3d4-5f6a-4e9a-b1c2-3d4e5f6a7b06", "Transporte", "car", "blue"),
    spend("b2c3d4e5-6a7b-4c9d-a1b2-c3d4e5f607", "Taxi", "taxi", "yellow"),
    spend("c3d4e5f6-7a8b-4d9e-b1c2-d3e4f5a608", "Transporte público", "bus", "teal"),
    spend("d4e5f6a7-8b9c-4e1f-c2d3-e4f5a6b709", "Gasolina", "fuel", "orange"),
    spend("e5f6a7b8-9c1d-4f2e-d3e4-f5a6b7c80a", "Estacionamiento", "parking", "gray"),
    spend("f6a7b8c9-1d2e-4a3b-e4f5-a6b7c8d90b", "Alquiler", "rent", "purple"),
    spend("a7b8c9d1-2e3f-4b4c-f5a6-b7c8d9e10c", "Servicios básicos", "utilities", "yellow"),
    spend("b8c9d1e2-3f4a-4c5d-a6b7-c8d9e1f20d", "Internet", "internet", "blue"),
    spend("c9d1e2f3-4a5b-4d6e-b7c8-d9e1f2a30e", "Reparaciones del hogar", "repairs", "brown"),
    spend("d1e2f3a4-5b6c-4e7f-c8d9-e1f2a3b40f", "Limpieza", "cleaning", "teal"),
    income("e2f3a4b5-6c7d-4f8a-d9e1-f2a3b4c501", "Sueldo", "salary", "green"),
    income("f3a4b5c6-7d8e-4a9b-e1f2-a3b4c5d602", "Freelance", "freelance", "blue"),
    income("a4b5c6d7-8e9f-4b1c-f2a3-b4c5d6e703", "Inversiones", "investment", "purple"),
    income("b5c6d7e8-9f1a-4c2d-a3b4-c5d6e7f804", "Ahorros", "savings", "teal"),
    spend("c6d7e8f9-1a2b-4d3e-b4c5-d6e7f8a905", "Tarjeta de crédito", "credit_card", "red"),
)

private val incomeCategoriesAddedInTheSecondSeed: Set<Category> = setOf(
    income("08aa808c-0165-4bdc-a15d-8b49a073dee0", "Ventas", "shopping", "blue"),
    income("b9625963-dbb7-4c76-8393-e0bd15f12b3c", "Propinas", "tips", "yellow"),
    income("ee8698c7-5c11-419d-a6bb-0242e931c6b0", "Otros", "wallet", "gray"),
)

private val categoriesOfTheNocheSeed: Set<Category> = setOf(
    spend("9d2a0c6e-9d3b-4a2e-9d71-1a3e8d5a6b02", "Comida", "food", "orange"),
    spend("a1b2c3d4-5f6a-4e9a-b1c2-3d4e5f6a7b06", "Transporte", "car", "blue"),
    spend("c3c1d0a2-8f12-4b9e-9a36-1c4d2f0b2f01", "Mercado", "groceries", "green"),
    spend("f31e1909-e932-43a7-a2fc-e0557451aac5", "Salidas", "party", "pink"),
    spend("09c7773a-a191-42b2-9417-a9b995ab6f3d", "Casa", "home", "purple"),
    spend("10b3cefe-2596-4d83-b7d3-78d0a635c23a", "Salud", "hospital", "red"),
    spend("a7b8c9d1-2e3f-4b4c-f5a6-b7c8d9e10c", "Servicios", "utilities", "yellow"),
    spend("1ba72ee1-415e-4a08-bae4-a14a007a0da8", "Ropa", "clothes", "teal"),
    spend("75cb7353-7497-4654-a4d0-f1aa9f6cf791", "Estudios", "education", "brown"),
    spend("af82f121-30f3-4331-bb7f-c726f2a4af3c", "Regalos", "gift", "pink"),
    spend("22055941-7de6-43f4-97ed-0d0bcb305b39", "Otros", "wallet", "gray"),
    income("e2f3a4b5-6c7d-4f8a-d9e1-f2a3b4c501", "Sueldo", "salary", "green"),
    income("08aa808c-0165-4bdc-a15d-8b49a073dee0", "Ventas", "shopping", "blue"),
    income("b9625963-dbb7-4c76-8393-e0bd15f12b3c", "Propinas", "tips", "yellow"),
    income("ee8698c7-5c11-419d-a6bb-0242e931c6b0", "Otros", "wallet", "gray"),
)

private val accountOfTheNocheSeed: Account = Account(
    accountId = AccountId("ec1cf1d3-48e3-4237-9aa0-1dd9be3e6da3"),
    name = "Efectivo",
    type = AccountType.Cash,
)

fun shippedLedgerSeeds(): LedgerSeeds = LedgerSeeds(
    listOf(
        LedgerSeed(accounts = emptySet(), categories = categoriesOfTheFirstSeed),
        LedgerSeed(accounts = emptySet(), categories = categoriesOfTheFirstSeed + incomeCategoriesAddedInTheSecondSeed),
        LedgerSeed(accounts = setOf(accountOfTheNocheSeed), categories = categoriesOfTheNocheSeed),
    ),
)

private fun spend(id: String, name: String, icon: String, color: String): Category =
    Category(CategoryId(id), name, icon, color, CategoryType.Spend)

private fun income(id: String, name: String, icon: String, color: String): Category =
    Category(CategoryId(id), name, icon, color, CategoryType.Income)
