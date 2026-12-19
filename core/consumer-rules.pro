# Keep shared API envelope, popup ad & remote bootstrap DTOs used via Gson reflection
-keep class com.hingoli.core.model.** { *; }
-keep class com.hingoli.core.ads.** { *; }
-keep class com.hingoli.core.config.** { *; }
-keepclassmembers class com.hingoli.core.** {
    @com.google.gson.annotations.SerializedName <fields>;
}
