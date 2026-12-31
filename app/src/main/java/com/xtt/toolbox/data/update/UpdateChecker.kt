package com.xtt.toolbox.data.update

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val currentVersion: String,
    val currentVersionCode: Int,
    val latestVersion: String,
    val latestVersionCode: Int,
    val releaseUrl: String,
    val apkUrl: String,
    val apkSha256: String?,
    val releaseNotes: String?,
    val apkSizeBytes: Long? = null,
    val sourceLabel: String = "GitHub 官方",
    val downloadSources: List<UpdateDownloadSource> = emptyList(),
)

sealed interface UpdateCheckResult {
    data class UpToDate(
        val currentVersion: String,
        val latestVersion: String,
        val latestVersionCode: Int,
        val sourceLabel: String = "GitHub 官方",
    ) : UpdateCheckResult

    data class Available(val info: UpdateInfo) : UpdateCheckResult

    data class Failure(val message: String) : UpdateCheckResult
}

/**
 * 只读检查本项目正式发布版本。
 *
 * 优先使用国内 CDN / 镜像上的 update.json，失败后回退到 GitHub API；
 * 不下载 APK、不安装 APK，也不携带任何 Token。
 */
object UpdateChecker {
    const val REPOSITORY = "Xtt-no-name/xtt_tool"

    private const val USER_AGENT = "xtt-toolbox-android-update-check"
    private const val ACCEPT_GITHUB_API = "application/vnd.github+json"
    private const val CACHE_CONTROL = "no-cache"
    private const val CONNECT_TIMEOUT_MS = 6_000
    private const val READ_TIMEOUT_MS = 10_000
    private const val MAX_REDIRECTS = 3
    private const val SUPPORTED_SCHEMA_VERSION = 1
    private const val RELEASE_URL_PREFIX = "https://github.com/$REPOSITORY/releases/"
    private const val DOWNLOAD_URL_PREFIX = "https://github.com/$REPOSITORY/releases/download/"
    private const val ALL_SOURCES_FAILED_MESSAGE =
        "无法连接更新源，请检查网络后稍后重试（已尝试国内加速源与 GitHub）"
    private val VERSION_CODE_PATTERN = Regex("""(?i)versionCode\s*[:：]\s*(\d+)""")

    /** 默认网络入口：按策略顺序做多源故障转移。 */
    fun check(currentVersion: String, currentVersionCode: Int): UpdateCheckResult =
        checkWithFetcher(currentVersion, currentVersionCode) { source -> requestUrl(source) }

    /**
     * 可注入 fetcher 的检查实现，便于纯 JVM 单元测试验证故障转移与高新鲜度复核。
     *
     * 策略：
     * 1. 高新鲜度源（如 raw 镜像、GitHub 官方）返回合法结果后可直接采纳；
     * 2. 若首先命中的是长缓存 CDN 源（isHighFreshness == false），先保留为候选结果，
     *    跳过同级慢缓存源并继续向后续高新鲜度源复核，最终按最大合法 versionCode 择优，
     *    避免 12 小时边缘缓存遮蔽刚发布的新版本；
     * 3. 一旦遇到 SecurityException 立即终止，避免掩盖权限问题。
     */
    internal fun checkWithFetcher(
        currentVersion: String,
        currentVersionCode: Int,
        sources: List<UpdateMetadataSource> = UpdateMirrorPolicy.METADATA_SOURCES,
        fetcher: (UpdateMetadataSource) -> String,
    ): UpdateCheckResult {
        var bestResult: UpdateCheckResult? = null
        var bestVersionCode = -1

        for (source in sources) {
            // 已经从长缓存源拿到兜底结果时，不再重复探测其他慢缓存源，只向高新鲜度源复核。
            if (bestResult != null && !source.isHighFreshness) {
                continue
            }

            val body = try {
                fetcher(source)
            } catch (error: SecurityException) {
                return UpdateCheckResult.Failure("没有网络访问权限")
            } catch (error: IOException) {
                continue
            } catch (error: Exception) {
                continue
            }

            val parsed = try {
                if (source.isGitHubApi) {
                    parseLatestRelease(body, currentVersion, currentVersionCode)
                } else {
                    parseUpdateManifest(body, currentVersion, currentVersionCode, source.label)
                }
            } catch (error: SecurityException) {
                return UpdateCheckResult.Failure("没有网络访问权限")
            } catch (error: Exception) {
                continue
            }

            val candidate = when (parsed) {
                is UpdateCheckResult.UpToDate -> UpdateCheckResult.UpToDate(
                    currentVersion = parsed.currentVersion,
                    latestVersion = parsed.latestVersion,
                    latestVersionCode = parsed.latestVersionCode,
                    sourceLabel = source.label,
                )

                is UpdateCheckResult.Available -> parsed
                is UpdateCheckResult.Failure -> continue
            }

            val candidateVersionCode = when (candidate) {
                is UpdateCheckResult.Available -> candidate.info.latestVersionCode
                is UpdateCheckResult.UpToDate -> candidate.latestVersionCode
                is UpdateCheckResult.Failure -> -1
            }

            val shouldReplace = bestResult == null ||
                candidateVersionCode > bestVersionCode ||
                (candidateVersionCode == bestVersionCode && source.isHighFreshness)
            if (shouldReplace) {
                bestResult = candidate
                bestVersionCode = candidateVersionCode
            }

            // 命中高新鲜度源后立即返回当前最优结果，不再请求后续源。
            if (source.isHighFreshness) {
                return bestResult ?: candidate
            }
        }

        // 所有源都不可用时给出统一、可操作的中文提示。
        return bestResult ?: UpdateCheckResult.Failure(ALL_SOURCES_FAILED_MESSAGE)
    }

    internal fun parseLatestRelease(
        jsonText: String,
        currentVersion: String,
        currentVersionCode: Int,
    ): UpdateCheckResult {
        val json = JSONObject(jsonText)
        if (json.optBoolean("draft") || json.optBoolean("prerelease")) {
            return UpdateCheckResult.Failure("最新发布不是稳定版本")
        }

        val latestVersion = json.optString("tag_name").removePrefix("v").trim()
        if (parseVersion(latestVersion) == null) {
            return UpdateCheckResult.Failure("无法识别最新版本号")
        }
        if (parseVersion(currentVersion) == null) {
            return UpdateCheckResult.Failure("无法识别当前版本号")
        }

        val releaseNotes = json.optString("body").trim().takeIf { it.isNotEmpty() }
        val latestVersionCode = VERSION_CODE_PATTERN.find(releaseNotes.orEmpty())
            ?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: return UpdateCheckResult.Failure("Release 缺少 versionCode 信息")

        val releaseUrl = json.optString("html_url")
        if (!isAllowedReleaseUrl(releaseUrl)) {
            return UpdateCheckResult.Failure("Release 地址不属于本项目")
        }

        val assets = json.optJSONArray("assets")
            ?: return UpdateCheckResult.Failure("Release 中没有 APK 资产")
        var apkUrl: String? = null
        var apkSha256: String? = null
        var apkSizeBytes: Long? = null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val name = asset.optString("name")
            if (!name.startsWith("xtt-toolbox-") || !name.endsWith(".apk")) continue
            val candidate = asset.optString("browser_download_url")
            if (isAllowedDownloadUrl(candidate)) {
                apkUrl = candidate
                apkSha256 = asset.optString("digest")
                    .takeIf { it.startsWith("sha256:") }
                    ?.removePrefix("sha256:")
                apkSizeBytes = asset.optLong("size", -1L).takeIf { it > 0L }
                break
            }
        }
        if (apkUrl == null) {
            return UpdateCheckResult.Failure("Release 中没有可用的 APK 下载地址")
        }

        return if (latestVersionCode <= currentVersionCode) {
            UpdateCheckResult.UpToDate(currentVersion, latestVersion, latestVersionCode)
        } else {
            UpdateCheckResult.Available(
                UpdateInfo(
                    currentVersion = currentVersion,
                    currentVersionCode = currentVersionCode,
                    latestVersion = latestVersion,
                    latestVersionCode = latestVersionCode,
                    releaseUrl = releaseUrl,
                    apkUrl = apkUrl,
                    apkSha256 = apkSha256,
                    releaseNotes = releaseNotes,
                    apkSizeBytes = apkSizeBytes,
                    sourceLabel = "GitHub 官方",
                    downloadSources = UpdateMirrorPolicy.buildDownloadSources(
                        officialApkUrl = apkUrl,
                        remoteMirrors = emptyList(),
                        apkSha256 = apkSha256,
                    ),
                ),
            )
        }
    }

    /**
     * 解析仓库根目录的 update.json 清单。
     *
     * 清单必须指向本仓库的 Release 与下载地址，并提供合法 SHA-256；
     * 任一条件不满足都拒绝更新，防止镜像或 CDN 内容被篡改后下发安装包。
     */
    internal fun parseUpdateManifest(
        jsonText: String,
        currentVersion: String,
        currentVersionCode: Int,
        sourceLabel: String = "国内加速源",
    ): UpdateCheckResult {
        val json = try {
            JSONObject(jsonText)
        } catch (error: Exception) {
            return UpdateCheckResult.Failure("更新清单不是有效的 JSON")
        }

        val schemaVersion = when {
            !json.has("schemaVersion") || json.isNull("schemaVersion") -> SUPPORTED_SCHEMA_VERSION
            else -> json.optInt("schemaVersion", -1)
        }
        if (schemaVersion !in 1..SUPPORTED_SCHEMA_VERSION) {
            return UpdateCheckResult.Failure("更新清单版本不受支持")
        }

        val latestVersion = json.optString("versionName").trim()
        if (parseVersion(latestVersion) == null) {
            return UpdateCheckResult.Failure("无法识别最新版本号")
        }
        if (parseVersion(currentVersion) == null) {
            return UpdateCheckResult.Failure("无法识别当前版本号")
        }

        val latestVersionCode = json.optInt("versionCode", -1)
        if (latestVersionCode <= 0) {
            return UpdateCheckResult.Failure("更新清单缺少有效的 versionCode")
        }

        val releaseUrl = json.optString("releaseUrl").trim()
        if (!isAllowedReleaseUrl(releaseUrl)) {
            return UpdateCheckResult.Failure("更新清单中的 Release 地址不属于本项目")
        }

        val apkUrl = json.optString("apkUrl").trim()
        if (!isAllowedDownloadUrl(apkUrl)) {
            return UpdateCheckResult.Failure("更新清单中的 APK 地址不属于本项目")
        }

        val apkSha256 = json.optString("apkSha256").trim()
        if (!UpdateMirrorPolicy.isValidSha256(apkSha256)) {
            return UpdateCheckResult.Failure("更新清单缺少有效的 SHA-256 校验值")
        }

        val remoteMirrors = mutableListOf<String>()
        val mirrorsJson = json.optJSONArray("downloadMirrors")
        if (mirrorsJson != null) {
            for (index in 0 until mirrorsJson.length()) {
                val mirror = mirrorsJson.opt(index) as? String ?: continue
                if (mirror.isNotBlank()) remoteMirrors += mirror
            }
        }

        val apkSizeBytes = json.optLong("apkSizeBytes", -1L).takeIf { it > 0L }
        val releaseNotes = json.optString("releaseNotes").trim().takeIf { it.isNotEmpty() }

        return if (latestVersionCode <= currentVersionCode) {
            UpdateCheckResult.UpToDate(
                currentVersion = currentVersion,
                latestVersion = latestVersion,
                latestVersionCode = latestVersionCode,
                sourceLabel = sourceLabel,
            )
        } else {
            UpdateCheckResult.Available(
                UpdateInfo(
                    currentVersion = currentVersion,
                    currentVersionCode = currentVersionCode,
                    latestVersion = latestVersion,
                    latestVersionCode = latestVersionCode,
                    releaseUrl = releaseUrl,
                    apkUrl = apkUrl,
                    apkSha256 = apkSha256.lowercase(),
                    releaseNotes = releaseNotes,
                    apkSizeBytes = apkSizeBytes,
                    sourceLabel = sourceLabel,
                    downloadSources = UpdateMirrorPolicy.buildDownloadSources(
                        officialApkUrl = apkUrl,
                        remoteMirrors = remoteMirrors,
                        apkSha256 = apkSha256,
                    ),
                ),
            )
        }
    }

    /** 返回 1 表示 left 更新，0 表示相同，-1 表示 left 更旧；非法版本返回 null。 */
    internal fun compareVersions(left: String, right: String): Int? {
        val leftParts = parseVersion(left) ?: return null
        val rightParts = parseVersion(right) ?: return null
        val size = maxOf(leftParts.size, rightParts.size)
        for (index in 0 until size) {
            val a = leftParts.getOrElse(index) { 0 }
            val b = rightParts.getOrElse(index) { 0 }
            if (a != b) return a.compareTo(b)
        }
        return 0
    }

    internal fun parseVersion(value: String): List<Int>? {
        val normalized = value.trim().removePrefix("v")
        if (normalized.isBlank() || normalized.contains('-') || normalized.contains('+')) {
            return null
        }
        val parts = normalized.split('.')
        if (parts.any { part -> part.isEmpty() || part.any { !it.isDigit() } }) return null
        val numbers = parts.mapNotNull { it.toIntOrNull() }
        return numbers.takeIf { it.size == parts.size }
    }

    internal fun isAllowedReleaseUrl(url: String): Boolean {
        return isAllowedHttpsGithubUrl(url, RELEASE_URL_PREFIX)
    }

    internal fun isAllowedDownloadUrl(url: String): Boolean {
        return isAllowedHttpsGithubUrl(url, DOWNLOAD_URL_PREFIX)
    }

    private fun isAllowedHttpsGithubUrl(url: String, prefix: String): Boolean {
        if (!url.startsWith(prefix)) return false
        return try {
            val parsed = URL(url)
            parsed.protocol == "https" &&
                parsed.host == "github.com" &&
                !parsed.path.isNullOrBlank()
        } catch (error: Exception) {
            false
        }
    }

    /**
     * 拉取单个更新源。
     *
     * 仅允许 HTTPS，最多跟随 3 次重定向且拒绝任何降级到 HTTP 的跳转。
     */
    private fun requestUrl(source: UpdateMetadataSource): String {
        var currentUrl = source.url
        var redirects = 0
        while (true) {
            val target = try {
                URL(currentUrl)
            } catch (error: Exception) {
                throw IOException("更新源地址无效")
            }
            if (!target.protocol.equals("https", ignoreCase = true) || target.host.isNullOrBlank()) {
                throw IOException("更新源必须使用 HTTPS")
            }

            val connection = (target.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Cache-Control", CACHE_CONTROL)
                if (source.isGitHubApi) {
                    setRequestProperty("Accept", ACCEPT_GITHUB_API)
                }
            }
            try {
                val code = connection.responseCode
                when {
                    code in 200..299 -> {
                        return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    }

                    code in 300..399 -> {
                        if (redirects >= MAX_REDIRECTS) {
                            throw IOException("更新源重定向次数过多")
                        }
                        val location = connection.getHeaderField("Location")
                            ?: throw IOException("更新源重定向缺少地址")
                        val next = try {
                            URL(target, location).toString()
                        } catch (error: Exception) {
                            throw IOException("更新源重定向地址无效")
                        }
                        val nextUrl = try {
                            URL(next)
                        } catch (error: Exception) {
                            throw IOException("更新源重定向地址无效")
                        }
                        if (!nextUrl.protocol.equals("https", ignoreCase = true) ||
                            nextUrl.host.isNullOrBlank()
                        ) {
                            throw IOException("更新源不允许降级到 HTTP")
                        }
                        currentUrl = next
                        redirects += 1
                    }

                    else -> throw IOException("更新源返回 HTTP $code")
                }
            } finally {
                connection.disconnect()
            }
        }
    }
}
