package com.emm.justchill.feature.profile.choose

import com.emm.justchill.feature.profile.cloud.ofWhen

private const val NOTHING_CHANGED: String = "Lo de este teléfono no cambió."

internal fun CopyRefusal.whyCopiesWereNotRead(): String = "${whatToDo()} $NOTHING_CHANGED"

internal fun CopyRefusal.title(): String = when (this) {
    CopyRefusal.Damaged -> "Esa copia está dañada"

    CopyRefusal.FromANewerApp -> "Esa copia es de una versión más nueva"

    CopyRefusal.NoConnection,
    CopyRefusal.CloudRefused,
    CopyRefusal.Unexplained,
    -> "No pudimos traer esa copia"
}

internal fun RefusedCopy.explanation(): String = when (reason) {
    CopyRefusal.Damaged -> "$NOTHING_CHANGED ${whichToTry()}"

    CopyRefusal.FromANewerApp,
    CopyRefusal.NoConnection,
    CopyRefusal.CloudRefused,
    CopyRefusal.Unexplained,
    -> "${reason.whatToDo()} $NOTHING_CHANGED"
}

internal fun RefusedCopy.wayOut(): RefusedCopyWayOut = when (reason) {
    CopyRefusal.Damaged ->
        if (hasOthers) RefusedCopyWayOut.ChooseAnother else RefusedCopyWayOut.BackToTheList

    CopyRefusal.FromANewerApp -> RefusedCopyWayOut.UpdateApp

    CopyRefusal.NoConnection,
    CopyRefusal.CloudRefused,
    CopyRefusal.Unexplained,
    -> RefusedCopyWayOut.TryAgain
}

private fun RefusedCopy.whichToTry(): String = when {
    before != null -> "Prueba con la de antes, ${before.ofWhen()}."
    hasOthers -> "Prueba con otra."
    else -> "Es la única que hay en tu cuenta."
}

private fun CopyRefusal.whatToDo(): String = when (this) {
    CopyRefusal.NoConnection -> "Revisa tu internet."

    CopyRefusal.CloudRefused -> "La nube no nos dejó leer. Prueba más tarde."

    CopyRefusal.FromANewerApp -> "Actualiza JustChill y vuelve a traerla."

    CopyRefusal.Damaged,
    CopyRefusal.Unexplained,
    -> "Espera un momento y vuelve a intentar."
}
