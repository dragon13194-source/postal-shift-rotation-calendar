# Keep kotlinx.serialization backup models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.independent.postalshift.data.backup.**$$serializer { *; }
-keepclassmembers class com.independent.postalshift.data.backup.** {
    *** Companion;
}
