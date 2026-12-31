package com.bootscreen.hidaya.feature.tools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bootscreen.hidaya.core.designsystem.components.HidayaCategoryChip
import com.bootscreen.hidaya.core.designsystem.components.HidayaDuaCard
import com.bootscreen.hidaya.core.designsystem.components.HidayaEmptyState
import com.bootscreen.hidaya.core.designsystem.components.HidayaErrorState
import com.bootscreen.hidaya.core.designsystem.components.HidayaLoadingState
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.ArabicTypography
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.data.tools.ToolsRepository
import com.bootscreen.hidaya.domain.model.SukoonDua
import com.bootscreen.hidaya.domain.model.SukoonEmotionGroup
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SukoonUiState(
    val isLoading: Boolean = true,
    val groups: List<SukoonEmotionGroup> = emptyList(),
    val selectedEmotionId: String = "anxiety",
    val errorMessage: String? = null,
) {
    val activeGroup: SukoonEmotionGroup?
        get() = groups.firstOrNull { it.emotionId == selectedEmotionId } ?: groups.firstOrNull()
}

@HiltViewModel
class SukoonViewModel @Inject constructor(
    private val toolsRepository: ToolsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SukoonUiState())
    val uiState: StateFlow<SukoonUiState> = _uiState.asStateFlow()

    init {
        loadEmotions()
    }

    fun loadEmotions() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching { toolsRepository.loadSukoonEmotions() }
                .onSuccess { loaded ->
                    _uiState.update { state ->
                        val keepSelected = loaded.any { it.emotionId == state.selectedEmotionId }
                        state.copy(
                            isLoading = false,
                            groups = loaded,
                            errorMessage = null,
                            selectedEmotionId = if (keepSelected) state.selectedEmotionId
                            else (loaded.firstOrNull()?.emotionId ?: "anxiety"),
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Unable to load duas right now.",
                        )
                    }
                }
        }
    }

    fun retry() {
        loadEmotions()
    }

    fun selectEmotion(emotionId: String) {
        _uiState.update { it.copy(selectedEmotionId = emotionId) }
    }
}

/**
 * Calm sanctuary presenting authentic Quran & Sunnah supplications organized by emotional state.
 */
@Composable
fun SukoonScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SukoonViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding(),
    ) {
        IslamicScreenHeader(
            title = "Sukoon",
            subtitle = "Duas for peace & comfort",
            navigationIcon = IslamicIcons.ArrowLeft,
            navigationContentDescription = "Navigate back",
            onNavigationClick = onBack,
        )

        when {
            uiState.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    HidayaLoadingState(message = "Loading duas…")
                }
            }
            uiState.errorMessage != null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    HidayaErrorState(
                        title = "Couldn't load duas",
                        message = uiState.errorMessage ?: "Please try again.",
                        icon = IslamicIcons.Info,
                        retryLabel = "Retry",
                        onRetry = viewModel::retry,
                    )
                }
            }
            uiState.groups.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    HidayaEmptyState(
                        icon = IslamicIcons.Moon,
                        title = "No duas available",
                        message = "There are no emotion collections loaded right now.",
                        actionLabel = "Reload",
                        onAction = viewModel::retry,
                    )
                }
            }
            else -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    uiState.groups.forEach { group ->
                        HidayaCategoryChip(
                            label = group.emotion,
                            selected = group.emotionId == uiState.activeGroup?.emotionId,
                            onClick = { viewModel.selectEmotion(group.emotionId) },
                        )
                    }
                }

                val group = uiState.activeGroup
                if (group != null) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "emotion_banner") {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = colors.deepGreen,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Feeling ${group.emotion}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.onHeroGold,
                                    )
                                    Text(
                                        text = group.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onHeroPrimary,
                                    )
                                }
                            }
                        }

                        if (group.duas.isEmpty()) {
                            item(key = "empty_group_duas") {
                                HidayaEmptyState(
                                    icon = IslamicIcons.Moon,
                                    title = "No duas in this category",
                                    message = "Try selecting another emotion category above.",
                                )
                            }
                        } else {
                            items(group.duas, key = { it.id }) { dua ->
                                HidayaDuaCard(
                                    title = dua.title,
                                    arabic = dua.arabic,
                                    transliteration = dua.transliteration,
                                    translation = dua.translation,
                                    note = dua.reflection,
                                    source = dua.source,
                                    onCopy = { copySukoonDua(context, dua) },
                                    onShare = { shareSukoonDua(context, dua) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SukoonDuaCard(
    dua: SukoonDua,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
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
                    text = dua.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.goldAccent,
                    modifier = Modifier.weight(1f),
                )
                Row {
                    IconButton(onClick = onCopy, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = IslamicIcons.Copy,
                            contentDescription = "Copy dua",
                            tint = colors.textMuted,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = IslamicIcons.Share,
                            contentDescription = "Share dua",
                            tint = colors.textMuted,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = dua.arabic,
                    style = ArabicTypography.display,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (dua.transliteration.isNotBlank()) {
                Text(
                    text = dua.transliteration,
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = colors.textMuted,
                )
            }

            Text(
                text = dua.translation,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary,
            )

            if (dua.reflection.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = dua.reflection,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }

            HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
            Text(
                text = dua.source,
                style = MaterialTheme.typography.labelMedium,
                color = colors.primaryGreen,
            )
        }
    }
}

private fun copySukoonDua(context: Context, dua: SukoonDua) {
    val text = "${dua.title}\n${dua.arabic}\n\n${dua.translation}\nSource: ${dua.source}"
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(dua.title, text))
    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
}

private fun shareSukoonDua(context: Context, dua: SukoonDua) {
    val text = "${dua.title}\n${dua.arabic}\n\n${dua.translation}\nSource: ${dua.source}"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, dua.title))
}
