package com.emm.justchill.feature.report

import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface ReportEffect : UiEffect {
    data class ShareReport(val text: String) : ReportEffect
}
