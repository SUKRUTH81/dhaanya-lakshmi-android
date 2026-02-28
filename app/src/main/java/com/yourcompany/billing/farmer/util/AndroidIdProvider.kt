package com.yourcompany.billing.farmer.util

import android.content.Context
import android.provider.Settings

object AndroidIdProvider {
    fun getAndroidId(context: Context): String {
        return Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
    }
}

