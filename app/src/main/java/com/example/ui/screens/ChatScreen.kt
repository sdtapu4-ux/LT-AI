package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.local.AppPreferencesState
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.domain.model.AttachmentItem
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.MarkdownAndCodeMessageBody
import com.example.ui.components.MessageEntranceWrapper
import com.example.ui.components.StatusPill
import com.example.ui.components.TypingDotsIndicator
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricViolet
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatScreen(
    conversation: ConversationEntity?,
    messages: List<MessageEntity>,
    composerText: String,
    attachments: List<AttachmentItem>,
    isGenerating: Boolean,
    prefs: AppPreferencesState,
    isOnline: Boolean,
    onBack: () -> Unit,
    onComposerChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onNewChat: () -> Unit,
    onRename: (String) -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onSetFolder: (String) -> Unit,
    onDeleteChat: () -> Unit,
    onRegenerate: (MessageEntity) -> Unit,
    onEditUserMessage: (MessageEntity, String) -> Unit,
    onAddImage: (Uri) -> Unit,
    onAddDocument: (Uri) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onSwitchLanguage: (String) -> Unit,
    onOpenVoice: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    var showMenu by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }
    var showSummaryDialog by remember { mutableStateOf(false) }
    var editingMessage by remember { mutableStateOf<MessageEntity?>(null) }
    var editBuffer by remember { mutableStateOf("") }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let(onAddImage) }
    )
    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> uri?.let(onAddDocument) }
    )
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success -> if (success) cameraUri?.let(onAddImage) }
    )
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                cameraUri = uri
                cameraLauncher.launch(uri)
            }
        }
    )

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Chat Top Bar
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
            tonalElevation = 4.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = conversation?.title ?: "LT AI Chat",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${prefs.activeModelId} • ${prefs.preferredLanguage}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    IconButton(onClick = onNewChat, modifier = Modifier.testTag("chat_new_button")) {
                        Icon(Icons.Rounded.Add, contentDescription = "New Chat")
                    }
                    Box {
                        TextButton(onClick = { showMenu = true }, modifier = Modifier.testTag("chat_options_button")) {
                            Text("Menu")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Rename Chat") },
                                leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                onClick = { showMenu = false; showRenameDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text(if (conversation?.isPinned == true) "Unpin" else "Pin Chat") },
                                leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                                onClick = { showMenu = false; onTogglePin() }
                            )
                            DropdownMenuItem(
                                text = { Text("Folder: ${conversation?.folderName ?: "General"}") },
                                leadingIcon = { Icon(Icons.Rounded.Folder, null) },
                                onClick = { showMenu = false; showFolderDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Chat Summary") },
                                leadingIcon = { Icon(Icons.Rounded.Summarize, null) },
                                onClick = { showMenu = false; showSummaryDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Export Conversation") },
                                leadingIcon = { Icon(Icons.Rounded.Share, null) },
                                onClick = {
                                    showMenu = false
                                    val exportText = messages.joinToString("\n\n") {
                                        "${it.role.uppercase()}: ${it.content}"
                                    }
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, conversation?.title ?: "LT AI Export")
                                        putExtra(Intent.EXTRA_TEXT, exportText)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Export Chat"))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (conversation?.isArchived == true) "Unarchive" else "Archive") },
                                leadingIcon = { Icon(Icons.Rounded.Archive, null) },
                                onClick = { showMenu = false; onToggleArchive() }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete Chat", color = CoralError) },
                                leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = CoralError) },
                                onClick = { showMenu = false; onDeleteChat(); onBack() }
                            )
                        }
                    }
                }

                // Language & Mode Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("AUTO" to "Auto", "BN" to "বাংলা", "EN" to "English").forEach { (code, label) ->
                        FilterChip(
                            selected = prefs.preferredLanguage == code,
                            onClick = { onSwitchLanguage(code) },
                            label = { Text(label) }
                        )
                    }
                    if (prefs.isDemoMode) {
                        StatusPill(label = "DEMO MODE", color = AmberWarning)
                    }
                    if (!isOnline) {
                        StatusPill(label = "OFFLINE", color = CoralError)
                    }
                }
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("chat_message_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    LiquidGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                        Text("Ask LT AI anything in বাংলা or English", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Attach PDFs, code, or images, or tap the microphone for voice chat.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistChip(
                                onClick = { onComposerChange("বাংলায় কোয়ান্টাম কম্পিউটিং সহজভাবে বুঝিয়ে দাও।") },
                                label = { Text("বাংলা বিজ্ঞান") }
                            )
                            AssistChip(
                                onClick = { onComposerChange("Write a clean Kotlin Coroutines Flow example.") },
                                label = { Text("Kotlin Code") }
                            )
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                MessageEntranceWrapper(key = msg.id) {
                    MessageBubble(
                        message = msg,
                        isCurrentlyStreaming = isGenerating && msg == messages.lastOrNull() && msg.role == "assistant",
                        onCopy = { clipboard.setText(AnnotatedString(msg.content)) },
                        onShare = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, msg.content)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Message"))
                        },
                        onRegenerate = { onRegenerate(msg) },
                        onEditUser = {
                            editingMessage = msg
                            editBuffer = msg.content
                        }
                    )
                }
            }
        }

        // Smart Message Composer
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                if (attachments.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        items(attachments, key = { it.id }) { att ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, CyanGlow.copy(alpha = 0.45f))
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = att.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 140.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        IconButton(
                                            onClick = { onRemoveAttachment(att.id) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Remove attachment", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    if (att.uploadProgress < 1f) {
                                        LinearProgressIndicator(
                                            progress = { att.uploadProgress },
                                            modifier = Modifier.width(140.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Attachment Quick Toolbar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("composer_gallery_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = "Attach Image", tint = CyanGlow)
                    }
                    IconButton(
                        onClick = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                                val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                cameraUri = uri
                                cameraLauncher.launch(uri)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier.testTag("composer_camera_button")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = "Camera Capture", tint = ElectricViolet)
                    }
                    IconButton(
                        onClick = { documentPicker.launch(arrayOf("application/pdf")) },
                        modifier = Modifier.testTag("composer_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Attach PDF", tint = CyanGlow)
                    }
                    IconButton(
                        onClick = {
                            documentPicker.launch(arrayOf("text/*", "application/pdf", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                        },
                        modifier = Modifier.testTag("composer_file_button")
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = "Attach File")
                    }
                    IconButton(
                        onClick = onOpenVoice,
                        modifier = Modifier.testTag("composer_voice_button")
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = "Voice Input", tint = ElectricViolet)
                    }
                }

                // Multiline Input + Send / Stop
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = composerText,
                        onValueChange = onComposerChange,
                        placeholder = { Text("Message LT AI (বাংলা / English)...") },
                        maxLines = 5,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_composer_input"),
                        shape = RoundedCornerShape(18.dp)
                    )
                    if (isGenerating) {
                        Surface(
                            onClick = onStop,
                            shape = RoundedCornerShape(16.dp),
                            color = CoralError,
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("chat_stop_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Stop, contentDescription = "Stop Generation", tint = Color.White)
                            }
                        }
                    } else {
                        Surface(
                            onClick = onSend,
                            enabled = composerText.isNotBlank() || attachments.isNotEmpty(),
                            shape = RoundedCornerShape(16.dp),
                            color = if (composerText.isNotBlank() || attachments.isNotEmpty()) CyanGlow else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("chat_send_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send Message",
                                    tint = if (composerText.isNotBlank() || attachments.isNotEmpty()) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog && conversation != null) {
        var newTitle by remember { mutableStateOf(conversation.title) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Conversation") },
            text = {
                OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = { onRename(newTitle); showRenameDialog = false }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showFolderDialog && conversation != null) {
        val folders = listOf("General", "Study", "Coding", "Writing", "Research", "Bengali")
        AlertDialog(
            onDismissRequest = { showFolderDialog = false },
            title = { Text("Select Chat Folder") },
            text = {
                Column {
                    folders.forEach { folder ->
                        TextButton(onClick = { onSetFolder(folder); showFolderDialog = false }) {
                            Text(folder, fontWeight = if (conversation.folderName == folder) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFolderDialog = false }) { Text("Close") }
            }
        )
    }

    if (showSummaryDialog && conversation != null) {
        AlertDialog(
            onDismissRequest = { showSummaryDialog = false },
            title = { Text("Conversation Summary") },
            text = {
                Text(
                    text = conversation.summary.ifBlank {
                        "Messages: ${messages.size}. Last prompt: ${messages.lastOrNull { it.role == "user" }?.content ?: "None"}"
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { showSummaryDialog = false }) { Text("OK") }
            }
        )
    }

    if (editingMessage != null) {
        AlertDialog(
            onDismissRequest = { editingMessage = null },
            title = { Text("Edit & Resend Message") },
            text = {
                OutlinedTextField(value = editBuffer, onValueChange = { editBuffer = it }, maxLines = 6)
            },
            confirmButton = {
                TextButton(onClick = {
                    editingMessage?.let { onEditUserMessage(it, editBuffer) }
                    editingMessage = null
                }) { Text("Resend") }
            },
            dismissButton = {
                TextButton(onClick = { editingMessage = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MessageBubble(
    message: MessageEntity,
    isCurrentlyStreaming: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onRegenerate: () -> Unit,
    onEditUser: () -> Unit
) {
    val isUser = message.role == "user"
    val timeText = remember(message.createdAt) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.createdAt))
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isUser) 20.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 20.dp
            ),
            color = when {
                message.isError -> CoralError.copy(alpha = 0.18f)
                isUser -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
            },
            border = BorderStroke(
                1.dp,
                when {
                    message.isError -> CoralError.copy(alpha = 0.6f)
                    isUser -> CyanGlow.copy(alpha = 0.45f)
                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                }
            ),
            modifier = Modifier.widthIn(max = 580.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isUser) "You" else message.modelUsed.ifBlank { "LT AI" },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isUser) CyanGlow else ElectricViolet
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (message.attachmentSummary.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Attached: ${message.attachmentSummary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanGlow
                    )
                }
                Spacer(Modifier.height(6.dp))
                if (isCurrentlyStreaming && message.content.isBlank()) {
                    TypingDotsIndicator()
                } else {
                    MarkdownAndCodeMessageBody(text = message.content)
                }

                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onCopy, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onShare, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share", modifier = Modifier.size(16.dp))
                    }
                    if (isUser) {
                        IconButton(onClick = onEditUser, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit Message", modifier = Modifier.size(16.dp))
                        }
                    } else {
                        IconButton(onClick = onRegenerate, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = if (message.isError) "Retry" else "Regenerate", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
