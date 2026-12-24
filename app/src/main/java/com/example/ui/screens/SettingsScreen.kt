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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.TimerPreferences
import com.example.ui.components.GlassCard
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalStrings
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    prefs: TimerPreferences,
    onSavePreferences: (TimerPreferences) -> Unit
) {
    val strings = LocalStrings.current
    val currentLanguage = AppLanguage.fromCode(prefs.language)

    var prep by remember(prefs.prepMinutes) { mutableFloatStateOf(prefs.prepMinutes.toFloat()) }
    var study by remember(prefs.studyMinutes) { mutableFloatStateOf(prefs.studyMinutes.toFloat()) }
    var shortBreak by remember(prefs.shortBreakMinutes) { mutableFloatStateOf(prefs.shortBreakMinutes.toFloat()) }
    var longBreak by remember(prefs.longBreakMinutes) { mutableFloatStateOf(prefs.longBreakMinutes.toFloat()) }
    var review by remember(prefs.reviewMinutes) { mutableFloatStateOf(prefs.reviewMinutes.toFloat()) }
    var dailyGoal by remember(prefs.dailyGoalMinutes) { mutableFloatStateOf(prefs.dailyGoalMinutes.toFloat()) }
    var autoAdvance by remember(prefs.autoAdvance) { mutableStateOf(prefs.autoAdvance) }
    var soundEnabled by remember(prefs.soundEnabled) { mutableStateOf(prefs.soundEnabled) }
    var darkMode by remember(prefs.darkMode) { mutableStateOf(prefs.darkMode) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.settingsSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Language Switcher Card
            item {
                GlassCard(accentBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(
                                text = strings.languageSectionTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.languageSectionSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppLanguage.entries.forEach { option ->
                            FilterChip(
                                selected = currentLanguage == option,
                                onClick = {
                                    onSavePreferences(prefs.copy(language = option.code))
                                },
                                label = {
                                    Text(
                                        text = option.nativeLabel,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("language_chip_${option.code}")
                            )
                        }
                    }
                }
            }

            // Local storage info card
            item {
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.PhoneAndroid,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.savedOnDeviceTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.savedOnDeviceSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Timer Durations
            item {
                GlassCard {
                    Text(
                        text = strings.pomodoroDurationsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(14.dp))
                    DurationSliderRow(strings.preparationLabel, prep.roundToInt(), 1f..10f, strings.minShort) { prep = it }
                    DurationSliderRow(strings.studySessionLabel, study.roundToInt(), 10f..60f, strings.minShort) { study = it }
                    DurationSliderRow(strings.shortBreakLabel, shortBreak.roundToInt(), 2f..15f, strings.minShort) { shortBreak = it }
                    DurationSliderRow(strings.longBreakLabel, longBreak.roundToInt(), 10f..45f, strings.minShort) { longBreak = it }
                    DurationSliderRow(strings.finalReviewLabel, review.roundToInt(), 5f..30f, strings.minShort) { review = it }
                    DurationSliderRow(strings.dailyStudyGoalLabel, dailyGoal.roundToInt(), 30f..360f, strings.minShort) { dailyGoal = it }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onSavePreferences(
                                prefs.copy(
                                    prepMinutes = prep.roundToInt(),
                                    studyMinutes = study.roundToInt(),
                                    shortBreakMinutes = shortBreak.roundToInt(),
                                    longBreakMinutes = longBreak.roundToInt(),
                                    reviewMinutes = review.roundToInt(),
                                    dailyGoalMinutes = dailyGoal.roundToInt(),
                                    autoAdvance = autoAdvance,
                                    soundEnabled = soundEnabled,
                                    darkMode = darkMode
                                )
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_preferences_button")
                    ) {
                        Text(strings.saveDurationsAndGoals)
                    }
                }
            }

            // Behavior & Appearance
            item {
                GlassCard {
                    Text(
                        text = strings.preferencesTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(12.dp))
                    ToggleSettingRow(
                        icon = Icons.Rounded.PlayCircle,
                        title = strings.autoAdvanceTitle,
                        subtitle = strings.autoAdvanceSubtitle,
                        checked = autoAdvance,
                        testTag = "settings_auto_advance_switch",
                        onCheckedChange = {
                            autoAdvance = it
                            onSavePreferences(prefs.copy(autoAdvance = it))
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    ToggleSettingRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = strings.soundAlertsTitle,
                        subtitle = strings.soundAlertsSubtitle,
                        checked = soundEnabled,
                        testTag = "settings_sound_switch",
                        onCheckedChange = {
                            soundEnabled = it
                            onSavePreferences(prefs.copy(soundEnabled = it))
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    ToggleSettingRow(
                        icon = Icons.Rounded.DarkMode,
                        title = strings.darkModeTitle,
                        subtitle = strings.darkModeSubtitle,
                        checked = darkMode,
                        testTag = "settings_dark_mode_switch",
                        onCheckedChange = {
                            darkMode = it
                            onSavePreferences(prefs.copy(darkMode = it))
                        }
                    )
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun DurationSliderRow(
    label: String,
    value: Int,
    range: ClosedFloatingPointRange<Float>,
    minUnit: String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = "$value $minUnit",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}

@Composable
private fun ToggleSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
