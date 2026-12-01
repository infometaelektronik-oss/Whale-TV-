package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DeviceDetector
import com.example.data.DeviceOwnerManager
import com.example.data.DevOptionsDetector
import com.example.data.DiagnosticReportGenerator
import com.example.data.PermissionInspector
import com.example.data.PrivilegeAnalyzer
import com.example.data.SettingsScanner
import com.example.data.TvFeatureScanner
import com.example.data.adb.AdbClient
import com.example.model.DeviceInfo
import com.example.model.DeviceOwnerAnalysis
import com.example.model.DevOptionsStatus
import com.example.model.PermissionItem
import com.example.model.PrivilegeInfo
import com.example.model.SettingsTarget
import com.example.model.TvFeatureItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class TvScreen {
    DASHBOARD,
    DEV_OPTIONS,
    SETTINGS_EXPLORER,
    SETTINGS_DB,
    PERFORMANCE_TUNING,
    EXTREME_TOOLS,
    PERMISSIONS,
    TV_FEATURES,
    PRIVILEGE_ANALYSIS,
    DEVICE_OWNER,
    ADB_REMOTE,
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
    val adbConsoleOutput: String = "ADB Remote hazır. TV IP adresinizi doğrulayıp yukarıdaki hazır aksiyonları kumanda ile seçebilirsiniz.",
    val adbLastSuccess: Boolean? = null
)

class TvControlViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(TvControlUiState())
    val uiState: StateFlow<TvControlUiState> = _uiState.asStateFlow()

    private val adbClient = AdbClient(application.applicationContext)

    init {
        val detectedIp = adbClient.getLocalDeviceIp()
        _uiState.value = _uiState.value.copy(adbIp = detectedIp)
        loadAllData()
    }

    fun selectScreen(screen: TvScreen) {
        _uiState.value = _uiState.value.copy(currentScreen = screen)
    }

    fun setAdbIp(ip: String) {
        _uiState.value = _uiState.value.copy(adbIp = ip)
    }

    fun setAdbPort(port: String) {
        _uiState.value = _uiState.value.copy(adbPort = port)
    }

    fun detectLocalIp() {
        val detected = adbClient.getLocalDeviceIp()
        _uiState.value = _uiState.value.copy(adbIp = detected)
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
                // If permission or admin changed, refresh all data
                loadAllData()
            }
        }
    }

    fun launchSettingViaAdb(target: SettingsTarget) {
        val cmd = SettingsScanner.getAdbLaunchCommand(target)
        selectScreen(TvScreen.ADB_REMOTE)
        executeAdbCommand(cmd)
    }

    fun loadAllData() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            withContext(Dispatchers.IO) {
                val context = getApplication<Application>().applicationContext

                val device = DeviceDetector.detectDeviceInfo(context)
                val devStatus = DevOptionsDetector.checkStatus(context)
                val permissions = PermissionInspector.inspectAll(context)
                val settings = SettingsScanner.scanAllSettings(context)
                val features = TvFeatureScanner.scanTvFeatures(context)
                val privilege = PrivilegeAnalyzer.analyze(context)
                val doAnalysis = DeviceOwnerManager.analyze(context)

                val report = DiagnosticReportGenerator.generateFullReport(
                    device = device,
                    devStatus = devStatus,
                    permissions = permissions,
                    settings = settings,
                    features = features,
                    privilege = privilege,
                    doAnalysis = doAnalysis
                )

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    deviceInfo = device,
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
