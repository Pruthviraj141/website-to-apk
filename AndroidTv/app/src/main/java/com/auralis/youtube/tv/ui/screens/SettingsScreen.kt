package com.auralis.youtube.tv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.FilterChip
import androidx.tv.material3.Switch
import androidx.tv.material3.Text
import com.auralis.youtube.tv.data.AppSettings
import com.auralis.youtube.tv.data.CodecPref
import com.auralis.youtube.tv.data.VideoQualityPref
import com.auralis.youtube.tv.ui.theme.TvColors

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onClearHistory: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 32.dp, vertical = 26.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text(
                text = "TV Settings",
                color = TvColors.TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Optimized for Thomson Android TV / Google TV • Ad-Free Engine + SponsorBlock",
                color = TvColors.AccentGreen,
                fontSize = 13.sp
            )
        }

        item {
            SettingsCard(title = "Default Video Quality") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(VideoQualityPref.entries) { pref ->
                        FilterChip(
                            selected = settings.qualityPref == pref,
                            onClick = { onUpdateSettings { it.copy(qualityPref = pref) } }
                        ) {
                            Text(pref.label)
                        }
                    }
                }
            }
        }

        item {
            SettingsCard(title = "Hardware Codec Preference") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(CodecPref.entries) { codec ->
                        FilterChip(
                            selected = settings.codecPref == codec,
                            onClick = { onUpdateSettings { it.copy(codecPref = codec) } }
                        ) {
                            Text(codec.label)
                        }
                    }
                }
            }
        }

        item {
            SettingsCard(title = "SponsorBlock Auto-Skip") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ToggleRow(
                        label = "Enable SponsorBlock (Auto-skip in-video segments)",
                        checked = settings.sponsorBlockEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(sponsorBlockEnabled = v) } }
                    )
                    if (settings.sponsorBlockEnabled) {
                        ToggleRow(
                            label = "Skip Paid Sponsors",
                            checked = settings.skipSponsor,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(skipSponsor = v) } }
                        )
                        ToggleRow(
                            label = "Skip Unpaid Self-Promotion",
                            checked = settings.skipSelfPromo,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(skipSelfPromo = v) } }
                        )
                        ToggleRow(
                            label = "Skip Intros & Outros",
                            checked = settings.skipIntroOutro,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(skipIntroOutro = v) } }
                        )
                        ToggleRow(
                            label = "Skip Subscribe / Interaction Reminders",
                            checked = settings.skipInteraction,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(skipInteraction = v) } }
                        )
                    }
                }
            }
        }

        item {
            SettingsCard(title = "Data & Privacy") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Clear local watch history and resume positions",
                        color = TvColors.TextSecondary,
                        fontSize = 14.sp
                    )
                    Button(
                        onClick = onClearHistory,
                        colors = ButtonDefaults.colors(
                            containerColor = TvColors.PrimaryRed,
                            focusedContainerColor = TvColors.FocusBorder,
                            contentColor = Color.White,
                            focusedContentColor = TvColors.Background
                        ),
                        border = ButtonDefaults.border(
                            focusedBorder = Border(BorderStroke(2.dp, TvColors.AccentAmber))
                        )
                    ) {
                        Text("Clear History", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(TvColors.Surface)
            .padding(20.dp)
    ) {
        Text(
            text = title,
            color = TvColors.TextPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = TvColors.TextSecondary,
            fontSize = 14.sp
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

