package com.example

import com.example.data.DiagnosticReportGenerator
import com.example.model.DeviceInfo
import com.example.model.DevOptionsStatus
import com.example.model.PermissionCategory
import com.example.model.PermissionItem
import com.example.model.PermissionState
import com.example.model.PrivilegeInfo
import com.example.model.SettingsCategory
import com.example.model.SettingsTarget
import com.example.model.TvFeatureClassification
import com.example.model.TvFeatureItem
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TvControlTest {

    @Test
    fun testDiagnosticReportGeneration() {
        val device = DeviceInfo(
            model = "SQ 80 F2 HA",
            manufacturer = "WhaleOS",
            brand = "WhaleTV",
            hardware = "mt5867",
            board = "sq_board",
            product = "sq80_tv",
            device = "sq80",
            androidRelease = "12",
            apiLevel = 31,
            securityPatch = "2024-05-01",
            buildId = "SQ.10.2.19.2",
            buildIncremental = "102192",
            cpuArch = "arm64-v8a",
            supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
            availableProcessors = 4,
            totalRamMb = 1024,
            availableRamMb = 350,
            isLowRamDevice = true,
            ramUsagePercent = 65,
            displayResolution = "3840x2160 px",
            screenDensityDpi = 320,
            refreshRate = 60.0f,
            supportedHdrTypes = listOf("HDR10", "HLG"),
            isWideColorGamut = true,
            supportedDisplayModesCount = 4,
            isTv = true,
            isLeanback = true,
            hasEthernet = true,
            hasWifi = true,
            hasBluetooth = true,
            uptimeHours = "12.5 saat",
            whaleProperties = mapOf("ro.whale.version" to "10.2.19.2")
        )

        val devStatus = DevOptionsStatus(
            isEnabled = true,
            isAdbEnabled = true,
            directSettingsAction = "com.android.tv.settings/.system.DevelopmentActivity",
            isDirectSettingsResolvable = true,
            targetPackage = "com.android.tv.settings",
            notes = "Test"
        )

        val permissions = listOf(
            PermissionItem(
                id = "overlay",
                name = "Overlay",
                description = "Test overlay",
                category = PermissionCategory.SPECIAL_ACCESS,
                status = PermissionState.GRANTED,
                intentAction = null,
                canRequest = true
            )
        )

        val settings = listOf(
            SettingsTarget(
                id = "std_dev",
                title = "Geliştirici",
                category = SettingsCategory.STANDARD,
                description = "Açıklama",
                intentAction = "android.settings.APPLICATION_DEVELOPMENT_SETTINGS",
                isResolvable = true
            )
        )

        val features = listOf(
            TvFeatureItem(
                id = "disp_res",
                name = "Çözünürlük",
                category = "Görüntü",
                classification = TvFeatureClassification.ACCESSIBLE,
                currentValue = "4K 60Hz",
                hardwareStatus = "OK",
                firmwareStatus = "OK"
            )
        )

        val privilege = PrivilegeInfo(
            isStandardApp = true,
            isDeviceOwner = false,
            isProfileOwner = false,
            isSystemApp = false,
            isPrivilegedApp = false,
            hasWriteSettings = true,
            hasUsageStats = true,
            hasOverlay = true,
            appPackageName = "com.aistudio.whalecontrol.sqtv",
            appSigner = "AA:BB:CC:DD",
            adbOwnerCommand = "adb shell dpm set-device-owner com.aistudio.whalecontrol.sqtv/.TvAdminReceiver",
            adbGrantCommands = listOf("adb shell pm grant com.aistudio.whalecontrol.sqtv android.permission.WRITE_SECURE_SETTINGS")
        )

        val report = DiagnosticReportGenerator.generateFullReport(
            device = device,
            devStatus = devStatus,
            permissions = permissions,
            settings = settings,
            features = features,
            privilege = privilege
        )

        assertNotNull(report)
        assertTrue(report.contains("WHALE OS ULTIMATE TV CONTROL CENTER"))
        assertTrue(report.contains("SQ 80 F2 HA"))
        assertTrue(report.contains("10.2.19.2"))
        assertTrue(report.contains("3840x2160"))
        assertTrue(report.contains("adb shell dpm set-device-owner"))
    }

    @Test
    fun testDeviceOwnerAnalysisReportGeneration() {
        val doAnalysis = com.example.model.DeviceOwnerAnalysis(
            currentLevel = com.example.model.UserExecutionLevel.NORMAL_USER,
            isDeviceOwner = false,
            isProfileOwner = false,
            isDeviceAdmin = false,
            isSystemApp = false,
            isPrivilegedApp = false,
            isProvisioned = true,
            userCount = 1,
            accountCount = 0,
            detectedAccountTypes = emptyList(),
            isDeviceOwnerEligible = true,
            blockers = emptyList(),
            dpmAdbCommand = "adb shell dpm set-device-owner com.aistudio.whalecontrol.sqtv/.TvAdminReceiver",
            localLoopbackAdbGuide = "TV loopback test guide",
            capabilitiesUnlocked = listOf("Kiosk" to false),
            verificationLog = "DO TEST LOG"
        )

        val device = com.example.model.DeviceInfo(
            model = "SQ 80 F2 HA",
            manufacturer = "WhaleOS",
            brand = "WhaleTV",
            hardware = "mt5867",
            board = "sq_board",
            product = "sq80_tv",
            device = "sq80",
            androidRelease = "12",
            apiLevel = 31,
            securityPatch = "2024-05-01",
            buildId = "SQ.10.2.19.2",
            buildIncremental = "102192",
            cpuArch = "arm64-v8a",
            supportedAbis = listOf("arm64-v8a"),
            availableProcessors = 4,
            totalRamMb = 1024,
            availableRamMb = 350,
            isLowRamDevice = true,
            ramUsagePercent = 65,
            displayResolution = "3840x2160 px",
            screenDensityDpi = 320,
            refreshRate = 60.0f,
            supportedHdrTypes = listOf("HDR10"),
            isWideColorGamut = true,
            supportedDisplayModesCount = 4,
            isTv = true,
            isLeanback = true,
            hasEthernet = true,
            hasWifi = true,
            hasBluetooth = true,
            uptimeHours = "12.5 saat",
            whaleProperties = mapOf("ro.whale.version" to "10.2.19.2")
        )

        val report = DiagnosticReportGenerator.generateFullReport(
            device = device,
            devStatus = com.example.model.DevOptionsStatus(true, true, "", true, null, ""),
            permissions = emptyList(),
            settings = emptyList(),
            features = emptyList(),
            privilege = com.example.model.PrivilegeInfo(true, false, false, false, false, true, true, true, "com.aistudio.whalecontrol.sqtv", "SIG", "CMD", emptyList()),
            doAnalysis = doAnalysis
        )

        assertTrue(report.contains("DEVICE OWNER (CİHAZ SAHİBİ) VE YÖNETİM ANALİZİ"))
        assertTrue(report.contains("Mevcut Kullanıcı Seviyesi: Normal Kullanıcı"))
        assertTrue(report.contains("DO TEST LOG"))
    }
}

