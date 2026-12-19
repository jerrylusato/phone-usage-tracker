package com.jeremiah.phoneusage

import com.jeremiah.phoneusage.updates.PhoneRelease
import com.jeremiah.phoneusage.updates.assetRedirect
import com.jeremiah.phoneusage.updates.checkDue
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.net.URL

class UpdateTest {
    private val release = PhoneRelease(
        "1.3.0", 5, 3, "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
        "https://github.com/jerrylusato/phone-usage-tracker/releases/download/v1.3.0/phone-usage-1.3.0.apk", "",
    )

    @Test fun dailyCadence() {
        assertTrue(checkDue(0, 1))
        assertFalse(checkDue(1, 86_400_000))
        assertTrue(checkDue(1, 86_400_001))
        assertTrue(checkDue(100, 1))
    }

    @Test fun offersOnlyHigherBuilds() {
        assertTrue(release.newerThan(4))
        assertFalse(release.newerThan(5))
        assertFalse(release.newerThan(6))
    }

    @Test fun cachedApkIsRechecked() {
        release.verifyBytes("abc".byteInputStream())
        assertThrows(IllegalArgumentException::class.java) { release.verifyBytes("bad".byteInputStream()) }
    }

    @Test fun rejectsUntrustedSources() {
        val origin = URL(release.download)
        assertThrows(IllegalArgumentException::class.java) { release.copy(download = "https://example.com") }
        for (bad in listOf("http://objects.githubusercontent.com/a", "https://example.com", "https://objects.githubusercontent.com@evil.com")) {
            assertThrows(IllegalArgumentException::class.java) { assetRedirect(origin, bad) }
        }
        assertEquals("release-assets.githubusercontent.com",
            assetRedirect(origin, "https://release-assets.githubusercontent.com/a").host)
    }

    @Test fun verifiesBytesAndIdentity() {
        fun copy(data: String) = release.verifyBytes(data.byteInputStream(), ByteArrayOutputStream()) {}
        copy("abc")
        for (bad in listOf("a", "abcd", "abb")) {
            assertThrows(IllegalArgumentException::class.java) { copy(bad) }
        }
        val id = "com.jeremiah.phoneusage"
        assertTrue(release.acceptsPackage(id, release.version, 5, true))
        assertFalse(release.acceptsPackage(id, release.version, 4, true))
        assertFalse(release.acceptsPackage(id, release.version, 5, false))
        assertFalse(release.acceptsPackage("other", release.version, 5, true))
    }
}
