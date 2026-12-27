# Keep Kotlinx Serialization generated serializers & companion objects
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.evenledger.app.data.export.**$$serializer { *; }
-keepclassmembers class com.evenledger.app.data.export.** {
    *** Companion;
}
-keepclasseswithmembers class com.evenledger.app.data.export.** {
    kotlinx.serialization.KSerializer serializer(...);
}
