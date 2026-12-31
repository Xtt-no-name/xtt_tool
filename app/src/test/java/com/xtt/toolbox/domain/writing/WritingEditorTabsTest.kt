package com.xtt.toolbox.domain.writing

import com.xtt.toolbox.data.model.Chapter
import com.xtt.toolbox.data.model.ChapterDetectionSource
import com.xtt.toolbox.data.model.ChapterSection
import org.junit.Assert.assertEquals
import org.junit.Test

class WritingEditorTabsTest {
    @Test
    fun openOrActivateAppendsNewTabAndUpdatesExistingInPlace() {
        val t1 = WritingEditorTab("c1", "作品设定", ChapterSection.RELATED)
        val t2 = WritingEditorTab("c2", "作品大纲", ChapterSection.RELATED)

        var tabs = WritingEditorTabs.openOrActivate(emptyList(), t1)
        tabs = WritingEditorTabs.openOrActivate(tabs, t2)
        assertEquals(listOf("c1", "c2"), tabs.map { it.chapterId })

        val updated = WritingEditorTabs.openOrActivate(
            tabs,
            WritingEditorTab("c1", "作品设定（已改）", ChapterSection.RELATED),
        )
        assertEquals(listOf("c1", "c2"), updated.map { it.chapterId })
        assertEquals("作品设定（已改）", updated[0].title)
    }

    @Test
    fun closeTabActivatesNeighborAndProtectsLastRemainingTab() {
        val tabs = listOf(
            WritingEditorTab("c1", "第一章"),
            WritingEditorTab("c2", "作品大纲", ChapterSection.RELATED),
            WritingEditorTab("c3", "角色设定", ChapterSection.RELATED),
        )

        val (afterCloseInactive, active1) = WritingEditorTabs.closeTab(tabs, "c2", "c3")
        assertEquals(listOf("c1", "c2"), afterCloseInactive.map { it.chapterId })
        assertEquals("c2", active1)

        val (afterCloseActive, active2) = WritingEditorTabs.closeTab(
            afterCloseInactive,
            "c2",
            "c2",
        )
        assertEquals(listOf("c1"), afterCloseActive.map { it.chapterId })
        assertEquals("c1", active2)

        val (afterCloseLast, active3) = WritingEditorTabs.closeTab(afterCloseActive, "c1", "c1")
        assertEquals(listOf("c1"), afterCloseLast.map { it.chapterId })
        assertEquals("c1", active3)
    }

    @Test
    fun closeFirstActiveTabFallsBackToNewFirstTab() {
        val tabs = listOf(
            WritingEditorTab("c1", "第一章"),
            WritingEditorTab("c2", "第二章"),
        )
        val (remaining, nextActive) = WritingEditorTabs.closeTab(tabs, "c1", "c1")
        assertEquals(listOf("c2"), remaining.map { it.chapterId })
        assertEquals("c2", nextActive)
    }

    @Test
    fun moveTabReordersAndIgnoresOutOfRangeIndices() {
        val tabs = listOf(
            WritingEditorTab("c1", "一"),
            WritingEditorTab("c2", "二"),
            WritingEditorTab("c3", "三"),
        )
        val moved = WritingEditorTabs.moveTab(tabs, 2, 0)
        assertEquals(listOf("c3", "c1", "c2"), moved.map { it.chapterId })
        assertEquals(moved, WritingEditorTabs.moveTab(moved, -1, 1))
        assertEquals(moved, WritingEditorTabs.moveTab(moved, 0, 5))
    }

    @Test
    fun syncWithChaptersRemovesDeletedTabsAndRefreshesTitles() {
        val tabs = listOf(
            WritingEditorTab("c1", "旧标题一"),
            WritingEditorTab("c2", "已删除"),
        )
        val chapters = listOf(
            chapter("c1", "新标题一", 0),
            chapter("c3", "作品设定", 1, ChapterSection.RELATED),
        )
        val (synced, active) = WritingEditorTabs.syncWithChapters(tabs, chapters, "c2")
        assertEquals(listOf("c1"), synced.map { it.chapterId })
        assertEquals("新标题一", synced.single().title)
        assertEquals("c1", active)
    }

    private fun chapter(
        id: String,
        title: String,
        order: Int,
        section: ChapterSection = ChapterSection.BODY,
    ): Chapter = Chapter(
        chapterId = id,
        bookId = "book-1",
        title = title,
        order = order,
        startOffset = 0,
        endOffset = 1,
        headingOffset = 0,
        detectionSource = ChapterDetectionSource.MANUAL,
        confidence = 1f,
        level = 1,
        section = section,
    )
}
