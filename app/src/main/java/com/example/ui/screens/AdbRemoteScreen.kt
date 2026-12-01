package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.TvFocusableButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.theme.TvCardBg
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldSuccess
import com.example.ui.theme.TvFocusBorder
import com.example.ui.theme.TvRoseError
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvUnfocusedBorder

data class AdbQuickAction(
    val title: String,
    val description: String,
    val command: String,
    val icon: ImageVector,
    val tag: String
)

@Composable
fun AdbRemoteScreen(
    currentIp: String,
    currentPort: String,
    isExecuting: Boolean,
    consoleOutput: String,
    lastSuccess: Boolean?,
    onIpChange: (String) -> Unit,
    onPortChange: (String) -> Unit,
    onAutoDetectIp: () -> Unit,
    onExecuteCommand: (String) -> Unit
) {
    var customCommand by remember { mutableStateOf("") }

    val quickActions = listOf(
        AdbQuickAction(
            title = "Cihaz Sahibi (Device Owner) Ata",
            description = "Whale OS üzerinde tam sistem yönetimi ve arka plan izin ayrıcalığı kazandırır.",
            command = "dpm set-device-owner com.aistudio.whalecontrol.sqtv/.TvAdminReceiver",
            icon = Icons.Default.AdminPanelSettings,
            tag = "adb_action_device_owner"
        ),
        AdbQuickAction(
            title = "WRITE_SECURE_SETTINGS İznini Ver",
            description = "Animasyonları, sistem parametrelerini ve gizli global ayarları doğrudan değiştirmeyi açar.",
            command = "pm grant com.aistudio.whalecontrol.sqtv android.permission.WRITE_SECURE_SETTINGS",
            icon = Icons.Default.Security,
            tag = "adb_action_secure_settings"
        ),
        AdbQuickAction(
            title = "DUMP ve Sistem İnceleme İznini Ver",
            description = "Donanım, ekran ve sistem servislerinin tam dökümünü alma yetkisi sağlar.",
            command = "pm grant com.aistudio.whalecontrol.sqtv android.permission.DUMP",
            icon = Icons.Default.CheckCircle,
            tag = "adb_action_dump"
        ),
        AdbQuickAction(
            title = "CVTE / Whale OS Fabrika Modunu Güvenle Kapat",
            description = "Ekranda beliren kırmızı 'Factory Mode' ve donanım anahtar OSD katmanını (Keycode 218) güvenle kapatır.",
            command = "am start -n com.cvte.tv.hkcfac/.MainActivity && input keyevent 218 && input keyevent 218 && input keyevent 4 && input keyevent 111 && am force-stop com.cvte.tv.hkcfac && am force-stop com.mediatek.engineermode && am force-stop com.mstar.tv.setting && setprop persist.sys.factory.mode 0 && setprop vendor.mtk.factory.disable.input 0 && am start -a android.intent.action.MAIN -c android.intent.category.HOME",
            icon = Icons.Default.Close,
            tag = "adb_action_exit_factory"
        ),
        AdbQuickAction(
            title = "Geliştirici Seçeneklerini Kalıcı Aç",
            description = "Ayarlar menüsünde derleme numarasına tıklamadan geliştirici modunu aktif eder.",
            command = "settings put global development_settings_enabled 1",
            icon = Icons.Default.Terminal,
            tag = "adb_action_dev_options"
        ),
        AdbQuickAction(
            title = "TV Arayüzünü Hızlandır (0.5x Animasyon)",
            description = "Pencere, geçiş ve animatör sürelerini yarıya indirerek 1 GB RAM'li TV'yi seri hale getirir.",
            command = "settings put global window_animation_scale 0.5 && settings put global transition_animation_scale 0.5 && settings put global animator_duration_scale 0.5",
            icon = Icons.Default.Speed,
            tag = "adb_action_speedup"
        ),
        AdbQuickAction(
            title = "Arka Plan Süreç Sınırı (2 İşlem)",
            description = "Düşük RAM donanımında arka plan şişmesini engeller.",
            command = "settings put global background_process_limit 2",
            icon = Icons.Default.Speed,
            tag = "adb_action_bg_limit"
        ),
        AdbQuickAction(
            title = "Televizyonu Yeniden Başlat (Reboot)",
            description = "Televizyonun Android alt sistemini temiz şekilde yeniden başlatır.",
            command = "reboot",
            icon = Icons.Default.Refresh,
            tag = "adb_action_reboot"
        )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Başlık
        item {
            TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Terminal,
                                contentDescription = "ADB Terminal",
                                tint = TvCyanPrimary,
                                modifier = Modifier.size(28.dp).padding(end = 8.dp)
                            )
                            Text(
                                text = "Dahili ADB Ağ İstemcisi & Remote Yönetim",
                                color = TvTextPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (isExecuting) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = TvCyanPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "ADB İletişimi Sürüyor...",
                                    color = TvCyanPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Whale OS (SQ 80 F2 HA) televizyonunuza aynı Wi-Fi/Ethernet ağından veya yerel 127.0.0.1 loopback üzerinden ADB protokolüyle doğrudan bağlanın. Harici bilgisayar olmadan Device Owner yetkisi ve kısıtlı sistem izinlerini açın.",
                        color = TvTextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // IP ve Port Bağlantı Ayarları
        item {
            TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                Column {
                    Text(
                        text = "Hedef Televizyon Bağlantı Parametreleri",
                        color = TvTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = currentIp,
                            onValueChange = onIpChange,
                            label = { Text("TV IP Adresi (örn. 192.168.1.50 veya 127.0.0.1)") },
                            modifier = Modifier.weight(1.5f).testTag("input_adb_ip"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TvCyanPrimary,
                                unfocusedBorderColor = TvUnfocusedBorder,
                                focusedTextColor = TvTextPrimary,
                                unfocusedTextColor = TvTextPrimary
                            ),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = currentPort,
                            onValueChange = onPortChange,
                            label = { Text("Port") },
                            modifier = Modifier.width(100.dp).testTag("input_adb_port"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TvCyanPrimary,
                                unfocusedBorderColor = TvUnfocusedBorder,
                                focusedTextColor = TvTextPrimary,
                                unfocusedTextColor = TvTextPrimary
                            ),
                            singleLine = true
                        )

                        TvFocusableButton(
                            text = "Yerel TV IP Bul",
                            onClick = onAutoDetectIp,
                            testTag = "btn_auto_detect_ip"
                        )
                    }
                }
            }
        }

        // Hızlı ADB Aksiyonları Başlığı
        item {
            Text(
                text = "Hızlı Yetkilendirme ve Sistem Aksiyonları (Tek Tıkla Uygula)",
                color = TvTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // Quick Action Cards
        items(quickActions.size) { index ->
            val action = quickActions[index]
            val interactionSource = remember { MutableInteractionSource() }
            val isFocused by interactionSource.collectIsFocusedAsState()

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(action.tag)
                    .background(
                        if (isFocused) TvSurface else TvCardBg,
                        RoundedCornerShape(12.dp)
                    )
                    .border(
                        width = if (isFocused) 2.dp else 1.dp,
                        color = if (isFocused) TvFocusBorder else TvUnfocusedBorder,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = !isExecuting
                    ) {
                        onExecuteCommand(action.command)
                    }
                    .focusable(interactionSource = interactionSource)
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(TvCyanPrimary.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                            .border(1.dp, TvCyanPrimary.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = action.title,
                            tint = TvCyanPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = action.title,
                            color = TvTextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = action.description,
                            color = TvTextSecondary,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$ ${action.command}",
                            color = TvCyanPrimary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Box(
                        modifier = Modifier
                            .background(
                                if (isFocused) TvCyanPrimary else TvSurface,
                                RoundedCornerShape(8.dp)
                            )
                            .border(
                                1.dp,
                                if (isFocused) Color.White else TvCyanPrimary,
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (isFocused) "ÇALIŞTIR (OK)" else "Uygula",
                            color = if (isFocused) Color(0xFF090D16) else TvCyanPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Serbest Shell Komutu Girişi
        item {
            TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                Column {
                    Text(
                        text = "Özel ADB Shell Komutu",
                        color = TvTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = customCommand,
                            onValueChange = { customCommand = it },
                            placeholder = { Text("örn. pm list packages | getprop | dumpsys tv_input") },
                            modifier = Modifier.weight(1f).testTag("input_custom_adb_cmd"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TvCyanPrimary,
                                unfocusedBorderColor = TvUnfocusedBorder,
                                focusedTextColor = TvTextPrimary,
                                unfocusedTextColor = TvTextPrimary
                            ),
                            singleLine = true
                        )

                        TvFocusableButton(
                            text = "Gönder",
                            onClick = {
                                if (customCommand.isNotBlank()) {
                                    onExecuteCommand(customCommand)
                                }
                            },
                            testTag = "btn_send_custom_adb"
                        )
                    }
                }
            }
        }

        // Terminal Konsol Çıktısı
        item {
            TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ADB Konsol Çıktı Terminali",
                            color = TvTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        if (lastSuccess != null) {
                            val badgeColor = if (lastSuccess) TvEmeraldSuccess else TvRoseError
                            val badgeText = if (lastSuccess) "SON İŞLEM: BAŞARILI" else "SON İŞLEM: HATA"
                            Box(
                                modifier = Modifier
                                    .background(badgeColor.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                    .border(1.dp, badgeColor, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = badgeText,
                                    color = badgeColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF070B12), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = consoleOutput,
                            color = Color(0xFF64D2FF),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}
