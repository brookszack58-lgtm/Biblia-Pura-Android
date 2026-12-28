# Keep Kotlinx Serialization models for portable JSON backup/restore
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.bibliapura.app.model.**$$serializer { *; }
-keepclassmembers class com.bibliapura.app.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.bibliapura.app.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep ViewModel constructors
-keep class com.bibliapura.app.ui.BibliaViewModel {
    public <init>(android.app.Application);
}
