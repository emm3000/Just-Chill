package com.emm.justchill.feature.category.form

internal val CategoryWriteFailure.isAboutTheName: Boolean get() = wordsUnderTheName != null

internal val CategoryWriteFailure.wordsUnderTheName: String?
    get() = when (this) {
        CategoryWriteFailure.NameMissing -> "Escribe un nombre"
        CategoryWriteFailure.NameRepeated -> "Ya tienes una categoría con ese nombre"
        CategoryWriteFailure.NotWritten -> null
    }

internal val CategoryWriteFailure.wordsBesideTheButton: String?
    get() = when (this) {
        CategoryWriteFailure.NameMissing, CategoryWriteFailure.NameRepeated -> null
        CategoryWriteFailure.NotWritten -> "No se guardó. Prueba otra vez"
    }
