package com.bootscreen.hidaya.feature.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bootscreen.hidaya.BuildConfig
import com.bootscreen.hidaya.R
import com.bootscreen.hidaya.core.designsystem.components.IslamicGeometricMotif
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens

/**
 * Dedicated full-screen Privacy Policy page detailing Hidaya's offline-first,
 * zero-tracking architecture, permission usage, data deletion, and support email.
 */
@Composable
fun PrivacyPolicyScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        IslamicScreenHeader(
            title = stringResource(R.string.settings_privacy_policy),
            subtitle = "On-device worship • Transparent AdMob & Play Billing",
            navigationIcon = IslamicIcons.ArrowLeft,
            navigationContentDescription = "Navigate back",
            onNavigationClick = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.deepGreen.copy(alpha = if (colors.isDark) 0.55f else 0.12f),
                border = BorderStroke(1.dp, colors.primaryGreen.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    IslamicGeometricMotif(
                        modifier = Modifier.matchParentSize(),
                        accentColor = colors.goldAccent,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(colors.goldAccent.copy(alpha = 0.16f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = IslamicIcons.ShieldCheck,
                                contentDescription = null,
                                tint = colors.goldAccent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Private & Respectful by Design",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Hidaya requires no account or login. Worship tools stay offline-first and ad-free, while optional downloads use Google Play Billing or opt-in AdMob rewarded videos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                            )
                        }
                    }
                }
            }

            PolicySectionCard(
                icon = IslamicIcons.Info,
                title = "1. Account-Free & Minimal Data",
                bullets = listOf(
                    "No user registration, phone number, email sign-in, or personal Hidaya user profiles.",
                    "If you opt to watch rewarded video ads or remain on the free tier, Google AdMob and Google UMP Consent SDK process the Advertising ID (AD_ID), IP-derived coarse region, and ad interaction metrics under your consent preferences.",
                    "If you purchase Hidaya Pro (Monthly, Yearly, or Lifetime), payments and subscription verification are handled solely by Google Play Billing.",
                    "Effective date: December 2026 • Package ID: ${BuildConfig.APPLICATION_ID}.",
                ),
            )

            PolicySectionCard(
                icon = IslamicIcons.MapPin,
                title = "2. Location & Sensors (On-Device Only)",
                bullets = listOf(
                    "Optional GPS access (ACCESS_COARSE_LOCATION / ACCESS_FINE_LOCATION) stays strictly on your device to compute daily prayer times, Ramadan timetables, Qibla bearing, Kaaba distance, and magnetic declination.",
                    "Coordinates are never sent to Hidaya servers. You can switch to any manual city offline at any time.",
                    "Tapping Nearby Mosques opens your chosen maps or browser app with your selected coordinates.",
                ),
            )

            PolicySectionCard(
                icon = IslamicIcons.Download,
                title = "3. Offline Storage & Optional Downloads",
                bullets = listOf(
                    "Quran Uthmani text, Adhkar, 99 Names, bookmarks, Khatam progress, and settings are stored locally via on-device storage.",
                    "Network requests happen only when you stream audio recitations or optionally download translations, Tajweed script, Mushaf layout, or Hadith books.",
                ),
            )

            PolicySectionCard(
                icon = IslamicIcons.Bell,
                title = "4. Notifications & Media Playback",
                bullets = listOf(
                    "Notification permission (POST_NOTIFICATIONS) and optional exact alarms (SCHEDULE_EXACT_ALARM) run only when you enable Prayer or Friday Surah Al-Kahf reminders.",
                    "Background audio playback runs under foreground media service controls only while playing Surah recitations.",
                ),
            )

            PolicySectionCard(
                icon = IslamicIcons.RotateCcw,
                title = "5. Control & Deletion",
                bullets = listOf(
                    "Delete downloaded packs anytime inside Downloads or individual Reciter screens.",
                    "Reset all preferences in Settings, or clear all app data via Android system Settings -> Storage -> Clear storage.",
                ),
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(role = Role.Button) {
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:bootsreencircle@gmail.com")
                            putExtra(Intent.EXTRA_SUBJECT, "[Hidaya Privacy Inquiry]")
                        }
                        if (intent.resolveActivity(context.packageManager) != null) {
                            context.startActivity(intent)
                        } else {
                            Toast.makeText(
                                context,
                                "Contact: bootsreencircle@gmail.com",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(colors.surfaceHigh, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = IslamicIcons.Mail,
                            contentDescription = null,
                            tint = colors.goldAccent,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Questions or Privacy Support",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "bootsreencircle@gmail.com",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.goldAccent,
                        )
                    }
                    Icon(
                        imageVector = IslamicIcons.ChevronRight,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PolicySectionCard(
    icon: ImageVector,
    title: String,
    bullets: List<String>,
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(colors.surfaceHigh, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.primaryGreen,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                bullets.forEach { bullet ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(5.dp)
                                .background(colors.goldAccent.copy(alpha = 0.75f), CircleShape),
                        )
                        Text(
                            text = bullet,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                        )
                    }
                }
            }
        }
    }
}
