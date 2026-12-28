package com.emm.justchill

import android.content.Context
import android.content.res.TypedArray
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.view.ContextThemeWrapper
import androidx.annotation.AttrRes
import androidx.annotation.StyleRes
import org.robolectric.RuntimeEnvironment

internal class ThemedAttribute(@param:StyleRes private val theme: Int, @param:AttrRes private val attribute: Int) {

    fun color(): String = read { values: TypedArray -> "#%08X".format(values.getColor(0, Color.TRANSPARENT)) }

    fun drawable(): Drawable = read { values: TypedArray -> checkNotNull(values.getDrawable(0)) }

    fun boolean(): Boolean = read { values: TypedArray ->
        check(values.hasValue(0)) { "The theme does not say" }
        values.getBoolean(0, false)
    }

    private fun <T> read(value: (TypedArray) -> T): T {
        val context: Context = ContextThemeWrapper(RuntimeEnvironment.getApplication(), theme)
        val values: TypedArray = context.obtainStyledAttributes(intArrayOf(attribute))
        return value(values).also { values.recycle() }
    }
}
