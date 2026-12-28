package com.apps.iatinyfish.data.remote

import com.apps.iatinyfish.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object TinyPriceApiFactory {
    // Only the hosted lab sends this temporary code. It is never saved on disk.
    @Volatile
    var labToken: String? = null

    private val httpClient = OkHttpClient.Builder()
        .apply {
            if (BuildConfig.USE_CLOUD) {
                followRedirects(false)
                addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("X-Lab-Token", labToken.orEmpty())
                        .build()
                    chain.proceed(request)
                }
            }
        }
        .connectTimeout(15, TimeUnit.SECONDS)
        // Search is followed by parallel verification on selected product pages.
        .readTimeout(70, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    fun create(): TinyPriceApi = Retrofit.Builder()
        .baseUrl(BuildConfig.EDGE_RUNTIME_BASE_URL.ensureTrailingSlash())
        .client(httpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(TinyPriceApi::class.java)
}

private fun String.ensureTrailingSlash(): String = if (endsWith('/')) this else "$this/"
