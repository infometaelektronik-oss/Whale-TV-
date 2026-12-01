package com.example.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import com.example.model.SettingsCategory
import com.example.model.SettingsTarget

object SettingsScanner {

    @Volatile
    private var cachedTargets: List<SettingsTarget>? = null

    fun scanAllSettings(context: Context, forceRefresh: Boolean = false): List<SettingsTarget> {
        if (!forceRefresh) {
            cachedTargets?.let { return it }
        }
        val pm = context.packageManager
        val predefined = getPredefinedTargets().map { target ->
            val intent = createIntent(target)
            val resolveInfo = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            val isResolvable = resolveInfo != null
            val resolvedComponent = resolveInfo?.activityInfo?.let { "${it.packageName}/${it.name}" }

            target.copy(
                isResolvable = isResolvable,
                resolvedComponent = resolvedComponent
            )
        }

        val dynamicTargets = scanDynamicVendorSettings(context)
        val existingIds = predefined.map { it.id }.toSet()
        val existingComponents = predefined.mapNotNull { it.resolvedComponent }.toSet()

        val filteredDynamic = dynamicTargets.filter {
            it.id !in existingIds && (it.resolvedComponent == null || it.resolvedComponent !in existingComponents)
        }

        val result = predefined + filteredDynamic
        cachedTargets = result
        return result
    }

    private val blockedFactoryKeywords = listOf(
        "hkcfac", "factory", "facmode", "engineer", "aging",
        "shipping", "calibration", "burnin", "autotest", "service_mode"
    )

    internal fun isSafeVendorTarget(packageName: String, activityName: String): Boolean {
        val pkgLower = packageName.lowercase()
        val actLower = activityName.lowercase()
        return blockedFactoryKeywords.none { pkgLower.contains(it) || actLower.contains(it) }
    }

    private fun scanDynamicVendorSettings(context: Context): List<SettingsTarget> {
        val pm = context.packageManager
        val discovered = mutableListOf<SettingsTarget>()

        try {
            val packages = pm.getInstalledPackages(PackageManager.GET_ACTIVITIES)
            val targetKeywords = listOf("whale", "zeasn", "mstar", "droidlogic", "mediatek", "realtek", "tv.setting", "tvsettings", "tvmenu", "tuner")
            val activityKeywords = listOf("setting", "display", "sound", "picture", "audio", "panel", "pq", "developer", "config", "mode")

            for (pkg in packages) {
                val pkgNameLower = pkg.packageName.lowercase()
                if (blockedFactoryKeywords.any { pkgNameLower.contains(it) }) continue
                val isTargetVendor = targetKeywords.any { pkgNameLower.contains(it) }

                if (isTargetVendor && pkg.activities != null) {
                    for (act in pkg.activities) {
                        val actNameLower = act.name.lowercase()
                        if (blockedFactoryKeywords.any { actNameLower.contains(it) }) continue
                        val matchesActivity = activityKeywords.any { actNameLower.contains(it) }

                        if (matchesActivity) {
                            val shortName = act.name.substringAfterLast('.')
                            val label = try {
                                act.loadLabel(pm)?.toString()
                            } catch (_: Exception) {
                                null
                            } ?: shortName

                            val isExported = act.exported

                            discovered.add(
                                SettingsTarget(
                                    id = "dyn_${pkg.packageName}_${shortName}",
                                    title = "$label ($shortName)",
                                    category = SettingsCategory.VENDOR_HIDDEN,
                                    description = "Dinamik Tespit Edilen TV Menüsü (${pkg.packageName}). " +
                                            if (isExported) "Doğrudan açılabilir." else "Üretici korumalı (ADB am start ile açılabilir).",
                                    intentAction = Intent.ACTION_MAIN,
                                    targetPackage = pkg.packageName,
                                    targetActivity = act.name,
                                    isResolvable = isExported,
                                    resolvedComponent = "${pkg.packageName}/${act.name}",
                                    isVendorOrHidden = true
                                )
                            )
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Fallback gracefully if package manager query fails
        }

        return discovered
    }

    fun launchSetting(context: Context, target: SettingsTarget): Result<String> {
        return try {
            val intent = createIntent(target)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            Result.success("'${target.title}' başarıyla açıldı.")
        } catch (e: SecurityException) {
            val adbCmd = getAdbLaunchCommand(target)
            Result.failure(Exception("Üretici Koruması: Bu menü normal uygulamalara kapalı. ADB Remote sekmesinden şu komutla açabilirsiniz:\n$adbCmd"))
        } catch (e: Exception) {
            val adbCmd = getAdbLaunchCommand(target)
            Result.failure(Exception("Açılamadı: ${e.localizedMessage ?: "Aktivite bulunamadı"}\nAlternatif ADB komutu: $adbCmd"))
        }
    }

    fun getAdbLaunchCommand(target: SettingsTarget): String {
        return if (!target.targetPackage.isNullOrEmpty() && !target.targetActivity.isNullOrEmpty()) {
            "am start -n ${target.targetPackage}/${target.targetActivity}"
        } else if (!target.targetPackage.isNullOrEmpty()) {
            "am start -a ${target.intentAction} -p ${target.targetPackage}"
        } else {
            "am start -a ${target.intentAction}"
        }
    }

    private fun createIntent(target: SettingsTarget): Intent {
        val intent = Intent(target.intentAction)
        if (!target.targetPackage.isNullOrEmpty() && !target.targetActivity.isNullOrEmpty()) {
            intent.component = ComponentName(target.targetPackage, target.targetActivity)
        } else if (!target.targetPackage.isNullOrEmpty()) {
            intent.setPackage(target.targetPackage)
        }
        return intent
    }

    private fun getPredefinedTargets(): List<SettingsTarget> {
        return listOf(
            // --- Standart Sistem Ayarları ---
            SettingsTarget(
                id = "std_dev_options",
                title = "Geliştirici Seçenekleri",
                category = SettingsCategory.STANDARD,
                description = "USB/Ağ hata ayıklama, animasyon hızları ve arka plan işlem sınırları.",
                intentAction = Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
            ),
            SettingsTarget(
                id = "std_all_apps",
                title = "Uygulama Yöneticisi (Tüm Uygulamalar)",
                category = SettingsCategory.STANDARD,
                description = "Yüklü TV uygulamalarını inceleme, önbellek temizleme ve zorla durdurma.",
                intentAction = Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS
            ),
            SettingsTarget(
                id = "std_storage",
                title = "Dahili Depolama Ayarları",
                category = SettingsCategory.STANDARD,
                description = "TV flaş hafızası, USB diskler ve boş alan durumu.",
                intentAction = Settings.ACTION_INTERNAL_STORAGE_SETTINGS
            ),
            SettingsTarget(
                id = "std_display",
                title = "Ekran ve Görüntü Ayarları",
                category = SettingsCategory.STANDARD,
                description = "TV çözünürlüğü, parlaklık, ekran koruyucu ve uyku modu.",
                intentAction = Settings.ACTION_DISPLAY_SETTINGS
            ),
            SettingsTarget(
                id = "std_sound",
                title = "Ses ve Çıkış Ayarları",
                category = SettingsCategory.STANDARD,
                description = "TV hoparlörleri, SPDIF optik çıkış, HDMI-ARC ve ses modları.",
                intentAction = Settings.ACTION_SOUND_SETTINGS
            ),
            SettingsTarget(
                id = "std_network",
                title = "Ağ ve İnternet Ayarları",
                category = SettingsCategory.STANDARD,
                description = "Ethernet LAN kablosu, Wi-Fi ağları ve IP yapılandırması.",
                intentAction = Settings.ACTION_WIRELESS_SETTINGS
            ),
            SettingsTarget(
                id = "std_wifi",
                title = "Wi-Fi Bağlantı Yöneticisi",
                category = SettingsCategory.STANDARD,
                description = "Kablosuz ağları tarama, bağlanma ve sinyal kalitesi.",
                intentAction = Settings.ACTION_WIFI_SETTINGS
            ),
            SettingsTarget(
                id = "std_bluetooth",
                title = "Bluetooth ve TV Kumandaları",
                category = SettingsCategory.STANDARD,
                description = "Bluetooth kumanda, soundbar, kulaklık ve klavye eşleştirme.",
                intentAction = Settings.ACTION_BLUETOOTH_SETTINGS
            ),
            SettingsTarget(
                id = "std_accessibility",
                title = "Erişilebilirlik Menüsü",
                category = SettingsCategory.STANDARD,
                description = "Yüksek kontrast, ekran okuyucu ve TV tuş atamaları.",
                intentAction = Settings.ACTION_ACCESSIBILITY_SETTINGS
            ),
            SettingsTarget(
                id = "std_locale",
                title = "Dil ve Bölge Seçimi",
                category = SettingsCategory.STANDARD,
                description = "Sistem arayüz dili ve klavye düzeni.",
                intentAction = Settings.ACTION_LOCALE_SETTINGS
            ),
            SettingsTarget(
                id = "std_datetime",
                title = "Tarih ve Saat Ayarları",
                category = SettingsCategory.STANDARD,
                description = "NTP ağ saati eşitleme ve saat dilimi yönetimi.",
                intentAction = Settings.ACTION_DATE_SETTINGS
            ),
            SettingsTarget(
                id = "std_notifications",
                title = "Bildirim Yönetimi",
                category = SettingsCategory.STANDARD,
                description = "Uygulama bildirimleri ve rahatsız etmeyin modları.",
                intentAction = Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS
            ),
            SettingsTarget(
                id = "std_unknown_sources",
                title = "Bilinmeyen Kaynaklar (APK Yükleme)",
                category = SettingsCategory.STANDARD,
                description = "Harici APK ve uygulama yükleme izinlerini yönetme.",
                intentAction = Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES
            ),
            SettingsTarget(
                id = "std_device_info",
                title = "Cihaz Bilgisi ve Hakkında",
                category = SettingsCategory.STANDARD,
                description = "Model, Whale OS / Android sürümü ve derleme numarası.",
                intentAction = Settings.ACTION_DEVICE_INFO_SETTINGS
            ),
            SettingsTarget(
                id = "std_system_update",
                title = "Sistem Güncelleme Menüsü",
                category = SettingsCategory.STANDARD,
                description = "Whale OS OTA firmware güncellemelerini denetleme ekranı.",
                intentAction = "android.settings.SYSTEM_UPDATE_SETTINGS"
            ),
            SettingsTarget(
                id = "std_power",
                title = "Güç ve Enerji Yönetimi",
                category = SettingsCategory.STANDARD,
                description = "Otomatik kapanma, eko modu ve bekleme (standby) ayarları.",
                intentAction = Intent.ACTION_POWER_USAGE_SUMMARY
            ),
            SettingsTarget(
                id = "std_home_launcher",
                title = "Başlatıcı (Launcher) Tercihi",
                category = SettingsCategory.STANDARD,
                description = "Varsayılan TV ana ekran başlatıcısını seçme ekranı.",
                intentAction = Settings.ACTION_HOME_SETTINGS
            ),

            // --- Android TV & Whale OS Sistem Aktiviteleri ---
            SettingsTarget(
                id = "tv_main_settings",
                title = "Android TV Ana Ayarlar Paneli",
                category = SettingsCategory.TV_SYSTEM,
                description = "Leanback tabanlı yerel TV arayüz ayarları.",
                intentAction = Intent.ACTION_MAIN,
                targetPackage = "com.android.tv.settings",
                targetActivity = "com.android.tv.settings.MainSettings",
                isVendorOrHidden = true
            ),
            SettingsTarget(
                id = "tv_dev_activity",
                title = "Android TV Gizli Geliştirici Aktivitesi",
                category = SettingsCategory.TV_SYSTEM,
                description = "TV arayüzüne özel gömülü geliştirici ayar sayfası.",
                intentAction = Intent.ACTION_MAIN,
                targetPackage = "com.android.tv.settings",
                targetActivity = "com.android.tv.settings.system.DevelopmentActivity",
                isVendorOrHidden = true
            ),
            SettingsTarget(
                id = "tv_display_activity",
                title = "Android TV Gelişmiş Görüntü Paneli",
                category = SettingsCategory.TV_SYSTEM,
                description = "HDMI renk alanı, HDR formatları ve ekran ölçekleme.",
                intentAction = Intent.ACTION_MAIN,
                targetPackage = "com.android.tv.settings",
                targetActivity = "com.android.tv.settings.device.display.DisplayActivity",
                isVendorOrHidden = true
            ),
            SettingsTarget(
                id = "tv_sound_activity",
                title = "Android TV Gelişmiş Ses Paneli",
                category = SettingsCategory.TV_SYSTEM,
                description = "Dolby ses geçişi (passthrough), surround modları ve gecikme ayarı.",
                intentAction = Intent.ACTION_MAIN,
                targetPackage = "com.android.tv.settings",
                targetActivity = "com.android.tv.settings.device.sound.SoundActivity",
                isVendorOrHidden = true
            ),
            SettingsTarget(
                id = "tv_inputs_activity",
                title = "TV Girişleri (HDMI / AV / Komponent)",
                category = SettingsCategory.TV_SYSTEM,
                description = "HDMI 1, HDMI 2 (eARC), AV girişleri ve CEC kontrol yöneticisi.",
                intentAction = Intent.ACTION_MAIN,
                targetPackage = "com.android.tv.settings",
                targetActivity = "com.android.tv.settings.inputs.InputsActivity",
                isVendorOrHidden = true
            ),

            // --- Üretici ve Whale OS Gizli / Fabrika Menüleri ---
            SettingsTarget(
                id = "whale_zeasn_settings",
                title = "Whale OS / Zeasn Sistem Ayarları",
                category = SettingsCategory.VENDOR_HIDDEN,
                description = "Whale OS ekosistemine özgü özel TV arayüz aktivitesi.",
                intentAction = Intent.ACTION_MAIN,
                targetPackage = "com.zeasn.whale.settings",
                isVendorOrHidden = true
            ),
            SettingsTarget(
                id = "whale_tv_settings",
                title = "Whale TV Özel Ayarlar Paketi",
                category = SettingsCategory.VENDOR_HIDDEN,
                description = "SQ 80 F2 HA televizyonunun üretici yapılandırma menüsü.",
                intentAction = Intent.ACTION_MAIN,
                targetPackage = "com.whale.tv.settings",
                isVendorOrHidden = true
            ),
            SettingsTarget(
                id = "mstar_tv_settings",
                title = "MStar / MediaTek TV Donanım Menüsü",
                category = SettingsCategory.VENDOR_HIDDEN,
                description = "MStar tabanlı TV kartları için doğrudan görüntü ve panel ayarları.",
                intentAction = Intent.ACTION_MAIN,
                targetPackage = "com.mstar.tv.setting",
                isVendorOrHidden = true
            ),
            SettingsTarget(
                id = "droidlogic_settings",
                title = "Amlogic / DroidLogic TV Ayarları",
                category = SettingsCategory.VENDOR_HIDDEN,
                description = "Amlogic TV SoC'ları için PQ (Görüntü Kalitesi) ve ses motoru.",
                intentAction = Intent.ACTION_MAIN,
                targetPackage = "com.droidlogic.tv.settings",
                isVendorOrHidden = true
            )
        )
    }
}
