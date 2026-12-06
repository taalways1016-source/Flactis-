package com.example.flactis.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.flactis.memory.MemoryCategory
import com.example.flactis.memory.ReminderEntity
import com.example.flactis.memory.RepeatSchedule
import com.example.flactis.reminders.ReminderScheduler
import com.example.flactis.ui.FlactisViewModel
import com.example.flactis.ui.components.FlactisActionButton
import com.example.flactis.ui.components.GlassCard
import com.example.flactis.ui.components.SectionHeader
import com.example.ui.theme.LocalFlactisTokens
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MemoryRemindersScreen(
    viewModel: FlactisViewModel,
    initialTab: Int = 0
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val spec = LocalFlactisTokens.current.themeSpec

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = spec.surface.copy(alpha = 0.8f),
            contentColor = spec.primary
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Local Memory") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Reminders & Alarms") })
        }

        if (selectedTab == 0) {
            LocalMemoryTab(viewModel)
        } else {
            RemindersAlarmsTab(viewModel)
        }
    }
}

@Composable
private fun LocalMemoryTab(viewModel: FlactisViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val spec = LocalFlactisTokens.current.themeSpec

    val memories by viewModel.allMemories.collectAsStateWithLifecycle()
    val frequentIntents by viewModel.frequentIntents.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf<MemoryCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var newTitle by remember { mutableStateOf("") }
    var newContent by remember { mutableStateOf("") }
    var newCategory by remember { mutableStateOf(MemoryCategory.NOTE) }
    var showWipeDialog by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf("") }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.memoryRepository.exportBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                feedback = "Exported local encrypted-free JSON backup."
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val count = runCatching { viewModel.memoryRepository.importBackupJson(text) }.getOrDefault(0)
                feedback = "Imported $count local items from backup."
            }
        }
    }

    val filtered = remember(memories, selectedCategory, searchQuery) {
        memories.filter { entry ->
            (selectedCategory == null || entry.category == selectedCategory?.name) &&
                (searchQuery.isBlank() ||
                    entry.title.contains(searchQuery, true) ||
                    entry.content.contains(searchQuery, true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard {
                SectionHeader(
                    title = "Private Local Memory Vault",
                    subtitle = "100% offline Room SQLite storage — zero cloud sync or AI memory generation"
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MemoryCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = newCategory == cat,
                            onClick = { newCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    modifier = Modifier.fillMaxWidth().testTag("memory_title_input"),
                    placeholder = { Text("Title (e.g. Mom's Birthday, Morning Routine)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = newContent,
                    onValueChange = { newContent = it },
                    modifier = Modifier.fillMaxWidth().testTag("memory_content_input"),
                    placeholder = { Text("Details...") },
                    minLines = 2,
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(8.dp))
                FlactisActionButton(
                    text = "Save ${newCategory.label}",
                    icon = Icons.Rounded.Add,
                    enabled = newTitle.isNotBlank() || newContent.isNotBlank(),
                    onClick = {
                        val title = newTitle.ifBlank { newContent.take(30) }
                        viewModel.addMemory(newCategory, title, newContent.ifBlank { title })
                        newTitle = ""
                        newContent = ""
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_memory_button")
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FlactisActionButton(
                    text = "Export Backup",
                    icon = Icons.Rounded.Backup,
                    onClick = { exportBackupLauncher.launch("flactis_backup.json") },
                    modifier = Modifier.weight(1f)
                )
                FlactisActionButton(
                    text = "Restore",
                    icon = Icons.Rounded.Restore,
                    onClick = { importBackupLauncher.launch(arrayOf("application/json")) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(6.dp))
            FlactisActionButton(
                text = "Delete All Personal Data",
                icon = Icons.Rounded.DeleteForever,
                onClick = { showWipeDialog = true },
                modifier = Modifier.fillMaxWidth()
            )
            if (feedback.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(feedback, style = MaterialTheme.typography.bodyMedium, color = spec.primary)
            }
        }

        if (frequentIntents.isNotEmpty()) {
            item {
                GlassCard {
                    Text("Frequent Commands", style = MaterialTheme.typography.titleMedium, color = spec.primary)
                    Spacer(Modifier.height(6.dp))
                    frequentIntents.forEach { stat ->
                        Text("• ${stat.matchedIntent.replace('_', ' ')} (${stat.count}x)", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search local memories...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All (${memories.size})") }
                )
                MemoryCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) }
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { entry ->
            GlassCard(cornerRadius = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (entry.category == MemoryCategory.TASK.name || entry.category == MemoryCategory.ROUTINE.name) {
                        Checkbox(
                            checked = entry.isDone,
                            onCheckedChange = { viewModel.updateMemory(entry.copy(isDone = it)) }
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.category, style = MaterialTheme.typography.labelSmall, color = spec.primary)
                        Text(entry.title, style = MaterialTheme.typography.titleMedium)
                        if (entry.content.isNotBlank() && entry.content != entry.title) {
                            Text(entry.content, style = MaterialTheme.typography.bodyMedium, color = spec.onSurface)
                        }
                    }
                    IconButton(onClick = { viewModel.deleteMemory(entry.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete entry", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            title = { Text("Delete All Personal Data?") },
            text = { Text("This permanently erases all local notes, tasks, birthdays, reminders, and command history on this device.") },
            confirmButton = {
                TextButton(onClick = {
                    showWipeDialog = false
                    viewModel.deleteAllPersonalData()
                    feedback = "All local personal data erased."
                }) { Text("Erase Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showWipeDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun RemindersAlarmsTab(viewModel: FlactisViewModel) {
    val context = LocalContext.current
    val spec = LocalFlactisTokens.current.themeSpec
    val reminders by viewModel.allReminders.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()

    var title by remember { mutableStateOf("") }
    var delayMinutesText by remember { mutableStateOf("15") }
    var repeat by remember { mutableStateOf(RepeatSchedule.NONE) }
    var isAlarm by remember { mutableStateOf(false) }
    var timerMinutes by remember { mutableStateOf("5") }
    var alarmHour by remember { mutableStateOf("7") }
    var alarmMinute by remember { mutableStateOf("30") }
    var feedback by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard {
                SectionHeader(title = "Quick Countdown Timer", subtitle = "Runs locally with voice alert on finish")
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = timerMinutes,
                        onValueChange = { timerMinutes = it.filter { c -> c.isDigit() } },
                        label = { Text("Minutes") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FlactisActionButton(
                        text = if (timerState.isRunning) "Reset" else "Start Timer",
                        icon = Icons.Rounded.Timer,
                        onClick = {
                            val mins = (timerMinutes.toLongOrNull() ?: 5L).coerceAtLeast(1L)
                            viewModel.startTimer(mins * 60_000L, "$mins min timer")
                        }
                    )
                }
            }
        }

        item {
            GlassCard {
                SectionHeader(title = "System Clock Alarm", subtitle = "Creates an alarm in Android Clock")
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = alarmHour,
                        onValueChange = { alarmHour = it.filter { c -> c.isDigit() } },
                        label = { Text("Hour (0-23)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = alarmMinute,
                        onValueChange = { alarmMinute = it.filter { c -> c.isDigit() } },
                        label = { Text("Min") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FlactisActionButton(
                        text = "Set Alarm",
                        icon = Icons.Rounded.Alarm,
                        onClick = {
                            val h = alarmHour.toIntOrNull() ?: 7
                            val m = alarmMinute.toIntOrNull() ?: 30
                            feedback = ReminderScheduler.createSystemClockAlarm(context, h, m, "FLACTIS Alarm").second
                        }
                    )
                }
                if (feedback.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(feedback, style = MaterialTheme.typography.bodyMedium, color = spec.primary)
                }
            }
        }

        item {
            GlassCard {
                SectionHeader(title = "Schedule Reminder or Routine")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth().testTag("reminder_title_input"),
                    placeholder = { Text("Reminder title (e.g. Take medicine)") },
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = delayMinutesText,
                    onValueChange = { delayMinutesText = it.filter { c -> c.isDigit() } },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Trigger in (minutes from now)") },
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RepeatSchedule.entries.forEach { r ->
                        FilterChip(selected = repeat == r, onClick = { repeat = r }, label = { Text(r.label) })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("High-priority Alarm alert")
                    Switch(checked = isAlarm, onCheckedChange = { isAlarm = it })
                }
                Spacer(Modifier.height(8.dp))
                FlactisActionButton(
                    text = "Schedule Reminder",
                    icon = Icons.Rounded.Add,
                    enabled = title.isNotBlank(),
                    onClick = {
                        val mins = (delayMinutesText.toLongOrNull() ?: 15L).coerceAtLeast(1L)
                        viewModel.addReminder(
                            ReminderEntity(
                                title = title.trim(),
                                triggerAtMillis = System.currentTimeMillis() + mins * 60_000L,
                                repeatSchedule = repeat.name,
                                isAlarm = isAlarm
                            )
                        )
                        title = ""
                    },
                    modifier = Modifier.fillMaxWidth().testTag("add_reminder_button")
                )
            }
        }

        items(reminders, key = { it.id }) { rem ->
            GlassCard(cornerRadius = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Switch(
                        checked = rem.isEnabled && !rem.isCompleted,
                        onCheckedChange = { enabled ->
                            viewModel.updateReminder(rem.copy(isEnabled = enabled, isCompleted = false))
                        }
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rem.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(rem.triggerAtMillis))} • ${rem.repeatSchedule}",
                            style = MaterialTheme.typography.labelSmall,
                            color = spec.onSurface
                        )
                    }
                    IconButton(onClick = { viewModel.deleteReminder(rem.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete reminder", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
