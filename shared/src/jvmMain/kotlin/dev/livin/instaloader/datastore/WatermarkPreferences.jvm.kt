package dev.livin.instaloader.datastore

import java.util.prefs.Preferences

actual class WatermarkPreferences {
    private val prefs = Preferences.userNodeForPackage(WatermarkPreferences::class.java)

    actual fun isWatermarkEnabled(): Boolean {
        return prefs.getBoolean("watermark_enabled", true)
    }

    actual fun setWatermarkEnabled(enabled: Boolean) {
        prefs.putBoolean("watermark_enabled", enabled)
        prefs.flush()
    }
}
