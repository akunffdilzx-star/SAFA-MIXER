package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.StudioColors
import com.example.viewmodel.MixerUiState
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    uiState: MixerUiState,
    onBack: () -> Unit,
    onToggleForceSpeaker: () -> Unit,
    onRestartEngine: () -> Unit,
    onSetMediaVolume: (Int) -> Unit,
    onSetBooleanPref: (String, Boolean) -> Unit,
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
    onResetAllSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = uiState.preferences
    val metrics = uiState.hwMetrics
    var showResetConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioColors.ChassisDeep)
    ) {
        // Header: ← KEMBALI | SETTINGS / SAFA PRO MIXER + Cobalt Blue divider
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0E1B33))
                    .border(1.dp, StudioColors.BlueElectric, RoundedCornerShape(8.dp))
                    .clickable(onClick = onBack)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("settings_back_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = StudioColors.BlueElectric,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "KEMBALI",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = StudioColors.BlueElectric
                )
            }

            Column {
                Text(
                    text = "SETTINGS",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    letterSpacing = 1.5.sp,
                    color = StudioColors.TextPrimary
                )
                Text(
                    text = "SAFA PRO MIXER",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                    color = StudioColors.BlueElectric
                )
            }
        }
        HorizontalDivider(thickness = 2.dp, color = StudioColors.BluePrimary)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (metrics.isPowerSaveMode) {
                WarningBannerCard(
                    "Mode hemat daya HP sedang aktif. Audio bisa patah-patah. Matikan dari panel notifikasi HP saat memakai mixer."
                )
            }
            if (metrics.isBluetoothConnected) {
                WarningBannerCard(
                    "Output Bluetooth terdeteksi. Bluetooth punya delay besar (sekitar 150–300 ms). Untuk live, pakai headset kabel atau USB audio."
                )
            }

            SectionHeader("BACKUP, EXPORT & RESET SETTINGAN")
            SettingsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onExportSettings,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioColors.BluePrimary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("settings_export_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileUpload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "EXPORT",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }

                    OutlinedButton(
                        onClick = onImportSettings,
                        border = BorderStroke(1.2.dp, StudioColors.BlueElectric),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFF0E1B33),
                            contentColor = StudioColors.BlueElectric
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("settings_import_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileDownload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "IMPORT",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }

                Text(
                    text = "Simpan seluruh settingan mixer (Gain, EQ, Fader, EQX 31-Band, Virtual Rack, Kabel Panel Belakang & Preferensi) ke file .json atau muat kembali kapan saja. Settingan juga tersimpan otomatis saat aplikasi ditutup.",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 11.sp,
                    color = StudioColors.TextSecondary,
                    lineHeight = 15.sp
                )

                HorizontalDivider(color = StudioColors.PanelBorder, modifier = Modifier.padding(vertical = 2.dp))

                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    border = BorderStroke(1.2.dp, StudioColors.CrimsonClip),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = StudioColors.CrimsonClip.copy(alpha = 0.14f),
                        contentColor = StudioColors.CrimsonClip
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("settings_reset_all_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "RESET ALL SETTINGAN",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.6.sp
                    )
                }
            }

            SectionHeader("BLUETOOTH")
            SettingsCard {
                KeyValueRow(
                    "Perangkat",
                    if (metrics.isBluetoothConnected) "TERSAMBUNG" else "TIDAK TERSAMBUNG",
                    valueColor = if (metrics.isBluetoothConnected) StudioColors.EmeraldSignal else StudioColors.TextSecondary
                )
                KeyValueRow("Nama", metrics.bluetoothDeviceName ?: "-")
                KeyValueRow(
                    "Suara mixer keluar ke Bluetooth",
                    if (metrics.isBluetoothConnected && !uiState.forceSpeakerOutput) "YA" else "TIDAK",
                    valueColor = if (metrics.isBluetoothConnected && !uiState.forceSpeakerOutput) StudioColors.EmeraldSignal else StudioColors.TextSecondary
                )

                Spacer(modifier = Modifier.height(6.dp))
                CobaltActionButton(
                    text = if (uiState.forceSpeakerOutput) "KEMBALI KE ROUTING SISTEM" else "PINDAH KE SPEAKER HP",
                    onClick = onToggleForceSpeaker,
                    testTag = "settings_speaker_route_btn"
                )
                CobaltActionButton(
                    text = "BUKA PENGATURAN BLUETOOTH HP",
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    },
                    testTag = "settings_open_bt_btn"
                )
                Text(
                    text = "Sambungkan speaker / headset lewat pengaturan HP, lalu kembali ke sini. Bluetooth punya jeda suara: cocok untuk memutar musik, kurang cocok untuk mic atau instrumen live.",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 11.sp,
                    color = StudioColors.TextSecondary,
                    lineHeight = 15.sp
                )
            }

            SectionHeader("AUDIO ENGINE")
            SettingsCard {
                KeyValueRow(
                    "Status engine",
                    if (uiState.isEngineRunning) "AKTIF" else "STANDBY",
                    valueColor = if (uiState.isEngineRunning) StudioColors.EmeraldSignal else StudioColors.CrimsonClip
                )
                KeyValueRow("Sample rate HP", "${metrics.sampleRateHz} Hz")
                KeyValueRow("Burst bawaan HP", "${metrics.burstFrames} frame")
                KeyValueRow("Perkiraan buffer (2 burst)", "${"%.1f".format(metrics.estimatedLatencyMs).replace('.', ',')} ms")

                HorizontalDivider(color = StudioColors.PanelBorder, modifier = Modifier.padding(vertical = 4.dp))
                Text("OUTPUT TERSAMBUNG", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = StudioColors.TextMuted)
                if (uiState.outputDevices.isEmpty()) {
                    Text("• Speaker HP", fontFamily = SpaceGroteskFamily, fontSize = 12.sp, color = StudioColors.TextPrimary)
                } else {
                    uiState.outputDevices.distinctBy { it.typeLabel to it.name }.forEach { dev ->
                        val label = if (dev.name != dev.typeLabel) "• ${dev.typeLabel} (${dev.name})" else "• ${dev.typeLabel}"
                        Text(label, fontFamily = SpaceGroteskFamily, fontSize = 12.sp, color = StudioColors.TextPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                CobaltActionButton(
                    text = "RESTART ENGINE",
                    onClick = onRestartEngine,
                    testTag = "settings_restart_engine"
                )
                Text(
                    text = "Pakai jika suara patah-patah atau hilang setelah ganti headset / Bluetooth.",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 11.sp,
                    color = StudioColors.TextSecondary
                )
            }

            SectionHeader("VOLUME MEDIA HP")
            SettingsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Volume Media Sistem", fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = StudioColors.TextPrimary)
                    Text("${uiState.mediaVolume} / ${uiState.mediaMaxVolume}", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = StudioColors.BlueElectric)
                }
                Slider(
                    value = uiState.mediaVolume.toFloat() / uiState.mediaMaxVolume.toFloat(),
                    onValueChange = { onSetMediaVolume((it * uiState.mediaMaxVolume).roundToInt()) },
                    colors = SliderDefaults.colors(
                        thumbColor = StudioColors.BlueElectric,
                        activeTrackColor = StudioColors.BluePrimary,
                        inactiveTrackColor = StudioColors.TrackWell
                    )
                )
            }

            SectionHeader("PLAYBACK & LATAR BELAKANG")
            SettingsCard {
                SettingSwitchRow(
                    title = "Berjalan di latar belakang",
                    desc = "Audio mixer dan playback tetap berjalan lewat layanan latar belakang saat aplikasi diminimalkan atau layar HP mati.",
                    checked = prefs.backgroundPlayback,
                    onCheckedChange = { onSetBooleanPref("background_playback", it) }
                )
                SettingSwitchRow(
                    title = "Sinkron CH 1 + CH 2",
                    desc = "Satu lagu dari deck CH 1 diputar di kedua channel. Untuk stereo: putar PAN CH 1 penuh ke L dan PAN CH 2 penuh ke R. Turunkan fader dulu sebelum menyalakan.",
                    checked = prefs.syncCh1Ch2,
                    onCheckedChange = { onSetBooleanPref("sync_ch1_ch2", it) }
                )
                SettingSwitchRow(
                    title = "Ulangi lagu CH 1",
                    desc = "Lagu di Playback CH 1 diputar lagi dari awal setelah selesai.",
                    checked = prefs.repeatCh1,
                    onCheckedChange = { onSetBooleanPref("repeat_ch1", it) }
                )
                SettingSwitchRow(
                    title = "Ulangi lagu CH 2",
                    desc = "Lagu di Playback CH 2 diputar lagi dari awal setelah selesai.",
                    checked = prefs.repeatCh2,
                    onCheckedChange = { onSetBooleanPref("repeat_ch2", it) }
                )
                SettingSwitchRow(
                    title = "Pause saat headset dicabut",
                    desc = "Lagu otomatis di-pause bila headset / Bluetooth terputus, supaya suara tidak tiba-tiba keluar keras dari speaker HP.",
                    checked = prefs.pauseOnHeadsetUnplug,
                    onCheckedChange = { onSetBooleanPref("pause_unplug", it) }
                )
            }

            SectionHeader("TAMPILAN & LAYAR")
            SettingsCard {
                SettingSwitchRow(
                    title = "Layar tetap menyala",
                    desc = "Layar tidak mati sendiri selama aplikasi dibuka. Cocok untuk live, tetapi lebih boros baterai.",
                    checked = prefs.keepScreenOn,
                    onCheckedChange = { onSetBooleanPref("keep_screen_on", it) }
                )
                SettingSwitchRow(
                    title = "Kecerahan maksimal",
                    desc = "Layar dibuat paling terang selama aplikasi dibuka. Berguna di panggung outdoor yang silau.",
                    checked = prefs.maxBrightness,
                    onCheckedChange = { onSetBooleanPref("max_brightness", it) }
                )
                SettingSwitchRow(
                    title = "Layar penuh",
                    desc = "Sembunyikan tombol navigasi HP. Geser dari bawah untuk memunculkannya sebentar.",
                    checked = prefs.fullscreenMode,
                    onCheckedChange = { onSetBooleanPref("fullscreen", it) }
                )
                SettingSwitchRow(
                    title = "Buka langsung di Playback",
                    desc = "Saat aplikasi dibuka, langsung tampil halaman Playback (bukan Mixer).",
                    checked = prefs.openOnPlayback,
                    onCheckedChange = { onSetBooleanPref("open_playback", it) }
                )
                SettingSwitchRow(
                    title = "Konfirmasi sebelum keluar",
                    desc = "Tombol kembali HP menampilkan pertanyaan dulu, supaya aplikasi tidak tertutup tidak sengaja saat live.",
                    checked = prefs.confirmBeforeExit,
                    onCheckedChange = { onSetBooleanPref("confirm_exit", it) }
                )
            }

            SectionHeader("MODE PANGGUNG")
            SettingsCard {
                SettingSwitchRow(
                    title = "Mode Panggung (Stage Lock)",
                    desc = "Aktifkan tampilan kontras tinggi dan jaga layar tetap aktif saat tampil live.",
                    checked = prefs.stageMode,
                    onCheckedChange = { onSetBooleanPref("stage_mode", it) }
                )
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = StudioColors.PanelSurface,
            title = {
                Text(
                    text = "Reset Semua Settingan?",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    color = StudioColors.CrimsonClip
                )
            },
            text = {
                Text(
                    text = "Semua pengaturan mixer (Gain, EQ, Fader, EQX 31-Band, Virtual Rack, Kabel Panel Belakang, dan Preferensi) akan dikembalikan ke pengaturan awal.",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 12.sp,
                    color = StudioColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetAllSettings()
                    }
                ) {
                    Text("RESET SEMUA", color = StudioColors.CrimsonClip, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("BATAL", color = StudioColors.BlueElectric)
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(14.dp)
                .background(StudioColors.BlueElectric)
        )
        Text(
            text = title,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.sp,
            letterSpacing = 1.4.sp,
            color = StudioColors.TextSecondary
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioColors.PanelSurface)
            .border(1.dp, StudioColors.PanelBorder, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        content()
    }
}

@Composable
private fun WarningBannerCard(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0C182D))
            .border(1.dp, StudioColors.BlueElectric, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = null,
            tint = StudioColors.BlueElectric,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = text,
            fontFamily = SpaceGroteskFamily,
            fontSize = 12.sp,
            color = StudioColors.TextPrimary,
            lineHeight = 16.sp
        )
    }
}

@Composable
private fun KeyValueRow(label: String, value: String, valueColor: Color = StudioColors.TextPrimary) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontFamily = SpaceGroteskFamily, fontSize = 12.sp, color = StudioColors.TextSecondary)
        Text(text = value, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = valueColor)
    }
}

@Composable
private fun CobaltActionButton(text: String, onClick: () -> Unit, testTag: String) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = StudioColors.BluePrimary,
            contentColor = Color.White
        ),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .testTag(testTag)
    ) {
        Text(
            text = text,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    desc: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = StudioColors.TextPrimary
            )
            Text(
                text = desc,
                fontFamily = SpaceGroteskFamily,
                fontSize = 11.sp,
                color = StudioColors.TextSecondary,
                lineHeight = 15.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = StudioColors.BluePrimary,
                uncheckedThumbColor = StudioColors.TextSecondary,
                uncheckedTrackColor = StudioColors.PanelElevated
            )
        )
    }
}
