package com.xtt.toolbox.data.repository

import com.xtt.toolbox.data.model.Book
import com.xtt.toolbox.data.model.BookFormat
import com.xtt.toolbox.data.model.BookVolume
import com.xtt.toolbox.data.model.Chapter
import com.xtt.toolbox.data.model.ChapterDetectionSource
import com.xtt.toolbox.data.model.ReadingPosition
import com.xtt.toolbox.data.model.ShelfType
import com.xtt.toolbox.data.model.SourceType
import com.xtt.toolbox.domain.content.BookDocument
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelfGroupRepositoryTest {
    @Test
    fun groupsAreSeparatedByShelfAndNamesCanRepeatAcrossShelves() = runBlocking {
        val repository = InMemoryShelfGroupRepository()
        val reading = repository.create(ShelfType.READING, "最近阅读").getOrThrow()
        val writing = repository.create(ShelfType.WRITING, "最近阅读").getOrThrow()

        assertEquals(ShelfType.READING, reading.shelfType)
        assertEquals(ShelfType.WRITING, writing.shelfType)
        assertEquals(2, repository.groups.value.size)
        assertTrue(repository.create(ShelfType.READING, " 最近阅读 ").isFailure)
    }

    @Test
    fun renameAndHiddenAreIndependentOfOtherGroups() = runBlocking {
        val repository = InMemoryShelfGroupRepository()
        val first = repository.create(ShelfType.READING, "甲组").getOrThrow()
        val second = repository.create(ShelfType.READING, "乙组").getOrThrow()

        repository.rename(first.groupId, "新甲组").getOrThrow()
        repository.setHidden(first.groupId, true).getOrThrow()

        val groups = repository.groups.value.associateBy { it.groupId }
        assertEquals("新甲组", groups.getValue(first.groupId).name)
        assertTrue(groups.getValue(first.groupId).isHidden)
        assertEquals("乙组", groups.getValue(second.groupId).name)
        assertFalse(groups.getValue(second.groupId).isHidden)
    }

    @Test
    fun bookOrganizationUpdatePreservesContentAndWorksIndependently() = runBlocking {
        val book = Book.create(
            title = "一本书",
            shelfType = ShelfType.READING,
            sourceType = SourceType.CREATED,
            format = BookFormat.TXT,
            now = 10,
        )
        val books = InMemoryBookRepository(listOf(book))
        val group = InMemoryShelfGroupRepository()
            .create(ShelfType.READING, "分组").getOrThrow()

        books.updateBookOrganization(book.bookId, group.groupId, true).getOrThrow()
        val updated = books.getBook(book.bookId)!!
        assertEquals(group.groupId, updated.groupId)
        assertTrue(updated.isHidden)
        assertEquals(book.title, updated.title)
        assertEquals(book.contentLocation, updated.contentLocation)

        books.updateBookOrganization(book.bookId, null, false).getOrThrow()
        val restored = books.getBook(book.bookId)!!
        assertNull(restored.groupId)
        assertFalse(restored.isHidden)
    }

    @Test
    fun touchLastOpenedUpdatesOnlyActivity() = runBlocking {
        val book = Book.create(
            title = "一本书",
            shelfType = ShelfType.WRITING,
            sourceType = SourceType.CREATED,
            format = BookFormat.DRAFT,
            now = 10,
        )
        val books = InMemoryBookRepository(listOf(book))
        books.touchLastOpenedAt(book.bookId, 99).getOrThrow()
        val updated = books.getBook(book.bookId)!!
        assertEquals(99L, updated.lastOpenedAt)
        assertEquals(book.updatedAt, updated.updatedAt)
        assertEquals(book.readingPosition, updated.readingPosition)
        assertEquals(book.groupId, updated.groupId)
        assertEquals(book.isHidden, updated.isHidden)
    }

    @Test
    fun commitDocumentIfUnchangedPreservesConcurrentOrganizationAndReadingMetadata() = runBlocking {
        val original = Book.create(
            title = "初稿",
            shelfType = ShelfType.WRITING,
            sourceType = SourceType.CREATED,
            format = BookFormat.DRAFT,
            now = 10,
        ).copy(contentHash = "hash-1")
        val books = InMemoryBookRepository(listOf(original))
        books.updateBookOrganization(original.bookId, "group-a", true).getOrThrow()
        books.updateReadingPosition(
            original.bookId,
            ReadingPosition(chapterId = "ch-1", offset = 128, percent = 0.5f),
            lastOpenedAt = 500L,
        ).getOrThrow()

        // 用并发修改前的旧快照提交新正文哈希，不应回退分组、隐藏状态、阅读位置与最近打开时间。
        val staleSnapshot = original.copy(
            title = "修改后标题",
            contentHash = "hash-2",
            updatedAt = 900L,
        )
        val committed = books.commitDocumentIfUnchanged(
            book = staleSnapshot,
            document = BookDocument(emptyList(), emptyList(), emptyList()),
            expectedContentHash = "hash-1",
        ).getOrThrow()

        assertTrue(committed)
        val merged = books.getBook(original.bookId)!!
        assertEquals("修改后标题", merged.title)
        assertEquals("hash-2", merged.contentHash)
        assertEquals("group-a", merged.groupId)
        assertTrue(merged.isHidden)
        assertEquals(128, merged.readingPosition?.offset)
        assertEquals(500L, merged.lastOpenedAt)
    }

    @Test
    fun deleteVolumeClearsChapterVolumeReferences() = runBlocking {
        val book = Book.create(
            title = "分卷作品",
            shelfType = ShelfType.WRITING,
            sourceType = SourceType.CREATED,
            format = BookFormat.DRAFT,
            now = 10,
        )
        val volA = BookVolume("vol-a", book.bookId, "第一卷", 0, 10)
        val volB = BookVolume("vol-b", book.bookId, "第二卷", 1, 10)
        val ch1 = Chapter(
            chapterId = "ch-1",
            bookId = book.bookId,
            title = "第一章",
            order = 0,
            startOffset = 0,
            endOffset = 5,
            headingOffset = 0,
            detectionSource = ChapterDetectionSource.MANUAL,
            confidence = 1f,
            volumeId = volA.volumeId,
        )
        val ch2 = Chapter(
            chapterId = "ch-2",
            bookId = book.bookId,
            title = "第二章",
            order = 1,
            startOffset = 5,
            endOffset = 10,
            headingOffset = 5,
            detectionSource = ChapterDetectionSource.MANUAL,
            confidence = 1f,
            volumeId = volB.volumeId,
        )
        val books = InMemoryBookRepository()
        books.insertDocument(book, BookDocument(listOf(ch1, ch2), emptyList(), emptyList())).getOrThrow()
        books.insertVolume(volA).getOrThrow()
        books.insertVolume(volB).getOrThrow()

        books.deleteVolume(volA.volumeId).getOrThrow()

        val chapters = books.loadDocument(book.bookId)!!.chapters.associateBy { it.chapterId }
        assertNull(chapters.getValue("ch-1").volumeId)
        assertEquals(volB.volumeId, chapters.getValue("ch-2").volumeId)
    }
}
