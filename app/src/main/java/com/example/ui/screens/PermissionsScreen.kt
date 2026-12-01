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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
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
import com.example.data.PermissionInspector
import com.example.model.PermissionCategory
import com.example.model.PermissionItem
import com.example.model.PermissionState
import com.example.ui.components.TvFocusableButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.theme.TvAmberWarning
import com.example.ui.theme.TvCardBg
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldSuccess
import com.example.ui.theme.TvPurpleAccent
import com.example.ui.theme.TvRoseError
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PermissionsScreen(
    permissions: List<PermissionItem>,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current

    val grantedCount = permissions.count { it.status == PermissionState.GRANTED }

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
                            imageVector = Icons.Default.Security,
                            contentDescription = "İzinler",
                            tint = TvCyanPrimary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "Kapsamlı Sistem İzin Yöneticisi",
                            color = TvTextPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Özel Erişim, Çalışma Zamanı, Cihaz Sahibi ve Sistem/İmza İzinleri ($grantedCount / ${permissions.size} Aktif)",
                        color = TvTextSecondary,
                        fontSize = 14.sp
                    )
                }

                TvFocusableButton(
                    text = "İzinleri Yenile",
                    onClick = onRefresh,
                    testTag = "btn_refresh_permissions"
                )
            }
        }

        items(permissions, key = { it.id }) { perm ->
            val statusColor = when (perm.status) {
                PermissionState.GRANTED -> TvEmeraldSuccess
                PermissionState.DENIED -> TvAmberWarning
                PermissionState.NOT_AVAILABLE -> TvRoseError
            }

            val statusIcon = when (perm.status) {
                PermissionState.GRANTED -> Icons.Default.CheckCircle
                PermissionState.DENIED -> Icons.Default.Warning
                PermissionState.NOT_AVAILABLE -> Icons.Default.Lock
            }

            val statusText = when (perm.status) {
                PermissionState.GRANTED -> "VERİLDİ"
                PermissionState.DENIED -> "REDDEDİLDİ"
                PermissionState.NOT_AVAILABLE -> "YOK / SİSTEM KİLİTLİ"
            }

            TvFocusableCard(
                onClick = if (perm.canRequest) {
                    {
                        val res = PermissionInspector.openPermissionSettings(context, perm)
                        res.onSuccess { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                        res.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                    }
                } else null,
                testTag = "card_perm_${perm.id}"
            ) { isFocused ->
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.padding(end = 14.dp)
                        )
                        Column {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = perm.name,
                                    color = TvTextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                val catLabel = when (perm.category) {
                                    PermissionCategory.SPECIAL_ACCESS -> "ÖZEL ERİŞİM"
                                    PermissionCategory.RUNTIME -> "ÇALIŞMA ZAMANI"
                                    PermissionCategory.SYSTEM_RESTRICTED -> "SİSTEM / İMZA"
                                    PermissionCategory.DEVICE_ADMIN -> "CİHAZ YÖNETİCİSİ"
                                }
                                Box(
                                    modifier = Modifier
                                        .background(TvPurpleAccent.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = catLabel,
                                        color = TvPurpleAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = perm.description,
                                color = TvTextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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

                        if (perm.canRequest) {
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
                                    text = if (isFocused) "YÖNET (OK)" else if (perm.status == PermissionState.GRANTED) "Ayarları Yönet" else "İzni Ver",
                                    color = if (isFocused) Color(0xFF090D16) else TvCyanPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Text(
                                text = "Sadece ADB/ROM",
                                color = TvTextMuted,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
