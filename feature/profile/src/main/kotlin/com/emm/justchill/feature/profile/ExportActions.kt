package com.emm.justchill.feature.profile

internal class ExportActions(val onCopy: () -> Unit, val onCsv: () -> Unit, val onCsvFailureShow: () -> Unit)
