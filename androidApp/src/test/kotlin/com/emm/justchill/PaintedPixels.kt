package com.emm.justchill

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Point
import android.graphics.Rect
import android.graphics.drawable.Drawable
import kotlin.test.assertTrue

internal fun Drawable.paintedPixels(width: Int, height: Int): List<Point> {
    val bitmap: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    setBounds(0, 0, width, height)
    draw(Canvas(bitmap))
    val painted: List<Point> = (0 until height).flatMap { y: Int ->
        (0 until width).filter { x: Int -> Color.alpha(bitmap.getPixel(x, y)) > 0 }.map { x: Int -> Point(x, y) }
    }
    assertTrue(painted.isNotEmpty(), "the drawable painted nothing")
    return painted
}

internal fun List<Point>.bounds(): Rect =
    Rect(minOf(Point::x), minOf(Point::y), maxOf(Point::x) + 1, maxOf(Point::y) + 1)
