package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.Stable
import com.emm.justchill.core.presentation.file.FileSaveResult

@Stable
interface PlatformHostActions {
    val showGoogleSignIn: Boolean
    val supportsPrivacyPolicy: Boolean
    val supportsBackup: Boolean
    val onShareText: (title: String, text: String) -> Unit
    val onOpenEmailApp: () -> Unit
    val requestExport: (fileName: String, json: String, onResult: (FileSaveResult) -> Unit) -> Unit
    val requestImport: (onClosed: () -> Unit) -> Unit
    val shareCsv: (fileName: String, content: String, onFailed: () -> Unit) -> Unit
}
