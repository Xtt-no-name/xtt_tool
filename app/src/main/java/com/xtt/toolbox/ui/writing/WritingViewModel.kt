package com.xtt.toolbox.ui.writing

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.xtt.toolbox.data.AppContainerProvider
import com.xtt.toolbox.data.importing.WritingImageCropSource
import com.xtt.toolbox.data.importing.recycleLater
import com.xtt.toolbox.data.model.ChapterSection
import com.xtt.toolbox.domain.writing.WritingDetail
import com.xtt.toolbox.domain.writing.WritingDocumentConflictException
import com.xtt.toolbox.domain.writing.WritingImageCropRect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class WritingUiState(
    val detail: WritingDetail? = null,
    val loading: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null,
    val pendingChapterId: String? = null,
    val coverCropSource: WritingImageCropSource? = null,
    val coverCropBusy: Boolean = false,
)

class WritingViewModel(application: Application) : AndroidViewModel(application) {
    private val container = AppContainerProvider.get(application)
    private val catalog = container.writingCatalogService
    private val library = container.writingLibraryService
    private val importService = container.writingImportService
    private val imageImportService = container.writingImageImportService
    private val coverService = container.writingCoverService
    private val repository = container.repository
    private val contentResolver = application.contentResolver
    private val relatedInitPrefs = application.getSharedPreferences(
        PREFS_RELATED_INIT,
        Context.MODE_PRIVATE,
    )

    private val _uiState = MutableStateFlow(WritingUiState())
    val uiState: StateFlow<WritingUiState> = _uiState.asStateFlow()
    private val operationMutex = Mutex()
    private var detailSessionVersion = 0L

    fun open(bookId: String) {
        val session = ++detailSessionVersion
        runOperation {
            val loaded = catalog.load(bookId).getOrThrow()
            val detail = ensureRelatedInitialized(loaded)
            if (session != detailSessionVersion) return@runOperation
            _uiState.update { it.copy(detail = detail, loading = false) }
            // 写作书架与阅读书架共用 lastOpenedAt 的历史活动排序。
            repository.touchLastOpenedAt(bookId).onFailure { error ->
                if (session == detailSessionVersion) {
                    _uiState.update {
                        it.copy(message = error.message ?: "最近打开时间保存失败")
                    }
                }
            }
        }
    }

    fun closeDetail() {
        detailSessionVersion++
        val crop = _uiState.value.coverCropSource
        _uiState.value = WritingUiState()
        crop.recycleLater(viewModelScope)
    }

    fun createBlank(title: String) {
        val session = ++detailSessionVersion
        runOperation(busy = true) {
            val created = catalog.createBlank(title).getOrThrow()
            val detail = ensureRelatedInitialized(created)
            if (session != detailSessionVersion) return@runOperation
            _uiState.update { it.copy(detail = detail) }
        }
    }

    fun importExternal(uri: Uri) {
        val session = ++detailSessionVersion
        runOperation(busy = true) {
            val imported = importService.import(uri.toString()).getOrThrow()
            val detail = ensureRelatedInitialized(imported)
            if (session != detailSessionVersion) return@runOperation
            _uiState.update {
                it.copy(detail = detail, message = "导入完成：${detail.book.title}")
            }
        }
    }

    fun moveFromReading(bookId: String) {
        val session = ++detailSessionVersion
        runOperation(busy = true) {
            val moved = library.moveToWriting(bookId).getOrThrow()
            val detail = ensureRelatedInitialized(moved)
            if (session != detailSessionVersion) return@runOperation
            _uiState.update {
                it.copy(detail = detail, message = "已转入写作书架")
            }
        }
    }

    fun copyFromReading(bookId: String) {
        val session = ++detailSessionVersion
        runOperation(busy = true) {
            val copied = library.copyToWriting(bookId).getOrThrow()
            val detail = ensureRelatedInitialized(copied)
            if (session != detailSessionVersion) return@runOperation
            _uiState.update {
                it.copy(detail = detail, message = "已创建可编辑副本")
            }
        }
    }

    fun createVolume(title: String) {
        withDetail { detail ->
            catalog.createVolume(detail.book.bookId, title)
        }
    }

    fun renameVolume(volumeId: String, title: String) {
        withDetail {
            catalog.renameVolume(volumeId, title)
        }
    }

    fun deleteVolume(volumeId: String) {
        withDetail {
            catalog.deleteVolume(volumeId)
        }
    }

    fun addChapter(
        title: String,
        volumeId: String?,
        section: ChapterSection = ChapterSection.BODY,
    ) {
        val session = detailSessionVersion
        if (_uiState.value.detail == null) return
        runOperation(busy = true) {
            operationMutex.withLock {
                if (session != detailSessionVersion) return@withLock
                val currentDetail = _uiState.value.detail ?: return@withLock
                val existingIds = currentDetail.document.document.chapters
                    .map { it.chapterId }
                    .toSet()
                val updated = catalog.addChapter(
                    bookId = currentDetail.book.bookId,
                    title = title,
                    volumeId = volumeId,
                    section = section,
                ).getOrThrow()
                if (session != detailSessionVersion) return@withLock
                val newChapterId = updated.document.document.chapters
                    .firstOrNull { it.chapterId !in existingIds }
                    ?.chapterId
                _uiState.update {
                    it.copy(detail = updated, pendingChapterId = newChapterId)
                }
            }
        }
    }

    fun consumePendingChapter() {
        _uiState.update { it.copy(pendingChapterId = null) }
    }

    fun renameChapter(chapterId: String, title: String) {
        withDetail { detail ->
            catalog.renameChapter(detail.book.bookId, chapterId, title)
        }
    }

    fun deleteChapter(chapterId: String) {
        withDetail { detail ->
            catalog.deleteChapter(detail.book.bookId, chapterId)
        }
    }

    fun moveChapter(chapterId: String, volumeId: String?) {
        withDetail { detail ->
            catalog.moveChapter(detail.book.bookId, chapterId, volumeId)
        }
    }

    fun moveChapterUp(chapterId: String) {
        withDetail { detail ->
            catalog.moveChapterUp(detail.book.bookId, chapterId)
        }
    }

    fun moveChapterDown(chapterId: String) {
        withDetail { detail ->
            catalog.moveChapterDown(detail.book.bookId, chapterId)
        }
    }

    fun renameBook(title: String) {
        withDetail { detail ->
            catalog.renameBook(detail.book.bookId, title)
        }
    }

    /** 复用统一源图加载逻辑准备封面裁剪，完整展示原图并纠正 EXIF 方向。 */
    fun prepareCoverCrop(uri: String) {
        if (_uiState.value.detail == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(coverCropBusy = true, message = null) }
            imageImportService.loadCropSource(uri).fold(
                onSuccess = { source ->
                    val previous = _uiState.value.coverCropSource
                    _uiState.update {
                        it.copy(coverCropSource = source, coverCropBusy = false)
                    }
                    previous?.takeIf { it !== source }.recycleLater(viewModelScope)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            coverCropBusy = false,
                            message = error.message ?: "封面图片读取失败",
                        )
                    }
                },
            )
        }
    }

    fun cancelCoverCrop() {
        val source = _uiState.value.coverCropSource
        _uiState.update { it.copy(coverCropSource = null, coverCropBusy = false) }
        source.recycleLater(viewModelScope)
    }

    fun confirmCoverCrop(rect: WritingImageCropRect) {
        val state = _uiState.value
        if (state.coverCropBusy) return
        val source = state.coverCropSource ?: return
        val bookId = state.detail?.book?.bookId ?: return
        val session = detailSessionVersion
        viewModelScope.launch {
            _uiState.update { it.copy(coverCropBusy = true) }
            val bytes = runCatching {
                withContext(Dispatchers.Default) {
                    imageImportService.cropToJpegBytes(source, rect, maxOutputEdge = 1600)
                }
            }.getOrElse { error ->
                _uiState.update {
                    it.copy(
                        coverCropBusy = false,
                        message = error.message ?: "封面裁剪失败",
                    )
                }
                return@launch
            }
            try {
                operationMutex.withLock {
                    if (session != detailSessionVersion) return@withLock
                    val detail = coverService.setCover(bookId, bytes).getOrThrow()
                    if (session != detailSessionVersion) return@withLock
                    _uiState.update {
                        it.copy(
                            detail = detail,
                            coverCropSource = null,
                            coverCropBusy = false,
                            message = "封面已更新",
                        )
                    }
                    source.recycleLater(viewModelScope)
                }
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        coverCropBusy = false,
                        message = error.message ?: "封面保存失败",
                    )
                }
            }
        }
    }

    override fun onCleared() {
        _uiState.value.coverCropSource?.recycle()
        super.onCleared()
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun withDetail(operation: suspend (WritingDetail) -> Result<WritingDetail>) {
        val session = detailSessionVersion
        if (_uiState.value.detail == null) return
        runOperation(busy = true) {
            operationMutex.withLock {
                if (session != detailSessionVersion) return@withLock
                val latestDetail = _uiState.value.detail ?: return@withLock
                val updated = operation(latestDetail).getOrThrow()
                if (session != detailSessionVersion) return@withLock
                _uiState.update { it.copy(detail = updated) }
            }
        }
    }

    private fun runOperation(
        busy: Boolean = false,
        operation: suspend () -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = !busy && it.detail == null, busy = busy) }
            try {
                operation()
            } catch (error: Throwable) {
                val message = when {
                    error is WritingDocumentConflictException -> error.message
                    else -> error.message ?: "操作失败"
                }
                _uiState.update { it.copy(message = message) }
            } finally {
                _uiState.update { it.copy(loading = false, busy = false) }
            }
        }
    }

    /**
     * 每部作品仅在首次检测到无「作品相关」章节时自动补齐默认 4 项，
     * 初始化后写入标记，用户主动删除全部相关章节时不会反复重建。
     */
    private suspend fun ensureRelatedInitialized(detail: WritingDetail): WritingDetail {
        val bookId = detail.book.bookId
        val key = "$KEY_PREFIX_INITIALIZED$bookId"
        if (relatedInitPrefs.getBoolean(key, false)) return detail
        if (detail.relatedChapters.isNotEmpty()) {
            relatedInitPrefs.edit().putBoolean(key, true).apply()
            return detail
        }
        val initialized = catalog.ensureDefaultRelatedChapters(bookId).getOrElse { return detail }
        relatedInitPrefs.edit().putBoolean(key, true).apply()
        return initialized
    }

    private companion object {
        const val PREFS_RELATED_INIT = "writing_related_init"
        const val KEY_PREFIX_INITIALIZED = "initialized_"
    }
}
