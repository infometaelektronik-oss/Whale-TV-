package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ControlPreferencesStore
import com.example.data.DiagnosticsSnapshotManager
import com.example.data.adb.AdbClient
import com.example.model.DiscoveredAdbDevice
import com.example.model.SavedTvDevice
import com.example.ui.components.TvFocusableButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.theme.TvAmberWarning
import com.example.ui.theme.TvCardBg
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldSuccess
import com.example.ui.theme.TvFocusBorder
import com.example.ui.theme.TvPurpleAccent
import com.example.ui.theme.TvRoseError
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvUnfocusedBorder
import kotlinx.coroutines.launch

data class AdbQuickAction(
    val title: String,
    val description: String,
    val command: String,
    val icon: ImageVector,
    val tag: String
)

private fun queryFileDisplayName(context: Context, uri: Uri): String {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                c.getString(0)?.takeIf { it.isNotBlank() }
            } else null
        }
    } catch (_: Exception) {
        null
    } ?: "package_${System.currentTimeMillis()}.apk"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdbRemoteScreen(
    currentIp: String,
    currentPort: String,
    isExecuting: Boolean,
    consoleOutput: String,
    lastSuccess: Boolean?,
    savedDevices: List<SavedTvDevice>,
    discoveredDevices: List<DiscoveredAdbDevice>,
    isScanningLan: Boolean,
    onIpChange: (String) -> Unit,
    onPortChange: (String) -> Unit,
    onAutoDetectIp: () -> Unit,
    onSelectSavedDevice: (SavedTvDevice) -> Unit,
    onSaveDeviceProfile: (name: String, ip: String, port: String) -> Unit,
    onRemoveSavedDevice: (String) -> Unit,
    onScanLanDevices: () -> Unit,
    onTestConnection: () -> Unit,
    onExecuteCommand: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val adbClient = remember { AdbClient(context) }

    var customCommand by remember { mutableStateOf("") }
    var confirmActionTag by remember { mutableStateOf<String?>(null) }
    var deviceNameInput by remember { mutableStateOf("") }

    // Makrolar ve favoriler
    var favoriteMacroIds by remember { mutableStateOf(ControlPreferencesStore.loadFavoriteMacroIds(context)) }
    var selectedMacroCategory by remember { mutableStateOf<String?>(null) }
    val allMacros = remember(favoriteMacroIds) { DiagnosticsSnapshotManager.getBuiltInMacros(favoriteMacroIds) }
    val macroCategories = remember(allMacros) { listOf("Tümü") + allMacros.map { it.category }.distinct() }
    val visibleMacros = remember(allMacros, selectedMacroCategory) {
        if (selectedMacroCategory == null || selectedMacroCategory == "Tümü") allMacros
        else allMacros.filter { it.category == selectedMacroCategory }
    }

    // APK Kurulum / Yedekleme / Ekran Görüntüsü durumu
    var packageToBackup by remember { mutableStateOf("com.aistudio.whalecontrol.sqtv") }
    var isTransferring by remember { mutableStateOf(false) }
    var transferStatus by remember { mutableStateOf<String?>(null) }
    var transferSuccess by remember { mutableStateOf(true) }

    val saveConsoleLogLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    os.write(consoleOutput.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "Konsol çıktısı dosyaya kaydedildi.", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Kayıt hatası: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val pickApkToInstallLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && !isTransferring) {
            isTransferring = true
            transferStatus = "Seçilen APK okunuyor..."
            scope.launch {
                val p = currentPort.toIntOrNull() ?: 5555
                val fileName = queryFileDisplayName(context, uri)
                val res = adbClient.pushFileAndInstallApk(
                    host = currentIp,
                    port = p,
                    apkFileName = fileName,
                    inputStreamProvider = { context.contentResolver.openInputStream(uri) },
                    onProgress = { progressMsg -> transferStatus = progressMsg }
                )
                isTransferring = false
                transferSuccess = res.isSuccess
                transferStatus = if (res.isSuccess) res.output else (res.errorMessage ?: "APK yüklenemedi")
            }
        }
    }

    val saveBackupApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri ->
        if (uri != null && !isTransferring) {
            isTransferring = true
            transferStatus = "TV'den APK çekiliyor..."
            scope.launch {
                val p = currentPort.toIntOrNull() ?: 5555
                val res = try {
                    val os = context.contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException("Hedef dosya akışı açılamadı.")
                    os.use { stream ->
                        adbClient.backupAppApk(
                            host = currentIp,
                            port = p,
                            packageName = packageToBackup,
                            outputStream = stream,
                            onProgress = { progressMsg -> transferStatus = progressMsg }
                        )
                    }
                } catch (e: Exception) {
                    AdbClient.AdbExecutionResult(false, "", "Yedekleme Hatası: ${e.message}")
                }
                isTransferring = false
                transferSuccess = res.isSuccess
                transferStatus = if (res.isSuccess) res.output else (res.errorMessage ?: "APK yedeklenemedi")
            }
        }
    }

    val saveScreenshotLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null && !isTransferring) {
            isTransferring = true
            transferStatus = "TV ekran görüntüsü alınıyor..."
            scope.launch {
                val p = currentPort.toIntOrNull() ?: 5555
                val res = try {
                    val os = context.contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException("PNG dosyası açılamadı.")
                    os.use { stream ->
                        adbClient.captureScreenshot(
                            host = currentIp,
                            port = p,
                            outputStream = stream,
                            onProgress = { progressMsg -> transferStatus = progressMsg }
                        )
                    }
                } catch (e: Exception) {
                    AdbClient.AdbExecutionResult(false, "", "Ekran Görüntüsü Hatası: ${e.message}")
                }
                isTransferring = false
                transferSuccess = res.isSuccess
                transferStatus = if (res.isSuccess) res.output else (res.errorMessage ?: "Ekran görüntüsü alınamadı")
            }
        }
    }

    val quickActions = listOf(
        AdbQuickAction(
            title = "Cihaz Sahibi (Device Owner) Ata",
            description = "Whale OS üzerinde tam sistem yönetimi ve arka plan izin ayrıcalığı kazandırır.",
            command = "dpm set-device-owner com.aistudio.whalecontrol.sqtv/.TvAdminReceiver",
            icon = Icons.Default.AdminPanelSettings,
            tag = "adb_action_device_owner"
        ),
        AdbQuickAction(
            title = "WRITE_SECURE_SETTINGS İznini Ver",
            description = "Animasyonları, sistem parametrelerini ve gizli global ayarları doğrudan değiştirmeyi açar.",
            command = "pm grant com.aistudio.whalecontrol.sqtv android.permission.WRITE_SECURE_SETTINGS",
            icon = Icons.Default.Security,
            tag = "adb_action_secure_settings"
        ),
        AdbQuickAction(
            title = "DUMP ve Sistem İnceleme İznini Ver",
            description = "Donanım, ekran ve sistem servislerinin tam dökümünü alma yetkisi sağlar.",
            command = "pm grant com.aistudio.whalecontrol.sqtv android.permission.DUMP",
            icon = Icons.Default.CheckCircle,
            tag = "adb_action_dump"
        ),
        AdbQuickAction(
            title = "CVTE / Whale OS Fabrika Modunu Güvenle Kapat",
            description = "Açık kalmış Factory Mode ve servis OSD katmanını verileri sıfırlamadan güvenle kapatır.",
            command = "am force-stop com.cvte.tv.hkcfac ; am force-stop com.mediatek.engineermode ; am force-stop com.mstar.tv.setting ; setprop persist.sys.factory.mode 0 ; setprop vendor.mtk.factory.disable.input 0 ; input keyevent 4 ; am start -a android.intent.action.MAIN -c android.intent.category.HOME",
            icon = Icons.Default.Close,
            tag = "adb_action_exit_factory"
        ),
        AdbQuickAction(
            title = "Geliştirici Seçeneklerini Kalıcı Aç",
            description = "Ayarlar menüsünde derleme numarasına tıklamadan geliştirici modunu aktif eder.",
            command = "settings put global development_settings_enabled 1",
            icon = Icons.Default.Terminal,
            tag = "adb_action_dev_options"
        ),
        AdbQuickAction(
            title = "TV Arayüzünü Hızlandır (0.5x Animasyon)",
            description = "Pencere, geçiş ve animatör sürelerini yarıya indirerek 1 GB RAM'li TV'yi seri hale getirir.",
            command = "settings put global window_animation_scale 0.5 && settings put global transition_animation_scale 0.5 && settings put global animator_duration_scale 0.5",
            icon = Icons.Default.Speed,
            tag = "adb_action_speedup"
        ),
        AdbQuickAction(
            title = "Arka Plan Süreç Sınırı (2 İşlem)",
            description = "Düşük RAM donanımında arka plan şişmesini engeller.",
            command = "settings put global background_process_limit 2",
            icon = Icons.Default.Speed,
            tag = "adb_action_bg_limit"
        ),
        AdbQuickAction(
            title = "Televizyonu Yeniden Başlat (Reboot)",
            description = "Televizyonun Android alt sistemini temiz şekilde yeniden başlatır (Çift onay gerektirir).",
            command = "reboot",
            icon = Icons.Default.Refresh,
            tag = "adb_action_reboot"
        )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Başlık
        item {
            TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                Column(modifier = Modifier.padding(18.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Terminal,
                                contentDescription = "ADB Terminal",
                                tint = TvCyanPrimary,
                                modifier = Modifier.size(28.dp).padding(end = 8.dp)
                            )
                            Text(
                                text = "Ağ ADB, Çoklu Cihaz (TV + TV Box) & APK Merkezi",
                                color = TvTextPrimary,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (isExecuting || isScanningLan || isTransferring) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = TvCyanPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isScanningLan) "Ağ Taranıyor..." else "ADB İşlemi Sürüyor...",
                                    color = TvCyanPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Aynı Wi-Fi/Ethernet ağındaki Senna TV ve Android TV Box cihazlarınızı otomatik tarayıp kaydedin; tek dokunuşla bağlanın, makroları çalıştırın veya APK kurup yedekleyin.",
                        color = TvTextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Kayıtlı Hedef Cihazlar & Otomatik LAN Tarama
        item {
            TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Devices,
                                contentDescription = null,
                                tint = TvCyanPrimary,
                                modifier = Modifier.size(22.dp).padding(end = 8.dp)
                            )
                            Text(
                                text = "Kayıtlı TV / Box Profilleri (${savedDevices.size})",
                                color = TvTextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            TvFocusableButton(
                                text = if (isScanningLan) "Ağ Taranıyor..." else "Ağdaki TV'leri Otomatik Tara (5555)",
                                onClick = onScanLanDevices,
                                containerColor = TvPurpleAccent,
                                isHighlighted = true,
                                enabled = !isScanningLan,
                                testTag = "btn_scan_lan_adb"
                            )
                            TvFocusableButton(
                                text = "Bağlantıyı Test Et",
                                onClick = onTestConnection,
                                containerColor = TvEmeraldSuccess,
                                enabled = !isExecuting,
                                testTag = "btn_test_adb_conn"
                            )
                        }
                    }

                    // Kayıtlı cihaz chipleri
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        savedDevices.forEach { dev ->
                            val isActive = dev.ip == currentIp && dev.port.toString() == currentPort
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                TvFocusableButton(
                                    text = "${dev.name} (${dev.ip}:${dev.port})",
                                    onClick = { onSelectSavedDevice(dev) },
                                    isHighlighted = isActive,
                                    testTag = "btn_saved_dev_${dev.id}"
                                )
                                if (dev.id != "default_loopback") {
                                    TvFocusableButton(
                                        text = "Sil",
                                        onClick = { onRemoveSavedDevice(dev.id) },
                                        containerColor = TvRoseError,
                                        testTag = "btn_del_dev_${dev.id}"
                                    )
                                }
                            }
                        }
                    }

                    // Ağda otomatik bulunan cihazlar
                    if (discoveredDevices.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(TvSurface, RoundedCornerShape(8.dp))
                                .border(1.dp, TvEmeraldSuccess.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Ağda Tespit Edilen Açık ADB Cihazları (${discoveredDevices.size}):",
                                color = TvEmeraldSuccess,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                discoveredDevices.forEach { found ->
                                    TvFocusableButton(
                                        text = "Seç & Kaydet: ${found.hostLabel}",
                                        onClick = {
                                            onSaveDeviceProfile(found.hostLabel, found.ip, found.port.toString())
                                        },
                                        containerColor = TvEmeraldSuccess,
                                        isHighlighted = true,
                                        testTag = "btn_found_dev_${found.ip}"
                                    )
                                }
                            }
                        }
                    }

                    // Manuel IP/Port & Yeni Cihaz Kaydetme
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = deviceNameInput,
                            onValueChange = { deviceNameInput = it },
                            label = { Text("Cihaz Adı (örn. Salon Senna TV / TV Box)") },
                            modifier = Modifier.widthIn(min = 210.dp, max = 300.dp).testTag("input_adb_device_name"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TvCyanPrimary,
                                unfocusedBorderColor = TvUnfocusedBorder,
                                focusedTextColor = TvTextPrimary,
                                unfocusedTextColor = TvTextPrimary
                            ),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = currentIp,
                            onValueChange = onIpChange,
                            label = { Text("TV IP Adresi") },
                            modifier = Modifier.widthIn(min = 170.dp, max = 230.dp).testTag("input_adb_ip"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TvCyanPrimary,
                                unfocusedBorderColor = TvUnfocusedBorder,
                                focusedTextColor = TvTextPrimary,
                                unfocusedTextColor = TvTextPrimary
                            ),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = currentPort,
                            onValueChange = onPortChange,
                            label = { Text("Port") },
                            modifier = Modifier.width(96.dp).testTag("input_adb_port"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TvCyanPrimary,
                                unfocusedBorderColor = TvUnfocusedBorder,
                                focusedTextColor = TvTextPrimary,
                                unfocusedTextColor = TvTextPrimary
                            ),
                            singleLine = true
                        )
                        TvFocusableButton(
                            text = "Profili Kaydet",
                            onClick = {
                                onSaveDeviceProfile(deviceNameInput, currentIp, currentPort)
                                deviceNameInput = ""
                                Toast.makeText(context, "Cihaz kaydedildi ($currentIp:$currentPort)", Toast.LENGTH_SHORT).show()
                            },
                            containerColor = TvEmeraldSuccess,
                            testTag = "btn_save_device_profile"
                        )
                        TvFocusableButton(
                            text = "Yerel IP Bul",
                            onClick = onAutoDetectIp,
                            testTag = "btn_auto_detect_ip"
                        )
                    }
                }
            }
        }

        // APK Kurulum, Yedekleme ve Ekran Görüntüsü (ADB SYNC)
        item {
            TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.InstallMobile,
                            contentDescription = null,
                            tint = TvAmberWarning,
                            modifier = Modifier.size(22.dp).padding(end = 8.dp)
                        )
                        Text(
                            text = "APK Kurulum, Uygulama Yedekleme & Ekran Görüntüsü (ADB SYNC)",
                            color = TvTextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "Depolama izni gerektirmeden Android dosya seçici ile TV'ye APK yükleyin, TV'deki kurulu uygulamanın APK'sını çekip yedekleyin veya canlı TV ekran görüntüsü alın.",
                        color = TvTextSecondary,
                        fontSize = 12.sp
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TvFocusableButton(
                            text = "TV'ye APK Seç & Kur",
                            onClick = {
                                pickApkToInstallLauncher.launch(
                                    arrayOf("application/vnd.android.package-archive", "application/octet-stream", "*/*")
                                )
                            },
                            containerColor = TvCyanPrimary,
                            isHighlighted = true,
                            enabled = !isTransferring,
                            testTag = "btn_adb_install_apk"
                        )

                        TvFocusableButton(
                            text = "TV Ekran Görüntüsü Al (.png)",
                            onClick = {
                                saveScreenshotLauncher.launch("whale_tv_ekran_${System.currentTimeMillis()}.png")
                            },
                            containerColor = TvPurpleAccent,
                            enabled = !isTransferring,
                            testTag = "btn_adb_screenshot"
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = packageToBackup,
                            onValueChange = { packageToBackup = it },
                            label = { Text("Yedeklenecek Paket Adı (pm path)") },
                            modifier = Modifier.widthIn(min = 240.dp, max = 420.dp).testTag("input_backup_pkg"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TvCyanPrimary,
                                unfocusedBorderColor = TvUnfocusedBorder,
                                focusedTextColor = TvTextPrimary,
                                unfocusedTextColor = TvTextPrimary
                            ),
                            singleLine = true
                        )
                        TvFocusableButton(
                            text = "APK'yı TV'den Çek & Yedekle",
                            onClick = {
                                val clean = packageToBackup.trim().ifEmpty { "app" }
                                saveBackupApkLauncher.launch("${clean}_backup.apk")
                            },
                            containerColor = TvEmeraldSuccess,
                            enabled = !isTransferring && packageToBackup.isNotBlank(),
                            testTag = "btn_adb_backup_apk"
                        )
                    }

                    if (transferStatus != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (transferSuccess) TvEmeraldSuccess.copy(alpha = 0.14f) else TvRoseError.copy(alpha = 0.14f),
                                    RoundedCornerShape(8.dp)
                                )
                                .border(
                                    1.dp,
                                    if (transferSuccess) TvEmeraldSuccess else TvRoseError,
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(12.dp)
                        ) {
                            Text(
                                text = transferStatus ?: "",
                                color = if (transferSuccess) TvEmeraldSuccess else TvRoseError,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }

        // Hazır Komut Kütüphanesi & Favori Makrolar
        item {
            TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Radar,
                            contentDescription = null,
                            tint = TvEmeraldSuccess,
                            modifier = Modifier.size(22.dp).padding(end = 8.dp)
                        )
                        Text(
                            text = "Hazır Komut Kütüphanesi & Favori Makrolar",
                            color = TvTextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        macroCategories.forEach { cat ->
                            val selected = (selectedMacroCategory == null && cat == "Tümü") || selectedMacroCategory == cat
                            TvFocusableButton(
                                text = cat,
                                onClick = { selectedMacroCategory = if (cat == "Tümü") null else cat },
                                isHighlighted = selected
                            )
                        }
                    }

                    visibleMacros.forEach { macro ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(TvSurface, RoundedCornerShape(8.dp))
                                .border(
                                    1.dp,
                                    if (macro.isFavorite) TvAmberWarning.copy(alpha = 0.6f) else TvUnfocusedBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(12.dp)
                        ) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (macro.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = null,
                                            tint = if (macro.isFavorite) TvAmberWarning else TvTextMuted,
                                            modifier = Modifier.size(16.dp).padding(end = 4.dp)
                                        )
                                        Text(
                                            text = macro.title,
                                            color = TvTextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = macro.description,
                                        color = TvTextSecondary,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "$ ${macro.command}",
                                        color = TvCyanPrimary,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TvFocusableButton(
                                        text = "Çalıştır",
                                        onClick = { onExecuteCommand(macro.command) },
                                        isHighlighted = true,
                                        enabled = !isExecuting,
                                        testTag = "btn_run_${macro.id}"
                                    )
                                    TvFocusableButton(
                                        text = "Kopyala",
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText(macro.title, macro.command))
                                            Toast.makeText(context, "Komut panoya kopyalandı", Toast.LENGTH_SHORT).show()
                                        },
                                        containerColor = TvCardBg
                                    )
                                    TvFocusableButton(
                                        text = if (macro.isFavorite) "Favoriden Çıkar" else "Favori",
                                        onClick = {
                                            favoriteMacroIds = ControlPreferencesStore.toggleFavoriteMacro(context, macro.id)
                                        },
                                        containerColor = if (macro.isFavorite) TvAmberWarning else TvCardBg,
                                        testTag = "btn_fav_${macro.id}"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Hızlı ADB Aksiyonları Başlığı
        item {
            Text(
                text = "Hızlı Yetkilendirme ve Sistem Aksiyonları (Tek Tıkla Uygula)",
                color = TvTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // Quick Action Cards (Tek odak - single-focus clickable)
        items(quickActions, key = { it.tag }) { action ->
            val interactionSource = remember { MutableInteractionSource() }
            val isFocused by interactionSource.collectIsFocusedAsState()
            val requiresConfirm = action.tag == "adb_action_reboot"
            val isConfirmArmed = requiresConfirm && confirmActionTag == action.tag

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag(action.tag)
                    .background(
                        if (isFocused) TvSurface else TvCardBg,
                        RoundedCornerShape(12.dp)
                    )
                    .border(
                        width = if (isFocused) 2.dp else 1.dp,
                        color = if (isConfirmArmed) TvRoseError else if (isFocused) TvFocusBorder else TvUnfocusedBorder,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = TvCyanPrimary),
                        enabled = !isExecuting
                    ) {
                        if (requiresConfirm && confirmActionTag != action.tag) {
                            confirmActionTag = action.tag
                        } else {
                            confirmActionTag = null
                            onExecuteCommand(action.command)
                        }
                    }
                    .padding(16.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(TvCyanPrimary.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                .border(1.dp, TvCyanPrimary.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = action.title,
                                tint = TvCyanPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column {
                            Text(
                                text = action.title,
                                color = TvTextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isConfirmArmed) "Dikkat: TV yeniden başlatılacak! Onaylamak için tekrar OK tuşuna basın." else action.description,
                                color = if (isConfirmArmed) TvRoseError else TvTextSecondary,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$ ${action.command}",
                                color = TvCyanPrimary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    val pillBg = when {
                        isConfirmArmed -> TvRoseError
                        isFocused -> TvCyanPrimary
                        else -> TvSurface
                    }
                    val pillText = when {
                        isConfirmArmed -> "ONAYLA (REBOOT)"
                        isFocused -> "ÇALIŞTIR (OK)"
                        else -> "Uygula"
                    }

                    Box(
                        modifier = Modifier
                            .background(pillBg, RoundedCornerShape(8.dp))
                            .border(
                                1.dp,
                                if (isFocused || isConfirmArmed) Color.White else TvCyanPrimary,
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = pillText,
                            color = if (isFocused || isConfirmArmed) Color(0xFF090D16) else TvCyanPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Serbest Shell Komutu Girişi
        item {
            TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Özel ADB Shell Komutu",
                        color = TvTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = customCommand,
                            onValueChange = { customCommand = it },
                            placeholder = { Text("örn. pm list packages | getprop | dumpsys tv_input") },
                            modifier = Modifier.widthIn(min = 240.dp, max = 540.dp).testTag("input_custom_adb_cmd"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TvCyanPrimary,
                                unfocusedBorderColor = TvUnfocusedBorder,
                                focusedTextColor = TvTextPrimary,
                                unfocusedTextColor = TvTextPrimary
                            ),
                            singleLine = true
                        )

                        TvFocusableButton(
                            text = "Gönder",
                            onClick = {
                                if (customCommand.isNotBlank()) {
                                    onExecuteCommand(customCommand)
                                }
                            },
                            enabled = !isExecuting && customCommand.isNotBlank(),
                            testTag = "btn_send_custom_adb"
                        )
                    }
                }
            }
        }

        // Terminal Konsol Çıktısı + Kopyala
        item {
            TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                Column(modifier = Modifier.padding(18.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "ADB Konsol Çıktı Terminali",
                            color = TvTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TvFocusableButton(
                                text = "Çıktıyı Kopyala",
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Whale ADB Output", consoleOutput))
                                    Toast.makeText(context, "Konsol çıktısı panoya kopyalandı", Toast.LENGTH_SHORT).show()
                                },
                                testTag = "btn_copy_adb_output"
                            )
                            TvFocusableButton(
                                text = "Çıktıyı Kaydet (.txt)",
                                onClick = {
                                    saveConsoleLogLauncher.launch("whale_adb_cikti_${System.currentTimeMillis()}.txt")
                                },
                                containerColor = TvEmeraldSuccess,
                                testTag = "btn_save_adb_output"
                            )
                            if (lastSuccess != null) {
                                val badgeColor = if (lastSuccess) TvEmeraldSuccess else TvRoseError
                                val badgeText = if (lastSuccess) "SON İŞLEM: BAŞARILI" else "SON İŞLEM: HATA"
                                Box(
                                    modifier = Modifier
                                        .background(badgeColor.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                        .border(1.dp, badgeColor, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = badgeText,
                                        color = badgeColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF070B12), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = consoleOutput,
                            color = Color(0xFF64D2FF),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}
