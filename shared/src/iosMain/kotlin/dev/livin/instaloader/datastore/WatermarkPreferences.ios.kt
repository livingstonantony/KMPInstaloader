package dev.livin.instaloader.datastore

import platform.Foundation.NSUserDefaults

actual class WatermarkPreferences {
    private val defaults = NSUserDefaults.standardUserDefaults

    actual fun isWatermarkEnabled(): Boolean {
        return if (defaults.objectForKey("watermark_enabled") != null) {
            defaults.boolForKey("watermark_enabled")
        } else {
            true
        }
    }

    actual fun setWatermarkEnabled(enabled: Boolean) {
        defaults.setBool(enabled, forKey = "watermark_enabled")
    }
}
