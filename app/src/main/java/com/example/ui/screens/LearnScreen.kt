package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.NoteType
import com.example.data.SavedNote
import com.example.data.StudyCatalog
import com.example.ui.Screen
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StudyCard
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelButterDark
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelMintDark
import com.example.ui.theme.PastelPurpleSoft
import com.example.ui.theme.PastelSky
import com.example.ui.theme.PastelSkyDark
import com.example.ui.theme.PrimaryPurpleDeep

@Composable
fun LearnScreen(
    notes: List<SavedNote>,
    darkMode: Boolean,
    onNavigate: (Screen) -> Unit,
    onOpenNote: (String) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }

    val filters = listOf("All") + StudyCatalog.subjects.take(6)
    val filteredNotes = remember(notes, search, selectedFilter) {
        notes.filter { note ->
            val matchSubject = selectedFilter == "All" || note.subject.equals(selectedFilter, ignoreCase = true)
            val matchSearch = search.isBlank() ||
                note.title.contains(search, ignoreCase = true) ||
                note.topic.contains(search, ignoreCase = true) ||
                note.subject.contains(search, ignoreCase = true)
            matchSubject && matchSearch
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Learn & Library",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Tools and saved AI study notes in one place",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Quick Tools Row
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                item { QuickToolPill("Solver", Icons.Rounded.CameraAlt, PastelPurpleSoft, PrimaryPurpleDeep, darkMode) { onNavigate(Screen.Solver) } }
                item { QuickToolPill("Notes", Icons.Rounded.Description, PastelMint, PastelMintDark, darkMode) { onNavigate(Screen.Notes) } }
                item { QuickToolPill("Quiz", Icons.Rounded.Quiz, PastelSky, PastelSkyDark, darkMode) { onNavigate(Screen.Quiz) } }
                item { QuickToolPill("Mock Test", Icons.Rounded.Timer, PastelButter, PastelButterDark, darkMode) { onNavigate(Screen.MockTest) } }
            }
        }

        // Search
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search saved notes & solutions...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("learn_search_input")
            )
        }

        // Subject Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { f ->
                    FilterChip(
                        selected = selectedFilter == f,
                        onClick = { selectedFilter = f },
                        label = { Text(f) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        }

        item {
            Text(
                text = "Saved Notes & Solutions (${filteredNotes.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (filteredNotes.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Description,
                    title = if (notes.isEmpty()) "No saved notes yet" else "No matching notes",
                    subtitle = if (notes.isEmpty()) {
                        "Create structured notes or save solved questions from AI Question Solver."
                    } else {
                        "Try clearing your search or choosing another subject."
                    },
                    actionLabel = "Create AI Notes",
                    onAction = { onNavigate(Screen.Notes) }
                )
            }
        } else {
            items(filteredNotes, key = { it.id }) { note ->
                StudyCard(
                    onClick = { onOpenNote(note.id) },
                    elevationDp = 2,
                    cornerDp = 22,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (note.noteType == NoteType.SOLVED_QUESTION.name) {
                                    Icons.Rounded.CameraAlt
                                } else {
                                    Icons.Rounded.Description
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = note.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${note.subject} · ${NoteType.fromRaw(note.noteType).label} · ${AppLanguage.fromRaw(note.language).nativeLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        IconButton(onClick = { onDeleteNote(note.id) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete note",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickToolPill(
    label: String,
    icon: ImageVector,
    bg: Color,
    accent: Color,
    darkMode: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (darkMode) MaterialTheme.colorScheme.surfaceVariant else bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (darkMode) MaterialTheme.colorScheme.primary else accent,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (darkMode) MaterialTheme.colorScheme.onSurface else accent
            )
        }
    }
}
