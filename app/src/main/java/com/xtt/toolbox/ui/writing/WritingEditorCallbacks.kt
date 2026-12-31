package com.xtt.toolbox.ui.writing

import com.xtt.toolbox.data.model.ChapterSection
import com.xtt.toolbox.domain.writing.WritingImageCropRect

/**
 * 编辑器回调集合。
 *
 * Compose 编译器不支持在单个 @Composable 上安全生成过多的 lambda 参数；
 * 把回调收拢为普通 data class，避免 WritingEditorScreen 生成损坏的字节码。
 */
data class WritingEditorCallbacks(
    val onTextChange: (String, Int, Int, Boolean) -> Unit,
    val onTitleChange: (String, Int, Int) -> Unit,
    val onBack: () -> Unit,
    val onPreview: () -> Unit,
    val onPickImage: () -> Unit,
    val onRetrySave: () -> Unit,
    val onShowFormatBarChange: (Boolean) -> Unit,
    val onShowQuickBarChange: (Boolean) -> Unit,
    val onAutoPairChange: (Boolean) -> Unit,
    val onJumpToEndOnEnterChange: (Boolean) -> Unit = {},
    val excludePunctuation: Boolean,
    val onExcludePunctuationChange: (Boolean) -> Unit,
    val onInsertPunctuation: (String) -> Unit,
    val onDeleteImage: (String) -> Unit,
    val onConsumeInsertedImageFocus: () -> Unit,
    val onCancelImageCrop: () -> Unit,
    val onConfirmImageCrop: (WritingImageCropRect) -> Unit,
    val onAddPunctuation: (String) -> Unit,
    val onRemovePunctuation: (Int) -> Unit,
    val onMovePunctuation: (Int, Int) -> Unit,
    val onResetPunctuation: () -> Unit,
    val onUndo: () -> Unit,
    val onRedo: () -> Unit,
    val onBold: () -> Unit,
    val onItalic: () -> Unit,
    val onHeading: () -> Unit,
    val onQuote: () -> Unit,
    val onParagraph: () -> Unit,
    val onSmartFormat: () -> Unit,
    val onFindQuery: (String) -> Unit,
    val onReplaceQuery: (String) -> Unit,
    val onFindNext: () -> Unit,
    val onReplaceCurrent: () -> Unit,
    val onReplaceAll: () -> Unit,
    val onClearFind: () -> Unit,
    /**
     * 带图片分片偏置的文本变更回调。第五个参数 shiftAnchorAtBoundary 表示编辑
     * 发生在图片上方分片，图片锚点位于插入位置时需要同步后移。默认 null 时
     * 回退到 onTextChange，保证既有调用方无需改动即可编译。
     */
    val onTextChangeWithBias: ((String, Int, Int, Boolean, Boolean) -> Unit)? = null,
    val onRefreshCatalog: () -> Unit = {},
    val onSelectCatalogChapter: (String) -> Unit = {},
    val onSwitchTab: (String) -> Unit = {},
    val onCloseTab: (String) -> Unit = {},
    val onMoveTab: (Int, Int) -> Unit = { _, _ -> },
    val onCreateVolume: (String) -> Unit = {},
    val onRenameVolume: (String, String) -> Unit = { _, _ -> },
    val onDeleteVolume: (String) -> Unit = {},
    val onCreateChapter: (String, String?, ChapterSection, () -> Unit) -> Unit = { _, _, _, _ -> },
    val onRenameChapter: (String, String) -> Unit = { _, _ -> },
    val onDeleteChapter: (String) -> Unit = {},
    val onMoveChapter: (String, String?) -> Unit = { _, _ -> },
    val onMoveChapterUp: (String) -> Unit = {},
    val onMoveChapterDown: (String) -> Unit = {},
    val coverPath: String? = null,
)
