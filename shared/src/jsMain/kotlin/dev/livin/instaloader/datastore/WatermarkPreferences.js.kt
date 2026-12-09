package dev.livin.instaloader.datastore

import kotlinx.browser.localStorage

actual class WatermarkPreferences {
    actual fun isWatermarkEnabled(): Boolean {
        val value = localStorage.getItem("watermark_enabled")
        return value?.toBoolean() ?: true
    }

    actual fun setWatermarkEnabled(enabled: Boolean) {
        localStorage.setItem("watermark_enabled", enabled.toString())
    }
}
