package com.xtt.toolbox.ui.editorial

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xtt.toolbox.R
import com.xtt.toolbox.data.model.Book
import com.xtt.toolbox.data.model.BookFormat
import com.xtt.toolbox.data.model.ShelfGroup
import com.xtt.toolbox.data.model.SourceType
import com.xtt.toolbox.ui.components.AppActionMenu
import com.xtt.toolbox.ui.components.AppIconButton
import com.xtt.toolbox.ui.components.DeleteIcon
import com.xtt.toolbox.ui.components.FolderIcon
import com.xtt.toolbox.ui.components.ImportIcon
import com.xtt.toolbox.ui.components.MoreVertIcon
import com.xtt.toolbox.ui.components.ViewModeToggle
import com.xtt.toolbox.ui.reading.BookCover
import com.xtt.toolbox.ui.shelf.BookOrganizationActionItems
import com.xtt.toolbox.ui.shelf.GroupActionItems
import com.xtt.toolbox.ui.shelf.HiddenBadge
import com.xtt.toolbox.ui.shelf.ShelfGroupCover
import java.util.Locale

internal sealed interface EditorialReadingEntry {
    data class GroupItem(val group: ShelfGroup, val books: List<Book>) : EditorialReadingEntry
    data class BookItem(val book: Book) : EditorialReadingEntry
}

/** 瑞士刊物风阅读书架：书籍顺序本身反映最近阅读，直接呈现无框杂志书封陈列架与编号目录清单。 */
@Composable
internal fun EditorialReadingShelfContent(
    visibleBooks: List<Book>,
    shelfGroups: List<ShelfGroup>,
    entries: List<EditorialReadingEntry>,
    coverPaths: Map<String, String>,
    isGridView: Boolean,
    importInProgress: Boolean,
    onModeChange: (Boolean) -> Unit,
    onCreateGroup: () -> Unit,
    onImport: () -> Unit,
    onOpenBook: (Book) -> Unit,
    onPickGroup: (Book) -> Unit,
    onClearGroup: (Book) -> Unit,
    onToggleBookHidden: (Book) -> Unit,
    onDeleteBook: (Book) -> Unit,
    onOpenGroup: (ShelfGroup) -> Unit,
    onRenameGroup: (ShelfGroup) -> Unit,
    onToggleGroupHidden: (ShelfGroup) -> Unit,
    onDeleteGroup: (ShelfGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    val countSummary = if (shelfGroups.isNotEmpty()) {
        "${visibleBooks.size} 册 · ${shelfGroups.size} 组"
    } else if (visibleBooks.isNotEmpty()) {
        "${visibleBooks.size} 册"
    } else {
        null
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(if (isGridView) 18.dp else 0.dp),
    ) {
        item(key = "editorial_reading_library_header") {
            EditorialSectionHeader(
                index = "01",
                title = stringResource(R.string.my_bookshelf),
                countText = countSummary,
                modifier = Modifier.padding(bottom = if (isGridView) 2.dp else 4.dp),
                trailing = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        AppIconButton(
                            contentDescription = "新建分组",
                            onClick = onCreateGroup,
                        ) {
                            FolderIcon(Modifier.size(20.dp))
                        }
                        AppIconButton(
                            contentDescription = stringResource(R.string.import_book),
                            onClick = onImport,
                            enabled = !importInProgress,
                        ) {
                            ImportIcon(Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(2.dp))
                        ViewModeToggle(
                            isGrid = isGridView,
                            onModeChange = onModeChange,
                        )
                    }
                },
            )
        }

        if (entries.isEmpty()) {
            item(key = "editorial_reading_empty") {
                EditorialReadingEmptyBlock(
                    importInProgress = importInProgress,
                    onImport = onImport,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        } else if (isGridView) {
            val rows = entries.chunked(2)
            items(
                items = rows,
                key = { rowEntries ->
                    "editorial-grid-" + rowEntries.joinToString("|") { entry ->
                        when (entry) {
                            is EditorialReadingEntry.GroupItem -> "g:${entry.group.groupId}"
                            is EditorialReadingEntry.BookItem -> "b:${entry.book.bookId}"
                        }
                    }
                },
            ) { rowEntries ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    rowEntries.forEach { entry ->
                        when (entry) {
                            is EditorialReadingEntry.GroupItem -> EditorialGroupGridItem(
                                group = entry.group,
                                books = entry.books,
                                coverPaths = coverPaths,
                                onOpen = { onOpenGroup(entry.group) },
                                onRename = { onRenameGroup(entry.group) },
                                onToggleHidden = { onToggleGroupHidden(entry.group) },
                                onDelete = { onDeleteGroup(entry.group) },
                                modifier = Modifier.weight(1f),
                            )

                            is EditorialReadingEntry.BookItem -> EditorialBookGridItem(
                                book = entry.book,
                                coverPath = coverPaths[entry.book.bookId],
                                groups = shelfGroups,
                                onOpen = { onOpenBook(entry.book) },
                                onPickGroup = { onPickGroup(entry.book) },
                                onClearGroup = { onClearGroup(entry.book) },
                                onToggleHidden = { onToggleBookHidden(entry.book) },
                                onDelete = { onDeleteBook(entry.book) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    if (rowEntries.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            itemsIndexed(
                items = entries,
                key = { _, entry ->
                    when (entry) {
                        is EditorialReadingEntry.GroupItem -> "editorial-group-${entry.group.groupId}"
                        is EditorialReadingEntry.BookItem -> "editorial-book-${entry.book.bookId}"
                    }
                },
            ) { index, entry ->
                val serial = String.format(Locale.US, "%02d", index + 1)
                when (entry) {
                    is EditorialReadingEntry.GroupItem -> EditorialGroupIndexRow(
                        serial = serial,
                        group = entry.group,
                        books = entry.books,
                        coverPaths = coverPaths,
                        unitLabel = "册",
                        onOpen = { onOpenGroup(entry.group) },
                        onRename = { onRenameGroup(entry.group) },
                        onToggleHidden = { onToggleGroupHidden(entry.group) },
                        onDelete = { onDeleteGroup(entry.group) },
                    )

                    is EditorialReadingEntry.BookItem -> EditorialBookIndexRow(
                        serial = serial,
                        book = entry.book,
                        coverPath = coverPaths[entry.book.bookId],
                        groups = shelfGroups,
                        onOpen = { onOpenBook(entry.book) },
                        onPickGroup = { onPickGroup(entry.book) },
                        onClearGroup = { onClearGroup(entry.book) },
                        onToggleHidden = { onToggleBookHidden(entry.book) },
                        onDelete = { onDeleteBook(entry.book) },
                    )
                }
                EditorialHairlineDivider()
            }
        }
    }
}

/** 无框杂志陈列架书籍项：突出书封与底缘细进度条，下方紧接清晰排印文字。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EditorialBookGridItem(
    book: Book,
    coverPath: String?,
    groups: List<ShelfGroup>,
    onOpen: () -> Unit,
    onPickGroup: () -> Unit,
    onClearGroup: () -> Unit,
    onToggleHidden: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember(book.bookId) { mutableStateOf(false) }
    val progressValue = readingProgress(book)
    val percentText = String.format(Locale.US, "%.0f%%", progressValue * 100f)

    Box(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClickLabel = stringResource(R.string.continue_reading),
                    onLongClickLabel = stringResource(R.string.book_actions),
                    role = Role.Button,
                    onClick = onOpen,
                    onLongClick = { menuExpanded = true },
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.72f),
            ) {
                BookCover(
                    coverPath = coverPath,
                    modifier = Modifier.fillMaxSize(),
                    iconSize = 34.dp,
                )
                if (book.isHidden) {
                    HiddenBadge(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                    )
                }
                EditorialProgressLine(
                    progress = progressValue,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    height = 2.dp,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = book.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = editorialFormatTag(book),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    text = percentText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                )
            }
        }
        AppActionMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            BookOrganizationActionItems(
                book = book,
                groups = groups,
                onPickGroup = {
                    menuExpanded = false
                    onPickGroup()
                },
                onClearGroup = {
                    menuExpanded = false
                    onClearGroup()
                },
                onToggleHidden = {
                    menuExpanded = false
                    onToggleHidden()
                },
                onDelete = {
                    menuExpanded = false
                    onDelete()
                },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EditorialGroupGridItem(
    group: ShelfGroup,
    books: List<Book>,
    coverPaths: Map<String, String>,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onToggleHidden: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember(group.groupId) { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    role = Role.Button,
                    onClick = onOpen,
                    onLongClick = { menuExpanded = true },
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.72f),
            ) {
                ShelfGroupCover(
                    books = books,
                    coverPaths = coverPaths,
                    modifier = Modifier.fillMaxSize(),
                    emptyIconSize = 30.dp,
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xB818181B))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d", books.size),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = Color(0xFFEAEAE6),
                    )
                }
                if (group.isHidden) {
                    HiddenBadge(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = group.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "分组 · ${books.size} 册",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AppActionMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            GroupActionItems(
                group = group,
                onRename = {
                    menuExpanded = false
                    onRename()
                },
                onToggleHidden = {
                    menuExpanded = false
                    onToggleHidden()
                },
                onDelete = {
                    menuExpanded = false
                    onDelete()
                },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EditorialBookIndexRow(
    serial: String,
    book: Book,
    coverPath: String?,
    groups: List<ShelfGroup>,
    onOpen: () -> Unit,
    onPickGroup: () -> Unit,
    onClearGroup: () -> Unit,
    onToggleHidden: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember(book.bookId) { mutableStateOf(false) }
    val deleteDescription = stringResource(R.string.delete_book_action, book.title)
    val progressValue = readingProgress(book)
    val percentText = String.format(Locale.US, "%.1f%%", progressValue * 100f)

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    role = Role.Button,
                    onClick = onOpen,
                    onLongClick = { menuExpanded = true },
                )
                .padding(vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = serial,
                modifier = Modifier.width(26.dp),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BookCover(
                coverPath = coverPath,
                modifier = Modifier.size(width = 40.dp, height = 54.dp),
                iconSize = 18.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = book.title,
                        modifier = Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (book.isHidden) {
                        Spacer(Modifier.width(6.dp))
                        HiddenBadge()
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = editorialFormatTag(book),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = percentText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Spacer(Modifier.height(6.dp))
                EditorialProgressLine(
                    progress = progressValue,
                    modifier = Modifier.fillMaxWidth(0.72f),
                    height = 2.dp,
                )
            }
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(34.dp),
            ) {
                MoreVertIcon(Modifier.size(18.dp))
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(32.dp)
                    .semantics { contentDescription = deleteDescription },
            ) {
                DeleteIcon(
                    modifier = Modifier.size(17.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        AppActionMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            BookOrganizationActionItems(
                book = book,
                groups = groups,
                onPickGroup = {
                    menuExpanded = false
                    onPickGroup()
                },
                onClearGroup = {
                    menuExpanded = false
                    onClearGroup()
                },
                onToggleHidden = {
                    menuExpanded = false
                    onToggleHidden()
                },
                onDelete = {
                    menuExpanded = false
                    onDelete()
                },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun EditorialGroupIndexRow(
    serial: String,
    group: ShelfGroup,
    books: List<Book>,
    coverPaths: Map<String, String>,
    unitLabel: String,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onToggleHidden: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember(group.groupId) { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    role = Role.Button,
                    onClick = onOpen,
                    onLongClick = { menuExpanded = true },
                )
                .padding(vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = serial,
                modifier = Modifier.width(26.dp),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ShelfGroupCover(
                books = books,
                coverPaths = coverPaths,
                modifier = Modifier.size(width = 40.dp, height = 54.dp),
                emptyIconSize = 18.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = group.name,
                        modifier = Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (group.isHidden) {
                        Spacer(Modifier.width(6.dp))
                        HiddenBadge()
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "分组 · ${books.size} $unitLabel",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(34.dp),
            ) {
                MoreVertIcon(Modifier.size(18.dp))
            }
        }
        AppActionMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            GroupActionItems(
                group = group,
                onRename = {
                    menuExpanded = false
                    onRename()
                },
                onToggleHidden = {
                    menuExpanded = false
                    onToggleHidden()
                },
                onDelete = {
                    menuExpanded = false
                    onDelete()
                },
            )
        }
    }
}

@Composable
private fun EditorialReadingEmptyBlock(
    importInProgress: Boolean,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 24.dp, vertical = 30.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = stringResource(R.string.empty_reading_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.empty_reading_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(18.dp))
        EditorialPrimaryButton(
            text = "${stringResource(R.string.import_book)} →",
            enabled = !importInProgress,
            onClick = onImport,
        )
    }
}

private fun readingProgress(book: Book): Float =
    (book.readingPosition?.percent ?: 0f).coerceIn(0f, 1f)

private fun editorialFormatTag(book: Book): String = when {
    book.format == BookFormat.TXT && book.sourceType == SourceType.IMPORTED -> "TXT · LOCAL"
    book.format == BookFormat.TXT && book.sourceType == SourceType.CREATED -> "TXT · DRAFT"
    book.format == BookFormat.MARKDOWN -> "MARKDOWN"
    book.format == BookFormat.EPUB -> "EPUB"
    book.format == BookFormat.DRAFT -> "DRAFT"
    else -> book.format.name
}
