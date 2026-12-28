package com.emm.justchill.feature.profile

import com.emm.justchill.feature.profile.identity.SessionUiState

internal val signedInProfile: ProfileUiState = ProfileUiState(session = SessionUiState.SignedIn("qa@example.com"))
