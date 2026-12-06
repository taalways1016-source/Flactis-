package com.example.flactis.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.flactis.settings.PermissionKind
import com.example.flactis.ui.FlactisViewModel
import com.example.flactis.ui.components.FlactisActionButton
import com.example.flactis.ui.components.GlassCard
import com.example.flactis.ui.components.SectionHeader
import com.example.ui.theme.LocalFlactisTokens
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@Composable
fun PermissionCenterScreen(viewModel: FlactisViewModel) {
    val spec = LocalFlactisTokens.current.themeSpec
    val statuses by viewModel.permissionStatuses.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    val runtimeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshSystemTelemetry()
    }

    LaunchedEffect(Unit) {
        viewModel.refreshSystemTelemetry()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemTelemetry()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val grantedCount = statuses.count { it.granted }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(borderColor = spec.primary) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        title = "FLACTIS Permission Center",
                        subtitle = "$grantedCount of ${statuses.size} permissions & system services active",
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { viewModel.refreshSystemTelemetry() },
                        modifier = Modifier.testTag("refresh_permissions_btn")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Permissions", tint = spec.primary)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "FLACTIS only activates phone features for permissions you grant. " +
                        "Special OS capabilities (Modify Settings, DND, Accessibility, Notification Reader, Overlay) are configured directly in Android Settings.",
                    style = MaterialTheme.typography.labelSmall,
                    color = spec.onSurface
                )
                Spacer(Modifier.height(8.dp))
                FlactisActionButton(
                    text = "Open FLACTIS App Info (Allow Restricted Settings)",
                    icon = Icons.Rounded.Security,
                    onClick = { viewModel.systemControlManager.openAppDetailsSettings() },
                    modifier = Modifier.fillMaxWidth().testTag("open_app_info_btn")
                )
            }
        }

        items(statuses, key = { it.id }) { item ->
            GlassCard(
                borderColor = if (item.granted) SuccessGreen.copy(alpha = 0.5f) else WarningAmber.copy(alpha = 0.6f)
            ) {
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
                        Icon(
                            imageVector = if (item.granted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (item.granted) SuccessGreen else WarningAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (item.granted) SuccessGreen.copy(alpha = 0.16f) else WarningAmber.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, if (item.granted) SuccessGreen else WarningAmber)
                    ) {
                        Text(
                            text = if (item.granted) "Granted" else "Action Needed",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.granted) SuccessGreen else WarningAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(item.rationale, style = MaterialTheme.typography.bodySmall, color = spec.onSurface)
                item.androidNote?.let { note ->
                    Spacer(Modifier.height(4.dp))
                    Text(note, style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                }
                if (!item.granted) {
                    Spacer(Modifier.height(8.dp))
                    FlactisActionButton(
                        text = if (item.kind == PermissionKind.RUNTIME) "Grant Permission" else "Open Android Settings",
                        onClick = {
                            if (item.kind == PermissionKind.RUNTIME && item.runtimePermissions.isNotEmpty()) {
                                runtimeLauncher.launch(item.runtimePermissions.toTypedArray())
                            } else {
                                viewModel.permissionCenterManager.openSpecialPermissionScreen(item.id)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("perm_action_${item.id}")
                    )
                }
            }
        }
    }
}
