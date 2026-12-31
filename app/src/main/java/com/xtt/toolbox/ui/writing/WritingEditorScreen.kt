package com.xtt.toolbox.ui.writing

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.xtt.toolbox.data.model.ChapterSection
import com.xtt.toolbox.domain.content.BookBlockType
import com.xtt.toolbox.domain.writing.WritingChapterDraft
import com.xtt.toolbox.domain.writing.WritingEditorTab
import com.xtt.toolbox.ui.components.AppActionMenu
import com.xtt.toolbox.ui.components.AppActionMenuItem
import com.xtt.toolbox.ui.components.BackArrowIcon
import com.xtt.toolbox.ui.components.BoldIcon
import com.xtt.toolbox.ui.components.BookIcon
import com.xtt.toolbox.ui.components.CatalogPageIcon
import com.xtt.toolbox.ui.components.ChevronDownIcon
import com.xtt.toolbox.ui.components.CloseIcon
import com.xtt.toolbox.ui.components.DragHandleIcon
import com.xtt.toolbox.ui.components.GearIcon
import com.xtt.toolbox.ui.components.HeadingIcon
import com.xtt.toolbox.ui.components.ImageCropDialog
import com.xtt.toolbox.ui.components.ImageCropPreset
import com.xtt.toolbox.ui.components.ImageIcon
import com.xtt.toolbox.ui.components.ItalicIcon
import com.xtt.toolbox.ui.components.MoreVertIcon
import com.xtt.toolbox.ui.components.QuoteIcon
import com.xtt.toolbox.ui.components.RedoIcon
import com.xtt.toolbox.ui.components.SearchIcon
import com.xtt.toolbox.ui.components.SmartFormatIcon
import com.xtt.toolbox.ui.components.TextLinesIcon
import com.xtt.toolbox.ui.components.UndoIcon
import com.xtt.toolbox.ui.theme.isModern
import com.xtt.toolbox.ui.theme.xttDesign
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WritingEditorScreen(
    state: WritingEditorUiState,
    callbacks: WritingEditorCallbacks,
    modifier: Modifier = Modifier,
) {
    val onTextChange = callbacks.onTextChange
    // 图片分片需要把“位于图片上方”的偏置传给领域层；未接线时回退到普通回调。
    val onTextChangeWithBias: (String, Int, Int, Boolean, Boolean) -> Unit =
        callbacks.onTextChangeWithBias ?: { text, start, end, isComposing, _ ->
            onTextChange(text, start, end, isComposing)
        }
    val onTitleChange = callbacks.onTitleChange
    val onBack = callbacks.onBack
    val onPreview = callbacks.onPreview
    val onPickImage = callbacks.onPickImage
    val onRetrySave = callbacks.onRetrySave
    val onShowFormatBarChange = callbacks.onShowFormatBarChange
    val onShowQuickBarChange = callbacks.onShowQuickBarChange
    val onAutoPairChange = callbacks.onAutoPairChange
    val excludePunctuation = callbacks.excludePunctuation
    val onExcludePunctuationChange = callbacks.onExcludePunctuationChange
    val onInsertPunctuation = callbacks.onInsertPunctuation
    val onDeleteImage = callbacks.onDeleteImage
    val onConsumeInsertedImageFocus = callbacks.onConsumeInsertedImageFocus
    val onCancelImageCrop = callbacks.onCancelImageCrop
    val onConfirmImageCrop = callbacks.onConfirmImageCrop
    val onAddPunctuation = callbacks.onAddPunctuation
    val onRemovePunctuation = callbacks.onRemovePunctuation
    val onMovePunctuation = callbacks.onMovePunctuation
    val onResetPunctuation = callbacks.onResetPunctuation
    val onUndo = callbacks.onUndo
    val onRedo = callbacks.onRedo
    val onBold = callbacks.onBold
    val onItalic = callbacks.onItalic
    val onHeading = callbacks.onHeading
    val onQuote = callbacks.onQuote
    val onParagraph = callbacks.onParagraph
    val onSmartFormat = callbacks.onSmartFormat
    val onFindQuery = callbacks.onFindQuery
    val onReplaceQuery = callbacks.onReplaceQuery
    val onFindNext = callbacks.onFindNext
    val onReplaceCurrent = callbacks.onReplaceCurrent
    val onReplaceAll = callbacks.onReplaceAll
    val onClearFind = callbacks.onClearFind
    var showCatalog by remember { mutableStateOf(false) }
    var showFindReplace by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showTabsPopup by remember { mutableStateOf(false) }
    var overlayWasOpen by remember { mutableStateOf(false) }
    var selectedImageId by remember { mutableStateOf<String?>(null) }
    var titleEditing by remember { mutableStateOf(false) }
    val editorScroll = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }
    val editorFocus = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    val draft = state.draft
    val titleLineEnd = draft?.text?.indexOf('\n') ?: -1
    val hasTitleLine = draft != null &&
        draft.lineTypes.firstOrNull() == BookBlockType.HEADING &&
        titleLineEnd >= 0
    val titleText = if (hasTitleLine) {
        draft.text.substring(0, titleLineEnd)
    } else {
        state.chapterTitle
    }
    val bodyStart = if (hasTitleLine) titleLineEnd + 1 else 0
    val bodyText = draft?.text?.substring(bodyStart).orEmpty()
    val bodyLineStart = draft?.text?.substring(0, bodyStart)?.count { it == '\n' } ?: 0
    val bodyLineTypes = draft?.lineTypes?.drop(bodyLineStart)?.take(
        if (bodyText.isEmpty()) 1 else bodyText.count { it == '\n' } + 1,
    ).orEmpty()
    val bodySpans = draft?.spans?.mapNotNull { span ->
        val start = span.start - bodyStart
        val end = span.end - bodyStart
        if (end <= 0 || start >= bodyText.length) null else span.copy(
            start = start.coerceAtLeast(0),
            end = end.coerceAtMost(bodyText.length),
        )
    }.orEmpty()
    val bodyDraft = draft?.copy(
        text = bodyText,
        lineTypes = bodyLineTypes,
        spans = bodySpans,
    )
    val bodySelectionStart = (state.selectionStart - bodyStart).coerceIn(0, bodyText.length)
    val bodySelectionEnd = (state.selectionEnd - bodyStart).coerceIn(0, bodyText.length)
    val textFieldValue = remember(bodyText, bodySelectionStart, bodySelectionEnd) {
        TextFieldValue(
            text = bodyText,
            selection = TextRange(bodySelectionStart, bodySelectionEnd),
        )
    }
    val bodyMatches = remember(state.findMatches, bodyStart, bodyText.length) {
        state.findMatches.mapNotNull { range ->
            if (range.first < bodyStart || range.last >= bodyStart + bodyText.length) {
                null
            } else {
                (range.first - bodyStart)..(range.last - bodyStart)
            }
        }
    }
    val currentGlobalMatch = state.findMatches.getOrNull(state.findIndex)
    val titleMatches = if (hasTitleLine) {
        state.findMatches.filter { it.last < titleText.length }
    } else {
        emptyList()
    }
    val titleCurrentMatchIndex = titleMatches.indexOfFirst {
        currentGlobalMatch != null &&
            it.first == currentGlobalMatch.first &&
            it.last == currentGlobalMatch.last
    }
    val bodyCurrentMatchIndex = currentGlobalMatch?.let { range ->
        bodyMatches.indexOfFirst {
            it.first == range.first - bodyStart && it.last == range.last - bodyStart
        }
    } ?: -1
    val quoteColor = MaterialTheme.colorScheme.onSurfaceVariant
    val matchColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.62f)
    val currentMatchColor = MaterialTheme.colorScheme.primaryContainer
    val transformation = remember(
        bodyDraft,
        quoteColor,
        matchColor,
        currentMatchColor,
        bodyMatches,
        bodyCurrentMatchIndex,
    ) {
        bodyDraft?.let {
            WritingEditorVisualTransformation(
                draft = it,
                quoteColor = quoteColor,
                matchColor = matchColor,
                currentMatchColor = currentMatchColor,
                findMatches = bodyMatches,
                currentMatchIndex = bodyCurrentMatchIndex,
            )
        }
    }
    var textLayoutResult by remember(state.chapterId, state.loading) {
        mutableStateOf<TextLayoutResult?>(null)
    }
    var editorBodyHeight by remember { mutableStateOf(0) }
    var textFieldTop by remember { mutableStateOf(0f) }
    val cursorMarginPx = with(density) { 24.dp.toPx() }

    // BasicTextField 自身不负责滚动外层 verticalScroll；根据光标矩形主动把光标带入可见区。
    LaunchedEffect(
        state.selectionStart,
        state.selectionEnd,
        textLayoutResult,
        editorBodyHeight,
        textFieldTop,
    ) {
        // 图片模式由 ImageChapterEditorBody 按每个文本片段的实际布局自动滚动；
        // 这里不能复用普通文本分支的 TextLayoutResult，否则图片上方会使用旧坐标。
        if (state.draft?.images?.isNotEmpty() == true) return@LaunchedEffect
        if (state.selectionStart < bodyStart || editorBodyHeight <= 0) return@LaunchedEffect
        val layout = textLayoutResult ?: return@LaunchedEffect
        val localOffset = (state.selectionStart - bodyStart)
            .coerceIn(0, layout.layoutInput.text.length)
        val cursor = runCatching { layout.getCursorRect(localOffset) }.getOrNull()
            ?: return@LaunchedEffect
        val contentTop = textFieldTop + cursor.top
        val contentBottom = textFieldTop + cursor.bottom
        val visibleTop = editorScroll.value
        val visibleBottom = visibleTop + editorBodyHeight
        val target = when {
            contentBottom > visibleBottom - cursorMarginPx ->
                contentBottom - editorBodyHeight + cursorMarginPx
            contentTop < visibleTop + cursorMarginPx -> contentTop - cursorMarginPx
            else -> return@LaunchedEffect
        }
        editorScroll.scrollTo(target.toInt().coerceIn(0, editorScroll.maxValue))
    }

    LaunchedEffect(
        showFindReplace,
        state.findIndex,
        state.findMatches,
        state.selectionStart,
        textLayoutResult,
        editorBodyHeight,
        state.draft?.text,
        bodyStart,
    ) {
        if (!showFindReplace || state.findQuery.isEmpty()) return@LaunchedEffect
        val layout = textLayoutResult ?: return@LaunchedEffect
        val offset = (state.selectionStart - bodyStart)
            .coerceIn(0, layout.layoutInput.text.length)
        val box = runCatching {
            layout.getBoundingBox(offset)
        }.getOrNull() ?: return@LaunchedEffect
        if (editorBodyHeight <= 0) return@LaunchedEffect
        val target = (box.top + 16f - editorBodyHeight / 3f)
            .toInt()
            .coerceIn(0, editorScroll.maxValue)
        editorScroll.animateScrollTo(target)
    }

    LaunchedEffect(showCatalog, showSettings, showFindReplace) {
        if (showCatalog || showSettings || showFindReplace) {
            overlayWasOpen = true
        } else if (overlayWasOpen) {
            overlayWasOpen = false
            delay(60)
            editorFocus.requestFocus()
            keyboardController?.show()
        }
    }

    LaunchedEffect(state.chapterId, state.loading) {
        selectedImageId = null
        titleEditing = false
        if (!state.loading) {
            if (state.jumpToEndOnEnter) {
                // 等待首帧完成测量与布局，确保 maxValue 反映当前章节的真实高度。
                withFrameNanos { }
                val maxScroll = editorScroll.maxValue
                if (maxScroll < Int.MAX_VALUE) {
                    editorScroll.scrollTo(maxScroll)
                }
            } else {
                editorScroll.scrollTo(0)
            }
        }
    }
    LaunchedEffect(state.draft?.images) {
        val images = state.draft?.images.orEmpty()
        if (selectedImageId != null && images.none { it.blockId == selectedImageId }) {
            selectedImageId = null
        }
    }
    LaunchedEffect(state.chapterId, state.loading, state.draft?.images?.size) {
        if (!state.loading && state.draft != null && state.draft.images.isEmpty()) {
            withFrameNanos { }
            focusManager.clearFocus(force = true)
            editorFocus.requestFocus()
        }
    }

    fun openCatalog() {
        showTabsPopup = false
        selectedImageId = null
        titleEditing = false
        focusManager.clearFocus()
        keyboardController?.hide()
        callbacks.onRefreshCatalog()
        showCatalog = true
    }

    fun openSettings() {
        showTabsPopup = false
        showSettings = true
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    fun keepEditorFocus() {
        editorFocus.requestFocus()
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().imePadding()) {
            WritingEditorTopBar(
                wordCount = state.wordCount,
                canUndo = state.canUndo,
                canRedo = state.canRedo,
                onBack = onBack,
                onPreview = {
                    showTabsPopup = false
                    selectedImageId = null
                    titleEditing = false
                    onPreview()
                },
                onSmartFormat = {
                    selectedImageId = null
                    titleEditing = false
                    onSmartFormat()
                    keepEditorFocus()
                },
                onUndo = { onUndo(); keepEditorFocus() },
                onRedo = { onRedo(); keepEditorFocus() },
                onCatalog = { openCatalog() },
                onFindReplace = {
                    showTabsPopup = false
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    showFindReplace = true
                },
                onSettings = { openSettings() },
            )
            if (state.openTabs.isNotEmpty()) {
                WritingEditorTabBar(
                    tabs = state.openTabs,
                    activeChapterId = state.chapterId,
                    popupExpanded = showTabsPopup,
                    onTogglePopup = { showTabsPopup = !showTabsPopup },
                    onDismissPopup = { showTabsPopup = false },
                    onSelectTab = { chapterId ->
                        showTabsPopup = false
                        selectedImageId = null
                        titleEditing = false
                        callbacks.onSwitchTab(chapterId)
                    },
                    onCloseTab = { chapterId ->
                        callbacks.onCloseTab(chapterId)
                    },
                    onMoveTab = { fromIndex, toIndex ->
                        callbacks.onMoveTab(fromIndex, toIndex)
                    },
                )
            }
            val chapterTitleContent: @Composable () -> Unit = {
                if (draft != null) {
                    WritingChapterTitleField(
                        title = titleText,
                        selectionStart = if (state.selectionStart in 0..titleText.length) {
                            state.selectionStart
                        } else {
                            0
                        },
                        selectionEnd = if (state.selectionEnd in 0..titleText.length) {
                            state.selectionEnd
                        } else {
                            0
                        },
                        canFocus = titleEditing,
                        onRequestTitleFocus = { titleEditing = true },
                        onClearImageSelection = { selectedImageId = null },
                        findMatches = titleMatches,
                        currentMatchIndex = titleCurrentMatchIndex,
                        matchColor = matchColor,
                        currentMatchColor = currentMatchColor,
                        onTitleChange = { newTitle, selectionStart, selectionEnd ->
                            onTitleChange(newTitle, selectionStart, selectionEnd)
                        },
                    )
                }
            }
            // Title field is part of the same scroll content as the body.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    // 图片分支和纯文本分支共用同一视口高度；不能只在纯文本
                    // 分支测量，否则含图片的章节在键盘弹出或重新打开后
                    // viewportHeight 会保持 0/旧值，自动跟随直接失效。
                    .onSizeChanged { editorBodyHeight = it.height },
            ) {
                if (state.loading || draft == null) {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                } else if (draft.images.isNotEmpty()) {
                    ImageChapterEditorBody(
                        draft = draft,
                        selectionStart = state.selectionStart,
                        selectionEnd = state.selectionEnd,
                        imagePaths = state.imagePaths,
                        findMatches = state.findMatches,
                        currentMatchIndex = state.findIndex,
                        lastInsertedImageId = state.lastInsertedImageId,
                        bodyStart = bodyStart,
                        selectedImageId = selectedImageId,
                        onSelectImage = { selectedImageId = it },
                        onClearImageSelection = { selectedImageId = null },
                        onTextChange = onTextChangeWithBias,
                        onDeleteImage = onDeleteImage,
                        onConsumeInsertedImageFocus = onConsumeInsertedImageFocus,
                        scrollState = editorScroll,
                        viewportHeight = editorBodyHeight,
                        preferTrailingOnEntry = state.jumpToEndOnEnter,
                        header = chapterTitleContent,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(editorScroll)
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                    ) {
                        chapterTitleContent()
                        BasicTextField(
                            value = textFieldValue,
                            onValueChange = { value ->
                                onTextChange(
                                    draft.text.substring(0, bodyStart) + value.text,
                                    bodyStart + value.selection.start,
                                    bodyStart + value.selection.end,
                                    value.composition != null,
                                )
                            },
                            onTextLayout = { textLayoutResult = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { textFieldTop = it.positionInParent().y }
                                .focusRequester(editorFocus),
                            visualTransformation = transformation ?: VisualTransformation.None,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onBackground,
                                lineHeight = 28.sp,
                                // Simple 策略在长段落软换行时会吞掉行首 U+3000，Paragraph 保留真实缩进。
                                lineBreak = LineBreak.Paragraph,
                            ),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(
                                MaterialTheme.colorScheme.primary,
                            ),
                            decorationBox = { inner ->
                                Box {
                                    if (draft.text.isEmpty()) {
                                        Text(
                                            "开始写作…",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodyLarge,
                                        )
                                    }
                                    inner()
                                }
                            },
                        )
                    }
                }
            }

            if (state.saveStatus == EditorSaveStatus.FAILED) {
                SaveFailureBar(onRetrySave = onRetrySave)
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .then(
                        if (!imeVisible) Modifier.navigationBarsPadding() else Modifier,
                    ),
            ) {
                WritingContextBar(
                    bookTitle = state.bookTitle,
                    chapterTitle = state.chapterTitle,
                )
                if (state.showFormatBar) {
                    WritingFormatBar(
                        onBold = { onBold(); keepEditorFocus() },
                        onItalic = { onItalic(); keepEditorFocus() },
                        onHeading = { onHeading(); keepEditorFocus() },
                        onQuote = { onQuote(); keepEditorFocus() },
                        onParagraph = { onParagraph(); keepEditorFocus() },
                    )
                }
                if (state.showQuickBar) {
                    WritingQuickBar(
                        punctuation = state.punctuation,
                        onInsertPunctuation = { value ->
                            onInsertPunctuation(value)
                            keepEditorFocus()
                        },
                        onImage = onPickImage,
                        onSettings = { openSettings() },
                    )
                }
            }
        }

        if (showCatalog) {
            val catalogDetail = state.catalogDetail
            if (catalogDetail != null) {
                val activeSection = catalogDetail.document.document.chapters
                    .firstOrNull { it.chapterId == state.chapterId }
                    ?.section
                    ?: ChapterSection.BODY
                WritingCatalogOverlay(
                    detail = catalogDetail,
                    coverPath = callbacks.coverPath,
                    activeChapterId = state.chapterId,
                    initialSection = activeSection,
                    onBack = { showCatalog = false },
                    onSelectChapter = { chapter ->
                        showCatalog = false
                        callbacks.onSelectCatalogChapter(chapter.chapterId)
                    },
                    onCreateVolume = callbacks.onCreateVolume,
                    onRenameVolume = callbacks.onRenameVolume,
                    onDeleteVolume = callbacks.onDeleteVolume,
                    onCreateChapter = { title, volumeId, section ->
                        callbacks.onCreateChapter(title, volumeId, section) {
                            showCatalog = false
                        }
                    },
                    onRenameChapter = callbacks.onRenameChapter,
                    onDeleteChapter = callbacks.onDeleteChapter,
                    onMoveChapter = callbacks.onMoveChapter,
                    onMoveChapterUp = callbacks.onMoveChapterUp,
                    onMoveChapterDown = callbacks.onMoveChapterDown,
                    excludePunctuation = excludePunctuation,
                )
            }
        }
        if (showSettings) {
            WritingEditorSettingsScreen(
                showFormatBar = state.showFormatBar,
                showQuickBar = state.showQuickBar,
                autoPairEnabled = state.autoPairEnabled,
                jumpToEndOnEnter = state.jumpToEndOnEnter,
                excludePunctuation = excludePunctuation,
                punctuation = state.punctuation,
                onBack = { showSettings = false },
                onShowFormatBarChange = onShowFormatBarChange,
                onShowQuickBarChange = onShowQuickBarChange,
                onAutoPairChange = onAutoPairChange,
                onJumpToEndOnEnterChange = callbacks.onJumpToEndOnEnterChange,
                onExcludePunctuationChange = onExcludePunctuationChange,
                onAddPunctuation = onAddPunctuation,
                onRemovePunctuation = onRemovePunctuation,
                onMovePunctuation = onMovePunctuation,
                onResetPunctuation = onResetPunctuation,
            )
        }

        state.imageCropSource?.let { source ->
            ImageCropDialog(
                source = source,
                preset = ImageCropPreset.WRITING_IMAGE,
                busy = state.imageCropBusy,
                onCancel = onCancelImageCrop,
                onConfirm = onConfirmImageCrop,
            )
        }
    }

    if (showFindReplace) {
        ModalBottomSheet(
            onDismissRequest = {
                showFindReplace = false
                onClearFind()
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            WritingFindPanel(
                state = state,
                onFindQuery = onFindQuery,
                onReplaceQuery = onReplaceQuery,
                onFindNext = onFindNext,
                onReplaceCurrent = onReplaceCurrent,
                onReplaceAll = onReplaceAll,
                onDismiss = {
                    showFindReplace = false
                    onClearFind()
                },
            )
        }
    }

    BackHandler(enabled = showTabsPopup) {
        showTabsPopup = false
    }
    BackHandler(enabled = showCatalog) {
        showCatalog = false
    }
    BackHandler(enabled = showSettings) {
        showSettings = false
    }
}

@Composable
private fun WritingEditorTopBar(
    wordCount: Int,
    canUndo: Boolean,
    canRedo: Boolean,
    onBack: () -> Unit,
    onPreview: () -> Unit,
    onSmartFormat: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onCatalog: () -> Unit,
    onFindReplace: () -> Unit,
    onSettings: () -> Unit,
) {
    var moreExpanded by remember { mutableStateOf(false) }
    val design = MaterialTheme.xttDesign
    Surface(
        color = if (design.isModern) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.background
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .semantics { contentDescription = "返回" },
            ) { BackArrowIcon() }
            Spacer(Modifier.weight(1f))
            Text(
                text = "${wordCount}字",
                modifier = Modifier.padding(end = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            IconButton(
                onClick = onPreview,
                modifier = Modifier
                    .size(38.dp)
                    .semantics { contentDescription = "阅读预览" },
            ) { BookIcon(Modifier.size(19.dp)) }
            IconButton(
                onClick = onSmartFormat,
                modifier = Modifier
                    .size(38.dp)
                    .semantics { contentDescription = "智能排版" },
            ) { SmartFormatIcon(Modifier.size(19.dp)) }
            IconButton(
                onClick = onUndo,
                enabled = canUndo,
                modifier = Modifier
                    .size(38.dp)
                    .semantics { contentDescription = "撤销" },
            ) { UndoIcon(Modifier.size(19.dp)) }
            IconButton(
                onClick = onRedo,
                enabled = canRedo,
                modifier = Modifier
                    .size(38.dp)
                    .semantics { contentDescription = "重做" },
            ) { RedoIcon(Modifier.size(19.dp)) }
            IconButton(
                onClick = onCatalog,
                modifier = Modifier
                    .size(38.dp)
                    .semantics { contentDescription = "目录" },
            ) { CatalogPageIcon(Modifier.size(19.dp)) }
            Box {
                IconButton(
                    onClick = { moreExpanded = true },
                    modifier = Modifier
                        .size(38.dp)
                        .semantics { contentDescription = "更多工具" },
                ) { MoreVertIcon(Modifier.size(19.dp)) }
                AppActionMenu(
                    expanded = moreExpanded,
                    onDismissRequest = { moreExpanded = false },
                ) {
                    AppActionMenuItem(
                        text = "查找与替换",
                        icon = { SearchIcon(Modifier.size(18.dp)) },
                        onClick = {
                            moreExpanded = false
                            onFindReplace()
                        },
                    )
                    AppActionMenuItem(
                        text = "编辑器设置",
                        icon = { GearIcon(Modifier.size(18.dp)) },
                        onClick = {
                            moreExpanded = false
                            onSettings()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun WritingEditorTabBar(
    tabs: List<WritingEditorTab>,
    activeChapterId: String?,
    popupExpanded: Boolean,
    onTogglePopup: () -> Unit,
    onDismissPopup: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onMoveTab: (Int, Int) -> Unit,
) {
    val listState = rememberLazyListState()
    val activeIndex = tabs.indexOfFirst { it.chapterId == activeChapterId }
    LaunchedEffect(activeChapterId, tabs.size) {
        if (activeIndex in tabs.indices) {
            listState.animateScrollToItem(activeIndex)
        }
    }
    val design = MaterialTheme.xttDesign
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (design.isModern) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.background
        },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LazyRow(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items(tabs, key = { it.chapterId }) { tab ->
                        val selected = tab.chapterId == activeChapterId
                        val canClose = selected && tabs.size > 1
                        val chipShape = RoundedCornerShape(if (design.isModern) 5.dp else 8.dp)
                        val tabBackground = when {
                            selected && design.isModern -> MaterialTheme.colorScheme.surfaceContainerHigh
                            selected -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                            else -> Color.Transparent
                        }
                        val tabTextColor = if (selected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val tabCloseTint = MaterialTheme.colorScheme.onSurfaceVariant
                        Row(
                            modifier = Modifier
                                .clip(chipShape)
                                .background(tabBackground)
                                .clickable(role = Role.Tab) { onSelectTab(tab.chapterId) }
                                .padding(
                                    start = 12.dp,
                                    end = if (canClose) 4.dp else 12.dp,
                                    top = 6.dp,
                                    bottom = 6.dp,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = tab.title.ifBlank { "未命名章节" },
                                modifier = Modifier.widthIn(max = 136.dp),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = tabTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (canClose) {
                                Spacer(Modifier.width(4.dp))
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(
                                            if (design.isModern) {
                                                RoundedCornerShape(2.dp)
                                            } else {
                                                RoundedCornerShape(50)
                                            },
                                        )
                                        .clickable(role = Role.Button) { onCloseTab(tab.chapterId) }
                                        .semantics { contentDescription = "关闭标签 ${tab.title}" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CloseIcon(
                                        modifier = Modifier.size(13.dp),
                                        tint = tabCloseTint,
                                    )
                                }
                            }
                        }
                    }
                }
                Box {
                    IconButton(
                        onClick = onTogglePopup,
                        modifier = Modifier
                            .size(36.dp)
                            .semantics { contentDescription = "管理已打开标签" },
                    ) {
                        ChevronDownIcon(
                            modifier = Modifier
                                .size(18.dp)
                                .rotate(if (popupExpanded) 180f else 0f),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (popupExpanded) {
                        Popup(
                            alignment = Alignment.TopEnd,
                            onDismissRequest = onDismissPopup,
                            properties = PopupProperties(focusable = true),
                        ) {
                            WritingOpenTabsPopup(
                                tabs = tabs,
                                activeChapterId = activeChapterId,
                                onSelectTab = onSelectTab,
                                onCloseTab = onCloseTab,
                                onMoveTab = onMoveTab,
                            )
                        }
                    }
                }
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
            )
        }
    }
}

@Composable
private fun WritingOpenTabsPopup(
    tabs: List<WritingEditorTab>,
    activeChapterId: String?,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onMoveTab: (Int, Int) -> Unit,
) {
    val density = LocalDensity.current
    val rowHeightPx = with(density) { 44.dp.toPx() }
    val latestTabs by rememberUpdatedState(tabs)
    val latestOnMove by rememberUpdatedState(onMoveTab)
    var draggingChapterId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableStateOf(0f) }

    val design = MaterialTheme.xttDesign
    Surface(
        modifier = Modifier
            .padding(top = 40.dp, end = 8.dp)
            .width(228.dp)
            .heightIn(max = 320.dp),
        shape = RoundedCornerShape(if (design.isModern) 4.dp else 14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (design.isModern) 0.dp else 4.dp,
        shadowElevation = if (design.isModern) 0.dp else 8.dp,
        border = BorderStroke(
            width = 0.75.dp,
            color = if (design.isModern) {
                MaterialTheme.colorScheme.outlineVariant
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            },
        ),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = 6.dp),
        ) {
            tabs.forEach { tab ->
                val selected = tab.chapterId == activeChapterId
                val isDragging = tab.chapterId == draggingChapterId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else 0f
                        }
                        .background(
                            if (isDragging) {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            } else {
                                Color.Transparent
                            },
                        )
                        .clickable(role = Role.Button) { onSelectTab(tab.chapterId) }
                        .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = tab.title.ifBlank { "未命名章节" },
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (tabs.size > 1) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .pointerInput(tab.chapterId) {
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            draggingChapterId = tab.chapterId
                                            dragOffsetY = 0f
                                        },
                                        onDragEnd = {
                                            draggingChapterId = null
                                            dragOffsetY = 0f
                                        },
                                        onDragCancel = {
                                            draggingChapterId = null
                                            dragOffsetY = 0f
                                        },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffsetY += dragAmount
                                            val currentList = latestTabs
                                            val currentIndex = currentList.indexOfFirst {
                                                it.chapterId == tab.chapterId
                                            }
                                            if (currentIndex < 0) return@detectVerticalDragGestures
                                            if (dragOffsetY > rowHeightPx * 0.65f &&
                                                currentIndex < currentList.lastIndex
                                            ) {
                                                latestOnMove(currentIndex, currentIndex + 1)
                                                dragOffsetY -= rowHeightPx
                                            } else if (dragOffsetY < -rowHeightPx * 0.65f &&
                                                currentIndex > 0
                                            ) {
                                                latestOnMove(currentIndex, currentIndex - 1)
                                                dragOffsetY += rowHeightPx
                                            }
                                        },
                                    )
                                }
                                .semantics { contentDescription = "拖动排序 ${tab.title}" },
                            contentAlignment = Alignment.Center,
                        ) {
                            DragHandleIcon(
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable(role = Role.Button) { onCloseTab(tab.chapterId) }
                                .semantics { contentDescription = "关闭标签 ${tab.title}" },
                            contentAlignment = Alignment.Center,
                        ) {
                            CloseIcon(
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WritingFormatBar(
    onBold: () -> Unit,
    onItalic: () -> Unit,
    onHeading: () -> Unit,
    onQuote: () -> Unit,
    onParagraph: () -> Unit,
) {
    val design = MaterialTheme.xttDesign
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (design.isModern) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        },
        tonalElevation = if (design.isModern) 0.dp else 1.dp,
        border = if (design.isModern) {
            BorderStroke(
                width = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
        } else {
            null
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBold,
                modifier = Modifier.semantics { contentDescription = "粗体" },
            ) { BoldIcon() }
            IconButton(
                onClick = onItalic,
                modifier = Modifier.semantics { contentDescription = "斜体" },
            ) { ItalicIcon() }
            IconButton(
                onClick = onHeading,
                modifier = Modifier.semantics { contentDescription = "标题" },
            ) { HeadingIcon() }
            IconButton(
                onClick = onQuote,
                modifier = Modifier.semantics { contentDescription = "引用" },
            ) { QuoteIcon() }
            IconButton(
                onClick = onParagraph,
                modifier = Modifier.semantics { contentDescription = "正文" },
            ) { TextLinesIcon() }
        }
    }
}

@Composable
private fun WritingQuickBar(
    punctuation: List<String>,
    onInsertPunctuation: (String) -> Unit,
    onImage: () -> Unit,
    onSettings: () -> Unit,
) {
    val design = MaterialTheme.xttDesign
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (design.isModern) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.98f)
        },
        tonalElevation = if (design.isModern) 0.dp else 3.dp,
        border = if (design.isModern) {
            BorderStroke(
                width = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
        } else {
            null
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                if (punctuation.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(end = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        punctuation.forEach { value ->
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .widthIn(min = 42.dp)
                                    .clip(RoundedCornerShape(if (design.isModern) 10.dp else 6.dp))
                                    .background(
                                        if (design.isModern) {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                        } else {
                                            Color.Transparent
                                        },
                                    )
                                    .clickable(
                                        role = Role.Button,
                                        onClick = { onInsertPunctuation(value) },
                                    )
                                    .semantics {
                                        contentDescription = "插入标点 $value"
                                    }
                                    .padding(horizontal = 4.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(value, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.padding(start = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onImage,
                    modifier = Modifier.semantics { contentDescription = "插入图片" },
                ) { ImageIcon() }
                IconButton(
                    onClick = onSettings,
                    modifier = Modifier.semantics { contentDescription = "编辑器设置" },
                ) { GearIcon() }
            }
        }
    }
}

@Composable
private fun WritingContextBar(
    bookTitle: String,
    chapterTitle: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "《$bookTitle》",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = chapterTitle.ifBlank { "未命名章节" },
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun SaveFailureBar(onRetrySave: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "保存失败，当前草稿仍保留",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            TextButton(onClick = onRetrySave) { Text("重试") }
        }
    }
}

@Composable
private fun WritingChapterTitleField(
    title: String,
    selectionStart: Int,
    selectionEnd: Int,
    canFocus: Boolean,
    onRequestTitleFocus: () -> Unit,
    onClearImageSelection: () -> Unit,
    findMatches: List<IntRange>,
    currentMatchIndex: Int,
    matchColor: Color,
    currentMatchColor: Color,
    onTitleChange: (String, Int, Int) -> Unit,
) {
    if (!canFocus) {
        val display = buildAnnotatedString {
            append(title.ifEmpty { "章节标题" })
            findMatches.forEachIndexed { index, range ->
                val start = range.first.coerceIn(0, title.length)
                val end = (range.last + 1).coerceIn(start, title.length)
                if (end > start) {
                    addStyle(
                        SpanStyle(
                            background = if (index == currentMatchIndex) {
                                currentMatchColor
                            } else {
                                matchColor
                            },
                        ),
                        start,
                        end,
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    onClearImageSelection()
                    onRequestTitleFocus()
                }
                .padding(vertical = 2.dp),
        ) {
            Text(
                text = display,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.titleLarge.copy(
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                ),
                textAlign = TextAlign.Center,
                maxLines = 3,
            )
        }
        return
    }
    val value = remember(title, selectionStart, selectionEnd) {
        TextFieldValue(
            text = title,
            selection = TextRange(
                selectionStart.coerceIn(0, title.length),
                selectionEnd.coerceIn(0, title.length),
            ),
        )
    }
    val titleFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        titleFocus.requestFocus()
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicTextField(
            value = value,
            onValueChange = { updated ->
                val sanitized = updated.text.replace('\n', ' ')
                val start = updated.selection.start.coerceIn(0, sanitized.length)
                val end = updated.selection.end.coerceIn(0, sanitized.length)
                onTitleChange(sanitized, start, end)
            },
            modifier = Modifier
                .focusRequester(titleFocus)
                .onFocusChanged { focus ->
                    if (focus.isFocused) onClearImageSelection()
                },
            textStyle = MaterialTheme.typography.titleLarge.copy(
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
            maxLines = 3,
            cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
        )
    }
}

private class TitleVisualTransformation(
    private val sourceText: String,
    private val findMatches: List<IntRange>,
    private val currentMatchIndex: Int,
    private val matchColor: Color,
    private val currentMatchColor: Color,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val centered = buildAnnotatedString {
            append(sourceText)
            if (sourceText.isNotEmpty()) {
                addStyle(
                    ParagraphStyle(textAlign = TextAlign.Center),
                    0,
                    sourceText.length,
                )
            }
            findMatches.forEachIndexed { index, range ->
                val start = range.first.coerceIn(0, sourceText.length)
                val end = (range.last + 1).coerceIn(start, sourceText.length)
                if (end > start) {
                    addStyle(
                        SpanStyle(
                            background = if (index == currentMatchIndex) {
                                currentMatchColor
                            } else {
                                matchColor
                            },
                        ),
                        start,
                        end,
                    )
                }
            }
        }
        return TransformedText(centered, OffsetMapping.Identity)
    }
}

private class WritingEditorVisualTransformation(
    private val draft: WritingChapterDraft,
    private val quoteColor: Color,
    private val matchColor: Color,
    private val currentMatchColor: Color,
    private val findMatches: List<IntRange>,
    private val currentMatchIndex: Int,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val annotated = buildAnnotatedString {
            append(draft.text)
            val lines = if (draft.text.isEmpty()) listOf("") else draft.text.split('\n')
            var offset = 0
            lines.forEachIndexed { index, line ->
                val start = offset
                val end = (offset + line.length).coerceAtMost(draft.text.length)
                when (draft.lineTypes.getOrNull(index)) {
                    BookBlockType.HEADING -> {
                        addStyle(
                            SpanStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp),
                            start,
                            end,
                        )
                        addStyle(
                            ParagraphStyle(textAlign = TextAlign.Center),
                            start,
                            end,
                        )
                    }

                    BookBlockType.QUOTE -> addStyle(
                        SpanStyle(
                            fontStyle = FontStyle.Italic,
                            color = quoteColor,
                        ),
                        start,
                        end,
                    )

                    else -> Unit
                }
                offset = end + 1
            }
            draft.spans.forEach { span ->
                addStyle(
                    SpanStyle(
                        fontWeight = if (span.bold) FontWeight.Bold else null,
                        fontStyle = if (span.italic) FontStyle.Italic else null,
                    ),
                    span.start.coerceIn(0, draft.text.length),
                    span.end.coerceIn(0, draft.text.length),
                )
            }
            findMatches.forEachIndexed { index, range ->
                val start = range.first.coerceIn(0, draft.text.length)
                val end = (range.last + 1).coerceIn(0, draft.text.length)
                if (end > start) {
                    addStyle(
                        SpanStyle(
                            background = if (index == currentMatchIndex) {
                                currentMatchColor
                            } else {
                                matchColor
                            },
                        ),
                        start,
                        end,
                    )
                }
            }
        }
        return TransformedText(annotated, OffsetMapping.Identity)
    }
}

@Composable
private fun WritingFindPanel(
    state: WritingEditorUiState,
    onFindQuery: (String) -> Unit,
    onReplaceQuery: (String) -> Unit,
    onFindNext: () -> Unit,
    onReplaceCurrent: () -> Unit,
    onReplaceAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "查找与替换",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
        OutlinedTextField(
            value = state.findQuery,
            onValueChange = onFindQuery,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("查找") },
            singleLine = true,
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = state.replaceQuery,
            onValueChange = onReplaceQuery,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("替换为") },
            singleLine = true,
        )
        Text(
            text = when {
                state.findQuery.isEmpty() -> "输入查找内容"
                state.findMatches.isEmpty() -> "未找到匹配内容"
                else -> "第 ${state.findIndex + 1} / ${state.findMatches.size} 处匹配"
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (state.findQuery.isNotEmpty() && state.findMatches.isEmpty()) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(top = 8.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onFindNext, enabled = state.findMatches.isNotEmpty()) {
                Text("下一个")
            }
            TextButton(onClick = onReplaceCurrent, enabled = state.findMatches.isNotEmpty()) {
                Text("替换")
            }
            TextButton(onClick = onReplaceAll, enabled = state.findMatches.isNotEmpty()) {
                Text("全部替换")
            }
        }
    }
}
