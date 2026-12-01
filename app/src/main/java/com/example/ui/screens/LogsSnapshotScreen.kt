package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ControlPreferencesStore
import com.example.data.DiagnosticsSnapshotManager
import com.example.data.adb.AdbClient
import com.example.model.SettingsSnapshot
import com.example.ui.components.TvFocusableButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.theme.TvAmberWarning
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldSuccess
import com.example.ui.theme.TvPurpleAccent
import com.example.ui.theme.TvRoseError
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvUnfocusedBorder
import kotlinx.coroutines.launch

private enum class DiagModuleTab {
    LOGS,
    SNAPSHOTS
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogsSnapshotScreen(
    adbIp: String,
    adbPort: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val adbClient = remember { AdbClient(context) }

    var activeTab by remember { mutableStateOf(DiagModuleTab.LOGS) }

    // Logcat / Dmesg durumu
    var isDmesg by remember { mutableStateOf(false) }
    var priority by remember { mutableStateOf("W") }
    var keyword by remember { mutableStateOf("") }
    var logLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var isFetchingLogs by remember { mutableStateOf(false) }
    var logError by remember { mutableStateOf<String?>(null) }

    // Snapshot durumu
    var snapshots by remember { mutableStateOf(ControlPreferencesStore.loadSnapshots(context)) }
    var snapshotName by remember { mutableStateOf("") }
    var isSnapBusy by remember { mutableStateOf(false) }
    var snapMessage by remember { mutableStateOf<String?>(null) }
    var snapSuccess by remember { mutableStateOf(true) }
    var confirmRestoreSnap by remember { mutableStateOf<SettingsSnapshot?>(null) }

    // SAF Log dışa aktarma (.txt)
    val exportLogsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    os.write(logLines.joinToString("\n").toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "Log dosyası kaydedildi (${logLines.size} satır).", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Dışa aktarma hatası: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun refreshLogs() {
        isFetchingLogs = true
        logError = null
        scope.launch {
            val p = adbPort.toIntOrNull() ?: 5555
            val res = DiagnosticsSnapshotManager.fetchLiveLogs(
                adbClient = adbClient,
                ip = adbIp,
                port = p,
                isDmesg = isDmesg,
                minPriority = priority,
                keyword = keyword
            )
            isFetchingLogs = false
            if (res.isSuccess) {
                logLines = res.getOrDefault(emptyList())
            } else {
                logError = res.exceptionOrNull()?.message
            }
        }
    }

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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.BugReport,
                                    contentDescription = "Logcat ve Yedekleme",
                                    tint = TvCyanPrimary,
                                    modifier = Modifier.size(26.dp).padding(end = 8.dp)
                                )
                                Text(
                                    text = "Canlı Logcat / Dmesg & Ayar Snapshot",
                                    color = TvTextPrimary,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Çökmeleri ve çekirdek uyarılarını filtreleyin; ayar değişikliği öncesi güvenli sistem yedeği alıp tek tıkla geri yükleyin.",
                                color = TvTextSecondary,
                                fontSize = 13.sp
                            )
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TvFocusableButton(
                                text = "Logcat & Dmesg Filtresi",
                                onClick = { activeTab = DiagModuleTab.LOGS },
                                isHighlighted = activeTab == DiagModuleTab.LOGS,
                                testTag = "tab_diag_logs"
                            )
                            TvFocusableButton(
                                text = "Ayar Snapshot & Geri Yükle (${snapshots.size})",
                                onClick = { activeTab = DiagModuleTab.SNAPSHOTS },
                                isHighlighted = activeTab == DiagModuleTab.SNAPSHOTS,
                                testTag = "tab_diag_snapshots"
                            )
                        }
                    }
                }
            }
        }

        when (activeTab) {
            DiagModuleTab.LOGS -> {
                item {
                    TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TvFocusableButton(
                                    text = "Android Logcat",
                                    onClick = { isDmesg = false },
                                    isHighlighted = !isDmesg,
                                    testTag = "btn_mode_logcat"
                                )
                                TvFocusableButton(
                                    text = "Linux Çekirdek (dmesg)",
                                    onClick = { isDmesg = true },
                                    isHighlighted = isDmesg,
                                    testTag = "btn_mode_dmesg"
                                )
                                if (!isDmesg) {
                                    listOf("E" to "Hata (E)", "W" to "Uyarı+ (W)", "I" to "Bilgi+ (I)", "V" to "Tümü (V)").forEach { (code, label) ->
                                        TvFocusableButton(
                                            text = label,
                                            onClick = { priority = code },
                                            isHighlighted = priority == code,
                                            containerColor = if (code == "E") TvRoseError else TvCyanPrimary
                                        )
                                    }
                                }
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = keyword,
                                    onValueChange = { keyword = it },
                                    placeholder = { Text("Anahtar kelime filtresi (örn. crash, FATAL, hdmi, audio, whale)...") },
                                    modifier = Modifier.widthIn(min = 240.dp, max = 540.dp).testTag("input_log_keyword"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = TvCyanPrimary,
                                        unfocusedBorderColor = TvUnfocusedBorder,
                                        focusedTextColor = TvTextPrimary,
                                        unfocusedTextColor = TvTextPrimary
                                    ),
                                    singleLine = true
                                )

                                TvFocusableButton(
                                    text = if (isFetchingLogs) "Çekiliyor..." else "Canlı Logları Getir",
                                    onClick = { refreshLogs() },
                                    isHighlighted = true,
                                    enabled = !isFetchingLogs,
                                    testTag = "btn_fetch_logs"
                                )

                                TvFocusableButton(
                                    text = "Kopyala",
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("Whale TV Logs", logLines.joinToString("\n")))
                                        Toast.makeText(context, "${logLines.size} log satırı kopyalandı", Toast.LENGTH_SHORT).show()
                                    },
                                    enabled = logLines.isNotEmpty()
                                )

                                TvFocusableButton(
                                    text = "Dosyaya Kaydet (.txt)",
                                    onClick = {
                                        val prefix = if (isDmesg) "whale_dmesg" else "whale_logcat"
                                        exportLogsLauncher.launch("${prefix}_${System.currentTimeMillis()}.txt")
                                    },
                                    containerColor = TvEmeraldSuccess,
                                    enabled = logLines.isNotEmpty(),
                                    testTag = "btn_export_logs"
                                )
                            }
                        }
                    }
                }

                if (logError != null) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(TvRoseError.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                .border(1.dp, TvRoseError, RoundedCornerShape(8.dp))
                                .padding(12.dp)
                        ) {
                            Text(text = logError ?: "", color = TvRoseError, fontSize = 13.sp)
                        }
                    }
                }

                if (isFetchingLogs) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = TvCyanPrimary)
                        }
                    }
                } else if (logLines.isEmpty()) {
                    item {
                        TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    text = "Log Görüntüleyici Hazır ($adbIp:$adbPort)",
                                    color = TvTextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Yukarıdan filtre seçip 'Canlı Logları Getir' butonuna bastığınızda TV'nin son olayları anlık çekilir.",
                                    color = TvTextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                } else {
                    items(logLines) { line ->
                        val lineColor = when {
                            line.contains(" E/") || line.contains("FATAL") || line.contains("Exception") -> TvRoseError
                            line.contains(" W/") || line.contains("warn", ignoreCase = true) -> TvAmberWarning
                            else -> Color(0xFF7DD3FC)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF070B12), RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = line,
                                color = lineColor,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }

            DiagModuleTab.SNAPSHOTS -> {
                item {
                    TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Backup,
                                    contentDescription = null,
                                    tint = TvEmeraldSuccess,
                                    modifier = Modifier.size(22.dp).padding(end = 8.dp)
                                )
                                Text(
                                    text = "Yeni Ayar Anlık Görüntüsü (Snapshot) Al",
                                    color = TvTextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Değişiklik yapmadan önce global, secure ve system ayarlarını yedekleyin. Kritik açılış anahtarları geri yükleme sırasında daima korunur.",
                                color = TvTextSecondary,
                                fontSize = 12.sp
                            )

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = snapshotName,
                                    onValueChange = { snapshotName = it },
                                    placeholder = { Text("Yedek etiketi (örn. Optimizasyon Öncesi)") },
                                    modifier = Modifier.widthIn(min = 240.dp, max = 440.dp).testTag("input_snapshot_name"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = TvCyanPrimary,
                                        unfocusedBorderColor = TvUnfocusedBorder,
                                        focusedTextColor = TvTextPrimary,
                                        unfocusedTextColor = TvTextPrimary
                                    ),
                                    singleLine = true
                                )

                                TvFocusableButton(
                                    text = if (isSnapBusy) "Yedekleniyor..." else "Anlık Görüntü Al",
                                    onClick = {
                                        if (!isSnapBusy) {
                                            isSnapBusy = true
                                            scope.launch {
                                                val p = adbPort.toIntOrNull() ?: 5555
                                                val snap = DiagnosticsSnapshotManager.captureSettingsSnapshot(
                                                    context, adbClient, adbIp, p, snapshotName
                                                )
                                                snapshots = ControlPreferencesStore.loadSnapshots(context)
                                                isSnapBusy = false
                                                snapshotName = ""
                                                snapSuccess = true
                                                snapMessage = "'${snap.title}' yedeklendi (${snap.totalKeys} ayar anahtarı)."
                                            }
                                        }
                                    },
                                    containerColor = TvEmeraldSuccess,
                                    isHighlighted = true,
                                    enabled = !isSnapBusy,
                                    testTag = "btn_capture_snapshot"
                                )
                            }
                        }
                    }
                }

                if (snapMessage != null) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (snapSuccess) TvEmeraldSuccess.copy(alpha = 0.15f) else TvRoseError.copy(alpha = 0.15f),
                                    RoundedCornerShape(8.dp)
                                )
                                .border(1.dp, if (snapSuccess) TvEmeraldSuccess else TvRoseError, RoundedCornerShape(8.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = snapMessage ?: "",
                                color = if (snapSuccess) TvEmeraldSuccess else TvRoseError,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (snapshots.isEmpty()) {
                    item {
                        TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    text = "Henüz kaydedilmiş ayar yedeği (Snapshot) yok.",
                                    color = TvTextMuted,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                } else {
                    items(snapshots, key = { it.id }) { snap ->
                        val confirming = confirmRestoreSnap?.id == snap.id
                        TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                            FlowRow(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    Text(
                                        text = snap.title,
                                        color = TvTextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "Tarih: ${snap.createdAtFormatted}  |  Cihaz: ${snap.targetDeviceLabel}",
                                        color = TvTextSecondary,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "Global: ${snap.globalValues.size} | Secure: ${snap.secureValues.size} | System: ${snap.systemValues.size} (Toplam ${snap.totalKeys} anahtar)",
                                        color = TvCyanPrimary,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (confirming) {
                                        TvFocusableButton(
                                            text = "ONAYLA (Geri Yükle)",
                                            onClick = {
                                                confirmRestoreSnap = null
                                                isSnapBusy = true
                                                scope.launch {
                                                    val p = adbPort.toIntOrNull() ?: 5555
                                                    val res = DiagnosticsSnapshotManager.restoreSettingsSnapshot(
                                                        context, adbClient, adbIp, p, snap
                                                    )
                                                    isSnapBusy = false
                                                    snapSuccess = res.isSuccess
                                                    snapMessage = if (res.isSuccess) res.getOrNull() else res.exceptionOrNull()?.message
                                                }
                                            },
                                            containerColor = TvAmberWarning,
                                            isHighlighted = true,
                                            testTag = "btn_confirm_restore_${snap.id}"
                                        )
                                        TvFocusableButton(
                                            text = "İptal",
                                            onClick = { confirmRestoreSnap = null },
                                            containerColor = TvSurface
                                        )
                                    } else {
                                        TvFocusableButton(
                                            text = "Geri Yükle (Restore)",
                                            onClick = { confirmRestoreSnap = snap },
                                            containerColor = TvPurpleAccent,
                                            isHighlighted = true,
                                            enabled = !isSnapBusy,
                                            testTag = "btn_restore_${snap.id}"
                                        )
                                        TvFocusableButton(
                                            text = "Sil",
                                            onClick = {
                                                ControlPreferencesStore.deleteSnapshot(context, snap.id)
                                                snapshots = ControlPreferencesStore.loadSnapshots(context)
                                            },
                                            containerColor = TvRoseError,
                                            testTag = "btn_delete_snap_${snap.id}"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
