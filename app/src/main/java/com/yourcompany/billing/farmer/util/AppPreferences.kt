package com.yourcompany.billing.farmer.util

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class AppPreferences(private val context: Context) {
    companion object {
        private const val FILE_NAME = "dhaanya_lakshmi_secure"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_LICENSE_TOKEN = "license_token"
        private const val KEY_LICENSE_EXPIRY = "license_expiry"
        private const val KEY_LAST_SYNC = "last_sync"
        private const val KEY_FARMER_NAME = "farmer_name"
        private const val KEY_FARMER_PHONE = "farmer_phone"

        const val DEFAULT_LANGUAGE = "te"
        const val DEFAULT_SERVER_URL = "https://dhaanya-lakshmi-api.onrender.com"
    }

    private val prefs: SharedPreferences by lazy {
        try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

            EncryptedSharedPreferences.create(
                context,
                FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
        }
    }

    var languageCode: String
        get() = prefs.getString(KEY_LANGUAGE, DEFAULT_LANGUAGE).orEmpty().ifBlank { DEFAULT_LANGUAGE }
        set(value) = prefs.edit().putString(KEY_LANGUAGE, value).apply()

    var serverBaseUrl: String
        get() = prefs.getString(KEY_SERVER_URL, DEFAULT_SERVER_URL).orEmpty().ifBlank { DEFAULT_SERVER_URL }
        set(value) = prefs.edit().putString(KEY_SERVER_URL, value.trimEnd('/')).apply()

    var licenseToken: String
        get() = prefs.getString(KEY_LICENSE_TOKEN, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_LICENSE_TOKEN, value).apply()

    var licenseExpiryEpochSeconds: Long
        get() = prefs.getLong(KEY_LICENSE_EXPIRY, 0L)
        set(value) = prefs.edit().putLong(KEY_LICENSE_EXPIRY, value).apply()

    var lastSyncEpochMillis: Long
        get() = prefs.getLong(KEY_LAST_SYNC, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_SYNC, value).apply()

    var farmerName: String
        get() = prefs.getString(KEY_FARMER_NAME, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_FARMER_NAME, value).apply()

    var farmerPhone: String
        get() = prefs.getString(KEY_FARMER_PHONE, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_FARMER_PHONE, value).apply()

    fun hasActiveLicense(nowEpochSeconds: Long = System.currentTimeMillis() / 1000L): Boolean {
        val token = licenseToken
        if (token.isBlank()) return false
        return licenseExpiryEpochSeconds > nowEpochSeconds
    }

    fun clearLicense() {
        prefs.edit()
            .remove(KEY_LICENSE_TOKEN)
            .remove(KEY_LICENSE_EXPIRY)
            .apply()
    }
}

