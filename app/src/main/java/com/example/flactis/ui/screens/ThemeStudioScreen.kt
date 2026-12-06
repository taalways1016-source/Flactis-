package com.example.flactis.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.flactis.themes.AnimationLevel
import com.example.flactis.themes.BackgroundStyle
import com.example.flactis.themes.ButtonStyle
import com.example.flactis.themes.CardStyle
import com.example.flactis.themes.FontChoice
import com.example.flactis.themes.OrbAppearance
import com.example.flactis.themes.ThemeAppearanceMode
import com.example.flactis.themes.WaveformStyle
import com.example.flactis.ui.FlactisViewModel
import com.example.flactis.ui.OrbVisualState
import com.example.flactis.ui.components.FlactisActionButton
import com.example.flactis.ui.components.FlactisActivationBar
import com.example.flactis.ui.components.GlassCard
import com.example.flactis.ui.components.HolographicOrb
import com.example.flactis.ui.components.SectionHeader
import com.example.ui.theme.LocalFlactisTokens

@Composable
fun ThemeStudioScreen(viewModel: FlactisViewModel) {
    val tokens = LocalFlactisTokens.current
    val spec = tokens.themeSpec
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val allThemes by viewModel.allThemes.collectAsStateWithLifecycle()
    val customThemes by viewModel.customThemeRecords.collectAsStateWithLifecycle()

    var customPrimaryInput by remember(settings.customPrimaryHex) { mutableStateOf(settings.customPrimaryHex) }
    var customSecondaryInput by remember(settings.customSecondaryHex) { mutableStateOf(settings.customSecondaryHex) }
    var newThemeName by remember { mutableStateOf("") }
    var renameTargetId by remember { mutableStateOf<String?>(null) }
    var renameText by remember { mutableStateOf("") }

    val quickSwatches = listOf("#00E5FF", "#147DFF", "#9D6BFF", "#00FFA3", "#FFD166", "#FF6BAE")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live Theme Studio Preview
        item {
            GlassCard {
                SectionHeader(
                    title = "Live Theme Studio Preview",
                    subtitle = "Active: ${spec.name} • ${(settings.surfaceAlpha * 100).toInt()}% Glass • ${settings.borderRadiusDp.toInt()}dp Radius"
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HolographicOrb(
                        orbState = OrbVisualState.SPEAKING,
                        audioLevel = 0.65f,
                        onClick = {},
                        size = 86.dp
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlactisActivationBar(
                            orbState = OrbVisualState.LISTENING,
                            audioLevel = 0.7f,
                            statusText = "",
                            onMicClick = {},
                            onStopClick = {},
                            onRetryClick = {}
                        )
                        FlactisActionButton(
                            text = "Sample Button (${settings.buttonStyle.label})",
                            onClick = {},
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // 8 Built-in + Custom Theme Presets
        item {
            GlassCard {
                SectionHeader(
                    title = "8 Futuristic Presets & Custom Themes",
                    subtitle = "Switch instantly or duplicate any preset into a custom theme"
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    allThemes.chunked(2).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { t ->
                                val selected = settings.themeId == t.id
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { viewModel.selectTheme(t.id) }
                                        .testTag("theme_${t.id}"),
                                    color = t.backgroundTop,
                                    border = BorderStroke(
                                        width = if (selected) 2.2.dp else 1.dp,
                                        color = if (selected) t.primary else t.borderGlow.copy(alpha = 0.45f)
                                    ),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(t.primary)
                                                .border(1.5.dp, t.secondary, CircleShape)
                                        )
                                        Text(t.name, color = t.onBackground, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                if (customThemes.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Saved Custom Themes", style = MaterialTheme.typography.labelLarge, color = spec.primary)
                    customThemes.forEach { rec ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(rec.name, style = MaterialTheme.typography.bodyMedium)
                            Row {
                                IconButton(onClick = {
                                    renameTargetId = rec.id
                                    renameText = rec.name
                                }) { Icon(Icons.Rounded.Edit, contentDescription = "Rename ${rec.name}") }
                                IconButton(onClick = { viewModel.deleteCustomTheme(rec.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete ${rec.name}", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Color & Surface Sliders
        item {
            GlassCard {
                SectionHeader(title = "Colors, Transparency, Glow & Typography")
                Spacer(Modifier.height(8.dp))
                Text("Accent Color Swatches", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    quickSwatches.forEach { hex ->
                        val c = com.example.flactis.themes.ThemeJsonLoader.parseHexColor(hex)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                .clickable {
                                    customPrimaryInput = hex
                                    viewModel.setCustomColors(hex, customSecondaryInput)
                                }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customPrimaryInput,
                        onValueChange = { customPrimaryInput = it },
                        label = { Text("Primary #Hex") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = customSecondaryInput,
                        onValueChange = { customSecondaryInput = it },
                        label = { Text("Secondary #Hex") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                FlactisActionButton(
                    text = "Apply Custom Hex",
                    onClick = { viewModel.setCustomColors(customPrimaryInput, customSecondaryInput) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))
                Text("Transparency: ${(settings.surfaceAlpha * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = settings.surfaceAlpha,
                    onValueChange = {
                        viewModel.setThemeSliders(it, settings.glowIntensity, settings.borderRadiusDp, settings.fontScale, settings.animationSpeedMultiplier)
                    },
                    valueRange = 0.35f..0.98f
                )
                Text("Glow Intensity: ${(settings.glowIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = settings.glowIntensity,
                    onValueChange = {
                        viewModel.setThemeSliders(settings.surfaceAlpha, it, settings.borderRadiusDp, settings.fontScale, settings.animationSpeedMultiplier)
                    },
                    valueRange = 0f..1f
                )
                Text("Corner Radius: ${settings.borderRadiusDp.toInt()} dp", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = settings.borderRadiusDp,
                    onValueChange = {
                        viewModel.setThemeSliders(settings.surfaceAlpha, settings.glowIntensity, it, settings.fontScale, settings.animationSpeedMultiplier)
                    },
                    valueRange = 6f..32f
                )
                Text("Text Scale: ${"%.2f".format(settings.fontScale)}x", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = settings.fontScale,
                    onValueChange = {
                        viewModel.setThemeSliders(settings.surfaceAlpha, settings.glowIntensity, settings.borderRadiusDp, it, settings.animationSpeedMultiplier)
                    },
                    valueRange = 0.85f..1.25f
                )
                Text("Animation Speed: ${"%.2f".format(settings.animationSpeedMultiplier)}x", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = settings.animationSpeedMultiplier,
                    onValueChange = {
                        viewModel.setThemeSliders(settings.surfaceAlpha, settings.glowIntensity, settings.borderRadiusDp, settings.fontScale, it)
                    },
                    valueRange = 0.5f..2.0f
                )
            }
        }

        // Style Pickers (Orb, Card, Button, Waveform, Typography, Wallpaper, Activation Bar)
        item {
            GlassCard {
                SectionHeader(title = "Component & Animation Styles")
                Spacer(Modifier.height(6.dp))
                ChipSelectorRow("Appearance Mode", ThemeAppearanceMode.entries.map { it.label to (settings.appearanceMode == it) }) { idx ->
                    viewModel.setAppearanceMode(ThemeAppearanceMode.entries[idx])
                }
                ChipSelectorRow("Font Family", FontChoice.entries.map { it.label to (settings.fontChoice == it) }) { idx ->
                    viewModel.setFontChoice(FontChoice.entries[idx])
                }
                ChipSelectorRow("Orb Style", OrbAppearance.entries.map { it.label to (settings.orbAppearance == it) }) { idx ->
                    viewModel.setOrbAppearance(OrbAppearance.entries[idx])
                }
                ChipSelectorRow("Card Surface", CardStyle.entries.map { it.label to (settings.cardStyle == it) }) { idx ->
                    viewModel.setCardStyle(CardStyle.entries[idx])
                }
                ChipSelectorRow("Button Style", ButtonStyle.entries.map { it.label to (settings.buttonStyle == it) }) { idx ->
                    viewModel.setButtonStyle(ButtonStyle.entries[idx])
                }
                ChipSelectorRow("Waveform Visual", WaveformStyle.entries.map { it.label to (settings.waveformStyle == it) }) { idx ->
                    viewModel.setWaveformStyle(WaveformStyle.entries[idx])
                }
                ChipSelectorRow("Animation Level", AnimationLevel.entries.map { it.label to (settings.animationLevel == it) }) { idx ->
                    viewModel.setAnimationLevel(AnimationLevel.entries[idx])
                }
                Text("Wallpaper Style", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = settings.backgroundOverride == null, onClick = { viewModel.setBackgroundOverride(null) }, label = { Text("Theme Default") })
                    BackgroundStyle.entries.forEach { bg ->
                        FilterChip(selected = settings.backgroundOverride == bg, onClick = { viewModel.setBackgroundOverride(bg) }, label = { Text(bg.label) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Show Bar Awakening Pill on Home")
                    Switch(checked = settings.activationBarEnabled, onCheckedChange = { viewModel.setActivationBarEnabled(it) })
                }
            }
        }

        // Save, Duplicate, Reset Actions
        item {
            GlassCard {
                SectionHeader(title = "Manage Custom Theme")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newThemeName,
                    onValueChange = { newThemeName = it },
                    label = { Text("Custom Theme Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlactisActionButton(
                        text = "Save Custom",
                        icon = Icons.Rounded.Add,
                        onClick = {
                            viewModel.saveCustomTheme(newThemeName)
                            newThemeName = ""
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FlactisActionButton(
                        text = "Duplicate",
                        icon = Icons.Rounded.ContentCopy,
                        onClick = { viewModel.duplicateThemeAsCustom(spec) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                FlactisActionButton(
                    text = "Reset All Customization to Default",
                    icon = Icons.Rounded.RestartAlt,
                    onClick = { viewModel.resetThemeStudio() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    renameTargetId?.let { id ->
        AlertDialog(
            onDismissRequest = { renameTargetId = null },
            title = { Text("Rename Custom Theme") },
            text = {
                OutlinedTextField(value = renameText, onValueChange = { renameText = it }, label = { Text("Theme Name") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.renameCustomTheme(id, renameText)
                    renameTargetId = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTargetId = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ChipSelectorRow(
    title: String,
    items: List<Pair<String, Boolean>>,
    onSelect: (Int) -> Unit
) {
    Text(title, style = MaterialTheme.typography.labelLarge)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.forEachIndexed { idx, (label, selected) ->
            FilterChip(
                selected = selected,
                onClick = { onSelect(idx) },
                label = { Text(label) }
            )
        }
    }
    Spacer(Modifier.height(4.dp))
}
