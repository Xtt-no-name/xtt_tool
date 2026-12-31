package com.xtt.toolbox.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateMirrorPolicyTest {
    private val sha256 = "9e91f2eac0cbcfaa2493d191de139c7483203e530a7081d6ad7c9575f627865f"
    private val officialApkUrl =
        "https://github.com/Xtt-no-name/xtt_tool/releases/download/v1.0.6/xtt-toolbox-1.0.6.apk"

    @Test
    fun acceptsPublicHttpsMirrorPrefixes() {
        assertEquals(
            "https://ghfast.top/",
            UpdateMirrorPolicy.normalizeMirrorPrefix("  https://ghfast.top  "),
        )
        assertEquals(
            "https://ghfast.top/",
            UpdateMirrorPolicy.normalizeMirrorPrefix("https://ghfast.top/"),
        )
        assertEquals(
            "https://ghfast.top/proxy/",
            UpdateMirrorPolicy.normalizeMirrorPrefix("https://ghfast.top/proxy/"),
        )
        assertEquals(
            "https://ghfast.top:443/",
            UpdateMirrorPolicy.normalizeMirrorPrefix("https://ghfast.top:443/"),
        )
        assertEquals(
            "https://172.32.0.1/",
            UpdateMirrorPolicy.normalizeMirrorPrefix("https://172.32.0.1/"),
        )
    }

    @Test
    fun rejectsUnsafeMirrorPrefixes() {
        val unsafe = listOf(
            "",
            "ghfast.top",
            "http://ghfast.top/",
            "https://localhost/",
            "https://localhost./",
            "https://127.0.0.1/",
            "https://10.0.0.5/",
            "https://192.168.1.10/",
            "https://172.16.0.1/",
            "https://172.31.255.1/",
            "https://[::1]/",
            "https://[2001:db8::1]/",
            "https://user:pass@ghfast.top/",
            "https://ghfast.top/?token=1",
            "https://ghfast.top/#fragment",
            "https://ghfast.top/proxy/../evil/",
            "https://ghfast.top/proxy/sub/",
            "https://ghfast.top:8443/",
            "https://ghfast.top/%2e%2e/",
            "https://ghfast.top/space path/",
        )
        unsafe.forEach { raw ->
            assertNull("应拒绝镜像前缀: $raw", UpdateMirrorPolicy.normalizeMirrorPrefix(raw))
        }
    }

    @Test
    fun validatesSha256Strictly() {
        assertTrue(UpdateMirrorPolicy.isValidSha256(sha256))
        assertTrue(UpdateMirrorPolicy.isValidSha256(sha256.uppercase()))
        assertTrue(UpdateMirrorPolicy.isValidSha256("  $sha256  "))
        assertFalse(UpdateMirrorPolicy.isValidSha256(null))
        assertFalse(UpdateMirrorPolicy.isValidSha256(""))
        assertFalse(UpdateMirrorPolicy.isValidSha256("abc123"))
        assertFalse(UpdateMirrorPolicy.isValidSha256(sha256.dropLast(1)))
        assertFalse(UpdateMirrorPolicy.isValidSha256("g" + sha256.drop(1)))
    }

    @Test
    fun withoutValidSha256OnlyGithubDirectRemains() {
        val sources = UpdateMirrorPolicy.buildDownloadSources(
            officialApkUrl = officialApkUrl,
            remoteMirrors = listOf("https://ghfast.top/", "https://gh-proxy.com/"),
            apkSha256 = null,
        )
        assertEquals(1, sources.size)
        assertEquals("github-direct", sources.single().id)
        assertEquals(officialApkUrl, sources.single().url)
        assertFalse(sources.single().isMirror)

        val invalid = UpdateMirrorPolicy.buildDownloadSources(
            officialApkUrl = officialApkUrl,
            remoteMirrors = listOf("https://ghfast.top/"),
            apkSha256 = "not-a-sha256",
        )
        assertEquals(1, invalid.size)
        assertFalse(invalid.single().isMirror)
    }

    @Test
    fun buildsMirrorsBeforeGithubDirectWithValidSha256() {
        val sources = UpdateMirrorPolicy.buildDownloadSources(
            officialApkUrl = officialApkUrl,
            remoteMirrors = listOf("https://ghfast.top/", "https://gh-proxy.com/"),
            apkSha256 = sha256,
        )

        assertEquals(4, sources.size)
        assertEquals("mirror-0", sources[0].id)
        assertEquals("国内镜像 1", sources[0].label)
        assertEquals("https://ghfast.top/$officialApkUrl", sources[0].url)
        assertTrue(sources[0].isMirror)
        assertEquals("https://gh-proxy.com/$officialApkUrl", sources[1].url)
        assertEquals("mirror-2", sources[2].id)
        assertEquals("https://ghproxy.net/$officialApkUrl", sources[2].url)

        val direct = sources.last()
        assertEquals("github-direct", direct.id)
        assertEquals("GitHub 直连", direct.label)
        assertEquals(officialApkUrl, direct.url)
        assertFalse(direct.isMirror)
    }

    @Test
    fun deduplicatesMirrorsCaseInsensitivelyAndCapsAtFive() {
        val remoteMirrors = listOf(
            "https://mirror1.example/",
            "https://MIRROR1.example/",
            "https://mirror2.example/",
            "http://mirror3.example/",
            "https://mirror3.example/",
            "https://mirror4.example/",
            "https://mirror5.example/",
            "https://mirror6.example/",
        )

        val sources = UpdateMirrorPolicy.buildDownloadSources(
            officialApkUrl = officialApkUrl,
            remoteMirrors = remoteMirrors,
            apkSha256 = sha256,
        )
        val mirrors = sources.filter { it.isMirror }

        assertEquals(5, mirrors.size)
        assertEquals(
            listOf("mirror-0", "mirror-1", "mirror-2", "mirror-3", "mirror-4"),
            mirrors.map { it.id },
        )
        assertEquals(
            listOf(
                "https://mirror1.example/",
                "https://mirror2.example/",
                "https://mirror3.example/",
                "https://mirror4.example/",
                "https://mirror5.example/",
            ),
            mirrors.map { it.url.removeSuffix(officialApkUrl) },
        )
        assertEquals("github-direct", sources.last().id)
    }

    @Test
    fun rejectsOfficialUrlOutsideRepository() {
        val sources = UpdateMirrorPolicy.buildDownloadSources(
            officialApkUrl = "https://evil.example/xtt-toolbox-1.0.6.apk",
            remoteMirrors = listOf("https://ghfast.top/"),
            apkSha256 = sha256,
        )
        assertTrue(sources.isEmpty())
    }

    @Test
    fun prioritizesHighFreshnessRawMirrorsBeforeJsDelivrFallbacks() {
        val sources = UpdateMirrorPolicy.METADATA_SOURCES
        val firstJsDelivrIndex = sources.indexOfFirst { it.id.startsWith("jsdelivr-") }
        assertTrue("应包含 jsDelivr 兜底源", firstJsDelivrIndex > 0)

        val leadingSources = sources.take(firstJsDelivrIndex)
        assertTrue(
            "jsDelivr 之前应全部为高新鲜度 raw 镜像源",
            leadingSources.all { it.isHighFreshness && it.url.contains("raw.githubusercontent.com") },
        )
        val jsDelivrSources = sources.filter { it.id.startsWith("jsdelivr-") }
        assertEquals(3, jsDelivrSources.size)
        assertTrue(jsDelivrSources.none { it.isHighFreshness })
        assertTrue(sources.last().isGitHubApi)
        assertTrue(sources.last().isHighFreshness)
    }
}
