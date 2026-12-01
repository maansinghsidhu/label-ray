# R8 keep rules for LabelRay
-dontwarn kotlin.annotations.jvm.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class io.appfactory.labelray.domain.model.**$$serializer { *; }
-keepclassmembers class io.appfactory.labelray.domain.model.** { *** Companion; }
-keepclasseswithmembers class io.appfactory.labelray.domain.model.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class io.appfactory.labelray.domain.export.**$$serializer { *; }
-keepclassmembers class io.appfactory.labelray.domain.export.** { *** Companion; }
-keepclasseswithmembers class io.appfactory.labelray.domain.export.** { kotlinx.serialization.KSerializer serializer(...); }

# Tesseract4Android JNI callbacks (foss flavor)
-keep class com.googlecode.tesseract.android.** { *; }
-keep class com.googlecode.leptonica.android.** { *; }
-dontwarn com.googlecode.tesseract.android.**
-dontwarn com.googlecode.leptonica.android.**

# Play flavor Credential Manager / Firebase / ML Kit safeguards
-dontwarn com.google.android.gms.**
-dontwarn com.google.firebase.**
-dontwarn com.google.mlkit.**
-dontwarn androidx.credentials.**
