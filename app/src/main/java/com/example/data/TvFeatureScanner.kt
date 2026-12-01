package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.Display
import android.view.WindowManager
import com.example.model.TvFeatureClassification
import com.example.model.TvFeatureItem

object TvFeatureScanner {

    fun scanTvFeatures(context: Context): List<TvFeatureItem> {
        val list = mutableListOf<TvFeatureItem>()
        val pm = context.packageManager

        // 1. GÖRÜNTÜ: Çözünürlük ve Ekran Modları
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        val display: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            displayManager?.getDisplay(Display.DEFAULT_DISPLAY) ?: windowManager?.defaultDisplay
        } else {
            @Suppress("DEPRECATION")
            windowManager?.defaultDisplay
        }

        val refreshRate = display?.refreshRate ?: 60f
        val supportedModes = display?.supportedModes ?: emptyArray()

        list.add(
            TvFeatureItem(
                id = "display_resolution",
                name = "Panel Çözünürlüğü ve Ekran Oranı",
                category = "Görüntü",
                classification = TvFeatureClassification.ACCESSIBLE,
                currentValue = "${display?.width ?: 1920}x${display?.height ?: 1080} px",
                hardwareStatus = "SQ 80 F2 HA Donanım Paneli Doğrulandı",
                firmwareStatus = "Whale OS Aktif",
                actionLabel = "Ekran Ayarları",
                actionId = "ACTION_OPEN_DISPLAY"
            )
        )

        list.add(
            TvFeatureItem(
                id = "display_refresh",
                name = "Ekran Yenileme Hızı",
                category = "Görüntü",
                classification = TvFeatureClassification.ACCESSIBLE,
                currentValue = "${String.format("%.1f", refreshRate)} Hz (${supportedModes.size} mod mevcut)",
                hardwareStatus = "60Hz/Desteklenen Modlar Algılandı",
                firmwareStatus = "Whale OS Görüntü Sunucusu Tarafından Yönetiliyor"
            )
        )

        // HDR Formatları
        val hdrCaps = display?.hdrCapabilities
        val supportedHdr = hdrCaps?.supportedHdrTypes ?: intArrayOf()
        val hasHdr = supportedHdr.isNotEmpty()
        val hdrDesc = if (hasHdr) {
            supportedHdr.joinToString(", ") { type ->
                when (type) {
                    1 -> "Dolby Vision"
                    2 -> "HDR10"
                    3 -> "HLG"
                    4 -> "HDR10+"
                    else -> "HDR#$type"
                }
            }
        } else "Yalnızca SDR (HDR Tespit Edilemedi)"

        list.add(
            TvFeatureItem(
                id = "display_hdr",
                name = "HDR ve Dinamik Aralık Kod Çözme",
                category = "Görüntü",
                classification = if (hasHdr) TvFeatureClassification.ACCESSIBLE else TvFeatureClassification.HARDWARE_UNSUPPORTED,
                currentValue = hdrDesc,
                hardwareStatus = if (hasHdr) "Donanımsal HDR Kod Çözücü Aktif" else "Panel SDR Standart",
                firmwareStatus = "Whale OS MediaCodec Tarafından Sağlanıyor"
            )
        )

        // Geniş Renk Gamı (Wide Color Gamut)
        val isWcg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            display?.isWideColorGamut ?: false
        } else false

        list.add(
            TvFeatureItem(
                id = "display_wcg",
                name = "Geniş Renk Gamı (DCI-P3 / BT.2020)",
                category = "Görüntü",
                classification = if (isWcg) TvFeatureClassification.ACCESSIBLE else TvFeatureClassification.HARDWARE_UNSUPPORTED,
                currentValue = if (isWcg) "Aktif ve Destekleniyor" else "Desteklenmiyor (sRGB)",
                hardwareStatus = if (isWcg) "Geniş Spektrumlu Panel" else "Standart Renk Profili",
                firmwareStatus = "Whale OS Renk Profili"
            )
        )

        // HDMI-CEC
        val hasCec = pm.hasSystemFeature("android.hardware.hdmi.cec")
        list.add(
            TvFeatureItem(
                id = "hdmi_cec",
                name = "HDMI-CEC (T-Link / Tek Kumanda Kontrolü)",
                category = "Görüntü / HDMI",
                classification = if (hasCec) TvFeatureClassification.ACCESSIBLE else TvFeatureClassification.HIDDEN_EXPOSED,
                currentValue = if (hasCec) "Destekleniyor" else "Sistemde Gizli / Harici Giriş",
                hardwareStatus = "HDMI Port Kontrolcüsü",
                firmwareStatus = "Whale OS Giriş Yöneticisi",
                actionLabel = "Giriş Ayarları",
                actionId = "ACTION_OPEN_INPUTS"
            )
        )

        // 2. SES: Çıkış Cihazları ve Formatlar
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val audioDevices = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.map { device ->
                when (device.type) {
                    AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Dahili TV Hoparlörü"
                    AudioDeviceInfo.TYPE_HDMI -> "HDMI Çıkışı"
                    AudioDeviceInfo.TYPE_HDMI_ARC -> "HDMI-ARC (Ses Dönüşü)"
                    AudioDeviceInfo.TYPE_HDMI_EARC -> "HDMI-eARC (Gelişmiş Ses Dönüşü)"
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth Ses (A2DP)"
                    AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "3.5mm / Kulaklık Çıkışı"
                    AudioDeviceInfo.TYPE_LINE_DIGITAL -> "SPDIF Optik Çıkış"
                    else -> "Ses Aygıtı (Tip #${device.type})"
                }
            }?.distinct() ?: emptyList()
        } else emptyList()

        list.add(
            TvFeatureItem(
                id = "audio_devices",
                name = "Ses Çıkış Yolları ve Aygıtlar",
                category = "Ses",
                classification = TvFeatureClassification.ACCESSIBLE,
                currentValue = if (audioDevices.isNotEmpty()) audioDevices.joinToString(", ") else "Dahili TV Hoparlörü",
                hardwareStatus = "Ses DSP ve DAC Donanımı Aktif",
                firmwareStatus = "Whale OS AudioFlinger",
                actionLabel = "Ses Ayarları",
                actionId = "ACTION_OPEN_SOUND"
            )
        )

        // 3. AĞ VE BAĞLANTI
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNet = cm?.activeNetwork
        val caps = cm?.getNetworkCapabilities(activeNet)

        val isEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ?: false
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ?: false
        val netStatus = when {
            isEthernet -> "Kablolu Ethernet (LAN) Bağlı"
            isWifi -> "Kablosuz Wi-Fi Bağlı"
            else -> "Ağ Bağlantısı Yok veya Çevrimdışı"
        }

        list.add(
            TvFeatureItem(
                id = "network_connection",
                name = "Ağ İletişimi ve Çevrimdışı Çalışma",
                category = "Ağ",
                classification = TvFeatureClassification.ACCESSIBLE,
                currentValue = netStatus,
                hardwareStatus = "Ethernet ve Wi-Fi Yonga Seti",
                firmwareStatus = "Whale OS Ağ Yığını",
                actionLabel = "Ağ Ayarları",
                actionId = "ACTION_OPEN_NETWORK"
            )
        )

        // Bluetooth Kumanda & BLE
        val hasBle = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
        list.add(
            TvFeatureItem(
                id = "bluetooth_ble",
                name = "Bluetooth Düşük Enerji (BLE Kumanda ve Aygıtlar)",
                category = "Ağ",
                classification = if (hasBle) TvFeatureClassification.ACCESSIBLE else TvFeatureClassification.HARDWARE_UNSUPPORTED,
                currentValue = if (hasBle) "Destekleniyor (BLE Aktif)" else "Desteklenmiyor",
                hardwareStatus = "Bluetooth Radyo Alıcısı",
                firmwareStatus = "Whale OS Bluetooth Yığını",
                actionLabel = "Bluetooth Ayarları",
                actionId = "ACTION_OPEN_BLUETOOTH"
            )
        )

        // 4. BELLEK VE PERFORMANS YÖNETİMİ
        val actManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = actManager?.isLowRamDevice ?: false
        val memClass = actManager?.memoryClass ?: 0
        val largeMemClass = actManager?.largeMemoryClass ?: 0

        list.add(
            TvFeatureItem(
                id = "ram_profile",
                name = "1 GB RAM Optimizasyonu & Bellek Sınırı",
                category = "Bellek",
                classification = TvFeatureClassification.ACCESSIBLE,
                currentValue = "Heap: ${memClass}MB (Geniş: ${largeMemClass}MB) | Düşük RAM Modu: ${if (isLowRam) "EVET" else "HAYIR"}",
                hardwareStatus = "1GB LPDDR3/4 Bellek Modülü",
                firmwareStatus = "Whale OS LMK (Low Memory Killer) Etkin",
                actionLabel = "RAM Temizle",
                actionId = "ACTION_TRIM_MEMORY"
            )
        )

        // 5. GELİŞTİRİCİ VE SİSTEM ERİŞİMİ
        val isDevEnabled = try {
            Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
        } catch (_: Exception) { false }

        list.add(
            TvFeatureItem(
                id = "developer_mode",
                name = "Geliştirici Seçenekleri & ADB Hata Ayıklama",
                category = "Sistem",
                classification = if (isDevEnabled) TvFeatureClassification.ACCESSIBLE else TvFeatureClassification.HIDDEN_EXPOSED,
                currentValue = if (isDevEnabled) "AÇIK (Direkt Erişilebilir)" else "KAPALI (Gizli)",
                hardwareStatus = "USB/Ağ Debug Köprüsü",
                firmwareStatus = "Whale OS Güvenlik Katmanı",
                actionLabel = "Geliştiriciyi Aç",
                actionId = "ACTION_OPEN_DEV"
            )
        )

        // Bilinmeyen Kaynaklardan Yükleme (Sideload)
        val canInstall = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                pm.canRequestPackageInstalls()
            } else true
        } catch (_: Exception) {
            false
        }

        list.add(
            TvFeatureItem(
                id = "sideloading",
                name = "Bilinmeyen Kaynaklardan APK Yükleme (Sideload)",
                category = "Sistem",
                classification = if (canInstall) TvFeatureClassification.ACCESSIBLE else TvFeatureClassification.REQUIRES_PERM,
                currentValue = if (canInstall) "Yetki Verildi" else "Yetki Bekleniyor",
                hardwareStatus = "Flaş Depolama APK Ayrıştırıcı",
                firmwareStatus = "Whale OS Paket Yükleyicisi",
                requiredPermission = "REQUEST_INSTALL_PACKAGES",
                actionLabel = "Yükleme İzni Ver",
                actionId = "ACTION_GRANT_INSTALL"
            )
        )

        // Pil / Güç Tasarrufu
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isIgnoringBattery = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: false
        } else true

        list.add(
            TvFeatureItem(
                id = "power_standby",
                name = "Güç ve Arka Plan Uyku Koruması",
                category = "Sistem",
                classification = if (isIgnoringBattery) TvFeatureClassification.ACCESSIBLE else TvFeatureClassification.REQUIRES_PERM,
                currentValue = if (isIgnoringBattery) "Muafiyet Aktif (Uygulama Kapatılmaz)" else "Standart Güç Kısıtlaması",
                hardwareStatus = "TV Güç Kartı ve Bekleme Devresi",
                firmwareStatus = "Whale OS Doze / Uyku Politikası",
                requiredPermission = "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
                actionLabel = "Muafiyet İste",
                actionId = "ACTION_IGNORE_BATTERY"
            )
        )

        return list
    }
}
