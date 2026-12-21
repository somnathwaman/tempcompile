package com.hingoli.delivery.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hingoli.delivery.BuildConfig
import com.hingoli.delivery.data.api.DeliveryApiService
import com.hingoli.delivery.data.api.PartnerApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "delivery_auth")

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    
    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> {
        return context.dataStore
    }
    
    @Provides
    @Singleton
    fun provideAuthInterceptor(tokenManager: TokenManager): Interceptor {
        return Interceptor { chain ->
            val token = tokenManager.getAccessToken()
            val requestBuilder = chain.request().newBuilder()
            
            if (token != null) {
                requestBuilder.addHeader("Authorization", "Bearer $token")
            }
            requestBuilder.addHeader("Content-Type", "application/json")
            
            chain.proceed(requestBuilder.build())
        }
    }
    
    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: Interceptor,
        @ApplicationContext context: Context
    ): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        val cache = okhttp3.Cache(
            directory = context.cacheDir.resolve("partner_http_cache"),
            maxSize = 10L * 1024 * 1024 // 10 MB
        )

        val offlineFallbackInterceptor = Interceptor { chain ->
            val req = chain.request()
            try {
                chain.proceed(req)
            } catch (io: java.io.IOException) {
                if (req.method.equals("GET", ignoreCase = true)) {
                    val staleReq = req.newBuilder()
                        .header("Cache-Control", "public, only-if-cached, max-stale=86400")
                        .build()
                    val cached = runCatching { chain.proceed(staleReq) }.getOrNull()
                    if (cached != null && cached.code != 504) {
                        return@Interceptor cached
                    }
                    cached?.close()
                }
                throw io
            }
        }
        
        return OkHttpClient.Builder()
            .cache(cache)
            .addInterceptor(offlineFallbackInterceptor)
            .addInterceptor(authInterceptor)
            .addInterceptor(com.hingoli.delivery.util.PartnerTelemetryOkHttpInterceptor())
            .addInterceptor(loggingInterceptor)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
    
    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL.ifBlank { com.hingoli.core.config.HingoliConfig.API_BASE_URL })
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
    
    @Provides
    @Singleton
    fun provideDeliveryApiService(retrofit: Retrofit): DeliveryApiService {
        return retrofit.create(DeliveryApiService::class.java)
    }

    @Provides
    @Singleton
    fun providePartnerApiService(retrofit: Retrofit): PartnerApiService {
        return retrofit.create(PartnerApiService::class.java)
    }
}

@Singleton
class TokenManager @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    companion object {
        private val ACCESS_TOKEN_KEY = stringPreferencesKey("access_token")
        private val REFRESH_TOKEN_KEY = stringPreferencesKey("refresh_token")
        private val USER_ID_KEY = stringPreferencesKey("user_id")
        private val USER_NAME_KEY = stringPreferencesKey("user_name")
        private val USER_PHONE_KEY = stringPreferencesKey("user_phone")
        private val PARTNER_ROLE_KEY = stringPreferencesKey("partner_role")
        private val LANGUAGE_KEY = stringPreferencesKey("partner_lang")
    }
    
    @Volatile
    private var cachedAccessToken: String? = null
    @Volatile
    private var tokensHydrated: Boolean = false

    fun getAccessToken(): String? {
        if (!tokensHydrated) {
            synchronized(this) {
                if (!tokensHydrated) {
                    cachedAccessToken = runBlocking {
                        dataStore.data.map { it[ACCESS_TOKEN_KEY] }.first()
                    }
                    tokensHydrated = true
                }
            }
        }
        return cachedAccessToken
    }
    
    suspend fun saveTokens(accessToken: String, refreshToken: String) {
        cachedAccessToken = accessToken
        tokensHydrated = true
        dataStore.edit { prefs ->
            prefs[ACCESS_TOKEN_KEY] = accessToken
            prefs[REFRESH_TOKEN_KEY] = refreshToken
        }
    }
    
    suspend fun saveUser(userId: Long, name: String, phone: String, role: String = "service") {
        dataStore.edit { prefs ->
            prefs[USER_ID_KEY] = userId.toString()
            prefs[USER_NAME_KEY] = name
            prefs[USER_PHONE_KEY] = phone
            prefs[PARTNER_ROLE_KEY] = role
        }
    }

    suspend fun saveRole(role: String) {
        dataStore.edit { prefs -> prefs[PARTNER_ROLE_KEY] = role }
    }

    suspend fun getRole(): String {
        return dataStore.data.map { it[PARTNER_ROLE_KEY] ?: "service" }.first()
    }

    suspend fun saveLanguage(lang: String) {
        dataStore.edit { prefs -> prefs[LANGUAGE_KEY] = lang }
    }

    suspend fun getLanguage(): String {
        return dataStore.data.map { it[LANGUAGE_KEY] ?: "mr" }.first()
    }
    
    suspend fun clearTokens() {
        cachedAccessToken = null
        tokensHydrated = true
        dataStore.edit { it.clear() }
    }
    
    suspend fun isLoggedIn(): Boolean {
        return dataStore.data.map { it[ACCESS_TOKEN_KEY] != null }.first()
    }
    
    suspend fun getUserName(): String? {
        return dataStore.data.map { it[USER_NAME_KEY] }.first()
    }
}
