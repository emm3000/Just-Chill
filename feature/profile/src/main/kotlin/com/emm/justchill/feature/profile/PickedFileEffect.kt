package com.emm.justchill.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.emm.justchill.core.ui.navigation.PickedFile
import com.emm.justchill.core.ui.navigation.ResultSlot

@Composable
internal fun PickedFileEffect(vm: BringCopyViewModel, pickedFile: ResultSlot<PickedFile>) {
    val file: PickedFile? = pickedFile.pending
    LaunchedEffect(vm, file) {
        val intent: BringCopyIntent = file?.toIntent() ?: return@LaunchedEffect
        pickedFile.clear()
        vm.onIntent(intent)
    }
}

private fun PickedFile.toIntent(): BringCopyIntent? = when (this) {
    PickedFile.BeingRead -> null
    is PickedFile.Text -> BringCopyIntent.FilePicked(content)
    PickedFile.Unreadable -> BringCopyIntent.FileRefused(RefusedFile.Unreadable)
    PickedFile.TooLarge -> BringCopyIntent.FileRefused(RefusedFile.TooLarge)
}
