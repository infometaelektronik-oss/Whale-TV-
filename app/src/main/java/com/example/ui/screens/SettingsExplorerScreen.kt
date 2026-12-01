package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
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
import com.example.data.SettingsScanner
import com.example.model.SettingsCategory
import com.example.model.SettingsTarget
import com.example.ui.components.TvFocusableButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.theme.TvCardBg
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldSuccess
import com.example.ui.theme.TvPurpleAccent
import com.example.ui.theme.TvRoseError
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvUnfocusedBorder

@Composable
fun SettingsExplorerScreen(
    settings: List<SettingsTarget>,
    onRefresh: () -> Unit,
    onLaunchViaAdb: ((SettingsTarget) -> Unit)? = null
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    var lastActionMessage by remember { mutableStateOf<String?>(null) }
    var isSuccessMessage by remember { mutableStateOf(true) }
    var lastFailedTarget by remember { mutableStateOf<SettingsTarget?>(null) }

    val filteredList = if (selectedCategory == null) {
        settings
    } else {
        settings.filter { it.category == selectedCategory }
    }

    val availableCount = settings.count { it.isResolvable }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Başlık
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Ayarlar Tarayıcısı",
                            tint = TvCyanPrimary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "Tüm Sistem ve Gizli Ayar Ekranları",
                            color = TvTextPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Toplam ${settings.size} hedef tarandı: $availableCount doğrudan erişilebilir, TV aktiviteleri ve üretici menüleri",
                        color = TvTextSecondary,
                        fontSize = 14.sp
                    )
                }

                TvFocusableButton(
                    text = "Yeniden Tara",
                    onClick = onRefresh,
                    testTag = "btn_rescan_settings"
                )
            }
        }

        // Kategori Filtreleme Çubuğu
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TvFocusableButton(
                    text = "Tümü (${settings.size})",
                    onClick = { selectedCategory = null },
                    isHighlighted = selectedCategory == null,
                    testTag = "filter_all"
                )
                TvFocusableButton(
                    text = "Standart Ayarlar",
                    onClick = { selectedCategory = SettingsCategory.STANDARD },
                    isHighlighted = selectedCategory == SettingsCategory.STANDARD,
                    testTag = "filter_standard"
                )
                TvFocusableButton(
                    text = "Android TV Panelleri",
                    onClick = { selectedCategory = SettingsCategory.TV_SYSTEM },
                    isHighlighted = selectedCategory == SettingsCategory.TV_SYSTEM,
                    testTag = "filter_tv_system"
                )
                TvFocusableButton(
                    text = "Whale OS & Üretici Gizli",
                    onClick = { selectedCategory = SettingsCategory.VENDOR_HIDDEN },
                    isHighlighted = selectedCategory == SettingsCategory.VENDOR_HIDDEN,
                    testTag = "filter_vendor_hidden"
                )
                TvFocusableButton(
                    text = "Mühendislik & Fabrika",
                    onClick = { selectedCategory = SettingsCategory.ENGINEERING },
                    isHighlighted = selectedCategory == SettingsCategory.ENGINEERING,
                    testTag = "filter_engineering"
                )
            }
        }

        // Son işlem geri bildirimi kutusu
        if (lastActionMessage != null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isSuccessMessage) TvEmeraldSuccess.copy(alpha = 0.15f) else TvRoseError.copy(alpha = 0.15f),
                            RoundedCornerShape(8.dp)
                        )
                        .border(
                            1.dp,
                            if (isSuccessMessage) TvEmeraldSuccess else TvRoseError,
                            RoundedCornerShape(8.dp)
                        )
                        .padding(14.dp)
                ) {
                    Text(
                        text = lastActionMessage ?: "",
                        color = if (isSuccessMessage) TvEmeraldSuccess else TvRoseError,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (!isSuccessMessage && lastFailedTarget != null && onLaunchViaAdb != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        TvFocusableButton(
                            text = "Bu Menüyü ADB Remote İle Yetkili Aç",
                            onClick = {
                                onLaunchViaAdb(lastFailedTarget!!)
                            },
                            testTag = "btn_launch_failed_adb"
                        )
                    }
                }
            }
        }

        // Ayar Kartları Listesi
        items(filteredList, key = { it.id }) { target ->
            TvFocusableCard(
                onClick = {
                    val result = SettingsScanner.launchSetting(context, target)
                    result.onSuccess { msg ->
                        lastActionMessage = msg
                        isSuccessMessage = true
                        lastFailedTarget = null
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                    result.onFailure { err ->
                        lastActionMessage = err.message
                        isSuccessMessage = false
                        lastFailedTarget = target
                        Toast.makeText(context, err.message, Toast.LENGTH_SHORT).show()
                    }
                },
                testTag = "card_setting_${target.id}"
            ) { isFocused ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = target.title,
                                color = TvTextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            // Kategori Etiketi
                            val catColor = when (target.category) {
                                SettingsCategory.STANDARD -> TvCyanPrimary
                                SettingsCategory.TV_SYSTEM -> TvPurpleAccent
                                SettingsCategory.VENDOR_HIDDEN -> Color(0xFFFF9100)
                                SettingsCategory.ENGINEERING -> TvRoseError
                            }
                            Box(
                                modifier = Modifier
                                    .padding(start = 10.dp)
                                    .background(catColor.copy(alpha = 0.18f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = target.category.name,
                                    color = catColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = target.description,
                            color = TvTextSecondary,
                            fontSize = 13.sp
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Aksiyon: ${target.intentAction}" + (target.resolvedComponent?.let { " -> $it" } ?: ""),
                            color = TvTextMuted,
                            fontSize = 11.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Durum
                        val statusText = if (target.isResolvable) "ERİŞİLEBİLİR" else "BULUNAMADI"
                        val statusColor = if (target.isResolvable) TvEmeraldSuccess else TvRoseError

                        Box(
                            modifier = Modifier
                                .background(statusColor.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                .border(1.dp, statusColor.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = statusText,
                                color = statusColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .background(
                                    if (isFocused && target.isResolvable) TvCyanPrimary else TvCardBg,
                                    RoundedCornerShape(8.dp)
                                )
                                .border(
                                    1.dp,
                                    if (isFocused && target.isResolvable) Color.White else if (target.isResolvable) TvCyanPrimary else TvUnfocusedBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (isFocused && target.isResolvable) "BAŞLAT (OK)" else if (target.isResolvable) "Aç / Test Et" else "Desteklenmiyor",
                                color = if (isFocused && target.isResolvable) Color(0xFF090D16) else if (target.isResolvable) TvCyanPrimary else TvTextMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
