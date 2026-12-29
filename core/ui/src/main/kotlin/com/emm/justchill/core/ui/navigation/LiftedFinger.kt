package com.emm.justchill.core.ui.navigation

import android.view.View
import androidx.compose.ui.geometry.Offset
import com.emm.justchill.core.ui.R

internal class LiftedFinger(val positionOnScreen: Offset, val uptimeMillis: Long, val page: Any?)

internal var View.lastLiftOnASheet: LiftedFinger?
    get() = getTag(R.id.last_lift_on_a_sheet) as? LiftedFinger
    set(value) = setTag(R.id.last_lift_on_a_sheet, value)
