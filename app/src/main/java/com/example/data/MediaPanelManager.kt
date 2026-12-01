package com.example.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.os.Build
import android.provider.Settings
import com.example.data.adb.AdbClient
import com.example.model.DisplayProfile

data class AudioDebugShortcut(
    val id: String,
    val title: String,
    val description: String,
    val primaryAction: String?,
    val primaryComponentPkg: String?,
    val primaryComponentCls: String?,
    val fallbackAction: String,
    val adbCommand: String
)

object MediaPanelManager {

    fun getAudioDebugShortcuts(): List<AudioDebugShortcut> {
        return listOf(
            AudioDebugShortcut(
                id = "audio_eq_panel",
                title = "Sistem Ekolayzır & Ses Efektleri Paneli",
                description = "Android sistem ekolayzır, bas güçlendirme ve ses efekt arayüzünü doğrudan açar.",
                primaryAction = AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL,
                primaryComponentPkg = null,
                primaryComponentCls = null,
                fallbackAction = Settings.ACTION_SOUND_SETTINGS,
                adbCommand = "am start -a android.media.action.DISPLAY_AUDIO_EFFECT_CONTROL_PANEL"
            ),
            AudioDebugShortcut(
                id = "tv_sound_advanced",
                title = "Android TV Dolby / SPDIF / eARC Ses Paneli",
                description = "TV dijital ses çıkışı, HDMI-ARC/eARC geçişi ve surround format seçim menüsü.",
                primaryAction = null,
                primaryComponentPkg = "com.android.tv.settings",
                primaryComponentCls = "com.android.tv.settings.device.sound.SoundActivity",
                fallbackAction = Settings.ACTION_SOUND_SETTINGS,
                adbCommand = "am start -n com.android.tv.settings/.device.sound.SoundActivity"
            ),
            AudioDebugShortcut(
                id = "tv_display_advanced",
                title = "Android TV HDR, Çözünürlük ve Renk Formatı",
                description = "4K/1080p yenileme hızı, HDR ve HDMI renk alanı ayar paneli.",
                primaryAction = null,
                primaryComponentPkg = "com.android.tv.settings",
                primaryComponentCls = "com.android.tv.settings.device.display.DisplayActivity",
                fallbackAction = Settings.ACTION_DISPLAY_SETTINGS,
                adbCommand = "am start -n com.android.tv.settings/.device.display.DisplayActivity"
            ),
            AudioDebugShortcut(
                id = "tts_speech_output",
                title = "Metin Okuma (TTS) ve Ses Sentezleyici",
                description = "Sistem ses sentezleyici motoru ve konuşma hızı ayarları.",
                primaryAction = "com.android.settings.TTS_SETTINGS",
                primaryComponentPkg = null,
                primaryComponentCls = null,
                fallbackAction = Settings.ACTION_ACCESSIBILITY_SETTINGS,
                adbCommand = "am start -a com.android.settings.TTS_SETTINGS"
            )
        )
    }

    fun launchShortcut(context: Context, shortcut: AudioDebugShortcut): Result<String> {
        val primary = Intent().apply {
            if (shortcut.primaryAction != null) {
                action = shortcut.primaryAction
            }
            if (shortcut.primaryComponentPkg != null && shortcut.primaryComponentCls != null) {
                component = ComponentName(shortcut.primaryComponentPkg, shortcut.primaryComponentCls)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(primary)
            Result.success("'${shortcut.title}' açıldı.")
        } catch (_: Exception) {
            try {
                val fb = Intent(shortcut.fallbackAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fb)
                Result.success("Alternatif sistem menüsü açıldı (${shortcut.title}).")
            } catch (_: Exception) {
                Result.failure(
                    Exception("Doğrudan açılamadı. ADB komutu ile deneyebilirsiniz:\n${shortcut.adbCommand}")
                )
            }
        }
    }

    fun getAllDisplayProfiles(context: Context): List<DisplayProfile> {
        val builtIn = listOf(
            DisplayProfile(
                id = "dp_cinema_tv",
                title = "Film / Standart TV Modu (320 DPI, 1.0x)",
                description = "Dengeli televizyon yazıları, doğal akıcı geçişler ve 30 dk ekran koruma süresi.",
                dpi = null, // reset default
                animationScale = "1.0",
                sleepTimeoutMs = 1800000L,
                isBuiltIn = true
            ),
            DisplayProfile(
                id = "dp_smooth_compact",
                title = "Akıcı Kompakt TV (280 DPI, 0.5x)",
                description = "Daha keskin ve geniş menü alanı, 2 kat hızlı geçişler ile 1 GB RAM optimizasyonu.",
                dpi = 280,
                animationScale = "0.5",
                sleepTimeoutMs = 1200000L,
                isBuiltIn = true
            ),
            DisplayProfile(
                id = "dp_low_latency_game",
                title = "Düşük Gecikme / Oyun Modu (0.25x, Sürekli Açık)",
                description = "Minimum arayüz animasyon gecikmesi ve oyun sırasında kapanmayan ekran profili.",
                dpi = null,
                animationScale = "0.25",
                sleepTimeoutMs = 2147483647L,
                isBuiltIn = true
            )
        )
        return builtIn + ControlPreferencesStore.loadCustomDisplayProfiles(context)
    }

    fun isOverscanSupportedOnLocalDevice(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.R

    suspend fun applyDisplayProfileViaAdb(
        adbClient: AdbClient,
        ip: String,
        port: Int,
        profile: DisplayProfile
    ): Result<String> {
        val cmds = mutableListOf<String>()
        if (profile.dpi != null && profile.dpi in 120..640) {
            cmds.add("wm density ${profile.dpi}")
        } else {
            cmds.add("wm density reset")
        }

        val scale = profile.animationScale.toFloatOrNull()?.coerceIn(0.25f, 2.0f)?.toString() ?: "1.0"
        cmds.add("settings put global window_animation_scale $scale")
        cmds.add("settings put global transition_animation_scale $scale")
        cmds.add("settings put global animator_duration_scale $scale")
        cmds.add("settings put system screen_off_timeout ${profile.sleepTimeoutMs}")

        // Overscan yalnızca kullanıcı TV Box (Android <= 10) için açıkça talep ettiyse ve güvenli formatta ise eklenir
        val cleanOverscan = profile.overscan.trim()
        val overscanRegex = Regex("^-?\\d{1,3},-?\\d{1,3},-?\\d{1,3},-?\\d{1,3}$")
        var overscanNote = ""
        if (profile.applyOverscan && overscanRegex.matches(cleanOverscan)) {
            // Cihazın Android SDK seviyesini kontrol et (Android 11+ / SDK >= 30 'wm overscan' desteklemez)
            val sdkRes = adbClient.executeCommand(ip, port, "getprop ro.build.version.sdk")
            val remoteSdk = sdkRes.output.trim().toIntOrNull() ?: 31
            if (remoteSdk < 30) {
                cmds.add("wm overscan $cleanOverscan")
            } else {
                overscanNote = "\nNot: Hedef cihaz Android $remoteSdk (11+) olduğu için kaldırılan 'wm overscan' komutu güvenle atlandı."
            }
        }

        val fullCmd = cmds.joinToString(" ; ")
        val res = adbClient.executeCommand(ip, port, fullCmd)
        return if (res.isSuccess) {
            Result.success("'${profile.title}' profili uygulandı.$overscanNote\nKomutlar: $fullCmd")
        } else {
            Result.failure(Exception("Profil uygulanamadı: ${res.errorMessage}"))
        }
    }

    suspend fun resetDisplayDefaultsViaAdb(adbClient: AdbClient, ip: String, port: Int): Result<String> {
        val cmd = "wm density reset ; wm size reset ; settings put global window_animation_scale 1.0 ; settings put global transition_animation_scale 1.0 ; settings put global animator_duration_scale 1.0"
        val res = adbClient.executeCommand(ip, port, cmd)
        return if (res.isSuccess) {
            Result.success("Ekran DPI, boyut ve animasyon ayarları fabrika varsayılanına döndürüldü.")
        } else {
            Result.failure(Exception("Sıfırlanamadı: ${res.errorMessage}"))
        }
    }

    suspend fun inspectAudioDumpViaAdb(adbClient: AdbClient, ip: String, port: Int): Result<String> {
        val cmd = "getprop | grep -iE 'audio|dolby|dts|spdif|arc|hdmi' | head -n 40 && echo '--- AUDIO ACTIVE ---' && dumpsys audio | grep -iE 'Device|Stream|Volume|SampleRate|Format' | head -n 35"
        val res = adbClient.executeCommand(ip, port, cmd)
        return if (res.isSuccess) {
            Result.success(res.output)
        } else {
            Result.failure(Exception(res.errorMessage ?: "Ses dökümü alınamadı"))
        }
    }
}
