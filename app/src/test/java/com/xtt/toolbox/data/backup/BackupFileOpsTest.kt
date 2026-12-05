package com.xtt.toolbox.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BackupFileOpsTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun extractZipRejectsWhenTotalBytesExceedLimit() {
        val zipBytes = createZip(
            "a.bin" to ByteArray(60) { 1 },
            "b.bin" to ByteArray(60) { 2 },
        )
        val target = tempFolder.newFolder("extract-total-limit")
        val error = runCatching {
            ZipInputStream(ByteArrayInputStream(zipBytes)).use { zip ->
                BackupFileOps.extractZip(
                    zip = zip,
                    target = target,
                    maxEntries = 10,
                    maxFileBytes = 100,
                    maxTotalBytes = 100,
                )
            }
        }.exceptionOrNull()
        assertTrue(error?.message?.contains("总大小") == true)
    }

    @Test
    fun extractZipRejectsPathTraversal() {
        val zipBytes = createZip("../escape.txt" to "bad".toByteArray())
        val target = tempFolder.newFolder("extract-traversal")
        val error = runCatching {
            ZipInputStream(ByteArrayInputStream(zipBytes)).use { zip ->
                BackupFileOps.extractZip(
                    zip = zip,
                    target = target,
                    maxEntries = 10,
                    maxFileBytes = 100,
                    maxTotalBytes = 1000,
                )
            }
        }.exceptionOrNull()
        assertTrue(error?.message?.contains("非法路径") == true)
    }

    @Test
    fun replaceDatabaseSafelyAppliesWalSidecarAndClearsOldWalWhenAbsent() {
        val dbDir = tempFolder.newFolder("dbs")
        val targetDb = File(dbDir, "xtt_library.db").apply { writeText("old-db") }
        val targetWal = File(dbDir, "xtt_library.db-wal").apply { writeText("old-wal") }
        val targetShm = File(dbDir, "xtt_library.db-shm").apply { writeText("old-shm") }

        val srcDir = tempFolder.newFolder("src-with-wal")
        val srcDb = File(srcDir, "database.db").apply { writeText("new-db") }
        val srcWal = File(srcDir, "database.db-wal").apply { writeText("new-wal") }

        BackupFileOps.replaceDatabaseSafely(
            sourceDb = srcDb,
            targetDb = targetDb,
            sourceWal = srcWal,
            sourceShm = null,
        )
        assertEquals("new-db", targetDb.readText())
        assertEquals("new-wal", targetWal.readText())
        assertFalse(targetShm.exists())

        val cleanDir = tempFolder.newFolder("src-clean")
        val cleanDb = File(cleanDir, "database.db").apply { writeText("clean-db") }
        BackupFileOps.replaceDatabaseSafely(
            sourceDb = cleanDb,
            targetDb = targetDb,
            sourceWal = null,
            sourceShm = null,
        )
        assertEquals("clean-db", targetDb.readText())
        assertFalse(targetWal.exists())
        assertFalse(targetShm.exists())
    }

    @Test
    fun replaceDatabaseSafelyKeepsOriginalWhenSourceMissing() {
        val dbDir = tempFolder.newFolder("dbs-keep")
        val targetDb = File(dbDir, "xtt_library.db").apply { writeText("keep-me") }
        val missing = File(tempFolder.root, "does-not-exist.db")

        val result = runCatching {
            BackupFileOps.replaceDatabaseSafely(sourceDb = missing, targetDb = targetDb)
        }
        assertTrue(result.isFailure)
        assertEquals("keep-me", targetDb.readText())
    }

    @Test
    fun replaceDirectorySafelySwapsContentWithoutLeavingTempDirs() {
        val root = tempFolder.newFolder("dir-swap")
        val target = File(root, "library").apply {
            mkdirs()
            File(this, "old.txt").writeText("old")
        }
        val source = File(root, "staging-library").apply {
            mkdirs()
            File(this, "new.txt").writeText("new")
        }

        BackupFileOps.replaceDirectorySafely(source, target)

        assertFalse(File(target, "old.txt").exists())
        assertEquals("new", File(target, "new.txt").readText())
        val leftover = root.listFiles().orEmpty().filter {
            it.name.startsWith("library.new-") || it.name.startsWith("library.old-")
        }
        assertTrue(leftover.isEmpty())
    }

    @Test
    fun sqliteHeaderValidationDetectsValidAndInvalidHeaders() {
        val valid = "SQLite format 3\u0000extra".toByteArray(Charsets.US_ASCII)
        val invalid = "Not a sqlite db!".toByteArray(Charsets.US_ASCII)
        assertTrue(BackupFileOps.isValidSqliteHeader(valid, 16))
        assertFalse(BackupFileOps.isValidSqliteHeader(invalid, 16))
    }

    private fun createZip(vararg entries: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            entries.forEach { (name, bytes) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }
}
