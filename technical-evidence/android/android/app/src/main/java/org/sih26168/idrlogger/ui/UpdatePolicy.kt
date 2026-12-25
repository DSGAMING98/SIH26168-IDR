package org.sih26168.idrlogger.ui

/** Accept only a published APK at NavGhost's own download path. */
internal object UpdatePolicy {
    private val releasePath = Regex("downloads/NavGhost-Android-v[0-9]+(?:\\.[0-9]+){2}\\.apk")
    private val sha256 = Regex("[a-fA-F0-9]{64}")

    fun requiresUpdate(currentCode: Int, latestCode: Int, available: Boolean, path: String, hash: String): Boolean =
        available && latestCode > currentCode && releasePath.matches(path) && sha256.matches(hash)

    fun downloadUrl(path: String): String = "https://navghost-idr.vercel.app/$path"
}
