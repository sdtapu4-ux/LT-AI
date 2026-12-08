package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAnimationSettings
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PerformanceMode
import com.example.ui.theme.RoyalBlue
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun HapticFeedback.triggerLtHaptic(enabled: Boolean) {
    if (enabled) performHapticFeedback(HapticFeedbackType.TextHandleMove)
}

@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val anim = LocalAnimationSettings.current
    val isDark = MaterialTheme.colorScheme.background == ObsidianVoid
    val motionFactor = anim.effectiveMotionFactor
    val lightingFactor = anim.effectiveLightingFactor

    val infiniteTransition = rememberInfiniteTransition(label = "bg_aurora")
    val phase by if (motionFactor > 0f && anim.performanceMode != PerformanceMode.PERFORMANCE) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (14000 / anim.motionSpeed.coerceIn(0.4f, 2.0f)).toInt(),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "aurora_phase"
        )
    } else {
        remember { mutableStateOf(0.5f) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .drawBehind {
                if (lightingFactor > 0.05f) {
                    val shiftX = cos(phase) * size.width * 0.12f * motionFactor
                    val shiftY = sin(phase) * size.height * 0.08f * motionFactor
                    val alphaScale = (if (isDark) 0.22f else 0.14f) * lightingFactor

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(CyanGlow.copy(alpha = alphaScale), Color.Transparent),
                            center = Offset(size.width * 0.2f + shiftX, size.height * 0.14f + shiftY),
                            radius = size.width * 0.72f
                        ),
                        center = Offset(size.width * 0.2f + shiftX, size.height * 0.14f + shiftY),
                        radius = size.width * 0.72f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ElectricViolet.copy(alpha = alphaScale * 0.9f), Color.Transparent),
                            center = Offset(size.width * 0.85f - shiftX, size.height * 0.52f - shiftY),
                            radius = size.width * 0.68f
                        ),
                        center = Offset(size.width * 0.85f - shiftX, size.height * 0.52f - shiftY),
                        radius = size.width * 0.68f
                    )
                    if (anim.performanceMode == PerformanceMode.ULTRA) {
                        val particleCount = 14
                        for (i in 0 until particleCount) {
                            val angle = phase + i * 0.55f
                            val px = (size.width * ((i * 37 % 100) / 100f)) + cos(angle) * 18f * motionFactor
                            val py = (size.height * ((i * 53 % 100) / 100f)) + sin(angle) * 18f * motionFactor
                            drawCircle(
                                color = CyanBright.copy(alpha = 0.20f * lightingFactor),
                                radius = (2.5f + (i % 3)) * 1.5f,
                                center = Offset(px, py)
                            )
                        }
                    }
                }
            }
    ) {
        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    highlightBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background == ObsidianVoid
    val anim = LocalAnimationSettings.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && anim.effectiveMotionFactor > 0f) 0.98f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 400f),
        label = "card_scale"
    )

    val containerColor = if (isDark) {
        Color(0xCC101830)
    } else {
        Color(0xE8FFFFFF)
    }
    val borderBrush = if (highlightBorder) {
        Brush.linearGradient(listOf(CyanGlow.copy(alpha = 0.7f), ElectricViolet.copy(alpha = 0.65f)))
    } else {
        Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
            )
        )
    }

    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(),
                        onClick = onClick
                    )
                } else Modifier
            )
            .border(width = 1.dp, brush = borderBrush, shape = shape),
        shape = shape,
        color = containerColor,
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun AnimatedAiOrb(
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    isActive: Boolean = false,
    isSpeaking: Boolean = false
) {
    val anim = LocalAnimationSettings.current
    val motion = anim.effectiveMotionFactor
    val lighting = anim.effectiveLightingFactor

    val infiniteTransition = rememberInfiniteTransition(label = "ai_orb")
    val rotation by if (motion > 0f) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = ((if (isActive || isSpeaking) 3200 else 7500) / anim.motionSpeed.coerceIn(0.4f, 2.0f)).toInt(),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "orb_rot"
        )
    } else remember { mutableStateOf(0f) }

    val pulse by if (motion > 0f) {
        infiniteTransition.animateFloat(
            initialValue = 0.94f,
            targetValue = if (isActive || isSpeaking) 1.09f else 1.02f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (1500 / anim.motionSpeed.coerceIn(0.4f, 2.0f)).toInt(),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "orb_pulse"
        )
    } else remember { mutableStateOf(1f) }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (this.size.minDimension / 2f) * pulse.coerceAtMost(1.1f)
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            if (lighting > 0.05f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CyanGlow.copy(alpha = (if (isActive || isSpeaking) 0.45f else 0.28f) * lighting),
                            ElectricViolet.copy(alpha = 0.16f * lighting),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius * 1.15f
                    ),
                    radius = radius * 1.15f,
                    center = center
                )
            }

            // Glass Sphere Core
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        CyanGlow.copy(alpha = 0.85f),
                        RoyalBlue.copy(alpha = 0.8f),
                        ElectricViolet.copy(alpha = 0.88f)
                    ),
                    start = Offset(
                        center.x + cos(Math.toRadians(rotation.toDouble())).toFloat() * radius * 0.7f,
                        center.y + sin(Math.toRadians(rotation.toDouble())).toFloat() * radius * 0.7f
                    ),
                    end = Offset(
                        center.x - cos(Math.toRadians(rotation.toDouble())).toFloat() * radius * 0.7f,
                        center.y - sin(Math.toRadians(rotation.toDouble())).toFloat() * radius * 0.7f
                    )
                ),
                radius = radius * 0.64f,
                center = center
            )

            // Outer Orbit Ring
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(CyanBright, ElectricViolet, RoyalBlue, CyanBright)
                ),
                startAngle = rotation,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.82f, center.y - radius * 0.82f),
                size = androidx.compose.ui.geometry.Size(radius * 1.64f, radius * 1.64f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Specular Glass Highlight
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = radius * 0.16f,
                center = Offset(center.x - radius * 0.22f, center.y - radius * 0.24f)
            )
        }
        Text(
            text = "LT",
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        )
    }
}

@Composable
fun GlowingActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val anim = LocalAnimationSettings.current
    val shape = RoundedCornerShape(16.dp)
    val gradient = Brush.horizontalGradient(
        colors = if (enabled) listOf(CyanGlow, RoyalBlue, ElectricViolet)
        else listOf(Color.Gray.copy(alpha = 0.4f), Color.DarkGray.copy(alpha = 0.4f))
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(50.dp)
            .clip(shape)
            .background(gradient),
        shape = shape,
        color = Color.Transparent,
        border = if (anim.effectiveLightingFactor > 0.2f && enabled) {
            BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
        } else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White
            )
        }
    }
}

@Composable
fun VoiceWaveformVisualizer(
    isListening: Boolean,
    isSpeaking: Boolean,
    modifier: Modifier = Modifier
) {
    val anim = LocalAnimationSettings.current
    val motion = anim.effectiveMotionFactor
    val infiniteTransition = rememberInfiniteTransition(label = "waveform")
    val phase by if (motion > 0f && (isListening || isSpeaking)) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
    } else remember { mutableStateOf(0f) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
    ) {
        val bars = 28
        val barWidth = (size.width / (bars * 1.8f)).coerceAtLeast(3.dp.toPx())
        val gap = (size.width - bars * barWidth) / (bars + 1)
        val centerY = size.height / 2f

        for (i in 0 until bars) {
            val amp = if (isListening || isSpeaking) {
                val wave = 0.35f + 0.65f * kotlin.math.abs(sin(phase + i * 0.42f))
                (size.height * 0.42f) * wave
            } else {
                size.height * 0.08f
            }
            val x = gap + i * (barWidth + gap)
            val color = if (i % 2 == 0) CyanGlow else ElectricViolet
            drawLine(
                color = color,
                start = Offset(x, centerY - amp),
                end = Offset(x, centerY + amp),
                strokeWidth = barWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun TypingDotsIndicator(modifier: Modifier = Modifier) {
    val anim = LocalAnimationSettings.current
    val infinite = rememberInfiniteTransition(label = "typing_dots")
    val progress by if (anim.effectiveMotionFactor > 0f) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dots"
        )
    } else remember { mutableStateOf(1f) }

    Row(
        modifier = modifier.padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { index ->
            val active = kotlin.math.abs(progress - index) < 0.75f
            Box(
                modifier = Modifier
                    .size(if (active) 9.dp else 7.dp)
                    .clip(CircleShape)
                    .background(if (active) CyanGlow else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun MessageEntranceWrapper(
    key: Any,
    content: @Composable () -> Unit
) {
    val anim = LocalAnimationSettings.current
    if (anim.effectiveMotionFactor == 0f) {
        content()
        return
    }
    var visible by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key) { visible = true }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 5 }
    ) {
        content()
    }
}

@Composable
fun MarkdownAndCodeMessageBody(
    text: String,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val segments = remember(text) { parseCodeSegments(text) }

    SelectionContainer(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            segments.forEach { segment ->
                if (segment.isCode) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF070C1A),
                        border = BorderStroke(1.dp, CyanGlow.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = segment.language.ifBlank { "code" }.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanGlow
                                )
                                IconButton(
                                    onClick = { clipboard.setText(AnnotatedString(segment.content)) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy code",
                                        tint = CyanBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = highlightCodeSyntax(segment.content),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = Color(0xFFE2E8F0)
                                )
                            )
                        }
                    }
                } else if (segment.content.isNotBlank()) {
                    Text(
                        text = formatInlineMarkdown(segment.content),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private data class MessageSegment(
    val content: String,
    val isCode: Boolean,
    val language: String = ""
)

private fun parseCodeSegments(input: String): List<MessageSegment> {
    val result = mutableListOf<MessageSegment>()
    val regex = Regex("```([a-zA-Z0-9_+\\-#]*)\\n?([\\s\\S]*?)```")
    var lastIndex = 0
    for (match in regex.findAll(input)) {
        if (match.range.first > lastIndex) {
            result.add(MessageSegment(input.substring(lastIndex, match.range.first).trim(), false))
        }
        result.add(
            MessageSegment(
                content = match.groupValues[2].trimEnd(),
                isCode = true,
                language = match.groupValues[1]
            )
        )
        lastIndex = match.range.last + 1
    }
    if (lastIndex < input.length) {
        result.add(MessageSegment(input.substring(lastIndex).trim(), false))
    }
    if (result.isEmpty()) result.add(MessageSegment(input, false))
    return result
}

private fun formatInlineMarkdown(text: String): AnnotatedString {
    return buildAnnotatedString {
        var i = 0
        while (i < text.length) {
            when {
                text.startsWith("**", i) -> {
                    val end = text.indexOf("**", i + 2)
                    if (end != -1) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(text.substring(i + 2, end))
                        }
                        i = end + 2
                    } else {
                        append(text[i]); i++
                    }
                }
                text.startsWith("`", i) -> {
                    val end = text.indexOf("`", i + 1)
                    if (end != -1) {
                        withStyle(
                            SpanStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = CyanBright,
                                background = Color(0x3300E5FF)
                            )
                        ) {
                            append(" ${text.substring(i + 1, end)} ")
                        }
                        i = end + 1
                    } else {
                        append(text[i]); i++
                    }
                }
                text.startsWith("*", i) && (i == 0 || text[i - 1] != '*') -> {
                    val end = text.indexOf("*", i + 1)
                    if (end != -1 && end > i + 1) {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(text.substring(i + 1, end))
                        }
                        i = end + 1
                    } else {
                        append(text[i]); i++
                    }
                }
                else -> {
                    append(text[i])
                    i++
                }
            }
        }
    }
}

private fun highlightCodeSyntax(code: String): AnnotatedString {
    val keywords = setOf(
        "fun", "val", "var", "class", "object", "interface", "return", "if", "else", "when",
        "for", "while", "import", "package", "def", "async", "await", "from", "const", "let",
        "function", "public", "private", "suspend", "data", "sealed", "SELECT", "FROM", "WHERE"
    )
    return buildAnnotatedString {
        val tokenRegex = Regex("(\"[^\"]*\"|'[^']*'|//[^\\n]*|#[^\\n]*|\\b[A-Za-z_][A-Za-z0-9_]*\\b)")
        var idx = 0
        for (match in tokenRegex.findAll(code)) {
            if (match.range.first > idx) {
                append(code.substring(idx, match.range.first))
            }
            val token = match.value
            val style = when {
                token.startsWith("//") || token.startsWith("#") -> SpanStyle(color = Color(0xFF64748B))
                token.startsWith("\"") || token.startsWith("'") -> SpanStyle(color = Color(0xFF34D399))
                token in keywords -> SpanStyle(color = Color(0xFFA78BFA), fontWeight = FontWeight.SemiBold)
                else -> SpanStyle(color = Color(0xFFE2E8F0))
            }
            withStyle(style) { append(token) }
            idx = match.range.last + 1
        }
        if (idx < code.length) append(code.substring(idx))
    }
}
