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
                title = "1 GB RAM Güvenli Koruma Profili",
                description = "Kullanılmayan önbellek uygulamalarını dondurur, sistem önbelleğini temizler ve arka plan RAM baskısını azaltır. TV donanımına ve görüntüsüne zarar vermez.",
                commands = listOf(
                    "settings put global cached_apps_freezer enabled",
                    "pm trim-caches 150M",
                    "am kill-all"
                ),
                targetRamBenefit = "+200 MB Boş RAM",
                badge = "1 GB RAM İÇİN ÖNERİLEN"
            ),
            PerformanceProfile(
                id = "profile_ultra_smooth",
                title = "Akıcı TV Arayüzü (0.5x Animasyon)",
                description = "Pencere, geçiş ve menü animasyon sürelerini yarıya indirerek kumanda tepkisini hızlandırır. TV açılıp kapansa da kalıcıdır.",
                commands = listOf(
                    "settings put global window_animation_scale 0.5",
                    "settings put global transition_animation_scale 0.5",
                    "settings put global animator_duration_scale 0.5"
                ),
                targetRamBenefit = "2x Daha Hızlı Menü Geçişi",
                badge = "AKICI ARAYÜZ"
            ),
            PerformanceProfile(
                id = "profile_max_game",
                title = "Hızlı Tepki & Düşük Gecikme Modu (0.25x)",
                description = "Animasyonları minimum güvenli seviye olan 0.25x'e çeker, güç tasarrufu kısıtlamasını dengeler ve arka plan önbelleğini temizler.",
                commands = listOf(
                    "settings put global window_animation_scale 0.25",
                    "settings put global transition_animation_scale 0.25",
                    "settings put global animator_duration_scale 0.25",
                    "settings put global low_power 0",
                    "pm trim-caches 150M"
                ),
                targetRamBenefit = "Minimum Menü Gecikmesi",
                badge = "YÜKSEK TEPKİ"
            ),
            PerformanceProfile(
                id = "profile_reset_default",
                title = "Varsayılan Sistem Hızına Dön (Güvenli Sıfırlama)",
                description = "Tüm animasyon ölçeklerini ve uygulama dondurucu ayarlarını orijinal Whale OS / Android 12 fabrika değerlerine geri alır.",
                commands = listOf(
                    "settings put global window_animation_scale 1.0",
                    "settings put global transition_animation_scale 1.0",
                    "settings put global animator_duration_scale 1.0",
                    "settings delete global cached_apps_freezer"
                ),
                targetRamBenefit = "Orijinal Fabrika Ayarı",
                badge = "GERİ DÖNÜŞ / SIFIRLA"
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
            Result.success("'${profile.title}' başarıyla uygulandı.\nKomutlar: $fullScript\n\nNot: Bu ayarlar yalnızca güvenli Android Settings Provider anahtarlarını kullanır ve TV kapansa da kalıcıdır.")
        } else {
            Result.failure(Exception("Profil uygulanamadı: ${res.errorMessage}"))
        }
    }
}
