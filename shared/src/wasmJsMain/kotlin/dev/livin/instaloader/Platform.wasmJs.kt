package dev.livin.instaloader

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

class WasmJsPlatform: Platform {
    override val name: String = "Web with Kotlin/WasmJS"
}

actual fun getPlatform(): Platform = WasmJsPlatform()

actual val ioDispatcher: CoroutineDispatcher = Dispatchers.Default
