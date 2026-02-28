package com.yourcompany.billing.farmer.data.remote

data class LicenseActivationResult(
    val token: String,
    val expiresAtEpochSeconds: Long
)

data class SyncResult(
    val syncedAtEpochMillis: Long
)

