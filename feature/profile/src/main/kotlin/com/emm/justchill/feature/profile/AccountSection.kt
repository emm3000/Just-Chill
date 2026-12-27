package com.emm.justchill.feature.profile

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.runtime.Composable

@Composable
internal fun AccountSection(
    state: ProfileUiState,
    onSignOutClick: () -> Unit,
    onDeleteAccountClick: () -> Unit,
    onDeleteAccountConfirm: () -> Unit,
    onDialogDismiss: () -> Unit,
) {
    if (state.dialog == ProfileDialog.DeleteAccount) {
        DeleteAccountDialog(
            onConfirm = onDeleteAccountConfirm,
            onDismiss = onDialogDismiss,
        )
    }

    ProfileSection(title = "Cuenta") {
        ProfileRow(
            icon = Icons.Outlined.AccountCircle,
            label = state.accountLabel,
            onClick = null,
        )
        ProfileRow(
            icon = Icons.Outlined.Shield,
            label = "Cerrar sesión",
            meta = state.signOutMeta,
            enabled = state.op == ProfileOp.None,
            busy = state.op == ProfileOp.SigningOut,
            onClick = onSignOutClick,
        )
        ProfileRow(
            icon = Icons.Outlined.Delete,
            label = "Eliminar cuenta",
            meta = state.deleteAccountMeta,
            enabled = state.op == ProfileOp.None,
            busy = state.op == ProfileOp.DeletingAccount,
            onClick = onDeleteAccountClick,
        )
    }
}
