package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.NoteType
import com.example.data.StudyCatalog
import com.example.data.UiState
import com.example.ui.components.AiPulseLoader
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.FormattedStudyText
import com.example.ui.components.LanguageSegmentedToggle
import com.example.ui.components.StudyCard
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.copyToClipboard
import com.example.ui.theme.PrimaryPurpleDeep

@Composable
fun NotesGeneratorScreen(
    notesState: UiState<String>,
    defaultLanguage: AppLanguage,
    defaultEducationLevel: String,
    onBack: () -> Unit,
    onGenerate: (String, String, String, Boolean, AppLanguage) -> Unit,
    onSaveNote: (String, String, String, String, NoteType, AppLanguage, String) -> Unit
) {
    val context = LocalContext.current
    var topic by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf(StudyCatalog.subjects.first()) }
    var selectedLevel by remember(defaultEducationLevel) { mutableStateOf(defaultEducationLevel) }
    var detailed by remember { mutableStateOf(false) }
    var language by remember(defaultLanguage) { mutableStateOf(defaultLanguage) }

    val isGenerating = notesState is UiState.Loading || notesState is UiState.Streaming

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenHeader(
            title = "AI Notes Generator",
            subtitle = "Structured headings, definitions & examples",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                StudyCard(elevationDp = 3, cornerDp = 26) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        OutlinedTextField(
                            value = topic,
                            onValueChange = { topic = it },
                            label = { Text("Enter subject or topic") },
                            placeholder = { Text("e.g., Photosynthesis, Chemical Bonding, World War II") },
                            singleLine = false,
                            maxLines = 2,
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                unfocusedBorderColor = Color.Transparent,
                                focusedBorderColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("notes_topic_input")
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Subject", style = MaterialTheme.typography.titleSmall)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(StudyCatalog.subjects) { subject ->
                                    FilterChip(
                                        selected = selectedSubject == subject,
                                        onClick = { selectedSubject = subject },
                                        label = { Text(subject) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                        )
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Class / Level", style = MaterialTheme.typography.titleSmall)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(StudyCatalog.educationLevels) { level ->
                                    FilterChip(
                                        selected = selectedLevel == level,
                                        onClick = { selectedLevel = level },
                                        label = { Text(level) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                        )
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilterChip(
                                selected = !detailed,
                                onClick = { detailed = false },
                                label = { Text("Short Notes") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("notes_short_chip"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                            FilterChip(
                                selected = detailed,
                                onClick = { detailed = true },
                                label = { Text("Detailed Notes") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("notes_detailed_chip"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Language", style = MaterialTheme.typography.titleSmall)
                            LanguageSegmentedToggle(
                                selected = language,
                                onSelect = { language = it }
                            )
                        }

                        Button(
                            onClick = {
                                onGenerate(topic.trim(), selectedSubject, selectedLevel, detailed, language)
                            },
                            enabled = !isGenerating && topic.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("notes_generate_button"),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurpleDeep)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isGenerating) "Generating Notes..." else "Generate Study Notes",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }

            item {
                when (notesState) {
                    is UiState.Idle -> Unit
                    is UiState.Loading -> {
                        AiPulseLoader(label = "Crafting structured ${if (detailed) "detailed" else "short"} notes...")
                    }
                    is UiState.Error -> {
                        ErrorStateCard(
                            message = notesState.message,
                            onRetry = {
                                onGenerate(topic.trim(), selectedSubject, selectedLevel, detailed, language)
                            }
                        )
                    }
                    is UiState.Streaming, is UiState.Success -> {
                        val content = when (notesState) {
                            is UiState.Streaming -> notesState.text
                            is UiState.Success -> notesState.data
                        }
                        val isComplete = notesState is UiState.Success
                        StudyCard(elevationDp = 3, cornerDp = 26) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isComplete) "Your Study Notes" else "Writing notes...",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = "${if (detailed) "Detailed" else "Short"} · ${language.nativeLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                FormattedStudyText(markdown = content)

                                if (isComplete) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { copyToClipboard(context, topic.ifBlank { "Notes" }, content) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("notes_copy_button"),
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Copy Notes")
                                        }
                                        Button(
                                            onClick = {
                                                onSaveNote(
                                                    topic.trim().ifBlank { "$selectedSubject Notes" },
                                                    selectedSubject,
                                                    topic.trim(),
                                                    selectedLevel,
                                                    if (detailed) NoteType.DETAILED else NoteType.SHORT,
                                                    language,
                                                    content
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("notes_save_button"),
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Save Notes")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(28.dp)) }
        }
    }
}
