package com.xtt.toolbox.data.update

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.security.MessageDigest

class UpdateDownloaderTest {
    private val apkUrl =
        "https://github.com/Xtt-no-name/xtt_tool/releases/download/v1.0.6/xtt-toolbox-1.0.6.apk"
    private val releaseUrl =
        "https://github.com/Xtt-no-name/xtt_tool/releases/tag/v1.0.6"

    private lateinit var updatesDir: File

    @Before
    fun setUp() {
        updatesDir = Files.createTempDirectory("update-downloader-test").toFile()
    }

    @After
    fun tearDown() {
        updatesDir.deleteRecursively()
    }

    @Test
    fun downloadsAndVerifiesApkAtomically() {
        val apkBytes = zipBytes()
        val expectedSha256 = sha256Of(apkBytes)
        val source = downloadSource("cdn-1", "国内镜像 1")
        val progress = mutableListOf<UpdateDownloadProgress>()
        val opener = UpdateStreamOpener {
            OpenedUpdateStream(ByteArrayInputStream(apkBytes), apkBytes.size.toLong())
        }

        val result = runBlocking {
            UpdateDownloader.downloadToDirectory(
                updatesDir = updatesDir,
                info = updateInfo(expectedSha256, listOf(source)),
                onProgress = { progress += it },
                opener = opener,
            )
        }

        assertTrue(result is UpdateDownloadResult.Success)
        val success = result as UpdateDownloadResult.Success
        assertEquals("国内镜像 1", success.sourceLabel)
        assertEquals(expectedSha256, success.sha256)
        assertEquals("xtt-toolbox-7.apk", success.apkFile.name)
        assertArrayEquals(apkBytes, success.apkFile.readBytes())
        assertFalse(File(updatesDir, "xtt-toolbox-7.apk.part").exists())
        assertEquals(1, updatesDir.listFiles()?.count { it.name.endsWith(".apk") })
        assertTrue(progress.isNotEmpty())
        assertEquals("国内镜像 1", progress.first().sourceLabel)
        assertEquals(apkBytes.size.toLong(), progress.last().downloadedBytes)
    }

    @Test
    fun fallsBackWhenMirrorReturnsHtmlErrorPage() {
        val htmlBytes = "<html>403 Forbidden</html>".toByteArray()
        val apkBytes = zipBytes()
        val expectedSha256 = sha256Of(apkBytes)
        val opener = UpdateStreamOpener { url ->
            val payload = if (url.contains("cdn-1")) htmlBytes else apkBytes
            OpenedUpdateStream(ByteArrayInputStream(payload), payload.size.toLong())
        }

        val result = runBlocking {
            UpdateDownloader.downloadToDirectory(
                updatesDir = updatesDir,
                info = updateInfo(
                    expectedSha256,
                    listOf(downloadSource("cdn-1", "线路 1"), downloadSource("cdn-2", "线路 2")),
                ),
                opener = opener,
            )
        }

        assertTrue(result is UpdateDownloadResult.Success)
        val success = result as UpdateDownloadResult.Success
        assertEquals("线路 2", success.sourceLabel)
        assertArrayEquals(apkBytes, success.apkFile.readBytes())
        assertFalse(File(updatesDir, "xtt-toolbox-7.apk.part").exists())
    }

    @Test
    fun fallsBackWhenFirstMirrorReturnsTamperedZip() {
        val goodBytes = zipBytes(fill = 0x42)
        val tamperedBytes = zipBytes(fill = 0x43)
        val expectedSha256 = sha256Of(goodBytes)
        val opener = UpdateStreamOpener { url ->
            val payload = if (url.contains("cdn-1")) tamperedBytes else goodBytes
            OpenedUpdateStream(ByteArrayInputStream(payload), payload.size.toLong())
        }

        val result = runBlocking {
            UpdateDownloader.downloadToDirectory(
                updatesDir = updatesDir,
                info = updateInfo(
                    expectedSha256,
                    listOf(downloadSource("cdn-1", "线路 1"), downloadSource("cdn-2", "线路 2")),
                ),
                opener = opener,
            )
        }

        assertTrue(result is UpdateDownloadResult.Success)
        val success = result as UpdateDownloadResult.Success
        assertEquals("线路 2", success.sourceLabel)
        assertArrayEquals(goodBytes, success.apkFile.readBytes())
        assertFalse(File(updatesDir, "xtt-toolbox-7.apk.part").exists())
    }

    @Test
    fun reportsFailureAndCleansUpWhenAllSourcesFail() {
        val goodBytes = zipBytes(fill = 0x42)
        val tamperedBytes = zipBytes(fill = 0x43)
        val htmlBytes = "<html>blocked</html>".toByteArray()
        val sources = listOf(
            downloadSource("cdn-1", "线路 1"),
            downloadSource("cdn-2", "线路 2"),
            downloadSource("cdn-3", "线路 3"),
        )
        val opener = UpdateStreamOpener { url ->
            when {
                url.contains("cdn-1") -> throw IOException("连接被拒绝")
                url.contains("cdn-2") ->
                    OpenedUpdateStream(ByteArrayInputStream(tamperedBytes), tamperedBytes.size.toLong())

                else -> OpenedUpdateStream(ByteArrayInputStream(htmlBytes), htmlBytes.size.toLong())
            }
        }

        val result = runBlocking {
            UpdateDownloader.downloadToDirectory(
                updatesDir = updatesDir,
                info = updateInfo(sha256Of(goodBytes), sources),
                opener = opener,
            )
        }

        assertTrue(result is UpdateDownloadResult.Failure)
        val failure = result as UpdateDownloadResult.Failure
        assertEquals(listOf("线路 1", "线路 2", "线路 3"), failure.triedSources)
        assertTrue(failure.message.contains("全部线路下载失败"))
        assertTrue(failure.message.contains("最后错误"))
        assertTrue(updatesDir.listFiles().isNullOrEmpty())
    }

    @Test
    fun rejectsPayloadLargerThanSecurityLimit() {
        val apkBytes = zipBytes()
        val source = downloadSource("cdn-1", "线路 1")
        val opener = UpdateStreamOpener {
            OpenedUpdateStream(
                ByteArrayInputStream(apkBytes),
                UpdateDownloader.MAX_APK_BYTES + 1L,
            )
        }

        val result = runBlocking {
            UpdateDownloader.downloadToDirectory(
                updatesDir = updatesDir,
                info = updateInfo(sha256Of(apkBytes), listOf(source)),
                opener = opener,
            )
        }

        assertTrue(result is UpdateDownloadResult.Failure)
        val failure = result as UpdateDownloadResult.Failure
        assertTrue(failure.message.contains("体积超出安全限制"))
        assertEquals(listOf("线路 1"), failure.triedSources)
        assertTrue(updatesDir.listFiles().isNullOrEmpty())
    }

    @Test
    fun rejectsMissingOrInvalidSha256BeforeOpeningStream() {
        var opened = 0
        val opener = UpdateStreamOpener {
            opened += 1
            throw IOException("不应打开网络流")
        }
        val source = downloadSource("cdn-1", "线路 1")

        val missing = runBlocking {
            UpdateDownloader.downloadToDirectory(
                updatesDir = updatesDir,
                info = updateInfo(null, listOf(source)),
                opener = opener,
            )
        }
        val invalid = runBlocking {
            UpdateDownloader.downloadToDirectory(
                updatesDir = updatesDir,
                info = updateInfo("abc123", listOf(source)),
                opener = opener,
            )
        }

        val expectedMessage =
            "该版本缺少官方 SHA-256 校验值，无法在应用内安全下载，请改用浏览器访问 GitHub 下载"
        assertTrue(missing is UpdateDownloadResult.Failure)
        assertEquals(expectedMessage, (missing as UpdateDownloadResult.Failure).message)
        assertTrue((missing as UpdateDownloadResult.Failure).triedSources.isEmpty())
        assertTrue(invalid is UpdateDownloadResult.Failure)
        assertEquals(expectedMessage, (invalid as UpdateDownloadResult.Failure).message)
        assertEquals(0, opened)
    }

    @Test
    fun reusesVerifiedCacheAndCleansOldVersions() {
        val apkBytes = zipBytes(fill = 0x55)
        val expectedSha256 = sha256Of(apkBytes)
        val target = File(updatesDir, "xtt-toolbox-7.apk")
        target.writeBytes(apkBytes)
        val oldApk = File(updatesDir, "xtt-toolbox-6.apk")
        oldApk.writeBytes(zipBytes(fill = 0x11))
        val oldPart = File(updatesDir, "xtt-toolbox-6.apk.part")
        oldPart.writeText("partial")
        val keep = File(updatesDir, "keep.txt")
        keep.writeText("keep")
        var opened = 0
        val progress = mutableListOf<UpdateDownloadProgress>()
        val opener = UpdateStreamOpener {
            opened += 1
            throw IOException("缓存命中时不应打开网络流")
        }

        val result = runBlocking {
            UpdateDownloader.downloadToDirectory(
                updatesDir = updatesDir,
                info = updateInfo(
                    expectedSha256,
                    listOf(downloadSource("cdn-1", "线路 1")),
                ),
                onProgress = { progress += it },
                opener = opener,
            )
        }

        assertTrue(result is UpdateDownloadResult.Success)
        val success = result as UpdateDownloadResult.Success
        assertEquals("本地已校验缓存", success.sourceLabel)
        assertEquals(expectedSha256, success.sha256)
        assertTrue(success.apkFile.exists())
        assertFalse(oldApk.exists())
        assertFalse(oldPart.exists())
        assertTrue(keep.exists())
        assertEquals(0, opened)
        assertEquals(1, progress.size)
        assertEquals("本地已校验缓存", progress.single().sourceLabel)
        assertEquals(apkBytes.size.toLong(), progress.single().downloadedBytes)
        assertEquals(progress.single().downloadedBytes, progress.single().totalBytes)
    }

    private fun updateInfo(
        sha256: String?,
        sources: List<UpdateDownloadSource>,
        apkSizeBytes: Long? = null,
    ): UpdateInfo = UpdateInfo(
        currentVersion = "1.0.5",
        currentVersionCode = 6,
        latestVersion = "1.0.6",
        latestVersionCode = 7,
        releaseUrl = releaseUrl,
        apkUrl = apkUrl,
        apkSha256 = sha256,
        releaseNotes = null,
        apkSizeBytes = apkSizeBytes,
        sourceLabel = "GitHub 官方",
        downloadSources = sources,
    )

    private fun downloadSource(id: String, label: String): UpdateDownloadSource =
        UpdateDownloadSource(
            id = id,
            label = label,
            url = "https://mirror.example/$id/xtt-toolbox-1.0.6.apk",
            isMirror = true,
        )

    private fun zipBytes(size: Int = 1024, fill: Byte = 0x42): ByteArray {
        val bytes = ByteArray(size) { fill }
        bytes[0] = 0x50.toByte()
        bytes[1] = 0x4B.toByte()
        bytes[2] = 0x03.toByte()
        bytes[3] = 0x04.toByte()
        return bytes
    }

    private fun sha256Of(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString(separator = "") { byte -> "%02x".format(byte.toInt() and 0xFF) }
}
