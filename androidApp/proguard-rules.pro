# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

-keep class com.emm.justchill.core.domain.transaction.TransactionType { *; }

# Navigation 3's NavKeySerializer saves a route by its class name and finds it again with
# Class.forName, so the name has to be the same in the next release.
-keep,allowshrinking,allowoptimization class * implements androidx.navigation3.runtime.NavKey

# A failure is reported to Crashlytics with the name of its type in place of its message, as plain
# text that the mapping file does not translate back.
-keepnames class * extends java.lang.Throwable
