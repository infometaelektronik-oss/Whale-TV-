package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ControlPreferencesStore
import com.example.data.SystemAppDebloater
import com.example.data.adb.AdbClient
import com.example.model.DebloatPreset
import com.example.model.DebloatSafetyLevel
import com.example.model.TvAppEntry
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class DebloatFilterTab(val label: String) {
    SAFE_ONLY("Güvenli Fazlalıklar"),
    OPTIONAL("İsteğe Bağlı / Medya"),
    DISABLED("Devre Dışı Bırakılanlar"),
    LOCKED("Korumalı Sistem (Kilitli)"),
    ALL("Tümü")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DebloaterScreen(
    adbIp: String,
    adbPort: String,
    onRefreshRamRequested: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val adbClient = remember { AdbClient(context) }

    var apps by remember { mutableStateOf<List<TvAppEntry>>(emptyList()) }
    var isScanning by remember { mutableStateOf(true) }
    var isApplying by remember { mutableStateOf(false) }
    var scanSourceLabel by remember { mutableStateOf("Yerel Cihaz Paketleri") }
    var selectedTab by remember { mutableStateOf(DebloatFilterTab.SAFE_ONLY) }
    var searchQuery by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isSuccessStatus by remember { mutableStateOf(true) }
    var confirmPreset by remember { mutableStateOf<DebloatPreset?>(null) }
    var confirmDisablePkg by remember { mutableStateOf<String?>(null) }
    var historyPackages by remember { mutableStateOf(ControlPreferencesStore.loadDebloatHistory(context)) }

    fun loadLocal() {
        isScanning = true
        scope.launch {
            val scanned = withContext(Dispatchers.IO) {
                SystemAppDebloater.scanLocalPackages(context)
            }
            apps = scanned
            historyPackages = ControlPreferencesStore.loadDebloatHistory(context)
            scanSourceLabel = "Yerel Cihaz (${scanned.size} paket)"
            isScanning = false
        }
    }

    fun loadRemoteViaAdb() {
        isScanning = true
        scope.launch {
            val p = adbPort.toIntOrNull() ?: 5555
            val res = SystemAppDebloater.fetchRemotePackagesViaAdb(adbClient, adbIp, p)
            if (res.isSuccess) {
                val remoteList = res.getOrDefault(emptyList())
                apps = remoteList
                scanSourceLabel = "Uzak ADB Hedefi: $adbIp:$p (${remoteList.size} paket)"
                isSuccessStatus = true
                statusMessage = "Hedef cihazdaki (${adbIp}) ${remoteList.size} paket ADB ile tarandı."
            } else {
                isSuccessStatus = false
                statusMessage = res.exceptionOrNull()?.message
            }
            historyPackages = ControlPreferencesStore.loadDebloatHistory(context)
            isScanning = false
        }
    }

    LaunchedEffect(Unit) {
        loadLocal()
    }

    val presets = remember(apps) { SystemAppDebloater.getPresets(apps) }

    val filteredApps = remember(apps, selectedTab, searchQuery) {
        apps.filter { entry ->
            val tabMatch = when (selectedTab) {
                DebloatFilterTab.SAFE_ONLY -> entry.safetyLevel == DebloatSafetyLevel.SAFE_BLOAT
                DebloatFilterTab.OPTIONAL -> entry.safetyLevel == DebloatSafetyLevel.OPTIONAL_USER
                DebloatFilterTab.DISABLED -> !entry.isEnabled
                DebloatFilterTab.LOCKED -> entry.safetyLevel == DebloatSafetyLevel.CRITICAL_LOCKED
                DebloatFilterTab.ALL -> true
            }
            val qMatch = if (searchQuery.isBlank()) true
            else entry.appName.contains(searchQuery, ignoreCase = true) ||
                entry.packageName.contains(searchQuery, ignoreCase = true)
            tabMatch && qMatch
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Başlık ve Bootloop Koruması Özeti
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
                                    imageVector = Icons.Default.CleaningServices,
                                    contentDescription = "Paket Yöneticisi",
                                    tint = TvCyanPrimary,
                                    modifier = Modifier.size(26.dp).padding(end = 8.dp)
                                )
                                Text(
                                    text = "Paket, Bloatware & Servis Yöneticisi",
                                    color = TvTextPrimary,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "1 GB RAM için bootloop korumalı hafifletme. Açılış, SystemUI, Launcher ve donanım paketleri kilitlidir; devre dışı bırakılan her uygulama tek tuşla geri açılabilir.",
                                color = TvTextSecondary,
                                fontSize = 13.sp
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TvFocusableButton(
                                text = "Yerel Tara",
                                onClick = { loadLocal() },
                                testTag = "btn_debloat_scan_local"
                            )
                            TvFocusableButton(
                                text = "Hedef TV'yi ADB Tara",
                                onClick = { loadRemoteViaAdb() },
                                containerColor = TvPurpleAccent,
                                isHighlighted = true,
                                testTag = "btn_debloat_scan_adb"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Kaynak: $scanSourceLabel  |  Hedef ADB: $adbIp:$adbPort",
                            color = TvCyanPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        TvFocusableButton(
                            text = "Kurtarma / Son İşlemleri Geri Al (${historyPackages.size})",
                            onClick = {
                                if (!isApplying) {
                                    isApplying = true
                                    scope.launch {
                                        val p = adbPort.toIntOrNull() ?: 5555
                                        val targets = if (historyPackages.isNotEmpty()) {
                                            historyPackages
                                        } else {
                                            apps.filter { !it.isEnabled && it.safetyLevel != DebloatSafetyLevel.CRITICAL_LOCKED }
                                                .map { it.packageName }
                                        }
                                        val res = SystemAppDebloater.restorePackagesBatchViaAdb(
                                            context, adbClient, adbIp, p, targets
                                        )
                                        isApplying = false
                                        isSuccessStatus = res.isSuccess
                                        statusMessage = if (res.isSuccess) res.getOrNull() else res.exceptionOrNull()?.message
                                        if (res.isSuccess) {
                                            historyPackages = ControlPreferencesStore.loadDebloatHistory(context)
                                            if (scanSourceLabel.startsWith("Uzak")) loadRemoteViaAdb() else loadLocal()
                                            onRefreshRamRequested()
                                        }
                                    }
                                }
                            },
                            containerColor = TvEmeraldSuccess,
                            isHighlighted = historyPackages.isNotEmpty(),
                            testTag = "btn_debloat_recover_all"
                        )
                    }
                }
            }
        }

        // Geri Bildirim Kutusu
        if (statusMessage != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isSuccessStatus) TvEmeraldSuccess.copy(alpha = 0.15f) else TvRoseError.copy(alpha = 0.15f),
                            RoundedCornerShape(8.dp)
                        )
                        .border(
                            1.dp,
                            if (isSuccessStatus) TvEmeraldSuccess else TvRoseError,
                            RoundedCornerShape(8.dp)
                        )
                        .padding(14.dp)
                ) {
                    Text(
                        text = statusMessage ?: "",
                        color = if (isSuccessStatus) TvEmeraldSuccess else TvRoseError,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Güvenli Paket Profilleri (Presets)
        item {
            Text(
                text = "Güvenli RAM Hafifletme Profilleri (Tek Tıkla Geri Alınabilir)",
                color = TvTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        items(presets, key = { it.id }) { preset ->
            val isConfirming = confirmPreset?.id == preset.id
            TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                Column(modifier = Modifier.padding(16.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = preset.title,
                                    color = TvTextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Box(
                                    modifier = Modifier
                                        .background(TvEmeraldSuccess.copy(alpha = 0.18f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = preset.badge,
                                        color = TvEmeraldSuccess,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = preset.description,
                                color = TvTextSecondary,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Etkilenecek aktif paket: ${preset.targetPackages.size} adet",
                                color = TvCyanPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isConfirming) {
                                TvFocusableButton(
                                    text = "ONAYLA (${preset.targetPackages.size} Paket Dondur)",
                                    onClick = {
                                        confirmPreset = null
                                        isApplying = true
                                        scope.launch {
                                            val p = adbPort.toIntOrNull() ?: 5555
                                            val res = SystemAppDebloater.applyPresetViaAdb(
                                                context, adbClient, adbIp, p, preset.targetPackages
                                            )
                                            isApplying = false
                                            isSuccessStatus = res.isSuccess
                                            statusMessage = if (res.isSuccess) res.getOrNull() else res.exceptionOrNull()?.message
                                            historyPackages = ControlPreferencesStore.loadDebloatHistory(context)
                                            if (scanSourceLabel.startsWith("Uzak")) loadRemoteViaAdb() else loadLocal()
                                            onRefreshRamRequested()
                                        }
                                    },
                                    containerColor = TvAmberWarning,
                                    isHighlighted = true,
                                    testTag = "btn_confirm_${preset.id}"
                                )
                                TvFocusableButton(
                                    text = "İptal",
                                    onClick = { confirmPreset = null },
                                    containerColor = TvSurface
                                )
                            } else {
                                TvFocusableButton(
                                    text = if (isApplying) "Uygulanıyor..." else "Profili Uygula",
                                    onClick = { confirmPreset = preset },
                                    isHighlighted = true,
                                    enabled = !isApplying && preset.targetPackages.isNotEmpty(),
                                    testTag = "btn_apply_${preset.id}"
                                )
                            }
                        }
                    }
                }
            }
        }

        // Kategori Sekmeleri & Arama
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DebloatFilterTab.entries.forEach { tab ->
                    TvFocusableButton(
                        text = tab.label,
                        onClick = { selectedTab = tab },
                        isHighlighted = selectedTab == tab,
                        testTag = "tab_debloat_${tab.name.lowercase()}"
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Uygulama veya paket adında ara (örn. demo, youtube, netflix, feedback)...") },
                modifier = Modifier.fillMaxWidth().testTag("input_debloat_search"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TvCyanPrimary,
                    unfocusedBorderColor = TvUnfocusedBorder,
                    focusedTextColor = TvTextPrimary,
                    unfocusedTextColor = TvTextPrimary
                ),
                singleLine = true
            )
        }

        // Paket Listesi
        if (isScanning) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TvCyanPrimary)
                }
            }
        } else if (filteredApps.isEmpty()) {
            item {
                TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = TvEmeraldSuccess,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Bu kategoride listelenecek uygulama bulunamadı.",
                            color = TvTextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Farklı bir filtre seçebilir veya 'Hedef TV'yi ADB Tara' ile uzak TV'yi sorgulayabilirsiniz.",
                            color = TvTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        } else {
            items(filteredApps, key = { it.packageName }) { app ->
                val badgeColor = when (app.safetyLevel) {
                    DebloatSafetyLevel.SAFE_BLOAT -> TvEmeraldSuccess
                    DebloatSafetyLevel.OPTIONAL_USER -> TvAmberWarning
                    DebloatSafetyLevel.CRITICAL_LOCKED -> TvRoseError
                }
                val badgeLabel = when (app.safetyLevel) {
                    DebloatSafetyLevel.SAFE_BLOAT -> "GÜVENLİ KALDIRILABİLİR"
                    DebloatSafetyLevel.OPTIONAL_USER -> "İSTEĞE BAĞLI"
                    DebloatSafetyLevel.CRITICAL_LOCKED -> "KRİTİK SİSTEM (KİLİTLİ)"
                }

                TvFocusableCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = null,
                    testTag = "pkg_card_${app.packageName}"
                ) { _ ->
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = app.appName,
                                    color = TvTextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Box(
                                    modifier = Modifier
                                        .background(badgeColor.copy(alpha = 0.16f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = badgeLabel,
                                        color = badgeColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (!app.isEnabled) {
                                    Box(
                                        modifier = Modifier
                                            .background(TvCyanPrimary.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "DEVRE DIŞI",
                                            color = TvCyanPrimary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = app.packageName,
                                color = TvTextMuted,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = app.safetyReason,
                                color = TvTextSecondary,
                                fontSize = 12.sp
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            when {
                                app.safetyLevel == DebloatSafetyLevel.CRITICAL_LOCKED -> {
                                    Row(
                                        modifier = Modifier
                                            .background(TvSurface, RoundedCornerShape(8.dp))
                                            .border(1.dp, TvRoseError.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Kilitli",
                                            tint = TvRoseError,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Koruma Altında",
                                            color = TvRoseError,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                !app.isEnabled -> {
                                    TvFocusableButton(
                                        text = "Geri Aç (Enable)",
                                        onClick = {
                                            if (!isApplying) {
                                                isApplying = true
                                                scope.launch {
                                                    val p = adbPort.toIntOrNull() ?: 5555
                                                    val res = SystemAppDebloater.restorePackageViaAdb(
                                                        context, adbClient, adbIp, p, app.packageName
                                                    )
                                                    isApplying = false
                                                    isSuccessStatus = res.isSuccess
                                                    statusMessage = if (res.isSuccess) res.getOrNull() else res.exceptionOrNull()?.message
                                                    historyPackages = ControlPreferencesStore.loadDebloatHistory(context)
                                                    if (scanSourceLabel.startsWith("Uzak")) loadRemoteViaAdb() else loadLocal()
                                                    onRefreshRamRequested()
                                                }
                                            }
                                        },
                                        containerColor = TvEmeraldSuccess,
                                        isHighlighted = true,
                                        enabled = !isApplying,
                                        testTag = "btn_enable_${app.packageName}"
                                    )
                                }
                                confirmDisablePkg == app.packageName -> {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TvFocusableButton(
                                            text = "ONAYLA (Dondur)",
                                            onClick = {
                                                confirmDisablePkg = null
                                                isApplying = true
                                                scope.launch {
                                                    val p = adbPort.toIntOrNull() ?: 5555
                                                    val res = SystemAppDebloater.disablePackageViaAdb(
                                                        context, adbClient, adbIp, p, app.packageName
                                                    )
                                                    isApplying = false
                                                    isSuccessStatus = res.isSuccess
                                                    statusMessage = if (res.isSuccess) res.getOrNull() else res.exceptionOrNull()?.message
                                                    historyPackages = ControlPreferencesStore.loadDebloatHistory(context)
                                                    if (scanSourceLabel.startsWith("Uzak")) loadRemoteViaAdb() else loadLocal()
                                                    onRefreshRamRequested()
                                                }
                                            },
                                            containerColor = TvAmberWarning,
                                            isHighlighted = true,
                                            testTag = "btn_confirm_disable_${app.packageName}"
                                        )
                                        TvFocusableButton(
                                            text = "İptal",
                                            onClick = { confirmDisablePkg = null },
                                            containerColor = TvSurface
                                        )
                                    }
                                }
                                else -> {
                                    TvFocusableButton(
                                        text = "Devre Dışı Bırak",
                                        onClick = { confirmDisablePkg = app.packageName },
                                        containerColor = TvCyanPrimary,
                                        enabled = !isApplying,
                                        testTag = "btn_disable_${app.packageName}"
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
