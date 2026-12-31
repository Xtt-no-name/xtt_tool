package com.xtt.toolbox.ui.writing

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.xtt.toolbox.data.AppContainerProvider
import com.xtt.toolbox.data.importing.ImportedWritingImage
import com.xtt.toolbox.data.importing.WritingImageCropSource
import com.xtt.toolbox.data.importing.recycleLater
import com.xtt.toolbox.data.model.ChapterSection
import com.xtt.toolbox.domain.content.BookBlockType
import com.xtt.toolbox.domain.content.ExtractedResource
import com.xtt.toolbox.domain.writing.WritingChapterDraft
import com.xtt.toolbox.domain.writing.WritingChapterEditor
import com.xtt.toolbox.domain.writing.WritingChapterImage
import com.xtt.toolbox.domain.writing.WritingDetail
import com.xtt.toolbox.domain.writing.WritingDocument
import com.xtt.toolbox.domain.writing.WritingEditorTab
import com.xtt.toolbox.domain.writing.WritingEditorTabs
import com.xtt.toolbox.domain.writing.WritingImageCropRect
import com.xtt.toolbox.domain.writing.WritingParagraph
import com.xtt.toolbox.domain.writing.WritingPunctuation
import com.xtt.toolbox.domain.writing.WritingSaveResult
import com.xtt.toolbox.domain.writing.WritingSearch
import com.xtt.toolbox.domain.writing.WritingSmartFormat
import com.xtt.toolbox.domain.writing.WritingTextStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.UUID

enum class EditorSaveStatus { SAVED, SAVING, FAILED }

data class WritingPreviewRequest(
    val bookId: String,
    val startOffset: Int,
)

data class WritingEditorUiState(
    val visible: Boolean = false,
    val loading: Boolean = false,
    val bookId: String? = null,
    val chapterId: String? = null,
    val bookTitle: String = "",
    val chapterTitle: String = "",
    val draft: WritingChapterDraft? = null,
    val allChapters: List<Pair<String, String>> = emptyList(),
    val openTabs: List<WritingEditorTab> = emptyList(),
    val catalogDetail: WritingDetail? = null,
    val selectionStart: Int = 0,
    val selectionEnd: Int = 0,
    val wordCount: Int = 0,
    val saveStatus: EditorSaveStatus = EditorSaveStatus.SAVED,
    val message: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val showFormatBar: Boolean = true,
    val showQuickBar: Boolean = true,
    val autoPairEnabled: Boolean = true,
    val jumpToEndOnEnter: Boolean = false,
    val punctuation: List<String> = emptyList(),
    val imagePaths: Map<String, String> = emptyMap(),
    val lastInsertedImageId: String? = null,
    val imageCropSource: WritingImageCropSource? = null,
    val imageCropBusy: Boolean = false,
    val findQuery: String = "",
    val replaceQuery: String = "",
    val findMatches: List<IntRange> = emptyList(),
    val findIndex: Int = 0,
    val previewRequest: WritingPreviewRequest? = null,
)

class WritingEditorViewModel(application: Application) : AndroidViewModel(application) {
    private val container = AppContainerProvider.get(application)
    private val catalog = container.writingCatalogService
    private val documentService = container.writingDocumentService
    private val historyRepository = container.writingHistoryRepository
    private val imageImportService = container.writingImageImportService
    private val contentStore = container.contentStore
    private val preferences = application.getSharedPreferences(
        EDITOR_PREFERENCES,
        Context.MODE_PRIVATE,
    )
    private val settingsStore = container.appSettingsStore

    private val _uiState = MutableStateFlow(
        WritingEditorUiState(
            showFormatBar = preferences.getBoolean(KEY_SHOW_FORMAT_BAR, true),
            showQuickBar = preferences.getBoolean(KEY_SHOW_QUICK_BAR, true),
            autoPairEnabled = preferences.getBoolean(KEY_AUTO_PAIR, true),
            jumpToEndOnEnter = preferences.getBoolean(KEY_JUMP_TO_END_ON_ENTER, false),
            punctuation = loadPunctuation(),
        ),
    )
    val uiState: StateFlow<WritingEditorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsStore.excludePunctuation.collect { exclude ->
                _uiState.update { state ->
                    state.copy(
                        wordCount = state.draft?.let {
                            WritingChapterEditor.wordCount(it, exclude)
                        } ?: state.wordCount,
                    )
                }
            }
        }
    }

    private var baseDocument: WritingDocument? = null
    private var debounceJob: Job? = null
    private val saveMutex = Mutex()
    private val catalogMutex = Mutex()
    private var editGeneration = 0L
    private var closing = false
    private var history = mutableListOf<HistoryEntry>()
    private var historyIndex = -1
    private val autoCloseOffsets = mutableSetOf<Int>()
    private val pendingImages = mutableMapOf<String, ImportedWritingImage>()

    private data class HistoryEntry(
        val draft: WritingChapterDraft,
        val selectionStart: Int,
        val selectionEnd: Int,
        val autoCloseOffsets: Set<Int>,
    )

    fun open(bookId: String, chapterId: String, resetTabs: Boolean = true) {
        viewModelScope.launch {
            openInternal(bookId = bookId, chapterId = chapterId, resetTabs = resetTabs)
        }
    }

    /** 在编辑器目录中选中章节：加入标签栏（已打开则激活）并无损切换。 */
    fun openOrActivateTab(chapterId: String) {
        val state = _uiState.value
        val bookId = state.bookId ?: return
        if (state.chapterId == chapterId && state.draft != null) {
            val chapter = state.catalogDetail?.document?.document?.chapters
                ?.firstOrNull { it.chapterId == chapterId }
            if (chapter != null) {
                _uiState.update {
                    it.copy(
                        openTabs = WritingEditorTabs.openOrActivate(
                            it.openTabs,
                            WritingEditorTabs.fromChapter(chapter),
                        ),
                    )
                }
            }
            return
        }
        viewModelScope.launch {
            openInternal(bookId = bookId, chapterId = chapterId, resetTabs = false)
        }
    }

    /** 点击顶部标签栏或浮窗中已打开的标签切换章节。 */
    fun switchTab(chapterId: String) {
        openOrActivateTab(chapterId)
    }

    /** 关闭标签页；若关闭当前激活页则先保存并切到相邻标签，仅剩最后一个标签时不关闭。 */
    fun closeTab(chapterId: String) {
        val state = _uiState.value
        if (state.openTabs.size <= 1) return
        val (remaining, nextActive) = WritingEditorTabs.closeTab(
            tabs = state.openTabs,
            activeChapterId = state.chapterId,
            closingChapterId = chapterId,
        )
        if (remaining == state.openTabs) return
        if (chapterId != state.chapterId) {
            _uiState.update { it.copy(openTabs = remaining) }
            return
        }
        val bookId = state.bookId ?: return
        val targetChapterId = nextActive ?: return
        viewModelScope.launch {
            if (!flush()) return@launch
            _uiState.update { it.copy(openTabs = remaining) }
            openInternal(bookId = bookId, chapterId = targetChapterId, resetTabs = false)
        }
    }

    /** 拖拽或操作调整顶部已打开标签的顺序。 */
    fun moveTab(fromIndex: Int, toIndex: Int) {
        _uiState.update { state ->
            val moved = WritingEditorTabs.moveTab(state.openTabs, fromIndex, toIndex)
            if (moved == state.openTabs) state else state.copy(openTabs = moved)
        }
    }

    /** 打开编辑器目录面板前先保存草稿并刷新最新分卷/章节字数。 */
    fun refreshCatalog() {
        val bookId = _uiState.value.bookId ?: return
        viewModelScope.launch {
            catalogMutex.withLock {
                flush()
                val detail = catalog.load(bookId).getOrNull() ?: return@withLock
                baseDocument = detail.document
                _uiState.update { state ->
                    val (syncedTabs, _) = WritingEditorTabs.syncWithChapters(
                        tabs = state.openTabs,
                        chapters = detail.document.document.chapters,
                        activeChapterId = state.chapterId,
                    )
                    state.copy(
                        catalogDetail = detail,
                        openTabs = syncedTabs,
                        allChapters = detail.document.document.chapters.map {
                            it.chapterId to it.title
                        },
                    )
                }
            }
        }
    }

    fun createVolumeInCatalog(title: String) {
        runCatalogOperation { bookId -> catalog.createVolume(bookId, title) }
    }

    fun renameVolumeInCatalog(volumeId: String, title: String) {
        runCatalogOperation { catalog.renameVolume(volumeId, title) }
    }

    fun deleteVolumeInCatalog(volumeId: String) {
        runCatalogOperation { catalog.deleteVolume(volumeId) }
    }

    fun addChapterInCatalog(
        title: String,
        volumeId: String?,
        section: ChapterSection = ChapterSection.BODY,
        onCreated: (String) -> Unit = {},
    ) {
        val bookId = _uiState.value.bookId ?: return
        viewModelScope.launch {
            catalogMutex.withLock {
                if (!flush()) return@withLock
                val before = baseDocument?.document?.chapters?.map { it.chapterId }?.toSet()
                    ?: emptySet()
                val updated = catalog.addChapter(bookId, title, volumeId, section).getOrElse { error ->
                    _uiState.update { it.copy(message = error.message ?: "新建章节失败") }
                    return@withLock
                }
                baseDocument = updated.document
                val newChapter = updated.document.document.chapters
                    .firstOrNull { it.chapterId !in before }
                _uiState.update { state ->
                    val nextTabs = if (newChapter != null) {
                        WritingEditorTabs.openOrActivate(
                            state.openTabs,
                            WritingEditorTabs.fromChapter(newChapter),
                        )
                    } else {
                        state.openTabs
                    }
                    state.copy(
                        catalogDetail = updated,
                        openTabs = nextTabs,
                        allChapters = updated.document.document.chapters.map {
                            it.chapterId to it.title
                        },
                    )
                }
                if (newChapter != null) {
                    openInternal(
                        bookId = bookId,
                        chapterId = newChapter.chapterId,
                        resetTabs = false,
                    )
                    onCreated(newChapter.chapterId)
                }
            }
        }
    }

    fun renameChapterInCatalog(chapterId: String, title: String) {
        runCatalogOperation(reloadActiveIfMatches = chapterId) { bookId ->
            catalog.renameChapter(bookId, chapterId, title)
        }
    }

    fun deleteChapterInCatalog(chapterId: String) {
        runCatalogOperation(reloadActiveIfDeleted = chapterId) { bookId ->
            catalog.deleteChapter(bookId, chapterId)
        }
    }

    fun moveChapterInCatalog(chapterId: String, volumeId: String?) {
        runCatalogOperation { bookId -> catalog.moveChapter(bookId, chapterId, volumeId) }
    }

    fun moveChapterUpInCatalog(chapterId: String) {
        runCatalogOperation { bookId -> catalog.moveChapterUp(bookId, chapterId) }
    }

    fun moveChapterDownInCatalog(chapterId: String) {
        runCatalogOperation { bookId -> catalog.moveChapterDown(bookId, chapterId) }
    }

    private fun runCatalogOperation(
        reloadActiveIfMatches: String? = null,
        reloadActiveIfDeleted: String? = null,
        operation: suspend (String) -> Result<WritingDetail>,
    ) {
        val bookId = _uiState.value.bookId ?: return
        viewModelScope.launch {
            catalogMutex.withLock {
                if (!flush()) return@withLock
                val updated = operation(bookId).getOrElse { error ->
                    _uiState.update { it.copy(message = error.message ?: "操作失败") }
                    return@withLock
                }
                baseDocument = updated.document
                val currentActive = _uiState.value.chapterId
                val (syncedTabs, resolvedActive) = WritingEditorTabs.syncWithChapters(
                    tabs = _uiState.value.openTabs,
                    chapters = updated.document.document.chapters,
                    activeChapterId = currentActive,
                )
                _uiState.update { state ->
                    state.copy(
                        catalogDetail = updated,
                        openTabs = syncedTabs,
                        allChapters = updated.document.document.chapters.map {
                            it.chapterId to it.title
                        },
                    )
                }
                val needReloadTarget = when {
                    reloadActiveIfDeleted != null && currentActive == reloadActiveIfDeleted ->
                        resolvedActive

                    reloadActiveIfMatches != null && currentActive == reloadActiveIfMatches ->
                        currentActive

                    else -> null
                }
                if (needReloadTarget != null) {
                    openInternal(
                        bookId = bookId,
                        chapterId = needReloadTarget,
                        resetTabs = false,
                    )
                }
            }
        }
    }

    private suspend fun openInternal(
        bookId: String,
        chapterId: String,
        resetTabs: Boolean,
    ) {
        debounceJob?.cancel()
        debounceJob = null
        if (_uiState.value.visible && baseDocument != null && _uiState.value.draft != null) {
            if (!flush()) return
        }
        closing = false
        val sameBook = _uiState.value.bookId == bookId
        val keepExistingTabs = !resetTabs && sameBook
        _uiState.update {
            it.copy(
                visible = true,
                loading = true,
                bookId = bookId,
                chapterId = chapterId,
                message = null,
            )
        }
        val detail = catalog.load(bookId).getOrElse { error ->
            _uiState.update {
                it.copy(loading = false, message = error.message ?: "作品加载失败")
            }
            return
        }
        val draft = WritingChapterEditor.load(detail.document, chapterId)
        if (draft == null) {
            _uiState.update { it.copy(loading = false, message = "章节不存在") }
            return
        }
        baseDocument = detail.document
        pendingImages.values.forEach { imageImportService.discard(it) }
        pendingImages.clear()
        val chapter = detail.document.document.chapters.first { it.chapterId == chapterId }
        val initialDraft = if (!draft.text.contains('\n')) {
            WritingChapterEditor.updateText(draft, draft.text + "\n")
        } else {
            draft
        }
        val imagePaths = resolveImagePaths(detail.document, initialDraft)
        val initialSelection = WritingChapterEditor.initialBodyOffset(
            draft = initialDraft,
            jumpToEnd = _uiState.value.jumpToEndOnEnter,
        )
        history = mutableListOf()
        historyIndex = -1
        autoCloseOffsets.clear()
        pushHistory(initialDraft, initialSelection, initialSelection)
        val openedTab = WritingEditorTabs.fromChapter(chapter)
        val nextTabs = if (keepExistingTabs) {
            val (synced, _) = WritingEditorTabs.syncWithChapters(
                tabs = _uiState.value.openTabs,
                chapters = detail.document.document.chapters,
                activeChapterId = chapterId,
            )
            WritingEditorTabs.openOrActivate(synced, openedTab)
        } else {
            listOf(openedTab)
        }
        _uiState.update {
            it.copy(
                visible = true,
                loading = false,
                bookId = bookId,
                chapterId = chapterId,
                bookTitle = detail.book.title,
                chapterTitle = chapter.title,
                draft = initialDraft,
                allChapters = detail.document.document.chapters.map {
                    it.chapterId to it.title
                },
                openTabs = nextTabs,
                catalogDetail = detail,
                selectionStart = initialSelection,
                selectionEnd = initialSelection,
                wordCount = WritingChapterEditor.wordCount(
                    initialDraft,
                    settingsStore.excludePunctuation.value,
                ),
                saveStatus = EditorSaveStatus.SAVED,
                canUndo = false,
                canRedo = false,
                message = null,
                findQuery = "",
                replaceQuery = "",
                findMatches = emptyList(),
                findIndex = 0,
                imagePaths = imagePaths,
                lastInsertedImageId = null,
            )
        }
    }

    fun onTextChange(
        text: String,
        selectionStart: Int,
        selectionEnd: Int,
        isComposing: Boolean = false,
        shiftAnchorAtBoundary: Boolean = false,
    ) {
        val state = _uiState.value
        val draft = state.draft ?: return
        if (!isComposing &&
            handleParagraphEnter(
                state,
                draft,
                text,
                selectionStart,
                selectionEnd,
                shiftAnchorAtBoundary,
            )
        ) {
            return
        }
        // 成对标点逻辑自身严格校验单字符插入、跳过已补右标点和成对退格，
        // 不会误伤拼音组合输入；因此不再用组合态整体屏蔽。
        if (state.autoPairEnabled &&
            handleAutoPair(
                state,
                draft,
                text,
                selectionStart,
                selectionEnd,
                shiftAnchorAtBoundary,
            )
        ) {
            return
        }
        val updated = WritingChapterEditor.updateText(
            draft,
            text,
            shiftAnchorAtEditStart = shiftAnchorAtBoundary,
            editOffset = minOf(state.selectionStart, selectionStart),
        )
        if (updated.text == draft.text) {
            _uiState.update {
                it.copy(
                    selectionStart = selectionStart.coerceIn(0, updated.text.length),
                    selectionEnd = selectionEnd.coerceIn(0, updated.text.length),
                )
            }
            return
        }
        val adjustedOffsets = WritingPunctuation.adjustOffsets(draft.text, text, autoCloseOffsets)
        autoCloseOffsets.clear()
        autoCloseOffsets += adjustedOffsets
        applyDraft(updated, selectionStart, selectionEnd, adjustedOffsets)
    }

    private fun handleParagraphEnter(
        state: WritingEditorUiState,
        draft: WritingChapterDraft,
        newText: String,
        selectionStart: Int,
        selectionEnd: Int,
        shiftAnchorAtBoundary: Boolean,
    ): Boolean {
        if (selectionStart != selectionEnd) return false
        val oldText = draft.text
        val oldStart = state.selectionStart
        val oldEnd = state.selectionEnd
        if (newText.length != oldText.length - (oldEnd - oldStart) + 1 ||
            selectionStart != oldStart + 1
        ) {
            return false
        }
        val expected = oldText.substring(0, oldStart) + "\n" + oldText.substring(oldEnd)
        if (newText != expected) return false
        if (!isParagraphRange(draft, oldStart, oldEnd)) return false

        val result = WritingParagraph.replaceSelection(oldText, oldStart, oldEnd)
        val updated = WritingChapterEditor.updateText(
            draft,
            result.text,
            shiftAnchorAtEditStart = shiftAnchorAtBoundary,
            editOffset = oldStart,
        )
        val offsets = WritingPunctuation.adjustOffsets(
            oldText,
            result.text,
            autoCloseOffsets,
        )
        autoCloseOffsets.clear()
        autoCloseOffsets += offsets
        applyDraft(updated, result.cursor, result.cursor, offsets)
        return true
    }

    private fun isParagraphRange(
        draft: WritingChapterDraft,
        start: Int,
        end: Int,
    ): Boolean {
        val startLine = draft.text.substring(0, start.coerceIn(0, draft.text.length))
            .count { it == '\n' }
        val endLine = draft.text.substring(0, end.coerceIn(0, draft.text.length))
            .count { it == '\n' }
        for (index in startLine..endLine) {
            if (draft.lineTypes.getOrNull(index) != BookBlockType.PARAGRAPH) return false
        }
        return true
    }

    private fun handleAutoPair(
        state: WritingEditorUiState,
        draft: WritingChapterDraft,
        newText: String,
        selectionStart: Int,
        selectionEnd: Int,
        shiftAnchorAtBoundary: Boolean,
    ): Boolean {
        val edit = WritingPunctuation.applyAutoPair(
            oldText = draft.text,
            oldSelectionStart = state.selectionStart,
            oldSelectionEnd = state.selectionEnd,
            newText = newText,
            newSelectionStart = selectionStart,
            newSelectionEnd = selectionEnd,
            autoCloseOffsets = autoCloseOffsets,
        ) ?: return false
        if (edit.text == draft.text) {
            _uiState.update {
                it.copy(selectionStart = edit.cursor, selectionEnd = edit.cursor)
            }
            return true
        }
        val updated = WritingChapterEditor.updateText(
            draft,
            edit.text,
            shiftAnchorAtEditStart = shiftAnchorAtBoundary,
            editOffset = state.selectionStart,
        )
        autoCloseOffsets.clear()
        autoCloseOffsets += edit.autoCloseOffsets
        applyDraft(updated, edit.cursor, edit.cursor, edit.autoCloseOffsets)
        return true
    }

    fun insertPunctuation(value: String) {
        if (value.isEmpty()) return
        val state = _uiState.value
        val draft = state.draft ?: return
        val start = state.selectionStart.coerceIn(0, draft.text.length)
        val end = state.selectionEnd.coerceIn(start, draft.text.length)
        // 快捷标点栏复用键盘输入同一套成对逻辑，保证设置中的“自动成对”生效。
        if (state.autoPairEnabled && value.length == 1) {
            val candidateText = draft.text.substring(0, start) + value +
                draft.text.substring(end)
            val candidateCursor = start + value.length
            val edit = WritingPunctuation.applyAutoPair(
                oldText = draft.text,
                oldSelectionStart = start,
                oldSelectionEnd = end,
                newText = candidateText,
                newSelectionStart = candidateCursor,
                newSelectionEnd = candidateCursor,
                autoCloseOffsets = autoCloseOffsets,
            )
            if (edit != null) {
                autoCloseOffsets.clear()
                autoCloseOffsets += edit.autoCloseOffsets
                if (edit.text == draft.text) {
                    _uiState.update {
                        it.copy(selectionStart = edit.cursor, selectionEnd = edit.cursor)
                    }
                    return
                }
                val updated = WritingChapterEditor.updateText(draft, edit.text)
                applyDraft(updated, edit.cursor, edit.cursor, edit.autoCloseOffsets)
                return
            }
        }
        val updated = WritingChapterEditor.replaceText(draft, start, end, value)
        val offsets = WritingPunctuation.adjustOffsetsForRange(
            oldStart = start,
            oldEnd = end,
            replacementLength = value.length,
            offsets = autoCloseOffsets,
        )
        autoCloseOffsets.clear()
        autoCloseOffsets += offsets
        applyDraft(updated, start + value.length, start + value.length, offsets)
    }

    /** 先读取可裁剪源图；用户确认后才写入内部资源，取消不会复制原图。 */
    fun prepareImageCrop(uri: String) {
        val state = _uiState.value
        if (state.bookId == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(imageCropBusy = true, message = null) }
            imageImportService.loadCropSource(uri).fold(
                onSuccess = { source ->
                    val previous = _uiState.value.imageCropSource
                    _uiState.update {
                        it.copy(imageCropSource = source, imageCropBusy = false)
                    }
                    previous?.takeIf { it !== source }.recycleLater(viewModelScope)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            imageCropBusy = false,
                            message = error.message ?: "图片读取失败",
                        )
                    }
                },
            )
        }
    }

    fun cancelImageCrop() {
        val source = _uiState.value.imageCropSource
        _uiState.update { it.copy(imageCropSource = null, imageCropBusy = false) }
        source.recycleLater(viewModelScope)
    }

    fun confirmImageCrop(rect: WritingImageCropRect) {
        val state = _uiState.value
        if (state.imageCropBusy) return
        val source = state.imageCropSource ?: return
        val bookId = state.bookId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(imageCropBusy = true) }
            val bytes = runCatching {
                withContext(Dispatchers.Default) {
                    imageImportService.cropToJpegBytes(source, rect)
                }
            }.getOrElse { error ->
                _uiState.update {
                    it.copy(
                        imageCropBusy = false,
                        message = error.message ?: "图片裁剪失败",
                    )
                }
                return@launch
            }
            val imported = imageImportService.importBytes(bookId, bytes).getOrElse { error ->
                _uiState.update {
                    it.copy(
                        imageCropBusy = false,
                        message = error.message ?: "图片保存失败",
                    )
                }
                return@launch
            }
            insertImportedImage(imported)
            _uiState.update { it.copy(imageCropSource = null, imageCropBusy = false) }
            source.recycleLater(viewModelScope)
        }
    }

    override fun onCleared() {
        debounceJob?.cancel()
        _uiState.value.imageCropSource?.recycle()
        pendingImages.values.forEach { imageImportService.discard(it) }
        pendingImages.clear()
        super.onCleared()
    }

    private fun insertImportedImage(imported: ImportedWritingImage) {
        val state = _uiState.value
        val draft = state.draft ?: return
        val anchor = state.selectionStart.coerceIn(0, draft.text.length)
        val image = WritingChapterImage(
            anchor = anchor,
            blockId = "writing-image-block-${UUID.randomUUID()}",
            resourceId = imported.resource.resourceId,
            alt = null,
        )
        pendingImages[imported.resource.resourceId] = imported
        val placement = WritingParagraph.afterImage(draft.text, anchor)
        val updated = WritingChapterEditor.updateText(draft, placement.text).copy(
            images = draft.images + image,
        ).normalized()
        val cursor = placement.cursor
        _uiState.update {
            it.copy(
                imagePaths = it.imagePaths + (
                    imported.resource.resourceId to imported.stagingFile.absolutePath
                    ),
                lastInsertedImageId = image.blockId,
            )
        }
        applyDraft(updated, cursor, cursor)
    }

    fun consumeInsertedImageFocus() {
        _uiState.update { it.copy(lastInsertedImageId = null) }
    }

    fun updateChapterTitle(title: String, selectionStart: Int, selectionEnd: Int) {
        val state = _uiState.value
        val draft = state.draft ?: return
        val firstLineEnd = draft.text.indexOf('\n')
        val firstIsHeading = draft.lineTypes.firstOrNull() == BookBlockType.HEADING
        val titleEnd = if (firstLineEnd >= 0) firstLineEnd else draft.text.length
        val updatedText = when {
            firstIsHeading -> draft.text.replaceRange(0, titleEnd, title)
            title.isNotBlank() -> "$title\n${draft.text}"
            else -> draft.text
        }
        var updated = WritingChapterEditor.updateText(draft, updatedText)
        if (title.isNotBlank() || firstIsHeading) {
            val types = updated.lineTypes.toMutableList()
            if (types.isNotEmpty()) {
                types[0] = BookBlockType.HEADING
            }
            updated = updated.copy(lineTypes = types)
        }
        val cursor = selectionStart.coerceIn(0, title.length)
        applyDraft(updated, cursor, selectionEnd.coerceIn(cursor, title.length))
        _uiState.update {
            it.copy(
                chapterTitle = title,
                openTabs = WritingEditorTabs.updateTitle(it.openTabs, draft.chapterId, title),
            )
        }
    }

    fun deleteImage(blockId: String) {
        val state = _uiState.value
        val draft = state.draft ?: return
        val image = draft.images.firstOrNull { it.blockId == blockId } ?: return
        val updated = draft.copy(images = draft.images.filterNot { it.blockId == blockId }).normalized()
        val cursor = image.anchor.coerceIn(0, updated.text.length)
        applyDraft(updated, cursor, cursor)
    }

    private fun resolveImagePaths(
        document: WritingDocument,
        draft: WritingChapterDraft,
    ): Map<String, String> {
        val directory = document.book.contentLocation?.substringBeforeLast('/', "").orEmpty()
        val resources = document.document.resources.associateBy { it.resourceId }
        return draft.images.mapNotNull { image ->
            val resource = resources[image.resourceId] ?: return@mapNotNull null
            val location = if (directory.isBlank()) {
                resource.relativePath
            } else {
                "$directory/${resource.relativePath}"
            }
            contentStore.resolveResource(location)?.absolutePath?.let { path ->
                image.resourceId to path
            }
        }.toMap()
    }

    fun toggleBold() {
        applyInline(bold = true)
    }

    fun toggleItalic() {
        applyInline(italic = true)
    }

    fun setHeading() {
        applyLineType(BookBlockType.HEADING)
    }

    fun setQuote() {
        applyLineType(BookBlockType.QUOTE)
    }

    fun setParagraph() {
        applyLineType(BookBlockType.PARAGRAPH)
    }

    private fun applyInline(bold: Boolean = false, italic: Boolean = false) {
        val state = _uiState.value
        val draft = state.draft ?: return
        val updated = WritingChapterEditor.addInlineStyle(
            draft,
            state.selectionStart,
            state.selectionEnd,
            bold = bold,
            italic = italic,
        )
        applyDraft(updated, state.selectionStart, state.selectionEnd)
    }

    private fun applyLineType(type: BookBlockType) {
        val state = _uiState.value
        val draft = state.draft ?: return
        val updated = WritingChapterEditor.setLineType(
            draft,
            state.selectionStart,
            state.selectionEnd,
            type,
        )
        applyDraft(updated, state.selectionStart, state.selectionEnd)
    }

    fun undo() {
        if (historyIndex <= 0) return
        historyIndex--
        restoreHistory()
    }

    fun redo() {
        if (historyIndex >= history.lastIndex) return
        historyIndex++
        restoreHistory()
    }

    /** 对当前章节一次性排版；无变化时不进入历史栈、不触发保存。 */
    fun smartFormatChapter() {
        val state = _uiState.value
        val draft = state.draft ?: return
        val result = WritingSmartFormat.format(
            draft = draft,
            selectionStart = state.selectionStart,
            selectionEnd = state.selectionEnd,
        ) ?: return
        applyDraft(
            draft = result.draft,
            selectionStart = result.selectionStart,
            selectionEnd = result.selectionEnd,
        )
    }

    private fun restoreHistory() {
        val entry = history.getOrNull(historyIndex) ?: return
        autoCloseOffsets.clear()
        autoCloseOffsets += entry.autoCloseOffsets
        val matches = if (_uiState.value.findQuery.isNotEmpty()) {
            findRanges(entry.draft.text, _uiState.value.findQuery)
        } else {
            emptyList()
        }
        _uiState.update {
            it.copy(
                draft = entry.draft,
                selectionStart = entry.selectionStart,
                selectionEnd = entry.selectionEnd,
                wordCount = WritingChapterEditor.wordCount(
                    entry.draft,
                    settingsStore.excludePunctuation.value,
                ),
                canUndo = historyIndex > 0,
                canRedo = historyIndex < history.lastIndex,
                findMatches = matches,
                findIndex = if (matches.isEmpty()) 0 else it.findIndex.coerceIn(0, matches.lastIndex),
            )
        }
        editGeneration++
        scheduleSave()
    }

    fun updateFindQuery(query: String) {
        val text = _uiState.value.draft?.text.orEmpty()
        val matches = findRanges(text, query)
        val first = matches.firstOrNull()
        _uiState.update {
            it.copy(
                findQuery = query,
                findMatches = matches,
                findIndex = 0,
                selectionStart = first?.first ?: it.selectionStart,
                selectionEnd = first?.let { range -> range.last + 1 } ?: it.selectionEnd,
            )
        }
    }

    fun clearFind() {
        _uiState.update {
            it.copy(
                findQuery = "",
                replaceQuery = "",
                findMatches = emptyList(),
                findIndex = 0,
            )
        }
    }

    fun updateReplaceQuery(query: String) {
        _uiState.update { it.copy(replaceQuery = query) }
    }

    fun findNext() {
        _uiState.update { state ->
            if (state.findMatches.isEmpty()) {
                state
            } else {
                val next = (state.findIndex + 1) % state.findMatches.size
                val range = state.findMatches[next]
                state.copy(
                    findIndex = next,
                    selectionStart = range.first,
                    selectionEnd = range.last + 1,
                )
            }
        }
    }

    fun replaceCurrent() {
        val state = _uiState.value
        val draft = state.draft ?: return
        val range = state.findMatches.getOrNull(state.findIndex) ?: return
        val updated = WritingChapterEditor.replaceText(
            draft,
            range.first,
            range.last + 1,
            state.replaceQuery,
        )
        val offsets = WritingPunctuation.adjustOffsetsForRange(
            range.first,
            range.last + 1,
            state.replaceQuery.length,
            autoCloseOffsets,
        )
        autoCloseOffsets.clear()
        autoCloseOffsets += offsets
        applyDraft(
            updated,
            range.first + state.replaceQuery.length,
            range.first + state.replaceQuery.length,
            offsets,
        )
        val matches = findRanges(updated.text, state.findQuery)
        val first = matches.firstOrNull()
        _uiState.update {
            it.copy(
                findMatches = matches,
                findIndex = 0,
                selectionStart = first?.first ?: it.selectionStart,
                selectionEnd = first?.let { match -> match.last + 1 } ?: it.selectionEnd,
            )
        }
    }

    fun replaceAll() {
        val state = _uiState.value
        val draft = state.draft ?: return
        if (state.findQuery.isEmpty() || state.findMatches.isEmpty()) return
        val updated = WritingChapterEditor.updateText(
            draft,
            WritingSearch.replaceAll(draft.text, state.findQuery, state.replaceQuery),
        )
        val offsets = WritingPunctuation.adjustOffsets(draft.text, updated.text, autoCloseOffsets)
        autoCloseOffsets.clear()
        autoCloseOffsets += offsets
        applyDraft(updated, 0, 0, offsets)
        val matches = findRanges(updated.text, state.findQuery)
        val first = matches.firstOrNull()
        _uiState.update {
            it.copy(
                findMatches = matches,
                findIndex = 0,
                selectionStart = first?.first ?: it.selectionStart,
                selectionEnd = first?.let { match -> match.last + 1 } ?: it.selectionEnd,
            )
        }
    }

    fun requestPreview() {
        viewModelScope.launch {
            if (!flush()) return@launch
            val document = baseDocument ?: return@launch
            val state = _uiState.value
            val chapterId = state.chapterId ?: return@launch
            val chapter = document.document.chapters.firstOrNull { it.chapterId == chapterId }
                ?: return@launch
            val offset = (chapter.startOffset + state.selectionStart)
                .coerceIn(0, document.text.length)
            _uiState.update {
                it.copy(previewRequest = WritingPreviewRequest(document.book.bookId, offset))
            }
        }
    }

    fun setShowFormatBar(visible: Boolean) {
        preferences.edit().putBoolean(KEY_SHOW_FORMAT_BAR, visible).apply()
        _uiState.update { it.copy(showFormatBar = visible) }
    }

    fun setShowQuickBar(visible: Boolean) {
        preferences.edit().putBoolean(KEY_SHOW_QUICK_BAR, visible).apply()
        _uiState.update { it.copy(showQuickBar = visible) }
    }

    fun setAutoPairEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_AUTO_PAIR, enabled).apply()
        autoCloseOffsets.clear()
        _uiState.update { it.copy(autoPairEnabled = enabled) }
    }

    fun setJumpToEndOnEnter(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_JUMP_TO_END_ON_ENTER, enabled).apply()
        _uiState.update { it.copy(jumpToEndOnEnter = enabled) }
    }

    fun addPunctuation(value: String) {
        val normalized = value.trim()
        if (normalized.isEmpty()) return
        val current = _uiState.value.punctuation
        if (current.contains(normalized)) return
        val updated = current + normalized
        savePunctuation(updated)
        _uiState.update { it.copy(punctuation = updated) }
    }

    fun removePunctuation(index: Int) {
        val current = _uiState.value.punctuation
        if (index !in current.indices) return
        val updated = current.toMutableList().apply { removeAt(index) }
        savePunctuation(updated)
        _uiState.update { it.copy(punctuation = updated) }
    }

    fun movePunctuation(index: Int, delta: Int) {
        val current = _uiState.value.punctuation
        val target = index + delta
        if (index !in current.indices || target !in current.indices) return
        val updated = current.toMutableList()
        val item = updated.removeAt(index)
        updated.add(target, item)
        savePunctuation(updated)
        _uiState.update { it.copy(punctuation = updated) }
    }

    fun resetPunctuation() {
        val updated = WritingPunctuation.DEFAULT_PUNCTUATION.toList()
        savePunctuation(updated)
        _uiState.update { it.copy(punctuation = updated) }
    }

    private fun loadPunctuation(): List<String> {
        val raw = preferences.getString(KEY_PUNCTUATION, null)
            ?: return WritingPunctuation.DEFAULT_PUNCTUATION.toList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index -> array.getString(index) }
                .filter { it.isNotBlank() }
                .distinct()
        }.getOrDefault(WritingPunctuation.DEFAULT_PUNCTUATION.toList())
    }

    private fun savePunctuation(values: List<String>) {
        preferences.edit()
            .putString(KEY_PUNCTUATION, JSONArray(values).toString())
            .apply()
    }

    fun retrySave() {
        viewModelScope.launch { flush() }
    }

    fun consumePreviewRequest() {
        _uiState.update { it.copy(previewRequest = null) }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    /** 页面切后台时在 ViewModel 作用域内刷盘，避免受 Composition 销毁影响。 */
    fun flushOnStop() {
        if (!_uiState.value.visible || closing) return
        viewModelScope.launch {
            flush()
        }
    }

    /** 保存并返回详情；失败时保持编辑器打开。 */
    fun close() {
        if (closing || !_uiState.value.visible) return
        closing = true
        viewModelScope.launch {
            try {
                if (flush()) closeEditorInternal()
            } finally {
                closing = false
            }
        }
    }

    private fun closeEditorInternal() {
        debounceJob?.cancel()
        debounceJob = null
        baseDocument = null
        pendingImages.values.forEach { imageImportService.discard(it) }
        pendingImages.clear()
        history.clear()
        historyIndex = -1
        _uiState.update {
            WritingEditorUiState(
                visible = false,
                bookId = it.bookId,
                chapterId = it.chapterId,
                showFormatBar = it.showFormatBar,
                showQuickBar = it.showQuickBar,
                autoPairEnabled = it.autoPairEnabled,
                jumpToEndOnEnter = it.jumpToEndOnEnter,
                punctuation = it.punctuation,
            )
        }
    }

    /** 等待当前草稿提交；失败返回 false，不清空草稿。 */
    suspend fun flush(): Boolean {
        debounceJob?.cancel()
        debounceJob = null
        return savePending()
    }

    private suspend fun savePending(): Boolean {
        var attempts = 0
        while (attempts++ < 4) {
            val state = _uiState.value
            val draft = state.draft ?: return true
            val generation = editGeneration
            if (!saveNow(draft, state)) return false
            if (generation == editGeneration) return true
        }
        return false
    }

    private fun scheduleSave() {
        debounceJob?.cancel()
        debounceJob = viewModelScope.launch {
            delay(AUTOSAVE_DELAY_MS)
            debounceJob = null
            savePending()
        }
    }

    private suspend fun saveNow(
        draft: WritingChapterDraft,
        state: WritingEditorUiState,
    ): Boolean = saveMutex.withLock {
        val base = baseDocument ?: return@withLock false
        val bookId = state.bookId ?: return@withLock false
        val beforeCount = WritingTextStats.totalCount(
            base,
            settingsStore.excludePunctuation.value,
        )
        _uiState.update { it.copy(saveStatus = EditorSaveStatus.SAVING) }
        val pendingSnapshot = pendingImages.toMap()
        val workingBase = if (pendingSnapshot.isEmpty()) {
            base
        } else {
            base.copy(
                document = base.document.copy(
                    resources = (base.document.resources + pendingSnapshot.values.map {
                        it.resource
                    }).distinctBy { it.resourceId },
                ),
            )
        }
        val updated = runCatching {
            WritingChapterEditor.toDocument(workingBase, draft)
        }.getOrElse { error ->
            _uiState.update {
                it.copy(
                    saveStatus = EditorSaveStatus.FAILED,
                    message = error.message ?: "内容格式无效，未保存",
                )
            }
            return@withLock false
        }
        val result = if (pendingSnapshot.isEmpty()) {
            documentService.saveChecked(
                updated,
                expectedContentHash = base.book.contentHash,
            )
        } else {
            documentService.saveCheckedWithResources(
                document = updated,
                expectedContentHash = base.book.contentHash,
                newResources = pendingSnapshot.values.map {
                    ExtractedResource(it.resource, it.bytes)
                },
            )
        }
        when (result) {
            is WritingSaveResult.Saved -> {
                baseDocument = result.document
                runCatching {
                    withContext(Dispatchers.IO) {
                        historyRepository.recordSave(
                            bookId = bookId,
                            beforeCount = beforeCount,
                            afterCount = WritingTextStats.totalCount(
                                result.document,
                                settingsStore.excludePunctuation.value,
                            ),
                        )
                    }
                }
                pendingSnapshot.keys.forEach { resourceId ->
                    pendingImages.remove(resourceId)?.let { imageImportService.discard(it) }
                }
                val currentDraft = _uiState.value.draft ?: draft
                val savedPaths = resolveImagePaths(result.document, currentDraft)
                val stagingPaths = pendingImages.mapNotNull { (id, image) ->
                    image.stagingFile.takeIf { it.isFile }?.let { id to it.absolutePath }
                }.toMap()
                val chapter = result.document.document.chapters.firstOrNull {
                    it.chapterId == draft.chapterId
                }
                _uiState.update {
                    val resolvedTitle = chapter?.title ?: it.chapterTitle
                    it.copy(
                        bookTitle = result.document.book.title,
                        chapterTitle = resolvedTitle,
                        openTabs = WritingEditorTabs.updateTitle(
                            it.openTabs,
                            draft.chapterId,
                            resolvedTitle,
                        ),
                        catalogDetail = it.catalogDetail?.copy(document = result.document),
                        saveStatus = if (currentDraft == draft) {
                            EditorSaveStatus.SAVED
                        } else {
                            EditorSaveStatus.SAVING
                        },
                        canUndo = historyIndex > 0,
                        canRedo = historyIndex < history.lastIndex,
                        imagePaths = savedPaths + stagingPaths,
                    )
                }
                if (currentDraft != draft) scheduleSave()
                true
            }

            is WritingSaveResult.Conflict -> {
                _uiState.update {
                    it.copy(
                        saveStatus = EditorSaveStatus.FAILED,
                        message = "内容已被其他版本更新；当前草稿仍保留，请重试。",
                    )
                }
                false
            }

            is WritingSaveResult.Failed -> {
                _uiState.update {
                    it.copy(
                        saveStatus = EditorSaveStatus.FAILED,
                        message = result.cause?.message ?: "保存失败，请重试",
                    )
                }
                false
            }
        }
    }

    private fun applyDraft(
        draft: WritingChapterDraft,
        selectionStart: Int,
        selectionEnd: Int,
        autoOffsets: Set<Int>? = null,
    ) {
        val nextOffsets = autoOffsets ?: autoCloseOffsets.toSet()
        autoCloseOffsets.clear()
        autoCloseOffsets += nextOffsets
        pushHistory(draft, selectionStart, selectionEnd)
        val normalized = draft.normalized()
        val refreshedMatches = if (_uiState.value.findQuery.isNotEmpty()) {
            findRanges(normalized.text, _uiState.value.findQuery)
        } else {
            emptyList()
        }
        _uiState.update {
            it.copy(
                draft = normalized,
                selectionStart = selectionStart.coerceIn(0, normalized.text.length),
                selectionEnd = selectionEnd.coerceIn(0, normalized.text.length),
                wordCount = WritingChapterEditor.wordCount(
                    normalized,
                    settingsStore.excludePunctuation.value,
                ),
                canUndo = historyIndex > 0,
                canRedo = historyIndex < history.lastIndex,
                saveStatus = EditorSaveStatus.SAVING,
                message = null,
                findMatches = refreshedMatches,
                findIndex = if (refreshedMatches.isEmpty()) 0 else it.findIndex.coerceIn(
                    0,
                    refreshedMatches.lastIndex,
                ),
            )
        }
        editGeneration++
        scheduleSave()
    }

    private fun pushHistory(
        draft: WritingChapterDraft,
        selectionStart: Int,
        selectionEnd: Int,
    ) {
        if (historyIndex >= 0 && history.getOrNull(historyIndex)?.draft == draft) return
        if (historyIndex < history.lastIndex) {
            history = history.subList(0, historyIndex + 1).toMutableList()
        }
        history += HistoryEntry(
            draft = draft,
            selectionStart = selectionStart,
            selectionEnd = selectionEnd,
            autoCloseOffsets = autoCloseOffsets.toSet(),
        )
        if (history.size > MAX_HISTORY) {
            history.removeAt(0)
        }
        historyIndex = history.lastIndex
    }

    private fun findRanges(text: String, query: String): List<IntRange> =
        WritingSearch.matches(text, query)

    private companion object {
        const val AUTOSAVE_DELAY_MS = 700L
        const val MAX_HISTORY = 100
        const val EDITOR_PREFERENCES = "writing_editor"
        const val KEY_SHOW_FORMAT_BAR = "show_format_bar"
        const val KEY_SHOW_QUICK_BAR = "show_quick_bar"
        const val KEY_AUTO_PAIR = "auto_pair_punctuation"
        const val KEY_JUMP_TO_END_ON_ENTER = "jump_to_end_on_enter"
        const val KEY_PUNCTUATION = "quick_punctuation"
    }
}
