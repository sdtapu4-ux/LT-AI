package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppPreferencesState
import com.example.data.local.ConversationEntity
import com.example.data.local.DocumentEntity
import com.example.data.local.MemoryEntity
import com.example.domain.model.ModelAvailabilityStatus
import com.example.domain.model.ModelConfig
import com.example.domain.model.ModelHealthState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess

@Composable
fun ModelsScreen(
    models: List<ModelConfig>,
    healthStates: Map<String, ModelHealthState>,
    prefs: AppPreferencesState,
    onBack: () -> Unit,
    onRefreshHealth: () -> Unit,
    onSelectModel: (ModelConfig) -> Unit,
    onUpdateGenParams: (temp: Float, topP: Float, maxTokens: Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("models_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text("Model Management Center", style = MaterialTheme.typography.headlineMedium)
                        Text("Open-Weight Registry & LoRA Versions", style = MaterialTheme.typography.bodySmall)
                    }
                }
                IconButton(onClick = onRefreshHealth, modifier = Modifier.testTag("models_refresh_button")) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Model Health")
                }
            }
        }

        item {
            LiquidGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                Text("Generation Parameters", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text("Temperature: ${String.format("%.2f", prefs.temperature)}  •  Top-P: ${String.format("%.2f", prefs.topP)}  •  Max Output: ${prefs.maxOutputTokens}")
                Slider(
                    value = prefs.temperature,
                    onValueChange = { onUpdateGenParams(it, prefs.topP, prefs.maxOutputTokens) },
                    valueRange = 0.0f..1.4f
                )
                Slider(
                    value = prefs.topP,
                    onValueChange = { onUpdateGenParams(prefs.temperature, it, prefs.maxOutputTokens) },
                    valueRange = 0.1f..1.0f
                )
            }
        }

        items(models, key = { it.id }) { model ->
            val health = healthStates[model.id]
            val isActive = prefs.activeModelId == model.id
            val isRemoteAvailable = health?.status == ModelAvailabilityStatus.AVAILABLE
            val canSwitch = if (prefs.isDemoMode) !model.isLocalOption else isRemoteAvailable

            val statusLabel = when {
                model.isLocalOption && health?.status == ModelAvailabilityStatus.LOCAL_NOT_INSTALLED -> "LOCAL NOT INSTALLED"
                isRemoteAvailable -> "AVAILABLE"
                prefs.isDemoMode && !model.isLocalOption -> "DEMO READY (OFFLINE/NO BACKEND)"
                else -> "UNAVAILABLE"
            }
            val statusColor = when {
                isRemoteAvailable -> EmeraldSuccess
                prefs.isDemoMode && !model.isLocalOption -> AmberWarning
                else -> CoralError
            }

            LiquidGlassCard(
                highlightBorder = isActive,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(model.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Base: ${model.baseModel}", style = MaterialTheme.typography.bodySmall, color = CyanGlow)
                    }
                    StatusPill(label = statusLabel, color = statusColor)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Version: ${model.version}  •  Format: ${model.format}  •  Size: ${model.sizeLabel}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Context: ${model.contextLength} tokens  •  License: ${model.licenseName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Capabilities: ${if (model.capabilities.supportsVision) "Vision, " else ""}${if (model.capabilities.supportsBengali) "Bengali, " else ""}Coding, Streaming, RAG",
                    style = MaterialTheme.typography.bodySmall,
                    color = ElectricViolet
                )
                if (health != null) {
                    Text(
                        "Health: ${health.detail}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSelectModel(model) },
                        enabled = canSwitch && !isActive
                    ) {
                        Text(if (isActive && canSwitch) "Active Model" else "Switch to Model")
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(
    conversations: List<ConversationEntity>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onBack: () -> Unit,
    onOpenConversation: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleArchive: (String) -> Unit,
    onDeleteConversation: (String) -> Unit
) {
    var showArchived by remember { mutableStateOf(false) }
    val filtered = remember(conversations, showArchived) {
        conversations.filter { it.isArchived == showArchived }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("history_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Chat History & Folders", style = MaterialTheme.typography.headlineMedium)
            }
        }
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search conversations...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !showArchived, onClick = { showArchived = false }, label = { Text("Active") })
                FilterChip(selected = showArchived, onClick = { showArchived = true }, label = { Text("Archived") })
            }
        }

        if (filtered.isEmpty()) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No conversations in this view.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(filtered, key = { it.id }) { conv ->
                LiquidGlassCard(onClick = { onOpenConversation(conv.id) }, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(conv.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Folder: ${conv.folderName} • ${conv.modelId}", style = MaterialTheme.typography.labelSmall, color = CyanGlow)
                            if (conv.summary.isNotBlank()) {
                                Text(conv.summary, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        IconButton(onClick = { onTogglePin(conv.id) }) {
                            Icon(Icons.Rounded.PushPin, contentDescription = "Pin", tint = if (conv.isPinned) CyanGlow else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onToggleArchive(conv.id) }) {
                            Icon(Icons.Rounded.Archive, contentDescription = "Archive")
                        }
                        IconButton(onClick = { onDeleteConversation(conv.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CoralError)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LibraryScreen(
    documents: List<DocumentEntity>,
    onBack: () -> Unit,
    onOpenPdf: () -> Unit,
    onUsePromptTemplate: (title: String, prompt: String) -> Unit
) {
    val promptPack = listOf(
        "Bengali Essay Helper" to "বাংলা ভাষায় একটি প্রাঞ্জল ও তথ্যসমৃদ্ধ রচনা লিখে দাও বিষয়: ",
        "Kotlin Jetpack Compose Architect" to "Design a clean MVVM Jetpack Compose module for: ",
        "Physics Derivation Tutor" to "Derive and explain step-by-step the physics formula for: ",
        "RAG Document Analyst" to "Summarize key findings and cite exact sections from my uploaded document."
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("library_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Knowledge & Prompt Library", style = MaterialTheme.typography.headlineMedium)
            }
        }
        item {
            LiquidGlassCard(onClick = onOpenPdf, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.LibraryBooks, null, tint = CyanGlow)
                    Column {
                        Text("Indexed Documents (${documents.size})", style = MaterialTheme.typography.titleMedium)
                        Text("Tap to manage PDF, TXT, MD & DOCX knowledge files", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item { Text("Curated Bilingual Prompt Templates", style = MaterialTheme.typography.titleLarge) }
        items(promptPack) { (title, prompt) ->
            LiquidGlassCard(onClick = { onUsePromptTemplate(title, prompt) }, modifier = Modifier.fillMaxWidth()) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(prompt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun MemoryScreen(
    memories: List<MemoryEntity>,
    memoryEnabled: Boolean,
    onBack: () -> Unit,
    onToggleGlobalMemory: (Boolean) -> Unit,
    onAddMemory: (category: String, content: String) -> Unit,
    onToggleMemoryItem: (MemoryEntity) -> Unit,
    onDeleteMemoryItem: (String) -> Unit,
    onClearAllChats: () -> Unit
) {
    var category by remember { mutableStateOf("PREFERENCE") }
    var content by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("memory_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Conversation Memory", style = MaterialTheme.typography.headlineMedium)
            }
        }

        item {
            LiquidGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Memory, null, tint = CyanGlow)
                        Column {
                            Text("Enable Context Memory", style = MaterialTheme.typography.titleMedium)
                            Text("Never store passwords or credentials in memory.", style = MaterialTheme.typography.bodySmall, color = AmberWarning)
                        }
                    }
                    Switch(checked = memoryEnabled, onCheckedChange = onToggleGlobalMemory)
                }
            }
        }

        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Add User-Controlled Memory", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("PREFERENCE", "STUDY_GOAL", "SUMMARY").forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    placeholder = { Text("e.g., Prefer concise Bengali + English explanations") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (content.isNotBlank()) {
                                onAddMemory(category, content)
                                content = ""
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Add, null)
                        Spacer(Modifier.size(4.dp))
                        Text("Save Memory")
                    }
                    OutlinedButton(onClick = onClearAllChats) {
                        Text("Clear All Chats", color = CoralError)
                    }
                }
            }
        }

        items(memories, key = { it.id }) { mem ->
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(mem.category, style = MaterialTheme.typography.labelSmall, color = CyanGlow)
                        Text(mem.content, style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = mem.isEnabled, onCheckedChange = { onToggleMemoryItem(mem) })
                    IconButton(onClick = { onDeleteMemoryItem(mem.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete Memory", tint = CoralError)
                    }
                }
            }
        }
    }
}
