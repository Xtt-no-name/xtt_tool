package com.xtt.toolbox.ui.update

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.xtt.toolbox.data.update.ApkInstallResult
import com.xtt.toolbox.data.update.ApkInstaller
import com.xtt.toolbox.data.update.UpdateCheckResult
import com.xtt.toolbox.data.update.UpdateChecker
import com.xtt.toolbox.data.update.UpdateDownloadProgress
import com.xtt.toolbox.data.update.UpdateDownloadResult
import com.xtt.toolbox.data.update.UpdateDownloadSource
import com.xtt.toolbox.data.update.UpdateDownloader
import com.xtt.toolbox.data.update.UpdateInfo
import com.xtt.toolbox.data.update.UpdateMirrorPolicy
import com.xtt.toolbox.ui.components.ModernProgressBar
import com.xtt.toolbox.ui.reading.ExternalLinkLauncher
import com.xtt.toolbox.ui.theme.isModern
import com.xtt.toolbox.ui.theme.xttDesign
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

private sealed interface DownloadUiState {
    data object Idle : DownloadUiState
    data class Downloading(val progress: UpdateDownloadProgress) : DownloadUiState
    data class ReadyToInstall(
        val apkFile: File,
        val sourceLabel: String,
        val permissionRequired: Boolean,
        val installMessage: String?,
    ) : DownloadUiState

    data class Failed(val message: String) : DownloadUiState
}

/** 检查更新弹窗；发现新版本后直接切换为完整的下载与安装界面。 */
@Composable
fun UpdateCheckDialog(
    currentVersion: String,
    currentVersionCode: Int,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit = {},
) {
    val design = MaterialTheme.xttDesign
    var attempt by remember { mutableStateOf(0) }
    var result by remember { mutableStateOf<UpdateCheckResult?>(null) }

    LaunchedEffect(attempt) {
        result = null
        result = withContext(Dispatchers.IO) {
            UpdateChecker.check(currentVersion, currentVersionCode)
        }
    }

    val available = result as? UpdateCheckResult.Available
    if (available != null) {
        UpdateAvailableDialog(
            info = available.info,
            onDismiss = onDismiss,
            onMessage = onMessage,
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(if (design.isModern) 24.dp else 20.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("检查更新") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (val current = result) {
                    null -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("正在通过国内加速源 / GitHub 查询最新稳定版本…")
                        }
                    }

                    is UpdateCheckResult.UpToDate -> {
                        Text("当前已是最新版本")
                        Text("当前版本：${current.currentVersion}")
                        Text("最新稳定版本：${current.latestVersion}")
                        Text(
                            "检查来源：${current.sourceLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    is UpdateCheckResult.Failure -> {
                        Text("检查失败：${current.message}")
                        Text(
                            "请检查网络后重试，或改用浏览器访问 GitHub Release 页面。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    is UpdateCheckResult.Available -> Unit
                }
            }
        },
        confirmButton = {
            if (result is UpdateCheckResult.Failure) {
                Button(onClick = { attempt += 1 }) { Text("重试") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        },
    )
}

/** 新版本下载弹窗：线路选择、应用内校验下载与系统安装器调起。 */
@Composable
fun UpdateAvailableDialog(
    info: UpdateInfo,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val design = MaterialTheme.xttDesign
    val scope = rememberCoroutineScope()
    val canInAppDownload = UpdateMirrorPolicy.isValidSha256(info.apkSha256)
    val sources = remember(info) {
        info.downloadSources.ifEmpty {
            UpdateMirrorPolicy.buildDownloadSources(
                officialApkUrl = info.apkUrl,
                remoteMirrors = emptyList(),
                apkSha256 = info.apkSha256,
            )
        }
    }
    var selectedSourceId by remember(info) { mutableStateOf<String?>(null) }
    var downloadState by remember(info) { mutableStateOf<DownloadUiState>(DownloadUiState.Idle) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }

    val selectedSource = sources.firstOrNull { it.id == selectedSourceId }

    fun installDownloaded(apkFile: File, sourceLabel: String) {
        downloadState = when (val installResult = ApkInstaller.launchInstaller(context, apkFile)) {
            is ApkInstallResult.Launched -> DownloadUiState.ReadyToInstall(
                apkFile = apkFile,
                sourceLabel = sourceLabel,
                permissionRequired = false,
                installMessage = null,
            )

            is ApkInstallResult.PermissionRequired -> DownloadUiState.ReadyToInstall(
                apkFile = apkFile,
                sourceLabel = sourceLabel,
                permissionRequired = true,
                installMessage = null,
            )

            is ApkInstallResult.Failed -> DownloadUiState.ReadyToInstall(
                apkFile = apkFile,
                sourceLabel = sourceLabel,
                permissionRequired = false,
                installMessage = installResult.message,
            )
        }
    }

    fun startDownload(source: UpdateDownloadSource?) {
        downloadJob?.cancel()
        downloadState = DownloadUiState.Downloading(
            UpdateDownloadProgress(
                sourceLabel = source?.label ?: "自动优选",
                downloadedBytes = 0L,
                totalBytes = -1L,
            ),
        )
        downloadJob = scope.launch {
            val runningJob = currentCoroutineContext()[Job]
            try {
                val result = UpdateDownloader.download(
                    context = context,
                    info = info,
                    preferredSource = source,
                    onProgress = { progress ->
                        scope.launch(Dispatchers.Main.immediate) {
                            if (downloadJob === runningJob) {
                                downloadState = DownloadUiState.Downloading(progress)
                            }
                        }
                    },
                )
                when (result) {
                    is UpdateDownloadResult.Success ->
                        installDownloaded(result.apkFile, result.sourceLabel)

                    is UpdateDownloadResult.Failure ->
                        downloadState = DownloadUiState.Failed(result.message)

                    UpdateDownloadResult.Cancelled ->
                        downloadState = DownloadUiState.Idle
                }
            } catch (cancelled: CancellationException) {
                if (downloadJob === runningJob) {
                    downloadState = DownloadUiState.Idle
                }
                throw cancelled
            }
        }
    }

    fun openBrowserDownload() {
        val url = selectedSource?.url ?: info.apkUrl
        if (!ExternalLinkLauncher.open(context, url)) {
            onMessage("无法打开下载链接，请手动访问 GitHub Release 页面")
        }
    }

    DisposableEffect(Unit) {
        onDispose { downloadJob?.cancel() }
    }

    AlertDialog(
        onDismissRequest = {
            if (downloadState !is DownloadUiState.Downloading) {
                onDismiss()
            }
        },
        shape = RoundedCornerShape(if (design.isModern) 24.dp else 20.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("发现新版本 ${info.latestVersion}") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    buildString {
                        append("当前版本：").append(info.currentVersion)
                        append(" → 最新版本：").append(info.latestVersion)
                        info.apkSizeBytes?.takeIf { it > 0L }?.let { size ->
                            append("（").append(formatBytes(size)).append("）")
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "检查来源：${info.sourceLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                info.releaseNotes?.trim()?.take(700)?.takeIf { it.isNotEmpty() }?.let { notes ->
                    Text(notes, style = MaterialTheme.typography.bodySmall)
                }

                if (canInAppDownload && sources.size > 1 &&
                    (downloadState == DownloadUiState.Idle || downloadState is DownloadUiState.Failed)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SourceChip(
                            label = "自动优选",
                            selected = selectedSourceId == null,
                            onClick = { selectedSourceId = null },
                        )
                        sources.forEach { source ->
                            SourceChip(
                                label = source.label,
                                selected = selectedSourceId == source.id,
                                onClick = { selectedSourceId = source.id },
                            )
                        }
                    }
                }

                when (val state = downloadState) {
                    DownloadUiState.Idle -> {
                        if (!canInAppDownload) {
                            Text(
                                "该版本未提供 SHA-256 摘要，为确保安全请使用浏览器前往 GitHub 官方下载",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }

                    is DownloadUiState.Downloading -> {
                        Text("正在通过「${state.progress.sourceLabel}」下载…")
                        val total = state.progress.totalBytes
                        if (total > 0L) {
                            val fraction =
                                (state.progress.downloadedBytes.toDouble() / total).toFloat()
                                    .coerceIn(0f, 1f)
                            ModernProgressBar(progress = fraction, height = 6.dp)
                            val percent = (fraction * 100f).roundToInt().coerceIn(0, 100)
                            Text(
                                "$percent%  ${formatBytes(state.progress.downloadedBytes)} / " +
                                    formatBytes(total),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                "已下载 ${formatBytes(state.progress.downloadedBytes)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    is DownloadUiState.ReadyToInstall -> {
                        if (state.permissionRequired) {
                            Text(
                                "安装包已通过 SHA-256 完整性校验。请先允许本应用「安装未知应用」，" +
                                    "授权后返回点击「继续安装」即可（无需重新下载）。",
                            )
                        } else {
                            Text(
                                "安装包已通过 SHA-256 完整性校验（来源：${state.sourceLabel}），" +
                                    "请在系统安装界面确认更新。",
                            )
                        }
                        state.installMessage?.let { message ->
                            Text(
                                message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }

                    is DownloadUiState.Failed -> {
                        Text(
                            "下载失败：${state.message}",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            "可重试下载，或改用浏览器下载。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Text(
                    "应用内下载会强制校验 SHA-256；最终安装由 Android 系统确认，绝不静默安装。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            val state = downloadState
            when {
                state is DownloadUiState.Downloading -> {
                    Button(
                        onClick = {
                            downloadJob?.cancel()
                            downloadJob = null
                            downloadState = DownloadUiState.Idle
                        },
                    ) { Text("取消下载") }
                }

                state is DownloadUiState.ReadyToInstall && state.permissionRequired -> {
                    Button(
                        onClick = {
                            if (!ApkInstaller.openUnknownAppSourcesSettings(context)) {
                                onMessage("无法打开安装权限设置，请在系统设置中手动授权")
                            }
                        },
                    ) { Text("去开启权限") }
                }

                state is DownloadUiState.ReadyToInstall -> {
                    Button(onClick = { installDownloaded(state.apkFile, state.sourceLabel) }) {
                        Text("重新调起安装")
                    }
                }

                canInAppDownload -> {
                    Button(onClick = { startDownload(selectedSource) }) {
                        Text(if (state is DownloadUiState.Failed) "重试下载" else "立即下载更新")
                    }
                }

                else -> {
                    Button(onClick = { openBrowserDownload() }) { Text("浏览器下载") }
                }
            }
        },
        dismissButton = {
            val state = downloadState
            when {
                state is DownloadUiState.Downloading -> Unit

                state is DownloadUiState.ReadyToInstall && state.permissionRequired -> {
                    Row {
                        TextButton(
                            onClick = { installDownloaded(state.apkFile, state.sourceLabel) },
                        ) { Text("继续安装") }
                        TextButton(onClick = onDismiss) { Text("关闭") }
                    }
                }

                state is DownloadUiState.ReadyToInstall -> {
                    TextButton(onClick = onDismiss) { Text("关闭") }
                }

                canInAppDownload -> {
                    Row {
                        TextButton(onClick = { openBrowserDownload() }) { Text("浏览器下载") }
                        TextButton(onClick = onDismiss) { Text("关闭") }
                    }
                }

                else -> {
                    TextButton(onClick = onDismiss) { Text("关闭") }
                }
            }
        },
    )
}

@Composable
private fun SourceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val background = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val foreground = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        text = label,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        color = foreground,
        style = MaterialTheme.typography.labelMedium,
    )
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val megabytes = bytes / (1024.0 * 1024.0)
    return if (megabytes >= 1.0) {
        String.format(Locale.ROOT, "%.1f MB", megabytes)
    } else {
        String.format(Locale.ROOT, "%d KB", bytes / 1024L)
    }
}
