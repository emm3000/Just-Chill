package com.emm.justchill.feature.loan.editor

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode

internal fun DomainException.toSaveFailure(): LoanOrPaymentWriteFailure =
    when ((this as? DomainException.ValidationError)?.code) {
        ValidationCode.DateInTheFuture -> LoanOrPaymentWriteFailure.DayAhead

        ValidationCode.LoansChangedMeanwhile,
        ValidationCode.TotalBelowPaid,
        ValidationCode.PaymentExceedsBalance,
        -> LoanOrPaymentWriteFailure.ChangedMeanwhile

        else -> LoanOrPaymentWriteFailure.NotSaved
    }
