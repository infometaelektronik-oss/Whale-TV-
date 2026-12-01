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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.SettingsDbEntry
import com.example.data.SettingsDbManager
import com.example.data.SettingsNamespace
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDbScreen(
    adbIp: String,
    adbPort: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val adbClient = remember { AdbClient(context) }

    var currentNamespace by remember { mutableStateOf(SettingsNamespace.GLOBAL) }
    var searchQuery by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf<List<SettingsDbEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    // Düzenleme / Ekleme modal durumu
    var editingEntry by remember { mutableStateOf<SettingsDbEntry?>(null) }
    var isAddingNew by remember { mutableStateOf(false) }
    var editKeyText by remember { mutableStateOf("") }
    var editValText by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var actionMessage by remember { mutableStateOf<String?>(null) }
    var actionSuccess by remember { mutableStateOf(true) }

    fun refreshList() {
        isLoading = true
        scope.launch {
            val list = withContext(Dispatchers.IO) {
                SettingsDbManager.loadSettingsEntries(context, currentNamespace)
            }
            entries = list
            isLoading = false
        }
    }

    LaunchedEffect(currentNamespace) {
        refreshList()
    }

    val filteredList = entries.filter {
        if (searchQuery.isBlank()) true
        else it.key.contains(searchQuery, ignoreCase = true) || it.value.contains(searchQuery, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Storage,
                                contentDescription = "Veritabanı",
                                tint = TvCyanPrimary,
                                modifier = Modifier.size(28.dp).padding(end = 8.dp)
                            )
                            Text(
                                text = "Android Settings Provider Veritabanı Editörü",
                                color = TvTextPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TvFocusableButton(
                                text = "+ Yeni Anahtar Ekle",
                                onClick = {
                                    isAddingNew = true
                                    editKeyText = ""
                                    editValText = ""
                                },
                                containerColor = TvEmeraldSuccess,
                                testTag = "btn_add_db_key"
                            )
                            TvFocusableButton(
                                text = "Yenile",
                                onClick = { refreshList() },
                                testTag = "btn_refresh_db"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Whale OS ve Android'in tüm gizli sistem tablolarını canlı görüntüleyin ve değerleri dilediğiniz gibi değiştirin. Yetki eksikliği durumunda otomatik ADB 'settings put' kullanılır.",
                        color = TvTextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Tablo Seçim Butonları
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TvFocusableButton(
                    text = "Global Tablosu (${if (currentNamespace == SettingsNamespace.GLOBAL) entries.size else "Seç"})",
                    onClick = { currentNamespace = SettingsNamespace.GLOBAL },
                    isHighlighted = currentNamespace == SettingsNamespace.GLOBAL,
                    testTag = "tab_global"
                )
                TvFocusableButton(
                    text = "Secure Tablosu (${if (currentNamespace == SettingsNamespace.SECURE) entries.size else "Seç"})",
                    onClick = { currentNamespace = SettingsNamespace.SECURE },
                    isHighlighted = currentNamespace == SettingsNamespace.SECURE,
                    testTag = "tab_secure"
                )
                TvFocusableButton(
                    text = "System Tablosu (${if (currentNamespace == SettingsNamespace.SYSTEM) entries.size else "Seç"})",
                    onClick = { currentNamespace = SettingsNamespace.SYSTEM },
                    isHighlighted = currentNamespace == SettingsNamespace.SYSTEM,
                    testTag = "tab_system"
                )
            }
        }

        // Arama Çubuğu
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Ayar anahtarında veya değerinde ara (örn. anim, hdmi, wifi, audio)...") },
                modifier = Modifier.fillMaxWidth().testTag("input_db_search"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TvCyanPrimary,
                    unfocusedBorderColor = TvUnfocusedBorder,
                    focusedTextColor = TvTextPrimary,
                    unfocusedTextColor = TvTextPrimary
                ),
                singleLine = true
            )
        }

        // Son işlem geri bildirimi
        if (actionMessage != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (actionSuccess) TvEmeraldSuccess.copy(alpha = 0.15f) else TvRoseError.copy(alpha = 0.15f),
                            RoundedCornerShape(8.dp)
                        )
                        .border(
                            1.dp,
                            if (actionSuccess) TvEmeraldSuccess else TvRoseError,
                            RoundedCornerShape(8.dp)
                        )
                        .padding(12.dp)
                ) {
                    Text(
                        text = actionMessage ?: "",
                        color = if (actionSuccess) TvEmeraldSuccess else TvRoseError,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Düzenleme / Ekleme Kartı (Açık ise)
        if (isAddingNew || editingEntry != null) {
            item {
                TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                    Column {
                        Text(
                            text = if (isAddingNew) "Yeni Ayar Anahtarı Ekle [${currentNamespace.tableName}]" else "Değeri Düzenle: ${editingEntry?.key}",
                            color = TvCyanPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        if (isAddingNew) {
                            OutlinedTextField(
                                value = editKeyText,
                                onValueChange = { editKeyText = it },
                                label = { Text("Ayar Anahtar Adı (Key)") },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = TvCyanPrimary,
                                    unfocusedBorderColor = TvUnfocusedBorder,
                                    focusedTextColor = TvTextPrimary,
                                    unfocusedTextColor = TvTextPrimary
                                ),
                                singleLine = true
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        OutlinedTextField(
                            value = editValText,
                            onValueChange = { editValText = it },
                            label = { Text("Yeni Değer (Value)") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TvCyanPrimary,
                                unfocusedBorderColor = TvUnfocusedBorder,
                                focusedTextColor = TvTextPrimary,
                                unfocusedTextColor = TvTextPrimary
                            ),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TvFocusableButton(
                                text = if (isSaving) "Kaydediliyor..." else "Kaydet (Uygula)",
                                onClick = {
                                    val keyToSave = if (isAddingNew) editKeyText.trim() else editingEntry?.key ?: ""
                                    if (keyToSave.isNotBlank()) {
                                        isSaving = true
                                        scope.launch {
                                            val p = adbPort.toIntOrNull() ?: 5555
                                            val res = SettingsDbManager.putSettingValue(
                                                context, adbClient, adbIp, p, currentNamespace, keyToSave, editValText.trim()
                                            )
                                            isSaving = false
                                            actionSuccess = res.isSuccess
                                            actionMessage = if (res.isSuccess) res.getOrNull() else res.exceptionOrNull()?.message
                                            if (res.isSuccess) {
                                                isAddingNew = false
                                                editingEntry = null
                                                refreshList()
                                            }
                                        }
                                    }
                                },
                                containerColor = TvCyanPrimary,
                                testTag = "btn_save_db_val"
                            )

                            TvFocusableButton(
                                text = "İptal",
                                onClick = {
                                    isAddingNew = false
                                    editingEntry = null
                                },
                                containerColor = TvSurface,
                                testTag = "btn_cancel_db_edit"
                            )
                        }
                    }
                }
            }
        }

        // Liste İçeriği
        if (isLoading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TvCyanPrimary)
                }
            }
        } else if (filteredList.isEmpty()) {
            item {
                Text(
                    text = "Aramanızla eşleşen ayar kaydı bulunamadı.",
                    color = TvTextMuted,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            items(filteredList, key = { it.key }) { entry ->
                val interactionSource = remember { MutableInteractionSource() }
                val isFocused by interactionSource.collectIsFocusedAsState()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("db_item_${entry.key}")
                        .background(
                            if (isFocused) TvSurface else TvCardBg,
                            RoundedCornerShape(10.dp)
                        )
                        .border(
                            width = if (isFocused) 2.dp else 1.dp,
                            color = if (isFocused) TvFocusBorder else TvUnfocusedBorder,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(color = TvCyanPrimary)
                        ) {
                            if (!entry.isEditable) {
                                actionSuccess = false
                                actionMessage = "Güvenlik Koruması: '${entry.key}' anahtarı TV'nin açılış sistemini koruma amacıyla salt okunur bırakılmıştır."
                            } else {
                                editingEntry = entry
                                isAddingNew = false
                                editKeyText = entry.key
                                editValText = if (entry.value == "[Boş / Ayarlanmamış]") "" else entry.value
                            }
                        }
                        .padding(16.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = entry.key,
                                color = TvTextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Değer: ${entry.value}",
                                color = if (entry.value == "[Boş / Ayarlanmamış]") TvTextMuted else TvCyanPrimary,
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Box(
                            modifier = Modifier
                                .background(
                                    if (!entry.isEditable) TvSurface else if (isFocused) TvCyanPrimary else TvSurface,
                                    RoundedCornerShape(8.dp)
                                )
                                .border(
                                    1.dp,
                                    if (!entry.isEditable) TvUnfocusedBorder else if (isFocused) Color.White else TvCyanPrimary,
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (!entry.isEditable) "Korumalı" else if (isFocused) "DÜZENLE (OK)" else "Düzenle",
                                color = if (!entry.isEditable) TvTextMuted else if (isFocused) Color(0xFF090D16) else TvCyanPrimary,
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
