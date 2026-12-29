package com.emm.justchill.feature.transaction

import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.navigation.FormAwaitingResultRoute
import com.emm.justchill.core.ui.navigation.FormRoute
import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

@Serializable
data class AddTransactionRoute(
    val preselectedType: TransactionType? = null,
    val takenBack: TakenBackMovement? = null,
) : FormAwaitingResultRoute

@Serializable
data class EditTransactionRoute(val transactionId: String) : FormAwaitingResultRoute

@Serializable
data class SplitSpendRoute(val transactionId: String) : FormRoute

val transactionRoutes: List<KClass<out AppRoute>> = listOf(
    AddTransactionRoute::class,
    EditTransactionRoute::class,
    SplitSpendRoute::class,
)
