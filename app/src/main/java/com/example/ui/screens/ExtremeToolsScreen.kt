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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.SettingsInputHdmi
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideogameAsset
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExtremeTvFeature
import com.example.data.ExtremeTvManager
import com.example.data.adb.AdbClient
import com.example.ui.components.TvFocusableButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.theme.TvCardBg
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldSuccess
import com.example.ui.theme.TvFocusBorder
import com.example.ui.theme.TvPurpleAccent
import com.example.ui.theme.TvRoseError
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvUnfocusedBorder
import kotlinx.coroutines.launch

@Composable
fun ExtremeToolsScreen(
    adbIp: String,
    adbPort: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val adbClient = remember { AdbClient(context) }
    val features = remember { ExtremeTvManager.getExtremeFeatures() }

    var isRunning by remember { mutableStateOf(false) }
    var actionResult by remember { mutableStateOf<String?>(null) }
    var isSuccess by remember { mutableStateOf(true) }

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
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Uçuk Kaçık TV Araçları",
                                tint = TvCyanPrimary,
                                modifier = Modifier.size(28.dp).padding(end = 8.dp)
                            )
                            Text(
                                text = "Uçuk Kaçık & Gelişmiş TV Araçları",
                                color = TvTextPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (isRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = TvCyanPrimary,
                                strokeWidth = 2.dp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Whale OS üzerinde standart ayarların izin vermediği çözünürlük ölçekleme (Overscan), DPI yoğunluğu, HDMI CEC sinyalleri, sürekli uyanık tutma ve fabrika paneli tetikleme araçları.",
                        color = TvTextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Sonuç Bildirimi
        if (actionResult != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isSuccess) TvEmeraldSuccess.copy(alpha = 0.15f) else TvRoseError.copy(alpha = 0.15f),
                            RoundedCornerShape(8.dp)
                        )
                        .border(
                            1.dp,
                            if (isSuccess) TvEmeraldSuccess else TvRoseError,
                            RoundedCornerShape(8.dp)
                        )
                        .padding(14.dp)
                ) {
                    Text(
                        text = actionResult ?: "",
                        color = if (isSuccess) TvEmeraldSuccess else TvRoseError,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Araçlar Listesi
        items(features, key = { it.id }) { feat ->
            val interactionSource = remember { MutableInteractionSource() }
            val isFocused by interactionSource.collectIsFocusedAsState()

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("extreme_tool_${feat.id}")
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
                        enabled = !isRunning
                    ) {
                        isRunning = true
                        scope.launch {
                            val p = adbPort.toIntOrNull() ?: 5555
                            val res = ExtremeTvManager.executeFeature(adbClient, adbIp, p, feat.command)
                            isRunning = false
                            isSuccess = res.isSuccess
                            actionResult = if (res.isSuccess) res.getOrNull() else res.exceptionOrNull()?.message
                        }
                    }
                    .focusable(interactionSource = interactionSource)
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(TvPurpleAccent.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                            .border(1.dp, TvPurpleAccent.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                feat.category.contains("HDMI") -> Icons.Default.SettingsInputHdmi
                                feat.category.contains("EKRAN") -> Icons.Default.Tv
                                else -> Icons.Default.Build
                            },
                            contentDescription = feat.title,
                            tint = TvPurpleAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = feat.title,
                                color = TvTextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .background(TvCyanPrimary.copy(alpha = 0.18f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = feat.category,
                                    color = TvCyanPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = feat.description,
                            color = TvTextSecondary,
                            fontSize = 13.sp
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$ ${feat.command}",
                            color = TvTextMuted,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (feat.resetCommand != null) {
                            TvFocusableButton(
                                text = "Sıfırla",
                                onClick = {
                                    isRunning = true
                                    scope.launch {
                                        val p = adbPort.toIntOrNull() ?: 5555
                                        val res = ExtremeTvManager.executeFeature(adbClient, adbIp, p, feat.resetCommand)
                                        isRunning = false
                                        isSuccess = res.isSuccess
                                        actionResult = if (res.isSuccess) res.getOrNull() else res.exceptionOrNull()?.message
                                    }
                                },
                                containerColor = TvSurface,
                                testTag = "btn_reset_${feat.id}"
                            )
                        }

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
        }
    }
}
