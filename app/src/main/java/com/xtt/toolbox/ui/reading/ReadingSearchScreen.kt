package com.xtt.toolbox.ui.reading

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.xtt.toolbox.R
import com.xtt.toolbox.data.model.Book
import com.xtt.toolbox.domain.search.ReadingSearchRules
import com.xtt.toolbox.domain.reading.ReadingShelfOrdering
import com.xtt.toolbox.ui.components.BackArrowIcon
import com.xtt.toolbox.ui.components.SearchIcon
import com.xtt.toolbox.ui.editorial.EditorialHairlineDivider
import com.xtt.toolbox.ui.editorial.EditorialSectionHeader
import com.xtt.toolbox.ui.theme.isModern
import com.xtt.toolbox.ui.theme.xttDesign

@Composable
fun ReadingSearchTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
) {
    val design = MaterialTheme.xttDesign
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    BackArrowIcon()
                }
                if (design.isModern) {
                    ReadingSearchInput(
                        query = query,
                        onQueryChange = onQueryChange,
                        onSubmit = onSubmit,
                        focusRequester = focusRequester,
                        modern = true,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                    )
                } else {
                    ReadingSearchInput(
                        query = query,
                        onQueryChange = onQueryChange,
                        onSubmit = onSubmit,
                        focusRequester = focusRequester,
                        modern = false,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (design.isModern) {
                EditorialHairlineDivider(strong = true)
            } else if (design.showTopBarDivider) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                )
            }
        }
    }
}

@Composable
private fun ReadingSearchInput(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    focusRequester: FocusRequester,
    modern: Boolean,
    modifier: Modifier = Modifier,
) {
    val trailingIcon: (@Composable () -> Unit)? = if (query.isNotEmpty()) {
        {
            IconButton(onClick = { onQueryChange("") }) {
                Text("×", style = MaterialTheme.typography.titleLarge)
            }
        }
    } else {
        null
    }
    if (modern) {
        TextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = modifier.focusRequester(focusRequester),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.reading_search_hint)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
            trailingIcon = trailingIcon,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
            ),
        )
    } else {
        TextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = modifier.focusRequester(focusRequester),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.reading_search_hint)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
            trailingIcon = trailingIcon,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                unfocusedIndicatorColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        )
    }
}

@Composable
fun ReadingSearchScreen(
    books: List<Book>,
    coverPaths: Map<String, String>,
    query: String,
    history: List<String>,
    historyEnabled: Boolean,
    onOpenBook: (Book) -> Unit,
    onHistoryClick: (String) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = MaterialTheme.xttDesign
    val normalizedQuery = query.trim()
    val orderedBooks = ReadingShelfOrdering.ordered(books)
    val results = if (normalizedQuery.isEmpty()) {
        emptyList()
    } else {
        orderedBooks.filter { ReadingSearchRules.matches(it.title, normalizedQuery) }
    }

    if (normalizedQuery.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            if (historyEnabled && history.isNotEmpty()) {
                if (design.isModern) {
                    EditorialSectionHeader(
                        index = "01",
                        title = stringResource(R.string.reading_search_history),
                        trailing = {
                            TextButton(onClick = onClearHistory) {
                                Text(stringResource(R.string.reading_search_clear))
                            }
                        },
                    )
                    SearchHistoryEntries(
                        history = history,
                        onHistoryClick = onHistoryClick,
                        modern = true,
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.reading_search_history),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        TextButton(onClick = onClearHistory) {
                            Text(stringResource(R.string.reading_search_clear))
                        }
                    }
                    SearchHistoryEntries(
                        history = history,
                        onHistoryClick = onHistoryClick,
                        modern = false,
                    )
                }
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.reading_search_empty_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    } else if (results.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.reading_search_no_result),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(results, key = { it.bookId }) { book ->
                BookRow(
                    book = book,
                    coverPath = coverPaths[book.bookId],
                    onClick = { onOpenBook(book) },
                    onDelete = {},
                    showDelete = false,
                )
            }
        }
    }
}

@Composable
private fun SearchHistoryEntries(
    history: List<String>,
    onHistoryClick: (String) -> Unit,
    modern: Boolean,
) {
    Column {
        history.forEach { term ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onHistoryClick(term) }
                    .padding(vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchIcon(
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = term,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            if (modern) {
                EditorialHairlineDivider()
            }
        }
    }
}
