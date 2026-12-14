# MAHIREX Pulse - R8 rules (only used when built with -PenableR8=true)

# Framework-internal classes read through reflection (hidden API, best effort)
-keepclassmembers class android.os.SystemProperties { *; }
-dontwarn android.os.SystemProperties
-dontwarn com.android.internal.os.PowerProfile

# Widget providers / receivers / services are referenced from the manifest (kept automatically),
# but the Glance widget classes are instantiated by the receivers via a property: keep them.
-keep class com.mahirex.app.glance.** { *; }

# Quick Settings tile
-keep class com.mahirex.app.ProfileTileService { *; }
