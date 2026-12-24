# Keep line numbers for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep Firestore DTOs and annotated model classes for reflection-based deserialization
-keep @androidx.annotation.Keep class * { *; }
-keep class com.example.domain.UserProgress { *; }
-keep class com.example.domain.RelapseEntry { *; }
-keep class com.example.domain.NoteItem { *; }

-keepclassmembers class * {
    @com.google.firebase.firestore.DocumentId *;
    @com.google.firebase.firestore.ServerTimestamp *;
    @com.google.firebase.firestore.PropertyName *;
}
-keep @com.google.firebase.firestore.IgnoreExtraProperties class * { *; }

# Keep AndroidX Credential Manager & Google Identity classes
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn com.google.android.libraries.identity.googleid.**
-dontwarn androidx.credentials.**
