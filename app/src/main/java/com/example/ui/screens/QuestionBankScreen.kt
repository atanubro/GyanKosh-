package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DifficultyLevel
import com.example.data.model.QuestionItem
import com.example.data.model.QuestionOrigin
import com.example.data.model.VerificationStatus
import com.example.ui.components.ArenaTopBar
import com.example.ui.theme.ArenaCrimsonWrong
import com.example.ui.theme.ArenaCyanAccent
import com.example.ui.theme.ArenaEmeraldCorrect
import com.example.ui.theme.ArenaGoldPrimary
import com.example.ui.theme.ArenaNavyDeep

@Composable
fun QuestionBankScreen(
    questions: List<QuestionItem>,
    duplicateIds: Set<String>,
    defaultLanguage: String,
    onBack: () -> Unit,
    onUpsertQuestion: (QuestionItem) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onUpdateStatus: (String, VerificationStatus) -> Unit,
    onScanDuplicates: () -> Unit,
    onImportUri: (Uri) -> Unit,
    onExportPdf: (List<QuestionItem>) -> Unit,
    onExportJson: (List<QuestionItem>) -> Unit,
    onExportCsv: (List<QuestionItem>) -> Unit,
    onExportExcel: (List<QuestionItem>) -> Unit,
    onSyncCloud: () -> Unit
) {
    BackHandler { onBack() }

    var searchQuery by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf<VerificationStatus?>(null) }
    var selectedDiff by remember { mutableStateOf<DifficultyLevel?>(null) }
    var editingQuestion by remember { mutableStateOf<QuestionItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportUri(uri)
    }

    val filtered = remember(questions, searchQuery, selectedStatus, selectedDiff) {
        val q = searchQuery.trim().lowercase()
        questions.filter { item ->
            val matchQ = q.isEmpty() ||
                item.questionText.lowercase().contains(q) ||
                item.topic.lowercase().contains(q) ||
                item.subtopic.lowercase().contains(q)
            val matchStatus = selectedStatus == null || item.verificationStatus == selectedStatus
            val matchDiff = selectedDiff == null || item.difficulty == selectedDiff
            matchQ && matchStatus && matchDiff
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = ArenaGoldPrimary,
                contentColor = ArenaNavyDeep,
                modifier = Modifier.testTag("add_question_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add new MCQ")
            }
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad)) {
            ArenaTopBar(
                title = "Question Bank (${filtered.size})",
                subtitle = "Add, Edit, Verify, Deduplicate, Import & Export",
                onBack = onBack,
                actions = {
                    IconButton(onClick = onSyncCloud, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.CloudUpload, contentDescription = "Sync bank to cloud", tint = ArenaGoldPrimary)
                    }
                }
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search questions by topic, subtopic, or text...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("question_bank_search")
            )

            // Action toolbar: Import, Export CSV/Excel/JSON, Duplicate Scanner
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    OutlinedButton(
                        onClick = {
                            filePickerLauncher.launch(arrayOf("application/json", "text/csv", "text/comma-separated-values", "application/vnd.ms-excel", "text/xml", "*/*"))
                        },
                        modifier = Modifier.testTag("import_questions_button")
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import CSV/JSON/XLS")
                    }
                }
                item {
                    OutlinedButton(onClick = onScanDuplicates, modifier = Modifier.testTag("scan_duplicates_button")) {
                        Icon(Icons.Default.FindReplace, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Scan Duplicates")
                    }
                }
                item {
                    OutlinedButton(
                        onClick = { onExportPdf(filtered) },
                        modifier = Modifier.testTag("export_bank_pdf_button")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF")
                    }
                }
                item {
                    OutlinedButton(
                        onClick = { onExportCsv(filtered) },
                        modifier = Modifier.testTag("export_bank_csv_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("CSV")
                    }
                }
                item {
                    OutlinedButton(onClick = { onExportExcel(filtered) }) { Text("Excel") }
                }
                item {
                    OutlinedButton(onClick = { onExportJson(filtered) }) { Text("JSON") }
                }
            }

            // Status & Difficulty Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(VerificationStatus.entries) { st ->
                    FilterChip(
                        selected = selectedStatus == st,
                        onClick = { selectedStatus = if (selectedStatus == st) null else st },
                        label = { Text(st.label) }
                    )
                }
                items(listOf(DifficultyLevel.EASY, DifficultyLevel.MEDIUM, DifficultyLevel.HARD, DifficultyLevel.EXPERT)) { diff ->
                    FilterChip(
                        selected = selectedDiff == diff,
                        onClick = { selectedDiff = if (selectedDiff == diff) null else diff },
                        label = { Text(diff.label) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { q ->
                    val isDup = q.id in duplicateIds
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.2.dp,
                            if (isDup) ArenaCrimsonWrong else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${q.topic} • ${q.difficulty.label} • ${q.language.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArenaCyanAccent,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (isDup) "DUPLICATE" else q.verificationStatus.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        isDup || q.verificationStatus == VerificationStatus.REPORTED -> ArenaCrimsonWrong
                                        q.verificationStatus == VerificationStatus.VERIFIED -> ArenaEmeraldCorrect
                                        else -> ArenaGoldPrimary
                                    }
                                )
                            }
                            Text(q.questionText, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Answer: ${'A' + q.correctIndex} — ${q.options[q.correctIndex]}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ArenaEmeraldCorrect,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (q.verificationStatus != VerificationStatus.VERIFIED) {
                                    IconButton(onClick = { onUpdateStatus(q.id, VerificationStatus.VERIFIED) }, modifier = Modifier.size(44.dp)) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = "Approve question", tint = ArenaEmeraldCorrect)
                                    }
                                }
                                IconButton(onClick = { onUpdateStatus(q.id, VerificationStatus.REPORTED) }, modifier = Modifier.size(44.dp)) {
                                    Icon(Icons.Default.Flag, contentDescription = "Report incorrect question", tint = ArenaGoldPrimary)
                                }
                                IconButton(onClick = { editingQuestion = q }, modifier = Modifier.size(44.dp)) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit question")
                                }
                                IconButton(onClick = { onDeleteQuestion(q.id) }, modifier = Modifier.size(44.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete question", tint = ArenaCrimsonWrong)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingQuestion != null) {
        QuestionEditorDialog(
            initial = editingQuestion,
            defaultLanguage = defaultLanguage,
            onDismiss = {
                showAddDialog = false
                editingQuestion = null
            },
            onSave = { saved ->
                onUpsertQuestion(saved)
                showAddDialog = false
                editingQuestion = null
            }
        )
    }
}

@Composable
private fun QuestionEditorDialog(
    initial: QuestionItem?,
    defaultLanguage: String,
    onDismiss: () -> Unit,
    onSave: (QuestionItem) -> Unit
) {
    var topic by remember { mutableStateOf(initial?.topic ?: "General Knowledge") }
    var stem by remember { mutableStateOf(initial?.questionText ?: "") }
    var optA by remember { mutableStateOf(initial?.optionA ?: "") }
    var optB by remember { mutableStateOf(initial?.optionB ?: "") }
    var optC by remember { mutableStateOf(initial?.optionC ?: "") }
    var optD by remember { mutableStateOf(initial?.optionD ?: "") }
    var correctIdx by remember { mutableStateOf(initial?.correctIndex ?: 0) }
    var explanation by remember { mutableStateOf(initial?.explanation ?: "") }
    var reference by remember { mutableStateOf(initial?.sourceReference ?: "Verified Custom Source") }
    var diff by remember { mutableStateOf(initial?.difficulty ?: DifficultyLevel.MEDIUM) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Verified MCQ" else "Edit MCQ") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(420.dp)) {
                item { OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = stem, onValueChange = { stem = it }, label = { Text("Question Stem") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option D") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    Text("Correct Option", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("A", "B", "C", "D").forEachIndexed { i, l ->
                            FilterChip(selected = correctIdx == i, onClick = { correctIdx = i }, label = { Text(l) })
                        }
                    }
                }
                item {
                    Text("Difficulty", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(DifficultyLevel.EASY, DifficultyLevel.MEDIUM, DifficultyLevel.HARD, DifficultyLevel.EXPERT).forEach { d ->
                            FilterChip(selected = diff == d, onClick = { diff = d }, label = { Text(d.label) })
                        }
                    }
                }
                item { OutlinedTextField(value = explanation, onValueChange = { explanation = it }, label = { Text("Explanation") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = reference, onValueChange = { reference = it }, label = { Text("Source Reference") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            }
        },
        confirmButton = {
            Button(
                enabled = stem.trim().length >= 5 && optA.isNotBlank() && optB.isNotBlank() && optC.isNotBlank() && optD.isNotBlank(),
                onClick = {
                    onSave(
                        QuestionItem(
                            id = initial?.id ?: "",
                            topic = topic.trim().ifBlank { "Custom Quiz" },
                            subtopic = initial?.subtopic ?: topic.trim(),
                            category = initial?.category ?: "Custom Topics",
                            language = initial?.language ?: defaultLanguage,
                            difficulty = diff,
                            questionText = stem.trim(),
                            optionA = optA.trim(),
                            optionB = optB.trim(),
                            optionC = optC.trim(),
                            optionD = optD.trim(),
                            correctIndex = correctIdx,
                            explanation = explanation.trim(),
                            sourceReference = reference.trim().ifBlank { "Custom Bank" },
                            verificationStatus = VerificationStatus.VERIFIED,
                            origin = initial?.origin ?: QuestionOrigin.CUSTOM
                        )
                    )
                }
            ) { Text("Save MCQ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
