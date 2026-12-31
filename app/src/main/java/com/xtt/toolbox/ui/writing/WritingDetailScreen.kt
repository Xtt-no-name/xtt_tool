package com.xtt.toolbox.ui.writing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xtt.toolbox.R
import com.xtt.toolbox.data.model.BookVolume
import com.xtt.toolbox.data.model.Chapter
import com.xtt.toolbox.data.model.ChapterSection
import com.xtt.toolbox.domain.writing.WritingChapterNaming
import com.xtt.toolbox.domain.writing.WritingDetail
import com.xtt.toolbox.domain.writing.WritingTextStats
import com.xtt.toolbox.ui.components.AppActionMenu
import com.xtt.toolbox.ui.components.AppActionMenuItem
import com.xtt.toolbox.ui.components.AppConfirmDialog
import com.xtt.toolbox.ui.components.BackArrowIcon
import com.xtt.toolbox.ui.components.BookIcon
import com.xtt.toolbox.ui.components.ChevronRightIcon
import com.xtt.toolbox.ui.components.DeleteIcon
import com.xtt.toolbox.ui.components.ExportIcon
import com.xtt.toolbox.ui.components.PenIcon
import com.xtt.toolbox.ui.components.PlusIcon
import com.xtt.toolbox.ui.components.SortAscendingIcon
import com.xtt.toolbox.ui.components.SortDescendingIcon
import com.xtt.toolbox.ui.editorial.EditorialHairlineDivider
import com.xtt.toolbox.ui.editorial.EditorialSubPageTopBar
import com.xtt.toolbox.ui.reading.BookCover
import com.xtt.toolbox.ui.theme.isModern
import com.xtt.toolbox.ui.theme.xttDesign
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WritingDetailTopBar(
    title: String,
    onBack: () -> Unit,
    onExportTxt: () -> Unit,
    onExportEpub: () -> Unit,
) {
    var exportMenuExpanded by remember { mutableStateOf(false) }
    val backDescription = stringResource(R.string.back)
    val design = MaterialTheme.xttDesign
    if (design.isModern) {
        EditorialSubPageTopBar(
            title = title,
            indexLabel = "MANUSCRIPT",
            onBack = onBack,
            backContentDescription = backDescription,
            actions = {
                Box {
                    IconButton(
                        onClick = { exportMenuExpanded = true },
                        modifier = Modifier.semantics {
                            contentDescription = "导出作品"
                        },
                    ) {
                        ExportIcon(Modifier.size(21.dp))
                    }
                    AppActionMenu(
                        expanded = exportMenuExpanded,
                        onDismissRequest = { exportMenuExpanded = false },
                    ) {
                        AppActionMenuItem(
                            text = "导出 TXT",
                            onClick = {
                                exportMenuExpanded = false
                                onExportTxt()
                            },
                        )
                        AppActionMenuItem(
                            text = "导出 EPUB",
                            onClick = {
                                exportMenuExpanded = false
                                onExportEpub()
                            },
                        )
                    }
                }
            },
        )
        return
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.semantics {
                        contentDescription = backDescription
                    },
                ) {
                    BackArrowIcon()
                }
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box {
                    IconButton(
                        onClick = { exportMenuExpanded = true },
                        modifier = Modifier.semantics {
                            contentDescription = "导出作品"
                        },
                    ) {
                        ExportIcon(Modifier.size(22.dp))
                    }
                    DropdownMenu(
                        expanded = exportMenuExpanded,
                        onDismissRequest = { exportMenuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("导出 TXT") },
                            onClick = {
                                exportMenuExpanded = false
                                onExportTxt()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("导出 EPUB") },
                            onClick = {
                                exportMenuExpanded = false
                                onExportEpub()
                            },
                        )
                    }
                }
            }
            if (design.showTopBarDivider) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                )
            }
        }
    }
}

@Composable
fun WritingDetailScreen(
    detail: WritingDetail,
    coverPath: String?,
    onPickCover: () -> Unit,
    onOpenChapter: (Chapter) -> Unit,
    onCreateVolume: (String) -> Unit,
    onRenameVolume: (String, String) -> Unit,
    onDeleteVolume: (String) -> Unit,
    onCreateChapter: (String, String?, ChapterSection) -> Unit,
    onRenameChapter: (String, String) -> Unit,
    onDeleteChapter: (String) -> Unit,
    onMoveChapter: (String, String?) -> Unit,
    onMoveChapterUp: (String) -> Unit,
    onMoveChapterDown: (String) -> Unit,
    excludePunctuation: Boolean = false,
    modifier: Modifier = Modifier,
) {
    WritingCatalogBody(
        detail = detail,
        coverPath = coverPath,
        activeChapterId = null,
        initialSection = ChapterSection.BODY,
        onPickCover = onPickCover,
        onOpenChapter = onOpenChapter,
        onCreateVolume = onCreateVolume,
        onRenameVolume = onRenameVolume,
        onDeleteVolume = onDeleteVolume,
        onCreateChapter = onCreateChapter,
        onRenameChapter = onRenameChapter,
        onDeleteChapter = onDeleteChapter,
        onMoveChapter = onMoveChapter,
        onMoveChapterUp = onMoveChapterUp,
        onMoveChapterDown = onMoveChapterDown,
        excludePunctuation = excludePunctuation,
        modifier = modifier,
    )
}

/** 编辑器内点击目录图标后弹出的全屏「目录 / 相关」视图。 */
@Composable
fun WritingCatalogOverlay(
    detail: WritingDetail,
    coverPath: String?,
    activeChapterId: String?,
    initialSection: ChapterSection,
    onBack: () -> Unit,
    onSelectChapter: (Chapter) -> Unit,
    onCreateVolume: (String) -> Unit,
    onRenameVolume: (String, String) -> Unit,
    onDeleteVolume: (String) -> Unit,
    onCreateChapter: (String, String?, ChapterSection) -> Unit,
    onRenameChapter: (String, String) -> Unit,
    onDeleteChapter: (String) -> Unit,
    onMoveChapter: (String, String?) -> Unit,
    onMoveChapterUp: (String) -> Unit,
    onMoveChapterDown: (String) -> Unit,
    excludePunctuation: Boolean,
    modifier: Modifier = Modifier,
) {
    val design = MaterialTheme.xttDesign
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
        ) {
            if (design.isModern) {
                EditorialSubPageTopBar(
                    title = detail.book.title,
                    indexLabel = "CATALOG",
                    onBack = onBack,
                    backContentDescription = "关闭目录",
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.semantics { contentDescription = "关闭目录" },
                    ) {
                        BackArrowIcon()
                    }
                    Text(
                        text = detail.book.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (design.showTopBarDivider) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    )
                }
            }
            WritingCatalogBody(
                detail = detail,
                coverPath = coverPath,
                activeChapterId = activeChapterId,
                initialSection = initialSection,
                onPickCover = null,
                onOpenChapter = onSelectChapter,
                onCreateVolume = onCreateVolume,
                onRenameVolume = onRenameVolume,
                onDeleteVolume = onDeleteVolume,
                onCreateChapter = onCreateChapter,
                onRenameChapter = onRenameChapter,
                onDeleteChapter = onDeleteChapter,
                onMoveChapter = onMoveChapter,
                onMoveChapterUp = onMoveChapterUp,
                onMoveChapterDown = onMoveChapterDown,
                excludePunctuation = excludePunctuation,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun WritingCatalogBody(
    detail: WritingDetail,
    coverPath: String?,
    activeChapterId: String?,
    initialSection: ChapterSection,
    onPickCover: (() -> Unit)?,
    onOpenChapter: (Chapter) -> Unit,
    onCreateVolume: (String) -> Unit,
    onRenameVolume: (String, String) -> Unit,
    onDeleteVolume: (String) -> Unit,
    onCreateChapter: (String, String?, ChapterSection) -> Unit,
    onRenameChapter: (String, String) -> Unit,
    onDeleteChapter: (String) -> Unit,
    onMoveChapter: (String, String?) -> Unit,
    onMoveChapterUp: (String) -> Unit,
    onMoveChapterDown: (String) -> Unit,
    excludePunctuation: Boolean,
    modifier: Modifier = Modifier,
) {
    var activeSection by remember(detail.book.bookId, initialSection) {
        mutableStateOf(initialSection)
    }
    var reversedOrder by remember(detail.book.bookId) { mutableStateOf(false) }
    var showAddMenu by remember { mutableStateOf(false) }
    var showCreateVolume by remember { mutableStateOf(false) }
    var showCreateChapter by remember { mutableStateOf(false) }
    var showCreateRelated by remember { mutableStateOf(false) }
    var renameVolume by remember { mutableStateOf<BookVolume?>(null) }
    var deleteVolume by remember { mutableStateOf<BookVolume?>(null) }
    var renameChapter by remember { mutableStateOf<Chapter?>(null) }
    var deleteChapter by remember { mutableStateOf<Chapter?>(null) }
    var moveChapter by remember { mutableStateOf<Chapter?>(null) }
    var collapsedVolumes by remember(detail.book.bookId) { mutableStateOf<Set<String>>(emptySet()) }

    val document = detail.document
    val counts = WritingTextStats.chapterCounts(document, excludePunctuation)
    val totalCount = WritingTextStats.totalCount(document, excludePunctuation)
    val bodyChapters = detail.bodyChapters
    val relatedChapters = detail.relatedChapters
    val chapterCountsByVolume = bodyChapters
        .groupingBy { it.volumeId }
        .eachCount()
    val orderedVolumes = detail.volumes.sortedBy { it.order }.let {
        if (reversedOrder) it.reversed() else it
    }
    val orderedUnassigned = bodyChapters.filter { it.volumeId == null }.let {
        if (reversedOrder) it.reversed() else it
    }
    val orderedRelated = relatedChapters.let {
        if (reversedOrder) it.reversed() else it
    }
    val inputDialogVisible = showCreateChapter || showCreateVolume || showCreateRelated ||
        renameChapter != null || renameVolume != null ||
        deleteChapter != null || deleteVolume != null || moveChapter != null
    val design = MaterialTheme.xttDesign

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "info") {
                WritingInfoHeader(
                    detail = detail,
                    coverPath = coverPath,
                    volumeCount = detail.volumes.size,
                    bodyChapterCount = bodyChapters.size,
                    totalCount = totalCount,
                    onPickCover = onPickCover,
                )
            }
            item(key = "section_tabs") {
                WritingCatalogTabBar(
                    activeSection = activeSection,
                    reversedOrder = reversedOrder,
                    onSelectSection = { activeSection = it },
                    onToggleOrder = { reversedOrder = !reversedOrder },
                )
            }
            if (activeSection == ChapterSection.BODY) {
                orderedVolumes.forEach { volume ->
                    val chapters = bodyChapters
                        .filter { it.volumeId == volume.volumeId }
                        .let { if (reversedOrder) it.reversed() else it }
                    val collapsed = volume.volumeId in collapsedVolumes
                    item(key = "volume-${volume.volumeId}") {
                        VolumeHeader(
                            volume = volume,
                            chapterCount = chapters.size,
                            collapsed = collapsed,
                            onToggle = {
                                collapsedVolumes = if (collapsed) {
                                    collapsedVolumes - volume.volumeId
                                } else {
                                    collapsedVolumes + volume.volumeId
                                }
                            },
                            onRename = { renameVolume = volume },
                            onDelete = { deleteVolume = volume },
                        )
                    }
                    if (!collapsed) {
                        if (chapters.isEmpty()) {
                            item(key = "volume-empty-${volume.volumeId}") {
                                Text(
                                    "暂无章节",
                                    modifier = Modifier.padding(start = 20.dp, bottom = 4.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            items(chapters, key = { "chapter-${it.chapterId}" }) { chapter ->
                                ChapterRow(
                                    chapter = chapter,
                                    wordCount = counts[chapter.chapterId] ?: 0,
                                    active = chapter.chapterId == activeChapterId,
                                    indented = true,
                                    allowMoveToVolume = true,
                                    onClick = { onOpenChapter(chapter) },
                                    onRename = { renameChapter = chapter },
                                    onMove = { moveChapter = chapter },
                                    onMoveUp = { onMoveChapterUp(chapter.chapterId) },
                                    onMoveDown = { onMoveChapterDown(chapter.chapterId) },
                                    onDelete = { deleteChapter = chapter },
                                )
                            }
                        }
                    }
                }
                if (orderedUnassigned.isNotEmpty()) {
                    if (orderedVolumes.isNotEmpty()) {
                        item(key = "unassigned-divider") {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            )
                        }
                    }
                    items(orderedUnassigned, key = { "chapter-${it.chapterId}" }) { chapter ->
                        ChapterRow(
                            chapter = chapter,
                            wordCount = counts[chapter.chapterId] ?: 0,
                            active = chapter.chapterId == activeChapterId,
                            indented = false,
                            allowMoveToVolume = true,
                            onClick = { onOpenChapter(chapter) },
                            onRename = { renameChapter = chapter },
                            onMove = { moveChapter = chapter },
                            onMoveUp = { onMoveChapterUp(chapter.chapterId) },
                            onMoveDown = { onMoveChapterDown(chapter.chapterId) },
                            onDelete = { deleteChapter = chapter },
                        )
                    }
                }
            } else {
                if (orderedRelated.isEmpty()) {
                    item(key = "related-empty") {
                        Text(
                            text = "暂无作品相关章节，点击右下角 + 新建",
                            modifier = Modifier.padding(vertical = 24.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(orderedRelated, key = { "related-${it.chapterId}" }) { chapter ->
                        ChapterRow(
                            chapter = chapter,
                            wordCount = counts[chapter.chapterId] ?: 0,
                            active = chapter.chapterId == activeChapterId,
                            indented = false,
                            allowMoveToVolume = false,
                            onClick = { onOpenChapter(chapter) },
                            onRename = { renameChapter = chapter },
                            onMove = {},
                            onMoveUp = { onMoveChapterUp(chapter.chapterId) },
                            onMoveDown = { onMoveChapterDown(chapter.chapterId) },
                            onDelete = { deleteChapter = chapter },
                        )
                    }
                }
            }
        }

        if (!inputDialogVisible) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(24.dp),
            ) {
                FloatingActionButton(
                    onClick = {
                        if (activeSection == ChapterSection.RELATED) {
                            showCreateRelated = true
                        } else {
                            showAddMenu = true
                        }
                    },
                    modifier = Modifier.semantics {
                        contentDescription = if (activeSection == ChapterSection.RELATED) {
                            "新建作品相关章节"
                        } else {
                            "添加章节或分卷"
                        }
                    },
                    shape = if (design.isModern) {
                        RoundedCornerShape(6.dp)
                    } else {
                        FloatingActionButtonDefaults.shape
                    },
                    elevation = if (design.isModern) {
                        FloatingActionButtonDefaults.elevation(
                            defaultElevation = 0.dp,
                            pressedElevation = 0.dp,
                        )
                    } else {
                        FloatingActionButtonDefaults.elevation()
                    },
                    containerColor = if (design.isModern) {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                ) {
                    PlusIcon(
                        modifier = Modifier.size(24.dp),
                        tint = if (design.isModern) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                    )
                }
                AppActionMenu(
                    expanded = showAddMenu,
                    onDismissRequest = { showAddMenu = false },
                ) {
                    AppActionMenuItem(
                        text = "新建章节",
                        onClick = {
                            showAddMenu = false
                            showCreateChapter = true
                        },
                        icon = { PlusIcon(Modifier.size(18.dp)) },
                    )
                    AppActionMenuItem(
                        text = "新建分卷",
                        onClick = {
                            showAddMenu = false
                            showCreateVolume = true
                        },
                        icon = { BookIcon(Modifier.size(18.dp)) },
                    )
                    AppActionMenuItem(
                        text = "新建相关章节",
                        onClick = {
                            showAddMenu = false
                            showCreateRelated = true
                        },
                        icon = { PenIcon(Modifier.size(18.dp)) },
                    )
                }
            }
        }
    }

    if (showCreateVolume) {
        NameDialog(
            title = "新建分卷",
            label = "分卷名称",
            onDismiss = { showCreateVolume = false },
            onConfirm = { showCreateVolume = false; onCreateVolume(it) },
        )
    }
    if (showCreateChapter) {
        CreateChapterDialog(
            volumes = detail.volumes,
            chapterCounts = chapterCountsByVolume,
            onDismiss = { showCreateChapter = false },
            onConfirm = { title, volumeId ->
                showCreateChapter = false
                onCreateChapter(title, volumeId, ChapterSection.BODY)
            },
        )
    }
    if (showCreateRelated) {
        NameDialog(
            title = "新建相关章节",
            label = "章节名称（如：世界观、时间线）",
            onDismiss = { showCreateRelated = false },
            onConfirm = { title ->
                showCreateRelated = false
                onCreateChapter(title, null, ChapterSection.RELATED)
            },
        )
    }
    renameVolume?.let { volume ->
        NameDialog(
            title = "重命名分卷",
            label = "分卷名称",
            initial = volume.title,
            onDismiss = { renameVolume = null },
            onConfirm = { renameVolume = null; onRenameVolume(volume.volumeId, it) },
        )
    }
    deleteVolume?.let { volume ->
        AppConfirmDialog(
            title = "删除分卷",
            message = "删除「${volume.title}」后，其下章节会转为未分卷，正文不会删除。",
            confirmLabel = "删除分卷",
            onConfirm = { deleteVolume = null; onDeleteVolume(volume.volumeId) },
            onDismiss = { deleteVolume = null },
            dismissLabel = "取消",
            destructive = true,
        )
    }
    renameChapter?.let { chapter ->
        NameDialog(
            title = if (chapter.section == ChapterSection.RELATED) "重命名相关章节" else "重命名章节",
            label = "章节名称",
            initial = chapter.title,
            onDismiss = { renameChapter = null },
            onConfirm = { renameChapter = null; onRenameChapter(chapter.chapterId, it) },
        )
    }
    deleteChapter?.let { chapter ->
        AppConfirmDialog(
            title = if (chapter.section == ChapterSection.RELATED) "删除相关章节" else "删除章节",
            message = "确定删除「${chapter.title.ifBlank { "未命名章节" }}」及其内容吗？此操作不可撤销。",
            confirmLabel = "删除",
            onConfirm = { deleteChapter = null; onDeleteChapter(chapter.chapterId) },
            onDismiss = { deleteChapter = null },
            dismissLabel = "取消",
            destructive = true,
        )
    }
    moveChapter?.let { chapter ->
        ChoiceDialog(
            title = "移动到分卷",
            choices = buildList {
                add("未分卷" to { moveChapter = null; onMoveChapter(chapter.chapterId, null) })
                detail.volumes.sortedBy { it.order }.forEach { volume ->
                    add(
                        volume.title to {
                            moveChapter = null
                            onMoveChapter(chapter.chapterId, volume.volumeId)
                        },
                    )
                }
            },
            onDismiss = { moveChapter = null },
        )
    }
}

@Composable
private fun WritingCatalogTabBar(
    activeSection: ChapterSection,
    reversedOrder: Boolean,
    onSelectSection: (ChapterSection) -> Unit,
    onToggleOrder: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CatalogSectionTab(
                    label = "目录",
                    selected = activeSection == ChapterSection.BODY,
                    onClick = { onSelectSection(ChapterSection.BODY) },
                )
                CatalogSectionTab(
                    label = "相关",
                    selected = activeSection == ChapterSection.RELATED,
                    onClick = { onSelectSection(ChapterSection.RELATED) },
                )
            }
            IconButton(
                onClick = onToggleOrder,
                modifier = Modifier
                    .size(40.dp)
                    .semantics {
                        contentDescription = if (reversedOrder) "当前倒序，点击切换正序" else "当前正序，点击切换倒序"
                    },
            ) {
                if (reversedOrder) {
                    SortDescendingIcon(
                        modifier = Modifier.size(19.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    SortAscendingIcon(
                        modifier = Modifier.size(19.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        )
    }
}

@Composable
private fun CatalogSectionTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .width(26.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    if (selected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                ),
        )
    }
}

@Composable
private fun WritingInfoHeader(
    detail: WritingDetail,
    coverPath: String?,
    volumeCount: Int,
    bodyChapterCount: Int,
    totalCount: Int,
    onPickCover: (() -> Unit)?,
) {
    val design = MaterialTheme.xttDesign
    if (design.isModern) {
        EditorialWritingFrontispiece(
            detail = detail,
            coverPath = coverPath,
            volumeCount = volumeCount,
            bodyChapterCount = bodyChapterCount,
            totalCount = totalCount,
            onPickCover = onPickCover,
        )
    } else {
        WritingInfoHeaderContent(
            detail = detail,
            coverPath = coverPath,
            volumeCount = volumeCount,
            bodyChapterCount = bodyChapterCount,
            totalCount = totalCount,
            onPickCover = onPickCover,
            modifier = Modifier.padding(vertical = 8.dp),
        )
    }
}

/** 瑞士刊物风作品扉页：上方书封与标题作者，下方三列等宽数字指标格（分卷 / 章节 / 字数）。 */
@Composable
private fun EditorialWritingFrontispiece(
    detail: WritingDetail,
    coverPath: String?,
    volumeCount: Int,
    bodyChapterCount: Int,
    totalCount: Int,
    onPickCover: (() -> Unit)?,
) {
    val coverDescription = stringResource(R.string.writing_change_cover)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(
                Modifier.padding(0.dp),
            ),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(2.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box {
                        BookCover(
                            coverPath = coverPath,
                            modifier = Modifier
                                .width(78.dp)
                                .height(106.dp),
                            iconSize = 28.dp,
                        )
                        if (onPickCover != null) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .size(26.dp)
                                    .clickable(onClick = onPickCover)
                                    .semantics { contentDescription = coverDescription },
                                shape = RoundedCornerShape(3.dp),
                                color = androidx.compose.ui.graphics.Color(0xB818181B),
                                contentColor = androidx.compose.ui.graphics.Color(0xFFEAEAE6),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    PenIcon(
                                        modifier = Modifier.size(13.dp),
                                        tint = androidx.compose.ui.graphics.Color(0xFFEAEAE6),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = "EDITION · ${formatDate(detail.book.createdAt)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Text(
                            text = detail.book.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        detail.book.author?.trim()?.takeIf { it.isNotEmpty() }?.let { author ->
                            Text(
                                text = "作者 · $author",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                EditorialHairlineDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EditorialStatColumn(
                        label = "分卷",
                        value = "$volumeCount",
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        Modifier
                            .width(0.75.dp)
                            .height(26.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    )
                    EditorialStatColumn(
                        label = "章节",
                        value = "$bodyChapterCount",
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        Modifier
                            .width(0.75.dp)
                            .height(26.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    )
                    EditorialStatColumn(
                        label = "字数",
                        value = "$totalCount",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorialStatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun WritingInfoHeaderContent(
    detail: WritingDetail,
    coverPath: String?,
    volumeCount: Int,
    bodyChapterCount: Int,
    totalCount: Int,
    onPickCover: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val metaStyle = MaterialTheme.typography.bodyMedium
    val design = MaterialTheme.xttDesign
    val coverDescription = stringResource(R.string.writing_change_cover)
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box {
            BookCover(
                coverPath = coverPath,
                modifier = Modifier
                    .width(92.dp)
                    .height(124.dp),
                iconSize = 32.dp,
            )
            if (onPickCover != null) {
                IconButton(
                    onClick = onPickCover,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(34.dp)
                        .semantics { contentDescription = coverDescription },
                ) {
                    PenIcon(
                        modifier = Modifier.size(17.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = detail.book.title,
                style = if (design.isModern) {
                    MaterialTheme.typography.titleMedium
                } else {
                    MaterialTheme.typography.titleSmall
                },
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            detail.book.author?.trim()?.takeIf { it.isNotEmpty() }?.let { author ->
                Text(
                    text = "作者：$author",
                    style = metaStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "分卷：${volumeCount}卷",
                style = metaStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "章节：${bodyChapterCount}章",
                style = metaStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "字数：${totalCount}字",
                style = metaStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "创建于 ${formatDate(detail.book.createdAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VolumeHeader(
    volume: BookVolume,
    chapterCount: Int,
    collapsed: Boolean,
    onToggle: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember(volume.volumeId) { mutableStateOf(false) }
    val design = MaterialTheme.xttDesign
    Box {
        if (design.isModern) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .combinedClickable(
                            role = Role.Button,
                            onClick = onToggle,
                            onLongClick = { menuExpanded = true },
                        )
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VolumeHeaderContent(
                        volume = volume,
                        chapterCount = chapterCount,
                        collapsed = collapsed,
                    )
                }
                EditorialHairlineDivider()
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        role = Role.Button,
                        onClick = onToggle,
                        onLongClick = { menuExpanded = true },
                    )
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VolumeHeaderContent(
                    volume = volume,
                    chapterCount = chapterCount,
                    collapsed = collapsed,
                )
            }
        }
        AppActionMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            AppActionMenuItem(
                text = "重命名分卷",
                onClick = {
                    menuExpanded = false
                    onRename()
                },
            )
            AppActionMenuItem(
                text = "删除分卷",
                danger = true,
                icon = { DeleteIcon(Modifier.size(18.dp), MaterialTheme.colorScheme.error) },
                onClick = {
                    menuExpanded = false
                    onDelete()
                },
            )
        }
    }
}

@Composable
private fun RowScope.VolumeHeaderContent(
    volume: BookVolume,
    chapterCount: Int,
    collapsed: Boolean,
) {
    ChevronRightIcon(
        modifier = Modifier
            .size(16.dp)
            .rotate(if (collapsed) 0f else 90f),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.width(8.dp))
    Text(
        text = volume.title,
        modifier = Modifier.weight(1f),
        style = MaterialTheme.typography.titleSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    Text(
        text = "${chapterCount}章",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChapterRow(
    chapter: Chapter,
    wordCount: Int,
    active: Boolean,
    indented: Boolean,
    allowMoveToVolume: Boolean,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember(chapter.chapterId) { mutableStateOf(false) }
    val design = MaterialTheme.xttDesign
    val startIndent = if (indented) 14.dp else 0.dp
    Box(modifier = Modifier.padding(start = startIndent)) {
        if (design.isModern) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (active) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                androidx.compose.ui.graphics.Color.Transparent
                            },
                        )
                        .combinedClickable(
                            role = Role.Button,
                            onClick = onClick,
                            onLongClick = { menuExpanded = true },
                        )
                        .padding(horizontal = 6.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (active) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(16.dp)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    ChapterRowContent(
                        chapter = chapter,
                        wordCount = wordCount,
                        active = active,
                    )
                }
                EditorialHairlineDivider()
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (active) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            androidx.compose.ui.graphics.Color.Transparent
                        },
                    )
                    .combinedClickable(
                        role = Role.Button,
                        onClick = onClick,
                        onLongClick = { menuExpanded = true },
                    )
                    .padding(horizontal = if (active) 8.dp else 2.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChapterRowContent(
                    chapter = chapter,
                    wordCount = wordCount,
                    active = active,
                )
            }
        }
        AppActionMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            AppActionMenuItem(text = "重命名", onClick = { menuExpanded = false; onRename() })
            AppActionMenuItem(text = "上移", onClick = { menuExpanded = false; onMoveUp() })
            AppActionMenuItem(text = "下移", onClick = { menuExpanded = false; onMoveDown() })
            if (allowMoveToVolume) {
                AppActionMenuItem(text = "移动到分卷", onClick = { menuExpanded = false; onMove() })
            }
            AppActionMenuItem(
                text = if (chapter.section == ChapterSection.RELATED) "删除相关章节" else "删除章节",
                danger = true,
                icon = { DeleteIcon(Modifier.size(18.dp), MaterialTheme.colorScheme.error) },
                onClick = { menuExpanded = false; onDelete() },
            )
        }
    }
}

@Composable
private fun RowScope.ChapterRowContent(
    chapter: Chapter,
    wordCount: Int,
    active: Boolean,
) {
    Text(
        text = chapter.title.ifBlank { "未命名章节" },
        modifier = Modifier.weight(1f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
        color = if (active) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
    )
    Spacer(Modifier.width(12.dp))
    Text(
        text = "${wordCount}字",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun NameDialog(
    title: String,
    label: String,
    initial: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it; error = null },
                    label = { Text(label) },
                    singleLine = true,
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (value.trim().isEmpty()) error = "名称不能为空" else onConfirm(value.trim())
                },
            ) { Text("确定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun CreateChapterDialog(
    volumes: List<BookVolume>,
    chapterCounts: Map<String?, Int>,
    onDismiss: () -> Unit,
    onConfirm: (String, String?) -> Unit,
) {
    var title by remember {
        mutableStateOf(WritingChapterNaming.defaultTitle(chapterCounts[null] ?: 0))
    }
    var titleEdited by remember { mutableStateOf(false) }
    var volumeId by remember { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun selectVolume(nextVolumeId: String?) {
        volumeId = nextVolumeId
        expanded = false
        if (!titleEdited) {
            title = WritingChapterNaming.defaultTitle(chapterCounts[nextVolumeId] ?: 0)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建章节") },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        titleEdited = true
                        error = null
                    },
                    label = { Text("章节名称") },
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                Box {
                    TextButton(onClick = { expanded = true }) {
                        Text(
                            "所属分卷：${volumes.firstOrNull { it.volumeId == volumeId }?.title ?: "未分卷"}",
                        )
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        DropdownMenuItem(
                            text = { Text("未分卷") },
                            onClick = { selectVolume(null) },
                        )
                        volumes.sortedBy { it.order }.forEach { volume ->
                            DropdownMenuItem(
                                text = { Text(volume.title) },
                                onClick = { selectVolume(volume.volumeId) },
                            )
                        }
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.trim().isEmpty()) error = "章节名称不能为空"
                    else onConfirm(title.trim(), volumeId)
                },
            ) { Text("创建") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun ChoiceDialog(
    title: String,
    choices: List<Pair<String, () -> Unit>>,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                choices.forEach { (label, action) ->
                    TextButton(onClick = action, modifier = Modifier.fillMaxWidth()) {
                        Text(label, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

private fun formatDate(epochMillis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(epochMillis))
