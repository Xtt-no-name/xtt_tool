package com.xtt.toolbox.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

class UpdateCheckerTest {
    private val validSha256 = "9e91f2eac0cbcfaa2493d191de139c7483203e530a7081d6ad7c9575f627865f"
    private val officialApkUrl =
        "https://github.com/Xtt-no-name/xtt_tool/releases/download/v1.0.6/xtt-toolbox-1.0.6.apk"

    @Test
    fun comparesPatchAndMinorVersions() {
        assertTrue(UpdateChecker.compareVersions("1.0.1", "1.0")!! > 0)
        assertTrue(UpdateChecker.compareVersions("1.0.10", "1.0.2")!! > 0)
        assertTrue(UpdateChecker.compareVersions("1.1.0", "1.0.9")!! > 0)
        assertEquals(0, UpdateChecker.compareVersions("1.0.1", "1.0.1")!!)
        assertEquals(0, UpdateChecker.compareVersions("v1.0", "1.0.0")!!)
    }

    @Test
    fun rejectsInvalidVersions() {
        assertNull(UpdateChecker.compareVersions("1.0-beta", "1.0"))
        assertNull(UpdateChecker.parseVersion("v"))
        assertNull(UpdateChecker.parseVersion("1..0"))
        assertNull(UpdateChecker.parseVersion("01.a.1"))
    }

    @Test
    fun allowsOnlyThisRepositoryReleaseDownloads() {
        assertTrue(
            UpdateChecker.isAllowedDownloadUrl(
                "https://github.com/Xtt-no-name/xtt_tool/releases/download/v1.0.1/xtt-toolbox-1.0.1.apk",
            ),
        )
        assertTrue(
            UpdateChecker.isAllowedReleaseUrl(
                "https://github.com/Xtt-no-name/xtt_tool/releases/tag/v1.0.1",
            ),
        )
    }

    @Test
    fun rejectsLookalikeOrInsecureUrls() {
        assertFalse(
            UpdateChecker.isAllowedDownloadUrl(
                "http://github.com/Xtt-no-name/xtt_tool/releases/download/v1.0.1/xtt-toolbox-1.0.1.apk",
            ),
        )
        assertFalse(
            UpdateChecker.isAllowedDownloadUrl(
                "https://github.com/Other/xtt_tool/releases/download/v1.0.1/xtt-toolbox-1.0.1.apk",
            ),
        )
        assertFalse(
            UpdateChecker.isAllowedDownloadUrl(
                "https://github.com/Xtt-no-name/xtt_tool/releases/tag/v1.0.1",
            ),
        )
        assertFalse(
            UpdateChecker.isAllowedReleaseUrl(
                "https://evil.example/Xtt-no-name/xtt_tool/releases/tag/v1.0.1",
            ),
        )
    }

    @Test
    fun comparesReleaseVersionCodeInsteadOfVersionNameOnly() {
        val json = releaseJson(tag = "v9.9.9", versionCode = 4)

        val newer = UpdateChecker.parseLatestRelease(json, "1.0.2", 3)
        assertTrue(newer is UpdateCheckResult.Available)
        assertEquals(4, (newer as UpdateCheckResult.Available).info.latestVersionCode)

        val same = UpdateChecker.parseLatestRelease(json, "1.0.3", 4)
        assertTrue(same is UpdateCheckResult.UpToDate)

        val newerLocal = UpdateChecker.parseLatestRelease(json, "1.0.4", 5)
        assertTrue(newerLocal is UpdateCheckResult.UpToDate)
    }

    @Test
    fun rejectsReleaseWithoutVersionCode() {
        val json = releaseJson(tag = "v1.0.4", versionCode = null)
        assertTrue(UpdateChecker.parseLatestRelease(json, "1.0.3", 4) is UpdateCheckResult.Failure)
    }

    @Test
    fun rejectsDraftAndPrerelease() {
        val draft = releaseJson(tag = "v1.0.4", versionCode = 5, draft = true)
        val prerelease = releaseJson(tag = "v1.0.4", versionCode = 5, prerelease = true)
        assertTrue(UpdateChecker.parseLatestRelease(draft, "1.0.3", 4) is UpdateCheckResult.Failure)
        assertTrue(UpdateChecker.parseLatestRelease(prerelease, "1.0.3", 4) is UpdateCheckResult.Failure)
    }

    @Test
    fun parsesManifestWithMirrorsAndReturnsAvailable() {
        val result = UpdateChecker.parseUpdateManifest(
            jsonText = manifestJson(),
            currentVersion = "1.0.5",
            currentVersionCode = 6,
            sourceLabel = "国内加速源（Fastly CDN）",
        )

        assertTrue(result is UpdateCheckResult.Available)
        val info = (result as UpdateCheckResult.Available).info
        assertEquals("1.0.6", info.latestVersion)
        assertEquals(7, info.latestVersionCode)
        assertEquals(validSha256, info.apkSha256)
        assertEquals(8_836_760L, info.apkSizeBytes)
        assertEquals("国内加速源（Fastly CDN）", info.sourceLabel)
        assertEquals(4, info.downloadSources.size)
        assertTrue(info.downloadSources[0].isMirror)
        assertEquals("https://ghfast.top/$officialApkUrl", info.downloadSources[0].url)
        assertEquals("github-direct", info.downloadSources.last().id)
        assertEquals(officialApkUrl, info.downloadSources.last().url)
    }

    @Test
    fun parsesManifestAndReturnsUpToDate() {
        val result = UpdateChecker.parseUpdateManifest(
            jsonText = manifestJson(),
            currentVersion = "1.0.6",
            currentVersionCode = 7,
            sourceLabel = "国内加速源（jsDelivr）",
        )

        assertTrue(result is UpdateCheckResult.UpToDate)
        val upToDate = result as UpdateCheckResult.UpToDate
        assertEquals("1.0.6", upToDate.latestVersion)
        assertEquals(7, upToDate.latestVersionCode)
        assertEquals("国内加速源（jsDelivr）", upToDate.sourceLabel)
    }

    @Test
    fun rejectsManifestWithoutValidSha256() {
        assertManifestFailure(manifestJson(apkSha256 = null), "SHA-256")
        assertManifestFailure(manifestJson(apkSha256 = ""), "SHA-256")
        assertManifestFailure(manifestJson(apkSha256 = "abc123"), "SHA-256")
        assertManifestFailure(manifestJson(apkSha256 = validSha256.dropLast(1)), "SHA-256")
    }

    @Test
    fun rejectsManifestUrlsOutsideRepository() {
        assertManifestFailure(
            manifestJson(apkUrl = "https://evil.example/xtt-toolbox-1.0.6.apk"),
            "APK 地址",
        )
        assertManifestFailure(
            manifestJson(releaseUrl = "https://evil.example/Xtt-no-name/xtt_tool/releases/tag/v1.0.6"),
            "Release 地址",
        )
        assertManifestFailure(
            manifestJson(apkUrl = "https://github.com/Other/xtt_tool/releases/download/v1.0.6/xtt-toolbox-1.0.6.apk"),
            "APK 地址",
        )
    }

    @Test
    fun rejectsManifestWithInvalidSchemaOrVersionCode() {
        assertManifestFailure(manifestJson(schemaVersion = 2), "版本不受支持")
        assertManifestFailure(manifestJson(versionCode = 0), "versionCode")
        assertManifestFailure(manifestJson(versionName = "1.0-beta"), "版本号")
    }

    @Test
    fun fallsBackToNextCdnWhenEarlierSourceFails() {
        val sources = listOf(
            UpdateMetadataSource("cdn-1", "CDN 1", "https://cdn1.example/update.json"),
            UpdateMetadataSource("cdn-2", "CDN 2", "https://cdn2.example/update.json"),
        )
        val attempted = mutableListOf<String>()

        val result = UpdateChecker.checkWithFetcher("1.0.5", 6, sources) { source ->
            attempted += source.id
            when (source.id) {
                "cdn-1" -> throw IOException("连接超时")
                else -> manifestJson()
            }
        }

        assertTrue(result is UpdateCheckResult.Available)
        val info = (result as UpdateCheckResult.Available).info
        assertEquals("CDN 2", info.sourceLabel)
        assertEquals(listOf("cdn-1", "cdn-2"), attempted)
        assertEquals("github-direct", info.downloadSources.last().id)
    }

    @Test
    fun fallsBackToGithubApiWhenCdnReturnsBrokenJson() {
        val sources = listOf(
            UpdateMetadataSource("cdn-1", "CDN 1", "https://cdn1.example/update.json"),
            UpdateMetadataSource("cdn-2", "CDN 2", "https://cdn2.example/update.json"),
            UpdateMetadataSource(
                "github-api",
                "GitHub 官方",
                "https://api.github.com/repos/Xtt-no-name/xtt_tool/releases/latest",
                isGitHubApi = true,
            ),
        )
        val attempted = mutableListOf<String>()

        val result = UpdateChecker.checkWithFetcher("1.0.5", 6, sources) { source ->
            attempted += source.id
            when (source.id) {
                "cdn-1" -> throw IOException("连接被重置")
                "cdn-2" -> "{\"versionName\":"
                else -> releaseJson(tag = "v9.9.9", versionCode = 9)
            }
        }

        assertTrue(result is UpdateCheckResult.Available)
        val info = (result as UpdateCheckResult.Available).info
        assertEquals("9.9.9", info.latestVersion)
        assertEquals(9, info.latestVersionCode)
        assertEquals(listOf("cdn-1", "cdn-2", "github-api"), attempted)
    }

    @Test
    fun reportsFailureWhenAllSourcesFail() {
        val sources = listOf(
            UpdateMetadataSource("cdn-1", "CDN 1", "https://cdn1.example/update.json"),
            UpdateMetadataSource("cdn-2", "CDN 2", "https://cdn2.example/update.json"),
        )

        val result = UpdateChecker.checkWithFetcher("1.0.5", 6, sources) { source ->
            when (source.id) {
                "cdn-1" -> throw IOException("连接失败")
                else -> "{broken"
            }
        }

        assertTrue(result is UpdateCheckResult.Failure)
        assertTrue(
            (result as UpdateCheckResult.Failure).message.contains("无法连接更新源"),
        )
    }

    @Test
    fun reportsPermissionFailureImmediately() {
        val sources = listOf(
            UpdateMetadataSource("cdn-1", "CDN 1", "https://cdn1.example/update.json"),
            UpdateMetadataSource("cdn-2", "CDN 2", "https://cdn2.example/update.json"),
        )
        var calls = 0

        val result = UpdateChecker.checkWithFetcher("1.0.5", 6, sources) {
            calls += 1
            throw SecurityException("no permission")
        }

        assertTrue(result is UpdateCheckResult.Failure)
        assertEquals("没有网络访问权限", (result as UpdateCheckResult.Failure).message)
        assertEquals(1, calls)
    }

    @Test
    fun staleCdnUpToDateDoesNotShadowNewerVersionFromHighFreshnessSource() {
        val sources = listOf(
            UpdateMetadataSource(
                id = "jsdelivr-fastly",
                label = "Fastly CDN",
                url = "https://fastly.example/update.json",
                isHighFreshness = false,
            ),
            UpdateMetadataSource(
                id = "jsdelivr-cf",
                label = "Cloudflare CDN",
                url = "https://cf.example/update.json",
                isHighFreshness = false,
            ),
            UpdateMetadataSource(
                id = "ghfast-raw",
                label = "国内实时源",
                url = "https://ghfast.example/update.json",
                isHighFreshness = true,
            ),
        )
        val attempted = mutableListOf<String>()

        val result = UpdateChecker.checkWithFetcher("1.0.6", 7, sources) { source ->
            attempted += source.id
            when (source.id) {
                "jsdelivr-fastly" -> manifestJson(versionName = "1.0.6", versionCode = 7)
                "ghfast-raw" -> manifestJson(versionName = "1.0.7", versionCode = 8)
                else -> throw AssertionError("不应重复探测同级慢缓存源: ${source.id}")
            }
        }

        assertTrue(result is UpdateCheckResult.Available)
        val info = (result as UpdateCheckResult.Available).info
        assertEquals("1.0.7", info.latestVersion)
        assertEquals(8, info.latestVersionCode)
        assertEquals("国内实时源", info.sourceLabel)
        assertEquals(listOf("jsdelivr-fastly", "ghfast-raw"), attempted)
    }

    @Test
    fun staleCdnOlderAvailableIsUpgradedByNewerHighFreshnessSource() {
        val sources = listOf(
            UpdateMetadataSource(
                id = "jsdelivr-fastly",
                label = "Fastly CDN",
                url = "https://fastly.example/update.json",
                isHighFreshness = false,
            ),
            UpdateMetadataSource(
                id = "ghfast-raw",
                label = "国内实时源",
                url = "https://ghfast.example/update.json",
                isHighFreshness = true,
            ),
        )

        val result = UpdateChecker.checkWithFetcher("1.0.5", 6, sources) { source ->
            when (source.id) {
                "jsdelivr-fastly" -> manifestJson(versionName = "1.0.6", versionCode = 7)
                else -> manifestJson(versionName = "1.0.7", versionCode = 8)
            }
        }

        assertTrue(result is UpdateCheckResult.Available)
        val info = (result as UpdateCheckResult.Available).info
        assertEquals("1.0.7", info.latestVersion)
        assertEquals(8, info.latestVersionCode)
        assertEquals("国内实时源", info.sourceLabel)
    }

    @Test
    fun keepsCdnResultWhenSubsequentHighFreshnessSourceFails() {
        val sources = listOf(
            UpdateMetadataSource(
                id = "jsdelivr-fastly",
                label = "Fastly CDN",
                url = "https://fastly.example/update.json",
                isHighFreshness = false,
            ),
            UpdateMetadataSource(
                id = "github-api",
                label = "GitHub 官方",
                url = "https://api.github.com/repos/Xtt-no-name/xtt_tool/releases/latest",
                isGitHubApi = true,
                isHighFreshness = true,
            ),
        )

        val result = UpdateChecker.checkWithFetcher("1.0.6", 7, sources) { source ->
            when (source.id) {
                "jsdelivr-fastly" -> manifestJson(versionName = "1.0.6", versionCode = 7)
                else -> throw IOException("网络不可达")
            }
        }

        assertTrue(result is UpdateCheckResult.UpToDate)
        val upToDate = result as UpdateCheckResult.UpToDate
        assertEquals("Fastly CDN", upToDate.sourceLabel)
        assertEquals(7, upToDate.latestVersionCode)
    }

    @Test
    fun highFreshnessUpToDateShortCircuitsWithoutQueryingFallbackSources() {
        val sources = listOf(
            UpdateMetadataSource(
                id = "ghfast-raw",
                label = "国内实时源",
                url = "https://ghfast.example/update.json",
                isHighFreshness = true,
            ),
            UpdateMetadataSource(
                id = "jsdelivr-fastly",
                label = "Fastly CDN",
                url = "https://fastly.example/update.json",
                isHighFreshness = false,
            ),
        )
        val attempted = mutableListOf<String>()

        val result = UpdateChecker.checkWithFetcher("1.0.7", 8, sources) { source ->
            attempted += source.id
            manifestJson(versionName = "1.0.7", versionCode = 8)
        }

        assertTrue(result is UpdateCheckResult.UpToDate)
        assertEquals(listOf("ghfast-raw"), attempted)
    }

    private fun assertManifestFailure(json: String, keyword: String) {
        val result = UpdateChecker.parseUpdateManifest(json, "1.0.5", 6)
        assertTrue(result is UpdateCheckResult.Failure)
        val message = (result as UpdateCheckResult.Failure).message
        assertTrue("预期错误信息包含 $keyword，实际为 $message", message.contains(keyword))
    }

    private fun manifestJson(
        versionName: String = "1.0.6",
        versionCode: Int = 7,
        apkSha256: String? = validSha256,
        apkUrl: String = officialApkUrl,
        releaseUrl: String = "https://github.com/Xtt-no-name/xtt_tool/releases/tag/v1.0.6",
        schemaVersion: Int? = 1,
        mirrors: List<String> = listOf("https://ghfast.top/", "https://gh-proxy.com/"),
    ): String = JSONObject().apply {
        if (schemaVersion != null) put("schemaVersion", schemaVersion)
        put("versionName", versionName)
        put("versionCode", versionCode)
        if (apkSha256 != null) put("apkSha256", apkSha256)
        put("apkSizeBytes", 8_836_760)
        put("releaseUrl", releaseUrl)
        put("apkUrl", apkUrl)
        put("releaseNotes", "测试更新说明")
        put("downloadMirrors", JSONArray(mirrors))
    }.toString()

    private fun releaseJson(
        tag: String,
        versionCode: Int?,
        prerelease: Boolean = false,
        draft: Boolean = false,
    ): String = JSONObject().apply {
        put("tag_name", tag)
        put("html_url", "https://github.com/Xtt-no-name/xtt_tool/releases/tag/$tag")
        put("prerelease", prerelease)
        put("draft", draft)
        put(
            "body",
            buildString {
                append("## 更新\n")
                if (versionCode != null) append("versionCode：").append(versionCode).append('\n')
                append("这是测试 Release。")
            },
        )
        put(
            "assets",
            JSONArray().put(
                JSONObject().apply {
                    put("name", "xtt-toolbox-$tag.apk")
                    put(
                        "browser_download_url",
                        "https://github.com/Xtt-no-name/xtt_tool/releases/download/$tag/xtt-toolbox-$tag.apk",
                    )
                    put("digest", "sha256:abc123")
                },
            ),
        )
    }.toString()
}
