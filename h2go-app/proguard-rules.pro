# Glance instantiates ActionCallback classes by reflection, through their no-arg constructor.
# R8 removes that constructor when nothing calls it, and the widget buttons then do nothing in release builds.
-keepclassmembers class * implements androidx.glance.appwidget.action.ActionCallback {
    <init>();
}

# androidx.window reflects on optional vendor extensions (foldables, sidecar). They are absent on most devices, and the library falls back without them.
-dontwarn androidx.window.extensions.**
-dontwarn androidx.window.sidecar.**
