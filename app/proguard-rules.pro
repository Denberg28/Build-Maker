# Packaging — ProGuard / R8 rules for Ashen Sanctuary
# Keep kotlinx.serialization generated serializers for local account/hero JSON saves.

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
