package com.yourcompany.billing.farmer.data.remote

import com.yourcompany.billing.farmer.util.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class ApiClient(private val preferences: AppPreferences) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun activateLicense(androidId: String, licenseKey: String): Result<LicenseActivationResult> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject()
                .put("android_id", androidId)
                .put("license_key", licenseKey)

            val request = Request.Builder()
                .url(buildUrl("/api/v1/license/activate/"))
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("License activation failed with status ${response.code}")
                }
                val payload = JSONObject(response.body?.string().orEmpty())
                LicenseActivationResult(
                    token = payload.optString("token"),
                    expiresAtEpochSeconds = payload.optLong("expires_at", 0L)
                )
            }
        }
    }

    suspend fun validateLicense(androidId: String, token: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject()
                .put("android_id", androidId)
                .put("token", token)

            val request = Request.Builder()
                .url(buildUrl("/api/v1/license/validate/"))
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use false
                val payload = JSONObject(response.body?.string().orEmpty())
                payload.optBoolean("valid", false)
            }
        }
    }

    suspend fun pushSync(token: String, payload: JSONObject): Result<SyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(buildUrl("/api/v1/sync/push/"))
                .header("Authorization", "Bearer $token")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Sync failed with status ${response.code}")
                }
                val result = JSONObject(response.body?.string().orEmpty())
                SyncResult(syncedAtEpochMillis = result.optLong("synced_at", System.currentTimeMillis()))
            }
        }
    }

    private fun buildUrl(path: String): String {
        return "${preferences.serverBaseUrl.trimEnd('/')}$path"
    }
}

