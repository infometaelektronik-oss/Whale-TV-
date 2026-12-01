package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.provider.Settings
import com.example.data.adb.AdbClient
import com.example.model.DebloatPreset
import com.example.model.DebloatSafetyLevel
import com.example.model.TvAppEntry

object SystemAppDebloater {

    private val SAFE_PKG_REGEX = Regex("^[a-zA-Z0-9._]+$")

    // Açılışta kalmayı (bootloop), sistem arayüzünü, ses/ekran donanımını ve kontrolü
    // kesinlikle bozabilecek paketler kod seviyesinde sert kilitlidir.
    private val HARD_LOCKED_EXACT = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.tv.settings",
        "com.android.tv.launcher",
        "com.google.android.tvlauncher",
        "com.google.android.leanbacklauncher",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.android.webview",
        "com.google.android.webview",
        "com.android.providers.settings",
        "com.android.providers.downloads",
        "com.android.providers.media",
        "com.android.providers.tv",
        "com.android.inputdevices",
        "com.android.keychain",
        "com.android.shell",
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.bluetooth",
        "com.android.networkstack",
        "com.android.captiveportallogin",
        "com.android.dynsystem",
        "com.android.se",
        "com.android.externalstorage",
        "com.android.documentsui",
        "com.android.certinstaller",
        "com.android.vending",
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.google.android.ext.services",
        "com.google.android.ext.shared",
        "com.google.android.tv.remote.service",
        "com.google.android.inputmethod.latin",
        "com.android.inputmethod.latin",
        "com.aistudio.whalecontrol.sqtv"
    )

    private val CORE_VENDOR_PREFIXES = listOf(
        "com.cvte.",
        "com.mediatek.",
        "com.mstar.",
        "com.realtek.",
        "com.droidlogic.",
        "com.amlogic.",
        "com.zeasn.",
        "com.whale.",
        "com.hisilicon."
    )

    private val CRITICAL_NAME_KEYWORDS = listOf(
        "launcher", "systemui", "framework", "hwservice", "overlay",
        "provider", "tuner", "tvinput", "hdmi", "setupwizard",
        "keyguard", "telephony", "inputmethod", "keyboard", "ime.",
        "wifi", "bluetooth", "ethernet", "packageinstaller", "permissioncontroller",
        "webview", "gms", "gsf", "vending"
    )

    // Doğrulanmış güvenli sistem fazlalıkları / telemetri / demo / ekran koruyucular
    private val VERIFIED_SAFE_BLOAT_EXACT = setOf(
        "com.google.android.feedback",
        "com.google.android.partnersetup",
        "com.android.dreams.basic",
        "com.android.dreams.phototable",
        "com.android.printspooler",
        "com.android.bips",
        "com.android.egg",
        "com.google.android.videos",
        "com.google.android.music",
        "com.google.android.play.games",
        "com.google.android.apps.books",
        "com.google.android.apps.magazines",
        "com.google.android.backdrop",
        "com.android.providers.partnerbookmarks",
        "com.google.android.marvin.talkback"
    )

    private val SAFE_BLOAT_KEYWORDS = listOf(
        "retaildemo", "feedback", "bugreport", "partnerbookmarks",
        "printspooler", "dreams.basic", "dreams.phototable", "adservice"
    )

    // İsteğe bağlı medya / OTT uygulamaları (devre dışı bırakılabilir, açılışı etkilemez)
    private val OPTIONAL_MEDIA_PACKAGES = setOf(
        "com.netflix.ninja",
        "com.amazon.amazonvideo.livingroom",
        "com.google.android.youtube.tv",
        "com.google.android.youtube.tvmusic",
        "com.google.android.apps.youtube.kids",
        "com.disney.disneyplus",
        "com.spotify.tv.android",
        "com.google.android.tts"
    )

    fun classifyPackage(
        packageName: String,
        isSystemApp: Boolean,
        protectedDynamicPackages: Set<String> = emptySet()
    ): Pair<DebloatSafetyLevel, String> {
        val lower = packageName.lowercase()

        if (lower in HARD_LOCKED_EXACT || lower in protectedDynamicPackages) {
            return DebloatSafetyLevel.CRITICAL_LOCKED to "Açılış / Sistem Kontrol Çekirdeği (Kilitli)"
        }

        if (lower in VERIFIED_SAFE_BLOAT_EXACT) {
            return DebloatSafetyLevel.SAFE_BLOAT to "Güvenli Sistem Fazlalığı / Telemetri (Devre Dışı Bırakılabilir)"
        }

        if (lower in OPTIONAL_MEDIA_PACKAGES) {
            return DebloatSafetyLevel.OPTIONAL_USER to "İsteğe Bağlı Medya / OTT Uygulaması (RAM Tasarrufu Sağlar)"
        }

        if (CRITICAL_NAME_KEYWORDS.any { lower.contains(it) } ||
            CORE_VENDOR_PREFIXES.any { lower.startsWith(it) }
        ) {
            return DebloatSafetyLevel.CRITICAL_LOCKED to "Üretici Panel / TV Donanım / Sistem Bileşeni (Kilitli)"
        }

        if (SAFE_BLOAT_KEYWORDS.any { lower.contains(it) }) {
            return DebloatSafetyLevel.SAFE_BLOAT to "Güvenli Demo / Telemetri / Yardımcı Modül"
        }

        return if (!isSystemApp) {
            DebloatSafetyLevel.OPTIONAL_USER to "Kullanıcı / Sonradan Kurulan Uygulama"
        } else {
            // Bilinmeyen tüm sistem paketleri güvenlik gereği kilitli kalır (Fail-Safe)
            DebloatSafetyLevel.CRITICAL_LOCKED to "Doğrulanmamış Sistem Paketi (Bootloop Koruması İçin Kilitli)"
        }
    }

    fun scanLocalPackages(context: Context): List<TvAppEntry> {
        val pm = context.packageManager
        val protectedDynamic = collectProtectedDynamicPackages(context)

        val packages = try {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(PackageManager.MATCH_UNINSTALLED_PACKAGES)
        } catch (_: Exception) {
            try {
                pm.getInstalledPackages(0)
            } catch (_: Exception) {
                emptyList()
            }
        }

        return packages.map { pkg ->
            val appInfo = pkg.applicationInfo
            val isSystem = appInfo != null && ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0)
            val isEnabled = appInfo?.enabled ?: true
            val label = try {
                appInfo?.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg.packageName
            } catch (_: Exception) {
                pkg.packageName
            }

            val (level, reason) = classifyPackage(pkg.packageName, isSystem, protectedDynamic)
            TvAppEntry(
                packageName = pkg.packageName,
                appName = label,
                isSystemApp = isSystem,
                isEnabled = isEnabled,
                safetyLevel = level,
                safetyReason = reason
            )
        }.sortedWith(
            compareBy<TvAppEntry> {
                when (it.safetyLevel) {
                    DebloatSafetyLevel.SAFE_BLOAT -> 0
                    DebloatSafetyLevel.OPTIONAL_USER -> 1
                    DebloatSafetyLevel.CRITICAL_LOCKED -> 2
                }
            }.thenBy { it.appName.lowercase() }
        )
    }

    suspend fun fetchRemotePackagesViaAdb(
        adbClient: AdbClient,
        ip: String,
        port: Int
    ): Result<List<TvAppEntry>> {
        val sysRes = adbClient.executeCommand(ip, port, "pm list packages -s")
        if (!sysRes.isSuccess) {
            return Result.failure(Exception(sysRes.errorMessage ?: "Uzak TV paketleri okunamadı"))
        }
        val allRes = adbClient.executeCommand(ip, port, "pm list packages -u")
        val disabledRes = adbClient.executeCommand(ip, port, "pm list packages -d")
        val remoteProtected = collectRemoteProtectedPackages(adbClient, ip, port)

        val systemSet = parsePmListOutput(sysRes.output)
        val allSet = if (allRes.isSuccess) parsePmListOutput(allRes.output) else systemSet
        val disabledSet = if (disabledRes.isSuccess) parsePmListOutput(disabledRes.output) else emptySet()

        val list = (allSet + systemSet).map { pkg ->
            val isSys = pkg in systemSet
            val isEnabled = pkg !in disabledSet
            val (level, reason) = classifyPackage(pkg, isSys, remoteProtected)
            val friendlyName = pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
            TvAppEntry(
                packageName = pkg,
                appName = "$friendlyName ($pkg)",
                isSystemApp = isSys,
                isEnabled = isEnabled,
                safetyLevel = level,
                safetyReason = reason
            )
        }.sortedWith(
            compareBy<TvAppEntry> {
                when (it.safetyLevel) {
                    DebloatSafetyLevel.SAFE_BLOAT -> 0
                    DebloatSafetyLevel.OPTIONAL_USER -> 1
                    DebloatSafetyLevel.CRITICAL_LOCKED -> 2
                }
            }.thenBy { it.packageName }
        )
        return Result.success(list)
    }

    private fun parsePmListOutput(raw: String): Set<String> {
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:").trim() }
            .filter { SAFE_PKG_REGEX.matches(it) }
            .toSet()
    }

    fun getPresets(apps: List<TvAppEntry>): List<DebloatPreset> {
        val activeSafeBloat = apps.filter {
            it.isEnabled && it.safetyLevel == DebloatSafetyLevel.SAFE_BLOAT
        }.map { it.packageName }

        val activeLightMedia = apps.filter {
            it.isEnabled && (
                it.safetyLevel == DebloatSafetyLevel.SAFE_BLOAT ||
                    it.packageName.lowercase() in OPTIONAL_MEDIA_PACKAGES
                )
        }.map { it.packageName }

        return listOf(
            DebloatPreset(
                id = "preset_core_tv",
                title = "Sadece Temel TV / Akıcı Mod (Güvenli Bloatware)",
                description = "Telemetri, geri bildirim, yazıcı arka planı, demo ve kullanılmayan stok fazlalıkları dondurur. Açılış ve TV donanımına kesinlikle dokunmaz.",
                badge = "EN GÜVENLİ (1 GB RAM)",
                targetPackages = activeSafeBloat
            ),
            DebloatPreset(
                id = "preset_ultra_light",
                title = "Ultra Hafif RAM Modu (Bloat + Ön Yüklü OTT)",
                description = "Güvenli fazlalıklara ek olarak ön yüklü Netflix/Prime/YouTube Kids/Play Müzik arka plan servislerini dondurur. İstediğiniz uygulamayı tek tıkla geri açabilirsiniz.",
                badge = "MAKSİMUM RAM TASARRUFU",
                targetPackages = activeLightMedia
            )
        )
    }

    fun buildDisableCommand(packageName: String, protectedDynamic: Set<String> = emptySet()): Result<String> {
        if (!SAFE_PKG_REGEX.matches(packageName)) {
            return Result.failure(Exception("Geçersiz paket adı: $packageName"))
        }
        val (level, reason) = classifyPackage(packageName, isSystemApp = true, protectedDynamicPackages = protectedDynamic)
        if (level == DebloatSafetyLevel.CRITICAL_LOCKED) {
            return Result.failure(Exception("Korumalı Sistem Paketi: '$packageName' devre dışı bırakılamaz ($reason)."))
        }
        return Result.success("pm disable-user --user 0 $packageName && am force-stop $packageName")
    }

    fun buildRestoreCommand(packageName: String): Result<String> {
        if (!SAFE_PKG_REGEX.matches(packageName)) {
            return Result.failure(Exception("Geçersiz paket adı: $packageName"))
        }
        return Result.success("cmd package install-existing $packageName ; pm enable $packageName")
    }

    suspend fun disablePackageViaAdb(
        context: Context,
        adbClient: AdbClient,
        ip: String,
        port: Int,
        packageName: String
    ): Result<String> {
        val protectedDynamic = collectProtectedDynamicPackages(context) +
            if (ip != "127.0.0.1" && ip != "localhost") collectRemoteProtectedPackages(adbClient, ip, port) else emptySet()
        val cmd = buildDisableCommand(packageName, protectedDynamic).getOrElse { return Result.failure(it) }
        val res = adbClient.executeCommand(ip, port, cmd)
        return if (res.isSuccess) {
            ControlPreferencesStore.recordDebloatedPackages(context, listOf(packageName))
            Result.success("'$packageName' güvenle devre dışı bırakıldı (Arka plan RAM kullanımı durduruldu).\n${res.output}")
        } else {
            Result.failure(Exception("Devre dışı bırakılamadı: ${res.errorMessage}"))
        }
    }

    suspend fun restorePackageViaAdb(
        context: Context,
        adbClient: AdbClient,
        ip: String,
        port: Int,
        packageName: String
    ): Result<String> {
        val cmd = buildRestoreCommand(packageName).getOrElse { return Result.failure(it) }
        val res = adbClient.executeCommand(ip, port, cmd)
        return if (res.isSuccess) {
            ControlPreferencesStore.removeFromDebloatHistory(context, packageName)
            Result.success("'$packageName' yeniden etkinleştirildi ve geri yüklendi.\n${res.output}")
        } else {
            Result.failure(Exception("Geri yüklenemedi: ${res.errorMessage}"))
        }
    }

    suspend fun applyPresetViaAdb(
        context: Context,
        adbClient: AdbClient,
        ip: String,
        port: Int,
        packages: List<String>
    ): Result<String> {
        val protectedDynamic = collectProtectedDynamicPackages(context) +
            if (ip != "127.0.0.1" && ip != "localhost") collectRemoteProtectedPackages(adbClient, ip, port) else emptySet()
        val safeCommands = mutableListOf<String>()
        val appliedPkgs = mutableListOf<String>()

        for (pkg in packages) {
            val cmdRes = buildDisableCommand(pkg, protectedDynamic)
            if (cmdRes.isSuccess) {
                safeCommands.add(cmdRes.getOrThrow())
                appliedPkgs.add(pkg)
            }
        }

        if (appliedPkgs.isEmpty()) {
            return Result.success("Devre dışı bırakılacak uygun paket kalmadı; TV zaten hafifletilmiş durumda.")
        }

        val fullScript = safeCommands.joinToString(" ; ")
        val res = adbClient.executeCommand(ip, port, fullScript)
        return if (res.isSuccess) {
            ControlPreferencesStore.recordDebloatedPackages(context, appliedPkgs)
            Result.success("${appliedPkgs.size} güvenli paket devre dışı bırakıldı.\nKurtarma butonu ile istediğiniz zaman geri açabilirsiniz.")
        } else {
            Result.failure(Exception("Profil uygulanamadı: ${res.errorMessage}"))
        }
    }

    suspend fun restorePackagesBatchViaAdb(
        context: Context,
        adbClient: AdbClient,
        ip: String,
        port: Int,
        packages: List<String>
    ): Result<String> {
        if (packages.isEmpty()) {
            return Result.success("Geri yüklenecek bekleyen işlem kaydı bulunmuyor.")
        }
        val cmds = packages.mapNotNull { buildRestoreCommand(it).getOrNull() }
        val fullScript = cmds.joinToString(" ; ")
        val res = adbClient.executeCommand(ip, port, fullScript)
        return if (res.isSuccess) {
            ControlPreferencesStore.clearDebloatHistory(context)
            Result.success("Kurtarma Tamamlandı: ${cmds.size} paket yeniden etkinleştirildi.")
        } else {
            Result.failure(Exception("Toplu geri yükleme başarısız: ${res.errorMessage}"))
        }
    }

    fun collectProtectedDynamicPackages(context: Context): Set<String> {
        val set = mutableSetOf<String>()
        try {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = context.packageManager.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            resolved.forEach { info ->
                info.activityInfo?.packageName?.lowercase()?.let { set.add(it) }
            }
        } catch (_: Exception) {}

        try {
            val defaultIme = Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            defaultIme?.substringBefore('/')?.lowercase()?.takeIf { it.isNotBlank() }?.let { set.add(it) }
            val enabledImes = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_INPUT_METHODS)
            enabledImes?.split(':')?.forEach { entry ->
                entry.substringBefore('/').lowercase().takeIf { it.isNotBlank() }?.let { set.add(it) }
            }
        } catch (_: Exception) {}

        return set
    }

    private suspend fun collectRemoteProtectedPackages(
        adbClient: AdbClient,
        ip: String,
        port: Int
    ): Set<String> {
        return try {
            val res = adbClient.executeCommand(
                ip,
                port,
                "pm resolve-activity -a android.intent.action.MAIN -c android.intent.category.HOME ; settings get secure default_input_method ; settings get secure enabled_input_methods"
            )
            if (!res.isSuccess) return emptySet()
            val set = mutableSetOf<String>()
            val pkgSlashRegex = Regex("""([a-zA-Z0-9._]+)/[a-zA-Z0-9._$]+""")
            val pkgEqRegex = Regex("""packageName=([a-zA-Z0-9._]+)""")
            res.output.lineSequence().forEach { line ->
                pkgEqRegex.findAll(line).forEach { m ->
                    val pkg = m.groupValues[1].lowercase()
                    if (SAFE_PKG_REGEX.matches(pkg)) set.add(pkg)
                }
                line.split(':').forEach { part ->
                    pkgSlashRegex.findAll(part).forEach { m ->
                        val pkg = m.groupValues[1].lowercase()
                        if (SAFE_PKG_REGEX.matches(pkg)) set.add(pkg)
                    }
                }
            }
            set
        } catch (_: Exception) {
            emptySet()
        }
    }
}
