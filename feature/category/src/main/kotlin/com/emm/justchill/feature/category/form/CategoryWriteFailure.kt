package com.emm.justchill.feature.category.form

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode

enum class CategoryWriteFailure { NameMissing, NameRepeated, NameReserved, NotWritten }

internal fun DomainException.toCategoryWriteFailure(): CategoryWriteFailure =
    when ((this as? DomainException.ValidationError)?.code) {
        ValidationCode.NameRequired -> CategoryWriteFailure.NameMissing
        ValidationCode.CategoryNameTaken -> CategoryWriteFailure.NameRepeated
        ValidationCode.CategoryNameReserved -> CategoryWriteFailure.NameReserved
        else -> CategoryWriteFailure.NotWritten
    }
