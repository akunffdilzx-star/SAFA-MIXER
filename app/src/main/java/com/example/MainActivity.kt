package com.example

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.AnalyzerFullscreenScreen
import com.example.ui.screens.EqxDetailScreen
import com.example.ui.screens.InfoScreen
import com.example.ui.screens.MixerConsoleScreen
import com.example.ui.screens.PlaybackDecksScreen
import com.example.ui.screens.RearPanelScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VirtualRackScreen
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.StudioColors
import com.example.ui.theme.ZqAudioMixerTheme
import com.example.viewmodel.MixerViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class StudioTab(val labelRes: Int, val icon: ImageVector, val tag: String) {
    MIXER(R.string.nav_mixer, Icons.Default.Tune, "nav_mixer"),
    PLAYBACK(R.string.nav_playback, Icons.Default.MusicNote, "nav_playback"),
    REAR_PANEL(R.string.nav_rear_panel, Icons.Default.Cable, "nav_rear_panel"),
    SETTINGS(R.string.nav_settings, Icons.Default.Settings, "nav_settings"),
    INFO(R.string.nav_info, Icons.Default.Info, "nav_info")
}

private enum class OverlayScreen { NONE, VIRTUAL_RACK, EQX_DETAIL, ANALYZER }

private class LocalAudioPickerContract : ActivityResultContract<Unit, List<Uri>>() {
    override fun createIntent(context: Context, input: Unit): Intent {
        val openDoc = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "audio/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            putExtra(Intent.EXTRA_LOCAL_ONLY, true)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        return if (openDoc.resolveActivity(context.packageManager) != null) {
            openDoc
        } else {
            Intent(Intent.ACTION_GET_CONTENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "audio/*"
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                putExtra(Intent.EXTRA_LOCAL_ONLY, true)
            }
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): List<Uri> {
        if (resultCode != Activity.RESULT_OK || intent == null) return emptyList()
        val uris = LinkedHashSet<Uri>()
        intent.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i)?.uri?.let { uris.add(it) }
            }
        }
        intent.data?.let { uris.add(it) }
        return uris.toList()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZqAudioMixerTheme {
                ZqMixerAppRoot(onFinishApp = { finish() })
            }
        }
    }
}

@Composable
private fun ZqMixerAppRoot(
    onFinishApp: () -> Unit,
    viewModel: MixerViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    var activeTab by remember { mutableStateOf(StudioTab.MIXER) }
    var initializedStartTab by remember { mutableStateOf(false) }
    var askedNotifPerm by remember { mutableStateOf(false) }
    var overlay by remember { mutableStateOf(OverlayScreen.NONE) }
    var rackReturnToRear by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }

    var pendingAudioPickChannel by remember { mutableIntStateOf(0) }
    var pendingMicChannel by remember { mutableIntStateOf(0) }

    // Apply startup tab preference once state finishes loading from DataStore
    LaunchedEffect(uiState.isStateLoaded) {
        if (uiState.isStateLoaded && !initializedStartTab) {
            initializedStartTab = true
            if (uiState.preferences.openOnPlayback) {
                activeTab = StudioTab.PLAYBACK
            }
        }
    }

    // Flush persistence immediately when app goes to background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.persistNow()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(uiState.isStateLoaded, uiState.preferences.backgroundPlayback) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            uiState.isStateLoaded &&
            uiState.preferences.backgroundPlayback &&
            !askedNotifPerm
        ) {
            askedNotifPerm = true
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Apply Display & Screen flags (Keep Screen On, Max Brightness, Fullscreen)
    LaunchedEffect(
        uiState.preferences.keepScreenOn,
        uiState.preferences.maxBrightness,
        uiState.preferences.fullscreenMode,
        uiState.preferences.stageMode
    ) {
        val window = activity?.window ?: return@LaunchedEffect
        if (uiState.preferences.keepScreenOn || uiState.preferences.stageMode) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        val lp = window.attributes
        lp.screenBrightness = if (uiState.preferences.maxBrightness) 1.0f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        window.attributes = lp

        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (uiState.preferences.fullscreenMode) {
            controller.hide(WindowInsetsCompat.Type.navigationBars())
        } else {
            controller.show(WindowInsetsCompat.Type.navigationBars())
        }
    }

    // Listen for headset unplug (ACTION_AUDIO_BECOMING_NOISY)
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                    viewModel.pauseAllOnUnplug()
                }
            }
        }
        context.registerReceiver(receiver, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = LocalAudioPickerContract()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importAudioFiles(pendingAudioPickChannel, uris)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onMicPermissionResult(pendingMicChannel, granted)
    }

    val exportSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportSettingsToUri(uri)
        }
    }

    val importSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importSettingsFromUri(uri)
        }
    }

    val pickAudioForChannel: (Int) -> Unit = { chId ->
        pendingAudioPickChannel = chId
        audioPickerLauncher.launch(Unit)
    }

    val requestMicForChannel: (Int) -> Unit = { chId ->
        pendingMicChannel = chId
        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    LaunchedEffect(uiState.statusBanner) {
        if (uiState.statusBanner != null) {
            delay(3200)
            viewModel.dismissBanner()
        }
    }

    // Back handling
    BackHandler(enabled = overlay == OverlayScreen.NONE) {
        if (activeTab != StudioTab.MIXER) {
            activeTab = StudioTab.MIXER
        } else if (uiState.preferences.confirmBeforeExit) {
            showExitDialog = true
        } else {
            viewModel.stopBackgroundAndEngine()
            onFinishApp()
        }
    }

    when (overlay) {
        OverlayScreen.ANALYZER -> {
            AnalyzerFullscreenScreen(
                uiState = uiState,
                onSelectMode = viewModel::setAnalyzerMode,
                onBack = { overlay = OverlayScreen.NONE },
                modifier = Modifier
                    .fillMaxSize()
                    .background(StudioColors.ChassisDeep)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            )
            return
        }
        OverlayScreen.EQX_DETAIL -> {
            EqxDetailScreen(
                eqx = uiState.eqx,
                ch1Clip = uiState.channels.getOrNull(0)?.clipped == true,
                ch2Clip = uiState.channels.getOrNull(1)?.clipped == true,
                onBack = { overlay = OverlayScreen.VIRTUAL_RACK },
                onBandChange = viewModel::setEqxBand,
                onLevelChange = viewModel::setEqxLevel,
                onToggleParametric = viewModel::toggleParametricEq,
                onParametricBandChange = viewModel::setParametricBand,
                onReset = viewModel::resetEqx,
                onToggleBypass = viewModel::toggleEqxBypass,
                modifier = Modifier
                    .fillMaxSize()
                    .background(StudioColors.ChassisDeep)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            )
            return
        }
        OverlayScreen.VIRTUAL_RACK -> {
            BackHandler {
                overlay = OverlayScreen.NONE
                if (rackReturnToRear) {
                    activeTab = StudioTab.REAR_PANEL
                    rackReturnToRear = false
                }
            }
            VirtualRackScreen(
                uiState = uiState,
                onBack = {
                    overlay = OverlayScreen.NONE
                    if (rackReturnToRear) {
                        activeTab = StudioTab.REAR_PANEL
                        rackReturnToRear = false
                    }
                },
                onOpenEqxDetail = { overlay = OverlayScreen.EQX_DETAIL },
                onOpenAnalyzer = { overlay = OverlayScreen.ANALYZER },
                onOpenRearPanel = {
                    rackReturnToRear = false
                    overlay = OverlayScreen.NONE
                    activeTab = StudioTab.REAR_PANEL
                },
                onToggleModuleBypass = viewModel::toggleRackModuleBypass,
                onRemoveModule = viewModel::removeRackModule,
                onAddModule = viewModel::addRackModule,
                onUpdateMaster = viewModel::updateMasterProcessor,
                modifier = Modifier
                    .fillMaxSize()
                    .background(StudioColors.ChassisDeep)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            )
            return
        }
        OverlayScreen.NONE -> Unit
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = activeTab == StudioTab.MIXER,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = StudioColors.PanelSurface,
                drawerContentColor = StudioColors.TextPrimary
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "SAFA PRO MIXER",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = StudioColors.BlueElectric
                    )
                    Text(
                        text = "COBALT DSP • STUDIO CONSOLE",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.sp,
                        color = StudioColors.TextSecondary
                    )
                }
                HorizontalDivider(color = StudioColors.PanelBorder)
                val drawerColors = NavigationDrawerItemDefaults.colors(
                    unselectedContainerColor = StudioColors.PanelSurface,
                    unselectedTextColor = StudioColors.TextPrimary,
                    unselectedIconColor = StudioColors.BlueElectric
                )
                NavigationDrawerItem(
                    label = { Text("Virtual Rack (Outboard Gear)") },
                    icon = { Icon(Icons.Default.Equalizer, contentDescription = null) },
                    selected = false,
                    colors = drawerColors,
                    onClick = {
                        scope.launch { drawerState.close() }
                        rackReturnToRear = false
                        overlay = OverlayScreen.VIRTUAL_RACK
                    }
                )
                NavigationDrawerItem(
                    label = { Text("EQX Graphic Equaliser") },
                    icon = { Icon(Icons.Default.Tune, contentDescription = null) },
                    selected = false,
                    colors = drawerColors,
                    onClick = {
                        scope.launch { drawerState.close() }
                        overlay = OverlayScreen.EQX_DETAIL
                    }
                )
                NavigationDrawerItem(
                    label = { Text("Panel Belakang (Patch Bay)") },
                    icon = { Icon(Icons.Default.Cable, contentDescription = null) },
                    selected = false,
                    colors = drawerColors,
                    onClick = {
                        scope.launch { drawerState.close() }
                        activeTab = StudioTab.REAR_PANEL
                    }
                )
                NavigationDrawerItem(
                    label = { Text("Spectrum Analyzer Layar Penuh") },
                    icon = { Icon(Icons.Default.GraphicEq, contentDescription = null) },
                    selected = false,
                    colors = drawerColors,
                    onClick = {
                        scope.launch { drawerState.close() }
                        overlay = OverlayScreen.ANALYZER
                    }
                )
                NavigationDrawerItem(
                    label = { Text("Playback Input") },
                    icon = { Icon(Icons.Default.MusicNote, contentDescription = null) },
                    selected = false,
                    colors = drawerColors,
                    onClick = {
                        scope.launch { drawerState.close() }
                        activeTab = StudioTab.PLAYBACK
                    }
                )
                NavigationDrawerItem(
                    label = { Text("Settings") },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    selected = false,
                    colors = drawerColors,
                    onClick = {
                        scope.launch { drawerState.close() }
                        activeTab = StudioTab.SETTINGS
                    }
                )
            }
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = StudioColors.ChassisDeep,
            contentWindowInsets = WindowInsets.statusBars,
            bottomBar = {
                if (activeTab != StudioTab.SETTINGS) {
                    NavigationBar(
                        containerColor = Color(0xFF0A101D),
                        contentColor = StudioColors.TextPrimary,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        StudioTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = activeTab == tab,
                                onClick = {
                                    activeTab = tab
                                    if (tab == StudioTab.SETTINGS) viewModel.refreshDeviceStatus()
                                },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 8.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = StudioColors.BlueElectric,
                                    selectedTextColor = StudioColors.BlueElectric,
                                    indicatorColor = StudioColors.BluePrimary.copy(alpha = 0.2f),
                                    unselectedIconColor = StudioColors.TextSecondary,
                                    unselectedTextColor = StudioColors.TextSecondary
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnimatedVisibility(visible = uiState.statusBanner != null) {
                    uiState.statusBanner?.let { msg ->
                        Snackbar(
                            containerColor = StudioColors.PanelElevated,
                            contentColor = StudioColors.BlueElectric,
                            action = {
                                TextButton(onClick = viewModel::dismissBanner) {
                                    Text("OK", color = StudioColors.BlueElectric)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(text = msg, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp)
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (activeTab) {
                        StudioTab.MIXER -> MixerConsoleScreen(
                            uiState = uiState,
                            onOpenDrawer = { scope.launch { drawerState.open() } },
                            onOpenSettings = {
                                viewModel.refreshDeviceStatus()
                                activeTab = StudioTab.SETTINGS
                            },
                            onOpenAnalyzer = { overlay = OverlayScreen.ANALYZER },
                            onOpenRack = {
                                rackReturnToRear = false
                                overlay = OverlayScreen.VIRTUAL_RACK
                            },
                            onClearClips = viewModel::clearClips,
                            onGainChange = viewModel::setChannelGain,
                            onHighChange = viewModel::setChannelHigh,
                            onMidChange = viewModel::setChannelMid,
                            onLowChange = viewModel::setChannelLow,
                            onAux1Change = viewModel::setChannelAux1,
                            onAux2Change = viewModel::setChannelAux2,
                            onPanChange = viewModel::setChannelPan,
                            onToggleMute = viewModel::toggleMute,
                            onToggleSolo = viewModel::toggleSolo,
                            onFaderChange = viewModel::setChannelFader,
                            onMasterFaderChange = viewModel::setMasterFader,
                            onSelectInputSource = viewModel::selectChannelInputSource,
                            onPickFileForChannel = pickAudioForChannel,
                            onRequestMicForChannel = requestMicForChannel,
                            onSelectOutputMaster = viewModel::selectOutputMaster,
                            onOutputLevelChange = viewModel::setOutputLevelPercent
                        )

                        StudioTab.PLAYBACK -> PlaybackDecksScreen(
                            uiState = uiState,
                            onTogglePlay = viewModel::togglePlay,
                            onPauseChannel = viewModel::pauseChannel,
                            onStopChannel = viewModel::stopChannel,
                            onPrevTrack = viewModel::prevTrack,
                            onNextTrack = viewModel::nextTrack,
                            onToggleShuffle = viewModel::toggleShuffle,
                            onToggleRepeat = viewModel::toggleRepeat,
                            onSeekChannel = viewModel::seekChannel,
                            onSelectTrack = viewModel::selectTrackInQueue,
                            onPickAudioFiles = pickAudioForChannel,
                            onDeleteTrack = viewModel::removeTrackFromQueue,
                            onOpenVirtualRack = {
                                rackReturnToRear = false
                                overlay = OverlayScreen.VIRTUAL_RACK
                            }
                        )

                        StudioTab.REAR_PANEL -> RearPanelScreen(
                            uiState = uiState,
                            onBack = { activeTab = StudioTab.MIXER },
                            onFlipFront = {
                                rackReturnToRear = true
                                overlay = OverlayScreen.VIRTUAL_RACK
                            },
                            onOpenVirtualRack = {
                                rackReturnToRear = true
                                overlay = OverlayScreen.VIRTUAL_RACK
                            },
                            onTapPort = viewModel::tapPatchPort,
                            onToggleShowCables = viewModel::toggleShowCables,
                            onUnplugAll = viewModel::unplugAllCables
                        )

                        StudioTab.SETTINGS -> SettingsScreen(
                            uiState = uiState,
                            onBack = { activeTab = StudioTab.MIXER },
                            onToggleForceSpeaker = viewModel::toggleForceSpeakerOutput,
                            onRestartEngine = viewModel::restartAudioEngine,
                            onSetMediaVolume = viewModel::setMediaVolume,
                            onSetBooleanPref = viewModel::setBooleanPref,
                            onExportSettings = {
                                exportSettingsLauncher.launch("safa-pro-mixer-settings.json")
                            },
                            onImportSettings = {
                                importSettingsLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onResetAllSettings = viewModel::resetAllSettings,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        )

                        StudioTab.INFO -> InfoScreen(
                            onOpenVirtualRack = {
                                rackReturnToRear = false
                                overlay = OverlayScreen.VIRTUAL_RACK
                            },
                            onOpenRearPanel = { activeTab = StudioTab.REAR_PANEL },
                            onOpenAnalyzer = { overlay = OverlayScreen.ANALYZER },
                            onOpenPlayback = { activeTab = StudioTab.PLAYBACK }
                        )
                    }
                }
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = StudioColors.PanelSurface,
            title = {
                Text(
                    text = stringResource(R.string.btn_exit_confirm_title),
                    color = StudioColors.BlueElectric,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.btn_exit_confirm_body),
                    color = StudioColors.TextSecondary,
                    fontFamily = SpaceGroteskFamily
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    viewModel.stopBackgroundAndEngine()
                    onFinishApp()
                }) {
                    Text("KELUAR", color = StudioColors.CrimsonClip, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("BATAL", color = StudioColors.BlueElectric)
                }
            }
        )
    }
}
