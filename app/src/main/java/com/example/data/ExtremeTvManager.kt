package com.example.data

import com.example.data.adb.AdbClient

data class ExtremeTvFeature(
    val id: String,
    val title: String,
    val description: String,
    val command: String,
    val category: String,
    val resetCommand: String? = null
)

object ExtremeTvManager {

    fun getExtremeFeatures(): List<ExtremeTvFeature> {
        return listOf(
            ExtremeTvFeature(
                id = "exit_factory_mode",
                title = "CVTE / Whale OS Fabrika Modunu Güvenle Kapat",
                description = "Açık kalmış Factory Mode / servis OSD katmanını verileri sıfırlamadan ve tekrar tetiklemeden güvenle kapatır.",
                command = "am force-stop com.cvte.tv.hkcfac ; am force-stop com.mediatek.engineermode ; am force-stop com.mstar.tv.setting ; setprop persist.sys.factory.mode 0 ; setprop vendor.mtk.factory.disable.input 0 ; input keyevent 4 ; am start -a android.intent.action.MAIN -c android.intent.category.HOME",
                category = "SERVİS & KURTARMA"
            ),
            ExtremeTvFeature(
                id = "display_reset_safe",
                title = "Ekran Çözünürlük ve DPI'yı Fabrika Varsayılanına Sıfırla",
                description = "Yanlış DPI veya ekran ölçeği ayarları sonrası TV arayüzünü orijinal boyutuna güvenle döndürür.",
                command = "wm density reset && wm size reset",
                category = "EKRAN & ÇÖZÜNÜRLÜK"
            ),
            ExtremeTvFeature(
                id = "density_compact",
                title = "Kompakt TV DPI (280 DPI)",
                description = "Yazıları ve ikonları küçülterek ekranda aynı anda daha fazla TV içeriği ve ayar gösterir.",
                command = "wm density 280",
                resetCommand = "wm density reset",
                category = "EKRAN & ÇÖZÜNÜRLÜK"
            ),
            ExtremeTvFeature(
                id = "density_large",
                title = "Büyük TV DPI (360 DPI)",
                description = "Uzak mesafeden TV izleyenler için yazıları ve butonları belirgin şekilde büyütür.",
                command = "wm density 360",
                resetCommand = "wm density reset",
                category = "EKRAN & ÇÖZÜNÜRLÜK"
            ),
            ExtremeTvFeature(
                id = "hdmi_cec_force",
                title = "HDMI CEC Kontrolünü Aç",
                description = "Soundbar, oyun konsolu ve uydu alıcısını TV kumandasıyla birlikte yönetmeyi etkinleştirir.",
                command = "cmd hdmi_control on && settings put global hdmi_control_enabled 1",
                resetCommand = "cmd hdmi_control off && settings put global hdmi_control_enabled 0",
                category = "HDMI & GİRİŞLER"
            ),
            ExtremeTvFeature(
                id = "hdmi_switch_1",
                title = "HDMI 1 Girişine Geçiş Yap",
                description = "Televizyonun giriş kaynağını doğrudan HDMI 1 portuna yönlendirir.",
                command = "input keyevent KEYCODE_TV_INPUT_HDMI_1 || input keyevent 243",
                category = "HDMI & GİRİŞLER"
            ),
            ExtremeTvFeature(
                id = "hdmi_switch_2",
                title = "HDMI 2 (eARC) Girişine Geçiş Yap",
                description = "Televizyonun giriş kaynağını HDMI 2 ses/görüntü portuna yönlendirir.",
                command = "input keyevent KEYCODE_TV_INPUT_HDMI_2 || input keyevent 244",
                category = "HDMI & GİRİŞLER"
            ),
            ExtremeTvFeature(
                id = "stay_awake_always",
                title = "Sürekli Açık TV Modu (Kapanmayı Engelle)",
                description = "Uzun indirme veya teşhis sırasında televizyonun uyku moduna girmesini geçici olarak engeller.",
                command = "svc power stayon true && settings put global stay_on_while_plugged_in 7",
                resetCommand = "svc power stayon false && settings put global stay_on_while_plugged_in 0",
                category = "GÜÇ & SİSTEM"
            ),
            ExtremeTvFeature(
                id = "kill_all_bloat",
                title = "Arka Plan Önbelleğini ve Geçici Süreçleri Temizle",
                description = "1 GB RAM üzerindeki geçici önbellek dosyalarını güvenli şekilde boşaltır (sistem servislerine dokunmaz).",
                command = "am kill-all && pm trim-caches 200M",
                category = "GÜÇ & SİSTEM"
            )
        )
    }

    suspend fun executeFeature(
        adbClient: AdbClient,
        ip: String,
        port: Int,
        command: String
    ): Result<String> {
        val res = adbClient.executeCommand(ip, port, command)
        return if (res.isSuccess) {
            Result.success("Komut uygulandı: $command\n${res.output}")
        } else {
            Result.failure(Exception("Komut başarısız oldu: ${res.errorMessage}"))
        }
    }
}
