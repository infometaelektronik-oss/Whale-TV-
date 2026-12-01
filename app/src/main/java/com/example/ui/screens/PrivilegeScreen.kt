package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PrivilegeInfo
import com.example.ui.components.TvFocusableButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.components.TvInfoChip
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldSuccess
import com.example.ui.theme.TvPurpleAccent
import com.example.ui.theme.TvRoseError
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivilegeScreen(
    privilege: PrivilegeInfo,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Başlık
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Ayrıcalık",
                            tint = TvCyanPrimary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "Uygulama Çalışma Ayrıcalığı ve Yetki Analizi",
                            color = TvTextPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Standart Kullanıcı, Cihaz Sahibi (Device Owner) ve Sistem/ROM Gereksinimleri",
                        color = TvTextSecondary,
                        fontSize = 14.sp
                    )
                }

                TvFocusableButton(
                    text = "Yetkileri Yenile",
                    onClick = onRefresh,
                    testTag = "btn_refresh_privilege"
                )
            }
        }

        // Mevcut Çalışma Modu Özeti
        item {
            TvFocusableCard(
                onClick = null,
                testTag = "card_current_privilege_mode"
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Mevcut Çalışma Seviyesi",
                        color = TvCyanPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TvInfoChip(
                            label = "Standart Kullanıcı",
                            value = if (privilege.isStandardApp) "EVET (Varsayılan)" else "HAYIR",
                            isSuccess = privilege.isStandardApp
                        )
                        TvInfoChip(
                            label = "Cihaz Sahibi (Device Owner)",
                            value = if (privilege.isDeviceOwner) "AKTİF" else "PASİF",
                            isSuccess = privilege.isDeviceOwner
                        )
                        TvInfoChip(
                            label = "Sistem Uygulaması (ROM)",
                            value = if (privilege.isSystemApp) "AKTİF" else "HAYIR",
                            isSuccess = privilege.isSystemApp
                        )
                        TvInfoChip(
                            label = "Ayrıcalıklı (/system/priv-app)",
                            value = if (privilege.isPrivilegedApp) "AKTİF" else "HAYIR",
                            isSuccess = privilege.isPrivilegedApp
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Uygulama Paketi: ${privilege.appPackageName}",
                        color = TvTextSecondary,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Sertifika SHA-256: ${privilege.appSigner}",
                        color = TvTextMuted,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // 4 Seviye Karşılaştırma Rehberi
        item {
            TvFocusableCard(
                onClick = null,
                testTag = "card_privilege_tiers"
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Android TV Yetki Seviyeleri ve Whale OS Gereksinimleri",
                        color = TvCyanPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    val tiers = listOf(
                        Triple(
                            "1. Standart TV Uygulaması (Şu Anki Mod)",
                            "Herhangi bir özel hak gerektirmez. Güvenlidir, TV firmware'ine zarar vermez. Sistemdeki tüm yasal ayar ekranlarını başlatabilir, donanım bilgilerini okur ve kullanıcıya doğrudan kontrol sunar.",
                            TvEmeraldSuccess
                        ),
                        Triple(
                            "2. Cihaz Sahibi (Device Owner / Otel Modu)",
                            "Root GEREKTİRMEZ! Android'in resmi kurumsal yönetim API'sidir. Bilgisayardan USB/Wi-Fi ADB ile televizyona atanır. Uygulama güncellemelerini sessizce yapabilir, ekranı kilitleyebilir ve arka plan süreçlerini sınırlayabilir.",
                            TvPurpleAccent
                        ),
                        Triple(
                            "3. ADB ile Verilen Ayrıcalıklı İzinler (Tavsiye Edilen)",
                            "Root atmadan, TV garantisini bozmadan yalnızca istediğiniz tekil sistem izinlerini açma yöntemi (örn: WRITE_SECURE_SETTINGS, DUMP). Bilgisayardan tek bir satır komut girilerek verilir.",
                            TvCyanPrimary
                        ),
                        Triple(
                            "4. Sistem / Üretici ROM İmzası (Firmware Seviyesi)",
                            "Whale OS / Zeasn platform imza anahtarı gerektirir veya cihazın bootloader'ının açılarak root ile APK'nın /system/priv-app klasörüne yerleştirilmesini gerektirir. Üretici onayı olmadan doğrudan elde edilemez.",
                            TvRoseError
                        )
                    )

                    tiers.forEach { (title, desc, color) ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .background(Color(0xFF0F172A), RoundedCornerShape(8.dp))
                                .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .padding(12.dp)
                        ) {
                            Text(text = title, color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = desc, color = TvTextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // ADB Komutları ve Panoya Kopyalama
        item {
            TvFocusableCard(
                onClick = null,
                testTag = "card_adb_commands"
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Bilgisayardan Verilebilecek Güvenli ADB Komutları",
                        color = TvCyanPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Televizyonunuzda Geliştirici Seçenekleri'nden USB veya Kablosuz Hata Ayıklama (ADB) açıkken çalıştırın:",
                        color = TvTextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    // Cihaz sahibi komutu
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF070B14), RoundedCornerShape(6.dp))
                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(6.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "# 1. Bu uygulamayı Cihaz Sahibi (Device Owner) Yapma:",
                            color = TvTextMuted,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = privilege.adbOwnerCommand,
                                color = TvEmeraldSuccess,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            TvFocusableButton(
                                text = "Kopyala",
                                onClick = {
                                    copyToClipboard(context, privilege.adbOwnerCommand, "Komut kopyalandı")
                                },
                                testTag = "btn_copy_owner_cmd"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Ayrıcalıklı izin komutları
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF070B14), RoundedCornerShape(6.dp))
                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(6.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "# 2. Root Olmadan Güvenli Sistem İzinlerini Verme:",
                            color = TvTextMuted,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        privilege.adbGrantCommands.forEach { cmd ->
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = cmd,
                                    color = TvCyanPrimary,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                TvFocusableButton(
                                    text = "Kopyala",
                                    onClick = {
                                        copyToClipboard(context, cmd, "Komut kopyalandı")
                                    },
                                    testTag = "btn_copy_grant_cmd"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String, toastMsg: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    val clip = ClipData.newPlainText("Whale TV Control ADB", text)
    clipboard?.setPrimaryClip(clip)
    Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
}
