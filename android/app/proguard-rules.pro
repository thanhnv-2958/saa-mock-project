# Keep kotlinx.serialization generated serializers (used for the encrypted session JSON).
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class **$$serializer { *; }
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}

# Ktor / OkHttp optional dependencies that are not on the Android classpath.
-dontwarn org.slf4j.**
-dontwarn java.lang.management.**
