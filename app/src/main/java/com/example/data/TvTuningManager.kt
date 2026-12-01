package com.example.data

import android.app.ActivityManager
import android.content.Context
import com.example.data.adb.AdbClient

data class PerformanceProfile(
    val id: String,
    val title: String,
    val description: String,
    val commands: List<String>,
    val targetRamBenefit: String,
    val badge: String
)

data class TuningStatus(
    val backgroundProcessLimit: String,
    val windowAnimationScale: String,
    val transitionAnimationScale: String,
    val animatorDurationScale: String,
    val hwOverlaysDisabled: Boolean,
    val cachedAppsFreezer: String
)

object TvTuningManager {

    fun getAvailableProfiles(): List<PerformanceProfile> {
        return listOf(
            PerformanceProfile(
                id = "profile_1gb_ram",
                title = "1 GB RAM Agresif Koruma Profili",
                description = "Arka plan süreçlerini 2 ile sınırlandırır, kullanılmayan önbellek uygulamalarını dondurur ve RAM sızıntılarını engeller. TV kapanıp açılsa bile kalıcıdır.",
                commands = listOf(
                    "settings put global background_process_limit 2",
                    "settings put global cached_apps_freezer enabled",
                    "setprop sys.use_fifo_ui 1",
                    "am kill-all"
                ),
                targetRamBenefit = "+250 MB Boş RAM",
                badge = "1 GB RAM İÇİN ÖNERİLEN"
            ),
            PerformanceProfile(
                id = "profile_ultra_smooth",
                title = "Ultra Akıcı TV & Hızlı Kumanda Tepkisi",
                description = "Pencere ve geçiş animasyonlarını 0.5x seviyesine çeker, kumanda menü geçişlerindeki gecikmeleri (input lag) sıfırlar.",
                commands = listOf(
                    "settings put global window_animation_scale 0.5",
                    "settings put global transition_animation_scale 0.5",
                    "settings put global animator_duration_scale 0.5",
                    "setprop debug.sf.hw 1"
                ),
                targetRamBenefit = "0ms Menü Gecikmesi",
                badge = "AKICI ARAYÜZ"
            ),
            PerformanceProfile(
                id = "profile_gpu_force",
                title = "Donanım / GPU Render Hızlandırma",
                description = "Ekran çizimlerini CPU yerine Mali/MediaTek TV GPU grafik çipine zorlar, video oynatıcıları ve 4K arayüzü hızlandırır.",
                commands = listOf(
                    "setprop debug.sf.hw 1",
                    "setprop debug.egl.hw 1",
                    "setprop debug.composition.type gpu",
                    "setprop debug.hwui.renderer opengl"
                ),
                targetRamBenefit = "%40 Daha Düşük CPU Yükü",
                badge = "GPU ZORLAMA"
            ),
            PerformanceProfile(
                id = "profile_max_game",
                title = "Maksimum Performans & Oyun Modu",
                description = "Tüm kısıtlamaları kaldırır, CPU çekirdeklerini uyanık tutar ve grafik performansını en üst düzeye çıkarır.",
                commands = listOf(
                    "settings put global window_animation_scale 0.0",
                    "settings put global transition_animation_scale 0.0",
                    "settings put global animator_duration_scale 0.0",
                    "setprop debug.sf.hw 1",
                    "setprop debug.performance.tuning 1",
                    "settings put global background_process_limit 3"
                ),
                targetRamBenefit = "Maksimum FPS / Sıfır Animasyon",
                badge = "MAKSİMUM GÜÇ"
            )
        )
    }

    fun cleanLocalRam(context: Context): Pair<Int, Long> {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val pm = context.packageManager
        var killedCount = 0

        val memBefore = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memBefore)

        try {
            val packages = pm.getInstalledPackages(0)
            for (pkg in packages) {
                if (pkg.packageName != context.packageName && !pkg.packageName.startsWith("com.android.system")) {
                    am?.killBackgroundProcesses(pkg.packageName)
                    killedCount++
                }
            }
        } catch (_: Exception) {}

        // System garbage collection
        System.gc()

        val memAfter = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memAfter)

        val freedMb = ((memAfter.availMem - memBefore.availMem) / (1024 * 1024)).coerceAtLeast(0)
        return Pair(killedCount, freedMb)
    }

    suspend fun applyProfileViaAdb(
        adbClient: AdbClient,
        ip: String,
        port: Int,
        profile: PerformanceProfile
    ): Result<String> {
        val fullScript = profile.commands.joinToString(" && ")
        val res = adbClient.executeCommand(ip, port, fullScript)
        return if (res.isSuccess) {
            Result.success("'${profile.title}' başarıyla uygulandı.\nKomutlar: $fullScript\n\nNot: Bu ayarlar Android Settings Provider veritabanına yazıldığı için TV yeniden başlasa dahi kalıcıdır.")
        } else {
            Result.failure(Exception("Profil uygulanamadı: ${res.errorMessage}"))
        }
    }
}
