package com.example.data

import android.content.Context
import android.provider.Settings
import com.example.data.adb.AdbClient
import com.example.model.AdbMacro
import com.example.model.SettingsSnapshot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DiagnosticsSnapshotManager {

    fun getBuiltInMacros(favoriteIds: Set<String>): List<AdbMacro> {
        val base = listOf(
            AdbMacro(
                id = "macro_meminfo",
                title = "Canlı RAM & Bellek Dökümü (dumpsys meminfo)",
                category = "SİSTEM & BELLEK",
                command = "dumpsys meminfo | head -n 45",
                description = "En çok RAM tüketen TV süreçlerini ve boş belleği listeler."
            ),
            AdbMacro(
                id = "macro_trim_cache",
                title = "Önbellekleri Temizle & Arka Planı Rahatlat",
                category = "SİSTEM & BELLEK",
                command = "am kill-all && pm trim-caches 200M && free -m",
                description = "1 GB RAM TV'de gereksiz önbelleği boşaltır ve kalan RAM'i raporlar."
            ),
            AdbMacro(
                id = "macro_tv_input",
                title = "HDMI / Tuner Giriş Durumu (dumpsys tv_input)",
                category = "EKRAN & SES",
                command = "dumpsys tv_input | head -n 55",
                description = "HDMI, CEC ve dahili uydu alıcı donanım servislerini inceler."
            ),
            AdbMacro(
                id = "macro_display_sf",
                title = "Ekran Modu & HDR Kapasitesi (dumpsys display)",
                category = "EKRAN & SES",
                command = "dumpsys display | grep -iE 'mDisplayInfo|Mode|Hdr|Refresh' | head -n 40",
                description = "Aktif 4K/1080p çözünürlük, Hz ve HDR modlarını gösterir."
            ),
            AdbMacro(
                id = "macro_network_diag",
                title = "Ağ Arayüzleri, IP ve Yönlendirme Tablosu",
                category = "AĞ & WI-FI",
                command = "ip addr show && echo '--- ROUTES ---' && ip route",
                description = "Ethernet (eth0) ve Wi-Fi (wlan0) bağlantı IP/ağ geçidi bilgisi."
            ),
            AdbMacro(
                id = "macro_kernel_uptime",
                title = "Çekirdek Yükü, Sıcaklık ve Çalışma Süresi",
                category = "ÇEKİRDEK & LOG",
                command = "uptime && cat /proc/loadavg && (cat /sys/class/thermal/thermal_zone*/temp 2>/dev/null | head -n 6)",
                description = "TV işlemci yük ortalaması ve termal sensör sıcaklıkları (miliderece)."
            ),
            AdbMacro(
                id = "macro_top_cpu",
                title = "Anlık İşlemci Kullanan Uygulamalar (top)",
                category = "SİSTEM & BELLEK",
                command = "top -n 1 -m 15",
                description = "O anda CPU'yu en çok meşgul eden 15 işlemi listeler."
            ),
            AdbMacro(
                id = "macro_exit_factory",
                title = "Factory Mode Güvenli Kapatma Makrosu",
                category = "BAKIM & KURTARMA",
                command = "am force-stop com.cvte.tv.hkcfac ; am force-stop com.mediatek.engineermode ; setprop persist.sys.factory.mode 0 ; input keyevent 4 ; am start -a android.intent.action.MAIN -c android.intent.category.HOME",
                description = "Açık kalan fabrika servis OSD penceresini verileri sıfırlamadan kapatır."
            )
        )
        return base.map { it.copy(isFavorite = it.id in favoriteIds) }
            .sortedByDescending { it.isFavorite }
    }

    suspend fun fetchLiveLogs(
        adbClient: AdbClient,
        ip: String,
        port: Int,
        isDmesg: Boolean,
        minPriority: String, // V, D, I, W, E
        keyword: String,
        lineLimit: Int = 350
    ): Result<List<String>> {
        val safeLines = lineLimit.coerceIn(50, 800)
        val cmd = if (isDmesg) {
            "dmesg | tail -n $safeLines"
        } else {
            val prio = if (minPriority in listOf("V", "D", "I", "W", "E")) minPriority else "W"
            "logcat -d -v time -t $safeLines *:$prio"
        }

        val res = adbClient.executeCommand(ip, port, cmd)
        if (!res.isSuccess) {
            return Result.failure(Exception(res.errorMessage ?: "Log alınamadı"))
        }

        val query = keyword.trim()
        val lines = res.output.lineSequence()
            .filter { it.isNotBlank() }
            .filter { line ->
                if (query.isEmpty()) true else line.contains(query, ignoreCase = true)
            }
            .toList()

        return Result.success(lines)
    }

    suspend fun captureSettingsSnapshot(
        context: Context,
        adbClient: AdbClient,
        ip: String,
        port: Int,
        title: String
    ): SettingsSnapshot {
        val globalMap = LinkedHashMap<String, String>()
        val secureMap = LinkedHashMap<String, String>()
        val systemMap = LinkedHashMap<String, String>()

        // 1. ADB üzerinden hedef TV tablosunu okumayı dene (çoklu cihaz desteği)
        val adbGlobal = adbClient.executeCommand(ip, port, "settings list global")
        val adbSecure = adbClient.executeCommand(ip, port, "settings list secure")
        val adbSystem = adbClient.executeCommand(ip, port, "settings list system")

        if (adbGlobal.isSuccess && !adbGlobal.output.startsWith("[Komut başarıyla")) {
            parseSettingsList(adbGlobal.output, globalMap)
        } else {
            SettingsDbManager.loadSettingsEntries(context, SettingsNamespace.GLOBAL)
                .filter { it.value != "[Boş / Ayarlanmamış]" && it.isEditable }
                .forEach { globalMap[it.key] = it.value }
        }

        if (adbSecure.isSuccess && !adbSecure.output.startsWith("[Komut başarıyla")) {
            parseSettingsList(adbSecure.output, secureMap)
        } else {
            SettingsDbManager.loadSettingsEntries(context, SettingsNamespace.SECURE)
                .filter { it.value != "[Boş / Ayarlanmamış]" && it.isEditable }
                .forEach { secureMap[it.key] = it.value }
        }

        if (adbSystem.isSuccess && !adbSystem.output.startsWith("[Komut başarıyla")) {
            parseSettingsList(adbSystem.output, systemMap)
        } else {
            SettingsDbManager.loadSettingsEntries(context, SettingsNamespace.SYSTEM)
                .filter { it.value != "[Boş / Ayarlanmamış]" && it.isEditable }
                .forEach { systemMap[it.key] = it.value }
        }

        val nowStr = SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault()).format(Date())
        val snap = SettingsSnapshot(
            id = "snap_${System.currentTimeMillis()}",
            title = title.ifBlank { "Ayar Yedeği ($nowStr)" },
            createdAtFormatted = nowStr,
            targetDeviceLabel = "$ip:$port",
            globalValues = globalMap,
            secureValues = secureMap,
            systemValues = systemMap
        )
        ControlPreferencesStore.saveSnapshot(context, snap)
        return snap
    }

    private fun parseSettingsList(raw: String, outMap: MutableMap<String, String>) {
        raw.lineSequence().forEach { line ->
            val idx = line.indexOf('=')
            if (idx > 0) {
                val key = line.substring(0, idx).trim()
                val value = line.substring(idx + 1).trim()
                if (SettingsDbManager.validateSettingKey(key).isSuccess && value != "null") {
                    outMap[key] = value
                }
            }
        }
    }

    suspend fun restoreSettingsSnapshot(
        context: Context,
        adbClient: AdbClient,
        ip: String,
        port: Int,
        snapshot: SettingsSnapshot
    ): Result<String> {
        // Kritik cihaz açılış/kurulum anahtarlarını asla geri yazmaya çalışmaz (bootloop önlemi)
        val cmds = mutableListOf<String>()
        var localWritten = 0

        fun collectSafePut(ns: SettingsNamespace, values: Map<String, String>) {
            for ((k, v) in values) {
                val cleanKey = SettingsDbManager.validateSettingKey(k).getOrNull() ?: continue
                // Önce yerel API ile dene (yerel cihazsa hızlı olur)
                val wroteLocally = try {
                    when (ns) {
                        SettingsNamespace.GLOBAL -> Settings.Global.putString(context.contentResolver, cleanKey, v)
                        SettingsNamespace.SECURE -> Settings.Secure.putString(context.contentResolver, cleanKey, v)
                        SettingsNamespace.SYSTEM -> Settings.System.putString(context.contentResolver, cleanKey, v)
                    }
                } catch (_: Exception) {
                    false
                }
                if (wroteLocally) localWritten++

                val escapedVal = "'" + v.replace("'", "'\\''") + "'"
                cmds.add("settings put ${ns.tableName} $cleanKey $escapedVal")
            }
        }

        collectSafePut(SettingsNamespace.GLOBAL, snapshot.globalValues)
        collectSafePut(SettingsNamespace.SECURE, snapshot.secureValues)
        collectSafePut(SettingsNamespace.SYSTEM, snapshot.systemValues)

        if (cmds.isEmpty()) {
            return Result.failure(Exception("Geri yüklenecek güvenli ayar kaydı bulunamadı."))
        }

        // Çok uzun tek komut yerine güvenli 25'li gruplar halinde uygula
        var batchesOk = 0
        var lastError: String? = null
        for (chunk in cmds.chunked(25)) {
            val res = adbClient.executeCommand(ip, port, chunk.joinToString(" ; "))
            if (res.isSuccess) {
                batchesOk++
            } else {
                lastError = res.errorMessage
            }
        }

        return if (batchesOk > 0) {
            Result.success("'${snapshot.title}' geri yüklendi (${cmds.size} güvenli ayar işlendi).")
        } else if (localWritten > 0) {
            Result.success("'${snapshot.title}' yerel izinlerle kısmen geri yüklendi ($localWritten ayar). Tam geri yükleme için ADB bağlayın.")
        } else {
            Result.failure(Exception("Snapshot geri yüklenemedi: ${lastError ?: "ADB bağlantısı gerekli"}"))
        }
    }
}
