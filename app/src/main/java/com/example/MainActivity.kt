package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.navigation.Routes
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AiToolsScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.ModelsScreen
import com.example.ui.screens.PdfAssistantScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.VisionScreen
import com.example.ui.screens.VoiceScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.LtAiTheme
import com.example.ui.viewmodel.LtAiViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as LtAiApplication

        setContent {
            val viewModel: LtAiViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        return LtAiViewModel(app, app.repository) as T
                    }
                }
            )
            LtAiRootApp(viewModel)
        }
    }
}

private data class NavTab(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun LtAiRootApp(viewModel: LtAiViewModel) {
    val prefs by viewModel.preferences.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()
    val conversations by viewModel.conversations.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val activeConv by viewModel.activeConversation.collectAsState()
    val activeMessages by viewModel.activeMessages.collectAsState()
    val composerText by viewModel.composerText.collectAsState()
    val attachments by viewModel.attachments.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val documents by viewModel.documents.collectAsState()
    val memories by viewModel.memories.collectAsState()
    val models by viewModel.models.collectAsState()
    val healthStates by viewModel.modelHealthStates.collectAsState()
    val usageRecords by viewModel.usageRecords.collectAsState()
    val statusBanner by viewModel.statusBanner.collectAsState()
    val webSearchResults by viewModel.webSearchResults.collectAsState()
    val webSearchMessage by viewModel.webSearchMessage.collectAsState()
    val isSearchingWeb by viewModel.isSearchingWeb.collectAsState()
    val voiceHistory by viewModel.voiceHistory.collectAsState()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showChrome = currentRoute != Routes.SPLASH && currentRoute != Routes.WELCOME
    val useRail = LocalConfiguration.current.screenWidthDp >= 720

    val navTabs = listOf(
        NavTab(Routes.HOME, "Home", Icons.Rounded.Home),
        NavTab(Routes.CHAT, "Chat", Icons.Rounded.ChatBubble),
        NavTab(Routes.TOOLS, "Tools", Icons.Rounded.AutoAwesome),
        NavTab(Routes.LIBRARY, "Library", Icons.Rounded.LibraryBooks),
        NavTab(Routes.SETTINGS, "Settings", Icons.Rounded.Settings)
    )

    LtAiTheme(
        themeMode = prefs.themeMode,
        textScale = prefs.textScale,
        animationSettings = prefs.animationSettings
    ) {
        LiquidGlassBackdrop {
            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (showChrome && !useRail) {
                        NavigationBar(modifier = Modifier.testTag("bottom_navigation_bar")) {
                            navTabs.forEach { tab ->
                                val selected = backStackEntry?.destination?.hierarchy?.any {
                                    it.route == tab.route || (tab.route == Routes.CHAT && it.route == Routes.CHAT_WITH_ID)
                                } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (tab.route == Routes.CHAT) {
                                            viewModel.openConversation(activeConv?.id)
                                        }
                                        navController.navigate(tab.route) {
                                            launchSingleTop = true
                                        }
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("nav_${tab.label.lowercase()}")
                                )
                            }
                        }
                    }
                },
                snackbarHost = {
                    statusBanner?.let { msg ->
                        Snackbar(
                            modifier = Modifier.padding(12.dp),
                            action = {
                                TextButton(onClick = { viewModel.clearStatusBanner() }) { Text("OK") }
                            }
                        ) { Text(msg) }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showChrome && useRail) {
                        NavigationRail {
                            navTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (tab.route == Routes.CHAT) viewModel.openConversation(activeConv?.id)
                                        navController.navigate(tab.route) { launchSingleTop = true }
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.SPLASH
                        ) {
                            composable(Routes.SPLASH) {
                                SplashScreen(
                                    onboardingCompleted = prefs.onboardingCompleted,
                                    onContinue = { goHome ->
                                        val dest = if (goHome) Routes.HOME else Routes.WELCOME
                                        navController.navigate(dest) {
                                            popUpTo(Routes.SPLASH) { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable(Routes.WELCOME) {
                                WelcomeScreen(
                                    onStartDemoMode = {
                                        viewModel.setDemoMode(true)
                                        viewModel.setOnboardingCompleted()
                                        navController.navigate(Routes.HOME) {
                                            popUpTo(Routes.WELCOME) { inclusive = true }
                                        }
                                    },
                                    onConfigureBackend = {
                                        viewModel.setOnboardingCompleted()
                                        navController.navigate(Routes.SETTINGS) {
                                            popUpTo(Routes.WELCOME) { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable(Routes.HOME) {
                                HomeScreen(
                                    prefs = prefs,
                                    isOnline = isOnline,
                                    activeHealth = healthStates[prefs.activeModelId],
                                    recentConversations = conversations.filter { !it.isArchived },
                                    onNavigate = { route -> navController.navigate(route) },
                                    onNewChat = {
                                        viewModel.openConversation(null)
                                        navController.navigate(Routes.CHAT)
                                    },
                                    onOpenConversation = { id ->
                                        viewModel.openConversation(id)
                                        navController.navigate(Routes.chatRoute(id))
                                    },
                                    onStartPresetPrompt = { title, prompt ->
                                        viewModel.startNewChatWithPrompt(title, prompt) { id ->
                                            navController.navigate(Routes.chatRoute(id))
                                        }
                                    }
                                )
                            }

                            composable(Routes.CHAT) {
                                ChatScreen(
                                    conversation = activeConv,
                                    messages = activeMessages,
                                    composerText = composerText,
                                    attachments = attachments,
                                    isGenerating = isGenerating,
                                    prefs = prefs,
                                    isOnline = isOnline,
                                    onBack = { navController.popBackStack() },
                                    onComposerChange = viewModel::updateComposerText,
                                    onSend = { viewModel.sendCurrentMessage() },
                                    onStop = viewModel::stopGeneration,
                                    onNewChat = { viewModel.openConversation(null) },
                                    onRename = { t -> activeConv?.id?.let { viewModel.renameConversation(it, t) } },
                                    onTogglePin = { activeConv?.id?.let(viewModel::togglePin) },
                                    onToggleArchive = { activeConv?.id?.let(viewModel::toggleArchive) },
                                    onSetFolder = { f -> activeConv?.id?.let { viewModel.setFolder(it, f) } },
                                    onDeleteChat = { activeConv?.id?.let(viewModel::deleteConversation) },
                                    onRegenerate = viewModel::regenerateLastResponse,
                                    onEditUserMessage = viewModel::editAndResendUserMessage,
                                    onAddImage = viewModel::addImageAttachment,
                                    onAddDocument = viewModel::addDocumentAttachment,
                                    onRemoveAttachment = viewModel::removeAttachment,
                                    onSwitchLanguage = viewModel::setPreferredLanguage,
                                    onOpenVoice = { navController.navigate(Routes.VOICE) }
                                )
                            }

                            composable(Routes.CHAT_WITH_ID) { entry ->
                                val convId = entry.arguments?.getString("conversationId")
                                if (convId != null && activeConv?.id != convId) {
                                    viewModel.openConversation(convId)
                                }
                                ChatScreen(
                                    conversation = activeConv,
                                    messages = activeMessages,
                                    composerText = composerText,
                                    attachments = attachments,
                                    isGenerating = isGenerating,
                                    prefs = prefs,
                                    isOnline = isOnline,
                                    onBack = { navController.popBackStack() },
                                    onComposerChange = viewModel::updateComposerText,
                                    onSend = { viewModel.sendCurrentMessage() },
                                    onStop = viewModel::stopGeneration,
                                    onNewChat = { viewModel.openConversation(null) },
                                    onRename = { t -> activeConv?.id?.let { viewModel.renameConversation(it, t) } },
                                    onTogglePin = { activeConv?.id?.let(viewModel::togglePin) },
                                    onToggleArchive = { activeConv?.id?.let(viewModel::toggleArchive) },
                                    onSetFolder = { f -> activeConv?.id?.let { viewModel.setFolder(it, f) } },
                                    onDeleteChat = { activeConv?.id?.let(viewModel::deleteConversation) },
                                    onRegenerate = viewModel::regenerateLastResponse,
                                    onEditUserMessage = viewModel::editAndResendUserMessage,
                                    onAddImage = viewModel::addImageAttachment,
                                    onAddDocument = viewModel::addDocumentAttachment,
                                    onRemoveAttachment = viewModel::removeAttachment,
                                    onSwitchLanguage = viewModel::setPreferredLanguage,
                                    onOpenVoice = { navController.navigate(Routes.VOICE) }
                                )
                            }

                            composable(Routes.VOICE) {
                                VoiceScreen(
                                    prefs = prefs,
                                    voiceController = viewModel.voiceController,
                                    voiceHistory = voiceHistory,
                                    isGenerating = isGenerating,
                                    onBack = { navController.popBackStack() },
                                    onSetVoiceSettings = viewModel::setVoiceSettings,
                                    onSubmitVoicePrompt = viewModel::sendVoiceTurn
                                )
                            }

                            composable(Routes.VISION) {
                                val activeModel = models.firstOrNull { it.id == prefs.activeModelId }
                                VisionScreen(
                                    activeModel = activeModel,
                                    prefs = prefs,
                                    onBack = { navController.popBackStack() },
                                    onAttachImageToChat = { uri, prompt ->
                                        viewModel.openConversation(null)
                                        viewModel.addImageAttachment(uri)
                                        viewModel.updateComposerText(prompt)
                                        navController.navigate(Routes.CHAT)
                                    },
                                    onSwitchToVisionModel = { navController.navigate(Routes.MODELS) }
                                )
                            }

                            composable(Routes.PDF) {
                                PdfAssistantScreen(
                                    documents = documents,
                                    onBack = { navController.popBackStack() },
                                    onUploadDocument = viewModel::ingestDocumentFromPicker,
                                    onDeleteDocument = viewModel::deleteDocument,
                                    onAskDocumentQuestion = { doc, prompt ->
                                        viewModel.startNewChatWithPrompt("PDF: ${doc.fileName}", prompt) { id ->
                                            navController.navigate(Routes.chatRoute(id))
                                        }
                                    }
                                )
                            }

                            composable(Routes.TOOLS) {
                                AiToolsScreen(
                                    webSearchResults = webSearchResults,
                                    webSearchMessage = webSearchMessage,
                                    isSearchingWeb = isSearchingWeb,
                                    onBack = { navController.popBackStack() },
                                    onRunWebSearch = viewModel::runWebSearch,
                                    onLaunchToolPrompt = { title, prompt ->
                                        viewModel.startNewChatWithPrompt(title, prompt) { id ->
                                            navController.navigate(Routes.chatRoute(id))
                                        }
                                    }
                                )
                            }

                            composable(Routes.MODELS) {
                                ModelsScreen(
                                    models = models,
                                    healthStates = healthStates,
                                    prefs = prefs,
                                    onBack = { navController.popBackStack() },
                                    onRefreshHealth = viewModel::refreshModelHealth,
                                    onSelectModel = viewModel::selectModel,
                                    onUpdateGenParams = viewModel::setGenerationParams
                                )
                            }

                            composable(Routes.HISTORY) {
                                HistoryScreen(
                                    conversations = conversations,
                                    searchQuery = searchQuery,
                                    onSearchChange = viewModel::setSearchQuery,
                                    onBack = { navController.popBackStack() },
                                    onOpenConversation = { id ->
                                        viewModel.openConversation(id)
                                        navController.navigate(Routes.chatRoute(id))
                                    },
                                    onTogglePin = viewModel::togglePin,
                                    onToggleArchive = viewModel::toggleArchive,
                                    onDeleteConversation = viewModel::deleteConversation
                                )
                            }

                            composable(Routes.LIBRARY) {
                                LibraryScreen(
                                    documents = documents,
                                    onBack = { navController.popBackStack() },
                                    onOpenPdf = { navController.navigate(Routes.PDF) },
                                    onUsePromptTemplate = { title, prompt ->
                                        viewModel.startNewChatWithPrompt(title, prompt) { id ->
                                            navController.navigate(Routes.chatRoute(id))
                                        }
                                    }
                                )
                            }

                            composable(Routes.MEMORY) {
                                MemoryScreen(
                                    memories = memories,
                                    memoryEnabled = prefs.memoryEnabled,
                                    onBack = { navController.popBackStack() },
                                    onToggleGlobalMemory = viewModel::setMemoryEnabled,
                                    onAddMemory = viewModel::addMemory,
                                    onToggleMemoryItem = viewModel::toggleMemory,
                                    onDeleteMemoryItem = viewModel::deleteMemory,
                                    onClearAllChats = viewModel::clearAllHistory
                                )
                            }

                            composable(Routes.PROFILE) {
                                ProfileScreen(
                                    prefs = prefs,
                                    usageRecords = usageRecords,
                                    conversationCount = conversations.size,
                                    onBack = { navController.popBackStack() },
                                    onLogin = viewModel::login,
                                    onRegister = viewModel::register,
                                    onLogout = viewModel::logout,
                                    onExportData = viewModel::exportAllDataText,
                                    onClearAllData = viewModel::clearAllHistory,
                                    onNavigate = { navController.navigate(it) }
                                )
                            }

                            composable(Routes.SETTINGS) {
                                SettingsScreen(
                                    prefs = prefs,
                                    isOnline = isOnline,
                                    deviceRamMb = viewModel.deviceRamMb,
                                    ramTier = viewModel.ramTier,
                                    onBack = { navController.popBackStack() },
                                    onSetThemeMode = viewModel::setThemeMode,
                                    onUpdateAnimation = viewModel::updateAnimationSettings,
                                    onSetTextScale = viewModel::setTextScale,
                                    onSetBackendUrl = viewModel::setBackendUrl,
                                    onSetDemoMode = viewModel::setDemoMode,
                                    onSetLanguage = viewModel::setPreferredLanguage,
                                    onSetMemoryEnabled = viewModel::setMemoryEnabled,
                                    onSetRetryCount = viewModel::setAutoRetryCount,
                                    onClearHistory = viewModel::clearAllHistory,
                                    onNavigate = { navController.navigate(it) }
                                )
                            }

                            composable(Routes.ABOUT) {
                                AboutScreen(onBack = { navController.popBackStack() })
                            }
                        }
                    }
                }
            }
        }
    }
}
