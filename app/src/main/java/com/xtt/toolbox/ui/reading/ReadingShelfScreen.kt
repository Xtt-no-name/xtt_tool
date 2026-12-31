package com.xtt.toolbox.ui.reading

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xtt.toolbox.R
import com.xtt.toolbox.data.model.Book
import com.xtt.toolbox.data.model.BookFormat
import com.xtt.toolbox.data.model.ShelfGroup
import com.xtt.toolbox.data.model.ShelfType
import com.xtt.toolbox.data.model.SourceType
import com.xtt.toolbox.domain.reading.ShelfActivityOrdering
import com.xtt.toolbox.ui.components.AppActionMenu
import com.xtt.toolbox.ui.components.AppConfirmDialog
import com.xtt.toolbox.ui.components.AppIconButton
import com.xtt.toolbox.ui.components.BookIcon
import com.xtt.toolbox.ui.components.DeleteIcon
import com.xtt.toolbox.ui.components.EmptyStateCard
import com.xtt.toolbox.ui.components.FolderIcon
import com.xtt.toolbox.ui.components.ImportIcon
import com.xtt.toolbox.ui.components.MoreVertIcon
import com.xtt.toolbox.ui.components.ModernProgressBar
import com.xtt.toolbox.ui.components.SectionHeader
import com.xtt.toolbox.ui.components.ViewModeToggle
import com.xtt.toolbox.ui.shelf.BookOrganizationActionItems
import com.xtt.toolbox.ui.shelf.HiddenBadge
import com.xtt.toolbox.ui.shelf.ShelfGroupDeleteDialog
import com.xtt.toolbox.ui.shelf.ShelfGroupDetailDialog
import com.xtt.toolbox.ui.shelf.ShelfGroupGridTile
import com.xtt.toolbox.ui.shelf.ShelfGroupNameDialog
import com.xtt.toolbox.ui.shelf.ShelfGroupPickerDialog
import com.xtt.toolbox.ui.shelf.ShelfGroupRow
import com.xtt.toolbox.ui.editorial.EditorialReadingEntry
import com.xtt.toolbox.ui.editorial.EditorialReadingShelfContent
import com.xtt.toolbox.ui.theme.isModern
import com.xtt.toolbox.ui.theme.xttDesign

@Composable
fun ReadingShelfScreen(
    books: List<Book>,
    onImport: () -> Unit,
    onOpenBook: (Book) -> Unit,
    modifier: Modifier = Modifier,
    coverPaths: Map<String, String> = emptyMap(),
    onDeleteBook: (Book) -> Unit = {},
    importInProgress: Boolean = false,
    groups: List<ShelfGroup> = emptyList(),
    showHiddenContent: Boolean = true,
    onCreateGroup: (String) -> Unit = {},
    onRenameGroup: (ShelfGroup, String) -> Unit = { _, _ -> },
    onDeleteGroup: (ShelfGroup) -> Unit = {},
    onToggleGroupHidden: (ShelfGroup, Boolean) -> Unit = { _, _ -> },
    onAssignBookGroup: (Book, String?) -> Unit = { _, _ -> },
    onToggleBookHidden: (Book, Boolean) -> Unit = { _, _ -> },
    gridView: Boolean? = null,
    onGridViewChange: ((Boolean) -> Unit)? = null,
) {
    var localGridView by rememberSaveable { mutableStateOf(true) }
    val isGridView = gridView ?: localGridView
    val setGridView: (Boolean) -> Unit = { next ->
        localGridView = next
        onGridViewChange?.invoke(next)
    }
    var pendingDelete by remember { mutableStateOf<Book?>(null) }
    var groupPickerBook by remember { mutableStateOf<Book?>(null) }
    var createGroupVisible by remember { mutableStateOf(false) }
    var renamingGroup by remember { mutableStateOf<ShelfGroup?>(null) }
    var deletingGroup by remember { mutableStateOf<ShelfGroup?>(null) }
    var openedGroup by remember { mutableStateOf<ShelfGroup?>(null) }
    val design = MaterialTheme.xttDesign

    val orderedBooks = ShelfActivityOrdering.orderedBooks(books)
    val shelfGroups = groups
        .filter { it.shelfType == ShelfType.READING }
        .filter { showHiddenContent || !it.isHidden }
    val visibleBooks = orderedBooks.filter { showHiddenContent || !it.isHidden }
    val groupIds = groups.map { it.groupId }.toSet()
    val ungroupedBooks = visibleBooks.filter { it.groupId == null || it.groupId !in groupIds }
    val groupBooks = shelfGroups.associateWith { group ->
        ShelfActivityOrdering.orderedBooks(
            visibleBooks.filter { it.groupId == group.groupId },
        )
    }
    val entries = buildList {
        shelfGroups.forEach { group ->
            add(ShelfEntry.GroupItem(group, groupBooks[group].orEmpty()))
        }
        ungroupedBooks.forEach { add(ShelfEntry.BookItem(it)) }
    }.sortedByDescending { entry ->
        when (entry) {
            is ShelfEntry.GroupItem ->
                ShelfActivityOrdering.groupActivity(entry.group.groupId, books)
            is ShelfEntry.BookItem -> ShelfActivityOrdering.bookActivity(entry.book)
        }
    }

    if (design.isModern) {
        EditorialReadingShelfContent(
            visibleBooks = visibleBooks,
            shelfGroups = shelfGroups,
            entries = entries.map { entry ->
                when (entry) {
                    is ShelfEntry.GroupItem -> EditorialReadingEntry.GroupItem(entry.group, entry.books)
                    is ShelfEntry.BookItem -> EditorialReadingEntry.BookItem(entry.book)
                }
            },
            coverPaths = coverPaths,
            isGridView = isGridView,
            importInProgress = importInProgress,
            onModeChange = setGridView,
            onCreateGroup = { createGroupVisible = true },
            onImport = onImport,
            onOpenBook = onOpenBook,
            onPickGroup = { groupPickerBook = it },
            onClearGroup = { onAssignBookGroup(it, null) },
            onToggleBookHidden = { onToggleBookHidden(it, !it.isHidden) },
            onDeleteBook = { pendingDelete = it },
            onOpenGroup = { openedGroup = it },
            onRenameGroup = { renamingGroup = it },
            onToggleGroupHidden = { onToggleGroupHidden(it, !it.isHidden) },
            onDeleteGroup = { deletingGroup = it },
            modifier = modifier,
        )
    } else {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(if (isGridView) 12.dp else 24.dp),
    ) {
        item(key = "bookshelf_header") {
            if (design.isModern) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isGridView) Modifier.padding(bottom = 12.dp) else Modifier,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.my_bookshelf),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    if (visibleBooks.isNotEmpty()) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = "${visibleBooks.size} 册",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        AppIconButton(
                            contentDescription = "新建分组",
                            onClick = { createGroupVisible = true },
                        ) {
                            FolderIcon()
                        }
                        AppIconButton(
                            contentDescription = stringResource(R.string.import_book),
                            onClick = onImport,
                            enabled = !importInProgress,
                        ) {
                            ImportIcon()
                        }
                        ViewModeToggle(
                            isGrid = isGridView,
                            onModeChange = setGridView,
                        )
                    }
                }
            } else {
                SectionHeader(
                    title = stringResource(R.string.my_bookshelf),
                    modifier = if (isGridView) Modifier.padding(bottom = 12.dp) else Modifier,
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            AppIconButton(
                                contentDescription = "新建分组",
                                onClick = { createGroupVisible = true },
                            ) {
                                FolderIcon()
                            }
                            AppIconButton(
                                contentDescription = stringResource(R.string.import_book),
                                onClick = onImport,
                                enabled = !importInProgress,
                            ) {
                                ImportIcon()
                            }
                            ViewModeToggle(
                                isGrid = isGridView,
                                onModeChange = setGridView,
                            )
                        }
                    },
                )
            }
        }
        if (entries.isEmpty()) {
            item(key = "empty_bookshelf") {
                EmptyStateCard(
                    icon = { BookIcon(tint = MaterialTheme.colorScheme.primary) },
                    title = stringResource(R.string.empty_reading_title),
                    message = stringResource(R.string.empty_reading_desc),
                )
            }
        } else if (isGridView) {
            val rows = entries.chunked(2)
            items(
                items = rows,
                key = { rowEntries ->
                    "grid-row-" + rowEntries.joinToString("|") { entry ->
                        when (entry) {
                            is ShelfEntry.GroupItem -> "g:${entry.group.groupId}"
                            is ShelfEntry.BookItem -> "b:${entry.book.bookId}"
                        }
                    }
                },
            ) { rowEntries ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowEntries.forEach { entry ->
                        when (entry) {
                            is ShelfEntry.GroupItem -> ShelfGroupGridTile(
                                group = entry.group,
                                books = entry.books,
                                coverPaths = coverPaths,
                                onOpen = { openedGroup = entry.group },
                                onRename = { renamingGroup = entry.group },
                                onToggleHidden = {
                                    onToggleGroupHidden(entry.group, !entry.group.isHidden)
                                },
                                onDelete = { deletingGroup = entry.group },
                                modifier = Modifier.weight(1f),
                            )

                            is ShelfEntry.BookItem -> BookTile(
                                book = entry.book,
                                coverPath = coverPaths[entry.book.bookId],
                                groups = shelfGroups,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenBook(entry.book) },
                                onPickGroup = { groupPickerBook = entry.book },
                                onClearGroup = {
                                    onAssignBookGroup(entry.book, null)
                                },
                                onToggleHidden = {
                                    onToggleBookHidden(entry.book, !entry.book.isHidden)
                                },
                                onDelete = { pendingDelete = entry.book },
                            )
                        }
                    }
                    if (rowEntries.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(entries, key = { entry ->
                when (entry) {
                    is ShelfEntry.GroupItem -> "group-${entry.group.groupId}"
                    is ShelfEntry.BookItem -> "book-${entry.book.bookId}"
                }
            }) { entry ->
                when (entry) {
                    is ShelfEntry.GroupItem -> ShelfGroupRow(
                        group = entry.group,
                        books = entry.books,
                        coverPaths = coverPaths,
                        onOpen = { openedGroup = entry.group },
                        onRename = { renamingGroup = entry.group },
                        onToggleHidden = {
                            onToggleGroupHidden(entry.group, !entry.group.isHidden)
                        },
                        onDelete = { deletingGroup = entry.group },
                    )

                    is ShelfEntry.BookItem -> BookRow(
                        book = entry.book,
                        coverPath = coverPaths[entry.book.bookId],
                        groups = shelfGroups,
                        onClick = { onOpenBook(entry.book) },
                        onPickGroup = { groupPickerBook = entry.book },
                        onClearGroup = { onAssignBookGroup(entry.book, null) },
                        onToggleHidden = {
                            onToggleBookHidden(entry.book, !entry.book.isHidden)
                        },
                        onDelete = { pendingDelete = entry.book },
                    )
                }
            }
        }
    }
    }

    pendingDelete?.let { book ->
        AppConfirmDialog(
            title = stringResource(R.string.delete_book_title),
            message = stringResource(R.string.delete_book_message, book.title),
            confirmLabel = stringResource(R.string.delete_book_confirm),
            dismissLabel = stringResource(R.string.delete_book_cancel),
            destructive = true,
            onConfirm = {
                pendingDelete = null
                onDeleteBook(book)
            },
            onDismiss = { pendingDelete = null },
        )
    }

    if (createGroupVisible) {
        ShelfGroupNameDialog(
            title = "新建分组",
            initial = "",
            onDismiss = { createGroupVisible = false },
            onConfirm = { name ->
                createGroupVisible = false
                onCreateGroup(name)
            },
        )
    }

    renamingGroup?.let { group ->
        ShelfGroupNameDialog(
            title = "重命名分组",
            initial = group.name,
            onDismiss = { renamingGroup = null },
            onConfirm = { name ->
                renamingGroup = null
                onRenameGroup(group, name)
            },
        )
    }

    deletingGroup?.let { group ->
        ShelfGroupDeleteDialog(
            group = group,
            onDismiss = { deletingGroup = null },
            onConfirm = {
                deletingGroup = null
                onDeleteGroup(group)
            },
        )
    }

    groupPickerBook?.let { book ->
        ShelfGroupPickerDialog(
            bookTitle = book.title,
            groups = shelfGroups,
            currentGroupId = book.groupId,
            onDismiss = { groupPickerBook = null },
            onSelect = { groupId ->
                groupPickerBook = null
                onAssignBookGroup(book, groupId)
            },
        )
    }

    openedGroup?.let { group ->
        ShelfGroupDetailDialog(
            group = group,
            books = groupBooks[group].orEmpty(),
            coverPaths = coverPaths,
            onOpenBook = { book ->
                openedGroup = null
                onOpenBook(book)
            },
            groups = shelfGroups,
            onPickGroup = { book ->
                openedGroup = null
                groupPickerBook = book
            },
            onClearGroup = { book ->
                openedGroup = null
                onAssignBookGroup(book, null)
            },
            onToggleBookHidden = { book ->
                onToggleBookHidden(book, !book.isHidden)
            },
            onDeleteBook = { book ->
                openedGroup = null
                pendingDelete = book
            },
            onDismiss = { openedGroup = null },
        )
    }
}

private sealed interface ShelfEntry {
    data class GroupItem(val group: ShelfGroup, val books: List<Book>) : ShelfEntry
    data class BookItem(val book: Book) : ShelfEntry
}

@Composable
private fun BookTile(
    book: Book,
    coverPath: String?,
    groups: List<ShelfGroup>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onPickGroup: () -> Unit,
    onClearGroup: () -> Unit,
    onToggleHidden: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember(book.bookId) { mutableStateOf(false) }
    val longClickLabel = stringResource(R.string.book_actions)
    val design = MaterialTheme.xttDesign

    Box(modifier = modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClickLabel = stringResource(R.string.continue_reading),
                    onLongClickLabel = longClickLabel,
                    role = Role.Button,
                    onLongClick = { menuExpanded = true },
                    onClick = onClick,
                ),
            shape = RoundedCornerShape(
                if (design.isModern) design.tileCornerRadius else 16.dp,
            ),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = design.cardElevation),
            border = androidx.compose.foundation.BorderStroke(
                design.cardBorderWidth,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = design.cardBorderAlpha),
            ),
        ) {
            Column(Modifier.padding(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.72f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center,
                ) {
                    BookCover(
                        coverPath = coverPath,
                        modifier = Modifier.fillMaxSize(),
                        iconSize = 36.dp,
                    )
                    if (book.isHidden) {
                        HiddenBadge(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleSmall,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = sourceLabel(book),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(if (design.isModern) 6.dp else 4.dp))
                if (design.isModern) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ModernProgressBar(
                            progress = progress(book),
                            modifier = Modifier.weight(1f),
                            height = 3.dp,
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = progressLabel(book),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    Text(
                        text = progressLabel(book),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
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

@Composable
internal fun BookRow(
    book: Book,
    coverPath: String?,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    showDelete: Boolean = true,
    groups: List<ShelfGroup> = emptyList(),
    onPickGroup: () -> Unit = {},
    onClearGroup: () -> Unit = {},
    onToggleHidden: () -> Unit = {},
) {
    var menuExpanded by remember(book.bookId) { mutableStateOf(false) }
    val deleteDescription = stringResource(R.string.delete_book_action, book.title)
    val design = MaterialTheme.xttDesign
    Box {
        Card(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(
                if (design.isModern) design.tileCornerRadius else 16.dp,
            ),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = design.cardElevation),
            border = androidx.compose.foundation.BorderStroke(
                design.cardBorderWidth,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = design.cardBorderAlpha),
            ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BookCover(
                    coverPath = coverPath,
                    modifier = Modifier.size(44.dp, 58.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = book.title,
                            modifier = Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (book.isHidden) {
                            Spacer(Modifier.width(4.dp))
                            HiddenBadge()
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = sourceLabel(book),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = progressLabel(book),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (design.isModern) {
                        Spacer(Modifier.height(4.dp))
                        ModernProgressBar(
                            progress = progress(book),
                            modifier = Modifier.fillMaxWidth(0.6f),
                            height = 3.dp,
                        )
                    }
                }
                if (design.isModern) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Text(
                            text = stringResource(R.string.continue_reading),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.continue_reading),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(36.dp),
                ) {
                    MoreVertIcon(Modifier.size(18.dp))
                }
                if (showDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(32.dp)
                            .semantics { contentDescription = deleteDescription },
                    ) {
                        DeleteIcon(
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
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

private fun progress(book: Book): Float =
    (book.readingPosition?.percent ?: 0f).coerceIn(0f, 1f)

@Composable
private fun progressLabel(book: Book): String {
    val percent = progress(book) * 100f
    return stringResource(R.string.book_progress, percent)
}

@Composable
private fun sourceLabel(book: Book): String = when {
    book.format == BookFormat.TXT && book.sourceType == SourceType.IMPORTED ->
        stringResource(R.string.book_source_txt_imported)

    book.format == BookFormat.TXT && book.sourceType == SourceType.CREATED ->
        stringResource(R.string.book_source_txt_created)

    book.format == BookFormat.DRAFT -> stringResource(R.string.format_draft)

    else -> "${book.format.name} · ${book.sourceType.name}"
}
