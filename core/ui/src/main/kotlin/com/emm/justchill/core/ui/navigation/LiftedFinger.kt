package com.emm.justchill.core.ui.navigation

import android.view.View
import com.emm.justchill.core.ui.R

internal class LiftedFinger(val finger: Finger, val page: Any?)

internal var View.lastLiftOnAPage: LiftedFinger?
    get() = getTag(R.id.last_lift_on_a_page) as? LiftedFinger
    set(value) = setTag(R.id.last_lift_on_a_page, value)

internal var View.lastLiftOnASheet: LiftedFinger?
    get() = getTag(R.id.last_lift_on_a_sheet) as? LiftedFinger
    set(value) = setTag(R.id.last_lift_on_a_sheet, value)

internal val View.lastLift: LiftedFinger?
    get() = latestOf(lastLiftOnAPage, lastLiftOnASheet)

internal fun latestOf(one: LiftedFinger?, other: LiftedFinger?): LiftedFinger? =
    listOfNotNull(one, other).maxByOrNull { lift: LiftedFinger -> lift.finger.uptimeMillis }
