package com.bootscreen.hidaya.feature.guide

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bootscreen.hidaya.core.designsystem.components.SUPPORTED_VOICE_LANGUAGES
import com.bootscreen.hidaya.core.designsystem.components.VoiceSearchButton
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.ArabicTypography
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.data.audio.ReciterCatalog
import com.bootscreen.hidaya.domain.HidayaAiEngine
import com.bootscreen.hidaya.domain.HidayaAiReply
import com.bootscreen.hidaya.domain.HidayaConversationContext
import com.bootscreen.hidaya.domain.HidayaGuideCategory
import com.bootscreen.hidaya.domain.HidayaResponseMode
import com.bootscreen.hidaya.feature.reciters.AudioPlayerViewModel
import java.util.UUID
import kotlinx.coroutines.launch

private data class GuideExchange(
    val id: String = UUID.randomUUID().toString(),
    val query: String,
    val reply: HidayaAiReply,
    val feedback: Int = 0, // 0 none, 1 up, -1 down
)

private const val GUIDE_PREFS = "hidaya_guide_prefs"
private const val KEY_RECENT_QUERIES = "recent_queries"
private const val KEY_VOICE_LANG_TAG = "voice_lang_tag"

/**
 * Clean Hidaya AI screen with a single bottom input bar (voice + text),
 * per-message delete, and direct actions to open Quran, open Hadith, or recite Surahs.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HidayaGuideScreen(
    onBack: () -> Unit,
    onOpenQuran: () -> Unit = {},
    onOpenQuranSurah: (surahId: Int, ayahNumber: Int?) -> Unit = { _, _ -> onOpenQuran() },
    onOpenHadithBooks: () -> Unit = {},
    onOpenHadithCollection: (collectionId: String) -> Unit = { onOpenHadithBooks() },
    onOpenHadithReader: (collectionId: String, chapterNumber: Int, hadithNumber: String?) -> Unit = { _, _, _ ->
        onOpenHadithBooks()
    },
    modifier: Modifier = Modifier,
    viewModel: HidayaGuideViewModel = hiltViewModel(),
    audioPlayerViewModel: AudioPlayerViewModel = hiltViewModel(),
) {
    val colors = IslamicThemeTokens.colors
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences(GUIDE_PREFS, Context.MODE_PRIVATE) }

    var inputText by remember { mutableStateOf("") }
    var isThinking by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    var showLangMenu by remember { mutableStateOf(false) }
    var selectedVoiceLangTag by remember {
        mutableStateOf(prefs.getString(KEY_VOICE_LANG_TAG, null)?.takeIf { it.isNotBlank() })
    }
    val activeVoiceLang = remember(selectedVoiceLangTag) {
        SUPPORTED_VOICE_LANGUAGES.firstOrNull { it.bcp47Tag == selectedVoiceLangTag }
            ?: SUPPORTED_VOICE_LANGUAGES.first()
    }
    var conversationContext by remember { mutableStateOf(HidayaConversationContext()) }
    val exchanges = remember { mutableStateListOf<GuideExchange>() }
    val recentSearches = remember {
        mutableStateListOf<String>().apply {
            val saved = prefs.getString(KEY_RECENT_QUERIES, "").orEmpty()
                .split("||")
                .filter { it.isNotBlank() }
            addAll(saved.take(6))
        }
    }

    val liveSuggestions = remember(inputText) {
        if (inputText.trim().length >= 2) {
            HidayaAiEngine.searchTopics(inputText, HidayaGuideCategory.ALL, limit = 4)
        } else {
            emptyList()
        }
    }

    fun saveRecent(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        recentSearches.removeAll { it.equals(clean, ignoreCase = true) }
        recentSearches.add(0, clean)
        while (recentSearches.size > 6) recentSearches.removeAt(recentSearches.lastIndex)
        prefs.edit().putString(KEY_RECENT_QUERIES, recentSearches.joinToString("||")).apply()
    }

    fun reciteSurah(surahId: Int) {
        scope.launch {
            val surah = viewModel.getSurahInfo(surahId)
            val defaultReciter = ReciterCatalog.ENTRIES.first().info
            if (surah != null) {
                audioPlayerViewModel.playSurahWithReciter(defaultReciter, surah)
                Toast.makeText(
                    context,
                    "Reciting Surah ${surah.nameEnglish}",
                    Toast.LENGTH_SHORT,
                ).show()
            } else {
                onOpenQuranSurah(surahId, 1)
            }
        }
    }

    fun clearAllHistory() {
        exchanges.clear()
        recentSearches.clear()
        conversationContext = HidayaConversationContext()
        prefs.edit().remove(KEY_RECENT_QUERIES).apply()
        Toast.makeText(context, "Chat history cleared", Toast.LENGTH_SHORT).show()
    }

    fun send(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || isThinking) return
        focusManager.clearFocus()
        saveRecent(trimmed)
        inputText = ""
        isThinking = true
        scope.launch {
            val reply = viewModel.ask(
                rawQuery = trimmed,
                mode = HidayaResponseMode.SIMPLE,
                context = conversationContext,
            )
            conversationContext = reply.updatedContext
            exchanges.add(GuideExchange(query = trimmed, reply = reply))
            isThinking = false
        }
    }

    LaunchedEffect(exchanges.size) {
        if (exchanges.isNotEmpty()) {
            listState.animateScrollToItem(exchanges.lastIndex)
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
        // Minimal clean header — no offline badge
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
                IconButton(
                    onClick = {
                        if (exchanges.isNotEmpty()) {
                            exchanges.clear()
                            conversationContext = HidayaConversationContext()
                        } else {
                            onBack()
                        }
                    },
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = IslamicIcons.ArrowLeft,
                        contentDescription = "Back",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Text(
                text = "Hidaya Guide",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = CircleShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
            ) {
                IconButton(
                    onClick = {
                        if (exchanges.isNotEmpty() || recentSearches.isNotEmpty()) {
                            showClearAllDialog = true
                        } else {
                            Toast.makeText(context, "Chat history is already empty", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = IslamicIcons.Trash,
                        contentDescription = "Clear all chat history",
                        tint = if (exchanges.isNotEmpty() || recentSearches.isNotEmpty()) {
                            colors.textPrimary
                        } else {
                            colors.textMuted.copy(alpha = 0.45f)
                        },
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }

        // Conversation list or quick-access welcome state
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (exchanges.isEmpty()) {
                item(key = "welcome_actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        if (recentSearches.isNotEmpty()) {
                            Text(
                                text = "Recent",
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
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                        ) {
                                            Text(
                                                text = recent,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.textPrimary,
                                            )
                                            Icon(
                                                imageVector = IslamicIcons.Close,
                                                contentDescription = "Remove $recent",
                                                tint = colors.textMuted,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        recentSearches.remove(recent)
                                                        prefs.edit()
                                                            .putString(KEY_RECENT_QUERIES, recentSearches.joinToString("||"))
                                                            .apply()
                                                    },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Try asking",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textMuted,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                "Surah Al-Fatihah",
                                "2:255",
                                "Sahih Muslim 726",
                                "How many rakahs in Fajr?",
                                "Dua for anxiety",
                                "Difference between Fard and Wajib",
                            ).forEach { starter ->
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
                items(exchanges, key = { it.id }) { exchange ->
                    val reply = exchange.reply
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // User bubble
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
                                color = colors.primaryGreen,
                            ) {
                                Text(
                                    text = exchange.query,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onHeroPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }

                        // Assistant answer card with per-item Delete + direct Quran/Hadith/Recite actions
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
                                    IconButton(
                                        onClick = {
                                            exchanges.removeAll { it.id == exchange.id }
                                            Toast.makeText(context, "Message deleted", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(
                                            imageVector = IslamicIcons.Trash,
                                            contentDescription = "Delete this message",
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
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
                                                text = "Source: ${reply.sourceNote}",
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

                                // Direct clickable links (row 1) + clean Copy & Share buttons (row 2)
                                val hasQuranLink = reply.quranSurahId != null
                                val hasHadithLink = reply.hadithCollectionId != null
                                val formattedText = buildString {
                                    append(reply.title)
                                    append("\n\n")
                                    append(reply.body)
                                    if (reply.sourceNote.isNotBlank()) {
                                        append("\n\nSource: ")
                                        append(reply.sourceNote)
                                    }
                                    append("\n\n— Hidaya")
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (hasQuranLink || hasHadithLink) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (hasQuranLink) {
                                                val surahId = reply.quranSurahId!!
                                                val surahLabel = reply.quranSurahName ?: "Surah $surahId"
                                                ActionPillButton(
                                                    icon = IslamicIcons.Quran,
                                                    label = "Open in Quran",
                                                    highlighted = true,
                                                    onClick = { onOpenQuranSurah(surahId, reply.quranAyahNumber) },
                                                )
                                                ActionPillButton(
                                                    icon = IslamicIcons.Play,
                                                    label = "Recite $surahLabel",
                                                    highlighted = false,
                                                    onClick = { reciteSurah(surahId) },
                                                )
                                            }
                                            if (hasHadithLink) {
                                                val colId = reply.hadithCollectionId!!
                                                val ch = reply.hadithChapterNumber
                                                ActionPillButton(
                                                    icon = IslamicIcons.Books,
                                                    label = if (ch != null) "Open Hadith" else "Open Books",
                                                    highlighted = true,
                                                    onClick = {
                                                        if (ch != null) {
                                                            onOpenHadithReader(colId, ch, reply.hadithNumber)
                                                        } else {
                                                            onOpenHadithCollection(colId)
                                                        }
                                                    },
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        ActionPillButton(
                                            icon = IslamicIcons.Copy,
                                            label = "Copy",
                                            highlighted = false,
                                            onClick = {
                                                clipboard.setText(AnnotatedString(formattedText))
                                                Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                            },
                                        )
                                        ActionPillButton(
                                            icon = IslamicIcons.Share,
                                            label = "Share",
                                            highlighted = false,
                                            onClick = {
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, formattedText)
                                                }
                                                context.startActivity(Intent.createChooser(shareIntent, "Share via"))
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live suggestions appear right above the single bottom input bar while typing
        AnimatedVisibility(visible = liveSuggestions.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            ) {
                Column {
                    liveSuggestions.forEachIndexed { idx, hit ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { send(hit.topic.title) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = IslamicIcons.Search,
                                contentDescription = null,
                                tint = colors.goldAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = hit.topic.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 10.dp),
                            )
                        }
                        if (idx < liveSuggestions.lastIndex) {
                            HorizontalDivider(color = colors.outline.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }

        // Single merged bottom input bar (Ask anything about Islam + follow-up + mic + send)
        Surface(
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = if (isThinking) "Searching…" else "Ask anything about Islam",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(colors.goldAccent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { send(inputText) }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (inputText.isNotEmpty()) {
                    IconButton(
                        onClick = { inputText = "" },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = IslamicIcons.Close,
                            contentDescription = "Clear text",
                            tint = colors.textMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Box {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.surfaceHigh,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { showLangMenu = true },
                    ) {
                        Text(
                            text = activeVoiceLang.shortCode,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.goldAccent,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = showLangMenu,
                        onDismissRequest = { showLangMenu = false },
                    ) {
                        SUPPORTED_VOICE_LANGUAGES.forEach { lang ->
                            val selected = lang.bcp47Tag == selectedVoiceLangTag
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = lang.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) colors.goldAccent else colors.textPrimary,
                                    )
                                },
                                onClick = {
                                    selectedVoiceLangTag = lang.bcp47Tag
                                    prefs.edit().putString(KEY_VOICE_LANG_TAG, lang.bcp47Tag.orEmpty()).apply()
                                    showLangMenu = false
                                },
                            )
                        }
                    }
                }
                VoiceSearchButton(
                    prompt = "Speak in ${activeVoiceLang.label}",
                    languageTag = selectedVoiceLangTag,
                    onResult = { spoken ->
                        inputText = spoken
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
                        .clickable(enabled = !isThinking && inputText.isNotBlank(), role = Role.Button) {
                            send(inputText)
                        },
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

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            containerColor = colors.surface,
            title = { Text("Clear all chat history?", color = colors.textPrimary) },
            text = {
                Text(
                    "You can also delete individual messages using the trash icon on each answer.",
                    color = colors.textMuted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        clearAllHistory()
                        showClearAllDialog = false
                    },
                ) {
                    Text("Clear all", color = colors.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text("Cancel", color = colors.textMuted)
                }
            },
        )
    }
}

@Composable
private fun QuickAiActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) colors.deepGreen else colors.surface,
        border = BorderStroke(
            1.dp,
            if (highlighted) colors.goldAccent.copy(alpha = 0.5f) else colors.outline,
        ),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) colors.goldAccent else colors.primaryGreen,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (highlighted) colors.onHeroPrimary else colors.textPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ActionPillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = if (highlighted) colors.primaryGreen else colors.surfaceHigh,
        border = BorderStroke(
            1.dp,
            if (highlighted) colors.primaryGreen else colors.outline,
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) colors.onHeroPrimary else colors.goldAccent,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (highlighted) colors.onHeroPrimary else colors.textPrimary,
                maxLines = 1,
            )
        }
    }
}
