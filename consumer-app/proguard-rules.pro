# ==================== R8 / PROGUARD RULES (Hingoli Connect) ====================
# Keep rules are intentionally minimal so R8 can shrink unused Compose icons
# (material-icons-extended), Play Services, Firebase, Kotlin, OkHttp, and Coil.
# Those libraries ship their own consumer ProGuard rules inside their AARs.

# Repackage & allow aggressive access modification for smaller, faster bytecode
-repackageclasses ''
-allowaccessmodification
-flattenpackagehierarchy ''
-overloadaggressively

# Metadata & crash-report line numbers
-keepattributes Signature
-keepattributes Exceptions
-keepattributes *Annotation*
-keepattributes EnclosingMethod
-keepattributes InnerClasses
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# ==================== APP & CORE DATA MODELS (Gson / Firebase RTDB) ====================
-keep class com.hingoli.hub.data.model.** { *; }
-keep class com.hingoli.hub.data.api.*Request { *; }
-keep class com.hingoli.hub.data.api.*Response { *; }
-keep class com.hingoli.hub.data.api.TokenRefreshData { *; }
-keep class com.hingoli.hub.ui.old.BazaarDeliveryConfigDto { *; }
-keep class com.hingoli.core.model.** { *; }
-keep class com.hingoli.core.ads.** { *; }
-keep class com.hingoli.core.config.** { *; }
-keep class com.hingoli.hub.data.repository.SharedDataRepository$HomeExtrasCache { *; }
-keep class com.hingoli.hub.data.repository.SharedDataRepository$CachedBanners { *; }
-keep class com.hingoli.hub.data.repository.SharedDataRepository$CachedPrefetchData { *; }
-keep class com.hingoli.hub.data.repository.** {
    @com.google.gson.annotations.SerializedName <fields>;
}

# ==================== RETROFIT ====================
-dontwarn retrofit2.**
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

# ==================== OKHTTP ====================
-dontwarn okhttp3.**
-dontwarn okio.**

# ==================== GSON ====================
-keep class * extends com.google.gson.TypeAdapter
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# ==================== FIREBASE & PLAY SERVICES ====================
# Consumer rules in Firebase & GMS AARs handle JNI/reflection keeps; only suppress optional warnings.
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# ==================== HILT / DAGGER ====================
-keep class * extends dagger.hilt.android.internal.managers.ComponentSupplier { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }
-keepclasseswithmembers class * {
    @dagger.* <methods>;
}
-keepclasseswithmembers class * {
    @javax.inject.* <fields>;
}

# ==================== COIL / COMPOSE / KOTLIN ====================
-dontwarn coil.**
-dontwarn androidx.compose.**
-dontwarn kotlin.**
-keepclassmembers class **$WhenMappings {
    <fields>;
}
-keepclassmembers class kotlin.Metadata {
    public <methods>;
}

# ==================== COROUTINES ====================
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# ==================== ENUMS / PARCELABLE / SERIALIZABLE ====================
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator CREATOR;
}
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# ==================== RAZORPAY CHECKOUT ====================
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-dontwarn com.razorpay.**
-keep class com.razorpay.** { *; }
-keepclasseswithmembers class * implements com.razorpay.PaymentResultWithDataListener { *; }
-keepclasseswithmembers class * implements com.razorpay.PaymentResultListener { *; }
