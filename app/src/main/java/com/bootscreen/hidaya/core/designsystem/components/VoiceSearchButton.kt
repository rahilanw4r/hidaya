package com.bootscreen.hidaya.core.designsystem.components

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import java.util.Locale

/** Supported speech recognition & offline assistant languages. */
data class VoiceLanguage(
    val shortCode: String,
    val label: String,
    val bcp47Tag: String?,
)

val SUPPORTED_VOICE_LANGUAGES: List<VoiceLanguage> = listOf(
    VoiceLanguage(shortCode = "AUTO", label = "Auto (System)", bcp47Tag = null),
    VoiceLanguage(shortCode = "EN", label = "English", bcp47Tag = "en-US"),
    VoiceLanguage(shortCode = "AR", label = "العربية (Arabic)", bcp47Tag = "ar-SA"),
    VoiceLanguage(shortCode = "UR", label = "اردو (Urdu)", bcp47Tag = "ur-PK"),
    VoiceLanguage(shortCode = "HI", label = "हिन्दी (Hindi)", bcp47Tag = "hi-IN"),
    VoiceLanguage(shortCode = "FA", label = "فارسی (Persian)", bcp47Tag = "fa-IR"),
    VoiceLanguage(shortCode = "TR", label = "Türkçe (Turkish)", bcp47Tag = "tr-TR"),
    VoiceLanguage(shortCode = "BN", label = "বাংলা (Bengali)", bcp47Tag = "bn-BD"),
    VoiceLanguage(shortCode = "ID", label = "Bahasa Indonesia", bcp47Tag = "id-ID"),
)

/**
 * Compact microphone button that launches Android's speech recognizer with
 * explicit multilingual BCP-47 language support and offline-pack preference
 * without requiring the RECORD_AUDIO runtime permission.
 */
@Composable
fun VoiceSearchButton(
    prompt: String,
    onResult: (String) -> Unit,
    modifier: Modifier = Modifier,
    languageTag: String? = null,
    buttonSize: Dp = 36.dp,
    iconSize: Dp = 18.dp,
    tint: Color? = null,
) {
    val context = LocalContext.current
    val colors = IslamicThemeTokens.colors
    val resolvedTint = tint ?: colors.goldAccent

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { activityResult ->
        if (activityResult.resultCode == Activity.RESULT_OK) {
            val spoken = activityResult.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                onResult(spoken)
            }
        }
    }

    IconButton(
        onClick = {
            val targetTag = languageTag?.takeIf { it.isNotBlank() } ?: Locale.getDefault().toLanguageTag()
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, targetTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, targetTag)
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
            }
            try {
                launcher.launch(intent)
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(
                    context,
                    "Voice search is not available on this device.",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        },
        modifier = modifier.size(buttonSize),
    ) {
        Icon(
            imageVector = IslamicIcons.Mic,
            contentDescription = prompt,
            tint = resolvedTint,
            modifier = Modifier.size(iconSize),
        )
    }
}
