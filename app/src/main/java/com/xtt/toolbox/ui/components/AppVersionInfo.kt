package com.xtt.toolbox.ui.components

import android.content.Context
import android.os.Build

/** 应用当前已安装版本号的只读快照。 */
data class AppVersionInfo(
    val versionName: String,
    val versionCode: Int,
) {
    companion object {
        fun read(context: Context): AppVersionInfo {
            val info = runCatching {
                context.packageManager.getPackageInfo(context.packageName, 0)
            }.getOrNull()
            val name = info?.versionName ?: "未知"
            val code = info?.let {
                if (Build.VERSION.SDK_INT >= 28) {
                    it.longVersionCode.toInt()
                } else {
                    @Suppress("DEPRECATION")
                    it.versionCode
                }
            } ?: 0
            return AppVersionInfo(versionName = name, versionCode = code)
        }
    }
}
