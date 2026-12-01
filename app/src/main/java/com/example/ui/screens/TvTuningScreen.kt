package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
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
import com.example.data.PerformanceProfile
import com.example.data.TvTuningManager
import com.example.data.adb.AdbClient
import com.example.ui.components.TvFocusableButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.theme.TvAmberWarning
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TvTuningScreen(
    adbIp: String,
    adbPort: String,
    onRefreshRequested: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val adbClient = remember { AdbClient(context) }
    val profiles = remember { TvTuningManager.getAvailableProfiles() }

    var isApplying by remember { mutableStateOf(false) }
    var tuningResult by remember { mutableStateOf<String?>(null) }
    var isSuccess by remember { mutableStateOf(true) }
    var lastFreedRamMessage by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Başlık
        item {
            TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                Column(modifier = Modifier.padding(18.dp)) {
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
                                imageVector = Icons.Default.Speed,
                                contentDescription = "Tuning",
                                tint = TvCyanPrimary,
                                modifier = Modifier.size(28.dp).padding(end = 8.dp)
                            )
                            Text(
                                text = "Kalıcı TV Performans ve Donanım Motoru",
                                color = TvTextPrimary,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        TvFocusableButton(
                            text = "RAM'i Anında Temizle",
                            onClick = {
                                val (killed, freed) = TvTuningManager.cleanLocalRam(context)
                                lastFreedRamMessage = "$killed arka plan işlemi temizlendi, ~$freed MB RAM serbest bırakıldı."
                                Toast.makeText(context, lastFreedRamMessage, Toast.LENGTH_SHORT).show()
                                onRefreshRequested()
                            },
                            containerColor = TvEmeraldSuccess,
                            testTag = "btn_clean_ram_quick"
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Whale OS (SQ 80 F2 HA) televizyonunun 1 GB RAM ve CPU mimarisine özel optimize edilmiş kalıcı ayarlar. Bu profiller Android Settings Provider'a işlendiği için televizyon kapatılıp açılsa dahi kalıcı kalır.",
                        color = TvTextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // RAM Temizleme Bilgisi
        if (lastFreedRamMessage != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TvEmeraldSuccess.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                        .border(1.dp, TvEmeraldSuccess, RoundedCornerShape(8.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "✓ $lastFreedRamMessage",
                        color = TvEmeraldSuccess,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Son Çalıştırma Bildirimi
        if (tuningResult != null) {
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
                        text = tuningResult ?: "",
                        color = if (isSuccess) TvEmeraldSuccess else TvRoseError,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        item {
            Text(
                text = "Kalıcı Performans ve Hızlandırma Profilleri (ADB İle Kalıcı Yazılır)",
                color = TvTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // Profil Kartları
        items(profiles, key = { it.id }) { profile ->
            val interactionSource = remember { MutableInteractionSource() }
            val isFocused by interactionSource.collectIsFocusedAsState()

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("profile_${profile.id}")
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
                        indication = ripple(color = TvCyanPrimary),
                        enabled = !isApplying
                    ) {
                        isApplying = true
                        tuningResult = ">> '${profile.title}' uygulanıyor (Port: $adbPort)..."
                        scope.launch {
                            val p = adbPort.toIntOrNull() ?: 5555
                            val res = TvTuningManager.applyProfileViaAdb(adbClient, adbIp, p, profile)
                            isApplying = false
                            isSuccess = res.isSuccess
                            tuningResult = if (res.isSuccess) res.getOrNull() else res.exceptionOrNull()?.message
                            if (res.isSuccess) {
                                onRefreshRequested()
                            }
                        }
                    }
                    .padding(18.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .background(TvCyanPrimary.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                .border(1.dp, TvCyanPrimary.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ElectricBolt,
                                contentDescription = profile.title,
                                tint = TvCyanPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = profile.title,
                                    color = TvTextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Box(
                                    modifier = Modifier
                                        .background(TvAmberWarning.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = profile.badge,
                                        color = TvAmberWarning,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = profile.description,
                                color = TvTextSecondary,
                                fontSize = 13.sp
                            )

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Kazanım: ${profile.targetRamBenefit}",
                                color = TvEmeraldSuccess,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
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
                            text = if (isFocused) "UYGULA (OK)" else "Uygula",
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
