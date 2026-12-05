package com.xtt.toolbox

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.xtt.toolbox.data.backup.BackupService
import com.xtt.toolbox.data.local.BookDatabaseHelper
import com.xtt.toolbox.data.model.Book
import com.xtt.toolbox.data.model.BookFormat
import com.xtt.toolbox.data.model.BookVolume
import com.xtt.toolbox.data.model.Chapter
import com.xtt.toolbox.data.model.ChapterDetectionSource
import com.xtt.toolbox.data.model.ReadingPosition
import com.xtt.toolbox.data.model.ShelfGroup
import com.xtt.toolbox.data.model.ShelfType
import com.xtt.toolbox.data.model.SourceType
import com.xtt.toolbox.data.profile.LocalProfileStore
import com.xtt.toolbox.data.repository.SqliteBookRepository
import com.xtt.toolbox.domain.content.BookBlock
import com.xtt.toolbox.domain.content.BookBlockType
import com.xtt.toolbox.domain.content.BookDocument
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * 针对备份禁用、SQLite 部分更新、分卷删除与备份恢复隔离性的仪器测试。
 *
 * 所有测试使用独立数据库名；备份/恢复测试还会把 filesDir、cacheDir 与
 * SharedPreferences 重定向到测试专属位置，避免影响应用真实数据。
 */
@RunWith(AndroidJUnit4::class)
class OptimizationVerificationInstrumentedTest {

    private lateinit var appContext: Context
    private lateinit var databaseName: String
    private val openHelpers = mutableListOf<BookDatabaseHelper>()
    private val temporaryDirectories = mutableListOf<File>()
    private var isolatedPreferencesName: String? = null

    @Before
    fun setUp() {
        appContext = InstrumentationRegistry.getInstrumentation().targetContext
        databaseName = "xtt-optimization-${UUID.randomUUID()}.db"
        appContext.deleteDatabase(databaseName)
    }

    @After
    fun tearDown() {
        openHelpers.asReversed().forEach { helper -> runCatching { helper.close() } }
        openHelpers.clear()
        appContext.deleteDatabase(databaseName)
        isolatedPreferencesName?.let { name ->
            runCatching {
                appContext.getSharedPreferences(name, Context.MODE_PRIVATE)
                    .edit()
                    .clear()
                    .commit()
            }
            val sharedPrefsDir = File(appContext.dataDir, "shared_prefs")
            File(sharedPrefsDir, "$name.xml").delete()
            File(sharedPrefsDir, "$name.xml.bak").delete()
        }
        isolatedPreferencesName = null
        temporaryDirectories.forEach { directory ->
            runCatching { directory.deleteRecursively() }
        }
        temporaryDirectories.clear()
    }

    @Test
    fun applicationDisablesSystemAutoBackup() {
        val flags = appContext.applicationInfo.flags
        assertEquals(0, flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    @Test
    fun commitDocumentIfUnchangedPreservesConcurrentSqliteMetadata() = runBlocking {
        val bookId = "book-concurrent"
        val repository = SqliteBookRepository(openHelper(appContext))
        repository.reload()

        val original = sampleBook(
            bookId = bookId,
            title = "旧标题",
            contentHash = "hash-1",
        )
        val document = sampleDocument(bookId)
        repository.insertDocument(original, document).getOrThrow()

        repository.updateBookOrganization(bookId, "group-keep", true).getOrThrow()
        repository.updateReadingPosition(
            bookId = bookId,
            position = ReadingPosition("ch-1", 42, 0.4f),
            lastOpenedAt = 123456L,
        ).getOrThrow()

        val snapshot = original.copy(
            title = "新标题",
            contentHash = "hash-2",
            updatedAt = 999999L,
        )
        assertTrue(
            repository.commitDocumentIfUnchanged(
                book = snapshot,
                document = document,
                expectedContentHash = "hash-1",
            ).getOrThrow(),
        )

        val verification = SqliteBookRepository(openHelper(appContext))
        verification.reload()
        val loaded = requireNotNull(verification.getBook(bookId))
        assertEquals("新标题", loaded.title)
        assertEquals("hash-2", loaded.contentHash)
        assertEquals("group-keep", loaded.groupId)
        assertTrue(loaded.isHidden)
        assertEquals(42, loaded.readingPosition?.offset ?: -1)
        assertEquals(123456L, loaded.lastOpenedAt ?: -1L)
    }

    @Test
    fun deleteVolumeClearsChapterVolumeIdInSqliteTransaction() = runBlocking {
        val bookId = "book-volume"
        val repository = SqliteBookRepository(openHelper(appContext))
        repository.reload()

        val book = sampleBook(
            bookId = bookId,
            title = "分卷书籍",
            contentHash = "volume-hash",
        )
        repository.insertDocument(book, sampleVolumeDocument(bookId)).getOrThrow()
        repository.insertVolume(sampleVolume("vol-a", bookId, order = 0)).getOrThrow()
        repository.insertVolume(sampleVolume("vol-b", bookId, order = 1)).getOrThrow()

        repository.deleteVolume("vol-a").getOrThrow()

        val verification = SqliteBookRepository(openHelper(appContext))
        val reloaded = requireNotNull(verification.loadDocument(bookId))
        val chapters = reloaded.chapters.associateBy { it.chapterId }
        assertNull(chapters.getValue("ch-1").volumeId)
        assertEquals("vol-b", chapters.getValue("ch-2").volumeId)
        assertEquals(listOf("vol-b"), verification.loadVolumes(bookId).map { it.volumeId })
    }

    @Test
    fun backupAndRestoreRoundTripRecoversBooksAndLibraryFiles() = runBlocking {
        val isolatedContext = createIsolatedContext()
        val helper = openHelper(isolatedContext)
        val repository = SqliteBookRepository(helper)
        val profileStore = LocalProfileStore(isolatedContext)
        val backupService = BackupService(isolatedContext, helper, repository, profileStore)
        repository.reload()

        val book = sampleBook(
            bookId = "book-backup",
            title = "备份书籍",
            contentHash = "backup-hash",
            contentLocation = "library/books/book-1/content.txt",
        )
        repository.insertDocument(book, sampleDocument(book.bookId)).getOrThrow()
        helper.insertShelfGroup(
            ShelfGroup(
                groupId = "group-backup",
                shelfType = ShelfType.READING,
                name = "备份分组",
                isHidden = false,
                createdAt = 1000L,
                updatedAt = 1000L,
            ),
        )

        val contentText = "备份正文内容"
        val contentFile = File(isolatedContext.filesDir, "library/books/book-1/content.txt")
        contentFile.parentFile?.mkdirs()
        contentFile.writeText(contentText, Charsets.UTF_8)

        val backupZip = File(isolatedContext.cacheDir, "backup-${UUID.randomUUID()}.zip")
        backupService.createBackup(Uri.fromFile(backupZip)).getOrThrow()
        assertTrue(backupZip.isFile)

        repository.removeFromShelf(book.bookId)
        assertTrue(contentFile.delete())

        backupService.restore(Uri.fromFile(backupZip)).getOrThrow()

        val restored = requireNotNull(repository.getBook(book.bookId))
        assertEquals("备份书籍", restored.title)
        assertEquals(contentText, contentFile.readText(Charsets.UTF_8))
        assertTrue(helper.readShelfGroups().any { it.groupId == "group-backup" })
    }

    @Test
    fun restoreRejectsForgedSchemaVersionWithoutDamagingLiveDatabase() = runBlocking {
        val isolatedContext = createIsolatedContext()
        val helper = openHelper(isolatedContext)
        val repository = SqliteBookRepository(helper)
        val profileStore = LocalProfileStore(isolatedContext)
        val backupService = BackupService(isolatedContext, helper, repository, profileStore)
        repository.reload()

        val liveBook = sampleBook(
            bookId = "book-live",
            title = "保留现库书",
            contentHash = "live-hash",
        )
        repository.insertDocument(liveBook, sampleDocument(liveBook.bookId)).getOrThrow()

        val forgedDb = File(isolatedContext.cacheDir, "forged-${UUID.randomUUID()}.db")
        writeSqliteWithUserVersion(forgedDb, userVersion = 99)

        val manifest = JSONObject()
            .put("version", BackupService.BACKUP_VERSION)
            .put("schemaVersion", helper.schemaVersion())
            .put("createdAt", System.currentTimeMillis())
            .put("bookCount", 1)
        val forgedZip = File(isolatedContext.cacheDir, "forged-${UUID.randomUUID()}.zip")
        ZipOutputStream(forgedZip.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write(manifest.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("database.db"))
            forgedDb.inputStream().use { input -> input.copyTo(zip) }
            zip.closeEntry()
        }

        val result = backupService.restore(Uri.fromFile(forgedZip))
        assertTrue(result.isFailure)

        val verification = SqliteBookRepository(openHelper(isolatedContext))
        verification.reload()
        val preserved = requireNotNull(verification.getBook(liveBook.bookId))
        assertEquals("保留现库书", preserved.title)
    }

    /**
     * 创建隔离上下文：正文目录、缓存目录和偏好文件均指向本次测试专属位置。
     */
    private fun createIsolatedContext(): Context {
        val isolatedFilesDir = File(
            appContext.cacheDir,
            "optimization-files-${UUID.randomUUID()}",
        ).apply { mkdirs() }
        val isolatedCacheDir = File(
            appContext.cacheDir,
            "optimization-cache-${UUID.randomUUID()}",
        ).apply { mkdirs() }
        val preferencesName = "optimization-prefs-${UUID.randomUUID()}"
        temporaryDirectories += isolatedFilesDir
        temporaryDirectories += isolatedCacheDir
        isolatedPreferencesName = preferencesName
        return IsolatedContext(appContext, isolatedFilesDir, isolatedCacheDir, preferencesName)
    }

    private fun openHelper(context: Context): BookDatabaseHelper =
        BookDatabaseHelper(context, databaseName).also { helper -> openHelpers += helper }

    private fun sampleBook(
        bookId: String,
        title: String,
        contentHash: String,
        contentLocation: String = "books/$bookId/content.txt",
    ): Book = Book(
        bookId = bookId,
        title = title,
        shelfType = ShelfType.READING,
        sourceType = SourceType.IMPORTED,
        contentLocation = contentLocation,
        contentHash = contentHash,
        contentSize = 0L,
        format = BookFormat.TXT,
        readingPosition = ReadingPosition(),
        createdAt = 1000L,
        updatedAt = 1000L,
    )

    private fun sampleDocument(bookId: String): BookDocument = BookDocument(
        chapters = listOf(
            Chapter(
                chapterId = "ch-1",
                bookId = bookId,
                title = "第一章",
                order = 0,
                startOffset = 0,
                endOffset = 20,
                headingOffset = 0,
                detectionSource = ChapterDetectionSource.FALLBACK,
                confidence = 1f,
                level = 0,
            ),
        ),
        blocks = listOf(
            BookBlock(
                blockId = "block-1",
                order = 0,
                type = BookBlockType.PARAGRAPH,
                startOffset = 0,
                endOffset = 20,
            ),
        ),
        resources = emptyList(),
    )

    private fun sampleVolumeDocument(bookId: String): BookDocument = BookDocument(
        chapters = listOf(
            Chapter(
                chapterId = "ch-1",
                bookId = bookId,
                title = "第一卷章节",
                order = 0,
                startOffset = 0,
                endOffset = 10,
                headingOffset = 0,
                detectionSource = ChapterDetectionSource.MANUAL,
                confidence = 1f,
                level = 0,
                volumeId = "vol-a",
            ),
            Chapter(
                chapterId = "ch-2",
                bookId = bookId,
                title = "第二卷章节",
                order = 1,
                startOffset = 10,
                endOffset = 20,
                headingOffset = 10,
                detectionSource = ChapterDetectionSource.MANUAL,
                confidence = 1f,
                level = 0,
                volumeId = "vol-b",
            ),
        ),
        blocks = listOf(
            BookBlock(
                blockId = "block-all",
                order = 0,
                type = BookBlockType.PARAGRAPH,
                startOffset = 0,
                endOffset = 20,
            ),
        ),
        resources = emptyList(),
    )

    private fun sampleVolume(volumeId: String, bookId: String, order: Int): BookVolume =
        BookVolume(
            volumeId = volumeId,
            bookId = bookId,
            title = "分卷 $volumeId",
            order = order,
            createdAt = 1000L,
        )

    /**
     * 写入一个真实的 SQLite 文件并设置指定的 user_version。
     */
    private fun writeSqliteWithUserVersion(file: File, userVersion: Int) {
        val database = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            database.execSQL("CREATE TABLE IF NOT EXISTS forged_marker (id INTEGER PRIMARY KEY)")
            database.execSQL("PRAGMA user_version = $userVersion")
            database.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { cursor ->
                cursor.moveToFirst()
            }
        } finally {
            database.close()
        }
        File("${file.absolutePath}-wal").delete()
        File("${file.absolutePath}-shm").delete()
    }

    /**
     * 仅重定向目录与偏好文件；数据库仍使用独立文件名并在测试后删除。
     */
    private class IsolatedContext(
        base: Context,
        private val filesDirectory: File,
        private val cacheDirectory: File,
        private val preferencesName: String,
    ) : ContextWrapper(base) {

        override fun getFilesDir(): File = filesDirectory

        override fun getCacheDir(): File = cacheDirectory

        override fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
            baseContext.getSharedPreferences(preferencesName, mode)
    }
}
