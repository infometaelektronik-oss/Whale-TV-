package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DevOptionsDetector
import com.example.model.DevOptionsStatus
import com.example.ui.components.TvFocusableButton
import com.example.ui.components.TvFocusableCard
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
fun DevOptionsScreen(
    status: DevOptionsStatus,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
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
                            imageVector = Icons.Default.DeveloperMode,
                            contentDescription = "Geliştirici Modu",
                            tint = TvCyanPrimary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "Geliştirici Seçenekleri & ADB İncelemesi",
                            color = TvTextPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Whale OS üzerinde geliştirici ayarlarına ve ADB hata ayıklamasına doğrudan erişim",
                        color = TvTextSecondary,
                        fontSize = 14.sp
                    )
                }

                TvFocusableButton(
                    text = "Durumu Yenile",
                    onClick = onRefresh,
                    testTag = "btn_refresh_dev_status"
                )
            }
        }

        // Ana Durum Kartı
        item {
            val statusColor = if (status.isEnabled) TvEmeraldSuccess else TvAmberWarning
            val statusIcon = if (status.isEnabled) Icons.Default.CheckCircle else Icons.Default.Warning

            TvFocusableCard(
                onClick = null,
                testTag = "card_dev_status_main"
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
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
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.padding(end = 12.dp)
                            )
                            Column {
                                Text(
                                    text = if (status.isEnabled) "GELİŞTİRİCİ SEÇENEKLERİ AÇIK VE KULLANIMA HAZIR" else "GELİŞTİRİCİ SEÇENEKLERİ HENÜZ ETKİNLEŞTİRİLMEDİ",
                                    color = statusColor,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = status.notes,
                                    color = TvTextSecondary,
                                    fontSize = 14.sp
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .background(statusColor.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                .border(1.dp, statusColor, RoundedCornerShape(8.dp))
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (status.isEnabled) "AKTİF" else "KAPALI",
                                color = statusColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 1-Click Launch Button
                        TvFocusableButton(
                            text = if (status.isEnabled) "Geliştirici Seçeneklerini Doğrudan Aç" else "Cihaz Bilgisini Aç (Derleme No'ya Git)",
                            onClick = {
                                if (status.isEnabled) {
                                    val res = DevOptionsDetector.launchBestDevSettings(context)
                                    res.onSuccess { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                    res.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                                } else {
                                    val res = DevOptionsDetector.launchAboutDeviceInfo(context)
                                    res.onSuccess { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                    res.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                                }
                            },
                            containerColor = if (status.isEnabled) TvEmeraldSuccess else TvAmberWarning,
                            isHighlighted = true,
                            testTag = "btn_launch_dev_options"
                        )

                        // Bypass direct intent test
                        TvFocusableButton(
                            text = "Doğrudan TV Aktivitesini Zorla (Bypass)",
                            onClick = {
                                val res = DevOptionsDetector.launchBestDevSettings(context)
                                res.onSuccess { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                res.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                            },
                            containerColor = TvPurpleAccent,
                            testTag = "btn_force_bypass_dev"
                        )
                    }
                }
            }
        }

        // ADB ve Ağ Debug Durumu
        item {
            TvFocusableCard(
                onClick = null,
                testTag = "card_adb_info"
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "USB & Ağ Üzerinden Hata Ayıklama (ADB) Durumu",
                        color = TvCyanPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "SQ 80 F2 HA televizyonuna bilgisayardan veya yerel ağdan kablosuz bağlanmak için ADB gereklidir.",
                        color = TvTextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column {
                            Text(
                                text = "ADB Hata Ayıklama:",
                                color = TvTextMuted,
                                fontSize = 13.sp
                            )
                            Text(
                                text = if (status.isAdbEnabled) "AÇIK (USB ve Ağ Debug İzinli)" else "KAPALI (Geliştirici seçeneklerinden açınız)",
                                color = if (status.isAdbEnabled) TvEmeraldSuccess else TvRoseError,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        TvFocusableButton(
                            text = "Geliştirici Menüsünden ADB'yi Aç",
                            onClick = {
                                val res = DevOptionsDetector.launchBestDevSettings(context)
                                res.onSuccess { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                res.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                            },
                            testTag = "btn_open_adb_settings"
                        )
                    }
                }
            }
        }

        // Kumanda Rehberi (Kullanıcı Dostu Açıklama)
        item {
            TvFocusableCard(
                onClick = {
                    val res = DevOptionsDetector.launchAboutDeviceInfo(context)
                    res.onSuccess { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                    res.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                },
                testTag = "card_build_number_guide"
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = TvCyanPrimary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "Geliştirici Seçeneklerini Açma Rehberi (Tek Seferlik)",
                            color = TvCyanPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Eğer televizyonunuzda geliştirici seçenekleri daha önce hiç açılmadıysa:",
                        color = TvTextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val steps = listOf(
                        "1. Yukarıdaki 'Cihaz Bilgisini Aç' butonuna basarak doğrudan Hakkında ekranına gidin.",
                        "2. Kumandanızın Aşağı (DOWN) tuşu ile 'Derleme Numarası' (Build Number / Version) seçeneğinin üzerine gelin.",
                        "3. Kumandanızın orta OK tuşuna arka arkaya 7 defa basın.",
                        "4. Ekranda 'Artık bir geliştiricisiniz!' mesajını gördüğünüzde bu uygulamaya geri dönün.",
                        "5. Artık bu ekran üzerinden tek tıkla doğrudan Geliştirici Seçeneklerini açabilirsiniz!"
                    )

                    steps.forEach { step ->
                        Text(
                            text = step,
                            color = TvTextPrimary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
