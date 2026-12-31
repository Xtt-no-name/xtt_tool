package com.xtt.toolbox.data.update

import android.content.Context

data class ReleaseNotes(
    val versionCode: Int,
    val versionName: String,
    val title: String,
    val items: List<String>,
)

object ReleaseNotesCatalog {
    fun forVersion(versionCode: Int): ReleaseNotes? = when (versionCode) {
        9 -> ReleaseNotes(
            versionCode = 9,
            versionName = "1.0.8",
            title = "本次更新内容",
            items = listOf(
                "全新重设计「极简黑白」界面：采用瑞士刊物风柔和黑白画布、刊头与贴底极细索引栏，阅读与写作书架清爽陈列（经典风格完整保留）。",
                "写作详情页新增「目录 / 相关」分栏与正倒序切换，默认生成作品设定、作品大纲、角色设定与灵感记录 4 个作品相关章节。",
                "写作编辑器新增目录面板与多章节标签栏：可快速切换正文与作品相关章节，支持关闭标签与下拉浮窗拖拽排序。",
                "作品相关章节独立管理，不计入正文章节数、总字数及 TXT/EPUB 导出内容。",
                "优化国内更新检查源：优先高实时性镜像源并增加多源复核，避免旧版 CDN 缓存遮蔽新版本。",
            ),
        )
        8 -> ReleaseNotes(
            versionCode = 8,
            versionName = "1.0.7",
            title = "本次更新内容",
            items = listOf(
                "阅读器新增锁定按钮：锁定后隐藏系统导航栏并阻止误触唤出控制栏，从屏幕侧边内划返回即可退出锁定。",
                "阅读器目录改为严格按章节顺序正序/倒序显示，排序图标与文字状态更直观。",
                "目录中显示总章节数；书签、段评和章评入口默认关闭，可在阅读设置中按需开启。",
                "阅读界面底部进度只显示百分比，移除书架底部说明文字。",
            ),
        )
        7 -> ReleaseNotes(
            versionCode = 7,
            versionName = "1.0.6",
            title = "本次更新内容",
            items = listOf(
                "阅读书架和写作书架支持分组管理，可用组内作品封面组成分组缩略图。",
                "作品和分组支持隐藏；设置中的“显示隐藏内容”可控制书架是否展示。",
                "应用内隐藏手机状态栏，页面可以使用屏幕顶部区域。",
                "修复写作编辑器插入图片后继续输入时光标和页面跳转的问题。",
            ),
        )
        6 -> ReleaseNotes(
            versionCode = 6,
            versionName = "1.0.5",
            title = "本次更新内容",
            items = listOf(
                "阅读器目录占满屏幕高度，打开时自动定位当前章节，并支持正序/倒序切换。",
                "目录顶部的排序和关闭按钮改为简洁图标，排序状态更直观。",
                "应用图标更新为“夜空启智之书”黑白书本与星光图案。",
            ),
        )
        5 -> ReleaseNotes(
            versionCode = 5,
            versionName = "1.0.4",
            title = "本次更新内容",
            items = listOf(
                "写作图片裁剪改为独立的源图裁剪：支持原图、1:1、4:3、3:4、16:9、9:16 和自由比例。",
                "图片裁剪会应用 EXIF 方向，并从源图重新取样；预览缩放不再降低最终裁剪精度。",
                "TXT 章节解析支持正文/书名前缀、无空格标题、目录式重复标题和真实小说分节。",
                "已用三本本地真实小说验证章节恢复和正文边界；真实手机仍建议自行确认排版效果。",
            ),
        )
        4 -> ReleaseNotes(
            versionCode = 4,
            versionName = "1.0.3",
            title = "本次更新内容",
            items = listOf(
                "TXT 章节解析升级：支持更多标题格式、长标题和 999 章目录。",
                "写作编辑器顶部布局调整，减少多余空白。",
                "正文输入时光标自动跟随滚动，持续输入更顺畅。",
                "插入图片默认适配正文宽度，并可复用裁剪界面调整图片。",
            ),
        )
        else -> null
    }
}

/** 公告只记录“已关闭”的目标版本，避免网络失败或页面重组造成重复标记。 */
class ReleaseNoticeStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    val lastShownReleaseNotesVersionCode: Int
        get() = preferences.getInt(KEY_SHOWN_NOTES, 0)

    val lastNotifiedAvailableVersionCode: Int
        get() = preferences.getInt(KEY_NOTIFIED_UPDATE, 0)

    fun markReleaseNotesShown(versionCode: Int) {
        preferences.edit().putInt(KEY_SHOWN_NOTES, versionCode).apply()
    }

    fun markAvailableVersionNotified(versionCode: Int) {
        preferences.edit().putInt(KEY_NOTIFIED_UPDATE, versionCode).apply()
    }

    private companion object {
        const val PREFERENCES = "release_notices"
        const val KEY_SHOWN_NOTES = "lastShownReleaseNotesVersionCode"
        const val KEY_NOTIFIED_UPDATE = "lastNotifiedAvailableVersionCode"
    }
}

object ReleaseNoticePolicy {
    fun shouldShowLocal(
        currentVersionCode: Int,
        lastShownVersionCode: Int,
        notes: ReleaseNotes?,
    ): Boolean = notes != null && currentVersionCode > lastShownVersionCode

    fun shouldShowRemote(
        currentVersionCode: Int,
        latestVersionCode: Int,
        lastNotifiedVersionCode: Int,
    ): Boolean = latestVersionCode > currentVersionCode &&
        latestVersionCode > lastNotifiedVersionCode
}
