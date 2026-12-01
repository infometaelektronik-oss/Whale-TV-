package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.Settings
import com.example.data.adb.AdbClient

enum class SettingsNamespace(val tableName: String, val title: String) {
    GLOBAL("global", "Settings.Global (Genel Sistem Tablosu)"),
    SECURE("secure", "Settings.Secure (Güvenli Sistem Tablosu)"),
    SYSTEM("system", "Settings.System (Kullanıcı & Arayüz Tablosu)")
}

data class SettingsDbEntry(
    val namespace: SettingsNamespace,
    val key: String,
    val value: String,
    val isEditable: Boolean = true
)

object SettingsDbManager {

    fun loadSettingsEntries(context: Context, namespace: SettingsNamespace): List<SettingsDbEntry> {
        val list = mutableListOf<SettingsDbEntry>()
        val seenKeys = mutableSetOf<String>()

        // 1. Doğrudan ContentResolver cursor sorgusu denemesi
        try {
            val uri = when (namespace) {
                SettingsNamespace.GLOBAL -> Uri.parse("content://settings/global")
                SettingsNamespace.SECURE -> Uri.parse("content://settings/secure")
                SettingsNamespace.SYSTEM -> Uri.parse("content://settings/system")
            }
            val cursor = context.contentResolver.query(uri, arrayOf("name", "value"), null, null, "name ASC")
            cursor?.use { c ->
                val nameIdx = c.getColumnIndex("name")
                val valIdx = c.getColumnIndex("value")
                if (nameIdx != -1 && valIdx != -1) {
                    while (c.moveToNext()) {
                        val k = c.getString(nameIdx)
                        val v = c.getString(valIdx) ?: ""
                        if (!k.isNullOrBlank() && seenKeys.add(k)) {
                            list.add(SettingsDbEntry(namespace, k, v))
                        }
                    }
                }
            }
        } catch (_: Exception) {}

        // 2. Kapsamlı Standart ve Whale OS TV anahtarları tespiti
        val knownKeys = getKnownKeysForNamespace(namespace)
        val cr = context.contentResolver
        for (k in knownKeys) {
            if (seenKeys.add(k)) {
                val v = try {
                    when (namespace) {
                        SettingsNamespace.GLOBAL -> Settings.Global.getString(cr, k)
                        SettingsNamespace.SECURE -> Settings.Secure.getString(cr, k)
                        SettingsNamespace.SYSTEM -> Settings.System.getString(cr, k)
                    }
                } catch (_: Exception) {
                    null
                }
                list.add(SettingsDbEntry(namespace, k, v ?: "[Boş / Ayarlanmamış]"))
            }
        }

        return list.sortedBy { it.key }
    }

    suspend fun putSettingValue(
        context: Context,
        adbClient: AdbClient,
        adbIp: String,
        adbPort: Int,
        namespace: SettingsNamespace,
        key: String,
        value: String
    ): Result<String> {
        val cr = context.contentResolver
        var directSuccess = false
        var exceptionMsg = ""

        // İlk deneme: Doğrudan Android Settings API
        try {
            when (namespace) {
                SettingsNamespace.GLOBAL -> {
                    directSuccess = Settings.Global.putString(cr, key, value)
                }
                SettingsNamespace.SECURE -> {
                    directSuccess = Settings.Secure.putString(cr, key, value)
                }
                SettingsNamespace.SYSTEM -> {
                    directSuccess = Settings.System.putString(cr, key, value)
                }
            }
        } catch (e: SecurityException) {
            exceptionMsg = "Yetki Koruması: ${e.localizedMessage}"
        } catch (e: Exception) {
            exceptionMsg = e.localizedMessage ?: "Hata"
        }

        if (directSuccess) {
            return Result.success("'$key' değeri doğrudan başarıyla güncellendi.")
        }

        // İkinci deneme: Dahili ADB Remote ile 'settings put'
        val cmd = "settings put ${namespace.tableName} \"$key\" \"$value\""
        val adbResult = adbClient.executeCommand(adbIp, adbPort, cmd)

        return if (adbResult.isSuccess) {
            Result.success("'$key' değeri ADB ayrıcalığıyla başarıyla güncellendi ($cmd).")
        } else {
            Result.failure(
                Exception(
                    "Doğrudan yazma başarısız oldu ($exceptionMsg). " +
                            "ADB ile denendi ancak bağlantı kurulamadı: ${adbResult.errorMessage}\n" +
                            "Lütfen 'Ağ ADB' sekmesinden TV IP'sini onaylayıp bağlanın."
                )
            )
        }
    }

    private fun getKnownKeysForNamespace(namespace: SettingsNamespace): List<String> {
        return when (namespace) {
            SettingsNamespace.GLOBAL -> listOf(
                "window_animation_scale",
                "transition_animation_scale",
                "animator_duration_scale",
                "development_settings_enabled",
                "adb_enabled",
                "stay_on_while_plugged_in",
                "background_process_limit",
                "hdmi_control_enabled",
                "hdmi_control_auto_wakeup_enabled",
                "hdmi_control_auto_device_off_enabled",
                "heads_up_notifications_enabled",
                "wifi_on",
                "bluetooth_on",
                "device_name",
                "zen_mode",
                "audio_safe_volume_state",
                "low_power",
                "package_verifier_enable",
                "verifier_verify_adb_installs",
                "cached_apps_freezer",
                "sys.use_fifo_ui",
                "debug.hwui.renderer"
            )
            SettingsNamespace.SECURE -> listOf(
                "accessibility_enabled",
                "enabled_accessibility_services",
                "speak_password",
                "tts_default_synth",
                "tts_default_rate",
                "tts_default_pitch",
                "install_non_market_apps",
                "screensaver_enabled",
                "screensaver_components",
                "screensaver_activate_on_sleep",
                "screensaver_activate_on_dock",
                "sleep_timeout",
                "sysui_volume_down_silent",
                "allowed_geolocation_origins",
                "user_setup_complete"
            )
            SettingsNamespace.SYSTEM -> listOf(
                "screen_off_timeout",
                "screen_brightness",
                "screen_brightness_mode",
                "accelerometer_rotation",
                "user_rotation",
                "font_scale",
                "sound_effects_enabled",
                "haptic_feedback_enabled",
                "notification_sound",
                "ringtone",
                "time_12_24",
                "date_format"
            )
        }
    }
}
