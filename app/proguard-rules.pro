-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @androidx.room.* <methods>;
}
-keep class com.mahiai.assistant.domain.model.** { *; }
-keep class com.mahiai.assistant.data.local.** { *; }
-dontwarn com.google.firebase.**
-dontwarn kotlinx.coroutines.**
