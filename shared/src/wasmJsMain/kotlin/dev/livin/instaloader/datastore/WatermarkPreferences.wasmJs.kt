package dev.livin.instaloader.datastore

actual class WatermarkPreferences {
    private var enabledState = true

    actual fun isWatermarkEnabled(): Boolean {
        return enabledState
    }

    actual fun setWatermarkEnabled(enabled: Boolean) {
        enabledState = enabled
    }
}
