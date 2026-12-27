package com.emm.justchill.core.ui.preview

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.ui.tooling.preview.Preview

@Preview(name = "Light", widthDp = 360)
@Preview(name = "Dark", widthDp = 360, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Light font 200%", widthDp = 360, fontScale = 2f)
@Preview(name = "Dark font 200%", widthDp = 360, fontScale = 2f, uiMode = UI_MODE_NIGHT_YES)
annotation class PreviewAtom
