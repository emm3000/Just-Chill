package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.CaptureRoute
import com.emm.justchill.core.ui.navigation.NoticeFreeRoute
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
data class AddLoanRoute(val takenBack: TakenBackLoan? = null) : CaptureRoute

@Serializable
data class AddPaymentRoute(
    val personKey: String,
    val personName: String,
    val direction: LoanDirection,
    val takenBack: TakenBackPayment? = null,
) : CaptureRoute

@Serializable
data class EditLoanRoute(val loanId: String) : NoticeFreeRoute

@Serializable
data class EditPaymentRoute(val paymentId: String) : NoticeFreeRoute

val loanRoutes: List<KClass<out AppRoute>> = listOf(
    LoansRoute::class,
    PersonLoansRoute::class,
    AddLoanRoute::class,
    AddPaymentRoute::class,
    EditLoanRoute::class,
    EditPaymentRoute::class,
)
