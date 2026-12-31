package com.xtt.toolbox.domain.writing

import com.xtt.toolbox.data.content.FileBookContentStore
import com.xtt.toolbox.data.model.ChapterSection
import com.xtt.toolbox.data.repository.InMemoryBookRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipInputStream

class WritingRelatedSectionTest {
    private lateinit var root: File
    private lateinit var store: FileBookContentStore
    private lateinit var repository: InMemoryBookRepository
    private lateinit var catalog: WritingCatalogService

    @Before
    fun setUp() {
        root = Files.createTempDirectory("xtt-writing-related").toFile()
        store = FileBookContentStore(root)
        repository = InMemoryBookRepository()
        catalog = WritingCatalogService(
            repository = repository,
            documentService = WritingDocumentService(repository, store),
        )
    }

    @After
    fun tearDown() {
        root.deleteRecursively()
    }

    @Test
    fun ensureDefaultRelatedChaptersCreatesFourExpectedItemsOnce() = runBlocking {
        val created = catalog.createBlank("测试小说").getOrThrow()
        val bookId = created.book.bookId

        val initialized = catalog.ensureDefaultRelatedChapters(bookId).getOrThrow()
        assertEquals(1, initialized.bodyChapters.size)
        assertEquals(
            listOf("作品设定", "作品大纲", "角色设定", "灵感记录"),
            initialized.relatedChapters.map { it.title },
        )
        assertTrue(initialized.relatedChapters.all { it.volumeId == null })

        // 再次调用不会重复追加。
        val again = catalog.ensureDefaultRelatedChapters(bookId).getOrThrow()
        assertEquals(4, again.relatedChapters.size)
    }

    @Test
    fun relatedChaptersAreExcludedFromTotalWordCountAndExports() = runBlocking {
        val created = catalog.createBlank("导出过滤").getOrThrow()
        val bookId = created.book.bookId
        val withRelated = catalog.ensureDefaultRelatedChapters(bookId).getOrThrow()

        val bodyChapter = withRelated.bodyChapters.single()
        val bodyDraft = WritingChapterEditor.updateText(
            WritingChapterEditor.load(withRelated.document, bodyChapter.chapterId)!!,
            "第一章\n正文内容五字",
        )
        val afterBody = catalog.saveEditedChapter(bookId, bodyDraft).getOrThrow()

        val relatedChapter = afterBody.relatedChapters.first { it.title == "作品大纲" }
        val relatedDraft = WritingChapterEditor.updateText(
            WritingChapterEditor.load(afterBody.document, relatedChapter.chapterId)!!,
            "作品大纲\n这里是不会导出的设定大纲",
        )
        val saved = catalog.saveEditedChapter(bookId, relatedDraft).getOrThrow()

        assertEquals(6, WritingTextStats.chapterCount(saved.document, bodyChapter.chapterId))
        assertEquals(12, WritingTextStats.chapterCount(saved.document, relatedChapter.chapterId))
        assertEquals(6, WritingTextStats.totalCount(saved.document))

        val txt = WritingTxtExport.build(saved.document)
        assertTrue(txt.contains("正文内容五字"))
        assertFalse(txt.contains("作品大纲"))
        assertFalse(txt.contains("这里是不会导出的设定大纲"))

        val epubBytes = WritingEpubExport.build(saved.document, emptyMap())
        val epubText = extractAllTextFromZip(epubBytes)
        assertTrue(epubText.contains("正文内容五字"))
        assertFalse(epubText.contains("作品大纲"))
        assertFalse(epubText.contains("这里是不会导出的设定大纲"))
    }

    @Test
    fun relatedChaptersCanAllBeDeletedWhileLastBodyChapterIsProtected() = runBlocking {
        val created = catalog.createBlank("删除保护").getOrThrow()
        val bookId = created.book.bookId
        var detail = catalog.ensureDefaultRelatedChapters(bookId).getOrThrow()
        val bodyId = detail.bodyChapters.single().chapterId

        // 即使存在相关章节，唯一正文章节也不允许删除。
        assertTrue(catalog.deleteChapter(bookId, bodyId).isFailure)

        // 所有相关章节均可删除。
        for (related in detail.relatedChapters) {
            detail = catalog.deleteChapter(bookId, related.chapterId).getOrThrow()
        }
        assertTrue(detail.relatedChapters.isEmpty())
        assertEquals(1, detail.bodyChapters.size)
    }

    @Test
    fun addMoveAndReorderRespectSectionBoundaries() = runBlocking {
        val created = catalog.createBlank("分区边界").getOrThrow()
        val bookId = created.book.bookId
        val volume = catalog.createVolume(bookId, "第一卷").getOrThrow().volumes.single()
        var detail = catalog.ensureDefaultRelatedChapters(bookId).getOrThrow()

        // 新建正文章节插在正文区末尾，不会排到相关区后面。
        detail = catalog.addChapter(bookId, "第二章", volume.volumeId, ChapterSection.BODY).getOrThrow()
        assertEquals(listOf("第一章", "第二章"), detail.bodyChapters.map { it.title })
        assertEquals(0, detail.bodyChapters[0].order)
        assertEquals(1, detail.bodyChapters[1].order)

        // 相关章节不能移入分卷。
        val relatedFirst = detail.relatedChapters.first()
        assertTrue(catalog.moveChapter(bookId, relatedFirst.chapterId, volume.volumeId).isFailure)

        // 相关章节上移不会越过边界进入正文区。
        val unchanged = catalog.moveChapterUp(bookId, relatedFirst.chapterId).getOrThrow()
        assertEquals(
            listOf("作品设定", "作品大纲", "角色设定", "灵感记录"),
            unchanged.relatedChapters.map { it.title },
        )

        // 相关区内上移仅交换相邻相关章节。
        val secondRelated = unchanged.relatedChapters[1]
        val swapped = catalog.moveChapterUp(bookId, secondRelated.chapterId).getOrThrow()
        assertEquals(
            listOf("作品大纲", "作品设定", "角色设定", "灵感记录"),
            swapped.relatedChapters.map { it.title },
        )
        assertEquals(listOf("第一章", "第二章"), swapped.bodyChapters.map { it.title })
    }

    private fun extractAllTextFromZip(bytes: ByteArray): String {
        val builder = StringBuilder()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name.endsWith(".xhtml") || entry.name.endsWith(".opf")) {
                    builder.append(zip.readBytes().toString(Charsets.UTF_8))
                }
                zip.closeEntry()
            }
        }
        return builder.toString()
    }
}
