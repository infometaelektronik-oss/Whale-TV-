package com.example.data

import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import com.example.model.PermissionCategory
import com.example.model.PermissionItem
import com.example.model.PermissionState
import com.aistudio.whalecontrol.sqtv.TvAdminReceiver

object PermissionInspector {

    fun inspectAll(context: Context): List<PermissionItem> {
        val list = mutableListOf<PermissionItem>()
        val pkg = context.packageName
        val pm = context.packageManager

        // 1. Üstte Görüntüleme (System Overlay)
        val hasOverlay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else true
        list.add(
            PermissionItem(
                id = "overlay",
                name = "Diğer Uygulamaların Üzerinde Göster (Overlay)",
                description = "TV ekranında bilgi pencereleri, teşhis HUD'ı ve hızlı kısayollar çizmek için gereklidir.",
                category = PermissionCategory.SPECIAL_ACCESS,
                status = if (hasOverlay) PermissionState.GRANTED else PermissionState.DENIED,
                intentAction = Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                canRequest = true
            )
        )

        // 2. Sistem Ayarlarını Değiştirme (Write System Settings)
        val canWriteSettings = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.System.canWrite(context)
        } else true
        list.add(
            PermissionItem(
                id = "write_settings",
                name = "Sistem Ayarlarını Değiştirme (Write Settings)",
                description = "Ekran parlaklığı, uyku zamanı ve ses seviyelerini doğrudan yönetebilmek için gereklidir.",
                category = PermissionCategory.SPECIAL_ACCESS,
                status = if (canWriteSettings) PermissionState.GRANTED else PermissionState.DENIED,
                intentAction = Settings.ACTION_MANAGE_WRITE_SETTINGS,
                canRequest = true
            )
        )

        // 3. Kullanım İstatistiklerine Erişim (Usage Stats)
        val hasUsage = checkAppOp(context, AppOpsManager.OPSTR_GET_USAGE_STATS)
        list.add(
            PermissionItem(
                id = "usage_stats",
                name = "Uygulama Kullanım İstatistikleri (Usage Access)",
                description = "TV'de çalışan arka plan süreçlerini, RAM tüketen uygulamaları analiz etmek için gereklidir.",
                category = PermissionCategory.SPECIAL_ACCESS,
                status = if (hasUsage) PermissionState.GRANTED else PermissionState.DENIED,
                intentAction = Settings.ACTION_USAGE_ACCESS_SETTINGS,
                canRequest = true
            )
        )

        // 4. Pil Tasarrufu Optimizasyonundan Muafiyet (Ignore Battery Optimizations)
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isIgnoringBattery = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            powerManager?.isIgnoringBatteryOptimizations(pkg) ?: false
        } else true
        list.add(
            PermissionItem(
                id = "battery_opt",
                name = "Pil / Güç Optimizasyonu Muafiyeti",
                description = "Whale OS'un uygulamayı RAM azaldığında sebepsiz yere durdurmasını engeller.",
                category = PermissionCategory.SPECIAL_ACCESS,
                status = if (isIgnoringBattery) PermissionState.GRANTED else PermissionState.DENIED,
                intentAction = Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,
                canRequest = true
            )
        )

        // 5. Bilinmeyen Kaynaklardan Uygulama Yükleme (Request Install Packages)
        val canInstallPackages = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                pm.canRequestPackageInstalls()
            } else true
        } catch (_: Exception) {
            false
        }
        list.add(
            PermissionItem(
                id = "install_packages",
                name = "Bilinmeyen Kaynaklardan Yükleme İzni",
                description = "TV için sistem güncelleme ve APK yükleme araçlarına erişim sağlar.",
                category = PermissionCategory.SPECIAL_ACCESS,
                status = if (canInstallPackages) PermissionState.GRANTED else PermissionState.DENIED,
                intentAction = Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                canRequest = true
            )
        )

        // 6. Cihaz Sahibi (Device Owner) & Cihaz Yöneticisi
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val adminReceiver = ComponentName(context, TvAdminReceiver::class.java)
        val isAdminActive = dpm?.isAdminActive(adminReceiver) ?: false
        val isDeviceOwner = dpm?.isDeviceOwnerApp(pkg) ?: false
        list.add(
            PermissionItem(
                id = "device_owner",
                name = "Cihaz Sahibi (Device Owner) / Yönetici",
                description = "TV'nin tam yönetim yetkisi. ADB komutuyla 'dpm set-device-owner' verilerek etkinleştirilebilir.",
                category = PermissionCategory.DEVICE_ADMIN,
                status = if (isDeviceOwner) PermissionState.GRANTED else if (isAdminActive) PermissionState.GRANTED else PermissionState.DENIED,
                intentAction = DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN,
                canRequest = true
            )
        )

        // 7. Sistem / İmza İzni: WRITE_SECURE_SETTINGS
        val hasSecureSettings = pm.checkPermission("android.permission.WRITE_SECURE_SETTINGS", pkg) == PackageManager.PERMISSION_GRANTED
        list.add(
            PermissionItem(
                id = "secure_settings",
                name = "Güvenli Sistem Ayarları (WRITE_SECURE_SETTINGS)",
                description = "Korumalı sistem ayarlarını düzenleme. Yalnızca Sistem Uygulaması veya ADB 'pm grant' ile verilir.",
                category = PermissionCategory.SYSTEM_RESTRICTED,
                status = if (hasSecureSettings) PermissionState.GRANTED else PermissionState.DENIED,
                intentAction = null,
                canRequest = false
            )
        )

        // 8. Sistem / İmza İzni: DUMP (Hata ve Log Raporları)
        val hasDump = pm.checkPermission("android.permission.DUMP", pkg) == PackageManager.PERMISSION_GRANTED
        list.add(
            PermissionItem(
                id = "dump_permission",
                name = "Sistem Teşhis Dökümü (DUMP İzni)",
                description = "TV servislerinin iç durumlarını derinlemesine incelemek için ayrılmış imza iznidir.",
                category = PermissionCategory.SYSTEM_RESTRICTED,
                status = if (hasDump) PermissionState.GRANTED else PermissionState.DENIED,
                intentAction = null,
                canRequest = false
            )
        )

        // 9. Sistem Uygulaması Durumu (FLAG_SYSTEM)
        val isSystemApp = (context.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        list.add(
            PermissionItem(
                id = "system_app",
                name = "Sistem / ROM Uygulaması (FLAG_SYSTEM)",
                description = "Uygulamanın /system/priv-app dizininde veya Whale OS ROM'u içinde bulunup bulunmadığı.",
                category = PermissionCategory.SYSTEM_RESTRICTED,
                status = if (isSystemApp) PermissionState.GRANTED else PermissionState.DENIED,
                intentAction = null,
                canRequest = false
            )
        )

        // 10. Ağ ve Wi-Fi Yönetim İzni
        val hasChangeWifi = pm.checkPermission("android.permission.CHANGE_WIFI_STATE", pkg) == PackageManager.PERMISSION_GRANTED
        list.add(
            PermissionItem(
                id = "change_wifi",
                name = "Wi-Fi Durumunu Değiştirme (CHANGE_WIFI_STATE)",
                description = "Wi-Fi bağlantısını yeniden başlatma ve ağ ayarlarına erişim için yerel izin.",
                category = PermissionCategory.RUNTIME,
                status = if (hasChangeWifi) PermissionState.GRANTED else PermissionState.DENIED,
                intentAction = null,
                canRequest = false
            )
        )

        return list
    }

    private fun checkAppOp(context: Context, op: String): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(op, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(op, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openPermissionSettings(context: Context, item: PermissionItem): Result<String> {
        return try {
            val intent = when (item.id) {
                "overlay" -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                    } else null
                }
                "write_settings" -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
                    } else null
                }
                "usage_stats" -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                "battery_opt" -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                    } else null
                }
                "install_packages" -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                    } else null
                }
                "device_owner" -> {
                    val admin = ComponentName(context, TvAdminReceiver::class.java)
                    Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                        putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                        putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Whale TV Control için cihaz yöneticisi yetkisini etkinleştirin.")
                    }
                }
                else -> item.intentAction?.let { Intent(it) }
            }

            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                Result.success("${item.name} ayar ekranı açıldı.")
            } else {
                // Genel uygulama detay ekranını aç
                val appDetailsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(appDetailsIntent)
                Result.success("Uygulama İzin Detayları açıldı.")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
