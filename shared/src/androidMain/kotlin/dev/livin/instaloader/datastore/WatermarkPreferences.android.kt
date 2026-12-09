package dev.livin.instaloader.datastore

import android.content.Context
import dev.livin.instaloader.utils.appContext

actual class WatermarkPreferences {
    private val prefs = appContext.getSharedPreferences("kmp_instaloader_settings", Context.MODE_PRIVATE)

    actual fun isWatermarkEnabled(): Boolean {
        return prefs.getBoolean("watermark_enabled", true)
    }

    actual fun setWatermarkEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("watermark_enabled", enabled).apply()
    }
}
