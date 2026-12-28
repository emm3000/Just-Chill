package com.emm.justchill

import android.content.Context
import android.content.Intent
import android.content.res.XmlResourceParser
import org.robolectric.RuntimeEnvironment
import org.xmlpull.v1.XmlPullParser

private const val ANDROID: String = "http://schemas.android.com/apk/res/android"

internal data class LauncherShortcut(
    val id: String,
    val icon: Int,
    val shortLabel: String,
    val longLabel: String,
    val intent: Intent,
)

internal fun installedShortcut(id: String): LauncherShortcut = installedShortcuts().single { it.id == id }

internal fun installedShortcuts(): List<LauncherShortcut> {
    val context: Context = RuntimeEnvironment.getApplication()
    val parser: XmlResourceParser = context.resources.getXml(R.xml.shortcuts)
    return buildList {
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == "shortcut") add(parser.shortcut(context))
        }
    }
}

private fun XmlResourceParser.shortcut(context: Context): LauncherShortcut {
    val id: String = getAttributeValue(ANDROID, "shortcutId")
    val icon: Int = getAttributeResourceValue(ANDROID, "icon", 0)
    val shortLabel: String = context.getString(getAttributeResourceValue(ANDROID, "shortcutShortLabel", 0))
    val longLabel: String = context.getString(getAttributeResourceValue(ANDROID, "shortcutLongLabel", 0))
    while (eventType != XmlPullParser.START_TAG || name != "intent") next()
    return LauncherShortcut(id, icon, shortLabel, longLabel, Intent.parseIntent(context.resources, this, this))
}
