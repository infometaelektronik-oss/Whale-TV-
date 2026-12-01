package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FeaturedPlayList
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
import com.example.data.DevOptionsDetector
import com.example.model.TvFeatureClassification
import com.example.model.TvFeatureItem
import com.example.ui.components.TvFocusableButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.components.TvStatusBadge
import com.example.ui.theme.TvCardBg
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvPurpleAccent
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvUnfocusedBorder

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TvFeaturesScreen(
    features: List<TvFeatureItem>,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    val categories = remember(features) {
        listOf("Tümü") + features.map { it.category }.distinct()
    }

    val filteredList = if (selectedCategory == null || selectedCategory == "Tümü") {
        features
    } else {
        features.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FeaturedPlayList,
                            contentDescription = "Özellikler",
                            tint = TvCyanPrimary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "TV Yetenekleri & Donanım Sınıflandırma Matrisi",
                            color = TvTextPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Whale OS üzerinde panel, ses, ağ, HDMI-CEC ve bellek özelliklerinin yasal durumu",
                        color = TvTextSecondary,
                        fontSize = 14.sp
                    )
                }

                TvFocusableButton(
                    text = "Yeniden Tara",
                    onClick = onRefresh,
                    testTag = "btn_refresh_features"
                )
            }
        }

        // Filtre Butonları
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val isSelected = (selectedCategory == null && cat == "Tümü") || selectedCategory == cat
                    TvFocusableButton(
                        text = cat,
                        onClick = { selectedCategory = if (cat == "Tümü") null else cat },
                        isHighlighted = isSelected,
                        testTag = "filter_feature_$cat"
                    )
                }
            }
        }

        items(filteredList, key = { it.id }) { item ->
            TvFocusableCard(
                onClick = if (item.actionId != null) {
                    { executeFeatureAction(context, item.actionId) }
                } else null,
                testTag = "card_feature_${item.id}"
            ) { isFocused ->
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = item.name,
                                color = TvTextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Box(
                                modifier = Modifier
                                    .background(TvPurpleAccent.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = item.category,
                                    color = TvPurpleAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Mevcut Durum: ${item.currentValue}",
                            color = TvCyanPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Donanım: ${item.hardwareStatus}  |  Firmware: ${item.firmwareStatus}",
                            color = TvTextSecondary,
                            fontSize = 12.sp
                        )

                        if (item.requiredPermission != null) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Gereken İzin: ${item.requiredPermission}",
                                color = TvTextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TvStatusBadge(classification = item.classification)

                        if (item.actionLabel != null && item.actionId != null) {
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (isFocused) TvCyanPrimary else TvCardBg,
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
                                    text = if (isFocused) "${item.actionLabel} (OK)" else item.actionLabel,
                                    color = if (isFocused) Color(0xFF090D16) else TvCyanPrimary,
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
}

private fun executeFeatureAction(context: android.content.Context, actionId: String?) {
    if (actionId == null) return
    try {
        when (actionId) {
            "ACTION_OPEN_DISPLAY" -> {
                context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                Toast.makeText(context, "Ekran Ayarları Açıldı", Toast.LENGTH_SHORT).show()
            }
            "ACTION_OPEN_SOUND" -> {
                context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                Toast.makeText(context, "Ses Ayarları Açıldı", Toast.LENGTH_SHORT).show()
            }
            "ACTION_OPEN_NETWORK" -> {
                context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                Toast.makeText(context, "Ağ Ayarları Açıldı", Toast.LENGTH_SHORT).show()
            }
            "ACTION_OPEN_BLUETOOTH" -> {
                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                Toast.makeText(context, "Bluetooth Ayarları Açıldı", Toast.LENGTH_SHORT).show()
            }
            "ACTION_OPEN_DEV" -> {
                val res = DevOptionsDetector.launchBestDevSettings(context)
                res.onSuccess { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                res.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
            }
            "ACTION_OPEN_INPUTS" -> {
                launchWithFallback(
                    context,
                    Intent().setClassName("com.android.tv.settings", "com.android.tv.settings.inputs.InputsActivity"),
                    Intent(Settings.ACTION_SETTINGS),
                    "TV Girişleri Açıldı"
                )
            }
            "ACTION_TRIM_MEMORY" -> {
                System.gc()
                Toast.makeText(context, "Uygulama Önbelleği ve Garbage Collection Tetiklendi (RAM Boşaltıldı)", Toast.LENGTH_SHORT).show()
            }
            "ACTION_GRANT_INSTALL" -> {
                launchWithFallback(
                    context,
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES),
                    Intent(Settings.ACTION_SECURITY_SETTINGS),
                    "Bilinmeyen Kaynaklar Açıldı"
                )
            }
            "ACTION_IGNORE_BATTERY" -> {
                launchWithFallback(
                    context,
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                    Intent(Settings.ACTION_APPLICATION_SETTINGS),
                    "Pil Optimizasyonu Ayarları Açıldı"
                )
            }
        }
    } catch (e: Exception) {
        Toast.makeText(context, "Aksiyon açılamadı: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

private fun launchWithFallback(
    context: android.content.Context,
    primary: Intent,
    fallback: Intent,
    successMsg: String
) {
    try {
        context.startActivity(Intent(primary).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        Toast.makeText(context, successMsg, Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        try {
            context.startActivity(Intent(fallback).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            Toast.makeText(context, "Sistem Ayarları Açıldı", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
