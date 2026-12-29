package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.FormAwaitingResultRoute
import com.emm.justchill.core.ui.navigation.FormRoute
import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

@Serializable
data object LoansRoute : BottomBarRoute

@Serializable
data class PersonLoansRoute(
    val personKey: String,
    val personName: String = "",
    val direction: LoanDirection = LoanDirection.Lent,
) : AppRoute

@Serializable
data class AddLoanRoute(val takenBack: TakenBackLoan? = null) : FormAwaitingResultRoute

@Serializable
data class AddPaymentRoute(
    val personKey: String,
    val personName: String,
    val direction: LoanDirection,
    val takenBack: TakenBackPayment? = null,
) : FormAwaitingResultRoute

@Serializable
data class EditLoanRoute(val loanId: String) : FormRoute

@Serializable
data class EditPaymentRoute(val paymentId: String) : FormRoute

val loanRoutes: List<KClass<out AppRoute>> = listOf(
    LoansRoute::class,
    PersonLoansRoute::class,
    AddLoanRoute::class,
    AddPaymentRoute::class,
    EditLoanRoute::class,
    EditPaymentRoute::class,
)
