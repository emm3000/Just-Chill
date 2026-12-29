package com.emm.justchill.feature.transaction

import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.navigation.CaptureRoute
import com.emm.justchill.core.ui.navigation.NoticeFreeRoute
import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

@Serializable
data class AddTransactionRoute(
    val preselectedType: TransactionType? = null,
    val takenBack: TakenBackMovement? = null,
) : CaptureRoute

@Serializable
data class EditTransactionRoute(val transactionId: String) : CaptureRoute

@Serializable
data class SplitSpendRoute(val transactionId: String) : NoticeFreeRoute

val transactionRoutes: List<KClass<out AppRoute>> = listOf(
    AddTransactionRoute::class,
    EditTransactionRoute::class,
    SplitSpendRoute::class,
)
