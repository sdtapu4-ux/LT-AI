package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.core.DocumentAndMediaHelper
import com.example.data.local.AppPreferencesState
import com.example.domain.model.ModelConfig
import com.example.ui.components.AnimatedAiOrb
import com.example.ui.components.GlowingActionButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.components.VoiceWaveformVisualizer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.VoiceController
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun VoiceScreen(
    prefs: AppPreferencesState,
    voiceController: VoiceController,
    voiceHistory: List<Pair<String, String>>,
    isGenerating: Boolean,
    onBack: () -> Unit,
    onSetVoiceSettings: (lang: String, speed: Float) -> Unit,
    onSubmitVoicePrompt: (String) -> Unit
) {
    val context = LocalContext.current
    val isListening by voiceController.isListening.collectAsState()
    val isSpeaking by voiceController.isSpeaking.collectAsState()
    val isPaused by voiceController.isPaused.collectAsState()
    val partial by voiceController.partialTranscript.collectAsState()
    val voiceError by voiceController.voiceError.collectAsState()

    var permissionDenied by remember { mutableStateOf(false) }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            permissionDenied = !granted
            if (granted) {
                voiceController.startListening(prefs.voiceLanguage) { spoken ->
                    onSubmitVoicePrompt(spoken)
                }
            }
        }
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("voice_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Voice Assistant", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = voiceController.systemAdapter.engineName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            LiquidGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    StatusPill(
                        label = "Engine: System SpeechRecognizer/TTS (Self-hosted interface ready)",
                        color = CyanGlow
                    )
                    Spacer(Modifier.height(16.dp))
                    AnimatedAiOrb(size = 132.dp, isActive = isListening || isGenerating, isSpeaking = isSpeaking)
                    Spacer(Modifier.height(12.dp))
                    VoiceWaveformVisualizer(isListening = isListening, isSpeaking = isSpeaking)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = when {
                            isListening -> "Listening (${prefs.voiceLanguage})..."
                            isGenerating -> "Generating LT AI response..."
                            isSpeaking -> "Speaking response..."
                            isPaused -> "Playback paused"
                            else -> "Tap Start Listening to talk in বাংলা or English"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (partial.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(partial, style = MaterialTheme.typography.bodyMedium, color = CyanGlow)
                    }
                    if (permissionDenied) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Microphone permission is required for voice chat.",
                            color = CoralError,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (voiceError != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(voiceError!!, color = AmberWarning, style = MaterialTheme.typography.bodySmall)
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        GlowingActionButton(
                            text = if (isListening) "Stop Listening" else "Start Listening",
                            onClick = {
                                if (isListening) {
                                    voiceController.stopListening()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        voiceController.startListening(prefs.voiceLanguage) { spoken ->
                                            onSubmitVoicePrompt(spoken)
                                        }
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            leadingIcon = {
                                Icon(if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic, null, tint = androidx.compose.ui.graphics.Color.White)
                            },
                            modifier = Modifier.weight(1f).testTag("voice_listen_button")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { voiceController.pausePlayback() }, enabled = isSpeaking) {
                            Icon(Icons.Rounded.Pause, null)
                            Spacer(Modifier.size(4.dp))
                            Text("Pause")
                        }
                        OutlinedButton(onClick = { voiceController.resumePlayback() }, enabled = isPaused) {
                            Icon(Icons.Rounded.PlayArrow, null)
                            Spacer(Modifier.size(4.dp))
                            Text("Resume")
                        }
                        OutlinedButton(onClick = { voiceController.stopPlayback() }, enabled = isSpeaking || isPaused) {
                            Icon(Icons.Rounded.Stop, null)
                            Spacer(Modifier.size(4.dp))
                            Text("Stop TTS")
                        }
                    }
                }
            }
        }

        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Voice Controls", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("bn-BD" to "বাংলা (BD)", "en-US" to "English (US)", "en-GB" to "English (UK)").forEach { (tag, label) ->
                        FilterChip(
                            selected = prefs.voiceLanguage == tag,
                            onClick = { onSetVoiceSettings(tag, prefs.voiceSpeed) },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Voice Speed: ${String.format("%.2fx", prefs.voiceSpeed)}", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = prefs.voiceSpeed,
                    onValueChange = { onSetVoiceSettings(prefs.voiceLanguage, it) },
                    valueRange = 0.6f..1.6f
                )
            }
        }

        item { Text("Voice Input History", style = MaterialTheme.typography.titleLarge) }
        if (voiceHistory.isEmpty()) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No voice turns yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(voiceHistory) { (prompt, reply) ->
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("You: $prompt", style = MaterialTheme.typography.labelLarge, color = CyanGlow)
                    Spacer(Modifier.height(6.dp))
                    Text(reply, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = { voiceController.speak(reply, prefs.voiceLanguage, prefs.voiceSpeed) }) {
                        Icon(Icons.Rounded.VolumeUp, null)
                        Spacer(Modifier.size(6.dp))
                        Text("Replay")
                    }
                }
            }
        }
    }
}

@Composable
fun VisionScreen(
    activeModel: ModelConfig?,
    prefs: AppPreferencesState,
    onBack: () -> Unit,
    onAttachImageToChat: (uri: Uri, prompt: String) -> Unit,
    onSwitchToVisionModel: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var compressedKb by remember { mutableStateOf<Int?>(null) }
    var questionText by remember { mutableStateOf("Describe this image and extract any visible text.") }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                selectedUri = uri
                scope.launch {
                    DocumentAndMediaHelper.compressImageToBase64(context, uri).onSuccess {
                        compressedKb = (it.length * 3 / 4) / 1024
                    }
                }
            }
        }
    )

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { ok ->
            if (ok && cameraUri != null) {
                selectedUri = cameraUri
                scope.launch {
                    DocumentAndMediaHelper.compressImageToBase64(context, cameraUri!!).onSuccess {
                        compressedKb = (it.length * 3 / 4) / 1024
                    }
                }
            }
        }
    )

    val camPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                val file = File(dir, "vision_${System.currentTimeMillis()}.jpg")
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                cameraUri = uri
                cameraLauncher.launch(uri)
            }
        }
    )

    val supportsVision = activeModel?.capabilities?.supportsVision == true

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("vision_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Image Understanding", style = MaterialTheme.typography.headlineMedium)
                    Text("Camera, Photo Picker, Compression, OCR & Vision Q&A", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (!supportsVision) {
            item {
                LiquidGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                    StatusPill(label = "Multimodal Model Required", color = AmberWarning)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Active model '${activeModel?.displayName ?: prefs.activeModelId}' does not support image understanding. Switch to a vision-capable model (Qwen2.5-VL-7B) to process images.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = onSwitchToVisionModel) {
                        Text("Open Model Center to Switch")
                    }
                }
            }
        } else {
            item {
                StatusPill(label = "Vision Ready: ${activeModel?.displayName}", color = EmeraldSuccess)
            }
        }

        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f).testTag("vision_gallery_button")
                    ) {
                        Icon(Icons.Rounded.Image, null)
                        Spacer(Modifier.size(6.dp))
                        Text("Gallery")
                    }
                    OutlinedButton(
                        onClick = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                                val file = File(dir, "vision_${System.currentTimeMillis()}.jpg")
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                cameraUri = uri
                                cameraLauncher.launch(uri)
                            } else {
                                camPermLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("vision_camera_button")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, null)
                        Spacer(Modifier.size(6.dp))
                        Text("Camera")
                    }
                }

                if (selectedUri != null) {
                    Spacer(Modifier.height(14.dp))
                    AsyncImage(
                        model = selectedUri,
                        contentDescription = "Selected vision preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = compressedKb?.let { "Compressed JPEG payload: ${it} KB" } ?: "Preparing image...",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyanGlow
                        )
                        IconButton(onClick = { selectedUri = null; compressedKb = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove image")
                        }
                    }
                }
            }
        }

        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Vision Task", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Describe" to "Describe this image in detail.",
                        "OCR" to "Extract all text (Bengali & English) from this image accurately.",
                        "Study" to "Explain the educational concept or diagram shown in this image."
                    ).forEach { (label, prompt) ->
                        FilterChip(
                            selected = questionText == prompt,
                            onClick = { questionText = prompt },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = questionText,
                    onValueChange = { questionText = it },
                    label = { Text("Image Question") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4
                )
                Spacer(Modifier.height(12.dp))
                GlowingActionButton(
                    text = "Analyze Image in Chat",
                    enabled = selectedUri != null,
                    onClick = { selectedUri?.let { onAttachImageToChat(it, questionText) } },
                    modifier = Modifier.fillMaxWidth().testTag("vision_analyze_button")
                )
            }
        }
    }
}
