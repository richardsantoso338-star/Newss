package id.hpdealfinder.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import id.hpdealfinder.R
import id.hpdealfinder.data.MallHuntConstants
import id.hpdealfinder.data.ai.ApkChatMessage
import id.hpdealfinder.data.ai.ChatbotUiState
import id.hpdealfinder.ui.glasmio.GlasmioPillSurface
import id.hpdealfinder.ui.glasmio.GlasmioTheme
import id.hpdealfinder.ui.theme.LocalMallHuntColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatbotSheet(
    messages: List<ApkChatMessage>,
    chatState: ChatbotUiState,
    totalApkItems: Int,
    aiItemsCount: Int,
    onDismiss: () -> Unit,
    onSendMessage: (String) -> Unit,
    onResetChat: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glassColors = GlasmioTheme.colors
    val semantic = LocalMallHuntColors.current
    val listState = rememberLazyListState()
    var inputText by rememberSaveable { mutableStateOf("") }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val isBusy = chatState is ChatbotUiState.Loading || chatState is ChatbotUiState.Streaming

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = glassColors.groupedBackground,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .imePadding()
        ) {
            // Top Chatbot Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(glassColors.accent)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "AI Chatbot",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Chatbot Ringkas APK",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = glassColors.content
                        )
                        Text(
                            text = "Membahas $totalApkItems hasil APK ($aiItemsCount AI muncul) · Gemini",
                            style = MaterialTheme.typography.labelSmall,
                            color = glassColors.secondaryContent
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onResetChat,
                        enabled = !isBusy,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_chat_reset")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Ringkas Ulang Hasil APK",
                            tint = glassColors.content
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_chat_close")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Tutup Chatbot",
                            tint = glassColors.content
                        )
                    }
                }
            }

            HorizontalDivider(color = semantic.hairline, thickness = 0.6.dp)

            // Quick Prompt Pills scoped strictly to APK items
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val quickPrompts = listOf(
                    "Ringkas semua hasil di APK",
                    "AI apa yang muncul waktu itu?",
                    "Promo & gratisan paling ramai",
                    "Postingan media sosial terbaru"
                )
                quickPrompts.forEachIndexed { idx, prompt ->
                    AssistChip(
                        onClick = { if (!isBusy) onSendMessage(prompt) },
                        enabled = !isBusy,
                        shape = CircleShape,
                        label = { Text(prompt, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("chip_chat_prompt_$idx")
                    )
                }
            }

            // Dedicated unobstructed Avengers visual stage inside AI Chatbot (zero overlapping text)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = glassColors.elevatedBackground,
                border = BorderStroke(0.6.dp, semantic.hairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 6.dp)
                    .testTag("chatbot_avengers_banner")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.bg_avengers_heroes),
                        contentDescription = "Ilustrasi Hero AI Chatbot",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                    )
                }
            }

            // Conversation List
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (messages.isEmpty() && chatState is ChatbotUiState.Idle) {
                    item(key = "chat_intro") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = glassColors.elevatedBackground,
                            border = BorderStroke(0.6.dp, semantic.hairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Tanya apa saja tentang isi APK saat ini",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = glassColors.content
                                )
                                Text(
                                    text = "Chatbot ini terhubung langsung ke Gemini via Firebase AI Logic dan hanya meringkas/menjawab berdasarkan $totalApkItems postingan media sosial, AI, promo, mall, gratisan, dan simpanan di APK.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glassColors.secondaryContent
                                )
                            }
                        }
                    }
                }

                items(items = messages, key = { it.id }) { msg ->
                    ChatMessageBubble(message = msg)
                }

                if (chatState is ChatbotUiState.Loading) {
                    item(key = "chat_loading") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 6.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Membaca & meringkas $totalApkItems hasil APK...",
                                style = MaterialTheme.typography.bodySmall,
                                color = glassColors.secondaryContent
                            )
                        }
                    }
                }

                if (chatState is ChatbotUiState.Error) {
                    item(key = "chat_error") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = chatState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                if (!chatState.lastUserPrompt.isNullOrBlank()) {
                                    TextButton(
                                        onClick = { onSendMessage(chatState.lastUserPrompt) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text("Coba Kirim Ulang")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = semantic.hairline, thickness = 0.6.dp)

            // Bottom Chat Input Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Tanya atau minta ringkasan hasil APK...") },
                    maxLines = 3,
                    singleLine = false,
                    shape = RoundedCornerShape(24.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            val trimmed = inputText.trim()
                            if (trimmed.isNotEmpty() && !isBusy) {
                                inputText = ""
                                onSendMessage(trimmed)
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = glassColors.elevatedBackground,
                        unfocusedContainerColor = glassColors.elevatedBackground
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_ai_chat")
                )

                GlasmioPillSurface(
                    onClick = {
                        val trimmed = inputText.trim()
                        if (trimmed.isNotEmpty() && !isBusy) {
                            inputText = ""
                            onSendMessage(trimmed)
                        }
                    },
                    enabled = inputText.isNotBlank() && !isBusy,
                    prominent = true,
                    tintColor = glassColors.accent,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_send_ai_chat")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Kirim Pesan Chatbot",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ChatMessageBubble(message: ApkChatMessage) {
    val glassColors = GlasmioTheme.colors
    val semantic = LocalMallHuntColors.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp
            ),
            color = if (message.isUser) glassColors.accent else glassColors.elevatedBackground,
            border = if (message.isUser) null else BorderStroke(0.6.dp, semantic.hairline),
            modifier = Modifier.widthIn(max = 340.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (message.isUser) MaterialTheme.colorScheme.onPrimary else glassColors.content
                )
                if (!message.isUser) {
                    val clock = MallHuntConstants.formatClockWib(message.timestampMillis)
                    val meta = buildString {
                        append(clock).append(" WIB")
                        message.modelUsed?.let { append(" · ").append(it) }
                        if (message.isStreaming) append(" · mengetik...")
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = glassColors.secondaryContent
                    )
                }
            }
        }
    }
}
