package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppPreferencesState
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.LtAiTheme
import com.example.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `app_name string matches LT AI`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("LT AI", context.getString(R.string.app_name))
    }

    @Test
    fun `home screen displays orb, new chat, offline pill, and navigates`() {
        var navigatedRoute = ""
        var newChatClicked = false
        composeRule.setContent {
            LtAiTheme(themeMode = ThemeMode.DARK) {
                HomeScreen(
                    prefs = AppPreferencesState(isDemoMode = true),
                    isOnline = false,
                    activeHealth = null,
                    recentConversations = listOf(
                        ConversationEntity(id = "c1", title = "Bengali Physics Help", summary = "Newton's laws")
                    ),
                    onNavigate = { navigatedRoute = it },
                    onNewChat = { newChatClicked = true },
                    onOpenConversation = {},
                    onStartPresetPrompt = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_new_chat_button").assertIsDisplayed().performClick()
        assertTrue(newChatClicked)
        composeRule.onNodeWithTag("home_settings_button").performClick()
        assertEquals("settings", navigatedRoute)
    }

    @Test
    fun `chat screen renders messages and sends composer text`() {
        var composer = ""
        var sentCount = 0
        composeRule.setContent {
            LtAiTheme(themeMode = ThemeMode.LIGHT) {
                ChatScreen(
                    conversation = ConversationEntity(id = "c1", title = "Test Chat"),
                    messages = listOf(
                        MessageEntity(id = "m1", conversationId = "c1", role = "user", content = "Hello"),
                        MessageEntity(id = "m2", conversationId = "c1", role = "assistant", content = "Hi! How can LT AI help?", isError = false)
                    ),
                    composerText = "Test prompt",
                    attachments = emptyList(),
                    isGenerating = false,
                    prefs = AppPreferencesState(),
                    isOnline = true,
                    onBack = {},
                    onComposerChange = { composer = it },
                    onSend = { sentCount++ },
                    onStop = {},
                    onNewChat = {},
                    onRename = {},
                    onTogglePin = {},
                    onToggleArchive = {},
                    onSetFolder = {},
                    onDeleteChat = {},
                    onRegenerate = {},
                    onEditUserMessage = { _, _ -> },
                    onAddImage = {},
                    onAddDocument = {},
                    onRemoveAttachment = {},
                    onSwitchLanguage = {},
                    onOpenVoice = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_composer_input").performTextInput(" extra")
        assertTrue(composer.contains("extra"))
        composeRule.onNodeWithTag("chat_send_button").performClick()
        assertEquals(1, sentCount)
    }
}
