package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DeepHardwareReader
import com.example.data.DeepHardwareReport
import com.example.model.DeviceInfo
import com.example.ui.components.TvFocusableButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.components.TvInfoChip
import com.example.ui.theme.TvAmberWarning
import com.example.ui.theme.TvCardBg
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

enum class DashboardTab {
    STANDARD,
    DEEP_KERNEL,
    RAW_PROPERTIES
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    deviceInfo: DeviceInfo,
    onRefresh: () -> Unit,
    onGoToDevOptions: () -> Unit,
    onGoToSettings: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf(DashboardTab.STANDARD) }

    var deepReport by remember { mutableStateOf<DeepHardwareReport?>(null) }
    var isLoadingDeep by remember { mutableStateOf(false) }
    var propSearchQuery by remember { mutableStateOf("") }

    LaunchedEffect(selectedTab) {
        if ((selectedTab == DashboardTab.DEEP_KERNEL || selectedTab == DashboardTab.RAW_PROPERTIES) && deepReport == null) {
            isLoadingDeep = true
            val report = withContext(Dispatchers.IO) {
                DeepHardwareReader.readDeepHardware(context)
            }
            deepReport = report
            isLoadingDeep = false
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Başlık ve Yenileme
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Tv,
                            contentDescription = "TV Modeli",
                            tint = TvCyanPrimary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "${deviceInfo.manufacturer.uppercase()} ${deviceInfo.model}",
                            color = TvTextPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Whale OS Gerçek Zamanlı Donanım ve Sistem Teşhis Paneli (Canlı ve Derin Çekirdek)",
                        color = TvTextSecondary,
                        fontSize = 14.sp
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TvFocusableButton(
                        text = "Yeniden Tara",
                        onClick = {
                            deepReport = null
                            onRefresh()
                        },
                        testTag = "btn_refresh_dashboard"
                    )
                    TvFocusableButton(
                        text = "Geliştirici Seçenekleri",
                        onClick = onGoToDevOptions,
                        containerColor = TvPurpleAccent,
                        isHighlighted = true,
                        testTag = "btn_nav_dev_options"
                    )
                }
            }
        }

        // Teşhis Sekmeleri Seçici
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TvFocusableButton(
                    text = "Temel TV Donanım & Sistem",
                    onClick = { selectedTab = DashboardTab.STANDARD },
                    isHighlighted = selectedTab == DashboardTab.STANDARD,
                    testTag = "tab_dash_std"
                )
                TvFocusableButton(
                    text = "Derin Çekirdek (/proc Teşhis)",
                    onClick = { selectedTab = DashboardTab.DEEP_KERNEL },
                    isHighlighted = selectedTab == DashboardTab.DEEP_KERNEL,
                    testTag = "tab_dash_kernel"
                )
                TvFocusableButton(
                    text = "Ham Sistem Özellikleri (getprop)",
                    onClick = { selectedTab = DashboardTab.RAW_PROPERTIES },
                    isHighlighted = selectedTab == DashboardTab.RAW_PROPERTIES,
                    testTag = "tab_dash_props"
                )
            }
        }

        when (selectedTab) {
            DashboardTab.STANDARD -> {
                // RAM & Bellek Durumu Kartı (1 GB RAM Optimizasyonu)
                item {
                    TvFocusableCard(
                        onClick = onGoToSettings,
                        testTag = "card_ram_monitor"
                    ) { _ ->
                        Column(modifier = Modifier.padding(20.dp)) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Memory,
                                        contentDescription = "RAM",
                                        tint = if (deviceInfo.ramUsagePercent > 85) TvRoseError else TvCyanPrimary,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                    Text(
                                        text = "RAM & Bellek Durumu (1 GB TV Donanım Profili)",
                                        color = TvTextPrimary,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                val ramStatusColor = when {
                                    deviceInfo.ramUsagePercent > 85 -> TvRoseError
                                    deviceInfo.ramUsagePercent > 70 -> TvAmberWarning
                                    else -> TvEmeraldSuccess
                                }

                                Text(
                                    text = "%${deviceInfo.ramUsagePercent} Kullanımda",
                                    color = ramStatusColor,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            LinearProgressIndicator(
                                progress = { deviceInfo.ramUsagePercent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp),
                                color = if (deviceInfo.ramUsagePercent > 85) TvRoseError else TvCyanPrimary,
                                trackColor = TvUnfocusedBorder,
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Toplam RAM: ${deviceInfo.totalRamMb} MB",
                                    color = TvTextSecondary,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "Kullanılabilir: ${deviceInfo.availableRamMb} MB",
                                    color = TvEmeraldSuccess,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Düşük RAM Modu: ${if (deviceInfo.isLowRamDevice) "Aktif (1 GB Optimize)" else "Standart"}",
                                    color = if (deviceInfo.isLowRamDevice) TvAmberWarning else TvTextMuted,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                // Sistem ve İşlemci Grid (Dar ekranda alt alta, geniş ekranda yan yana)
                item {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val isNarrow = maxWidth < 600.dp
                        if (isNarrow) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                DashboardOsInfoCard(deviceInfo = deviceInfo, modifier = Modifier.fillMaxWidth())
                                DashboardHwInfoCard(deviceInfo = deviceInfo, modifier = Modifier.fillMaxWidth())
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                DashboardOsInfoCard(deviceInfo = deviceInfo, modifier = Modifier.weight(1f))
                                DashboardHwInfoCard(deviceInfo = deviceInfo, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Ekran ve TV Yetenekleri Kartı
                item {
                    TvFocusableCard(
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "card_display_capabilities"
                    ) { _ ->
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "Görüntü, Ekran ve TV Yetenekleri",
                                color = TvCyanPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TvInfoChip("Ekran Çözünürlüğü", deviceInfo.displayResolution)
                                TvInfoChip("Ekran Yoğunluğu", "${deviceInfo.screenDensityDpi} DPI")
                                TvInfoChip("Yenileme Hızı (Hz)", "${deviceInfo.refreshRate.toInt()} Hz")
                                TvInfoChip("Geniş Renk Gamı (WCG)", if (deviceInfo.isWideColorGamut) "Destekleniyor" else "Standart")
                                TvInfoChip("Desteklenen Ekran Modları", "${deviceInfo.supportedDisplayModesCount} Mod")
                                TvInfoChip("Desteklenen HDR", deviceInfo.supportedHdrTypes.joinToString(" | "))
                                TvInfoChip("Ethernet LAN", if (deviceInfo.hasEthernet) "Mevcut" else "Yok")
                                TvInfoChip("Wi-Fi Kablosuz", if (deviceInfo.hasWifi) "Mevcut" else "Yok")
                                TvInfoChip("Bluetooth", if (deviceInfo.hasBluetooth) "Mevcut" else "Yok")
                                TvInfoChip("Android TV Form Faktörü", if (deviceInfo.isTv) "Evet (TV Modeli)" else "Standart")
                            }
                        }
                    }
                }

                // Whale OS Özel Sistem Özellikleri (SystemProperties)
                if (deviceInfo.whaleProperties.isNotEmpty()) {
                    item {
                        TvFocusableCard(
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "card_whale_properties"
                        ) { _ ->
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = "Whale OS & Üretici Donanım Parametreleri (SystemProperties)",
                                    color = TvCyanPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    deviceInfo.whaleProperties.forEach { (key, value) ->
                                        TvInfoChip(key, value)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            DashboardTab.DEEP_KERNEL -> {
                if (isLoadingDeep) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = TvCyanPrimary)
                        }
                    }
                } else if (deepReport != null) {
                    val report = deepReport!!

                    item {
                        TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = "Linux Çekirdeği (/proc/version)",
                                    color = TvCyanPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = report.linuxKernelVersion,
                                    color = TvTextPrimary,
                                    fontSize = 13.sp,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }

                    item {
                        TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = "İşlemci Detayları (/proc/cpuinfo)",
                                    color = TvCyanPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                TvInfoChip("İşlemci Modeli", report.cpuModelAndCores)
                                Spacer(modifier = Modifier.height(4.dp))
                                TvInfoChip("Grafik (OpenGL ES)", report.openGlVersion)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Komut Setleri & Özellikler: ${report.cpuFeatures}",
                                    color = TvTextSecondary,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    item {
                        TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = "Ham Bellek Tablosu (/proc/meminfo)",
                                    color = TvCyanPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    report.memInfoDetails.forEach { (k, v) ->
                                        TvInfoChip(k, v)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            DashboardTab.RAW_PROPERTIES -> {
                if (isLoadingDeep) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = TvCyanPrimary)
                        }
                    }
                } else if (deepReport != null) {
                    val allProps = deepReport!!.systemProperties
                    val filteredProps = allProps.filter { (k, v) ->
                        if (propSearchQuery.isBlank()) true
                        else k.contains(propSearchQuery, ignoreCase = true) || v.contains(propSearchQuery, ignoreCase = true)
                    }

                    item {
                        OutlinedTextField(
                            value = propSearchQuery,
                            onValueChange = { propSearchQuery = it },
                            placeholder = { Text("Toplam ${allProps.size} sistem özelliğinde filtrele (örn. whale, build, display, soc)...") },
                            modifier = Modifier.fillMaxWidth().testTag("input_prop_search"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TvCyanPrimary,
                                unfocusedBorderColor = TvUnfocusedBorder,
                                focusedTextColor = TvTextPrimary,
                                unfocusedTextColor = TvTextPrimary
                            ),
                            singleLine = true
                        )
                    }

                    items(filteredProps.toList(), key = { it.first }) { (k, v) ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(TvCardBg, RoundedCornerShape(8.dp))
                                .border(1.dp, TvUnfocusedBorder, RoundedCornerShape(8.dp))
                                .padding(12.dp)
                        ) {
                            Column {
                                Text(
                                    text = k,
                                    color = TvCyanPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = v,
                                    color = TvTextPrimary,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardOsInfoCard(
    deviceInfo: DeviceInfo,
    modifier: Modifier = Modifier
) {
    TvFocusableCard(
        modifier = modifier,
        testTag = "card_os_info"
    ) { _ ->
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Yazılım ve İşletim Sistemi",
                color = TvCyanPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            TvInfoChip("İşletim Sistemi", "Whale OS (Zeasn Ekosistemi)")
            TvInfoChip("Android Tabanı", "Android ${deviceInfo.androidRelease} (API ${deviceInfo.apiLevel})")
            TvInfoChip("Güvenlik Yaması", deviceInfo.securityPatch)
            TvInfoChip("Derleme Numarası", deviceInfo.buildIncremental)
            TvInfoChip("Cihaz Kimliği (ID)", deviceInfo.buildId)
            TvInfoChip("Çalışma Süresi (Uptime)", deviceInfo.uptimeHours)
        }
    }
}

@Composable
private fun DashboardHwInfoCard(
    deviceInfo: DeviceInfo,
    modifier: Modifier = Modifier
) {
    TvFocusableCard(
        modifier = modifier,
        testTag = "card_hw_info"
    ) { _ ->
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "İşlemci ve Anakart Mimarisi",
                color = TvCyanPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            TvInfoChip("CPU Mimarisi", deviceInfo.cpuArch)
            TvInfoChip("Mevcut Çekirdek Sayısı", "${deviceInfo.availableProcessors} Çekirdek")
            TvInfoChip("Donanım Kodu (Hardware)", deviceInfo.hardware)
            TvInfoChip("Anakart (Board)", deviceInfo.board)
            TvInfoChip("Ürün Modeli (Product)", deviceInfo.product)
            TvInfoChip("Desteklenen ABI'ler", deviceInfo.supportedAbis.joinToString(", "))
        }
    }
}

