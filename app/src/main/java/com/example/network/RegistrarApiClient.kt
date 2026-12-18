package com.example.network

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class RegistrarApiClient {
  private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val healthAdapter = moshi.adapter(HealthResponse::class.java)
  private val registerRequestAdapter = moshi.adapter(RegisterRequest::class.java)
  private val registerResponseAdapter = moshi.adapter(RegisterResponse::class.java)
  private val registrarCardsAdapter = moshi.adapter(RegistrarCardsResponse::class.java)

  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  private val client =
    OkHttpClient.Builder()
      .connectTimeout(2500, TimeUnit.MILLISECONDS)
      .readTimeout(4500, TimeUnit.MILLISECONDS)
      .writeTimeout(4500, TimeUnit.MILLISECONDS)
      .retryOnConnectionFailure(false)
      .build()

  suspend fun pingHealth(
    ip: String,
    port: Int,
    registrarName: String,
  ): Result<HealthResponse> =
    withContext(Dispatchers.IO) {
      runCatching {
        val encoded = URLEncoder.encode(registrarName.trim(), "UTF-8")
        val url = "http://${ip.trim()}:$port/health?registrar=$encoded"
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            error("Server returned HTTP ${response.code}")
          }
          val body = response.body?.string() ?: error("Empty response from server")
          healthAdapter.fromJson(body) ?: error("Invalid health response")
        }
      }
    }

  suspend fun registerCards(
    ip: String,
    port: Int,
    payload: RegisterRequest,
  ): Result<RegisterResponse> =
    withContext(Dispatchers.IO) {
      runCatching {
        val url = "http://${ip.trim()}:$port/register"
        val json = registerRequestAdapter.toJson(payload)
        val request =
          Request.Builder().url(url).post(json.toRequestBody(jsonMediaType)).build()
        client.newCall(request).execute().use { response ->
          val body = response.body?.string() ?: error("Empty response from server")
          val parsed = registerResponseAdapter.fromJson(body)
          if (!response.isSuccessful && parsed == null) {
            error("Server returned HTTP ${response.code}")
          }
          parsed ?: error("Invalid server JSON")
        }
      }
    }

  suspend fun fetchMyCards(
    ip: String,
    port: Int,
    registrarName: String,
  ): Result<RegistrarCardsResponse> =
    withContext(Dispatchers.IO) {
      runCatching {
        val encoded = URLEncoder.encode(registrarName.trim(), "UTF-8")
        val url = "http://${ip.trim()}:$port/my-cards?registrar=$encoded"
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            error("Server returned HTTP ${response.code}")
          }
          val body = response.body?.string() ?: error("Empty response from server")
          registrarCardsAdapter.fromJson(body) ?: error("Invalid cards response")
        }
      }
    }
}
