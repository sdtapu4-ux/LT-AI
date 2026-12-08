package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Person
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.core.RamTier
import com.example.data.local.AppPreferencesState
import com.example.data.local.UsageRecordEntity
import com.example.ui.components.GlowingActionButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.navigation.Routes
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AnimationSettings
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.PerformanceMode
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    prefs: AppPreferencesState,
    usageRecords: List<UsageRecordEntity>,
    conversationCount: Int,
    onBack: () -> Unit,
    onLogin: (email: String, password: String) -> Unit,
    onRegister: (name: String, email: String, password: String) -> Unit,
    onLogout: () -> Unit,
    onExportData: suspend () -> String,
    onClearAllData: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isRegisterMode by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    val totalTokens = remember(usageRecords) { usageRecords.sumOf { it.promptTokens + it.completionTokens } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("profile_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Profile & Account", style = MaterialTheme.typography.headlineMedium)
            }
        }

        item {
            LiquidGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(Icons.Rounded.Person, contentDescription = "Avatar", tint = CyanGlow, modifier = Modifier.size(48.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(prefs.userDisplayName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            prefs.userEmail.ifBlank { "Local Demo Mode (No account required)" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        label = if (prefs.isLoggedIn) "SYNCED" else "LOCAL",
                        color = if (prefs.isLoggedIn) EmeraldSuccess else AmberWarning
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Usage: $conversationCount chats • ${usageRecords.size} requests • ~$totalTokens tokens",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CyanGlow
                )
            }
        }

        if (!prefs.isLoggedIn) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(if (isRegisterMode) "Create LT AI Account" else "Sign In to LT AI Backend", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    if (isRegisterMode) {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    GlowingActionButton(
                        text = if (isRegisterMode) "Register" else "Login",
                        onClick = {
                            if (isRegisterMode) onRegister(nameInput, emailInput, passwordInput)
                            else onLogin(emailInput, passwordInput)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { isRegisterMode = !isRegisterMode }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (isRegisterMode) "Already have an account? Login" else "New user? Register")
                    }
                }
            }
        } else {
            item {
                OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Logout, null)
                    Spacer(Modifier.size(6.dp))
                    Text("Logout")
                }
            }
        }

        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Data & Privacy Controls", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val text = onExportData()
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "LT AI Data Export")
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(intent, "Export LT AI Data"))
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Download, null)
                        Spacer(Modifier.size(4.dp))
                        Text("Export Data")
                    }
                    OutlinedButton(
                        onClick = onClearAllData,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.DeleteForever, null, tint = CoralError)
                        Spacer(Modifier.size(4.dp))
                        Text("Clear History", color = CoralError)
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { onNavigate(Routes.SETTINGS) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Open Settings Center")
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    prefs: AppPreferencesState,
    isOnline: Boolean,
    deviceRamMb: Long,
    ramTier: RamTier,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onUpdateAnimation: (AnimationSettings) -> Unit,
    onSetTextScale: (Float) -> Unit,
    onSetBackendUrl: (String) -> Unit,
    onSetDemoMode: (Boolean) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetMemoryEnabled: (Boolean) -> Unit,
    onSetRetryCount: (Int) -> Unit,
    onClearHistory: () -> Unit,
    onNavigate: (String) -> Unit
) {
    var urlDraft by remember(prefs.backendUrl) { mutableStateOf(prefs.backendUrl) }
    val anim = prefs.animationSettings

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("settings_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Settings & Animation Center", style = MaterialTheme.typography.headlineMedium)
            }
        }

        // Appearance
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Appearance", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(mode.name) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Text Size Scale: ${String.format("%.2fx", prefs.textScale)}")
                Slider(value = prefs.textScale, onValueChange = onSetTextScale, valueRange = 0.85f..1.35f)
            }
        }

        // Animation Control Center
        item {
            LiquidGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                Text("Animation Control Center", style = MaterialTheme.typography.titleMedium)
                Text("Detected Device RAM: ${deviceRamMb} MB (${ramTier.label})", style = MaterialTheme.typography.bodySmall, color = CyanGlow)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Animations Enabled")
                    Switch(checked = anim.enabled, onCheckedChange = { onUpdateAnimation(anim.copy(enabled = it)) })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Reduced Motion (Accessibility)")
                    Switch(checked = anim.reducedMotion, onCheckedChange = { onUpdateAnimation(anim.copy(reducedMotion = it)) })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Haptic Feedback")
                    Switch(checked = anim.hapticsEnabled, onCheckedChange = { onUpdateAnimation(anim.copy(hapticsEnabled = it)) })
                }
                Spacer(Modifier.height(8.dp))
                Text("Performance Mode", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PerformanceMode.entries.forEach { pm ->
                        FilterChip(
                            selected = anim.performanceMode == pm,
                            onClick = { onUpdateAnimation(anim.copy(performanceMode = pm)) },
                            label = { Text(pm.name) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Animation Intensity: ${(anim.intensity * 100).toInt()}%")
                Slider(value = anim.intensity, onValueChange = { onUpdateAnimation(anim.copy(intensity = it)) }, valueRange = 0.2f..1.2f)
                Text("Motion Speed: ${String.format("%.2fx", anim.motionSpeed)}")
                Slider(value = anim.motionSpeed, onValueChange = { onUpdateAnimation(anim.copy(motionSpeed = it)) }, valueRange = 0.5f..1.6f)
                Text("Lighting Glow Intensity: ${(anim.lightingIntensity * 100).toInt()}%")
                Slider(value = anim.lightingIntensity, onValueChange = { onUpdateAnimation(anim.copy(lightingIntensity = it)) }, valueRange = 0.1f..1.2f)
            }
        }

        // Network & Backend
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Network & Backend Server", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                StatusPill(
                    label = if (isOnline) "Network Connected" else "Offline",
                    color = if (isOnline) EmeraldSuccess else CoralError
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Local Demo Mode (No Server)")
                    Switch(checked = prefs.isDemoMode, onCheckedChange = onSetDemoMode)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    label = { Text("FastAPI Backend URL (e.g. https://your-server)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_backend_url_input")
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = { onSetBackendUrl(urlDraft) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Save Backend URL & Check Health")
                }
                Spacer(Modifier.height(8.dp))
                Text("Auto-Retry Count: ${prefs.autoRetryCount}")
                Slider(
                    value = prefs.autoRetryCount.toFloat(),
                    onValueChange = { onSetRetryCount(it.toInt()) },
                    valueRange = 0f..5f,
                    steps = 4
                )
            }
        }

        // AI, Voice & Privacy
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("AI Language & Memory", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("AUTO", "BN", "EN").forEach { code ->
                        FilterChip(selected = prefs.preferredLanguage == code, onClick = { onSetLanguage(code) }, label = { Text(code) })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Conversation Memory")
                    Switch(checked = prefs.memoryEnabled, onCheckedChange = onSetMemoryEnabled)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onNavigate(Routes.MODELS) }, modifier = Modifier.weight(1f)) {
                        Text("Model Center")
                    }
                    OutlinedButton(onClick = onClearHistory, modifier = Modifier.weight(1f)) {
                        Text("Clear History", color = CoralError)
                    }
                }
            }
        }

        item {
            LiquidGlassCard(onClick = { onNavigate(Routes.ABOUT) }, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Info, null, tint = CyanGlow)
                    Column {
                        Text("About LT AI", style = MaterialTheme.typography.titleMedium)
                        Text("Version ${BuildConfig.VERSION_NAME} • LT Tapu Sutradhar", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("about_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("About LT AI", style = MaterialTheme.typography.headlineMedium)
            }
        }
        item {
            LiquidGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_lt_ai_logo),
                        contentDescription = "LT AI Logo",
                        modifier = Modifier.size(88.dp).clip(CircleShape)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("LT AI", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = CyanGlow)
                    Spacer(Modifier.height(6.dp))
                    Text("Developed by LT Tapu Sutradhar", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Open-Weight AI Transparency", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "LT AI uses appropriately licensed open-weight base models (Qwen2.5, Gemma 2, Llama 3.2) served via FastAPI + vLLM/llama.cpp, paired with a custom PEFT/TRL LoRA fine-tuning pipeline and Qdrant RAG engine. LT AI does not falsely claim foundation pretraining from scratch.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Privacy Policy & Terms", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "• Local conversations are stored on-device in Room SQLite.\n• No production API secrets are bundled in the APK.\n• Private personal conversations are never used for model training without explicit opt-in consent.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
