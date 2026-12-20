package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.ControlMode
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.data.PerformanceMode
import com.example.data.PersianFormat
import com.example.ui.components.GlassCard
import com.example.ui.components.MarstanTopBar
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaDeep
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceHigh
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onClearRecords: () -> Unit,
    onOpenAbout: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var showConfirmReset by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0E1733), ArenaDeep)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        MarstanTopBar(title = stringResource(R.string.settings_title), onBack = onBack)

        Row(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Column 1: Audio, Music, Vibration, Language
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SettingsSwitchRow(
                            icon = if (settings.masterMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            tint = if (settings.masterMuted) DangerCrimson else NeonCyan,
                            title = stringResource(R.string.settings_master_mute),
                            checked = settings.masterMuted,
                            tag = "setting_master_mute_switch"
                        ) { muted ->
                            onUpdateSettings { s -> s.copy(masterMuted = muted) }
                        }

                        SettingsSwitchRow(
                            icon = Icons.Rounded.VolumeUp,
                            tint = NeonEmerald,
                            title = stringResource(R.string.settings_sfx_toggle),
                            checked = settings.soundEnabled,
                            tag = "setting_sfx_switch"
                        ) { enabled ->
                            onUpdateSettings { s -> s.copy(soundEnabled = enabled) }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.settings_sound_volume), style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            Text(PersianFormat.percent(settings.soundVolume), style = MaterialTheme.typography.labelLarge, color = NeonEmerald)
                        }
                        Slider(
                            value = settings.soundVolume,
                            enabled = !settings.masterMuted && settings.soundEnabled,
                            onValueChange = { v -> onUpdateSettings { it.copy(soundVolume = v, soundEnabled = v > 0.01f) } },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(thumbColor = NeonEmerald, activeTrackColor = NeonEmerald, inactiveTrackColor = ArenaSurfaceHigh),
                            modifier = Modifier.testTag("setting_volume_slider")
                        )

                        SettingsSwitchRow(
                            icon = Icons.Rounded.MusicNote,
                            tint = PlasmaViolet,
                            title = stringResource(R.string.settings_music),
                            checked = settings.musicEnabled,
                            tag = "setting_music_switch"
                        ) { enabled ->
                            onUpdateSettings { s -> s.copy(musicEnabled = enabled) }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.settings_music_volume), style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            Text(PersianFormat.percent(settings.musicVolume), style = MaterialTheme.typography.labelLarge, color = PlasmaViolet)
                        }
                        Slider(
                            value = settings.musicVolume,
                            enabled = !settings.masterMuted && settings.musicEnabled,
                            onValueChange = { v -> onUpdateSettings { it.copy(musicVolume = v, musicEnabled = v > 0.01f) } },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(thumbColor = PlasmaViolet, activeTrackColor = PlasmaViolet, inactiveTrackColor = ArenaSurfaceHigh),
                            modifier = Modifier.testTag("setting_music_volume_slider")
                        )

                        SettingsSwitchRow(Icons.Rounded.Vibration, RoyalGold, stringResource(R.string.settings_vibration), settings.vibrationEnabled, "setting_vibration_switch") {
                            onUpdateSettings { s -> s.copy(vibrationEnabled = it) }
                        }
                    }
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(Icons.Rounded.Language, NeonCyan, stringResource(R.string.settings_language))
                        SegmentedSelector(
                            items = AppLanguage.entries,
                            selected = settings.language,
                            label = { stringResource(it.labelRes) },
                            onSelect = { lang -> if (lang == AppLanguage.FA) onUpdateSettings { it.copy(language = lang) } }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(DangerCrimson.copy(alpha = 0.14f))
                        .border(1.dp, DangerCrimson.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .clickable { showConfirmReset = true }
                        .padding(vertical = 12.dp)
                        .testTag("settings_reset_records_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.DeleteOutline, null, tint = DangerCrimson, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_reset_records), style = MaterialTheme.typography.labelLarge, color = DangerCrimson)
                }
            }

            // Column 2: Graphics, FPS, Sensitivity, Control Mode
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(Icons.Rounded.Tune, NeonCyan, stringResource(R.string.settings_graphics))
                        SegmentedSelector(GraphicsQuality.entries, settings.graphicsQuality, { stringResource(it.labelRes) }) { q ->
                            onUpdateSettings { it.copy(graphicsQuality = q) }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        SectionHeader(Icons.Rounded.Speed, NeonEmerald, stringResource(R.string.settings_performance))
                        SegmentedSelector(PerformanceMode.entries, settings.performanceMode, { stringResource(it.labelRes) }) { p ->
                            onUpdateSettings { it.copy(performanceMode = p) }
                        }
                    }
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            SectionHeader(Icons.Rounded.TouchApp, RoyalGold, stringResource(R.string.settings_sensitivity))
                            Text(PersianFormat.percent(settings.controlSensitivity), style = MaterialTheme.typography.labelLarge, color = RoyalGold)
                        }
                        Slider(
                            value = settings.controlSensitivity,
                            onValueChange = { v -> onUpdateSettings { it.copy(controlSensitivity = v) } },
                            valueRange = 0.3f..1.0f,
                            colors = SliderDefaults.colors(thumbColor = RoyalGold, activeTrackColor = RoyalGold, inactiveTrackColor = ArenaSurfaceHigh),
                            modifier = Modifier.testTag("setting_sensitivity_slider")
                        )
                        SectionHeader(Icons.Rounded.TouchApp, NeonCyan, stringResource(R.string.settings_control_mode))
                        SegmentedSelector(ControlMode.entries, settings.controlMode, { stringResource(it.labelRes) }) { m ->
                            onUpdateSettings { it.copy(controlMode = m) }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(NeonCyan.copy(alpha = 0.14f))
                        .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenAbout)
                        .testTag("settings_about_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Info, null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.menu_about), style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                }
            }
        }
    }

    if (showConfirmReset) {
        AlertDialog(
            onDismissRequest = { showConfirmReset = false },
            containerColor = ArenaSurface,
            title = { Text(stringResource(R.string.settings_reset_confirm_title), color = TextPrimary) },
            text = { Text(stringResource(R.string.settings_reset_confirm_msg), color = TextSecondary) },
            confirmButton = { TextButton(onClick = { showConfirmReset = false; onClearRecords() }) { Text(stringResource(R.string.action_confirm), color = DangerCrimson) } },
            dismissButton = { TextButton(onClick = { showConfirmReset = false }) { Text(stringResource(R.string.action_cancel), color = TextPrimary) } }
        )
    }
}

@Composable
private fun SettingsSwitchRow(icon: ImageVector, tint: Color, title: String, checked: Boolean, tag: String, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
            colors = SwitchDefaults.colors(checkedThumbColor = ArenaDeep, checkedTrackColor = NeonEmerald, uncheckedThumbColor = TextSecondary, uncheckedTrackColor = ArenaSurfaceHigh)
        )
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, tint: Color, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
    }
}

@Composable
private fun <T> SegmentedSelector(items: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { item ->
            val isSelected = item == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) NeonEmerald else ArenaDeep.copy(alpha = 0.65f))
                    .border(1.dp, if (isSelected) NeonEmerald else ArenaBorder, RoundedCornerShape(12.dp))
                    .clickable { onSelect(item) }
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label(item),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium),
                    color = if (isSelected) ArenaDeep else TextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}
