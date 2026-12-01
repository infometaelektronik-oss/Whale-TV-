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
                id = "overscan_fix",
                title = "TV Overscan (Kenar Taşma) Onarımı",
                description = "TV ekranı kenarlardan dışarı taşıyorsa veya siyah şeritler varsa ekranı 25 piksel içeri çeker.",
                command = "wm overscan 25,25,25,25",
                resetCommand = "wm overscan reset",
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
                title = "HDMI CEC Kontrolünü Zorla Aç",
                description = "Soundbar, PlayStation ve harici uydu alıcısını TV kumandasıyla açıp kapatmayı aktif eder.",
                command = "cmd hdmi_control on && settings put global hdmi_control_enabled 1",
                resetCommand = "cmd hdmi_control off",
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
                description = "Televizyonun güç tasarrufu veya bekleme moduna girmesini tamamen devre dışı bırakır.",
                command = "svc power stayon true && settings put global stay_on_while_plugged_in 7",
                resetCommand = "svc power stayon false && settings put global stay_on_while_plugged_in 0",
                category = "GÜÇ & SİSTEM"
            ),
            ExtremeTvFeature(
                id = "exit_factory_mode",
                title = "Fabrika / Servis Modundan Güvenli Çıkış",
                description = "Yanlışlıkla açılan fabrika veya servis bilgi ekranını verileri sıfırlamadan güvenle kapatır ve ana ekrana döner.",
                command = "am start -n com.cvte.tv.hkcfac/.MainActivity && input keyevent 218 && input keyevent 218 && input keyevent 4 && input keyevent 111 && am force-stop com.cvte.tv.hkcfac && am force-stop com.mediatek.engineermode && am force-stop com.mstar.tv.setting && setprop persist.sys.factory.mode 0 && setprop vendor.mtk.factory.disable.input 0 && am start -a android.intent.action.MAIN -c android.intent.category.HOME",
                category = "SERVİS & KURTARMA"
            ),
            ExtremeTvFeature(
                id = "kill_all_bloat",
                title = "Gereksiz Arka Plan TV Servislerini Temizle",
                description = "1 GB RAM'i tüketen arka plan telemetri ve reklam süreçlerini anında sonlandırır.",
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
