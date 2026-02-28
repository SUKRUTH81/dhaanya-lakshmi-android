package com.yourcompany.billing.utils

import android.content.Context
import android.provider.Settings
import java.security.MessageDigest

object LicenseValidator {
    private const val SECRET = "7f8a9b3c2d5e1a4b6c8d0e2f4a6b8c0d2e4a6b8c0d2e4f6a8b0c2d4e6f8a0b2c"

    fun getDeviceId(context: Context): String {
        return Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            ?: "UNKNOWN_DEVICE"
    }

    fun generateLicenseKey(deviceId: String): String {
        val input = "$deviceId:$SECRET"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(20).uppercase()
    }

    fun validateLicense(deviceId: String, licenseKey: String): Boolean {
        val input = licenseKey.trim().uppercase()
        if (input.length != 20) return false
        return generateLicenseKey(deviceId) == input
    }
}
