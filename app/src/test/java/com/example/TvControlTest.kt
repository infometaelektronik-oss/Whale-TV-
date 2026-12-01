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

    @Test
    fun testAdbAospPublicKeyAndSignatureFormat() {
        val kpg = java.security.KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048)
        val keyPair = kpg.generateKeyPair()
        val pubKey = keyPair.public as java.security.interfaces.RSAPublicKey

        val encodedStruct = com.example.data.adb.AdbKeyHelper.encodeAndroidAdbPublicKey(pubKey)
        org.junit.Assert.assertEquals(524, encodedStruct.size)

        val buf = java.nio.ByteBuffer.wrap(encodedStruct).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        val keyWords = buf.int
        val n0Inv = buf.int
        org.junit.Assert.assertEquals(64, keyWords)

        // Verify n0Inv property: (modulus * (-n0Inv)) mod 2^32 == 1
        val n0 = pubKey.modulus.mod(java.math.BigInteger.ONE.shiftLeft(32))
        val negN0Inv = java.math.BigInteger.valueOf(-(n0Inv.toLong() and 0xFFFFFFFFL))
        val check = n0.multiply(negN0Inv).mod(java.math.BigInteger.ONE.shiftLeft(32))
        org.junit.Assert.assertEquals(java.math.BigInteger.ONE, check)

        buf.position(520)
        val exponent = buf.int
        org.junit.Assert.assertEquals(pubKey.publicExponent.toInt(), exponent)

        // Verify signToken matches PKCS#1 v1.5 + SHA-1 DigestInfo expected by adbd
        val token = ByteArray(20) { (it + 1).toByte() }
        val signature = com.example.data.adb.AdbKeyHelper.signToken(token, keyPair)
        org.junit.Assert.assertEquals(256, signature.size)

        val verifier = javax.crypto.Cipher.getInstance("RSA/ECB/PKCS1Padding")
        verifier.init(javax.crypto.Cipher.DECRYPT_MODE, pubKey)
        val recovered = verifier.doFinal(signature)
        org.junit.Assert.assertEquals(35, recovered.size)
        val recoveredToken = recovered.copyOfRange(15, 35)
        org.junit.Assert.assertArrayEquals(token, recoveredToken)
    }

    @Test
    fun testTvSafetyGuaranteesAcrossManagers() {
        // 1. TvTuningManager: no experimental setprop debug. or 0.0 animation scale, must include reset
        val profiles = com.example.data.TvTuningManager.getAvailableProfiles()
        assertTrue(profiles.any { it.id == "profile_reset_default" })
        for (p in profiles) {
            for (cmd in p.commands) {
                org.junit.Assert.assertFalse(cmd.contains("debug.composition.type"))
                org.junit.Assert.assertFalse(cmd.contains("debug.hwui.renderer"))
                org.junit.Assert.assertFalse(cmd.contains("scale 0.0"))
            }
        }

        // 2. ExtremeTvManager: no deprecated wm overscan, no launching hkcfac on exit
        val features = com.example.data.ExtremeTvManager.getExtremeFeatures()
        assertTrue(features.any { it.id == "display_reset_safe" })
        for (f in features) {
            org.junit.Assert.assertFalse(f.command.contains("wm overscan"))
            org.junit.Assert.assertFalse(f.command.contains("am start -n com.cvte.tv.hkcfac"))
        }

        // 3. SettingsScanner: factory/engineering packages and activities must be blocked
        org.junit.Assert.assertFalse(com.example.data.SettingsScanner.isSafeVendorTarget("com.cvte.tv.hkcfac", "MainActivity"))
        org.junit.Assert.assertFalse(com.example.data.SettingsScanner.isSafeVendorTarget("com.mediatek.engineermode", "EngineerMode"))
        org.junit.Assert.assertFalse(com.example.data.SettingsScanner.isSafeVendorTarget("com.mstar.tv.setting", "FactoryMenuActivity"))
        assertTrue(com.example.data.SettingsScanner.isSafeVendorTarget("com.zeasn.whale.settings", "DisplaySettingsActivity"))

        // 4. SettingsDbManager: blocked critical keys & injection rejection
        assertTrue(com.example.data.SettingsDbManager.validateSettingKey("user_setup_complete").isFailure)
        assertTrue(com.example.data.SettingsDbManager.validateSettingKey("device_provisioned").isFailure)
        assertTrue(com.example.data.SettingsDbManager.validateSettingKey("android_id").isFailure)
        assertTrue(com.example.data.SettingsDbManager.validateSettingKey("foo; rm -rf /").isFailure)
        assertTrue(com.example.data.SettingsDbManager.validateSettingKey("window_animation_scale").isSuccess)
    }

    @Test
    fun testSystemAppDebloaterBootloopProtection() {
        val criticalPackages = listOf(
            "android",
            "com.android.systemui",
            "com.android.tv.settings",
            "com.android.tv.launcher",
            "com.cvte.tv.service",
            "com.mediatek.tvinput",
            "com.zeasn.whale.launcher",
            "com.aistudio.whalecontrol.sqtv",
            "com.unknown.oem.daemon"
        )
        for (pkg in criticalPackages) {
            val (level, _) = com.example.data.SystemAppDebloater.classifyPackage(pkg, isSystemApp = true)
            org.junit.Assert.assertEquals("Expected $pkg to be CRITICAL_LOCKED", com.example.model.DebloatSafetyLevel.CRITICAL_LOCKED, level)
            assertTrue("Disable must fail for $pkg", com.example.data.SystemAppDebloater.buildDisableCommand(pkg).isFailure)
        }

        // Dynamic protected launcher / IME
        val dynamicSet = setOf("com.custom.myhome")
        val (dynLevel, _) = com.example.data.SystemAppDebloater.classifyPackage("com.custom.myhome", isSystemApp = false, protectedDynamicPackages = dynamicSet)
        org.junit.Assert.assertEquals(com.example.model.DebloatSafetyLevel.CRITICAL_LOCKED, dynLevel)
        assertTrue(com.example.data.SystemAppDebloater.buildDisableCommand("com.custom.myhome", dynamicSet).isFailure)

        // Verified safe bloatware
        val (bloatLevel, _) = com.example.data.SystemAppDebloater.classifyPackage("com.google.android.feedback", isSystemApp = true)
        org.junit.Assert.assertEquals(com.example.model.DebloatSafetyLevel.SAFE_BLOAT, bloatLevel)
        val disableCmd = com.example.data.SystemAppDebloater.buildDisableCommand("com.google.android.feedback")
        assertTrue(disableCmd.isSuccess)
        assertTrue(disableCmd.getOrThrow().contains("pm disable-user --user 0 com.google.android.feedback"))

        // Instant restore command check
        val restoreCmd = com.example.data.SystemAppDebloater.buildRestoreCommand("com.google.android.feedback")
        assertTrue(restoreCmd.isSuccess)
        assertTrue(restoreCmd.getOrThrow().contains("pm enable com.google.android.feedback"))
    }

    @Test
    fun testMacrosAndMediaShortcuts() {
        val macros = com.example.data.DiagnosticsSnapshotManager.getBuiltInMacros(setOf("macro_tv_input"))
        assertTrue(macros.size >= 6)
        assertTrue(macros.first().id == "macro_tv_input" && macros.first().isFavorite)

        val shortcuts = com.example.data.MediaPanelManager.getAudioDebugShortcuts()
        assertTrue(shortcuts.any { it.id == "audio_eq_panel" })
        assertTrue(shortcuts.any { it.id == "tv_sound_advanced" })
    }
}


