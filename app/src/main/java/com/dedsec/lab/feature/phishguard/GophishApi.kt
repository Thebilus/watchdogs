package com.dedsec.lab.feature.phishguard

import com.google.gson.JsonObject
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

interface GophishApi {
    @GET("api/campaigns/")
    suspend fun campaigns(@Header("Authorization") apiKey: String): List<JsonObject>

    @POST("api/campaigns/")
    suspend fun createCampaign(
        @Header("Authorization") apiKey: String,
        @Body body: JsonObject
    ): JsonObject

    @GET("api/campaigns/{id}/results")
    suspend fun results(
        @Header("Authorization") apiKey: String,
        @Path("id") id: Long
    ): List<JsonObject>
}

object GophishFactory {
    fun create(baseUrl: String): GophishApi {
        val normalized = if (baseUrl.endsWith('/')) baseUrl else "$baseUrl/"
        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(labClient())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GophishApi::class.java)
    }

    /**
     * Gophish ships a self-signed certificate on its admin port. The endpoint is
     * entered by the operator and is intended for an isolated lab, so this client
     * accepts a lab certificate. It is not used for any public API.
     */
    private fun labClient(): OkHttpClient {
        val trustManager = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        val context = SSLContext.getInstance("TLS")
        context.init(null, arrayOf<TrustManager>(trustManager), SecureRandom())
        return OkHttpClient.Builder()
            .sslSocketFactory(context.socketFactory, trustManager)
            .hostnameVerifier { _, _ -> true }
            .build()
    }
}
