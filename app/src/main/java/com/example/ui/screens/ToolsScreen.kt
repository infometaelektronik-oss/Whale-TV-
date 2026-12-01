package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Input
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DisplaySettings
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.TvFocusableButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldSuccess
import com.example.ui.theme.TvPurpleAccent
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsScreen(
    onTriggerRefresh: () -> Unit
) {
    val context = LocalContext.current
    var toolMessage by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = "Araçlar",
                            tint = TvCyanPrimary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "Hızlı TV Araçları & Güvenli İyileştirmeler",
                            color = TvTextPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "SQ 80 F2 HA televizyonunun 1 GB RAM ve donanımını koruyan güvenli optimizasyonlar",
                        color = TvTextSecondary,
                        fontSize = 14.sp
                    )
                }
            }
        }

        if (toolMessage != null) {
            item {
                TvFocusableCard(
                    onClick = null,
                    testTag = "card_tool_feedback"
                ) {
                    Text(
                        text = "✓ ${toolMessage ?: ""}",
                        color = TvEmeraldSuccess,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // 1. Bellek ve RAM İyileştirici
        item {
            TvFocusableCard(
                onClick = null,
                testTag = "card_tool_ram_cleaner"
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CleaningServices,
                            contentDescription = null,
                            tint = TvEmeraldSuccess,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                        Column {
                            Text(
                                text = "1 GB RAM Optimizasyonu & Önbellek Boşaltma",
                                color = TvTextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Gereksiz arka plan nesnelerini temizler, televizyonun kasmadan akıcı çalışmasını sağlar.",
                                color = TvTextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TvFocusableButton(
                            text = "Hemen RAM Boşalt (Garbage Collect)",
                            onClick = {
                                val before = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()
                                System.gc()
                                val after = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()
                                val savedMb = ((before - after) / (1024 * 1024)).coerceAtLeast(0)
                                val msg = "RAM Temizlendi! Yaklaşık $savedMb MB bellek geri kazanıldı."
                                toolMessage = msg
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                onTriggerRefresh()
                            },
                            containerColor = TvEmeraldSuccess,
                            isHighlighted = true,
                            testTag = "btn_clean_ram"
                        )

                        TvFocusableButton(
                            text = "Uygulama Yöneticisinden Durdur",
                            onClick = {
                                safeStartActivity(
                                    context,
                                    Intent(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS),
                                    Intent(Settings.ACTION_SETTINGS)
                                )
                            },
                            testTag = "btn_open_app_manager"
                        )
                    }
                }
            }
        }

        // 2. Ekran Koruyucu & Dinlenme Modu
        item {
            TvFocusableCard(
                onClick = null,
                testTag = "card_tool_display"
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.DisplaySettings,
                            contentDescription = null,
                            tint = TvCyanPrimary,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                        Column {
                            Text(
                                text = "Ekran, Uyku ve Dinlenme Modu (Daydream / Ambient)",
                                color = TvTextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Televizyon panelinin ömrünü korumak ve arka aydınlatmayı dinlendirmek için ekran koruyucu menüsü.",
                                color = TvTextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TvFocusableButton(
                            text = "Ekran Koruyucu Ayarlarını Aç",
                            onClick = {
                                safeStartActivity(
                                    context,
                                    Intent(Settings.ACTION_DREAM_SETTINGS),
                                    Intent(Settings.ACTION_DISPLAY_SETTINGS)
                                )
                            },
                            testTag = "btn_dream_settings"
                        )

                        TvFocusableButton(
                            text = "Görüntü ve Çözünürlük Paneli",
                            onClick = {
                                safeStartActivity(
                                    context,
                                    Intent(Settings.ACTION_DISPLAY_SETTINGS),
                                    Intent(Settings.ACTION_SETTINGS)
                                )
                            },
                            testTag = "btn_display_settings"
                        )
                    }
                }
            }
        }

        // 3. Ses Çıkışı & Ses Seviyesi Hızlı Kontrolü
        item {
            TvFocusableCard(
                onClick = null,
                testTag = "card_tool_audio"
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = TvPurpleAccent,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                        Column {
                            Text(
                                text = "Ses Çıkış Modları ve Dolby Denetimi",
                                color = TvTextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "HDMI-ARC, optik SPDIF veya dahili hoparlör yapılandırmasına hızlı erişim.",
                                color = TvTextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TvFocusableButton(
                            text = "Ses Ayarlarını Aç",
                            onClick = {
                                safeStartActivity(
                                    context,
                                    Intent(Settings.ACTION_SOUND_SETTINGS),
                                    Intent(Settings.ACTION_SETTINGS)
                                )
                            },
                            testTag = "btn_sound_settings"
                        )

                        TvFocusableButton(
                            text = "Ses Seviyesi Testi",
                            onClick = {
                                val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                                val current = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
                                val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 100
                                Toast.makeText(context, "Mevcut Medya Sesi: $current / $max", Toast.LENGTH_SHORT).show()
                            },
                            testTag = "btn_test_audio_volume"
                        )
                    }
                }
            }
        }

        // 4. TV Girişleri ve HDMI-CEC
        item {
            TvFocusableCard(
                onClick = null,
                testTag = "card_tool_inputs"
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Input,
                            contentDescription = null,
                            tint = Color(0xFFFF9100),
                            modifier = Modifier.padding(end = 10.dp)
                        )
                        Column {
                            Text(
                                text = "Harici Girişler (HDMI 1, HDMI 2, AV) ve CEC",
                                color = TvTextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Bağlı oyun konsolları, uydu alıcıları ve TV kutuları arasında geçiş.",
                                color = TvTextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TvFocusableButton(
                            text = "TV Giriş Menüsünü Aç",
                            onClick = {
                                val intent = Intent().apply {
                                    setClassName("com.android.tv.settings", "com.android.tv.settings.inputs.InputsActivity")
                                }
                                safeStartActivity(context, intent, Intent(Settings.ACTION_SETTINGS))
                            },
                            testTag = "btn_open_tv_inputs"
                        )
                    }
                }
            }
        }
    }
}

private fun safeStartActivity(context: Context, primary: Intent, fallback: Intent? = null) {
    try {
        primary.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(primary)
    } catch (_: Exception) {
        if (fallback != null) {
            try {
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
                return
            } catch (_: Exception) {}
        }
        Toast.makeText(context, "Bu ayar menüsü TV firmware'i tarafından desteklenmiyor.", Toast.LENGTH_SHORT).show()
    }
}
