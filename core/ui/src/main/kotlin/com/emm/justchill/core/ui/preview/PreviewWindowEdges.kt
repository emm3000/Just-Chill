package com.emm.justchill.core.ui.preview

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale

@Preview(name = "Phone", device = Devices.PHONE, showSystemUi = true)
@PreviewFontScale
@Preview(name = "360x640", device = "spec:width=360dp,height=640dp,dpi=320")
@Preview(name = "320x640", device = "spec:width=320dp,height=640dp,dpi=240")
@Preview(name = "360x800 font 200%", device = "spec:width=360dp,height=800dp,dpi=320", fontScale = 2f)
@Preview(name = "360x640 font 200%", device = "spec:width=360dp,height=640dp,dpi=320", fontScale = 2f)
@Preview(name = "360x568 bars", device = "spec:width=360dp,height=568dp,dpi=320")
@Preview(name = "360x568 bars font 200%", device = "spec:width=360dp,height=568dp,dpi=320", fontScale = 2f)
@Preview(name = "360x728 bars", device = "spec:width=360dp,height=728dp,dpi=320")
@Preview(name = "360x728 bars font 200%", device = "spec:width=360dp,height=728dp,dpi=320", fontScale = 2f)
@Preview(name = "Phone dark", device = Devices.PHONE, showSystemUi = true, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "85% dark", fontScale = 0.85f, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "100% dark", fontScale = 1.0f, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "115% dark", fontScale = 1.15f, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "130% dark", fontScale = 1.3f, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "150% dark", fontScale = 1.5f, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "180% dark", fontScale = 1.8f, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "200% dark", fontScale = 2f, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "360x640 dark", device = "spec:width=360dp,height=640dp,dpi=320", uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "320x640 dark", device = "spec:width=320dp,height=640dp,dpi=240", uiMode = UI_MODE_NIGHT_YES)
@Preview(
    name = "360x800 font 200% dark",
    device = "spec:width=360dp,height=800dp,dpi=320",
    fontScale = 2f,
    uiMode = UI_MODE_NIGHT_YES,
)
@Preview(
    name = "360x640 font 200% dark",
    device = "spec:width=360dp,height=640dp,dpi=320",
    fontScale = 2f,
    uiMode = UI_MODE_NIGHT_YES,
)
@Preview(name = "360x568 bars dark", device = "spec:width=360dp,height=568dp,dpi=320", uiMode = UI_MODE_NIGHT_YES)
@Preview(
    name = "360x568 bars font 200% dark",
    device = "spec:width=360dp,height=568dp,dpi=320",
    fontScale = 2f,
    uiMode = UI_MODE_NIGHT_YES,
)
@Preview(name = "360x728 bars dark", device = "spec:width=360dp,height=728dp,dpi=320", uiMode = UI_MODE_NIGHT_YES)
@Preview(
    name = "360x728 bars font 200% dark",
    device = "spec:width=360dp,height=728dp,dpi=320",
    fontScale = 2f,
    uiMode = UI_MODE_NIGHT_YES,
)
annotation class PreviewWindowEdges
