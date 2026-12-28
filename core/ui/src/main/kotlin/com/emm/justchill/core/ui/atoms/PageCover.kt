package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.emmDarkColors

internal val PageCoverHeight: Dp = 124.dp

private val SceneWidth: Dp = 390.dp

private const val SKY: String = "M0 0H390V124H0z"
private const val HORIZON: String = "M0 46H390V80H0z"
private const val SUN: String = "M238 62a24 24 0 1 0 48 0a24 24 0 1 0 -48 0z"
private const val MOON: String = "M246 44a16 16 0 1 0 32 0a16 16 0 1 0 -32 0z"
private const val SEA: String = "M0 74H390V124H0z"
private const val GLINTS: String = "M238 80h48M228 88h68M244 96h36M218 105h80"
private const val CLIFF: String = "M0 34C46 30 78 38 104 46c26 8 34 26 60 36 20 8 26 26 34 42H0z"
private const val GRASS: String = "M0 34c46-4 78 4 104 12 12 4 20 10 27 17-30-8-78-14-131-12z"
private const val CLIFF_FOLDS: String = "M52 63c10 18 8 40 20 61M92 66c8 16 14 38 30 58"
private const val HOUSES: String = "M18 36V16h12v21M36 36V8h14v30M56 38V20h11v20"
private const val STARS: String = "M150 18h.01M196 30h.01M226 14h.01M318 22h.01M352 40h.01M372 14h.01"
private const val LIT_WINDOWS: String = "M24 22h4M42 16h4M61 28h3"

private const val GLINT_STROKE: Float = 3f
private const val FOLD_STROKE: Float = 5f
private const val STAR_STROKE: Float = 2.5f
private const val WINDOW_STROKE: Float = 5f

private val dayScene: ImageVector by lazy {
    sceneBuilder("PageCoverDay")
        .fill(SKY, Color(0xFFF6B79A))
        .fill(HORIZON, Color(0xFFF9CFAE))
        .fill(SUN, Color(0xFFFFF3DC))
        .fill(SEA, Color(0xFF4F7F95))
        .stroke(GLINTS, Color(0xFFFBE3C8), GLINT_STROKE, StrokeCap.Round)
        .fill(CLIFF, Color(0xFF8A5A44))
        .fill(GRASS, Color(0xFF5E8055))
        .stroke(CLIFF_FOLDS, Color(0xFF6E4433), FOLD_STROKE)
        .fill(HOUSES, Color(0xFFF7E7D6))
        .build()
}

private val nightScene: ImageVector by lazy {
    sceneBuilder("PageCoverNight")
        .fill(SKY, Color(0xFF1E2A3E))
        .fill(HORIZON, Color(0xFF2A3A52))
        .fill(MOON, Color(0xFFEFE6CF))
        .fill(SEA, Color(0xFF14263A))
        .stroke(GLINTS, Color(0xFF93A9BF), GLINT_STROKE, StrokeCap.Round)
        .fill(CLIFF, Color(0xFF33251F))
        .fill(GRASS, Color(0xFF263A2C))
        .stroke(CLIFF_FOLDS, Color(0xFF4A382F), FOLD_STROKE)
        .fill(HOUSES, Color(0xFF6E6457))
        .stroke(STARS, Color(0xFFEFE6CF), STAR_STROKE, StrokeCap.Round)
        .stroke(LIT_WINDOWS, Color(0xFFF0C36B), WINDOW_STROKE)
        .build()
}

@Composable
fun PageCover(modifier: Modifier = Modifier) {
    Image(
        imageVector = if (LocalEmmColors.current == emmDarkColors) nightScene else dayScene,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .fillMaxWidth()
            .height(PageCoverHeight)
            .semantics { hideFromAccessibility() },
    )
}

private fun sceneBuilder(name: String): ImageVector.Builder = ImageVector.Builder(
    name = name,
    defaultWidth = SceneWidth,
    defaultHeight = PageCoverHeight,
    viewportWidth = SceneWidth.value,
    viewportHeight = PageCoverHeight.value,
)

private fun ImageVector.Builder.fill(path: String, color: Color): ImageVector.Builder =
    addPath(pathData = addPathNodes(path), fill = SolidColor(color))

private fun ImageVector.Builder.stroke(
    path: String,
    color: Color,
    width: Float,
    cap: StrokeCap = StrokeCap.Butt,
): ImageVector.Builder = addPath(
    pathData = addPathNodes(path),
    stroke = SolidColor(color),
    strokeLineWidth = width,
    strokeLineCap = cap,
)

@PreviewAtom
@Composable
private fun PageCoverPreview() {
    EmmTheme {
        PageCover()
    }
}
