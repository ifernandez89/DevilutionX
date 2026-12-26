# Keep JNI native methods intact
-keepclasseswithmembernames class * {
    native <methods>;
}
