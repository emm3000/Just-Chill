package com.emm.justchill.feature.loan.editor

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode

internal fun DomainException.toSaveFailure(): LoanWriteFailure =
    when ((this as? DomainException.ValidationError)?.code) {
        ValidationCode.DateInTheFuture -> LoanWriteFailure.DayAhead

        ValidationCode.LoansChangedMeanwhile,
        ValidationCode.TotalBelowPaid,
        ValidationCode.PaymentExceedsBalance,
        -> LoanWriteFailure.ChangedMeanwhile

        else -> LoanWriteFailure.NotSaved
    }
