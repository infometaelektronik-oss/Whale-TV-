package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DevOptionsDetector
import com.example.data.DeviceOwnerManager
import com.example.model.DeviceOwnerAnalysis
import com.example.model.UserExecutionLevel
import com.example.ui.components.TvFocusableButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.components.TvInfoChip
import com.example.ui.theme.TvAmberWarning
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldSuccess
import com.example.ui.theme.TvPurpleAccent
import com.example.ui.theme.TvRoseError
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvUnfocusedBorder

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceOwnerScreen(
    analysis: DeviceOwnerAnalysis,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current
    var actionFeedback by remember { mutableStateOf<String?>(null) }
    var isFeedbackSuccess by remember { mutableStateOf(true) }
    var confirmReboot by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Başlık
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Device Owner",
                            tint = TvCyanPrimary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "Device Owner (Cihaz Sahibi) Yönetim Modülü",
                            color = TvTextPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Android'in resmi DevicePolicyManager API'si ile tam televizyon denetimi ve yetki analizi",
                        color = TvTextSecondary,
                        fontSize = 14.sp
                    )
                }

                TvFocusableButton(
                    text = "Yetkiyi Doğrula",
                    onClick = onRefresh,
                    containerColor = TvCyanPrimary,
                    isHighlighted = true,
                    testTag = "btn_verify_do_status"
                )
            }
        }

        // Geri bildirim kutusu (varsa)
        if (actionFeedback != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isFeedbackSuccess) TvEmeraldSuccess.copy(alpha = 0.15f) else TvRoseError.copy(alpha = 0.15f),
                            RoundedCornerShape(8.dp)
                        )
                        .border(
                            1.dp,
                            if (isFeedbackSuccess) TvEmeraldSuccess else TvRoseError,
                            RoundedCornerShape(8.dp)
                        )
                        .padding(14.dp)
                ) {
                    Text(
                        text = actionFeedback ?: "",
                        color = if (isFeedbackSuccess) TvEmeraldSuccess else TvRoseError,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 1. Mevcut Kullanıcı Seviyesi & Canlı API Doğrulama Kartı
        item {
            val levelColor = when (analysis.currentLevel) {
                UserExecutionLevel.DEVICE_OWNER -> TvEmeraldSuccess
                UserExecutionLevel.SYSTEM_APP -> TvCyanPrimary
                UserExecutionLevel.DEVICE_ADMIN -> TvPurpleAccent
                UserExecutionLevel.NORMAL_USER -> TvAmberWarning
            }

            TvFocusableCard(
                onClick = onRefresh,
                testTag = "card_do_level_status"
            ) { isFocused ->
                Column(modifier = Modifier.padding(20.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1f, fill = false),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (analysis.isDeviceOwner) Icons.Default.CheckCircle else Icons.Default.Security,
                                contentDescription = null,
                                tint = levelColor,
                                modifier = Modifier.padding(end = 10.dp)
                            )
                            Column {
                                Text(
                                    text = "Mevcut Yetki Seviyesi: ${analysis.currentLevel.label}",
                                    color = levelColor,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = analysis.currentLevel.description,
                                    color = TvTextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .background(levelColor.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                .border(1.5.dp, levelColor, RoundedCornerShape(8.dp))
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (analysis.isDeviceOwner) "TAM YETKİ" else "STANDART / SINIRLI",
                                color = levelColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Canlı Sistem Doğrulama Günlüğü
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF070B14), RoundedCornerShape(6.dp))
                            .border(1.dp, TvUnfocusedBorder, RoundedCornerShape(6.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = analysis.verificationLog,
                            color = if (analysis.isDeviceOwner) TvEmeraldSuccess else TvTextMuted,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // 2. Gerçek Cihaz Uyumluluk & Engelleyici Analizi (Neden Device Owner Olamaz?)
        item {
            TvFocusableCard(
                onClick = null,
                testTag = "card_do_eligibility"
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (analysis.isDeviceOwnerEligible || analysis.isDeviceOwner) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (analysis.isDeviceOwnerEligible || analysis.isDeviceOwner) TvEmeraldSuccess else TvAmberWarning,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                        Text(
                            text = "Gerçek Cihaz Uyumluluk ve Atanabilirlik Denetimi",
                            color = TvCyanPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TvInfoChip(
                            label = "Cihazdaki Hesaplar",
                            value = "${analysis.accountCount} Adet",
                            isSuccess = analysis.accountCount == 0
                        )
                        TvInfoChip(
                            label = "Kullanıcı Profili",
                            value = "${analysis.userCount} Profil",
                            isSuccess = analysis.userCount <= 1
                        )
                        TvInfoChip(
                            label = "Cihaz Kurulumu",
                            value = if (analysis.isProvisioned) "Tamamlandı" else "Kurulum Bekliyor"
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (analysis.blockers.isNotEmpty()) {
                        Text(
                            text = "ATAMAYI ENGELLEYEN UNSURLAR (Android Güvenlik Politikası):",
                            color = TvRoseError,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        analysis.blockers.forEach { blocker ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .background(TvRoseError.copy(alpha = 0.1f), RoundedCornerShape(6.dp))
                                    .border(1.dp, TvRoseError.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = TvRoseError,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                                Text(
                                    text = blocker,
                                    color = Color(0xFFFFCDD2),
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        TvFocusableButton(
                            text = "TV Hesaplar Menüsünü Aç (Hesapları Geçici Kaldır)",
                            onClick = {
                                try {
                                    val intent = Intent().apply {
                                        setClassName("com.android.tv.settings", "com.android.tv.settings.accounts.AccountsActivity")
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    try {
                                        context.startActivity(Intent(Settings.ACTION_SYNC_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                    } catch (_: Exception) {
                                        try {
                                            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                        } catch (_: Exception) {
                                            Toast.makeText(context, "Hesap ayarları bu TV firmware'inde açılamadı.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            },
                            containerColor = TvAmberWarning,
                            testTag = "btn_open_accounts_settings"
                        )
                    } else {
                        Text(
                            text = if (analysis.isDeviceOwner) "Cihazınızda tam Cihaz Sahibi yetkisi aktiftir." else "Cihazınızda engelleyici hesap bulunmuyor. ADB üzerinden doğrudan atanmaya hazır!",
                            color = TvEmeraldSuccess,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // 3. TV İçinden Yerel (Loopback) USB / Wireless ADB Yöntemi
        item {
            TvFocusableCard(
                onClick = null,
                testTag = "card_local_loopback_adb"
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Wifi,
                            contentDescription = null,
                            tint = TvCyanPrimary,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                        Text(
                            text = "TV Kendi İçinden (Yerel Loopback) ADB İle Yetkilendirme",
                            color = TvCyanPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Android güvenlik modeli hiçbir uygulamanın KENDİ KENDİNE Device Owner yetkisi vermesine izin vermez. Ancak televizyon kendi içinde yerel ADB loopback (127.0.0.1:5555) çalıştırarak dışarıdan bir bilgisayar bağlanmış gibi yetki alabilir:",
                        color = TvTextSecondary,
                        fontSize = 13.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF070B14), RoundedCornerShape(8.dp))
                            .border(1.dp, TvUnfocusedBorder, RoundedCornerShape(8.dp))
                            .padding(14.dp)
                    ) {
                        Column {
                            Text(
                                text = "1. Geliştirici Seçenekleri'nden 'Ağ Üzerinden Hata Ayıklama (ADB)' özelliğini açın.",
                                color = TvTextPrimary,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "2. TV'de LADB / Termux kurup 'adb connect 127.0.0.1:5555' komutunu çalıştırın ya da aynı Wi-Fi'deki telefondan Bugjaeger ile bağlanın.",
                                color = TvTextPrimary,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "3. Aşağıdaki resmi atama komutunu çalıştırın:",
                                color = TvTextPrimary,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = analysis.dpmAdbCommand,
                                color = TvEmeraldSuccess,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TvFocusableButton(
                            text = "Komutu Kopyala",
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val clip = ClipData.newPlainText("DPM Command", analysis.dpmAdbCommand)
                                clipboard?.setPrimaryClip(clip)
                                Toast.makeText(context, "ADB Komutu Panoya Kopyalandı", Toast.LENGTH_SHORT).show()
                            },
                            testTag = "btn_copy_dpm_cmd"
                        )

                        TvFocusableButton(
                            text = "Geliştirici / ADB Ayarlarını Aç",
                            onClick = {
                                val res = DevOptionsDetector.launchBestDevSettings(context)
                                res.onSuccess { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                res.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                            },
                            testTag = "btn_open_dev_for_adb"
                        )
                    }
                }
            }
        }

        // 4. Device Admin ile Device Owner Arasındaki Farklar Tablosu
        item {
            TvFocusableCard(
                onClick = null,
                testTag = "card_admin_vs_owner"
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Device Admin (Yönetici) ile Device Owner (Cihaz Sahibi) Farkı",
                        color = TvCyanPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        analysis.capabilitiesUnlocked.forEach { (capName, isUnlocked) ->
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF0F172A), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = capName,
                                    color = TvTextPrimary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f, fill = false)
                                )

                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (isUnlocked) TvEmeraldSuccess.copy(alpha = 0.2f) else TvTextMuted.copy(alpha = 0.15f),
                                            RoundedCornerShape(4.dp)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = if (isUnlocked) "AKTİF" else "KİLİTLİ (DO Gerekir)",
                                        color = if (isUnlocked) TvEmeraldSuccess else TvTextMuted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Device Owner Güç Araçları (Yalnızca DO Yetkisinde Çalışır, Canlı Doğrulamalı)
        item {
            TvFocusableCard(
                onClick = null,
                testTag = "card_do_power_tools"
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Device Owner Yetki Araçları (Resmi DevicePolicyManager API)",
                        color = TvCyanPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Yalnızca uygulama Cihaz Sahibi olarak atandığında çalışır. Sahte yetki gösterilmez:",
                        color = TvTextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TvFocusableButton(
                            text = "Tüm İzinleri Sessizce Zorla",
                            onClick = {
                                confirmReboot = false
                                val res = DeviceOwnerManager.grantAllPermissionsSilently(context)
                                res.onSuccess {
                                    actionFeedback = it
                                    isFeedbackSuccess = true
                                }
                                res.onFailure {
                                    actionFeedback = it.message
                                    isFeedbackSuccess = false
                                }
                            },
                            isHighlighted = analysis.isDeviceOwner,
                            testTag = "btn_do_grant_all"
                        )

                        TvFocusableButton(
                            text = "Durum Çubuğunu Kilitle",
                            onClick = {
                                confirmReboot = false
                                val res = DeviceOwnerManager.setStatusBarDisabled(context, true)
                                res.onSuccess {
                                    actionFeedback = it
                                    isFeedbackSuccess = true
                                }
                                res.onFailure {
                                    actionFeedback = it.message
                                    isFeedbackSuccess = false
                                }
                            },
                            isHighlighted = analysis.isDeviceOwner,
                            testTag = "btn_do_lock_statusbar"
                        )

                        TvFocusableButton(
                            text = "Durum Çubuğunu Aç",
                            onClick = {
                                confirmReboot = false
                                val res = DeviceOwnerManager.setStatusBarDisabled(context, false)
                                res.onSuccess {
                                    actionFeedback = it
                                    isFeedbackSuccess = true
                                }
                                res.onFailure {
                                    actionFeedback = it.message
                                    isFeedbackSuccess = false
                                }
                            },
                            isHighlighted = analysis.isDeviceOwner,
                            testTag = "btn_do_unlock_statusbar"
                        )

                        TvFocusableButton(
                            text = if (confirmReboot) "EMİN MİSİNİZ? Tekrar Basın (Reboot)" else "TV'yi Yeniden Başlat (Reboot)",
                            onClick = {
                                if (!confirmReboot) {
                                    confirmReboot = true
                                    actionFeedback = "Güvenlik Onayı: TV'yi yeniden başlatmak için 'Yeniden Başlat' butonuna bir kez daha basın."
                                    isFeedbackSuccess = true
                                } else {
                                    confirmReboot = false
                                    val res = DeviceOwnerManager.rebootDevice(context)
                                    res.onSuccess {
                                        actionFeedback = it
                                        isFeedbackSuccess = true
                                    }
                                    res.onFailure {
                                        actionFeedback = it.message
                                        isFeedbackSuccess = false
                                    }
                                }
                            },
                            containerColor = TvRoseError,
                            isHighlighted = confirmReboot || analysis.isDeviceOwner,
                            testTag = "btn_do_reboot"
                        )
                    }
                }
            }
        }
    }
}
