package com.example.flactis.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.flactis.applications.InstalledAppInfo
import com.example.flactis.ui.FlactisViewModel
import com.example.flactis.ui.components.FlactisActionButton
import com.example.flactis.ui.components.GlassCard
import com.example.flactis.ui.components.SectionHeader
import com.example.ui.theme.LocalFlactisTokens

@Composable
fun AppsManagerScreen(viewModel: FlactisViewModel) {
    val spec = LocalFlactisTokens.current.themeSpec
    val apps by viewModel.installedApps.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var includeSystem by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf("") }

    val apkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val (_, msg) = viewModel.appsManager.requestApkInstallFromUri(uri)
            feedback = msg
        }
    }

    val filtered = remember(apps, query, includeSystem) {
        apps.filter { app ->
            (includeSystem || !app.isSystemApp) &&
                (query.isBlank() ||
                    app.label.contains(query, ignoreCase = true) ||
                    app.packageName.contains(query, ignoreCase = true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader(
                    title = "Installed Applications (${filtered.size})",
                    subtitle = "Launch, inspect info, check updates, or request Android install/uninstall",
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { viewModel.refreshInstalledApps() }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh apps", tint = spec.primary)
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("apps_search_field"),
                placeholder = { Text("Search installed apps...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = includeSystem,
                    onClick = { includeSystem = !includeSystem },
                    label = { Text(if (includeSystem) "All Apps" else "User Apps Only") }
                )
                FlactisActionButton(
                    text = "Install APK",
                    icon = Icons.Rounded.InstallMobile,
                    onClick = {
                        apkPickerLauncher.launch(arrayOf("application/vnd.android.package-archive"))
                    }
                )
            }
            if (feedback.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(feedback, style = MaterialTheme.typography.bodyMedium, color = spec.primary)
            }
        }

        items(filtered, key = { it.packageName }) { app ->
            AppRowCard(
                app = app,
                onLaunch = {
                    feedback = viewModel.appsManager.launchAppByPackage(app.packageName, app.label).second
                },
                onSettings = {
                    feedback = viewModel.appsManager.openAppSettings(app.packageName).second
                },
                onCheckUpdates = {
                    feedback = viewModel.appsManager.checkAppUpdatesOnStore(app.packageName, app.label).second
                },
                onUninstall = {
                    feedback = viewModel.appsManager.requestUninstall(app.packageName, app.label).second
                }
            )
        }
    }
}

@Composable
private fun AppRowCard(
    app: InstalledAppInfo,
    onLaunch: () -> Unit,
    onSettings: () -> Unit,
    onCheckUpdates: () -> Unit,
    onUninstall: () -> Unit
) {
    val spec = LocalFlactisTokens.current.themeSpec
    val bitmap = remember(app.packageName) { drawableToBitmap(app.icon) }

    GlassCard(cornerRadius = 16.dp, onClick = onLaunch) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "${app.label} icon",
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(app.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${app.packageName} • v${app.versionName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = spec.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(onClick = onLaunch) {
                Icon(Icons.Rounded.Launch, contentDescription = "Open ${app.label}", tint = spec.primary)
            }
            IconButton(onClick = onSettings) {
                Icon(Icons.Rounded.SettingsApplications, contentDescription = "App Info", tint = spec.onSurface)
            }
            IconButton(onClick = onCheckUpdates) {
                Icon(Icons.Rounded.Update, contentDescription = "Check updates", tint = spec.onSurface)
            }
            if (!app.isSystemApp) {
                IconButton(onClick = onUninstall) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Uninstall ${app.label}", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

private fun drawableToBitmap(drawable: Drawable?): Bitmap? {
    if (drawable == null) return null
    val w = drawable.intrinsicWidth.coerceIn(48, 128)
    val h = drawable.intrinsicHeight.coerceIn(48, 128)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bmp
}
