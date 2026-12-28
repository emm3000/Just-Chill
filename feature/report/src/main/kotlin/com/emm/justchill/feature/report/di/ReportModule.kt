package com.emm.justchill.feature.report.di

import com.emm.justchill.feature.report.ReportViewModel
import com.emm.justchill.feature.report.categoryreport.CategoryReportViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val reportModule: Module = module {
    viewModelOf(::ReportViewModel)
    viewModelOf(::CategoryReportViewModel)
}
