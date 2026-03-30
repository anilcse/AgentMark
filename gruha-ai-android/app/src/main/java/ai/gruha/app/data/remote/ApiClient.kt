package ai.gruha.app.data.remote

import ai.gruha.app.BuildConfig
import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {
    fun create(context: Context): GruhaApiService {
        val base =
            context.getSharedPreferences("gruha_prefs", Context.MODE_PRIVATE)
                .getString("api_base_url", null)
                ?: BuildConfig.API_BASE_URL
        val normalized = if (base.endsWith("/")) base else "$base/"
        val logging =
            HttpLoggingInterceptor().apply {
                level =
                    if (BuildConfig.DEBUG) {
                        HttpLoggingInterceptor.Level.BODY
                    } else {
                        HttpLoggingInterceptor.Level.NONE
                    }
            }
        val client =
            OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .writeTimeout(120, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val req =
                        chain.request().newBuilder()
                            .header("Accept", "application/json")
                    val token =
                        context.getSharedPreferences("gruha_prefs", Context.MODE_PRIVATE)
                            .getString("jwt", null)
                    if (!token.isNullOrBlank()) {
                        req.header("Authorization", "Bearer $token")
                    }
                    chain.proceed(req.build())
                }
                .addInterceptor(logging)
                .build()
        val moshi =
            Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()
        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GruhaApiService::class.java)
    }
}
