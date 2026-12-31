package com.xtt.toolbox.ui

import androidx.annotation.StringRes
import com.xtt.toolbox.R

/**
 * 顶层四个可左右滑动切换的主界面：我的、阅读书架（默认首页）、写作书架、工具箱。
 * 普通模式下底部导航栏仅展示 [BOTTOM_BAR_TABS] 三项，滑到「我的」时平滑隐藏底栏。
 */
enum class MainTab(
    @param:StringRes val labelRes: Int,
    @param:StringRes val subtitleRes: Int,
    val editorialCode: String,
    val editorialTag: String,
    val shortLabel: String,
) {
    PROFILE(
        labelRes = R.string.profile_title,
        subtitleRes = R.string.profile_subtitle,
        editorialCode = "00",
        editorialTag = "PROFILE",
        shortLabel = "我的",
    ),
    READING(
        labelRes = R.string.nav_reading,
        subtitleRes = R.string.reading_subtitle,
        editorialCode = "01",
        editorialTag = "READING",
        shortLabel = "阅读",
    ),
    WRITING(
        labelRes = R.string.nav_writing,
        subtitleRes = R.string.writing_subtitle,
        editorialCode = "02",
        editorialTag = "WRITING",
        shortLabel = "写作",
    ),
    TOOLBOX(
        labelRes = R.string.nav_toolbox,
        subtitleRes = R.string.toolbox_subtitle,
        editorialCode = "03",
        editorialTag = "TOOLBOX",
        shortLabel = "工具",
    ),
    ;

    companion object {
        val BOTTOM_BAR_TABS: List<MainTab> = listOf(READING, WRITING, TOOLBOX)
    }
}
