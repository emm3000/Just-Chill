package com.emm.justchill.feature.transaction.capture

sealed interface SaveAttempt {

    data object None : SaveAttempt

    data class Refused(val missing: MissingField) : SaveAttempt

    data object Running : SaveAttempt

    data object Failed : SaveAttempt

    data class AlreadyNoted(val canNoteAnother: Boolean) : SaveAttempt

    data class Done(val movement: SavedMovement) : SaveAttempt
}
