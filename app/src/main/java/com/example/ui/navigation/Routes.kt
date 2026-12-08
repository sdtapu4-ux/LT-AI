package com.example.ui.navigation

object Routes {
    const val SPLASH = "splash"
    const val WELCOME = "welcome"
    const val HOME = "home"
    const val CHAT = "chat"
    const val CHAT_WITH_ID = "chat/{conversationId}"
    const val VOICE = "voice"
    const val TOOLS = "tools"
    const val VISION = "vision"
    const val PDF = "pdf"
    const val MODELS = "models"
    const val HISTORY = "history"
    const val LIBRARY = "library"
    const val MEMORY = "memory"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"
    const val ABOUT = "about"

    fun chatRoute(conversationId: String? = null): String =
        if (conversationId.isNullOrBlank()) CHAT else "chat/$conversationId"
}
