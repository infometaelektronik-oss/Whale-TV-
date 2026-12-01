package com.example.data

import android.content.Context
import com.example.model.DeviceInfo
import com.example.model.DeviceOwnerAnalysis
import com.example.model.DevOptionsStatus
import com.example.model.PermissionItem
import com.example.model.PrivilegeInfo
import com.example.model.SettingsTarget
import com.example.model.TvFeatureItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DiagnosticReportGenerator {

    fun generateFullReport(
        device: DeviceInfo,
        devStatus: DevOptionsStatus,
        permissions: List<PermissionItem>,
        settings: List<SettingsTarget>,
        features: List<TvFeatureItem>,
        privilege: PrivilegeInfo,
        doAnalysis: DeviceOwnerAnalysis? = null
    ): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val timestamp = dateFormat.format(Date())

        val sb = StringBuilder()
        sb.appendLine("================================================================================")
        sb.appendLine("           WHALE OS ULTIMATE TV CONTROL CENTER - TEŞHİS VE ERİŞİM RAPORU        ")
        sb.appendLine("               Hedef Cihaz: SQ 80 F2 HA / Whale OS 10.2.19.2                   ")
        sb.appendLine("================================================================================")
        sb.appendLine("Oluşturulma Zamanı: $timestamp")
        sb.appendLine("Uygulama Paketi   : ${privilege.appPackageName}")
        sb.appendLine()

        // 1. DONANIM VE SİSTEM BİLGİSİ
        sb.appendLine("--------------------------------------------------------------------------------")
        sb.appendLine("1. OTOMATİK TESPİT EDİLEN DONANIM VE SİSTEM PROFİLİ")
        sb.appendLine("--------------------------------------------------------------------------------")
        sb.appendLine("Cihaz Modeli          : ${device.model}")
        sb.appendLine("Üretici / Marka       : ${device.manufacturer} / ${device.brand}")
        sb.appendLine("Donanım / Anakart     : ${device.hardware} / ${device.board}")
        sb.appendLine("Ürün / Cihaz Kodu     : ${device.product} / ${device.device}")
        sb.appendLine("Android Sürümü        : Android ${device.androidRelease} (API Seviyesi: ${device.apiLevel})")
        sb.appendLine("Güvenlik Yaması       : ${device.securityPatch}")
        sb.appendLine("Derleme Numarası (ID) : ${device.buildId} (${device.buildIncremental})")
        sb.appendLine("CPU Mimarisi / ABI    : ${device.cpuArch}")
        sb.appendLine("Desteklenen ABI Listesi: ${device.supportedAbis.joinToString(", ")}")
        sb.appendLine("İşlemci Çekirdek Sayısı: ${device.availableProcessors} Çekirdek")
        sb.appendLine("Toplam RAM            : ${device.totalRamMb} MB (~1 GB Donanım Profili)")
        sb.appendLine("Kullanılabilir RAM    : ${device.availableRamMb} MB (%${device.ramUsagePercent} Kullanımda)")
        sb.appendLine("Düşük RAM Cihazı Modu : ${if (device.isLowRamDevice) "ETKİN (Low RAM Device)" else "Standart"}")
        sb.appendLine("Ekran Çözünürlüğü     : ${device.displayResolution} (${device.screenDensityDpi} DPI)")
        sb.appendLine("Yenileme Hızı         : ${String.format("%.1f", device.refreshRate)} Hz")
        sb.appendLine("Desteklenen Ekran Modu: ${device.supportedDisplayModesCount} Farklı Mod")
        sb.appendLine("HDR Yetenekleri       : ${device.supportedHdrTypes.joinToString(", ")}")
        sb.appendLine("Geniş Renk Gamı (WCG) : ${if (device.isWideColorGamut) "Destekleniyor" else "Desteklenmiyor"}")
        sb.appendLine("TV / Leanback Arayüzü : TV: ${device.isTv} | Leanback: ${device.isLeanback}")
        sb.appendLine("Ağ Bağlantı Tipleri   : Ethernet: ${device.hasEthernet} | Wi-Fi: ${device.hasWifi} | Bluetooth: ${device.hasBluetooth}")
        sb.appendLine("Sistem Açık Kalma Süresi: ${device.uptimeHours}")
        sb.appendLine()

        // 2. WHALE OS SİSTEM ÖZELLİKLERİ (SystemProperties)
        sb.appendLine("--------------------------------------------------------------------------------")
        sb.appendLine("2. WHALE OS VE ÜRETİCİ GİZLİ SİSTEM PARAMETRELERİ (SYSTEM PROPERTIES)")
        sb.appendLine("--------------------------------------------------------------------------------")
        if (device.whaleProperties.isNotEmpty()) {
            device.whaleProperties.forEach { (key, value) ->
                sb.appendLine(String.format("%-35s : %s", key, value))
            }
        } else {
            sb.appendLine("Sistem özellikleri doğrudan erişimi kısıtlı veya boş.")
        }
        sb.appendLine()

        // 3. GELİŞTİRİCİ SEÇENEKLERİ VE ADB DURUMU
        sb.appendLine("--------------------------------------------------------------------------------")
        sb.appendLine("3. GELİŞTİRİCİ SEÇENEKLERİ VE HATA AYIKLAMA (ADB) İNCELEMESİ")
        sb.appendLine("--------------------------------------------------------------------------------")
        sb.appendLine("Geliştirici Seçenekleri : ${if (devStatus.isEnabled) "AÇIK (AKTİF)" else "KAPALI"}")
        sb.appendLine("USB/Ağ Hata Ayıklama (ADB): ${if (devStatus.isAdbEnabled) "AÇIK" else "KAPALI"}")
        sb.appendLine("Doğrudan Erişim Aktivitesi: ${devStatus.directSettingsAction}")
        sb.appendLine("Aktivite Çözülebilirlik  : ${if (devStatus.isDirectSettingsResolvable) "DOĞRUDAN AÇILABİLİR" else "Alternatif Yol Gerekli"}")
        sb.appendLine("Durum Açıklaması         : ${devStatus.notes}")
        sb.appendLine()

        // 4. DEVICE OWNER (CİHAZ SAHİBİ) ANALİZİ
        if (doAnalysis != null) {
            sb.appendLine("--------------------------------------------------------------------------------")
            sb.appendLine("4. DEVICE OWNER (CİHAZ SAHİBİ) VE YÖNETİM ANALİZİ")
            sb.appendLine("--------------------------------------------------------------------------------")
            sb.appendLine("Mevcut Kullanıcı Seviyesi: ${doAnalysis.currentLevel.label}")
            sb.appendLine("Device Owner Aktif mi    : ${if (doAnalysis.isDeviceOwner) "EVET (TAM YETKİ)" else "HAYIR"}")
            sb.appendLine("Device Admin Aktif mi    : ${if (doAnalysis.isDeviceAdmin) "EVET" else "HAYIR"}")
            sb.appendLine("Cihazdaki Hesap Sayısı   : ${doAnalysis.accountCount} Adet")
            if (doAnalysis.detectedAccountTypes.isNotEmpty()) {
                sb.appendLine("Tespit Edilen Hesaplar   : ${doAnalysis.detectedAccountTypes.joinToString(", ")}")
            }
            sb.appendLine("Kullanıcı Profili Sayısı : ${doAnalysis.userCount}")
            sb.appendLine("Atanabilirlik Durumu     : ${if (doAnalysis.isDeviceOwnerEligible) "UYGUN (Hesap Engeli Yok)" else "ENGELLEYİCİ BULUNDU"}")
            if (doAnalysis.blockers.isNotEmpty()) {
                sb.appendLine("Engelleyiciler:")
                doAnalysis.blockers.forEach { b ->
                    sb.appendLine("  * $b")
                }
            }
            sb.appendLine("Canlı Doğrulama Günlüğü  : ${doAnalysis.verificationLog}")
            sb.appendLine("DPM Atama Komutu         : ${doAnalysis.dpmAdbCommand}")
            sb.appendLine()
        }

        // 5. İZİN ANALİZİ
        sb.appendLine("--------------------------------------------------------------------------------")
        sb.appendLine("5. KAPSAMLI SİSTEM İZİNLERİ VE YETKİ TABLOSU")
        sb.appendLine("--------------------------------------------------------------------------------")
        permissions.forEach { perm ->
            val statusStr = when (perm.status) {
                com.example.model.PermissionState.GRANTED -> "[VERİLDİ  ]"
                com.example.model.PermissionState.DENIED -> "[REDDEDİLDİ]"
                com.example.model.PermissionState.NOT_AVAILABLE -> "[YOK      ]"
            }
            sb.appendLine("$statusStr [${perm.category}] ${perm.name}")
            sb.appendLine("           Açıklama: ${perm.description}")
        }
        sb.appendLine()

        // 6. ERİŞİLEBİLİR VE GİZLİ AYAR EKRANLARI
        sb.appendLine("--------------------------------------------------------------------------------")
        sb.appendLine("6. TESPİT EDİLEN VE TEST EDİLEBİLİR AYAR EKRANLARI (${settings.size} Adet)")
        sb.appendLine("--------------------------------------------------------------------------------")
        settings.forEach { target ->
            val state = if (target.isResolvable) "[ERİŞİLEBİLİR]" else "[BULUNAMADI  ]"
            sb.appendLine("$state [${target.category}] ${target.title}")
            sb.appendLine("            Aksiyon: ${target.intentAction}")
            if (target.resolvedComponent != null) {
                sb.appendLine("            Bileşen: ${target.resolvedComponent}")
            }
        }
        sb.appendLine()

        // 7. TV ÖZELLİKLERİ VE SINIFLANDIRMA
        sb.appendLine("--------------------------------------------------------------------------------")
        sb.appendLine("7. TELEVİZYON ÖZELLİKLERİ VE YASAL KULLANILABİLİRLİK SINIFLANDIRMASI")
        sb.appendLine("--------------------------------------------------------------------------------")
        features.forEach { feat ->
            sb.appendLine("[${feat.classification}] [${feat.category}] ${feat.name}")
            sb.appendLine("           Mevcut Değer: ${feat.currentValue}")
            sb.appendLine("           Donanım     : ${feat.hardwareStatus}")
            sb.appendLine("           Firmware    : ${feat.firmwareStatus}")
            if (feat.requiredPermission != null) {
                sb.appendLine("           Gerekli İzin: ${feat.requiredPermission}")
            }
        }
        sb.appendLine()

        // 8. UYGULAMA AYRICALIK MODLARI VE ADB REHBERİ
        sb.appendLine("--------------------------------------------------------------------------------")
        sb.appendLine("8. UYGULAMA ÇALIŞMA AYRICALIĞI VE ADB YETKİLENDİRME REHBERİ")
        sb.appendLine("--------------------------------------------------------------------------------")
        sb.appendLine("Mevcut Çalışma Modu : ${if (privilege.isDeviceOwner) "CİHAZ SAHİBİ (DEVICE OWNER)" else if (privilege.isSystemApp) "SİSTEM UYGULAMASI" else "STANDART ANDROID TV UYGULAMASI"}")
        sb.appendLine("Sertifika SHA-256    : ${privilege.appSigner}")
        sb.appendLine()
        sb.appendLine("Gelişmiş TV Kontrolleri İçin ADB Komutları (Root Gerekmez):")
        sb.appendLine("1. Cihaz Sahibi Yapma (Tam Yönetim):")
        sb.appendLine("   ${privilege.adbOwnerCommand}")
        sb.appendLine("2. Özel Güvenli Ayarları Açma İzni:")
        privilege.adbGrantCommands.forEach { cmd ->
            sb.appendLine("   $cmd")
        }
        sb.appendLine("================================================================================")
        sb.appendLine("                          RAPOR SONU - WHALE TV CONTROL                         ")
        sb.appendLine("================================================================================")

        return sb.toString()
    }
}
