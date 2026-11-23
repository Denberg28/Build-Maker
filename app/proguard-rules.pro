# Packaging — ProGuard / R8 rules for Build Maker
# Keep kotlinx.serialization generated serializers for local project JSON and ESP32 telemetry models.

-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.denberg28.buildmaker.model.**$$serializer { *; }
-keepclassmembers class com.denberg28.buildmaker.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.denberg28.buildmaker.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
