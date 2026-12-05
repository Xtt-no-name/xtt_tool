package com.xtt.toolbox.data.backup

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import java.util.zip.ZipInputStream

/**
 * 本地备份归档与安全文件替换辅助操作（纯 JVM 可测）。
 *
 * 所有替换操作先在同目录完成复制与长度核对，再通过重命名切换目标文件，
 * 尽量避免复制阶段空间不足或 IO 异常导致现有用户数据被提前删除。
 */
internal object BackupFileOps {
    private val SQLITE_HEADER = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

    fun isValidSqliteHeader(bytes: ByteArray, length: Int = bytes.size): Boolean {
        if (length < SQLITE_HEADER.size || bytes.size < SQLITE_HEADER.size) return false
        for (index in SQLITE_HEADER.indices) {
            if (bytes[index] != SQLITE_HEADER[index]) return false
        }
        return true
    }

    fun isValidSqliteHeader(file: File): Boolean {
        if (!file.isFile || file.length() < SQLITE_HEADER.size) return false
        val header = ByteArray(SQLITE_HEADER.size)
        val read = FileInputStream(file).use { it.read(header) }
        return isValidSqliteHeader(header, read)
    }

    fun validateEntryName(name: String) {
        if (name.isBlank() || name.startsWith("/") || name.startsWith("\\") ||
            name.contains("..") || name.contains('\\')
        ) {
            error("备份包含非法路径")
        }
    }

    fun readBoundedBytes(input: ZipInputStream, maxBytes: Long): ByteArray {
        val buffer = ByteArray(8 * 1024)
        val output = ByteArrayOutputStream()
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) error("备份元数据条目过大")
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    fun extractZip(
        zip: ZipInputStream,
        target: File,
        maxEntries: Int,
        maxFileBytes: Long,
        maxTotalBytes: Long,
    ): Long {
        val targetCanonical = target.canonicalPath + File.separator
        var entries = 0
        var totalExtracted = 0L
        val buffer = ByteArray(32 * 1024)
        while (true) {
            val entry = zip.nextEntry ?: break
            validateEntryName(entry.name)
            if (++entries > maxEntries) error("备份条目过多")
            val file = File(target, entry.name)
            val canonical = file.canonicalFile
            if (!canonical.path.startsWith(targetCanonical)) {
                error("备份包含非法路径")
            }
            if (entry.isDirectory) {
                canonical.mkdirs()
            } else {
                canonical.parentFile?.mkdirs()
                FileOutputStream(canonical).use { output ->
                    var entryBytes = 0L
                    while (true) {
                        val read = zip.read(buffer)
                        if (read < 0) break
                        entryBytes += read
                        totalExtracted += read
                        if (entryBytes > maxFileBytes) error("备份条目过大")
                        if (totalExtracted > maxTotalBytes) error("备份解压总大小超过限制")
                        output.write(buffer, 0, read)
                    }
                }
            }
            zip.closeEntry()
        }
        return totalExtracted
    }

    fun copyDatabaseWithSidecars(sourceDb: File, destDir: File, baseName: String = "database.db") {
        destDir.mkdirs()
        if (sourceDb.isFile) {
            copyFileChecked(sourceDb, File(destDir, baseName))
        }
        listOf("-wal", "-shm").forEach { suffix ->
            val side = File("${sourceDb.absolutePath}$suffix")
            if (side.isFile) {
                copyFileChecked(side, File(destDir, "$baseName$suffix"))
            }
        }
    }

    /**
     * 安全替换数据库及其可选的 -wal / -shm 伴生文件。
     * 先在目标同目录写入临时副本并校验长度，再通过重命名切换，失败时尽力还原旧文件。
     */
    fun replaceDatabaseSafely(
        sourceDb: File,
        targetDb: File,
        sourceWal: File? = null,
        sourceShm: File? = null,
    ) {
        if (!sourceDb.isFile) error("待恢复数据库文件缺失")
        val parent = targetDb.parentFile ?: error("数据库目录无效")
        parent.mkdirs()
        val token = UUID.randomUUID().toString()
        val validWal = sourceWal?.takeIf { it.isFile }
        val validShm = sourceShm?.takeIf { it.isFile }
        val stagedDb = File(parent, "${targetDb.name}.new-$token")
        val stagedWal = validWal?.let { File(parent, "${targetDb.name}-wal.new-$token") }
        val stagedShm = validShm?.let { File(parent, "${targetDb.name}-shm.new-$token") }

        val targetWal = File("${targetDb.absolutePath}-wal")
        val targetShm = File("${targetDb.absolutePath}-shm")
        val oldDb = File(parent, "${targetDb.name}.old-$token")
        val oldWal = File(parent, "${targetDb.name}-wal.old-$token")
        val oldShm = File(parent, "${targetDb.name}-shm.old-$token")

        var swapped = false
        try {
            // 第一步：所有新文件先完整复制到目标同目录；此处失败时原库完全不受影响。
            copyFileChecked(sourceDb, stagedDb)
            if (validWal != null && stagedWal != null) copyFileChecked(validWal, stagedWal)
            if (validShm != null && stagedShm != null) copyFileChecked(validShm, stagedShm)

            // 第二步：将现存目标文件移到 .old，再将 .new 原子切换为目标文件。
            moveIfExists(targetDb, oldDb)
            moveIfExists(targetWal, oldWal)
            moveIfExists(targetShm, oldShm)

            moveRequired(stagedDb, targetDb)
            if (stagedWal != null) moveRequired(stagedWal, targetWal)
            if (stagedShm != null) moveRequired(stagedShm, targetShm)
            swapped = true
        } catch (error: Throwable) {
            if (!swapped) {
                runCatching {
                    targetDb.delete()
                    targetWal.delete()
                    targetShm.delete()
                    if (oldDb.exists()) moveRequired(oldDb, targetDb)
                    if (oldWal.exists()) moveRequired(oldWal, targetWal)
                    if (oldShm.exists()) moveRequired(oldShm, targetShm)
                }.onFailure { restoreError ->
                    error.addSuppressed(restoreError)
                }
            }
            throw error
        } finally {
            stagedDb.delete()
            stagedWal?.delete()
            stagedShm?.delete()
            if (swapped) {
                oldDb.delete()
                oldWal.delete()
                oldShm.delete()
            }
        }
    }

    /**
     * 安全替换目录：先复制到同父目录的临时目录，再通过重命名切换，
     * 避免先 deleteRecursively 后因空间不足导致原目录丢失。
     */
    fun replaceDirectorySafely(sourceDir: File, targetDir: File) {
        val parent = targetDir.parentFile ?: error("目标目录无效")
        parent.mkdirs()
        val token = UUID.randomUUID().toString()
        val stagedDir = if (sourceDir.isDirectory) {
            File(parent, "${targetDir.name}.new-$token")
        } else {
            null
        }
        val oldDir = File(parent, "${targetDir.name}.old-$token")
        var swapped = false
        try {
            if (stagedDir != null) {
                if (!sourceDir.copyRecursively(stagedDir, overwrite = true)) {
                    throw IOException("复制目录 ${targetDir.name} 失败")
                }
            }
            if (targetDir.exists() && !targetDir.renameTo(oldDir)) {
                throw IOException("无法暂存现有目录 ${targetDir.name}")
            }
            if (stagedDir != null && !stagedDir.renameTo(targetDir)) {
                throw IOException("无法切换新目录 ${targetDir.name}")
            }
            swapped = true
        } catch (error: Throwable) {
            if (!swapped) {
                runCatching {
                    if (targetDir.exists()) targetDir.deleteRecursively()
                    if (oldDir.exists() && !oldDir.renameTo(targetDir)) {
                        throw IOException("无法恢复原目录 ${targetDir.name}")
                    }
                }.onFailure { restoreError ->
                    error.addSuppressed(restoreError)
                }
            }
            throw error
        } finally {
            stagedDir?.takeIf { it.exists() }?.deleteRecursively()
            if (swapped && oldDir.exists()) {
                oldDir.deleteRecursively()
            }
        }
    }

    private fun copyFileChecked(source: File, dest: File) {
        source.copyTo(dest, overwrite = true)
        if (!dest.isFile || dest.length() != source.length()) {
            dest.delete()
            throw IOException("文件复制校验失败：${source.name}")
        }
    }

    private fun moveIfExists(from: File, to: File) {
        if (!from.exists()) return
        moveRequired(from, to)
    }

    private fun moveRequired(from: File, to: File) {
        if (to.exists()) to.delete()
        if (!from.renameTo(to)) {
            throw IOException("无法移动文件 ${from.name} -> ${to.name}")
        }
    }
}
