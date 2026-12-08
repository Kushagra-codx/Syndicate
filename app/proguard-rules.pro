# Syndicate R8 / ProGuard Rules

# Preserve Kotlin metadata, annotations, and stack trace readability
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,SourceFile,LineNumberTable

# Keep core game models, enums, and sealed UI phase states
-keep class com.example.model.** { *; }
-keep enum com.example.model.** { *; }
-keep class com.example.data.PersistedSetup { *; }

# Keep ViewModel subclasses and ViewModelProvider.Factory constructors
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keep class com.example.viewmodel.** { *; }

# Preserve enum values() and valueOf(String)
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve Compose runtime annotations and Kotlin coroutines
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
