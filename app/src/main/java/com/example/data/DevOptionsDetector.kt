package com.example.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import com.example.model.DevOptionsStatus

object DevOptionsDetector {

    /**
     * Geliştirici seçeneklerinin açık olup olmadığını ve en uygun doğrudan erişim yolunu tespit eder.
     */
    fun checkStatus(context: Context): DevOptionsStatus {
        val resolver = context.contentResolver
        val isDevEnabled = try {
            Settings.Global.getInt(resolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
        } catch (_: Exception) {
            false
        }

        val isAdbEnabled = try {
            Settings.Global.getInt(resolver, "adb_enabled", 0) == 1
        } catch (_: Exception) {
            false
        }

        val pm = context.packageManager

        // Denenecek doğrudan geliştirici seçenekleri niyetleri (Intents)
        val standardIntent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
        val standardResolvable = isIntentAvailable(pm, standardIntent)

        val tvComponentIntent = Intent().apply {
            component = ComponentName("com.android.tv.settings", "com.android.tv.settings.system.DevelopmentActivity")
        }
        val tvComponentResolvable = isIntentAvailable(pm, tvComponentIntent)

        val bestAction = when {
            tvComponentResolvable -> "com.android.tv.settings/.system.DevelopmentActivity"
            standardResolvable -> Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
            else -> Settings.ACTION_DEVICE_INFO_SETTINGS
        }

        val targetPkg = if (tvComponentResolvable) "com.android.tv.settings" else "com.android.settings"

        val notes = when {
            isDevEnabled && isAdbEnabled -> "Geliştirici Seçenekleri ve USB/Ağ Hata Ayıklama (ADB) tamamen açık ve aktif. Tek tıkla direkt açılabilir."
            isDevEnabled -> "Geliştirici Seçenekleri açık, ancak USB/Ağ Hata Ayıklama (ADB) kapalı. Direkt erişim ile ADB'yi açabilirsiniz."
            else -> "Geliştirici Seçenekleri henüz kapalı. Doğrudan 'Cihaz Bilgisi' ekranına giderek 'Derleme Numarası' üzerine 7 kez basabilirsiniz."
        }

        return DevOptionsStatus(
            isEnabled = isDevEnabled,
            isAdbEnabled = isAdbEnabled,
            directSettingsAction = bestAction,
            isDirectSettingsResolvable = standardResolvable || tvComponentResolvable,
            targetPackage = targetPkg,
            notes = notes
        )
    }

    /**
     * Geliştirici seçeneklerini veya cihaz bilgisi ekranını doğrudan ve güvenli bir şekilde başlatır.
     */
    fun launchBestDevSettings(context: Context): Result<String> {
        val candidateIntents = listOf(
            Intent().setComponent(ComponentName("com.android.tv.settings", "com.android.tv.settings.system.DevelopmentActivity")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Intent().setComponent(ComponentName("com.android.settings", "com.android.settings.DevelopmentSettings")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Intent().setComponent(ComponentName("com.android.tv.settings", "com.android.tv.settings.MainSettings")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Intent(Settings.ACTION_DEVICE_INFO_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )

        for (intent in candidateIntents) {
            try {
                if (isIntentAvailable(context.packageManager, intent)) {
                    context.startActivity(intent)
                    val label = intent.component?.shortClassName ?: intent.action ?: "Ayarlar"
                    return Result.success("Geliştirici ekranı başlatıldı: $label")
                }
            } catch (_: Exception) {
                // Sonraki adaya geç
            }
        }

        return try {
            val fallback = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(fallback)
            Result.success("Ana sistem ayarları açıldı.")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Cihaz Bilgisi / Hakkında ekranını tek tıkla doğrudan açar (Derleme numarasına 7 kez basmak için).
     */
    fun launchAboutDeviceInfo(context: Context): Result<String> {
        val intents = listOf(
            Intent(Settings.ACTION_DEVICE_INFO_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Intent().setComponent(ComponentName("com.android.tv.settings", "com.android.tv.settings.about.AboutActivity")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )

        for (intent in intents) {
            try {
                if (isIntentAvailable(context.packageManager, intent)) {
                    context.startActivity(intent)
                    return Result.success("Cihaz Bilgisi / Hakkında ekranı açıldı.")
                }
            } catch (_: Exception) {
            }
        }
        return Result.failure(Exception("Cihaz bilgisi ekranı başlatılamadı."))
    }

    private fun isIntentAvailable(pm: PackageManager, intent: Intent): Boolean {
        return pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY).isNotEmpty()
    }
}
