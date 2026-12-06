package com.example.flactis.ui

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.flactis.ui.components.FlactisActionButton
import com.example.flactis.ui.components.FlactisBrandLogo
import com.example.flactis.ui.components.FlactisHolographicBackground
import com.example.flactis.ui.components.GlassCard
import com.example.flactis.ui.screens.AboutFlactisScreen
import com.example.flactis.ui.screens.AppsManagerScreen
import com.example.flactis.ui.screens.AutomationNotificationsScreen
import com.example.flactis.ui.screens.AutomationRoutinesScreen
import com.example.flactis.ui.screens.BatteryOptimizationGuideScreen
import com.example.flactis.ui.screens.CallsMessagingScreen
import com.example.flactis.ui.screens.ConversationHistoryScreen
import com.example.flactis.ui.screens.DashboardScreen
import com.example.flactis.ui.screens.DiagnosticsScreen
import com.example.flactis.ui.screens.FishAudioSettingsScreen
import com.example.flactis.ui.screens.MediaFilesScreen
import com.example.flactis.ui.screens.MemoryRemindersScreen
import com.example.flactis.ui.screens.OnboardingFlowScreen
import com.example.flactis.ui.screens.PermissionCenterScreen
import com.example.flactis.ui.screens.PhoneControlScreen
import com.example.flactis.ui.screens.SettingsDashboardScreen
import com.example.flactis.ui.screens.SpeechModelManagerScreen
import com.example.flactis.ui.screens.SpeechRecognitionSettingsScreen
import com.example.flactis.ui.screens.SplashScreen
import com.example.flactis.ui.screens.ThemeStudioScreen
import com.example.flactis.ui.screens.VoiceSessionScreen
import com.example.flactis.ui.screens.VoiceStudioScreen
import com.example.ui.theme.LocalFlactisTokens
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlactisRootApp(viewModel: FlactisViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "home"

    val spec = LocalFlactisTokens.current.themeSpec
    val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val pendingConfirm by viewModel.pendingConfirmation.collectAsStateWithLifecycle()
    val pendingNavRoute by viewModel.pendingNavRoute.collectAsStateWithLifecycle()

    var showSplash by remember { mutableStateOf(true) }
    var showMoreSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(850)
        showSplash = false
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceListening()
        }
    }

    LaunchedEffect(pendingNavRoute) {
        val route = pendingNavRoute ?: return@LaunchedEffect
        navController.navigate(route) {
            launchSingleTop = true
        }
        viewModel.consumePendingNavRoute()
    }

    val navigateTo: (String) -> Unit = { route ->
        if (route == "home") {
            navController.navigate("home") {
                popUpTo("home") { inclusive = false }
                launchSingleTop = true
            }
        } else {
            navController.navigate(route) {
                launchSingleTop = true
            }
        }
    }

    FlactisHolographicBackground {
        if (showSplash) {
            SplashScreen(onContinue = { showSplash = false })
        } else if (isLocked) {
            PinLockOverlay(
                onUnlock = { pin -> viewModel.unlockWithPin(pin) },
                onVoiceUnlock = {
                    if (viewModel.hasRecordAudioPermission()) viewModel.startVoiceListening()
                    else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            )
        } else if (!settings.onboardingCompleted) {
            OnboardingFlowScreen(viewModel = viewModel)
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 720.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = spec.surface.copy(alpha = 0.85f),
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.safeDrawing)
                        ) {
                            Spacer(Modifier.height(12.dp))
                            DockNavItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (item.route == "more") showMoreSheet = true
                                        else navigateTo(item.route)
                                    },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label) }
                                )
                            }
                        }
                    }

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        topBar = {
                            if (currentRoute != "home") {
                                TopAppBar(
                                    title = { Text(routeTitle(currentRoute), style = MaterialTheme.typography.titleLarge) },
                                    navigationIcon = {
                                        IconButton(onClick = { navController.popBackStack() }) {
                                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = spec.surface.copy(alpha = 0.72f),
                                        titleContentColor = spec.onBackground,
                                        navigationIconContentColor = spec.primary
                                    )
                                )
                            }
                        },
                        bottomBar = {
                            if (!useRail) {
                                Surface(
                                    color = spec.surface.copy(alpha = 0.88f),
                                    border = BorderStroke(1.dp, spec.borderGlow.copy(alpha = 0.25f)),
                                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
                                ) {
                                    NavigationBar(
                                        containerColor = Color.Transparent,
                                        modifier = Modifier.navigationBarsPadding()
                                    ) {
                                        DockNavItems.forEach { item ->
                                            val selected = currentRoute == item.route
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = {
                                                    if (item.route == "more") showMoreSheet = true
                                                    else navigateTo(item.route)
                                                },
                                                icon = { Icon(item.icon, contentDescription = item.label) },
                                                label = { Text(item.label) },
                                                modifier = Modifier.testTag("nav_${item.route}"),
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = spec.primary,
                                                    selectedTextColor = spec.primary,
                                                    indicatorColor = spec.primary.copy(alpha = 0.16f),
                                                    unselectedIconColor = spec.onSurface,
                                                    unselectedTextColor = spec.onSurface
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = "home"
                            ) {
                                composable("home") {
                                    DashboardScreen(
                                        viewModel = viewModel,
                                        onRequestMicPermission = {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        },
                                        onNavigate = navigateTo
                                    )
                                }
                                composable("voice_session") {
                                    BackHandler { navController.popBackStack() }
                                    VoiceSessionScreen(
                                        viewModel = viewModel,
                                        onRequestMicPermission = {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    )
                                }
                                composable("theme_studio") {
                                    BackHandler { navController.popBackStack() }
                                    ThemeStudioScreen(viewModel)
                                }
                                composable("voice_studio") {
                                    BackHandler { navController.popBackStack() }
                                    VoiceStudioScreen(viewModel, onNavigate = navigateTo)
                                }
                                composable("speech_settings") {
                                    BackHandler { navController.popBackStack() }
                                    SpeechRecognitionSettingsScreen(viewModel, onNavigate = navigateTo)
                                }
                                composable("model_manager") {
                                    BackHandler { navController.popBackStack() }
                                    SpeechModelManagerScreen(viewModel)
                                }
                                composable("fish_audio") {
                                    BackHandler { navController.popBackStack() }
                                    FishAudioSettingsScreen(viewModel)
                                }
                                composable("history") {
                                    BackHandler { navController.popBackStack() }
                                    ConversationHistoryScreen(viewModel)
                                }
                                composable("diagnostics") {
                                    BackHandler { navController.popBackStack() }
                                    DiagnosticsScreen(viewModel)
                                }
                                composable("battery_guide") {
                                    BackHandler { navController.popBackStack() }
                                    BatteryOptimizationGuideScreen(viewModel)
                                }
                                composable("about") {
                                    BackHandler { navController.popBackStack() }
                                    AboutFlactisScreen(viewModel)
                                }
                                composable("apps") {
                                    BackHandler { navController.popBackStack() }
                                    AppsManagerScreen(viewModel)
                                }
                                composable("calls") {
                                    BackHandler { navController.popBackStack() }
                                    CallsMessagingScreen(viewModel, initialTab = 0)
                                }
                                composable("messages") {
                                    BackHandler { navController.popBackStack() }
                                    CallsMessagingScreen(viewModel, initialTab = 1)
                                }
                                composable("music") {
                                    BackHandler { navController.popBackStack() }
                                    MediaFilesScreen(viewModel, initialTab = 0)
                                }
                                composable("files") {
                                    BackHandler { navController.popBackStack() }
                                    MediaFilesScreen(viewModel, initialTab = 1)
                                }
                                composable("memory") {
                                    BackHandler { navController.popBackStack() }
                                    MemoryRemindersScreen(viewModel, initialTab = 0)
                                }
                                composable("reminders") {
                                    BackHandler { navController.popBackStack() }
                                    MemoryRemindersScreen(viewModel, initialTab = 1)
                                }
                                composable("automation") {
                                    BackHandler { navController.popBackStack() }
                                    AutomationNotificationsScreen(viewModel, initialTab = 0)
                                }
                                composable("notifications") {
                                    BackHandler { navController.popBackStack() }
                                    AutomationNotificationsScreen(viewModel, initialTab = 1)
                                }
                                composable("phone_control") {
                                    BackHandler { navController.popBackStack() }
                                    PhoneControlScreen(viewModel, onNavigate = navigateTo)
                                }
                                composable("permission_center") {
                                    BackHandler { navController.popBackStack() }
                                    PermissionCenterScreen(viewModel)
                                }
                                composable("routines") {
                                    BackHandler { navController.popBackStack() }
                                    AutomationRoutinesScreen(viewModel)
                                }
                                composable("security") {
                                    BackHandler { navController.popBackStack() }
                                    SettingsDashboardScreen(viewModel, initialFocusSection = "security", onNavigate = navigateTo)
                                }
                                composable("settings") {
                                    BackHandler { navController.popBackStack() }
                                    SettingsDashboardScreen(viewModel, onNavigate = navigateTo)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMoreSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            containerColor = spec.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("FLACTIS Studios & Modules", style = MaterialTheme.typography.titleLarge, color = spec.primary)
                val extras = listOf(
                    Triple("Phone Control Hub (A–I)", Icons.Rounded.Tune, "phone_control"),
                    Triple("Permission Center (13 Checks)", Icons.Rounded.Security, "permission_center"),
                    Triple("Smart Routines & Pipeline", Icons.Rounded.AutoAwesome, "routines"),
                    Triple("Live Voice & Continuous Mode", Icons.Rounded.GraphicEq, "voice_session"),
                    Triple("Theme Studio (8 Presets + Custom)", Icons.Rounded.Palette, "theme_studio"),
                    Triple("Voice Studio (Native + Fish Audio)", Icons.Rounded.RecordVoiceOver, "voice_studio"),
                    Triple("Speech Recognition & HF Proxy", Icons.Rounded.Tune, "speech_settings"),
                    Triple("Speech Model Manager (HF Bucket)", Icons.Rounded.CloudDownload, "model_manager"),
                    Triple("Fish Audio API Settings", Icons.Rounded.GraphicEq, "fish_audio"),
                    Triple("Conversation History", Icons.Rounded.History, "history"),
                    Triple("Diagnostics (12 System Checks)", Icons.Rounded.MedicalServices, "diagnostics"),
                    Triple("Battery Optimization Guide", Icons.Rounded.BatterySaver, "battery_guide"),
                    Triple("Installed Apps Manager", Icons.Rounded.Apps, "apps"),
                    Triple("Messaging (SMS / WhatsApp / Telegram)", Icons.Rounded.Chat, "messages"),
                    Triple("Local Memory & Notes", Icons.Rounded.Bookmark, "memory"),
                    Triple("Reminders, Alarms & Timer", Icons.Rounded.Bookmark, "reminders"),
                    Triple("Files & Gallery", Icons.Rounded.Folder, "files"),
                    Triple("Browser, YouTube & Social", Icons.Rounded.Public, "automation"),
                    Triple("Notification Reader", Icons.Rounded.NotificationsActive, "notifications"),
                    Triple("Security & Privacy", Icons.Rounded.Security, "security"),
                    Triple("About FLACTIS", Icons.Rounded.Info, "about")
                )
                extras.forEach { (label, icon, route) ->
                    GlassCard(
                        cornerRadius = 14.dp,
                        onClick = {
                            showMoreSheet = false
                            navigateTo(route)
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(icon, contentDescription = null, tint = spec.primary)
                            Text(label, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    pendingConfirm?.let { pending ->
        var editableText by remember(pending) { mutableStateOf(pending.editablePayload.orEmpty()) }
        AlertDialog(
            onDismissRequest = { viewModel.dismissPendingCommand() },
            title = { Text(pending.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(pending.description)
                    if (pending.editablePayload != null) {
                        OutlinedTextField(
                            value = editableText,
                            onValueChange = { editableText = it },
                            label = { Text("Edit before executing") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.confirmPendingCommand(
                        if (pending.editablePayload != null) editableText else null
                    )
                }) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissPendingCommand() }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PinLockOverlay(
    onUnlock: (String) -> Boolean,
    onVoiceUnlock: () -> Unit
) {
    val spec = LocalFlactisTokens.current.themeSpec
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        FlactisBrandLogo()
        Spacer(Modifier.height(24.dp))
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = spec.primary)
                Text("FLACTIS Locked", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = pin,
                onValueChange = {
                    pin = it.filter { c -> c.isDigit() }
                    errorMsg = ""
                },
                label = { Text("Enter PIN") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("lock_pin_input")
            )
            if (errorMsg.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(errorMsg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FlactisActionButton(
                    text = "Unlock",
                    onClick = {
                        if (!onUnlock(pin)) {
                            errorMsg = "Incorrect PIN."
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                FlactisActionButton(
                    text = "Voice Passkey",
                    onClick = onVoiceUnlock
                )
            }
        }
    }
}

private data class DockItem(val route: String, val label: String, val icon: ImageVector)

private val DockNavItems = listOf(
    DockItem("home", "Home", Icons.Rounded.Home),
    DockItem("voice_session", "Voice", Icons.Rounded.GraphicEq),
    DockItem("theme_studio", "Themes", Icons.Rounded.Palette),
    DockItem("settings", "Settings", Icons.Rounded.Settings),
    DockItem("more", "More", Icons.Rounded.GridView)
)

private fun routeTitle(route: String): String = when (route) {
    "voice_session" -> "Active Voice Session"
    "theme_studio" -> "Theme Studio"
    "voice_studio" -> "Voice Studio"
    "speech_settings" -> "Speech Recognition"
    "model_manager" -> "Speech Model Manager"
    "fish_audio" -> "Fish Audio Voice API"
    "history" -> "Conversation History"
    "diagnostics" -> "System Diagnostics"
    "battery_guide" -> "Battery Optimization"
    "about" -> "About FLACTIS"
    "apps" -> "Installed Apps"
    "calls" -> "Calls & Contacts"
    "messages" -> "Messaging"
    "music" -> "Music Control"
    "files" -> "Files & Gallery"
    "memory" -> "Local Memory"
    "reminders" -> "Reminders & Alarms"
    "automation" -> "Browser, YT & Social"
    "notifications" -> "Notification Reader"
    "phone_control" -> "Phone Control Hub"
    "permission_center" -> "Permission Center"
    "routines" -> "Smart Routines & Pipeline"
    "security" -> "Security & Privacy"
    "settings" -> "FLACTIS Settings"
    else -> "FLACTIS"
}
