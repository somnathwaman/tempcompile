# Add project specific ProGuard rules here.

# Keep Retrofit
-keepattributes Signature
-keepattributes *Annotation*
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

# Keep Gson DTOs & @SerializedName annotations (including :core shared DTOs)
-keep class com.google.gson.** { *; }
-keep class com.hingoli.delivery.data.model.** { *; }
-keep class com.hingoli.core.model.** { *; }
-keep class com.hingoli.core.ads.** { *; }
-keep class com.hingoli.core.config.** { *; }
-keep class com.hingoli.delivery.data.repository.PartnerRepository$PartnerCachedSnapshot { *; }
-keep class com.hingoli.delivery.data.repository.** {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Keep Hilt
-keep class dagger.hilt.** { *; }
