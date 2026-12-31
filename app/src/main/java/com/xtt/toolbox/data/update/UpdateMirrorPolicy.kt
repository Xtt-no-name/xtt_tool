package com.xtt.toolbox.data.update

import java.net.URI

/** 更新清单来源，用于按顺序做多源故障转移与高新鲜度复核。 */
data class UpdateMetadataSource(
    val id: String,
    val label: String,
    val url: String,
    val isGitHubApi: Boolean = false,
    val isHighFreshness: Boolean = isGitHubApi,
)

/** 可供用户选择的 APK 下载线路。 */
data class UpdateDownloadSource(
    val id: String,
    val label: String,
    val url: String,
    val isMirror: Boolean,
)

/**
 * 更新源与下载镜像的集中策略。
 *
 * 所有公共镜像都只能拼接在本仓库 GitHub Release 下载地址之前，且必须携带有效 SHA-256 校验值；
 * 这样即使镜像返回被篡改的 APK，调用方仍可基于官方清单中的 SHA-256 拒绝安装。
 */
object UpdateMirrorPolicy {
    const val REPOSITORY = "Xtt-no-name/xtt_tool"

    val DEFAULT_MIRROR_PREFIXES: List<String> = listOf(
        "https://ghfast.top/",
        "https://gh-proxy.com/",
        "https://ghproxy.net/",
    )

    val METADATA_SOURCES: List<UpdateMetadataSource> = listOf(
        UpdateMetadataSource(
            id = "ghfast-raw",
            label = "国内实时源（镜像 1）",
            url = "https://ghfast.top/https://raw.githubusercontent.com/$REPOSITORY/main/update.json",
            isHighFreshness = true,
        ),
        UpdateMetadataSource(
            id = "ghproxy-com-raw",
            label = "国内实时源（镜像 2）",
            url = "https://gh-proxy.com/https://raw.githubusercontent.com/$REPOSITORY/main/update.json",
            isHighFreshness = true,
        ),
        UpdateMetadataSource(
            id = "ghproxy-net-raw",
            label = "国内实时源（镜像 3）",
            url = "https://ghproxy.net/https://raw.githubusercontent.com/$REPOSITORY/main/update.json",
            isHighFreshness = true,
        ),
        UpdateMetadataSource(
            id = "jsdelivr-fastly",
            label = "国内加速源（Fastly CDN）",
            url = "https://fastly.jsdelivr.net/gh/$REPOSITORY@main/update.json",
            isHighFreshness = false,
        ),
        UpdateMetadataSource(
            id = "jsdelivr-cf",
            label = "国内加速源（Cloudflare CDN）",
            url = "https://testingcf.jsdelivr.net/gh/$REPOSITORY@main/update.json",
            isHighFreshness = false,
        ),
        UpdateMetadataSource(
            id = "jsdelivr-main",
            label = "国内加速源（jsDelivr）",
            url = "https://cdn.jsdelivr.net/gh/$REPOSITORY@main/update.json",
            isHighFreshness = false,
        ),
        UpdateMetadataSource(
            id = "github-api",
            label = "GitHub 官方",
            url = "https://api.github.com/repos/$REPOSITORY/releases/latest",
            isGitHubApi = true,
            isHighFreshness = true,
        ),
    )

    private const val MAX_MIRRORS = 5
    private val SHA256_PATTERN = Regex("[0-9a-fA-F]{64}")
    private val IPV4_PATTERN = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$""")
    private val ALLOWED_PATH_SEGMENT = Regex("[A-Za-z0-9._-]+")

    /** 非空且恰好 64 位十六进制字符。 */
    fun isValidSha256(value: String?): Boolean {
        val normalized = value?.trim() ?: return false
        return SHA256_PATTERN.matches(normalized)
    }

    /**
     * 校验并规范化镜像前缀。
     *
     * 仅接受纯 HTTPS、公网主机、无凭据 / 查询 / 片段、端口缺省或 443，
     * 且路径为空、"/" 或最多一个安全的路径段；返回值保证以 "/" 结尾。
     */
    fun normalizeMirrorPrefix(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || !trimmed.startsWith("https://")) return null

        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return null
        }

        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        if (uri.rawUserInfo != null) return null
        if (uri.rawQuery != null || uri.rawFragment != null) return null
        if (uri.port != -1 && uri.port != 443) return null

        val host = uri.host ?: return null
        if (isBlockedHost(host)) return null

        val path = uri.path.orEmpty()
        if (path.isNotEmpty() && path != "/") {
            val segments = path.removePrefix("/").removeSuffix("/").split('/')
            if (segments.size != 1) return null
            val segment = segments.single()
            if (!ALLOWED_PATH_SEGMENT.matches(segment)) return null
            if (segment == "." || segment.contains("..")) return null
        }

        return trimmed.trimEnd('/') + "/"
    }

    /**
     * 构建下载线路列表。
     *
     * 未通过 SHA-256 校验时不生成任何公共镜像，只保留 GitHub 直连，
     * 避免用户下载到无法校验的第三方镜像文件。
     */
    fun buildDownloadSources(
        officialApkUrl: String,
        remoteMirrors: List<String>,
        apkSha256: String?,
    ): List<UpdateDownloadSource> {
        if (!UpdateChecker.isAllowedDownloadUrl(officialApkUrl)) return emptyList()

        val sources = mutableListOf<UpdateDownloadSource>()
        if (isValidSha256(apkSha256)) {
            val prefixes = mutableListOf<String>()
            val seen = mutableSetOf<String>()
            for (raw in remoteMirrors + DEFAULT_MIRROR_PREFIXES) {
                val prefix = normalizeMirrorPrefix(raw) ?: continue
                if (seen.add(prefix.lowercase())) {
                    prefixes += prefix
                }
                if (prefixes.size >= MAX_MIRRORS) break
            }
            prefixes.forEachIndexed { index, prefix ->
                sources += UpdateDownloadSource(
                    id = "mirror-$index",
                    label = "国内镜像 ${index + 1}",
                    url = prefix + officialApkUrl,
                    isMirror = true,
                )
            }
        }

        sources += UpdateDownloadSource(
            id = "github-direct",
            label = "GitHub 直连",
            url = officialApkUrl,
            isMirror = false,
        )
        return sources
    }

    private fun isBlockedHost(rawHost: String): Boolean {
        val host = rawHost.trim().trim('[', ']').lowercase().trimEnd('.')
        if (host.isEmpty()) return true
        if (host == "localhost" || host.endsWith(".localhost")) return true
        // 所有 IPv6 字面量一律拒绝，避免 ::1、链路本地地址等绕过公网校验。
        if (rawHost.startsWith("[") || host.contains(':')) return true

        val match = IPV4_PATTERN.matchEntire(host) ?: return false
        val first = match.groupValues[1].toInt()
        val second = match.groupValues[2].toInt()
        return first == 0 ||
            first == 10 ||
            first == 127 ||
            (first == 192 && second == 168) ||
            (first == 172 && second in 16..31) ||
            (first == 169 && second == 254)
    }
}
