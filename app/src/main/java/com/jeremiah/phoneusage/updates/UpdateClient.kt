package com.jeremiah.phoneusage.updates

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import com.jeremiah.phoneusage.BuildConfig
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.net.URL
import javax.net.ssl.HttpsURLConnection

internal fun parseRelease(json: String): PhoneRelease? {
    val phone = JSONObject(json).getJSONObject("phone")
    require(phone.get("available") == true)
    return PhoneRelease(
        phone.getString("version"), phone.getLong("build"), phone.getLong("size"),
        phone.getString("sha256"), phone.getString("download"), phone.optString("notes"),
    ).takeIf { it.newerThan(BuildConfig.VERSION_CODE) }
}

private fun <T> request(url: URL, redirect: Boolean, read: (InputStream) -> T): T {
    val connection = url.openConnection() as HttpsURLConnection
    connection.apply {
        instanceFollowRedirects = false
        useCaches = false
        connectTimeout = 10_000
        readTimeout = 20_000
        setRequestProperty("Accept-Encoding", "identity")
    }
    try {
        if (redirect && connection.responseCode in setOf(301, 302, 303, 307, 308)) {
            val target = assetRedirect(url, requireNotNull(connection.getHeaderField("Location")))
            return request(target, false, read)
        }
        require(connection.responseCode == 200)
        return connection.inputStream.use(read)
    } finally {
        connection.disconnect()
    }
}

internal fun fetchMetadata(): String = request(URL(RELEASE_API), false) { input ->
    val reader = input.bufferedReader()
    val buffer = CharArray(64 * 1024)
    var length = 0
    while (length < buffer.size) {
        val count = reader.read(buffer, length, buffer.size - length)
        if (count < 0) break
        length += count
    }
    require(length < buffer.size)
    String(buffer, 0, length)
}

@Suppress("DEPRECATION")
private fun PackageInfo.currentSigners() =
    if (Build.VERSION.SDK_INT >= 28) signingInfo?.apkContentsSigners?.toSet() else signatures?.toSet()

@Suppress("DEPRECATION", "PackageManagerGetSignatures")
private fun verifyApk(context: Context, file: File, release: PhoneRelease) {
    val manager = context.packageManager
    val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES
        else PackageManager.GET_SIGNATURES
    val apk = requireNotNull(manager.getPackageArchiveInfo(file.path, flags))
    val signers = manager.getPackageInfo(context.packageName, flags).currentSigners()
    require(release.newerThan(BuildConfig.VERSION_CODE))
    require(release.acceptsPackage(
        apk.packageName, apk.versionName, PackageInfoCompat.getLongVersionCode(apk),
        !signers.isNullOrEmpty() && signers == apk.currentSigners(),
    ))
}

// Android may recreate the process while the user grants install permission.
internal fun restoreApk(context: Context, file: File, release: PhoneRelease?): Boolean {
    if (!file.isFile) return false
    try {
        requireNotNull(release)
        file.inputStream().use { release.verifyBytes(it) }
        verifyApk(context, file, release)
        return true
    } catch (_: Exception) {
        file.delete()
        return false
    }
}

internal fun downloadApk(context: Context, file: File, release: PhoneRelease, progress: (Int) -> Unit) {
    file.parentFile?.mkdirs()
    var verified = false
    try {
        request(URL(release.download), true) { source ->
            file.outputStream().use { release.verifyBytes(source, it, progress) }
        }
        verifyApk(context, file, release)
        verified = true
    } finally {
        if (!verified) file.delete()
    }
}
