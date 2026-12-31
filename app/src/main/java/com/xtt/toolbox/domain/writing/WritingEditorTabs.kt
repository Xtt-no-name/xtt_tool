package com.xtt.toolbox.domain.writing

import com.xtt.toolbox.data.model.Chapter
import com.xtt.toolbox.data.model.ChapterSection

/** 写作编辑器顶部多章节标签页条目。 */
data class WritingEditorTab(
    val chapterId: String,
    val title: String,
    val section: ChapterSection = ChapterSection.BODY,
)

/**
 * 编辑器多章节标签栏纯逻辑：支持打开/去重激活、关闭并切回相邻标签、拖拽重排及与目录同步。
 */
object WritingEditorTabs {
    fun fromChapter(chapter: Chapter): WritingEditorTab = WritingEditorTab(
        chapterId = chapter.chapterId,
        title = chapter.title,
        section = chapter.section,
    )

    /** 若章节已打开则仅刷新标题与分区并保留原位置；否则追加到末尾。 */
    fun openOrActivate(
        tabs: List<WritingEditorTab>,
        tab: WritingEditorTab,
    ): List<WritingEditorTab> {
        val index = tabs.indexOfFirst { it.chapterId == tab.chapterId }
        if (index >= 0) {
            return tabs.toMutableList().apply { this[index] = tab }
        }
        return tabs + tab
    }

    /** 更新已打开标签的标题（如编辑首行标题或目录重命名后同步）。 */
    fun updateTitle(
        tabs: List<WritingEditorTab>,
        chapterId: String,
        title: String,
    ): List<WritingEditorTab> = tabs.map { tab ->
        if (tab.chapterId == chapterId) tab.copy(title = title) else tab
    }

    /**
     * 关闭指定标签并返回更新后的标签列表及新的激活章节 ID。
     * 仅剩最后一个标签时不关闭，防止编辑界面进入无章节空白态。
     */
    fun closeTab(
        tabs: List<WritingEditorTab>,
        activeChapterId: String?,
        closingChapterId: String,
    ): Pair<List<WritingEditorTab>, String?> {
        if (tabs.size <= 1) return tabs to activeChapterId
        val closingIndex = tabs.indexOfFirst { it.chapterId == closingChapterId }
        if (closingIndex < 0) return tabs to activeChapterId
        val remaining = tabs.toMutableList().apply { removeAt(closingIndex) }
        val nextActive = if (activeChapterId == closingChapterId) {
            val targetIndex = (closingIndex - 1).coerceAtLeast(0).coerceAtMost(remaining.lastIndex)
            remaining[targetIndex].chapterId
        } else {
            activeChapterId
        }
        return remaining to nextActive
    }

    /** 拖拽或手动调整已打开标签顺序。 */
    fun moveTab(
        tabs: List<WritingEditorTab>,
        fromIndex: Int,
        toIndex: Int,
    ): List<WritingEditorTab> {
        if (fromIndex !in tabs.indices || toIndex !in tabs.indices || fromIndex == toIndex) {
            return tabs
        }
        val mutable = tabs.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        return mutable
    }

    /**
     * 目录章节发生变化（重命名、删除）后同步标签栏：
     * 剔除已删除章节并刷新剩余标签标题；若当前激活章已删除则回退到剩余首个标签或文档首章。
     */
    fun syncWithChapters(
        tabs: List<WritingEditorTab>,
        chapters: List<Chapter>,
        activeChapterId: String?,
    ): Pair<List<WritingEditorTab>, String?> {
        val byId = chapters.associateBy { it.chapterId }
        val synced = tabs.mapNotNull { tab ->
            byId[tab.chapterId]?.let(::fromChapter)
        }.toMutableList()
        val resolvedActive = when {
            activeChapterId != null && activeChapterId in byId -> {
                if (synced.none { it.chapterId == activeChapterId }) {
                    synced += fromChapter(byId.getValue(activeChapterId))
                }
                activeChapterId
            }

            synced.isNotEmpty() -> synced.first().chapterId
            chapters.isNotEmpty() -> {
                val fallback = chapters.first()
                synced += fromChapter(fallback)
                fallback.chapterId
            }

            else -> null
        }
        return synced to resolvedActive
    }
}
