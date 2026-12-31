package com.xtt.toolbox.ui.editorial

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import com.xtt.toolbox.data.model.ShelfGroup
import com.xtt.toolbox.data.model.SourceType
import com.xtt.toolbox.ui.components.AppActionMenu
import com.xtt.toolbox.ui.components.AppIconButton
import com.xtt.toolbox.ui.components.DeleteIcon
import com.xtt.toolbox.ui.components.FolderIcon
import com.xtt.toolbox.ui.components.MoreVertIcon
import com.xtt.toolbox.ui.reading.BookCover
import com.xtt.toolbox.ui.shelf.BookOrganizationActionItems
import com.xtt.toolbox.ui.shelf.HiddenBadge
import java.util.Locale

internal sealed interface EditorialWritingEntry {
    data class GroupItem(val group: ShelfGroup, val books: List<Book>) : EditorialWritingEntry
    data class BookItem(val book: Book) : EditorialWritingEntry
}

/** 瑞士刊物风写作书架：作品顺序本身反映最近创作，直接呈现编号稿件与分组通栏清单。 */
@Composable
internal fun EditorialWritingShelfContent(
    visibleBooks: List<Book>,
    visibleGroups: List<ShelfGroup>,
    entries: List<EditorialWritingEntry>,
    coverPaths: Map<String, String>,
    onCreateGroup: () -> Unit,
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
    val countSummary = if (visibleGroups.isNotEmpty()) {
        "${visibleBooks.size} 部 · ${visibleGroups.size} 组"
    } else if (visibleBooks.isNotEmpty()) {
        "${visibleBooks.size} 部"
    } else {
        null
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    ) {
        item(key = "editorial_writing_header") {
            EditorialSectionHeader(
                index = "01",
                title = "稿件与分组",
                countText = countSummary,
                modifier = Modifier.padding(bottom = 4.dp),
                trailing = {
                    AppIconButton(
                        contentDescription = "新建分组",
                        onClick = onCreateGroup,
                    ) {
                        FolderIcon(Modifier.size(20.dp))
                    }
                },
            )
        }

        if (entries.isEmpty()) {
            item(key = "editorial_writing_empty") {
                Column(
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 24.dp, vertical = 30.dp),
                ) {
                    Text(
                        text = stringResource(R.string.empty_writing_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "点击右上角「+」新建作品、从外部导入，或从阅读书架转入稿件。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            itemsIndexed(
                items = entries,
                key = { _, entry ->
                    when (entry) {
                        is EditorialWritingEntry.GroupItem -> "editorial-wgroup-${entry.group.groupId}"
                        is EditorialWritingEntry.BookItem -> "editorial-wbook-${entry.book.bookId}"
                    }
                },
            ) { index, entry ->
                val serial = String.format(Locale.US, "%02d", index + 1)
                when (entry) {
                    is EditorialWritingEntry.GroupItem -> EditorialGroupIndexRow(
                        serial = serial,
                        group = entry.group,
                        books = entry.books,
                        coverPaths = coverPaths,
                        unitLabel = "部",
                        onOpen = { onOpenGroup(entry.group) },
                        onRename = { onRenameGroup(entry.group) },
                        onToggleHidden = { onToggleGroupHidden(entry.group) },
                        onDelete = { onDeleteGroup(entry.group) },
                    )

                    is EditorialWritingEntry.BookItem -> EditorialWritingIndexRow(
                        serial = serial,
                        book = entry.book,
                        coverPath = coverPaths[entry.book.bookId],
                        groups = visibleGroups,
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EditorialWritingIndexRow(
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
    val sourceText = if (book.sourceType == SourceType.IMPORTED) {
        stringResource(R.string.writing_source_imported)
    } else {
        stringResource(R.string.writing_source_created)
    }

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
                Text(
                    text = sourceText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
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
