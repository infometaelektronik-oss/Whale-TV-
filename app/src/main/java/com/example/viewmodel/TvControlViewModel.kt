package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ControlPreferencesStore
import com.example.data.DevOptionsDetector
import com.example.data.DeviceDetector
import com.example.data.DeviceOwnerManager
import com.example.data.DiagnosticReportGenerator
import com.example.data.PermissionInspector
import com.example.data.PrivilegeAnalyzer
import com.example.data.SettingsScanner
import com.example.data.TvFeatureScanner
import com.example.data.adb.AdbClient
import com.example.model.DevOptionsStatus
import com.example.model.DeviceInfo
import com.example.model.DeviceOwnerAnalysis
import com.example.model.DiscoveredAdbDevice
import com.example.model.PermissionItem
import com.example.model.PrivilegeInfo
import com.example.model.SavedTvDevice
import com.example.model.SettingsTarget
import com.example.model.TvFeatureItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class TvScreen {
    DASHBOARD,
    DEBLOATER,
    MEDIA_PANEL,
    ADB_REMOTE,
    LOGS_SNAPSHOT,
    PERFORMANCE_TUNING,
    SETTINGS_DB,
    SETTINGS_EXPLORER,
    EXTREME_TOOLS,
    DEV_OPTIONS,
    PERMISSIONS,
    TV_FEATURES,
    PRIVILEGE_ANALYSIS,
    DEVICE_OWNER,
    TOOLS,
    REPORT
}

data class TvControlUiState(
    val isLoading: Boolean = true,
    val currentScreen: TvScreen = TvScreen.DASHBOARD,
    val deviceInfo: DeviceInfo? = null,
    val devOptionsStatus: DevOptionsStatus? = null,
    val permissions: List<PermissionItem> = emptyList(),
    val settingsTargets: List<SettingsTarget> = emptyList(),
    val tvFeatures: List<TvFeatureItem> = emptyList(),
    val privilegeInfo: PrivilegeInfo? = null,
    val deviceOwnerAnalysis: DeviceOwnerAnalysis? = null,
    val fullReportText: String = "",
    val adbIp: String = "127.0.0.1",
    val adbPort: String = "5555",
    val adbIsExecuting: Boolean = false,
    val adbConsoleOutput: String = "ADB Remote hazır. Kayıtlı TV seçin veya ağı tarayıp bağlanın.",
    val adbLastSuccess: Boolean? = null,
    val savedDevices: List<SavedTvDevice> = emptyList(),
    val discoveredDevices: List<DiscoveredAdbDevice> = emptyList(),
    val isScanningLan: Boolean = false
)

class TvControlViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(TvControlUiState())
    val uiState: StateFlow<TvControlUiState> = _uiState.asStateFlow()

    private val adbClient = AdbClient(application.applicationContext)

    init {
        val ctx = application.applicationContext
        val (savedIp, savedPort) = ControlPreferencesStore.getLastAdbEndpoint(ctx)
        val initialIp = savedIp?.takeIf { it.isNotBlank() } ?: adbClient.getLocalDeviceIp()
        val savedList = ControlPreferencesStore.loadSavedDevices(ctx)

        _uiState.value = _uiState.value.copy(
            adbIp = initialIp,
            adbPort = savedPort,
            savedDevices = savedList
        )
        loadAllData(forcePackageRescan = false)
    }

    fun selectScreen(screen: TvScreen) {
        _uiState.value = _uiState.value.copy(currentScreen = screen)
    }

    fun setAdbIp(ip: String) {
        _uiState.value = _uiState.value.copy(adbIp = ip)
        ControlPreferencesStore.saveLastAdbEndpoint(
            getApplication<Application>().applicationContext,
            ip,
            _uiState.value.adbPort
        )
    }

    fun setAdbPort(port: String) {
        _uiState.value = _uiState.value.copy(adbPort = port)
        ControlPreferencesStore.saveLastAdbEndpoint(
            getApplication<Application>().applicationContext,
            _uiState.value.adbIp,
            port
        )
    }

    fun detectLocalIp() {
        val detected = adbClient.getLocalDeviceIp()
        setAdbIp(detected)
    }

    fun selectSavedDevice(device: SavedTvDevice) {
        _uiState.value = _uiState.value.copy(
            adbIp = device.ip,
            adbPort = device.port.toString(),
            adbConsoleOutput = "Aktif hedef seçildi: ${device.name} (${device.ip}:${device.port})"
        )
        ControlPreferencesStore.saveLastAdbEndpoint(
            getApplication<Application>().applicationContext,
            device.ip,
            device.port.toString()
        )
    }

    fun saveDeviceProfile(name: String, ip: String, portStr: String) {
        val cleanIp = ip.trim().ifEmpty { return }
        val port = portStr.toIntOrNull()?.takeIf { it in 1..65535 } ?: 5555
        val cleanName = name.trim().ifEmpty { "TV Cihazı ($cleanIp)" }
        val ctx = getApplication<Application>().applicationContext
        val updated = ControlPreferencesStore.upsertSavedDevice(
            ctx,
            SavedTvDevice(
                id = "dev_${cleanIp}_$port",
                name = cleanName,
                ip = cleanIp,
                port = port,
                lastConnectedMs = System.currentTimeMillis()
            )
        )
        _uiState.value = _uiState.value.copy(
            savedDevices = updated,
            adbIp = cleanIp,
            adbPort = port.toString()
        )
        ControlPreferencesStore.saveLastAdbEndpoint(ctx, cleanIp, port.toString())
    }

    fun removeSavedDevice(deviceId: String) {
        val ctx = getApplication<Application>().applicationContext
        val updated = ControlPreferencesStore.removeSavedDevice(ctx, deviceId)
        _uiState.value = _uiState.value.copy(savedDevices = updated)
    }

    fun scanLanForTvs() {
        if (_uiState.value.isScanningLan) return
        viewModelScope.launch {
            val port = _uiState.value.adbPort.toIntOrNull()?.takeIf { it in 1..65535 } ?: 5555
            _uiState.value = _uiState.value.copy(
                isScanningLan = true,
                adbConsoleOutput = "Ağ üzerindeki port $port açık Android TV / Box cihazları taranıyor..."
            )
            val found = adbClient.scanLanForAdbDevices(port)
            _uiState.value = _uiState.value.copy(
                isScanningLan = false,
                discoveredDevices = found,
                adbConsoleOutput = if (found.isEmpty()) {
                    "Port $port açık TV bulunamadı. TV'de Geliştirici Seçenekleri > Ağ Hata Ayıklama (ADB) seçeneğinin açık olduğundan emin olun."
                } else {
                    "Tarama tamamlandı: ${found.size} cihaz bulundu (${found.joinToString { it.ip }})."
                }
            )
        }
    }

    fun testAdbConnection() {
        viewModelScope.launch {
            val portInt = _uiState.value.adbPort.toIntOrNull() ?: 5555
            val host = _uiState.value.adbIp.trim().ifEmpty { "127.0.0.1" }
            _uiState.value = _uiState.value.copy(
                adbIsExecuting = true,
                adbConsoleOutput = ">> Bağlantı testi: $host:$portInt..."
            )
            val result = adbClient.testConnection(host, portInt)
            if (result.isSuccess) {
                val modelLine = result.output.lineSequence()
                    .firstOrNull { it.contains("MODEL:") }
                    ?.substringAfter("MODEL:")
                    ?.substringBefore("|")
                    ?.trim()
                    .orEmpty()
                val label = if (modelLine.isNotBlank()) "$modelLine ($host)" else "TV ($host)"
                saveDeviceProfile(label, host, portInt.toString())
            }
            _uiState.value = _uiState.value.copy(
                adbIsExecuting = false,
                adbLastSuccess = result.isSuccess,
                adbConsoleOutput = if (result.isSuccess) result.output else (result.errorMessage ?: "Bağlantı başarısız")
            )
        }
    }

    fun executeAdbCommand(command: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                adbIsExecuting = true,
                adbConsoleOutput = ">> $command\nKomut TV'ye iletiliyor (Port: ${_uiState.value.adbPort})..."
            )

            val portInt = _uiState.value.adbPort.toIntOrNull() ?: 5555
            val host = _uiState.value.adbIp.trim().ifEmpty { "127.0.0.1" }

            val result = adbClient.executeCommand(host, portInt, command)

            _uiState.value = _uiState.value.copy(
                adbIsExecuting = false,
                adbLastSuccess = result.isSuccess,
                adbConsoleOutput = if (result.isSuccess) {
                    ">> $command\n[BAŞARILI]\n${result.output}"
                } else {
                    ">> $command\n[HATA]\n${result.errorMessage ?: "Bilinmeyen hata oluştu"}"
                }
            )

            if (result.isSuccess) {
                refreshLightweightStatus()
            }
        }
    }

    fun launchSettingViaAdb(target: SettingsTarget) {
        val cmd = SettingsScanner.getAdbLaunchCommand(target)
        selectScreen(TvScreen.ADB_REMOTE)
        executeAdbCommand(cmd)
    }

    private fun refreshLightweightStatus() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val context = getApplication<Application>().applicationContext
                val device = DeviceDetector.detectDeviceInfo(context)
                val devStatus = DevOptionsDetector.checkStatus(context)
                val privilege = PrivilegeAnalyzer.analyze(context)
                val doAnalysis = DeviceOwnerManager.analyze(context)
                _uiState.value = _uiState.value.copy(
                    deviceInfo = device,
                    devOptionsStatus = devStatus,
                    privilegeInfo = privilege,
                    deviceOwnerAnalysis = doAnalysis
                )
            }
        }
    }

    fun loadAllData(forcePackageRescan: Boolean = true) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val context = getApplication<Application>().applicationContext

                // 1. Hızlı temel donanım okumasını beklemeden göster (donmayı/yavaş açılışı önler)
                val fastDevice = DeviceDetector.detectDeviceInfo(context)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    deviceInfo = fastDevice
                )

                // 2. Ağır sistem taramalarını paralel çalıştır
                coroutineScope {
                    val devDeferred = async { DevOptionsDetector.checkStatus(context) }
                    val permDeferred = async { PermissionInspector.inspectAll(context) }
                    val settingsDeferred = async { SettingsScanner.scanAllSettings(context, forcePackageRescan) }
                    val featDeferred = async { TvFeatureScanner.scanTvFeatures(context) }
                    val privDeferred = async { PrivilegeAnalyzer.analyze(context) }
                    val doDeferred = async { DeviceOwnerManager.analyze(context) }

                    val devStatus = devDeferred.await()
                    val permissions = permDeferred.await()
                    val settings = settingsDeferred.await()
                    val features = featDeferred.await()
                    val privilege = privDeferred.await()
                    val doAnalysis = doDeferred.await()

                    val report = DiagnosticReportGenerator.generateFullReport(
                        device = fastDevice,
                        devStatus = devStatus,
                        permissions = permissions,
                        settings = settings,
                        features = features,
                        privilege = privilege,
                        doAnalysis = doAnalysis
                    )

                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        deviceInfo = fastDevice,
                        devOptionsStatus = devStatus,
                        permissions = permissions,
                        settingsTargets = settings,
                        tvFeatures = features,
                        privilegeInfo = privilege,
                        deviceOwnerAnalysis = doAnalysis,
                        fullReportText = report
                    )
                }
            }
        }
    }
}
