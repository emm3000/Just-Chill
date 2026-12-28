package com.emm.justchill.feature.loan.editor

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode

internal fun DomainException.toSaveFailure(): EditorWriteFailure =
    when ((this as? DomainException.ValidationError)?.code) {
        ValidationCode.DateInTheFuture -> EditorWriteFailure.DayAhead

        ValidationCode.LoansChangedMeanwhile,
        ValidationCode.TotalBelowPaid,
        ValidationCode.PaymentExceedsBalance,
        -> EditorWriteFailure.ChangedMeanwhile

        else -> EditorWriteFailure.NotSaved
    }
