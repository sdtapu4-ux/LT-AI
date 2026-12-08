package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DocumentEntity
import com.example.domain.model.SearchResultItem
import com.example.domain.model.StudySubject
import com.example.domain.model.WritingTemplate
import com.example.ui.components.GlowingActionButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess

@Composable
fun PdfAssistantScreen(
    documents: List<DocumentEntity>,
    onBack: () -> Unit,
    onUploadDocument: (Uri) -> Unit,
    onDeleteDocument: (DocumentEntity) -> Unit,
    onAskDocumentQuestion: (doc: DocumentEntity, prompt: String) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var questionInput by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> uri?.let(onUploadDocument) }
    )

    val filteredDocs = remember(documents, searchQuery) {
        if (searchQuery.isBlank()) documents
        else documents.filter {
            it.fileName.contains(searchQuery, ignoreCase = true) ||
                it.extractedPreview.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("pdf_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("PDF & Document RAG", style = MaterialTheme.typography.headlineMedium)
                    Text("PDF, TXT, MD & DOCX • Chunking & Qdrant Vector Indexing", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            GlowingActionButton(
                text = "Pick PDF / TXT / MD / DOCX",
                onClick = {
                    picker.launch(
                        arrayOf(
                            "application/pdf",
                            "text/plain",
                            "text/markdown",
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                        )
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.UploadFile, null, tint = androidx.compose.ui.graphics.Color.White) },
                modifier = Modifier.fillMaxWidth().testTag("pdf_pick_button")
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search extracted documents...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filteredDocs.isEmpty()) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.PictureAsPdf, null, tint = CyanGlow, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("No documents indexed yet", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Pick a PDF, Markdown, TXT, or DOCX file to extract text, inspect pages, summarize, and ask RAG questions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredDocs, key = { it.id }) { doc ->
                LiquidGlassCard(
                    highlightBorder = selectedDoc?.id == doc.id,
                    onClick = { selectedDoc = doc },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(doc.fileName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${doc.pageCount} page(s) • ${doc.chunkCount} chunks • ${doc.status}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (doc.isIndexedRemote) EmeraldSuccess else CyanGlow
                            )
                        }
                        IconButton(onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Summary Export: ${doc.fileName}")
                                putExtra(Intent.EXTRA_TEXT, doc.extractedPreview.take(4000))
                            }
                            context.startActivity(Intent.createChooser(share, "Export Document Text"))
                        }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Export")
                        }
                        IconButton(onClick = {
                            if (selectedDoc?.id == doc.id) selectedDoc = null
                            onDeleteDocument(doc)
                        }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete Document", tint = CoralError)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = doc.extractedPreview.take(240),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            onAskDocumentQuestion(doc, "Summarize this document (${doc.fileName}) with key points:\n\n${doc.extractedPreview.take(5000)}")
                        }) { Text("Summarize") }
                        OutlinedButton(onClick = {
                            onAskDocumentQuestion(doc, "Extract the main key points and references from ${doc.fileName}:\n\n${doc.extractedPreview.take(5000)}")
                        }) { Text("Key Points") }
                    }
                }
            }
        }

        selectedDoc?.let { doc ->
            item {
                LiquidGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Text("Ask about ${doc.fileName}", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = questionInput,
                        onValueChange = { questionInput = it },
                        placeholder = { Text("Ask a question grounded in this document...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (questionInput.isNotBlank()) {
                                onAskDocumentQuestion(
                                    doc,
                                    "Answer strictly based on '${doc.fileName}'. If not found, say so.\n\nDocument excerpt:\n${doc.extractedPreview.take(5000)}\n\nQuestion: $questionInput"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Ask LT AI with Document Context")
                    }
                }
            }
        }
    }
}

@Composable
fun AiToolsScreen(
    webSearchResults: List<SearchResultItem>,
    webSearchMessage: String?,
    isSearchingWeb: Boolean,
    onBack: () -> Unit,
    onRunWebSearch: (String) -> Unit,
    onLaunchToolPrompt: (title: String, prompt: String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Study", "Writing", "Coding", "Web Search")

    Column(modifier = Modifier.fillMaxSize().testTag("tools_screen")) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("LT AI Tools Studio", style = MaterialTheme.typography.headlineMedium)
        }

        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label) }
                )
            }
        }

        when (selectedTab) {
            0 -> StudyToolsTab(onLaunchToolPrompt)
            1 -> WritingToolsTab(onLaunchToolPrompt)
            2 -> CodingToolsTab(onLaunchToolPrompt)
            3 -> WebSearchTab(
                results = webSearchResults,
                message = webSearchMessage,
                isSearching = isSearchingWeb,
                onSearch = onRunWebSearch,
                onOpenInChat = { item ->
                    onLaunchToolPrompt(
                        "Search Summary: ${item.title}",
                        "Summarize and analyze this verified web source:\nTitle: ${item.title}\nURL: ${item.url}\nPublished: ${item.publishedDate ?: "N/A"}\nSnippet: ${item.snippet}"
                    )
                }
            )
        }
    }
}

@Composable
private fun StudyToolsTab(onLaunch: (String, String) -> Unit) {
    var selectedSubject by remember { mutableStateOf(StudySubject.MATHEMATICS) }
    var topicInput by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("Step-by-step explanation") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("9 Study Subjects (Bengali & English)", style = MaterialTheme.typography.titleLarge)
        }
        items(StudySubject.entries.chunked(3)) { rowSubjects ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                rowSubjects.forEach { subj ->
                    LiquidGlassCard(
                        highlightBorder = selectedSubject == subj,
                        onClick = { selectedSubject = subj },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.School, null, tint = CyanGlow, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(subj.titleEn, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(subj.titleBn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
        }
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Study Mode", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Step-by-step explanation", "Formula breakdown", "Problem solving", "Grammar & writing").forEach { m ->
                        FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = topicInput,
                    onValueChange = { topicInput = it },
                    label = { Text("Enter topic or question in ${selectedSubject.titleEn}") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4
                )
                Spacer(Modifier.height(10.dp))
                GlowingActionButton(
                    text = "Study with LT AI",
                    onClick = {
                        val q = topicInput.ifBlank { "Teach me a foundational concept in ${selectedSubject.titleEn}" }
                        onLaunch(
                            "${selectedSubject.titleEn} Study",
                            "[AI Study Assistant • Subject: ${selectedSubject.titleEn} (${selectedSubject.titleBn}) • Mode: $mode]\nClearly communicate any uncertainty.\n\nQuestion: $q"
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun WritingToolsTab(onLaunch: (String, String) -> Unit) {
    var selectedTemplate by remember { mutableStateOf(WritingTemplate.PARAGRAPH) }
    var topic by remember { mutableStateOf("") }
    var lang by remember { mutableStateOf("English") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("12 Bilingual Writing Tools", style = MaterialTheme.typography.titleLarge)
        }
        items(WritingTemplate.entries.chunked(2)) { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { tpl ->
                    LiquidGlassCard(
                        highlightBorder = selectedTemplate == tpl,
                        onClick = { selectedTemplate = tpl },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.EditNote, null, tint = ElectricViolet, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(tpl.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(tpl.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    }
                }
            }
        }
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("English", "Bengali (বাংলা)", "Bilingual").forEach { l ->
                        FilterChip(selected = lang == l, onClick = { lang = l }, label = { Text(l) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Topic / Source Text for ${selectedTemplate.title}") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 5
                )
                Spacer(Modifier.height(10.dp))
                GlowingActionButton(
                    text = "Generate ${selectedTemplate.title}",
                    onClick = {
                        val content = topic.ifBlank { "Sample topic for ${selectedTemplate.title}" }
                        onLaunch(
                            selectedTemplate.title,
                            "[Writing Studio • ${selectedTemplate.title} • Language: $lang]\n${selectedTemplate.systemHint}:\n\n$content"
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun CodingToolsTab(onLaunch: (String, String) -> Unit) {
    val languages = listOf("Kotlin", "Java", "Python", "C", "C++", "JavaScript", "TypeScript", "HTML", "CSS", "SQL", "Dart")
    val tasks = listOf("Generate Code", "Explain Code", "Bug Analysis", "Error Explanation", "Format & Refactor", "Programming Lesson")
    var selectedLang by remember { mutableStateOf("Kotlin") }
    var selectedTask by remember { mutableStateOf("Generate Code") }
    var codeOrPrompt by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Code, null, tint = CyanGlow)
                    Text("AI Coding Assistant (11 Languages)", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(8.dp))
                StatusPill(label = "Safety: Untrusted code is never auto-executed", color = EmeraldSuccess)
                Spacer(Modifier.height(10.dp))
                Text("Language", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    languages.forEach { lang ->
                        FilterChip(selected = selectedLang == lang, onClick = { selectedLang = lang }, label = { Text(lang) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Action", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tasks.forEach { t ->
                        FilterChip(selected = selectedTask == t, onClick = { selectedTask = t }, label = { Text(t) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = codeOrPrompt,
                    onValueChange = { codeOrPrompt = it },
                    label = { Text("Describe task or paste $selectedLang code") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 8
                )
                Spacer(Modifier.height(12.dp))
                GlowingActionButton(
                    text = "Run $selectedTask ($selectedLang)",
                    onClick = {
                        val req = codeOrPrompt.ifBlank { "Show idiomatic $selectedLang best practices with syntax-highlighted examples." }
                        onLaunch(
                            "$selectedLang • $selectedTask",
                            "[Coding Assistant • Language: $selectedLang • Task: $selectedTask]\nProvide clean syntax-highlighted markdown code blocks. Never claim execution.\n\n$req"
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun WebSearchTab(
    results: List<SearchResultItem>,
    message: String?,
    isSearching: Boolean,
    onSearch: (String) -> Unit,
    onOpenInChat: (SearchResultItem) -> Unit
) {
    var query by remember { mutableStateOf("") }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Public, null, tint = CyanGlow)
                    Text("Web Search Assistant", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Uses your configured LT AI backend search provider. Never fabricates web results.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search query") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                GlowingActionButton(
                    text = if (isSearching) "Searching..." else "Search Verified Sources",
                    enabled = !isSearching && query.isNotBlank(),
                    onClick = { onSearch(query) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (isSearching) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator()
                }
            }
        }

        if (message != null) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    StatusPill(label = "Provider Status", color = AmberWarning)
                    Spacer(Modifier.height(6.dp))
                    Text(message, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        items(results) { res ->
            LiquidGlassCard(onClick = { onOpenInChat(res) }, modifier = Modifier.fillMaxWidth()) {
                Text(res.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "${res.sourceName} • ${res.publishedDate ?: "Date N/A"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanGlow
                )
                Text(res.url, style = MaterialTheme.typography.bodySmall, color = ElectricViolet, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(res.snippet, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
