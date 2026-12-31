package com.xtt.toolbox.ui.writing

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xtt.toolbox.domain.content.BookBlockType
import com.xtt.toolbox.domain.writing.WritingChapterDraft
import com.xtt.toolbox.domain.writing.WritingChapterImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private sealed interface EditorNode {
    data class Text(
        val key: String,
        val start: Int,
        val text: String,
        val beforeImageId: String?,
        val afterImageId: String?,
    ) : EditorNode

    data class ImageNode(val image: WritingChapterImage) : EditorNode
}

private const val BOUNDARY_SENTINEL = "\u00A0"


@Composable
fun ImageChapterEditorBody(
    draft: WritingChapterDraft,
    selectionStart: Int,
    selectionEnd: Int,
    imagePaths: Map<String, String>,
    findMatches: List<IntRange>,
    currentMatchIndex: Int,
    lastInsertedImageId: String?,
    bodyStart: Int,
    selectedImageId: String?,
    onSelectImage: (String) -> Unit,
    onClearImageSelection: () -> Unit,
    onTextChange: (String, Int, Int, Boolean, Boolean) -> Unit,
    onDeleteImage: (String) -> Unit,
    onConsumeInsertedImageFocus: () -> Unit,
    scrollState: androidx.compose.foundation.ScrollState,
    viewportHeight: Int,
    preferTrailingOnEntry: Boolean = false,
    header: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val nodes = remember(draft.text, draft.images, bodyStart) {
        buildNodes(draft, bodyStart)
    }
    val focusRequesters = remember(draft.chapterId) { mutableMapOf<String, FocusRequester>() }
    // 记录当前持有焦点的文本分片，作为全局光标归属的唯一优先依据。
    var focusedNodeKey by remember(draft.chapterId) { mutableStateOf<String?>(null) }
    val activeNodeKey = remember(nodes, focusedNodeKey, selectionStart, preferTrailingOnEntry) {
        resolveActiveNodeKey(
            nodes = nodes.filterIsInstance<EditorNode.Text>(),
            offset = selectionStart,
            focusedKey = focusedNodeKey,
            preferTrailing = preferTrailingOnEntry,
        )
    }
    val focusManager = LocalFocusManager.current
    var pendingFocusOffset by remember { mutableStateOf<Int?>(null) }
    var initialFocusDone by remember(draft.chapterId) { mutableStateOf(false) }

    fun requester(key: String): FocusRequester = focusRequesters.getOrPut(key) { FocusRequester() }

    fun focusTextAt(offset: Int, preferTrailing: Boolean = false) {
        val textNodes = nodes.filterIsInstance<EditorNode.Text>()
        val target = if (preferTrailing) {
            textNodes.lastOrNull { offset in it.start..(it.start + it.text.length) }
        } else {
            textNodes.firstOrNull { offset in it.start..(it.start + it.text.length) }
        } ?: textNodes.lastOrNull()
        target?.let { requester(it.key).requestFocus() }
    }

    LaunchedEffect(draft.chapterId, nodes.isNotEmpty()) {
        if (!initialFocusDone && nodes.isNotEmpty()) {
            if (lastInsertedImageId != null) {
                // 首次插入图片时由 lastInsertedImageId 的 effect 统一聚焦，
                // 此处只标记初始化完成，避免两个 effect 争抢焦点。
                initialFocusDone = true
                return@LaunchedEffect
            }
            withFrameNanos { }
            runCatching {
                focusManager.clearFocus(force = true)
                focusTextAt(selectionStart, preferTrailing = preferTrailingOnEntry)
            }
            initialFocusDone = true
        }
    }

    LaunchedEffect(lastInsertedImageId, nodes) {
        val insertedId = lastInsertedImageId ?: return@LaunchedEffect
        val imageIndex = nodes.indexOfFirst { it is EditorNode.ImageNode && it.image.blockId == insertedId }
        if (imageIndex < 0) return@LaunchedEffect
        val followingText = nodes.drop(imageIndex + 1).filterIsInstance<EditorNode.Text>().firstOrNull()
        if (followingText != null) {
            // 等待新节点完成 attach，且忽略 FocusRequester 尚未初始化的瞬态异常。
            withFrameNanos { }
            runCatching { requester(followingText.key).requestFocus() }
        }
        onConsumeInsertedImageFocus()
    }

    LaunchedEffect(pendingFocusOffset, nodes) {
        val offset = pendingFocusOffset ?: return@LaunchedEffect
        runCatching { focusTextAt(offset) }
        pendingFocusOffset = null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        header()
        nodes.forEach { node ->
            when (node) {
                is EditorNode.Text -> {
                    val hasLeadingBoundary = node.beforeImageId != null
                    val hasTrailingBoundary = node.afterImageId != null
                    val displayText = buildString {
                        if (hasLeadingBoundary) append(BOUNDARY_SENTINEL)
                        append(node.text)
                        if (hasTrailingBoundary) append(BOUNDARY_SENTINEL)
                    }
                    // 全局选区只映射给唯一的活动分片；非活动分片停在自身起点，
                    // 避免多个 BasicTextField 争抢同一光标并触发错误滚动。
                    val isActiveNode = node.key == activeNodeKey
                    val displaySelectionStart = if (
                        isActiveNode &&
                        selectionStart in node.start..(node.start + node.text.length)
                    ) {
                        (if (hasLeadingBoundary) 1 else 0) + selectionStart - node.start
                    } else {
                        if (hasLeadingBoundary) 1 else 0
                    }
                    val displaySelectionEnd = if (
                        isActiveNode &&
                        selectionEnd in node.start..(node.start + node.text.length)
                    ) {
                        (if (hasLeadingBoundary) 1 else 0) + selectionEnd - node.start
                    } else {
                        displaySelectionStart
                    }
                    val value = remember(
                        node.key,
                        displayText,
                        displaySelectionStart,
                        displaySelectionEnd,
                    ) {
                        TextFieldValue(
                            text = displayText,
                            selection = TextRange(displaySelectionStart, displaySelectionEnd),
                        )
                    }
                    var segmentLayout by remember(node.key) {
                        mutableStateOf<TextLayoutResult?>(null)
                    }
                    // 初值必须是 null：节点重建时不能让滚动定位先使用 0 作为
                    // segmentTop，否则图片上方会暂时被当成内容顶部并造成跳转。
                    var segmentTop by remember(node.key) { mutableStateOf<Float?>(null) }
                    val cursorMarginPx = with(LocalDensity.current) { 24.dp.toPx() }
                    LaunchedEffect(
                        node.key,
                        activeNodeKey,
                        displaySelectionStart,
                        displaySelectionEnd,
                        segmentLayout,
                        segmentTop,
                        viewportHeight,
                    ) {
                        // 只有光标真正所在的分片才允许自动滚动。键盘弹出引起
                        // viewportHeight 变化时，非活动分片必须立即退出，否则会把
                        // 视口拖到该分片相邻的图片位置。
                        if (node.key != activeNodeKey) return@LaunchedEffect
                        if (viewportHeight <= 0) return@LaunchedEffect
                        val layout = segmentLayout ?: return@LaunchedEffect
                        val measuredTop = segmentTop ?: return@LaunchedEffect
                        val offset = displaySelectionStart.coerceIn(0, layout.layoutInput.text.length)
                        val cursor = runCatching { layout.getCursorRect(offset) }.getOrNull()
                            ?: return@LaunchedEffect
                        val contentTop = measuredTop + cursor.top
                        val contentBottom = measuredTop + cursor.bottom
                        val visibleTop = scrollState.value
                        val visibleBottom = visibleTop + viewportHeight
                        val target = when {
                            contentBottom > visibleBottom - cursorMarginPx ->
                                contentBottom - viewportHeight + cursorMarginPx
                            contentTop < visibleTop + cursorMarginPx ->
                                contentTop - cursorMarginPx
                            else -> return@LaunchedEffect
                        }
                        scrollState.scrollTo(target.toInt().coerceIn(0, scrollState.maxValue))
                    }
                    val quoteColor = MaterialTheme.colorScheme.onSurfaceVariant
                    val matchColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.62f)
                    val currentMatchColor = MaterialTheme.colorScheme.primaryContainer
                    val transformation = remember(
                        node.key,
                        displayText,
                        draft,
                        quoteColor,
                        matchColor,
                        currentMatchColor,
                    ) {
                        SegmentVisualTransformation(
                            draft = draft,
                            nodeStart = node.start,
                            sourceText = displayText,
                            textPrefix = if (hasLeadingBoundary) 1 else 0,
                            quoteColor = quoteColor,
                            matchColor = matchColor,
                            currentMatchColor = currentMatchColor,
                            findMatches = findMatches,
                            currentMatchIndex = currentMatchIndex,
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = { updated ->
                            focusedNodeKey = node.key
                            if (hasLeadingBoundary &&
                                !updated.text.startsWith(BOUNDARY_SENTINEL) &&
                                updated.selection.start == 0
                            ) {
                                pendingFocusOffset = node.start
                                onDeleteImage(node.beforeImageId!!)
                                return@BasicTextField
                            }
                            if (hasTrailingBoundary &&
                                !updated.text.endsWith(BOUNDARY_SENTINEL) &&
                                updated.selection.start >= updated.text.length
                            ) {
                                pendingFocusOffset = node.start + node.text.length
                                onDeleteImage(node.afterImageId!!)
                                return@BasicTextField
                            }
                            val prefix = if (hasLeadingBoundary) 1 else 0
                            val suffix = if (hasTrailingBoundary) 1 else 0
                            val stripped = updated.text
                                .removePrefix(if (hasLeadingBoundary) BOUNDARY_SENTINEL else "")
                                .removeSuffix(if (hasTrailingBoundary) BOUNDARY_SENTINEL else "")
                            val globalText = draft.text.substring(0, node.start) +
                                stripped + draft.text.substring(node.start + node.text.length)
                            val localStart = (updated.selection.start - prefix)
                                .coerceIn(0, stripped.length)
                            val localEnd = (updated.selection.end - prefix)
                                .coerceIn(localStart, stripped.length)
                            onTextChange(
                                globalText,
                                node.start + localStart,
                                node.start + localEnd,
                                updated.composition != null,
                                // 分片位于图片上方时，锚点处的插入需要同步后移。
                                node.afterImageId != null,
                            )
                        },
                        onTextLayout = { segmentLayout = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 30.dp)
                            .onGloballyPositioned { segmentTop = it.positionInParent().y }
                            .focusRequester(requester(node.key))
                            .onFocusChanged { focus ->
                                if (focus.isFocused) {
                                    focusedNodeKey = node.key
                                    onClearImageSelection()
                                }
                            }
                            .onPreviewKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                val selection = value.selection
                                val prefix = if (hasLeadingBoundary) 1 else 0
                                val endBeforeSuffix = value.text.length -
                                    (if (hasTrailingBoundary) 1 else 0)
                                if (event.key == Key.Backspace && selection.collapsed &&
                                    selection.start == prefix && hasLeadingBoundary
                                ) {
                                    pendingFocusOffset = node.start
                                    onDeleteImage(node.beforeImageId!!)
                                    true
                                } else if (event.key == Key.Delete && selection.collapsed &&
                                    selection.start == endBeforeSuffix && hasTrailingBoundary
                                ) {
                                    pendingFocusOffset = node.start + node.text.length
                                    onDeleteImage(node.afterImageId!!)
                                    true
                                } else {
                                    false
                                }
                            },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onBackground,
                            lineHeight = 28.sp,
                            // 与普通正文一致：长段落软换行时保留行首两个全角空格。
                            lineBreak = androidx.compose.ui.text.style.LineBreak.Paragraph,
                        ),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(
                            MaterialTheme.colorScheme.primary,
                        ),
                        visualTransformation = transformation,
                    )
                }

                is EditorNode.ImageNode -> {
                    val image = node.image
                    val isSelected = image.blockId == selectedImageId
                    WritingBlockImage(
                        image = image,
                        path = imagePaths[image.resourceId],
                        selected = isSelected,
                        focusRequester = requester("image-${image.blockId}"),
                        onClick = {
                            onSelectImage(image.blockId)
                            requester("image-${image.blockId}").requestFocus()
                        },
                        onDelete = {
                            pendingFocusOffset = image.anchor
                            onDeleteImage(image.blockId)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun WritingBlockImage(
    image: WritingChapterImage,
    path: String?,
    selected: Boolean,
    focusRequester: FocusRequester,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) {
            path?.let { filePath ->
                runCatching {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(filePath, bounds)
                    var sample = 1
                    while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) {
                        sample *= 2
                    }
                    BitmapFactory.decodeFile(
                        filePath,
                        BitmapFactory.Options().apply { inSampleSize = sample },
                    )
                }.getOrNull()
            }
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .then(
                if (selected) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary)
                } else {
                    Modifier
                },
            )
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    (event.key == Key.Backspace || event.key == Key.Delete)
                ) {
                    onDelete()
                    true
                } else {
                    false
                }
            }
            .clickable(onClick = onClick)
            .padding(2.dp),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = bitmap
        val imageBitmap = remember(bmp) {
            bmp?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }?.asImageBitmap()
        }
        if (bmp != null && !bmp.isRecycled && bmp.width > 0 && bmp.height > 0 && imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = image.alt ?: "正文图片",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(bmp.width.toFloat() / bmp.height),
                contentScale = ContentScale.FillWidth,
            )
        } else {
            Text(
                text = "图片无法加载",
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun buildNodes(draft: WritingChapterDraft, bodyStart: Int): List<EditorNode> {
    val startOffset = bodyStart.coerceIn(0, draft.text.length)
    val bodyImages = draft.images.filter { it.anchor >= startOffset }.sortedBy { it.anchor }
    if (bodyImages.isEmpty()) {
        return listOf(
            EditorNode.Text(
                key = "text-body",
                start = startOffset,
                text = draft.text.substring(startOffset),
                beforeImageId = null,
                afterImageId = null,
            ),
        )
    }
    val nodes = mutableListOf<EditorNode>()
    var cursor = startOffset
    var lastImageId: String? = null
    bodyImages.forEach { image ->
        val start = image.anchor.coerceIn(cursor, draft.text.length)
        nodes += EditorNode.Text(
            // 分片 key 必须只依赖图片的稳定身份。若拼入字符偏移 cursor，
            // 图片上方换行/删行会改变偏移并销毁重建 BasicTextField，导致丢焦点。
            key = "text-before-${image.blockId}",
            start = cursor,
            text = draft.text.substring(cursor, start),
            beforeImageId = lastImageId,
            afterImageId = image.blockId,
        )
        nodes += EditorNode.ImageNode(image)
        cursor = start
        lastImageId = image.blockId
    }
    nodes += EditorNode.Text(
        key = "text-after-${lastImageId ?: "start"}",
        start = cursor,
        text = draft.text.substring(cursor),
        beforeImageId = lastImageId,
        afterImageId = null,
    )
    return nodes
}

/**
 * 解析全局光标唯一归属的文本分片。优先使用当前持有焦点的分片；当焦点分片不再
 * 包含该偏移时，退回到包含偏移的分片。图片锚点处会同时命中上下两个分片，
 * 此时优先选择把偏移视为内部位置的分片，其次选择靠前的分片。
 */
private fun resolveActiveNodeKey(
    nodes: List<EditorNode.Text>,
    offset: Int,
    focusedKey: String?,
    preferTrailing: Boolean = false,
): String? {
    val focused = focusedKey?.let { key -> nodes.firstOrNull { it.key == key } }
    if (focused != null && offset in focused.start..(focused.start + focused.text.length)) {
        return focused.key
    }
    val matches = nodes.filter { offset in it.start..(it.start + it.text.length) }
    if (matches.isEmpty()) return null
    val interior = matches.firstOrNull { node ->
        node.start < offset && offset < node.start + node.text.length
    }
    return (interior ?: if (preferTrailing) matches.last() else matches.first()).key
}

private class SegmentVisualTransformation(
    private val draft: WritingChapterDraft,
    private val nodeStart: Int,
    private val sourceText: String,
    private val textPrefix: Int,
    private val quoteColor: androidx.compose.ui.graphics.Color,
    private val matchColor: androidx.compose.ui.graphics.Color,
    private val currentMatchColor: androidx.compose.ui.graphics.Color,
    private val findMatches: List<IntRange>,
    private val currentMatchIndex: Int,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val annotated = buildAnnotatedString {
            append(sourceText)
            val startLine = draft.text.substring(0, nodeStart.coerceIn(0, draft.text.length))
                .count { it == '\n' }
            var offset = 0
            sourceText.split('\n').forEachIndexed { index, line ->
                val start = offset
                val end = (offset + line.length).coerceAtMost(sourceText.length)
                when (draft.lineTypes.getOrNull(startLine + index)) {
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
                        SpanStyle(fontStyle = FontStyle.Italic, color = quoteColor),
                        start,
                        end,
                    )

                    else -> Unit
                }
                offset = end + 1
            }
            draft.spans.forEach { span ->
                val localStart = maxOf(span.start - nodeStart + textPrefix, 0)
                val localEnd = minOf(span.end - nodeStart + textPrefix, sourceText.length)
                if (localEnd > localStart) {
                    addStyle(
                        SpanStyle(
                            fontWeight = if (span.bold) FontWeight.Bold else null,
                            fontStyle = if (span.italic) FontStyle.Italic else null,
                        ),
                        localStart,
                        localEnd,
                    )
                }
            }
            findMatches.forEachIndexed { index, range ->
                val localStart = maxOf(range.first - nodeStart + textPrefix, 0)
                val localEnd = minOf(range.last + 1 - nodeStart + textPrefix, sourceText.length)
                if (localEnd > localStart) {
                    addStyle(
                        SpanStyle(
                            background = if (index == currentMatchIndex) {
                                currentMatchColor
                            } else {
                                matchColor
                            },
                        ),
                        localStart,
                        localEnd,
                    )
                }
            }
        }
        return TransformedText(annotated, OffsetMapping.Identity)
    }
}
