package com.xtt.toolbox.data.update

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

sealed interface ApkInstallResult {
    data object Launched : ApkInstallResult
    data object PermissionRequired : ApkInstallResult
    data class Failed(val message: String) : ApkInstallResult
}

/**
 * 通过系统安装器安装已校验的 APK。
 *
 * 应用不执行静默安装；首次安装前必须由用户授予“安装未知应用”权限。
 */
object ApkInstaller {
    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

    fun canInstallPackages(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    /** 打开本应用的“安装未知应用”授权页；低版本无需授权直接返回 true。 */
    fun openUnknownAppSourcesSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true

        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        )
        if (context !is Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun launchInstaller(context: Context, apkFile: File): ApkInstallResult {
        if (!apkFile.isFile || apkFile.length() <= 0L) {
            return ApkInstallResult.Failed("安装包文件不存在或已损坏")
        }
        if (!canInstallPackages(context)) {
            return ApkInstallResult.PermissionRequired
        }

        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, APK_MIME_TYPE)
                addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_ACTIVITY_NEW_TASK,
                )
            }
            context.startActivity(intent)
            ApkInstallResult.Launched
        }.getOrElse { error ->
            ApkInstallResult.Failed("无法调起系统安装器：${error.message ?: "未知错误"}")
        }
    }
}
