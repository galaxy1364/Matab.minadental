# Clinic Management Production R8 / ProGuard Rules

# Preserve Firestore data models, @DocumentId, @ServerTimestamp, and no-arg constructors
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes *Annotation*
-keepclassmembers class com.example.data.model.** { *; }
-keep class com.example.data.model.** { *; }

# Keep @Keep annotated classes and members
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <methods>;
}
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <fields>;
}

# Preserve line numbers for Crashlytics / diagnostic stack traces
-keepattributes SourceFile,LineNumberTable
