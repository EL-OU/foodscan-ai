# Tesseract4Android uses JNI callbacks into these classes
-keep class com.googlecode.tesseract.android.** { *; }
-keep class com.googlecode.leptonica.android.** { *; }

# kotlinx.serialization (cached Product model)
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class com.foodscan.ai.domain.model.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}

# Retrofit interface methods
-keepattributes Signature, Exceptions
-keep,allowobfuscation interface com.foodscan.ai.data.remote.OpenFoodFactsApi
