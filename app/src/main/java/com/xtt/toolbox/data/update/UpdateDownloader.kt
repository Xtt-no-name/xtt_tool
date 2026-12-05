package com.xtt.toolbox.data.update

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File
import java.io.FileOutputStream
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** 下载进度；totalBytes 未知时为 -1。 */
data class UpdateDownloadProgress(
    val sourceLabel: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
)

sealed interface UpdateDownloadResult {
    data class Success(
        val apkFile: File,
        val sourceLabel: String,
        val sha256: String,
    ) : UpdateDownloadResult

    data object Cancelled : UpdateDownloadResult

    data class Failure(
        val message: String,
        val triedSources: List<String>,
    ) : UpdateDownloadResult
}

internal data class OpenedUpdateStream(
    val inputStream: InputStream,
    val contentLength: Long,
) : Closeable {
    override fun close() = inputStream.close()
}

internal fun interface UpdateStreamOpener {
    fun open(url: String): OpenedUpdateStream
}

/**
 * 应用内 APK 流式下载器。
 *
 * 下载前强制校验官方 SHA-256，逐线路故障转移；任何线路失败都会清理 .part，
 * 只有通过摘要与 ZIP 魔数校验的内容才会原子替换为正式缓存文件。
 */
object UpdateDownloader {
    const val MAX_APK_BYTES = 150L * 1024L * 1024L

    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 25_000
    private const val MAX_REDIRECTS = 5
    private const val USER_AGENT = "xtt-toolbox-android-update-download"
    private const val BUFFER_SIZE = 16 * 1024
    private const val PROGRESS_INTERVAL_MS = 120L
    private const val CACHED_SOURCE_LABEL = "本地已校验缓存"
    private const val MISSING_SHA_MESSAGE =
        "该版本缺少官方 SHA-256 校验值，无法在应用内安全下载，请改用浏览器访问 GitHub 下载"
    private val ZIP_MAGIC = byteArrayOf(0x50.toByte(), 0x4B.toByte(), 0x03.toByte(), 0x04.toByte())
    private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
    private const val HEX_DIGITS = "0123456789abcdef"

    /** 公开入口：在 IO 调度器上执行，缓存目录固定为 cacheDir/updates。 */
    suspend fun download(
        context: Context,
        info: UpdateInfo,
        preferredSource: UpdateDownloadSource? = null,
        onProgress: (UpdateDownloadProgress) -> Unit = {},
    ): UpdateDownloadResult = withContext(Dispatchers.IO) {
        downloadToDirectory(
            updatesDir = File(context.cacheDir, "updates"),
            info = info,
            preferredSource = preferredSource,
            onProgress = onProgress,
        )
    }

    internal suspend fun downloadToDirectory(
        updatesDir: File,
        info: UpdateInfo,
        preferredSource: UpdateDownloadSource? = null,
        onProgress: (UpdateDownloadProgress) -> Unit = {},
        opener: UpdateStreamOpener = UpdateStreamOpener { openHttpsStream(it) },
    ): UpdateDownloadResult {
        currentCoroutineContext().ensureActive()

        val expectedSha256 = info.apkSha256?.trim()?.lowercase().orEmpty()
        if (!UpdateMirrorPolicy.isValidSha256(expectedSha256)) {
            return UpdateDownloadResult.Failure(MISSING_SHA_MESSAGE, emptyList())
        }

        if (!updatesDir.isDirectory && !updatesDir.mkdirs() && !updatesDir.isDirectory) {
            return UpdateDownloadResult.Failure("无法创建更新缓存目录", emptyList())
        }

        val targetFile = File(updatesDir, "xtt-toolbox-${info.latestVersionCode}.apk")
        cleanStaleFiles(updatesDir, targetFile)

        if (isValidCachedApk(targetFile, expectedSha256)) {
            val cachedLength = targetFile.length()
            onProgress(UpdateDownloadProgress(CACHED_SOURCE_LABEL, cachedLength, cachedLength))
            return UpdateDownloadResult.Success(targetFile, CACHED_SOURCE_LABEL, expectedSha256)
        }
        if (targetFile.exists() && !targetFile.delete()) {
            return UpdateDownloadResult.Failure("无法清理损坏的本地缓存", emptyList())
        }

        val candidates = if (preferredSource != null) {
            listOf(preferredSource)
        } else {
            info.downloadSources.ifEmpty {
                UpdateMirrorPolicy.buildDownloadSources(
                    officialApkUrl = info.apkUrl,
                    remoteMirrors = emptyList(),
                    apkSha256 = expectedSha256,
                )
            }
        }
        if (candidates.isEmpty()) {
            return UpdateDownloadResult.Failure("没有可用的下载线路", emptyList())
        }

        val partFile = File(updatesDir, "${targetFile.name}.part")
        val triedSources = mutableListOf<String>()
        var lastError = "未知错误"

        for (source in candidates) {
            currentCoroutineContext().ensureActive()
            triedSources += source.label
            partFile.delete()

            try {
                downloadFromSource(
                    source = source,
                    partFile = partFile,
                    info = info,
                    expectedSha256 = expectedSha256,
                    opener = opener,
                    onProgress = onProgress,
                )

                if (!partFile.isFile || partFile.length() < 4L) {
                    throw IOException("下载内容为空")
                }
                if (targetFile.exists() && !targetFile.delete()) {
                    throw IOException("无法覆盖本地缓存")
                }
                if (!partFile.renameTo(targetFile)) {
                    throw IOException("无法保存安装包")
                }
                return UpdateDownloadResult.Success(targetFile, source.label, expectedSha256)
            } catch (cancelled: CancellationException) {
                partFile.delete()
                throw cancelled
            } catch (security: SecurityException) {
                partFile.delete()
                return UpdateDownloadResult.Failure("没有网络访问权限", triedSources.toList())
            } catch (error: IOException) {
                lastError = error.message ?: "下载失败"
                partFile.delete()
            } catch (error: Exception) {
                lastError = error.message ?: "下载失败"
                partFile.delete()
            } finally {
                if (partFile.exists()) {
                    partFile.delete()
                }
            }
        }

        return UpdateDownloadResult.Failure(
            "全部线路下载失败，请检查网络或改用浏览器下载（最后错误：$lastError）",
            triedSources.toList(),
        )
    }

    private suspend fun downloadFromSource(
        source: UpdateDownloadSource,
        partFile: File,
        info: UpdateInfo,
        expectedSha256: String,
        opener: UpdateStreamOpener,
        onProgress: (UpdateDownloadProgress) -> Unit,
    ) {
        val stream = opener.open(source.url)
        stream.use { opened ->
            val contentLength = opened.contentLength
            if (contentLength > MAX_APK_BYTES) {
                throw IOException("安装包体积超出安全限制")
            }
            val effectiveTotal = if (contentLength > 0L) {
                contentLength
            } else {
                info.apkSizeBytes?.takeIf { it > 0L } ?: -1L
            }

            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(BUFFER_SIZE)
            val header = ByteArray(4)
            var headerBytes = 0
            var downloaded = 0L
            var lastProgressAt = System.currentTimeMillis()
            onProgress(UpdateDownloadProgress(source.label, 0L, effectiveTotal))

            FileOutputStream(partFile).use { output ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = opened.inputStream.read(buffer)
                    if (read < 0) break
                    if (read == 0) continue

                    if (downloaded + read > MAX_APK_BYTES) {
                        throw IOException("安装包体积超出安全限制")
                    }

                    var cursor = 0
                    while (headerBytes < 4 && cursor < read) {
                        header[headerBytes] = buffer[cursor]
                        headerBytes += 1
                        cursor += 1
                    }
                    if (headerBytes == 4 && !hasZipMagic(header)) {
                        throw IOException("下载内容不是有效的 APK 文件")
                    }

                    output.write(buffer, 0, read)
                    digest.update(buffer, 0, read)
                    downloaded += read

                    val now = System.currentTimeMillis()
                    if (now - lastProgressAt >= PROGRESS_INTERVAL_MS ||
                        (effectiveTotal > 0L && downloaded == effectiveTotal)
                    ) {
                        lastProgressAt = now
                        onProgress(UpdateDownloadProgress(source.label, downloaded, effectiveTotal))
                    }
                }
            }

            if (headerBytes < 4) {
                throw IOException("下载内容不是有效的 APK 文件")
            }

            val actualSha256 = digest.digest().toHexString()
            if (actualSha256 != expectedSha256) {
                throw IOException("SHA-256 校验失败")
            }

            onProgress(UpdateDownloadProgress(source.label, downloaded, effectiveTotal))
        }
    }

    private fun isValidCachedApk(file: File, expectedSha256: String): Boolean {
        if (!file.isFile) return false
        val length = file.length()
        if (length < 4L || length > MAX_APK_BYTES) return false
        return try {
            hasZipMagic(file) && sha256Hex(file) == expectedSha256
        } catch (_: IOException) {
            false
        }
    }

    private fun hasZipMagic(file: File): Boolean {
        if (file.length() < 4L) return false
        val header = ByteArray(4)
        return try {
            file.inputStream().use { input ->
                var total = 0
                while (total < header.size) {
                    val read = input.read(header, total, header.size - total)
                    if (read < 0) return false
                    total += read
                }
            }
            hasZipMagic(header)
        } catch (_: IOException) {
            false
        }
    }

    private fun hasZipMagic(header: ByteArray): Boolean =
        header.size >= 4 &&
            header[0] == ZIP_MAGIC[0] &&
            header[1] == ZIP_MAGIC[1] &&
            header[2] == ZIP_MAGIC[2] &&
            header[3] == ZIP_MAGIC[3]

    private fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                if (read > 0) digest.update(buffer, 0, read)
            }
        }
        return digest.digest().toHexString()
    }

    private fun cleanStaleFiles(updatesDir: File, targetFile: File) {
        updatesDir.listFiles()?.forEach { file ->
            if (!file.isFile || file.name == targetFile.name) return@forEach
            if (file.name.endsWith(".apk") || file.name.endsWith(".part")) {
                file.delete()
            }
        }
    }

    private fun ByteArray.toHexString(): String = buildString(size * 2) {
        for (byte in this@toHexString) {
            val value = byte.toInt() and 0xFF
            append(HEX_DIGITS[value ushr 4])
            append(HEX_DIGITS[value and 0x0F])
        }
    }

    /**
     * 手动跟随 HTTPS 重定向，最多 5 次，任何跳转都不允许降级到 HTTP。
     * 返回的流关闭时同时关闭连接，避免连接泄漏。
     */
    private fun openHttpsStream(url: String): OpenedUpdateStream {
        var currentUrl = url
        var redirectCount = 0

        while (true) {
            val parsed = try {
                URL(currentUrl)
            } catch (_: Exception) {
                throw IOException("下载地址无效")
            }
            if (!parsed.protocol.equals("https", ignoreCase = true) || parsed.host.isNullOrBlank()) {
                throw IOException("下载地址必须使用 HTTPS")
            }

            val connection = try {
                (parsed.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("User-Agent", USER_AGENT)
                    setRequestProperty("Cache-Control", "no-cache")
                }
            } catch (_: Exception) {
                throw IOException("无法创建下载连接")
            }

            val responseCode = try {
                connection.responseCode
            } catch (error: Exception) {
                connection.disconnect()
                throw IOException("下载连接失败", error)
            }

            if (responseCode in 200..299) {
                return try {
                    val contentLength = connection.contentLengthLong
                    val input = connection.inputStream
                    OpenedUpdateStream(
                        inputStream = DisconnectingInputStream(input, connection),
                        contentLength = contentLength,
                    )
                } catch (error: Exception) {
                    connection.disconnect()
                    throw IOException("无法读取下载内容", error)
                }
            }

            if (responseCode in REDIRECT_CODES) {
                val nextUrl = try {
                    if (redirectCount >= MAX_REDIRECTS) {
                        throw IOException("重定向次数过多")
                    }
                    val location = connection.getHeaderField("Location")
                        ?: throw IOException("重定向缺少地址")
                    val next = URL(parsed, location)
                    if (!next.protocol.equals("https", ignoreCase = true) || next.host.isNullOrBlank()) {
                        throw IOException("不允许降级到 HTTP")
                    }
                    next.toString()
                } catch (error: Exception) {
                    connection.disconnect()
                    if (error is IOException) throw error
                    throw IOException("重定向地址无效", error)
                }
                connection.disconnect()
                currentUrl = nextUrl
                redirectCount += 1
                continue
            }

            connection.disconnect()
            throw IOException("HTTP $responseCode")
        }
    }

    private class DisconnectingInputStream(
        inputStream: InputStream,
        private val connection: HttpURLConnection,
    ) : FilterInputStream(inputStream) {
        override fun close() {
            try {
                super.close()
            } finally {
                connection.disconnect()
            }
        }
    }
}
