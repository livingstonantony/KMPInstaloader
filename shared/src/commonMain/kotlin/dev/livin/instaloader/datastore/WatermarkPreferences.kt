package dev.livin.instaloader.datastore

expect class WatermarkPreferences() {
    fun isWatermarkEnabled(): Boolean
    fun setWatermarkEnabled(enabled: Boolean)
}
