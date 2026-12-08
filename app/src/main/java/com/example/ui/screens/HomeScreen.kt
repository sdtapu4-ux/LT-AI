package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppPreferencesState
import com.example.data.local.ConversationEntity
import com.example.domain.model.ModelAvailabilityStatus
import com.example.domain.model.ModelHealthState
import com.example.ui.components.AnimatedAiOrb
import com.example.ui.components.GlowingActionButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.components.triggerLtHaptic
import com.example.ui.navigation.Routes
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalBlue

private data class HomeQuickTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    prefs: AppPreferencesState,
    isOnline: Boolean,
    activeHealth: ModelHealthState?,
    recentConversations: List<ConversationEntity>,
    onNavigate: (String) -> Unit,
    onNewChat: () -> Unit,
    onOpenConversation: (String) -> Unit,
    onStartPresetPrompt: (title: String, prompt: String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsOn = prefs.animationSettings.hapticsEnabled

    val quickTiles = listOf(
        HomeQuickTile("AI Search", "Web & sources", Icons.Rounded.Search, CyanGlow, "home_tile_search") {
            onNavigate(Routes.TOOLS)
        },
        HomeQuickTile("Voice Assistant", "Speak বাংলা / EN", Icons.Rounded.GraphicEq, ElectricViolet, "home_tile_voice") {
            onNavigate(Routes.VOICE)
        },
        HomeQuickTile("Image Vision", "OCR & camera", Icons.Rounded.ImageSearch, RoyalBlue, "home_tile_vision") {
            onNavigate(Routes.VISION)
        },
        HomeQuickTile("PDF Assistant", "Extract & RAG", Icons.Rounded.PictureAsPdf, EmeraldSuccess, "home_tile_pdf") {
            onNavigate(Routes.PDF)
        },
        HomeQuickTile("AI Study", "9 subjects", Icons.Rounded.School, CyanGlow, "home_tile_study") {
            onNavigate(Routes.TOOLS)
        },
        HomeQuickTile("Coding Assistant", "11 languages", Icons.Rounded.Code, ElectricViolet, "home_tile_coding") {
            onNavigate(Routes.TOOLS)
        },
        HomeQuickTile("Writing Studio", "12 templates", Icons.Rounded.EditNote, RoyalBlue, "home_tile_writing") {
            onNavigate(Routes.TOOLS)
        },
        HomeQuickTile("Translation", "বাংলা ↔ English", Icons.Rounded.Translate, EmeraldSuccess, "home_tile_translate") {
            onStartPresetPrompt("Translation", "Translate accurately between Bengali and English: ")
        },
        HomeQuickTile("Mathematics", "Step-by-step", Icons.Rounded.Calculate, AmberWarning, "home_tile_math") {
            onStartPresetPrompt("Mathematics Solver", "Solve this math problem step by step with formulas: ")
        },
        HomeQuickTile("General Knowledge", "Verified facts", Icons.Rounded.Public, CyanGlow, "home_tile_gk") {
            onStartPresetPrompt("General Knowledge", "Explain clearly with key facts: ")
        },
        HomeQuickTile("Memory Center", "Context control", Icons.Rounded.Memory, ElectricViolet, "home_tile_memory") {
            onNavigate(Routes.MEMORY)
        },
        HomeQuickTile("Model Status", "Registry & health", Icons.Rounded.Psychology, RoyalBlue, "home_tile_models") {
            onNavigate(Routes.MODELS)
        }
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header with LT AI Logo, Profile & Settings
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_lt_ai_logo),
                        contentDescription = "LT AI Logo",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                    )
                    Column {
                        Text(
                            text = "LT AI",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Hello, ${prefs.userDisplayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = { haptic.triggerLtHaptic(hapticsOn); onNavigate(Routes.PROFILE) },
                        modifier = Modifier.testTag("home_profile_button")
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = "Profile")
                    }
                    IconButton(
                        onClick = { haptic.triggerLtHaptic(hapticsOn); onNavigate(Routes.SETTINGS) },
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                    }
                }
            }
        }

        // Status Banners (Offline / Demo Mode)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isOnline) {
                    StatusPill(label = "OFFLINE • Cached Mode", color = CoralError)
                }
                if (prefs.isDemoMode) {
                    StatusPill(label = "LOCAL DEMO MODE", color = AmberWarning)
                } else {
                    val statusColor = when (activeHealth?.status) {
                        ModelAvailabilityStatus.AVAILABLE -> EmeraldSuccess
                        ModelAvailabilityStatus.LOADING -> AmberWarning
                        else -> CoralError
                    }
                    val statusText = when (activeHealth?.status) {
                        ModelAvailabilityStatus.AVAILABLE -> "Backend Online"
                        else -> "Backend Unreachable"
                    }
                    StatusPill(label = statusText, color = statusColor)
                }
            }
        }

        // Hero Liquid Glass Orb & New Chat CTA
        item {
            LiquidGlassCard(
                highlightBorder = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    AnimatedAiOrb(size = 92.dp, isActive = true)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Liquid Glass Intelligence",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Bilingual বাংলা & English AI • Active: ${prefs.activeModelId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        GlowingActionButton(
                            text = "Start New Chat",
                            onClick = {
                                haptic.triggerLtHaptic(hapticsOn)
                                onNewChat()
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.AddComment, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_new_chat_button")
                        )
                    }
                }
            }
        }

        // Model Status Interactive Strip
        item {
            LiquidGlassCard(
                onClick = { haptic.triggerLtHaptic(hapticsOn); onNavigate(Routes.MODELS) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_model_status_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CyanGlow)
                        Column {
                            Text("Model Status & Engine", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = activeHealth?.detail ?: "Tap to inspect open-weight models & health",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Open Model Center")
                }
            }
        }

        // Recent Conversations
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent Conversations", style = MaterialTheme.typography.titleLarge)
                IconButton(
                    onClick = { onNavigate(Routes.HISTORY) },
                    modifier = Modifier.testTag("home_all_history_button")
                ) {
                    Icon(Icons.Rounded.History, contentDescription = "All history")
                }
            }
            if (recentConversations.isEmpty()) {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No conversations yet. Tap 'Start New Chat' or pick an AI capability below.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recentConversations.take(6), key = { it.id }) { conv ->
                        LiquidGlassCard(
                            onClick = {
                                haptic.triggerLtHaptic(hapticsOn)
                                onOpenConversation(conv.id)
                            },
                            modifier = Modifier.width(220.dp)
                        ) {
                            Text(
                                text = conv.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = conv.summary.ifBlank { "Folder: ${conv.folderName}" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // All AI Ecosystem Capabilities Grid (2 columns responsive)
        item {
            Text("LT AI Ecosystem", style = MaterialTheme.typography.titleLarge)
        }

        items(quickTiles.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { tile ->
                    LiquidGlassCard(
                        onClick = {
                            haptic.triggerLtHaptic(hapticsOn)
                            tile.onClick()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag(tile.tag)
                    ) {
                        Icon(
                            imageVector = tile.icon,
                            contentDescription = tile.title,
                            tint = tile.tint,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = tile.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tile.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}
