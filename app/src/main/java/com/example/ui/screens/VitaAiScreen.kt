package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.data.DAILY_AI_LIMIT
import com.example.i18n.AppStrings
import com.example.model.AiChatMessage
import com.example.model.UserProfile
import com.example.ui.theme.FormattedAiText
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalVitalifeColors

@Composable
fun VitaAiScreen(
    profile: UserProfile?,
    strings: AppStrings,
    language: AppLanguage,
    messages: List<AiChatMessage>,
    streamingText: String?,
    isLoading: Boolean,
    errorMessage: String?,
    dailyUsage: Int,
    onSendMessage: (String) -> Unit,
    onRetryLast: () -> Unit,
    onEnableConsent: () -> Unit,
    onClearChat: () -> Unit
) {
    val ext = LocalVitalifeColors.current
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val quickPrompts = if (language == AppLanguage.BN) {
        listOf(
            "আজকের আমার পানি, ঘুম ও ব্যায়াম দেখে ৩টি সহজ পরামর্শ দাও।",
            "আমার জন্য স্বাস্থ্যকর সকালের নাস্তা সাজেস্ট করো।",
            "সাশ্রয়ী বাংলাদেশি খাবারে সুষম মেনু দাও।",
            "আমার ঘুমের রুটিন কীভাবে ভালো করতে পারি?",
            "পড়াশোনার ফাঁকে ২ মিনিটের মুভমেন্ট আইডিয়া দাও।"
        )
    } else {
        listOf(
            "Check my wellness stats today and give 3 quick tips.",
            "Suggest balanced meals using affordable Bangladeshi foods.",
            "How can I improve my sleep routine?",
            "Healthy Bangladeshi breakfast with egg or dal substitutions",
            "আমার জন্য স্বাস্থ্যকর সকালের নাস্তা সাজেস্ট করো।"
        )
    }

    LaunchedEffect(messages.size, streamingText) {
        val totalItems = messages.size + if (streamingText != null) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    fun submitInput() {
        if (!isLoading && inputText.isNotBlank()) {
            val toSend = inputText
            inputText = ""
            onSendMessage(toSend)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.AutoAwesome, null, tint = ext.cyanAccent)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(strings.vitaAiTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${strings.vitaAiSubtitle} • ${strings.dailyUsageLabel}: $dailyUsage/$DAILY_AI_LIMIT",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onClearChat, modifier = Modifier.testTag("ai_clear_chat")) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = strings.clearChat, tint = ext.coralAlert)
                    }
                }
            }

            if (profile != null && !profile.aiConsentGranted) {
                Spacer(Modifier.height(8.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = ext.amberWarning.copy(alpha = 0.6f),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.consentRequiredBanner,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onEnableConsent) {
                            Text(strings.enableConsent, color = ext.cyanAccent)
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickPrompts) { prompt ->
                    AssistChip(
                        onClick = { if (!isLoading) onSendMessage(prompt) },
                        enabled = !isLoading,
                        label = { Text(prompt, maxLines = 1) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                if (messages.isEmpty() && streamingText == null) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (language == AppLanguage.BN) {
                                    "হ্যালো! আমি ভিটা এআই। আপনি বাংলা বা ইংরেজিতে পুষ্টি, ঘুম, শরীরচর্চা ও দৈনন্দিন রুটিন সম্পর্কে যেকোনো প্রশ্ন করতে পারেন।"
                                } else {
                                    "Hi! I am VITA AI. Ask me anything in English or বাংলা about balanced Bangladeshi meals, sleep routines, hydration, or healthy daily habits."
                                },
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    ChatBubble(isUser = msg.role == "user", text = msg.content)
                }

                if (streamingText != null) {
                    item(key = "streaming_bubble") {
                        ChatBubble(
                            isUser = false,
                            text = streamingText.ifBlank {
                                if (language == AppLanguage.BN) "ভিটা এআই চিন্তা করছে..." else "VITA AI is thinking..."
                            }
                        )
                    }
                }
            }

            if (errorMessage != null) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    borderColor = ext.coralAlert.copy(alpha = 0.65f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.coralAlert,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onRetryLast,
                            enabled = !isLoading,
                            modifier = Modifier.testTag("vita_ai_retry_btn")
                        ) {
                            Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(16.dp), tint = ext.cyanAccent)
                            Spacer(Modifier.width(4.dp))
                            Text(strings.retry, color = ext.cyanAccent)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it.take(1500) },
                    placeholder = { Text(strings.vitaAiPlaceholder) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submitInput() }),
                    modifier = Modifier.weight(1f).testTag("vita_ai_input"),
                    maxLines = 4
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = { submitInput() },
                    enabled = !isLoading && inputText.isNotBlank(),
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(listOf(ext.cyanAccent, ext.violetAccent))
                        )
                        .testTag("vita_ai_send_btn")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.send, tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(isUser: Boolean, text: String) {
    val ext = LocalVitalifeColors.current
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    if (isUser) {
                        Brush.horizontalGradient(listOf(ext.blueAccent, ext.violetAccent))
                    } else {
                        Brush.horizontalGradient(listOf(ext.glassBg, ext.glassBg))
                    }
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (isUser) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )
            } else {
                FormattedAiText(
                    rawText = text,
                    textColor = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
