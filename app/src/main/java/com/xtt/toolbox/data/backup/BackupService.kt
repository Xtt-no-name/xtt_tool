package com.xtt.toolbox.data.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.xtt.toolbox.data.local.BookDatabaseHelper
import com.xtt.toolbox.data.profile.LocalProfileStore
import com.xtt.toolbox.data.repository.BookRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupInfo(
    val createdAt: Long,
    val schemaVersion: Int,
    val bookCount: Int,
)

data class BackupResult(
    val bookCount: Int,
)

/**
 * 全量本地备份：数据库快照 + 内部正文/图片库 + 头像/昵称。
 * 恢复采用“先在临时目录校验完整性与真实 schema 版本 -> 同目录安全替换 -> 失败完整回滚”，
 * 不会在未校验或复制失败时破坏现有数据。
 */
class BackupService(
    private val context: Context,
    private val helper: BookDatabaseHelper,
    private val repository: BookRepository,
    private val profileStore: LocalProfileStore,
) {
    private val libraryDir = File(context.filesDir, "library")
    private val profileDir = File(context.filesDir, "profile")
    private val databaseFile = helper.databaseFile()

    suspend fun createBackup(uri: Uri): Result<BackupInfo> = withContext(Dispatchers.IO) {
        runCatchingNonCancellable {
            checkpointDatabase(requireIdle = true)
            helper.closeForSnapshot()
            val staging = createStaging()
            try {
                if (!databaseFile.isFile) error("数据库文件不存在")
                BackupFileOps.copyDatabaseWithSidecars(databaseFile, staging)
                copyDirectory(libraryDir, File(staging, "library"))
                copyDirectory(profileDir, File(staging, "profile"))
                val profile = profileStore.load()
                val manifest = JSONObject()
                    .put("version", BACKUP_VERSION)
                    .put("schemaVersion", helper.schemaVersion())
                    .put("createdAt", System.currentTimeMillis())
                    .put("bookCount", repository.books.value.size)
                    .put("nickname", profile.nickname)
                File(staging, "manifest.json").writeText(manifest.toString(), Charsets.UTF_8)
                writeZip(uri, staging)
                BackupInfo(
                    createdAt = manifest.getLong("createdAt"),
                    schemaVersion = manifest.getInt("schemaVersion"),
                    bookCount = manifest.getInt("bookCount"),
                )
            } finally {
                staging.deleteRecursively()
            }
        }
    }

    suspend fun inspect(uri: Uri): Result<BackupInfo> = withContext(Dispatchers.IO) {
        runCatchingNonCancellable {
            openZip(uri).use { zip ->
                var manifest: JSONObject? = null
                var hasDatabase = false
                while (true) {
                    val entry = zip.nextEntry ?: break
                    BackupFileOps.validateEntryName(entry.name)
                    if (entry.name == "manifest.json") {
                        val bytes = BackupFileOps.readBoundedBytes(zip, MAX_MANIFEST_BYTES)
                        manifest = JSONObject(bytes.toString(Charsets.UTF_8))
                    } else if (entry.name == "database.db") {
                        val header = ByteArray(16)
                        val count = zip.read(header)
                        hasDatabase = BackupFileOps.isValidSqliteHeader(header, count)
                    }
                    zip.closeEntry()
                }
                val data = manifest ?: error("备份缺少 manifest.json")
                if (data.getInt("version") != BACKUP_VERSION) error("不支持的备份版本")
                if (data.getInt("schemaVersion") != helper.schemaVersion()) error("备份数据库版本不兼容")
                if (!hasDatabase) error("备份数据库文件无效")
                BackupInfo(
                    createdAt = data.getLong("createdAt"),
                    schemaVersion = data.getInt("schemaVersion"),
                    bookCount = data.getInt("bookCount"),
                )
            }
        }
    }

    suspend fun restore(uri: Uri): Result<BackupResult> = withContext(Dispatchers.IO) {
        runCatchingNonCancellable {
            val staging = createStaging()
            val rollback = File(context.cacheDir, "backup-rollback-${UUID.randomUUID()}")
            try {
                openZip(uri).use { zip ->
                    BackupFileOps.extractZip(
                        zip = zip,
                        target = staging,
                        maxEntries = MAX_ENTRIES,
                        maxFileBytes = MAX_FILE_BYTES,
                        maxTotalBytes = MAX_TOTAL_BYTES,
                    )
                }
                val manifestFile = File(staging, "manifest.json")
                if (!manifestFile.isFile) error("备份缺少 manifest.json")
                val manifest = JSONObject(manifestFile.readText(Charsets.UTF_8))
                if (manifest.getInt("version") != BACKUP_VERSION) error("不支持的备份版本")
                val expectedSchemaVersion = helper.schemaVersion()
                if (manifest.getInt("schemaVersion") != expectedSchemaVersion) {
                    error("备份数据库版本不兼容")
                }
                val restoredDb = File(staging, "database.db")
                if (!BackupFileOps.isValidSqliteHeader(restoredDb)) {
                    error("备份数据库文件无效")
                }
                // 在触碰现库前，于 staging 内合并可能随包打包的 WAL 并校验真实 user_version 与完整性。
                validateAndConsolidateStagedDatabase(restoredDb, expectedSchemaVersion)

                // 先保存当前状态（含 WAL/SHM 伴生文件），任何替换失败都能完整回滚。
                checkpointDatabase(requireIdle = false)
                helper.closeForSnapshot()
                rollback.mkdirs()
                BackupFileOps.copyDatabaseWithSidecars(databaseFile, rollback)
                copyDirectory(libraryDir, File(rollback, "library"))
                copyDirectory(profileDir, File(rollback, "profile"))
                try {
                    BackupFileOps.replaceDatabaseSafely(
                        sourceDb = restoredDb,
                        targetDb = databaseFile,
                        sourceWal = File(staging, "database.db-wal").takeIf { it.isFile },
                        sourceShm = File(staging, "database.db-shm").takeIf { it.isFile },
                    )
                    BackupFileOps.replaceDirectorySafely(File(staging, "library"), libraryDir)
                    BackupFileOps.replaceDirectorySafely(File(staging, "profile"), profileDir)
                    manifest.optString("nickname")
                        .takeIf { it.isNotBlank() }
                        ?.let { profileStore.saveNickname(it) }
                    helper.writableDatabase
                    repository.reload()
                    BackupResult(manifest.optInt("bookCount", 0))
                } catch (error: Throwable) {
                    try {
                        restoreRollback(rollback)
                    } catch (rollbackError: Throwable) {
                        error.addSuppressed(rollbackError)
                    }
                    throw error
                }
            } finally {
                staging.deleteRecursively()
                rollback.deleteRecursively()
            }
        }
    }

    private fun checkpointDatabase(requireIdle: Boolean) {
        val busy = helper.writableDatabase
            .rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null)
            .use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }
        if (requireIdle && busy != 0) {
            error("数据库正忙，请稍后重试备份")
        }
    }

    private fun validateAndConsolidateStagedDatabase(
        stagedDb: File,
        expectedSchemaVersion: Int,
    ) {
        val db = SQLiteDatabase.openDatabase(
            stagedDb.absolutePath,
            null,
            SQLiteDatabase.OPEN_READWRITE,
        )
        try {
            db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() }
            val actualVersion = db.rawQuery("PRAGMA user_version", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else -1
            }
            if (actualVersion != expectedSchemaVersion) {
                error("备份数据库实际版本不兼容（实际 v$actualVersion，当前 v$expectedSchemaVersion）")
            }
            val check = db.rawQuery("PRAGMA quick_check", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
            if (!"ok".equals(check, ignoreCase = true)) {
                error("备份数据库完整性校验失败")
            }
        } finally {
            db.close()
        }
        // 已在 staging 内完成 WAL 截断合并并关闭，清理伴生文件避免残留。
        File("${stagedDb.absolutePath}-wal").delete()
        File("${stagedDb.absolutePath}-shm").delete()
    }

    private suspend fun restoreRollback(rollback: File) {
        helper.closeForSnapshot()
        val rollbackDb = File(rollback, "database.db")
        if (rollbackDb.isFile) {
            BackupFileOps.replaceDatabaseSafely(
                sourceDb = rollbackDb,
                targetDb = databaseFile,
                sourceWal = File(rollback, "database.db-wal").takeIf { it.isFile },
                sourceShm = File(rollback, "database.db-shm").takeIf { it.isFile },
            )
        }
        BackupFileOps.replaceDirectorySafely(File(rollback, "library"), libraryDir)
        BackupFileOps.replaceDirectorySafely(File(rollback, "profile"), profileDir)
        helper.writableDatabase
        repository.reload()
    }

    private inline fun <T> runCatchingNonCancellable(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (error: CancellationException) {
        throw error
    } catch (error: Throwable) {
        Result.failure(error)
    }

    private fun createStaging(): File =
        File(context.cacheDir, "backup-staging-${UUID.randomUUID()}").apply {
            if (exists()) deleteRecursively()
            mkdirs()
        }

    private fun openZip(uri: Uri): ZipInputStream =
        ZipInputStream(
            context.contentResolver.openInputStream(uri)
                ?: error("无法读取备份文件"),
        )

    private fun writeZip(uri: Uri, source: File) {
        val output = context.contentResolver.openOutputStream(uri)
            ?: error("无法创建备份文件")
        ZipOutputStream(output).use { zip ->
            source.walkTopDown().filter { it.isFile }.forEach { file ->
                val name = file.relativeTo(source).invariantSeparatorsPath
                zip.putNextEntry(ZipEntry(name))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    private fun copyDirectory(source: File, target: File) {
        if (!source.isDirectory) return
        source.copyRecursively(target, overwrite = true)
    }

    companion object {
        const val BACKUP_VERSION = 1
        private const val MAX_ENTRIES = 5000
        private const val MAX_MANIFEST_BYTES = 1L * 1024 * 1024
        private const val MAX_FILE_BYTES = 250L * 1024 * 1024
        private const val MAX_TOTAL_BYTES = 512L * 1024 * 1024
    }
}
