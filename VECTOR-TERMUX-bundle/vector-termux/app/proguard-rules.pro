# Default ProGuard rules for VECTOR TERMUX.
# Keep Compose metadata and the native loader entry point.

-keep class com.vectortech.termux.** { *; }
-keepclassmembers class * {
    native <methods>;
}
-dontwarn org.bouncycastle.**
-dontwarn javax.naming.**
