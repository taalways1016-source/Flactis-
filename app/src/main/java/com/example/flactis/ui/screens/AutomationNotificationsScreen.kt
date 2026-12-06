package com.example.flactis.ui.screens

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
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.flactis.accessibility.FlactisAccessibilityService
import com.example.flactis.notifications.FlactisNotificationListenerService
import com.example.flactis.ui.FlactisViewModel
import com.example.flactis.ui.components.FlactisActionButton
import com.example.flactis.ui.components.GlassCard
import com.example.flactis.ui.components.SectionHeader
import com.example.ui.theme.LocalFlactisTokens
import com.example.ui.theme.SuccessGreen

@Composable
fun AutomationNotificationsScreen(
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
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Browser, YT & Social") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Notification Reader") })
        }

        if (selectedTab == 0) {
            AutomationTab(viewModel)
        } else {
            NotificationsReaderTab(viewModel)
        }
    }
}

@Composable
private fun AutomationTab(viewModel: FlactisViewModel) {
    val context = LocalContext.current
    val spec = LocalFlactisTokens.current.themeSpec
    val isAccessibilityOn by viewModel.isAccessibilityConnected.collectAsStateWithLifecycle()

    var webQuery by remember { mutableStateOf("") }
    var ytQuery by remember { mutableStateOf("") }
    var socialProfile by remember { mutableStateOf("") }
    var commentDraft by remember { mutableStateOf("") }
    var pendingSocialComment by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(borderColor = if (isAccessibilityOn) SuccessGreen else spec.secondary) {
                SectionHeader(
                    title = if (isAccessibilityOn) "Accessibility Service Active" else "Accessibility Service Required for Cross-App Control",
                    subtitle = "Used strictly on user request for scroll, click, voice typing, and screen reading. Respects OS security boundaries."
                )
                Spacer(Modifier.height(8.dp))
                FlactisActionButton(
                    text = if (isAccessibilityOn) "Manage Accessibility Settings" else "Enable FLACTIS Accessibility Service",
                    icon = Icons.Rounded.AccessibilityNew,
                    onClick = { FlactisAccessibilityService.openAccessibilitySettings(context) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            GlassCard {
                SectionHeader(title = "Chrome & Browser Control", subtitle = "Search, open URLs, scroll, read page, tabs & back")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = webQuery,
                    onValueChange = { webQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search Google or enter URL (e.g. developer.android.com)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlactisActionButton(
                        text = "Open Chrome",
                        icon = Icons.Rounded.Public,
                        onClick = { feedback = viewModel.browserManager.openChrome().second },
                        modifier = Modifier.weight(1f)
                    )
                    FlactisActionButton(
                        text = "Go / Search",
                        onClick = {
                            val res = if (webQuery.contains(".") && !webQuery.contains(" ")) {
                                viewModel.browserManager.openUrl(webQuery)
                            } else {
                                viewModel.browserManager.searchGoogle(webQuery)
                            }
                            feedback = res.second
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlactisActionButton(
                        text = "Scroll Down",
                        onClick = { feedback = viewModel.browserManager.scroll(true).second },
                        modifier = Modifier.weight(1f)
                    )
                    FlactisActionButton(
                        text = "Read Page",
                        onClick = {
                            val res = viewModel.browserManager.readAccessiblePageText()
                            feedback = res.second
                            if (res.first) viewModel.speakIfEnabled(res.second)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            GlassCard {
                SectionHeader(title = "YouTube Control", subtitle = "Open, search videos/songs, scroll Shorts, like, confirmed comments")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = ytQuery,
                    onValueChange = { ytQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search YouTube videos or songs...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlactisActionButton(
                        text = "Open YouTube",
                        icon = Icons.Rounded.PlayCircle,
                        onClick = { feedback = viewModel.youTubeManager.openYouTube().second },
                        modifier = Modifier.weight(1f)
                    )
                    FlactisActionButton(
                        text = "Search YT",
                        onClick = { feedback = viewModel.youTubeManager.searchYouTube(ytQuery).second },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlactisActionButton(
                        text = "Like",
                        icon = Icons.Rounded.ThumbUp,
                        onClick = { feedback = viewModel.youTubeManager.likeOrDislike(true).second },
                        modifier = Modifier.weight(1f)
                    )
                    FlactisActionButton(
                        text = "Scroll Shorts",
                        onClick = { feedback = viewModel.youTubeManager.scrollVideosOrShorts(true).second },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            GlassCard {
                SectionHeader(title = "Instagram & Facebook Accessible Controls", subtitle = "No spam automation; comments & follows require confirmation")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlactisActionButton(
                        text = "Instagram",
                        onClick = { feedback = viewModel.socialManager.openInstagram().second },
                        modifier = Modifier.weight(1f)
                    )
                    FlactisActionButton(
                        text = "Facebook",
                        onClick = { feedback = viewModel.socialManager.openFacebook().second },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = socialProfile,
                    onValueChange = { socialProfile = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Profile username to search...") },
                    singleLine = true
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlactisActionButton(
                        text = "Find Profile",
                        onClick = { feedback = viewModel.socialManager.searchProfile("instagram", socialProfile).second },
                        modifier = Modifier.weight(1f)
                    )
                    FlactisActionButton(
                        text = "Share Post",
                        icon = Icons.Rounded.Share,
                        onClick = { feedback = viewModel.socialManager.sharePost().second },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = commentDraft,
                    onValueChange = { commentDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Comment draft (requires confirmation)") },
                    singleLine = true
                )
                Spacer(Modifier.height(6.dp))
                FlactisActionButton(
                    text = "Confirm & Post Comment",
                    enabled = commentDraft.isNotBlank(),
                    onClick = { pendingSocialComment = true },
                    modifier = Modifier.fillMaxWidth()
                )
                if (feedback.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(feedback, style = MaterialTheme.typography.bodyMedium, color = spec.primary)
                }
            }
        }
    }

    if (pendingSocialComment) {
        AlertDialog(
            onDismissRequest = { pendingSocialComment = false },
            title = { Text("Confirm Public Comment") },
            text = { Text("Submit \"$commentDraft\" to the currently focused post?") },
            confirmButton = {
                TextButton(onClick = {
                    pendingSocialComment = false
                    feedback = viewModel.socialManager.commentWithConfirmation(commentDraft).second
                    commentDraft = ""
                }) { Text("Post Comment") }
            },
            dismissButton = {
                TextButton(onClick = { pendingSocialComment = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun NotificationsReaderTab(viewModel: FlactisViewModel) {
    val context = LocalContext.current
    val spec = LocalFlactisTokens.current.themeSpec
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val notifications by viewModel.capturedNotifications.collectAsStateWithLifecycle()
    val apps by viewModel.installedApps.collectAsStateWithLifecycle()
    val hasListenerAccess = FlactisNotificationListenerService.isPermissionGranted(context)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(borderColor = if (hasListenerAccess) SuccessGreen else spec.secondary) {
                SectionHeader(
                    title = if (hasListenerAccess) "Notification Access Connected" else "Enable Notification Access",
                    subtitle = "Reads allowed notifications aloud with Privacy Mode & sensitive OTP protection"
                )
                Spacer(Modifier.height(8.dp))
                FlactisActionButton(
                    text = if (hasListenerAccess) "Notification Access Settings" else "Grant Notification Access",
                    icon = Icons.Rounded.NotificationsActive,
                    onClick = { FlactisNotificationListenerService.openNotificationListenerSettings(context) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Notification Reader")
                    Switch(
                        checked = settings.notificationReaderEnabled,
                        onCheckedChange = {
                            viewModel.updateNotificationPrefs(it, settings.notificationPrivacyMode, settings.readSensitiveNotifications)
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Privacy Mode (App & sender only)")
                    Switch(
                        checked = settings.notificationPrivacyMode,
                        onCheckedChange = {
                            viewModel.updateNotificationPrefs(settings.notificationReaderEnabled, it, settings.readSensitiveNotifications)
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Allow sensitive/OTP content aloud")
                    Switch(
                        checked = settings.readSensitiveNotifications,
                        onCheckedChange = {
                            viewModel.updateNotificationPrefs(settings.notificationReaderEnabled, settings.notificationPrivacyMode, it)
                        }
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "Live Captured Notifications (${notifications.size})",
                subtitle = "Tap any notification to hear it spoken"
            )
        }

        if (notifications.isEmpty()) {
            item {
                GlassCard {
                    Text("No notifications captured yet. When new notifications arrive and Notification Access is granted, they will appear here.", style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            items(notifications, key = { it.key }) { item ->
                val isMuted = item.packageName in settings.mutedNotificationPackages
                GlassCard(
                    cornerRadius = 14.dp,
                    onClick = { viewModel.speakIfEnabled("${item.appLabel}: ${item.title}. ${item.text}") }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item.appLabel} • ${item.title}", style = MaterialTheme.typography.titleMedium)
                            Text(item.text, style = MaterialTheme.typography.bodyMedium, color = spec.onSurface)
                        }
                        Spacer(Modifier.width(8.dp))
                        IconButton(onClick = { viewModel.speakIfEnabled("${item.appLabel}: ${item.title}. ${item.text}") }) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = "Read aloud", tint = spec.primary)
                        }
                        TextButton(onClick = {
                            viewModel.toggleNotificationAppRule(item.packageName, allow = null, mute = !isMuted)
                        }) {
                            Text(if (isMuted) "Unmute" else "Mute")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Per-App Mute & Allow Controls")
        }
        items(apps.filter { !it.isSystemApp }.take(20), key = { it.packageName }) { app ->
            val muted = app.packageName in settings.mutedNotificationPackages
            GlassCard(cornerRadius = 12.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(app.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text(if (muted) "Muted" else "Allowed", style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = !muted,
                        onCheckedChange = { allow ->
                            viewModel.toggleNotificationAppRule(app.packageName, allow = allow, mute = !allow)
                        }
                    )
                }
            }
        }
    }
}
