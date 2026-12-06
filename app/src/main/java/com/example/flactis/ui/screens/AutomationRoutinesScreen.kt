package com.example.flactis.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.flactis.commands.PipelineStage
import com.example.flactis.commands.RoutinesRegistry
import com.example.flactis.ui.FlactisViewModel
import com.example.flactis.ui.components.FlactisActionButton
import com.example.flactis.ui.components.GlassCard
import com.example.flactis.ui.components.SectionHeader
import com.example.ui.theme.LocalFlactisTokens
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@Composable
fun AutomationRoutinesScreen(viewModel: FlactisViewModel) {
    val spec = LocalFlactisTokens.current.themeSpec
    val customRoutines by viewModel.customRoutines.collectAsStateWithLifecycle()
    val trace by viewModel.lastPipelineTrace.collectAsStateWithLifecycle()

    var showCreateDialog by remember { mutableStateOf(false) }
    val allRoutines = remember(customRoutines) { RoutinesRegistry.builtInRoutines + customRoutines }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Live 9-Stage Command Execution Pipeline Inspector
        item {
            GlassCard(borderColor = spec.primary) {
                SectionHeader(
                    title = "9-Stage Command Execution Pipeline",
                    subtitle = trace?.let {
                        "Last: \"${it.rawInput}\" • ${it.detectedLanguage.label} • ${it.subCommandCount} step(s)"
                    } ?: "Speak or run a command to inspect the 9-stage deterministic pipeline"
                )
                Spacer(Modifier.height(8.dp))
                PipelineStage.entries.forEach { stage ->
                    val reached = trace != null && stage.stepNumber <= trace!!.stageCompleted.stepNumber
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (reached) {
                                if (trace?.executionVerified == true) SuccessGreen else WarningAmber
                            } else spec.onSurface.copy(alpha = 0.35f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${stage.stepNumber}. ${stage.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (reached) spec.onBackground else spec.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
                trace?.let { t ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Intent: ${t.primaryIntent} (${t.category}) • Verification: ${t.permissionCheckNote}",
                        style = MaterialTheme.typography.labelSmall,
                        color = spec.primary
                    )
                }
            }
        }

        // 2. Smart Routines Header + Add Button
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        title = "Smart Multi-Step Routines",
                        subtitle = "Say \"Good Morning\", \"Sleep Mode\", or create custom chains",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                FlactisActionButton(
                    text = "Create Custom Smart Routine",
                    icon = Icons.Rounded.Add,
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.fillMaxWidth().testTag("create_routine_btn")
                )
            }
        }

        // 3. Routine Cards (Built-in + Custom)
        items(allRoutines, key = { it.id }) { routine ->
            GlassCard(borderColor = if (routine.isBuiltIn) spec.primary.copy(alpha = 0.6f) else spec.secondary.copy(alpha = 0.6f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = spec.primary)
                        Column {
                            Text(routine.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Voice trigger: \"${routine.voiceTrigger}\"",
                                style = MaterialTheme.typography.labelSmall,
                                color = spec.primary
                            )
                        }
                    }
                    if (!routine.isBuiltIn) {
                        IconButton(onClick = { viewModel.deleteCustomRoutine(routine.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete Routine", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(routine.description, style = MaterialTheme.typography.bodySmall, color = spec.onSurface)
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = spec.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, spec.borderGlow.copy(alpha = 0.2f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                        routine.commands.forEachIndexed { idx, cmd ->
                            Text("${idx + 1}. $cmd", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                FlactisActionButton(
                    text = "Run ${routine.name}",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { viewModel.runRoutineNow(routine) },
                    modifier = Modifier.fillMaxWidth().testTag("run_${routine.id}")
                )
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var trigger by remember { mutableStateOf("") }
        var commandsText by remember { mutableStateOf("Set volume to 40 percent\nTurn on dark mode\nOpen YouTube") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Smart Routine") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Routine Name (e.g. Study Mode)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = trigger,
                        onValueChange = { trigger = it },
                        label = { Text("Voice Trigger (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = commandsText,
                        onValueChange = { commandsText = it },
                        label = { Text("Commands (one per line)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cmds = commandsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                        if (name.isNotBlank() && cmds.isNotEmpty()) {
                            viewModel.addOrUpdateCustomRoutine(name, trigger, cmds)
                            showCreateDialog = false
                        }
                    }
                ) { Text("Save Routine") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}
