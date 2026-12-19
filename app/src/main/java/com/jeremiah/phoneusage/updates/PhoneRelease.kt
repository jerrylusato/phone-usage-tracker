package com.jeremiah.phoneusage.updates

import java.io.InputStream
import java.io.OutputStream
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

internal const val RELEASE_API = "https://usage.jerrylusato.com/api/releases"

internal fun checkDue(lastAttempt: Long, now: Long): Boolean =
    lastAttempt <= 0 || now < lastAttempt || now - lastAttempt >= TimeUnit.DAYS.toMillis(1)

internal data class PhoneRelease(
    val version: String,
    val build: Long,
    val size: Long,
    val sha256: String,
    val download: String,
    val notes: String,
) {
    init {
        require(version.matches(Regex("""\d+\.\d+\.\d+""")))
        require(build in 1..Int.MAX_VALUE.toLong() && size in 1..100_000_000L)
        require(sha256.matches(Regex("[a-f0-9]{64}")))
        require(download == "https://github.com/jerrylusato/phone-usage-tracker/" +
            "releases/download/v$version/phone-usage-$version.apk")
        require(notes.length <= 4096)
    }

    fun newerThan(installedBuild: Int): Boolean = build > installedBuild

    fun acceptsPackage(id: String?, name: String?, code: Long, sameSigner: Boolean): Boolean =
        id == "com.jeremiah.phoneusage" && name == version && code == build && sameSigner

    fun verifyBytes(source: InputStream, target: OutputStream? = null, progress: (Int) -> Unit = {}) {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(32 * 1024)
        var total = 0L
        while (true) {
            val count = source.read(buffer)
            if (count < 0) break
            total += count
            require(total <= size)
            digest.update(buffer, 0, count)
            target?.write(buffer, 0, count)
            progress((total * 100 / size).toInt())
        }
        require(total == size && digest.digest().joinToString("") { "%02x".format(it) } == sha256)
    }
}

internal fun assetRedirect(origin: URL, location: String): URL {
    val target = URL(origin, location)
    require(target.protocol == "https" && target.port == -1 && target.userInfo == null)
    require(target.host == "release-assets.githubusercontent.com" || target.host == "objects.githubusercontent.com")
    return target
}
