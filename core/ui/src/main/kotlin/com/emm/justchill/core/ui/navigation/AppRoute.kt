package com.emm.justchill.core.ui.navigation

import androidx.navigation3.runtime.NavKey

// Without `@Serializable` a route crashes on process-death restore only; `<feature>Routes` puts it under test.
interface AppRoute : NavKey

// Every form that offers "+ Nueva categoría" carries it, or `popToCapture` lands on a marked form buried below.
interface CaptureRoute : AppRoute

interface BottomBarRoute : AppRoute
