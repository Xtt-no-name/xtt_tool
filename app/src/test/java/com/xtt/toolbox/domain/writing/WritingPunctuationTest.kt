package com.xtt.toolbox.domain.writing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WritingPunctuationTest {
    @Test
    fun pairsAllSupportedOpeningCharacters() {
        WritingPunctuation.PAIR_MAP.forEach { (open, close) ->
            val edit = WritingPunctuation.applyAutoPair(
                oldText = "",
                oldSelectionStart = 0,
                oldSelectionEnd = 0,
                newText = open,
                newSelectionStart = open.length,
                newSelectionEnd = open.length,
                autoCloseOffsets = emptySet(),
            )
            assertEquals("$open$close", edit?.text)
            assertEquals(open.length, edit?.cursor)
            assertTrue(edit?.autoCloseOffsets?.contains(open.length) == true)
        }
    }

    @Test
    fun wrapsSelectedTextWithoutDeletingIt() {
        val edit = WritingPunctuation.applyAutoPair(
            oldText = "你好",
            oldSelectionStart = 0,
            oldSelectionEnd = 2,
            newText = "“",
            newSelectionStart = 1,
            newSelectionEnd = 1,
            autoCloseOffsets = emptySet(),
        )!!
        assertEquals("“你好”", edit.text)
        assertEquals(4, edit.cursor)
        assertTrue(3 in edit.autoCloseOffsets)
    }

    @Test
    fun typingClosingPunctuationBeforeAutoCloseMovesCursorWithoutDuplicate() {
        val edit = WritingPunctuation.applyAutoPair(
            oldText = "“”",
            oldSelectionStart = 1,
            oldSelectionEnd = 1,
            newText = "“””",
            newSelectionStart = 2,
            newSelectionEnd = 2,
            autoCloseOffsets = setOf(1),
        )!!
        assertEquals("“”", edit.text)
        assertEquals(2, edit.cursor)
        assertEquals(setOf(1), edit.autoCloseOffsets)
    }

    @Test
    fun deletingOpenPunctuationBetweenPairRemovesBothCharacters() {
        val edit = WritingPunctuation.applyAutoPair(
            oldText = "“”",
            oldSelectionStart = 1,
            oldSelectionEnd = 1,
            newText = "”",
            newSelectionStart = 0,
            newSelectionEnd = 0,
            autoCloseOffsets = setOf(1),
        )!!
        assertEquals("", edit.text)
        assertEquals(0, edit.cursor)
        assertTrue(edit.autoCloseOffsets.isEmpty())
    }

    @Test
    fun deletingClosingPunctuationDoesNotDeleteOpeningOrBody() {
        val edit = WritingPunctuation.applyAutoPair(
            oldText = "“你好”",
            oldSelectionStart = 4,
            oldSelectionEnd = 4,
            newText = "“你好",
            newSelectionStart = 3,
            newSelectionEnd = 3,
            autoCloseOffsets = setOf(4),
        )
        assertNull(edit)
    }

    @Test
    fun multiCharacterPunctuationNeverTriggersPairing() {
        val edit = WritingPunctuation.applyAutoPair(
            oldText = "",
            oldSelectionStart = 0,
            oldSelectionEnd = 0,
            newText = "——",
            newSelectionStart = 2,
            newSelectionEnd = 2,
            autoCloseOffsets = emptySet(),
        )
        assertNull(edit)
    }

    @Test
    fun singleCharacterOpeningPunctuationPairsForChineseAndEnglish() {
        listOf("“" to "”", "（" to "）", "《" to "》", "(" to ")").forEach { (open, close) ->
            val edit = WritingPunctuation.applyAutoPair(
                oldText = "正文",
                oldSelectionStart = 2,
                oldSelectionEnd = 2,
                newText = "正文$open",
                newSelectionStart = 3,
                newSelectionEnd = 3,
                autoCloseOffsets = emptySet(),
            )!!
            assertEquals("正文$open$close", edit.text)
            assertEquals(3, edit.cursor)
            assertTrue(3 in edit.autoCloseOffsets)
        }
    }

    @Test
    fun selectedTextIsWrappedForChineseAndEnglishPairs() {
        listOf("“" to "”", "（" to "）", "《" to "》", "(" to ")").forEach { (open, close) ->
            val edit = WritingPunctuation.applyAutoPair(
                oldText = "正文",
                oldSelectionStart = 0,
                oldSelectionEnd = 2,
                newText = open,
                newSelectionStart = 1,
                newSelectionEnd = 1,
                autoCloseOffsets = emptySet(),
            )!!
            assertEquals("${open}正文$close", edit.text)
            assertEquals(4, edit.cursor)
            assertTrue(3 in edit.autoCloseOffsets)
        }
    }

    @Test
    fun repeatedClosingPunctuationAndBackspaceSkipOrRemovePair() {
        listOf("“" to "”", "（" to "）", "《" to "》", "(" to ")").forEach { (open, close) ->
            val pair = "$open$close"
            val skipped = WritingPunctuation.applyAutoPair(
                oldText = pair,
                oldSelectionStart = 1,
                oldSelectionEnd = 1,
                newText = open + close + close,
                newSelectionStart = 2,
                newSelectionEnd = 2,
                autoCloseOffsets = setOf(1),
            )!!
            assertEquals(pair, skipped.text)
            assertEquals(2, skipped.cursor)

            val deleted = WritingPunctuation.applyAutoPair(
                oldText = pair,
                oldSelectionStart = 1,
                oldSelectionEnd = 1,
                newText = close,
                newSelectionStart = 0,
                newSelectionEnd = 0,
                autoCloseOffsets = setOf(1),
            )!!
            assertEquals("", deleted.text)
            assertEquals(0, deleted.cursor)
            assertTrue(deleted.autoCloseOffsets.isEmpty())
        }
    }

    @Test
    fun defaultListContainsRequiredPairs() {
        val defaults = WritingPunctuation.DEFAULT_PUNCTUATION
        assertTrue(defaults.contains("“"))
        assertTrue(defaults.contains("”"))
        assertTrue(defaults.contains("（"))
        assertTrue(defaults.contains("）"))
        assertTrue(defaults.contains("——"))
        assertTrue(defaults.contains("……"))
        assertEquals(defaults.size, defaults.distinct().size)
    }
}
