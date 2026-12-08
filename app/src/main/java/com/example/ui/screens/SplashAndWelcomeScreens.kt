package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.AnimatedAiOrb
import com.example.ui.components.GlowingActionButton
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricViolet
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onboardingCompleted: Boolean,
    onContinue: (goToHome: Boolean) -> Unit
) {
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        alpha.animateTo(1f, tween(650))
        delay(1100)
        onContinue(onboardingCompleted)
    }

    LiquidGlassBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.alpha(alpha.value)
            ) {
                AnimatedAiOrb(size = 148.dp, isActive = true)
                Spacer(Modifier.height(24.dp))
                Text(
                    text = "LT AI",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.testTag("splash_title")
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Liquid Glass Intelligence • বাংলা & English",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                StatusPill(label = "by LT Tapu Sutradhar", color = CyanGlow)
            }
        }
    }
}

@Composable
fun WelcomeScreen(
    onStartDemoMode: () -> Unit,
    onConfigureBackend: () -> Unit
) {
    LiquidGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_lt_ai_backdrop),
                    contentDescription = "LT AI Liquid Glass backdrop",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(MaterialTheme.shapes.large)
                )
                Image(
                    painter = painterResource(id = R.drawable.img_lt_ai_logo),
                    contentDescription = "LT AI Logo",
                    modifier = Modifier
                        .size(84.dp)
                        .align(Alignment.BottomCenter)
                        .clip(CircleShape)
                )
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "Welcome to LT AI",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Independent open-weight AI ecosystem engineered for Bengali & English intelligence, RAG knowledge, voice, vision, study, and code.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 540.dp)
            )

            Spacer(Modifier.height(20.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.widthIn(max = 600.dp)
            ) {
                FeatureHighlightRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Open-Weight Model Ecosystem",
                    desc = "Powered by Qwen2.5, Gemma 2, and Llama 3.2 with custom LoRA fine-tuning pipeline."
                )
                FeatureHighlightRow(
                    icon = Icons.Rounded.Language,
                    title = "Natural Bilingual বাংলা & English",
                    desc = "Seamless switching, auto-detection, translation, grammar, and study explanations."
                )
                FeatureHighlightRow(
                    icon = Icons.Rounded.Security,
                    title = "Private & Transparent",
                    desc = "Local Room persistence, user-controlled memory, and zero hidden API keys in APK."
                )
                FeatureHighlightRow(
                    icon = Icons.Rounded.Speed,
                    title = "Adaptive Liquid Glass Engine",
                    desc = "Auto-tuned PERFORMANCE, BALANCED, and ULTRA modes from 3 GB to 16 GB RAM."
                )
            }

            Spacer(Modifier.height(24.dp))
            GlowingActionButton(
                text = "Enter LT AI (Local Demo Mode)",
                onClick = onStartDemoMode,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .testTag("welcome_continue_button")
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onConfigureBackend,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .height(50.dp)
                    .testTag("welcome_backend_button")
            ) {
                Text("Connect FastAPI Backend Server", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String
) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = ElectricViolet,
                modifier = Modifier.size(28.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
