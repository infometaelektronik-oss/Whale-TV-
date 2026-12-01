package com.aistudio.whalecontrol.sqtv

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

/**
 * Whale OS TV Control Center resmi Device Admin / Device Owner alıcısı.
 * Paket ve bileşen adı: com.aistudio.whalecontrol.sqtv/.TvAdminReceiver
 */
class TvAdminReceiver : DeviceAdminReceiver() {
    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Toast.makeText(context, "Whale TV Control: Cihaz Yöneticisi Yetkisi Etkinleştirildi", Toast.LENGTH_SHORT).show()
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        Toast.makeText(context, "Whale TV Control: Cihaz Yöneticisi Yetkisi Kaldırıldı", Toast.LENGTH_SHORT).show()
    }
}
