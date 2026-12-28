package com.bootscreen.hidaya.feature.guide

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bootscreen.hidaya.core.designsystem.components.VoiceSearchButton
import kotlinx.coroutines.launch
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.ArabicTypography
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.domain.HidayaAiEngine
import com.bootscreen.hidaya.domain.HidayaAiReply
import com.bootscreen.hidaya.domain.HidayaConversationContext
import com.bootscreen.hidaya.domain.HidayaGuideCategory
import com.bootscreen.hidaya.domain.HidayaResponseMode
import java.util.UUID

private data class GuideMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val query: String = "",
    val reply: HidayaAiReply? = null,
    val feedback: Int = 0, // 0 none, 1 up, -1 down
)

private const val GUIDE_PREFS = "hidaya_guide_prefs"
private const val KEY_RECENT_QUERIES = "recent_queries"

/**
 * Offline-first, zero-API-key Intelligent Search & Islamic Tutor screen for Hidaya.
 * Honestly labeled `OFFLINE VERIFIED NOTES` with no fake online LLM calls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HidayaGuideScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HidayaGuideViewModel = hiltViewModel(),
) {
    val colors = IslamicThemeTokens.colors
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences(GUIDE_PREFS, Context.MODE_PRIVATE) }

    var searchQuery by remember { mutableStateOf("") }
    var chatInput by remember { mutableStateOf("") }
    var isThinking by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var selectedMode by remember { mutableStateOf(HidayaResponseMode.SIMPLE) }
    var beginnerMode by remember { mutableStateOf(false) }
    var conversationContext by remember { mutableStateOf(HidayaConversationContext()) }
    val messages = remember { mutableStateListOf<GuideMessage>() }
    val recentSearches = remember {
        mutableStateListOf<String>().apply {
            val saved = prefs.getString(KEY_RECENT_QUERIES, "").orEmpty()
                .split("||")
                .filter { it.isNotBlank() }
            addAll(saved.take(6))
        }
    }

    val liveSuggestions = remember(searchQuery) {
        HidayaAiEngine.searchTopics(searchQuery, HidayaGuideCategory.ALL, limit = 5)
    }

    fun saveRecent(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        recentSearches.removeAll { it.equals(clean, ignoreCase = true) }
        recentSearches.add(0, clean)
        while (recentSearches.size > 6) recentSearches.removeAt(recentSearches.lastIndex)
        prefs.edit().putString(KEY_RECENT_QUERIES, recentSearches.joinToString("||")).apply()
    }

    fun clearHistory() {
        messages.clear()
        recentSearches.clear()
        conversationContext = HidayaConversationContext()
        prefs.edit().remove(KEY_RECENT_QUERIES).apply()
        Toast.makeText(context, "Chat history cleared", Toast.LENGTH_SHORT).show()
    }

    fun send(raw: String) {
        val trimmed = raw.trim()
        val effectiveMode = if (beginnerMode) HidayaResponseMode.BEGINNER else selectedMode
        focusManager.clearFocus()
        if (trimmed.isNotEmpty()) {
            messages.add(GuideMessage(isUser = true, query = trimmed))
            saveRecent(trimmed)
        }
        searchQuery = ""
        chatInput = ""
        isThinking = true
        scope.launch {
            val reply = viewModel.ask(
                rawQuery = trimmed,
                mode = effectiveMode,
                context = conversationContext,
            )
            conversationContext = reply.updatedContext
            messages.add(GuideMessage(isUser = false, query = trimmed, reply = reply))
            isThinking = false
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        // Header with honest OFFLINE VERIFIED NOTES badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = IslamicIcons.ArrowLeft,
                        contentDescription = "Back",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Hidaya AI",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.primaryGreen.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, colors.primaryGreen.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = "OFFLINE QURAN, HADITH & NOTES",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.selectedAccentText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        maxLines = 1,
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
            ) {
                IconButton(
                    onClick = {
                        if (messages.isNotEmpty() || recentSearches.isNotEmpty()) {
                            showClearDialog = true
                        } else {
                            Toast.makeText(context, "Chat history is already empty", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = IslamicIcons.Trash,
                        contentDescription = "Delete chat history",
                        tint = if (messages.isNotEmpty() || recentSearches.isNotEmpty()) colors.textPrimary else colors.textMuted.copy(alpha = 0.45f),
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }

        // Prominent top full-pill search bar (46.dp)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 14.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = IslamicIcons.Search,
                        contentDescription = null,
                        tint = colors.goldAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Ask anything about Islam",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted,
                                maxLines = 1,
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.goldAccent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { send(searchQuery) }),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = IslamicIcons.Close,
                                contentDescription = "Clear search",
                                tint = colors.textMuted,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = colors.primaryGreen,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { send(searchQuery) },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = IslamicIcons.Send,
                                    contentDescription = "Search",
                                    tint = colors.onHeroPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    } else {
                        VoiceSearchButton(
                            prompt = "Speak your Islamic question or topic",
                            onResult = { spoken ->
                                searchQuery = spoken
                                send(spoken)
                            },
                            buttonSize = 34.dp,
                        )
                    }
                }
            }

            // Live instant suggestions dropdown
            AnimatedVisibility(visible = liveSuggestions.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                ) {
                    Column {
                        liveSuggestions.forEachIndexed { idx, hit ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { send(hit.topic.title) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = hit.topic.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = colors.surfaceHigh,
                                ) {
                                    Text(
                                        text = hit.topic.category.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.goldAccent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            if (idx < liveSuggestions.lastIndex) {
                                HorizontalDivider(color = colors.outline.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }

        // Response mode chips + Beginner toggle (category filter removed so AI searches everything)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HidayaResponseMode.entries.forEach { mode ->
                val selected = !beginnerMode && selectedMode == mode
                FilterChip(
                    selected = selected,
                    onClick = {
                        beginnerMode = false
                        selectedMode = mode
                    },
                    label = { Text(mode.label, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.selectedTint,
                        selectedLabelColor = colors.selectedAccentText,
                        containerColor = colors.surface,
                        labelColor = colors.textMuted,
                    ),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(start = 6.dp),
            ) {
                Text("Plain mode", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                Switch(
                    checked = beginnerMode,
                    onCheckedChange = { beginnerMode = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onHeroPrimary,
                        checkedTrackColor = colors.primaryGreen,
                    ),
                )
            }
        }

        // Conversation list or empty starter state
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (messages.isEmpty()) {
                item(key = "empty_starters") {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (recentSearches.isNotEmpty()) {
                            Text(
                                text = "Recent Searches",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textMuted,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                recentSearches.forEach { recent ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = colors.surface,
                                        border = BorderStroke(1.dp, colors.outline),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable { send(recent) },
                                    ) {
                                        Text(
                                            text = recent,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textPrimary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Try Asking",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.goldAccent,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HidayaAiEngine.STARTER_PROMPTS.forEach { starter ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = colors.surfaceHigh,
                                    border = BorderStroke(1.dp, colors.outline),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { send(starter) },
                                ) {
                                    Text(
                                        text = starter,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    if (msg.isUser) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 6.dp),
                                color = colors.deepGreen,
                                modifier = Modifier.padding(start = 48.dp),
                            ) {
                                Text(
                                    text = msg.query,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onHeroPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }
                    } else if (msg.reply != null) {
                        val reply = msg.reply
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = reply.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "${reply.category?.label ?: "Guide"} · ${reply.mode.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.goldAccent,
                                    )
                                }

                                if (reply.arabic.isNotBlank()) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = reply.arabic,
                                            style = ArabicTypography.title,
                                            color = colors.goldAccent,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }

                                Text(
                                    text = reply.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                )

                                if (reply.sourceNote.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.surfaceHigh.copy(alpha = 0.7f),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = "Verified source: ${reply.sourceNote}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.selectedAccentText,
                                            )
                                            if (reply.exampleNote.isNotBlank()) {
                                                Text(
                                                    text = "Tip: ${reply.exampleNote}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.textMuted,
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = colors.surfaceHigh,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                clipboard.setText(
                                                    AnnotatedString("${reply.title}\n\n${reply.body}\n\nSource: ${reply.sourceNote}"),
                                                )
                                                Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                            },
                                    ) {
                                        Text(
                                            text = "Copy",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = colors.surfaceHigh,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                scope.launch {
                                                    val regen = viewModel.ask(
                                                        rawQuery = msg.query,
                                                        mode = if (beginnerMode) HidayaResponseMode.BEGINNER else selectedMode,
                                                        context = conversationContext,
                                                    )
                                                    val idx = messages.indexOfFirst { it.id == msg.id }
                                                    if (idx >= 0) {
                                                        messages[idx] = msg.copy(reply = regen)
                                                    }
                                                }
                                            },
                                    ) {
                                        Text(
                                            text = "Regenerate",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                    Text(
                                        text = "👍",
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                val idx = messages.indexOfFirst { it.id == msg.id }
                                                if (idx >= 0) messages[idx] = msg.copy(feedback = 1)
                                            }
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                    )
                                    Text(
                                        text = "👎",
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                val idx = messages.indexOfFirst { it.id == msg.id }
                                                if (idx >= 0) messages[idx] = msg.copy(feedback = -1)
                                            }
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom chat input bar (shares send())
        Surface(
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (chatInput.isEmpty()) {
                        Text(
                            text = if (isThinking) "Searching offline sources…" else "Ask a follow-up",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = chatInput,
                        onValueChange = { chatInput = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(colors.goldAccent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { send(chatInput) }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                VoiceSearchButton(
                    prompt = "Speak your question",
                    onResult = { spoken ->
                        chatInput = spoken
                        send(spoken)
                    },
                    buttonSize = 36.dp,
                )
                Surface(
                    shape = CircleShape,
                    color = colors.primaryGreen,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !isThinking, role = Role.Button) { send(chatInput) },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isThinking) {
                            CircularProgressIndicator(
                                color = colors.onHeroPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                imageVector = IslamicIcons.Send,
                                contentDescription = "Send",
                                tint = colors.onHeroPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = colors.surface,
            title = {
                Text(
                    text = "Clear chat history?",
                    color = colors.textPrimary,
                )
            },
            text = {
                Text(
                    text = "This will delete all messages and recent searches in Hidaya AI.",
                    color = colors.textMuted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        clearHistory()
                        showClearDialog = false
                    },
                ) {
                    Text("Delete", color = colors.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = colors.textMuted)
                }
            },
        )
    }
}
