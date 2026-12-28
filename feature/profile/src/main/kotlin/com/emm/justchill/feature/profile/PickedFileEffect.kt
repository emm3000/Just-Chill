package com.emm.justchill.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.emm.justchill.core.ui.navigation.PickedFile
import com.emm.justchill.core.ui.navigation.ResultSlot

@Composable
internal fun PickedFileEffect(vm: ProfileViewModel, pickedFile: ResultSlot<PickedFile>) {
    val file: PickedFile? = pickedFile.pending
    LaunchedEffect(vm, file) {
        if (file != null) {
            pickedFile.clear()
            vm.onIntent(file.toIntent())
        }
    }
}

private fun PickedFile.toIntent(): ProfileIntent = when (this) {
    is PickedFile.Text -> ProfileIntent.CopyPicked(content)
    PickedFile.Unreadable -> ProfileIntent.FileRefused(RefusedFile.Unreadable)
    PickedFile.TooLarge -> ProfileIntent.FileRefused(RefusedFile.TooLarge)
}
