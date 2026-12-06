package com.example.flactis.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneForwarded
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.flactis.messaging.MessagingChannel
import com.example.flactis.ui.FlactisViewModel
import com.example.flactis.ui.components.FlactisActionButton
import com.example.flactis.ui.components.GlassCard
import com.example.flactis.ui.components.SectionHeader
import com.example.ui.theme.LocalFlactisTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CallsMessagingScreen(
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
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Calls & Contacts") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Messaging") })
        }

        if (selectedTab == 0) {
            CallsTab(viewModel)
        } else {
            MessagingTab(viewModel)
        }
    }
}

@Composable
private fun CallsTab(viewModel: FlactisViewModel) {
    val spec = LocalFlactisTokens.current.themeSpec
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val recentCalls by viewModel.recentCalls.collectAsStateWithLifecycle()

    var dialNumber by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf("") }

    val callPermsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshContactsAndCalls()
    }

    val filteredContacts = remember(contacts, searchQuery) {
        if (searchQuery.isBlank()) contacts else contacts.filter {
            it.name.contains(searchQuery, true) || it.phoneNumber.contains(searchQuery)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard {
                SectionHeader(title = "Direct Dial & Redial", subtitle = "Respects Android dialer & CALL_PHONE permissions")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = dialNumber,
                    onValueChange = { dialNumber = it },
                    modifier = Modifier.fillMaxWidth().testTag("dial_number_input"),
                    placeholder = { Text("Enter phone number (e.g. 03001234567)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlactisActionButton(
                        text = "Call / Dial",
                        icon = Icons.Rounded.Call,
                        onClick = {
                            feedback = viewModel.callsManager.placeCall(dialNumber).second
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FlactisActionButton(
                        text = "Redial",
                        icon = Icons.Rounded.PhoneForwarded,
                        onClick = {
                            feedback = viewModel.callsManager.redialLastNumber().second
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (feedback.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(feedback, style = MaterialTheme.typography.bodyMedium, color = spec.primary)
                }
            }
        }

        if (!viewModel.callsManager.hasContactsPermission() || !viewModel.callsManager.hasCallLogPermission()) {
            item {
                GlassCard(borderColor = spec.secondary) {
                    Text("Contacts & Call Log Permissions", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Grant Contacts and Call Log access so FLACTIS can search contacts by voice and show recent calls locally.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    FlactisActionButton(
                        text = "Grant Call & Contacts Access",
                        onClick = {
                            callPermsLauncher.launch(
                                arrayOf(
                                    Manifest.permission.READ_CONTACTS,
                                    Manifest.permission.CALL_PHONE,
                                    Manifest.permission.READ_CALL_LOG
                                )
                            )
                        }
                    )
                }
            }
        }

        if (recentCalls.isNotEmpty()) {
            item {
                SectionHeader(title = "Recent Call History")
            }
            items(recentCalls.take(8)) { call ->
                GlassCard(
                    cornerRadius = 14.dp,
                    onClick = { feedback = viewModel.callsManager.placeCall(call.number, call.cachedName).second }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = spec.primary)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(call.cachedName ?: call.number, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${call.typeLabel} • ${SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(call.timestamp))}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        IconButton(onClick = { feedback = viewModel.callsManager.placeCall(call.number, call.cachedName).second }) {
                            Icon(Icons.Rounded.Call, contentDescription = "Call ${call.number}", tint = spec.primary)
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Contacts (${filteredContacts.size})")
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search contacts...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
        }

        items(filteredContacts.take(40)) { c ->
            GlassCard(
                cornerRadius = 14.dp,
                onClick = { feedback = viewModel.callsManager.placeCall(c.phoneNumber, c.name).second }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(c.name, style = MaterialTheme.typography.titleMedium)
                        Text(c.phoneNumber, style = MaterialTheme.typography.labelSmall, color = spec.onSurface)
                    }
                    IconButton(onClick = { feedback = viewModel.callsManager.placeCall(c.phoneNumber, c.name).second }) {
                        Icon(Icons.Rounded.Call, contentDescription = "Call ${c.name}", tint = spec.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun MessagingTab(viewModel: FlactisViewModel) {
    val spec = LocalFlactisTokens.current.themeSpec
    val notifications by viewModel.capturedNotifications.collectAsStateWithLifecycle()

    var selectedChannel by remember { mutableStateOf(MessagingChannel.SMS) }
    var recipient by remember { mutableStateOf("") }
    var messageBody by remember { mutableStateOf("") }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf("") }

    val smsPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {}

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard {
                SectionHeader(
                    title = "Compose & Confirm Message",
                    subtitle = "FLACTIS always previews your message for confirmation before sending"
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MessagingChannel.entries.forEach { ch ->
                        FilterChip(
                            selected = selectedChannel == ch,
                            onClick = { selectedChannel = ch },
                            label = { Text(ch.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    modifier = Modifier.fillMaxWidth().testTag("msg_recipient_input"),
                    placeholder = { Text("Recipient name or phone number") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = messageBody,
                    onValueChange = { messageBody = it },
                    modifier = Modifier.fillMaxWidth().testTag("msg_body_input"),
                    placeholder = { Text("Type or dictate message...") },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlactisActionButton(
                        text = "Review & Send",
                        icon = Icons.AutoMirrored.Rounded.Send,
                        onClick = { showConfirmDialog = true },
                        enabled = messageBody.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    )
                    FlactisActionButton(
                        text = "Open ${selectedChannel.label}",
                        onClick = {
                            feedback = viewModel.messagingManager.openMessagingApp(selectedChannel).second
                        }
                    )
                }
                if (selectedChannel == MessagingChannel.SMS && !viewModel.messagingManager.hasSendSmsPermission()) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { smsPermLauncher.launch(Manifest.permission.SEND_SMS) }) {
                        Text("Optional: Grant Direct SMS Permission (otherwise opens SMS composer)")
                    }
                }
                if (feedback.isNotBlank()) {
                    Text(feedback, style = MaterialTheme.typography.bodyMedium, color = spec.primary)
                }
            }
        }

        item {
            SectionHeader(
                title = "Incoming Message Notifications (${notifications.size})",
                subtitle = "Read supported incoming alerts aloud when Notification Access is enabled"
            )
        }

        items(notifications.take(12), key = { it.key }) { item ->
            GlassCard(
                cornerRadius = 14.dp,
                onClick = { viewModel.speakIfEnabled("${item.appLabel} from ${item.title}: ${item.text}") }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${item.appLabel} • ${item.title}", style = MaterialTheme.typography.titleMedium)
                        Text(item.text, style = MaterialTheme.typography.bodyMedium, color = spec.onSurface)
                    }
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = "Read aloud", tint = spec.primary)
                }
            }
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Confirm ${selectedChannel.label} Message") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Recipient: ${recipient.ifBlank { "Choose in app" }}")
                    OutlinedTextField(
                        value = messageBody,
                        onValueChange = { messageBody = it },
                        label = { Text("Edit message before sending") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmDialog = false
                    val resolved = if (recipient.any { it.isDigit() }) recipient
                    else viewModel.callsManager.findContactByName(recipient)?.phoneNumber ?: recipient
                    feedback = viewModel.messagingManager.sendOrLaunchMessage(
                        selectedChannel,
                        resolved,
                        messageBody
                    ).second
                }) {
                    Text("Confirm Send")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) { Text("Cancel") }
            }
        )
    }
}
