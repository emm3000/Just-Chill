package com.emm.justchill.core.ui.navigation

import androidx.navigation3.runtime.NavKey

interface AppRoute : NavKey

// A pad, or a page that edits or splits. No message may cover its keys or its button, and a save
// lands on one left open. Sign-in stays out: its messages must be read at once.
interface FormRoute : AppRoute

interface FormAwaitingResultRoute : FormRoute

interface BottomBarRoute : AppRoute
