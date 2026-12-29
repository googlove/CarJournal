package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Formatters
import com.example.data.NoteCategory
import com.example.data.NoteEntity
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.GlassCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarmAmber
import com.example.viewmodel.AutoLogUiState

data class QuickNoteTemplate(
    val chipLabel: String,
    val title: String,
    val category: NoteCategory,
    val placeholderContent: String
)

private val quickTemplates = listOf(
    QuickNoteTemplate(
        chipLabel = "+ Заміна оливи",
        title = "Заміна моторної оливи",
        category = NoteCategory.ENGINE_OIL,
        placeholderContent = "Залито оливу: \nФільтр: \nСтан / зауваження: "
    ),
    QuickNoteTemplate(
        chipLabel = "+ Колодки / гальма",
        title = "Заміна гальмівних колодок",
        category = NoteCategory.BRAKES,
        placeholderContent = "Вісь (передні/задні): \nБренд колодок: \nСтан дисків: "
    ),
    QuickNoteTemplate(
        chipLabel = "+ Олива CVT",
        title = "Заміна оливи в варіаторі CVT",
        category = NoteCategory.CVT_OIL,
        placeholderContent = "Тип рідини CVT: \nСпосіб (часткова / повна): \nФільтр тонкої очистки: "
    ),
    QuickNoteTemplate(
        chipLabel = "+ Артикули запчастин",
        title = "Номери запчастин для замовлення",
        category = NoteCategory.SERVICE,
        placeholderContent = "Масляний фільтр: \nПовітряний фільтр: \nСалонний фільтр: \nСвічки: "
    )
)

@Composable
fun NotesScreen(
    state: AutoLogUiState,
    onAddNote: (title: String, category: NoteCategory, content: String) -> Unit,
    onEditNote: (NoteEntity) -> Unit,
    onTogglePin: (NoteEntity) -> Unit,
    onDeleteNote: (Long) -> Unit,
    contentPadding: PaddingValues
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("ALL") }

    val filteredNotes = state.notes.filter { note ->
        val matchesCategory = selectedCategory == "ALL" || note.category == selectedCategory
        val q = searchQuery.trim()
        val matchesQuery = q.isEmpty() ||
            note.title.contains(q, ignoreCase = true) ||
            note.content.contains(q, ignoreCase = true)
        matchesCategory && matchesQuery
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("notes_list"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Offline DB badge & search bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Нотатки власника",
                    style = MaterialTheme.typography.titleLarge
                )
                Surface(
                    color = EmeraldOk.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.OfflinePin,
                            contentDescription = "Офлайн база даних",
                            tint = EmeraldOk,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "БД Офлайн",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldOk
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Пошук: масло, колодки, фільтр, артикул...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Пошук нотаток") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("notes_search_input")
            )
        }

        // Quick-create templates row
        item {
            Text(
                text = "Швидкі шаблони записів",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickTemplates) { tpl ->
                    AssistChip(
                        onClick = { onAddNote(tpl.title, tpl.category, tpl.placeholderContent) },
                        label = { Text(tpl.chipLabel) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }
        }

        // Category filter chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == "ALL",
                        onClick = { selectedCategory = "ALL" },
                        label = { Text("Усі (${state.notes.size})") }
                    )
                }
                items(NoteCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat.name,
                        onClick = { selectedCategory = cat.name },
                        label = { Text(cat.titleUk) }
                    )
                }
            }
        }

        if (filteredNotes.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.EditNote,
                    title = if (state.notes.isEmpty()) "Нотаток ще немає" else "Нічого не знайдено",
                    description = "Записуйте сюди коли мінялось масло, гальмівні колодки, олива CVT, номери запчастин та контакти СТО. Усі записи зберігаються локально в офлайн базі даних.",
                    actionText = "Створити нотатку",
                    onAction = { onAddNote("", NoteCategory.ENGINE_OIL, "") }
                )
            }
        } else {
            items(filteredNotes, key = { "note_${it.id}" }) { note ->
                NoteCard(
                    note = note,
                    onClick = { onEditNote(note) },
                    onTogglePin = { onTogglePin(note) },
                    onDelete = { onDeleteNote(note.id) }
                )
            }
        }
    }
}

@Composable
private fun NoteCard(
    note: NoteEntity,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val cat = NoteCategory.fromName(note.category)
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 14.dp,
        accentTint = if (note.isPinned) WarmAmber else null,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            CategoryIconBadge(
                icon = cat.icon,
                tint = cat.color,
                contentDescription = cat.titleUk
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = cat.titleUk,
                        style = MaterialTheme.typography.labelMedium,
                        color = cat.color
                    )
                    Text(
                        text = Formatters.formatDate(note.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (note.content.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = note.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (note.odometerKm != null && note.odometerKm > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Пробіг: ${Formatters.formatKm(note.odometerKm)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    Row {
                        IconButton(onClick = onTogglePin) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = if (note.isPinned) "Відкріпити" else "Закріпити",
                                tint = if (note.isPinned) WarmAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Видалити нотатку",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
