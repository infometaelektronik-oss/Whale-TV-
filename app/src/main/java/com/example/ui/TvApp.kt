package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FeaturedPlayList
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.AdbRemoteScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DebloaterScreen
import com.example.ui.screens.DevOptionsScreen
import com.example.ui.screens.DeviceOwnerScreen
import com.example.ui.screens.ExtremeToolsScreen
import com.example.ui.screens.LogsSnapshotScreen
import com.example.ui.screens.MediaPanelScreen
import com.example.ui.screens.PermissionsScreen
import com.example.ui.screens.PrivilegeScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.screens.SettingsDbScreen
import com.example.ui.screens.SettingsExplorerScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.TvFeaturesScreen
import com.example.ui.screens.TvTuningScreen
import com.example.ui.theme.TvBackground
import com.example.ui.theme.TvCardBg
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldSuccess
import com.example.ui.theme.TvFocusBorder
import com.example.ui.theme.TvRoseError
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvUnfocusedBorder
import com.example.viewmodel.TvControlUiState
import com.example.viewmodel.TvControlViewModel
import com.example.viewmodel.TvScreen

private data class NavItem(
    val screen: TvScreen,
    val title: String,
    val shortTitle: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun TvApp(
    viewModel: TvControlViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    BackHandler(enabled = uiState.currentScreen != TvScreen.DASHBOARD) {
        viewModel.selectScreen(TvScreen.DASHBOARD)
    }

    val navItems = remember {
        listOf(
            NavItem(TvScreen.DASHBOARD, "Donanım & Sistem", "Sistem", Icons.Default.Tv, "nav_dashboard"),
            NavItem(TvScreen.DEBLOATER, "Paket & Bloatware", "Paketler", Icons.Default.CleaningServices, "nav_debloater"),
            NavItem(TvScreen.MEDIA_PANEL, "Ses, Ekran & Panel", "Ses/Panel", Icons.Default.Tune, "nav_media_panel"),
            NavItem(TvScreen.ADB_REMOTE, "Ağ ADB / Çoklu Cihaz", "Ağ ADB", Icons.Default.Terminal, "nav_adb_remote"),
            NavItem(TvScreen.LOGS_SNAPSHOT, "Logcat & Snapshot", "Log/Yedek", Icons.Default.BugReport, "nav_logs_snapshot"),
            NavItem(TvScreen.PERFORMANCE_TUNING, "Kalıcı Performans", "Performans", Icons.Default.Speed, "nav_performance"),
            NavItem(TvScreen.SETTINGS_DB, "Sistem Veritabanı (DB)", "Ayar DB", Icons.Default.Storage, "nav_settings_db"),
            NavItem(TvScreen.EXTREME_TOOLS, "Gelişmiş TV Araçları", "TV Araç", Icons.Default.AutoAwesome, "nav_extreme_tools"),
            NavItem(TvScreen.DEV_OPTIONS, "Geliştirici Seçenekleri", "Geliştirici", Icons.Default.DeveloperMode, "nav_dev_options"),
            NavItem(TvScreen.SETTINGS_EXPLORER, "Gizli Ayar Ekranları", "Ayarlar", Icons.Default.Settings, "nav_settings"),
            NavItem(TvScreen.PERMISSIONS, "Sistem İzinleri", "İzinler", Icons.Default.Security, "nav_permissions"),
            NavItem(TvScreen.TV_FEATURES, "TV Yetenekleri", "Yetenek", Icons.AutoMirrored.Filled.FeaturedPlayList, "nav_features"),
            NavItem(TvScreen.PRIVILEGE_ANALYSIS, "Yetki Analizi (ADB)", "Yetki", Icons.Default.AdminPanelSettings, "nav_privilege"),
            NavItem(TvScreen.DEVICE_OWNER, "Cihaz Sahibi (DO)", "DO Analiz", Icons.Default.AdminPanelSettings, "nav_device_owner"),
            NavItem(TvScreen.TOOLS, "Hızlı TV Araçları", "Araçlar", Icons.Default.Build, "nav_tools"),
            NavItem(TvScreen.REPORT, "Teşhis Raporu", "Rapor", Icons.Default.Assessment, "nav_report")
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(TvBackground)
    ) {
        val isCompactPhone = maxWidth < 600.dp
        val sidebarWidth = if (maxWidth >= 840.dp) 272.dp else 238.dp

        if (isCompactPhone) {
            // Telefon / Dar Pencere Düzeni: Üst Kompakt Başlık + Yatay Kaydırılabilir Menü
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TvSurface)
                        .border(1.dp, TvUnfocusedBorder)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(TvCyanPrimary.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                    .border(1.dp, TvCyanPrimary, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tv,
                                    contentDescription = "Logo",
                                    tint = TvCyanPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "WHALE TV CONTROL",
                                    color = TvTextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Hedef: ${uiState.adbIp}:${uiState.adbPort}",
                                    color = TvCyanPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        val device = uiState.deviceInfo
                        if (device != null) {
                            Box(
                                modifier = Modifier
                                    .background(TvCardBg, RoundedCornerShape(6.dp))
                                    .border(1.dp, TvUnfocusedBorder, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "RAM: ${device.availableRamMb}/${device.totalRamMb} MB",
                                    color = if (device.ramUsagePercent > 85) TvRoseError else TvEmeraldSuccess,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 8.dp)
                    ) {
                        items(navItems, key = { it.screen.name }) { item ->
                            TvCompactNavChip(
                                item = item,
                                isSelected = uiState.currentScreen == item.screen,
                                onSelect = { viewModel.selectScreen(item.screen) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    TvScreenHost(uiState = uiState, viewModel = viewModel)
                }
            }
        } else {
            // TV / Tablet / Geniş Ekran Düzeni: Sol Kenar Çubuğu + Sağ İçerik
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .width(sidebarWidth)
                        .fillMaxHeight()
                        .background(TvSurface)
                        .border(width = 1.dp, color = TvUnfocusedBorder)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(TvCyanPrimary.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                    .border(1.5.dp, TvCyanPrimary, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tv,
                                    contentDescription = "Logo",
                                    tint = TvCyanPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "WHALE TV CONTROL",
                                    color = TvTextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                                Text(
                                    text = "SQ 80 F2 HA Edition",
                                    color = TvCyanPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                                .background(Color(0xFF0C1322), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "ADB Hedef: ${uiState.adbIp}:${uiState.adbPort}",
                                color = TvTextMuted,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            items(navItems, key = { it.screen.name }) { item ->
                                val isSelected = uiState.currentScreen == item.screen
                                TvSidebarItem(
                                    item = item,
                                    isSelected = isSelected,
                                    onSelect = { viewModel.selectScreen(item.screen) }
                                )
                            }
                        }
                    }

                    val device = uiState.deviceInfo
                    if (device != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .background(TvCardBg, RoundedCornerShape(8.dp))
                                .border(1.dp, TvUnfocusedBorder, RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "CANLI BELLEK (RAM)",
                                color = TvTextMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${device.availableRamMb} MB Boşta / ${device.totalRamMb} MB",
                                color = if (device.ramUsagePercent > 85) TvRoseError else TvEmeraldSuccess,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    TvScreenHost(uiState = uiState, viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun TvScreenHost(
    uiState: TvControlUiState,
    viewModel: TvControlViewModel
) {
    if (uiState.isLoading && uiState.deviceInfo == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(
                    color = TvCyanPrimary,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Whale OS Donanımı ve Sistem Ayarları Taranıyor...",
                    color = TvTextSecondary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        return
    }

    when (uiState.currentScreen) {
        TvScreen.DASHBOARD -> {
            val info = uiState.deviceInfo ?: com.example.data.DeviceDetector.detectDeviceInfo(LocalContext.current)
            DashboardScreen(
                deviceInfo = info,
                onRefresh = { viewModel.loadAllData() },
                onGoToDevOptions = { viewModel.selectScreen(TvScreen.DEV_OPTIONS) },
                onGoToSettings = { viewModel.selectScreen(TvScreen.DEBLOATER) }
            )
        }
        TvScreen.DEBLOATER -> {
            DebloaterScreen(
                adbIp = uiState.adbIp,
                adbPort = uiState.adbPort,
                onRefreshRamRequested = { viewModel.loadAllData(forcePackageRescan = false) }
            )
        }
        TvScreen.MEDIA_PANEL -> {
            MediaPanelScreen(
                adbIp = uiState.adbIp,
                adbPort = uiState.adbPort,
                onExecuteAdbCommand = { cmd ->
                    viewModel.selectScreen(TvScreen.ADB_REMOTE)
                    viewModel.executeAdbCommand(cmd)
                }
            )
        }
        TvScreen.ADB_REMOTE -> {
            AdbRemoteScreen(
                currentIp = uiState.adbIp,
                currentPort = uiState.adbPort,
                isExecuting = uiState.adbIsExecuting,
                consoleOutput = uiState.adbConsoleOutput,
                lastSuccess = uiState.adbLastSuccess,
                savedDevices = uiState.savedDevices,
                discoveredDevices = uiState.discoveredDevices,
                isScanningLan = uiState.isScanningLan,
                onIpChange = { viewModel.setAdbIp(it) },
                onPortChange = { viewModel.setAdbPort(it) },
                onAutoDetectIp = { viewModel.detectLocalIp() },
                onSelectSavedDevice = { viewModel.selectSavedDevice(it) },
                onSaveDeviceProfile = { name, ip, port -> viewModel.saveDeviceProfile(name, ip, port) },
                onRemoveSavedDevice = { viewModel.removeSavedDevice(it) },
                onScanLanDevices = { viewModel.scanLanForTvs() },
                onTestConnection = { viewModel.testAdbConnection() },
                onExecuteCommand = { viewModel.executeAdbCommand(it) }
            )
        }
        TvScreen.LOGS_SNAPSHOT -> {
            LogsSnapshotScreen(
                adbIp = uiState.adbIp,
                adbPort = uiState.adbPort
            )
        }
        TvScreen.PERFORMANCE_TUNING -> {
            TvTuningScreen(
                adbIp = uiState.adbIp,
                adbPort = uiState.adbPort,
                onRefreshRequested = { viewModel.loadAllData(forcePackageRescan = false) }
            )
        }
        TvScreen.SETTINGS_DB -> {
            SettingsDbScreen(
                adbIp = uiState.adbIp,
                adbPort = uiState.adbPort
            )
        }
        TvScreen.EXTREME_TOOLS -> {
            ExtremeToolsScreen(
                adbIp = uiState.adbIp,
                adbPort = uiState.adbPort
            )
        }
        TvScreen.DEV_OPTIONS -> {
            val status = uiState.devOptionsStatus
            if (status != null) {
                DevOptionsScreen(
                    status = status,
                    onRefresh = { viewModel.loadAllData() }
                )
            } else {
                ScreenSectionLoading("Geliştirici Seçenekleri Taranıyor...")
            }
        }
        TvScreen.SETTINGS_EXPLORER -> {
            SettingsExplorerScreen(
                settings = uiState.settingsTargets,
                onRefresh = { viewModel.loadAllData() },
                onLaunchViaAdb = { viewModel.launchSettingViaAdb(it) }
            )
        }
        TvScreen.PERMISSIONS -> {
            PermissionsScreen(
                permissions = uiState.permissions,
                onRefresh = { viewModel.loadAllData() }
            )
        }
        TvScreen.TV_FEATURES -> {
            TvFeaturesScreen(
                features = uiState.tvFeatures,
                onRefresh = { viewModel.loadAllData() }
            )
        }
        TvScreen.PRIVILEGE_ANALYSIS -> {
            val priv = uiState.privilegeInfo
            if (priv != null) {
                PrivilegeScreen(
                    privilege = priv,
                    onRefresh = { viewModel.loadAllData() }
                )
            } else {
                ScreenSectionLoading("Yetki Seviyesi Analiz Ediliyor...")
            }
        }
        TvScreen.DEVICE_OWNER -> {
            val doAnalysis = uiState.deviceOwnerAnalysis
            if (doAnalysis != null) {
                DeviceOwnerScreen(
                    analysis = doAnalysis,
                    onRefresh = { viewModel.loadAllData() }
                )
            } else {
                ScreenSectionLoading("Device Owner Uygunluğu Denetleniyor...")
            }
        }
        TvScreen.TOOLS -> {
            ToolsScreen(
                onTriggerRefresh = { viewModel.loadAllData() }
            )
        }
        TvScreen.REPORT -> {
            ReportScreen(
                reportText = uiState.fullReportText,
                onRegenerate = { viewModel.loadAllData() }
            )
        }
    }
}

@Composable
private fun ScreenSectionLoading(label: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = TvCyanPrimary)
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = label, color = TvTextSecondary, fontSize = 14.sp)
        }
    }
}

@Composable
private fun TvSidebarItem(
    item: NavItem,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.03f else 1.0f,
        label = "nav_item_scale"
    )

    val itemBg = when {
        isFocused -> TvCyanPrimary
        isSelected -> TvCyanPrimary.copy(alpha = 0.2f)
        else -> Color.Transparent
    }

    val itemContentColor = when {
        isFocused -> TvBackground
        isSelected -> TvCyanPrimary
        else -> TvTextPrimary
    }

    val itemBorder = when {
        isFocused -> TvFocusBorder
        isSelected -> TvCyanPrimary.copy(alpha = 0.5f)
        else -> Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .scale(scale)
            .testTag(item.testTag)
            .background(itemBg, RoundedCornerShape(8.dp))
            .border(
                width = if (isFocused) 2.dp else if (isSelected) 1.dp else 0.dp,
                color = itemBorder,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = TvCyanPrimary),
                onClick = onSelect
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = item.title,
            tint = itemContentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = item.title,
            color = itemContentColor,
            fontSize = 13.sp,
            fontWeight = if (isFocused || isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TvCompactNavChip(
    item: NavItem,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val bg = when {
        isFocused -> TvCyanPrimary
        isSelected -> TvCyanPrimary.copy(alpha = 0.22f)
        else -> TvCardBg
    }
    val fg = when {
        isFocused -> TvBackground
        isSelected -> TvCyanPrimary
        else -> TvTextPrimary
    }

    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("${item.testTag}_compact")
            .background(bg, RoundedCornerShape(8.dp))
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) TvFocusBorder else if (isSelected) TvCyanPrimary else TvUnfocusedBorder,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = TvCyanPrimary),
                onClick = onSelect
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = item.title,
            tint = fg,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = item.shortTitle,
            color = fg,
            fontSize = 12.sp,
            fontWeight = if (isSelected || isFocused) FontWeight.Bold else FontWeight.Medium
        )
    }
}
