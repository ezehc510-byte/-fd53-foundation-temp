package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.api.ConversationSummaryDto
import com.example.model.StudioCatalog
import com.example.ui.components.*
import com.example.ui.state.Fd53UiState
import com.example.ui.theme.LocalFd53Colors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    state: Fd53UiState,
    onSendPrompt: (String, String) -> Unit,
    onAttachUri: (Uri) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onClearChat: () -> Unit,
    onDismissBanner: () -> Unit,
    onSearchConversations: (String) -> Unit = {},
    onOpenConversation: (ConversationSummaryDto) -> Unit = {},
    onUpdateConversation: (id: String, title: String?, isPinned: Boolean?, isArchived: Boolean?) -> Unit = { _, _, _, _ -> },
    onDeleteConversation: (String) -> Unit = {},
    onExportTranscript: () -> String = { "" },
    onOpenAiStudio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ext = LocalFd53Colors.current
    val context = LocalContext.current
    var promptText by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf("Auto") }
    var showConversationsSheet by remember { mutableStateOf(false) }
    var conversationSearch by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<ConversationSummaryDto?>(null) }
    var renameText by remember { mutableStateOf("") }
    var speakingMessageId by remember { mutableStateOf<String?>(null) }

    val modes = listOf("Auto", "General", "Movie", "Business", "Design", "Code", "Legal")
    val pickers = rememberFd53FilePickerLaunchers(onUriPicked = onAttachUri)

    // Built-in Voice Playback (TextToSpeech)
    val tts = remember {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.getDefault()
            }
        }
        instance
    }
    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    // Zero-permission Voice Input via Android RecognizerIntent
    val voiceInputLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                promptText = if (promptText.isBlank()) spoken else "$promptText $spoken"
            }
        }
    }

    fun launchVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to FD53 AI")
        }
        runCatching { voiceInputLauncher.launch(intent) }
    }

    fun shareExport() {
        val text = onExportTranscript()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "FD53 AI Conversation")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Export Chat"))
    }

    ResponsiveContainer(maxWidth = 900.dp, modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Fd53TopBarHeader(
                title = "AI Chat",
                subtitle = state.lastBackendIntentLabel?.let { "$it · FD53 AI Core" }
                    ?: "FD53 AI Core",
                trailing = {
                    IconButton(
                        onClick = {
                            showConversationsSheet = true
                            onSearchConversations(conversationSearch)
                        },
                        modifier = Modifier.testTag("chat_conversations_button")
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = "Conversations history")
                    }
                    if (state.chatMessages.isNotEmpty()) {
                        IconButton(onClick = ::shareExport, modifier = Modifier.testTag("chat_export_button")) {
                            Icon(Icons.Rounded.IosShare, contentDescription = "Export chat")
                        }
                        IconButton(onClick = onClearChat) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear conversation")
                        }
                    }
                }
            )

            SelectableChipStrip(
                options = modes,
                selected = selectedMode,
                onSelect = { selectedMode = it },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            BackendStatusBanner(
                endpoint = state.banner.endpoint,
                message = state.banner.message,
                isSuccess = state.banner.isSuccess,
                onDismiss = onDismissBanner,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (state.chatMessages.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(ext.accentCyan.copy(alpha = 0.25f), ext.accentViolet.copy(alpha = 0.25f))
                                    )
                                )
                                .border(1.dp, ext.glassBorder, RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = ext.accentCyan, modifier = Modifier.size(32.dp))
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("Ask FD53 AI Anything", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Supports Markdown, code blocks, tables, images, videos, files, voice input & playback.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(18.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(StudioCatalog.chatStarters) { starter ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, ext.glassBorder),
                                    modifier = Modifier.clickable { promptText = starter }
                                ) {
                                    Text(
                                        starter,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.chatMessages, key = { it.id }) { msg ->
                            val align = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = align) {
                                Surface(
                                    shape = RoundedCornerShape(
                                        topStart = 20.dp,
                                        topEnd = 20.dp,
                                        bottomStart = if (msg.isUser) 20.dp else 6.dp,
                                        bottomEnd = if (msg.isUser) 6.dp else 20.dp
                                    ),
                                    color = when {
                                        msg.statusError != null -> MaterialTheme.colorScheme.errorContainer
                                        msg.isUser -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (msg.statusError != null) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                                        else ext.glassBorder
                                    ),
                                    modifier = Modifier.widthIn(max = 560.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = msg.timestampLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (msg.statusError != null) MaterialTheme.colorScheme.error
                                                else MaterialTheme.colorScheme.primary
                                            )
                                            if (!msg.isUser) {
                                                val isSpeaking = speakingMessageId == msg.id
                                                IconButton(
                                                    onClick = {
                                                        if (isSpeaking) {
                                                            tts.stop()
                                                            speakingMessageId = null
                                                        } else {
                                                            speakingMessageId = msg.id
                                                            tts.speak(msg.text, TextToSpeech.QUEUE_FLUSH, null, msg.id)
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = if (isSpeaking) Icons.Rounded.StopCircle else Icons.Rounded.VolumeUp,
                                                        contentDescription = if (isSpeaking) "Stop playback" else "Play response aloud",
                                                        modifier = Modifier.size(18.dp),
                                                        tint = ext.accentCyan
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        RichChatMessageContent(
                                            text = msg.text,
                                            imageUrls = msg.imageUrls,
                                            videoUrls = msg.videoUrls,
                                            fileNames = msg.fileNames
                                        )
                                        if (msg.attachments.isNotEmpty()) {
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                "Attached: ${msg.attachments.joinToString()}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (state.isLoading) {
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text("Calling POST /v1/ai/core/chat...", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        state.platformResult?.let { run ->
                            val result = run.result
                            val workflow = state.platformWorkflow ?: run.workflow
                            val scenes = ((result["scenes"] as? List<*>) ?: (result["scene_generation"] as? List<*>)).orEmpty()
                            val jobs = state.platformMediaJobs.ifEmpty { run.mediaJobs }
                            val steps = workflow?.steps.orEmpty()
                            val doneSteps = steps.count { it.status.equals("completed", ignoreCase = true) || it.status.equals("skipped", ignoreCase = true) }
                            item {
                                GlassCard(
                                    shape = RoundedCornerShape(22.dp),
                                    borderColor = ext.accentCyan.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth().testTag("chat_platform_result_card")
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("FD53 AI Core Result", style = MaterialTheme.typography.titleSmall, color = ext.accentCyan)
                                                Text(
                                                    run.resolvedCapabilityLabel.ifBlank { run.capability.replace('_', ' ') },
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                            EndpointPill(workflow?.status?.takeIf { it.isNotBlank() } ?: "planned")
                                        }
                                        val overview = (result["summary"] ?: result["logline"] ?: result["synopsis"] ?: result["concept"])?.toString()?.trim().orEmpty()
                                        if (overview.isNotBlank()) {
                                            Text(overview, style = MaterialTheme.typography.bodySmall)
                                        }
                                        val facts = listOfNotNull(
                                            scenes.takeIf { it.isNotEmpty() }?.let { "${it.size} scenes" },
                                            jobs.takeIf { it.isNotEmpty() }?.let { "${it.size} media jobs" },
                                            steps.takeIf { it.isNotEmpty() }?.let { "$doneSteps/${it.size} workflow steps" }
                                        ).joinToString(" · ")
                                        if (facts.isNotBlank()) {
                                            Text(facts, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        OutlinedButton(
                                            onClick = onOpenAiStudio,
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                                        ) { Text("Open in AI Studio") }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Composer Bar with Voice Input + Media/Document Pickers
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AttachedFilesRow(state.attachments, onRemoveAttachment)
                GlassCard(shape = RoundedCornerShape(24.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = pickers.pickMedia, modifier = Modifier.testTag("chat_attach_media")) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Attach image or video")
                        }
                        IconButton(onClick = pickers.pickDocument, modifier = Modifier.testTag("chat_attach_doc")) {
                            Icon(Icons.Rounded.AttachFile, contentDescription = "Attach file")
                        }
                        TextField(
                            value = promptText,
                            onValueChange = { promptText = it },
                            placeholder = { Text("Message FD53 AI...", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                            maxLines = 4,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier.weight(1f).testTag("chat_prompt_input")
                        )
                        IconButton(onClick = ::launchVoiceInput, modifier = Modifier.testTag("chat_voice_input")) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Voice input", tint = ext.accentCyan)
                        }
                        FilledIconButton(
                            onClick = {
                                val text = promptText.trim()
                                if (text.isNotEmpty()) {
                                    promptText = ""
                                    onSendPrompt(text, selectedMode.lowercase())
                                }
                            },
                            enabled = promptText.isNotBlank() && !state.isLoading,
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("chat_send_button")
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, "Send to FD53 Backend", tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }
        }
    }

    // Conversations Management Sheet (Search, Pin, Rename, Archive, Delete)
    if (showConversationsSheet) {
        ModalBottomSheet(onDismissRequest = { showConversationsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Conversations", style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(
                    value = conversationSearch,
                    onValueChange = {
                        conversationSearch = it
                        onSearchConversations(it)
                    },
                    label = { Text("Search conversations") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.conversations.isEmpty()) {
                    Text(
                        "No conversations synced from FD53 Backend yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.conversations, key = { it.resolvedThreadId.ifBlank { it.id } }) { convo ->
                            val targetId = convo.resolvedThreadId.ifBlank { convo.id }
                            GlassCard(
                                onClick = {
                                    onOpenConversation(convo)
                                    showConversationsSheet = false
                                },
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (convo.isPinned) "Pinned · ${convo.title}" else convo.title,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            convo.preview.ifBlank { targetId },
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onUpdateConversation(targetId, null, !convo.isPinned, null) }) {
                                        Icon(Icons.Rounded.PushPin, "Pin chat", tint = if (convo.isPinned) ext.accentCyan else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = {
                                        renameTarget = convo
                                        renameText = convo.title
                                    }) {
                                        Icon(Icons.Rounded.Edit, "Rename chat")
                                    }
                                    IconButton(onClick = { onUpdateConversation(targetId, null, null, !convo.isArchived) }) {
                                        Icon(Icons.Rounded.Archive, "Archive chat")
                                    }
                                    IconButton(onClick = { onDeleteConversation(targetId) }) {
                                        Icon(Icons.Rounded.Delete, "Delete chat", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Conversation") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("New title") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateConversation(target.id, renameText.trim(), null, null)
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }
}
