package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ControlPreferencesStore
import com.example.data.MediaPanelManager
import com.example.data.adb.AdbClient
import com.example.model.DisplayProfile
import com.example.ui.components.TvFocusableButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.theme.TvAmberWarning
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldSuccess
import com.example.ui.theme.TvPurpleAccent
import com.example.ui.theme.TvRoseError
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvUnfocusedBorder
import kotlinx.coroutines.launch

private enum class PanelTestMode(val label: String) {
    PIXEL_RED("Ölü Piksel: Saf Kırmızı"),
    PIXEL_GREEN("Ölü Piksel: Saf Yeşil"),
    PIXEL_BLUE("Ölü Piksel: Saf Mavi"),
    PIXEL_WHITE("Ölü Piksel: Saf Beyaz"),
    PIXEL_BLACK("Ölü Piksel / Işık Sızması: Siyah"),
    COLOR_BANDS("Renk Bandı & Gri Tonlama Testi"),
    OVERSCAN_GRID("Overscan (%5 / %10) & Geometri Izgarası"),
    INPUT_LATENCY("60Hz Akıcılık & Kumanda Tepki Testi")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaPanelScreen(
    adbIp: String,
    adbPort: String,
    onExecuteAdbCommand: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val adbClient = remember { AdbClient(context) }

    val audioShortcuts = remember { MediaPanelManager.getAudioDebugShortcuts() }
    var profiles by remember { mutableStateOf(MediaPanelManager.getAllDisplayProfiles(context)) }
    var activeTestMode by remember { mutableStateOf<PanelTestMode?>(null) }

    var isBusy by remember { mutableStateOf(false) }
    var resultText by remember { mutableStateOf<String?>(null) }
    var isSuccess by remember { mutableStateOf(true) }

    // Yeni özel profil formu
    var showCreateForm by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newDpi by remember { mutableStateOf("280") }
    var newScale by remember { mutableStateOf("0.5") }
    var newSleepSec by remember { mutableStateOf("1800") }
    var newOverscan by remember { mutableStateOf("0,0,0,0") }
    var newApplyOverscan by remember { mutableStateOf(false) }

    if (activeTestMode != null) {
        PanelFullScreenTester(
            mode = activeTestMode!!,
            onNextMode = {
                val all = PanelTestMode.entries
                val nextIdx = (all.indexOf(activeTestMode!!) + 1) % all.size
                activeTestMode = all[nextIdx]
            },
            onExit = { activeTestMode = null }
        )
        return
    }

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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Ses ve Panel Mühendisliği",
                            tint = TvCyanPrimary,
                            modifier = Modifier.size(26.dp).padding(end = 8.dp)
                        )
                        Text(
                            text = "Ses, Görüntü & Panel Mühendislik Araçları",
                            color = TvTextPrimary,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Gizli ses/ekolayzır kısayolları, kaydedilebilir ekran profilleri (DPI, animasyon, uyku, TV Box overscan) ve tam ekran ölü piksel / gecikme test desenleri.",
                        color = TvTextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        }

        if (resultText != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isSuccess) TvEmeraldSuccess.copy(alpha = 0.15f) else TvRoseError.copy(alpha = 0.15f),
                            RoundedCornerShape(8.dp)
                        )
                        .border(1.dp, if (isSuccess) TvEmeraldSuccess else TvRoseError, RoundedCornerShape(8.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = resultText ?: "",
                        color = if (isSuccess) TvEmeraldSuccess else TvRoseError,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // 1. Panel & Gecikme Test Desenleri
        item {
            TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.GridOn,
                            contentDescription = null,
                            tint = TvAmberWarning,
                            modifier = Modifier.size(22.dp).padding(end = 8.dp)
                        )
                        Text(
                            text = "Panel, Ölü Piksel & Gecikme Test Ekranı",
                            color = TvTextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Test açıldığında kumanda Sağ/Sol veya dokunma ile desen değiştirebilir, Geri (Back) ile çıkabilirsiniz.",
                        color = TvTextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PanelTestMode.entries.forEach { mode ->
                            TvFocusableButton(
                                text = mode.label,
                                onClick = { activeTestMode = mode },
                                isHighlighted = mode == PanelTestMode.OVERSCAN_GRID || mode == PanelTestMode.INPUT_LATENCY,
                                testTag = "btn_panel_${mode.name.lowercase()}"
                            )
                        }
                    }
                }
            }
        }

        // 2. Gizli Ses / Debug / Ekolayzır Kısayolları
        item {
            TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                Column(modifier = Modifier.padding(18.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = TvPurpleAccent,
                                modifier = Modifier.size(22.dp).padding(end = 8.dp)
                            )
                            Text(
                                text = "Gizli Ses, Ekolayzır & Format Kısayolları",
                                color = TvTextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        TvFocusableButton(
                            text = "Ses Çıkış / Dolby Dökümünü Oku (ADB)",
                            onClick = {
                                if (!isBusy) {
                                    isBusy = true
                                    scope.launch {
                                        val p = adbPort.toIntOrNull() ?: 5555
                                        val res = MediaPanelManager.inspectAudioDumpViaAdb(adbClient, adbIp, p)
                                        isBusy = false
                                        isSuccess = res.isSuccess
                                        resultText = if (res.isSuccess) res.getOrNull() else res.exceptionOrNull()?.message
                                    }
                                }
                            },
                            containerColor = TvPurpleAccent,
                            isHighlighted = true,
                            testTag = "btn_inspect_audio_dump"
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        audioShortcuts.forEach { sc ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(TvSurface, RoundedCornerShape(8.dp))
                                    .border(1.dp, TvUnfocusedBorder, RoundedCornerShape(8.dp))
                                    .padding(12.dp)
                            ) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f, fill = false)) {
                                        Text(
                                            text = sc.title,
                                            color = TvTextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = sc.description,
                                            color = TvTextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TvFocusableButton(
                                            text = "Menüyü Aç",
                                            onClick = {
                                                val res = MediaPanelManager.launchShortcut(context, sc)
                                                res.onSuccess {
                                                    isSuccess = true
                                                    resultText = it
                                                    Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                                                }
                                                res.onFailure {
                                                    isSuccess = false
                                                    resultText = it.message
                                                }
                                            },
                                            testTag = "btn_launch_${sc.id}"
                                        )
                                        TvFocusableButton(
                                            text = "ADB İle Aç",
                                            onClick = { onExecuteAdbCommand(sc.adbCommand) },
                                            containerColor = TvPurpleAccent,
                                            testTag = "btn_adb_${sc.id}"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Ekran & Görüntü Profil Kaydedici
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
                                imageVector = Icons.Default.DisplaySettings,
                                contentDescription = null,
                                tint = TvCyanPrimary,
                                modifier = Modifier.size(22.dp).padding(end = 8.dp)
                            )
                            Text(
                                text = "Ekran & Görüntü Profil Kaydedici",
                                color = TvTextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TvFocusableButton(
                                text = if (showCreateForm) "Formu Kapat" else "+ Yeni Profil Kaydet",
                                onClick = { showCreateForm = !showCreateForm },
                                containerColor = TvEmeraldSuccess,
                                isHighlighted = showCreateForm,
                                testTag = "btn_toggle_create_display_profile"
                            )
                            TvFocusableButton(
                                text = "Fabrika Varsayılanına Dön",
                                onClick = {
                                    if (!isBusy) {
                                        isBusy = true
                                        scope.launch {
                                            val p = adbPort.toIntOrNull() ?: 5555
                                            val res = MediaPanelManager.resetDisplayDefaultsViaAdb(adbClient, adbIp, p)
                                            isBusy = false
                                            isSuccess = res.isSuccess
                                            resultText = if (res.isSuccess) res.getOrNull() else res.exceptionOrNull()?.message
                                        }
                                    }
                                },
                                containerColor = TvAmberWarning,
                                testTag = "btn_reset_display_defaults"
                            )
                        }
                    }

                    if (showCreateForm) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(TvSurface, RoundedCornerShape(10.dp))
                                .border(1.dp, TvCyanPrimary.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = newTitle,
                                onValueChange = { newTitle = it },
                                label = { Text("Profil Adı (örn. TV Box Akşam Modu)") },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = TvCyanPrimary,
                                    unfocusedBorderColor = TvUnfocusedBorder,
                                    focusedTextColor = TvTextPrimary,
                                    unfocusedTextColor = TvTextPrimary
                                ),
                                singleLine = true
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = newDpi,
                                    onValueChange = { newDpi = it },
                                    label = { Text("DPI (boş=varsayılan)") },
                                    modifier = Modifier.widthIn(min = 140.dp, max = 180.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = TvCyanPrimary,
                                        unfocusedBorderColor = TvUnfocusedBorder,
                                        focusedTextColor = TvTextPrimary,
                                        unfocusedTextColor = TvTextPrimary
                                    ),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = newScale,
                                    onValueChange = { newScale = it },
                                    label = { Text("Animasyon (0.25 - 1.0)") },
                                    modifier = Modifier.widthIn(min = 140.dp, max = 180.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = TvCyanPrimary,
                                        unfocusedBorderColor = TvUnfocusedBorder,
                                        focusedTextColor = TvTextPrimary,
                                        unfocusedTextColor = TvTextPrimary
                                    ),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = newSleepSec,
                                    onValueChange = { newSleepSec = it },
                                    label = { Text("Uyku Süresi (sn)") },
                                    modifier = Modifier.widthIn(min = 140.dp, max = 180.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = TvCyanPrimary,
                                        unfocusedBorderColor = TvUnfocusedBorder,
                                        focusedTextColor = TvTextPrimary,
                                        unfocusedTextColor = TvTextPrimary
                                    ),
                                    singleLine = true
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TvFocusableButton(
                                    text = if (newApplyOverscan) "TV Box Overscan: AÇIK ($newOverscan)" else "TV Box Overscan: KAPALI (Önerilen)",
                                    onClick = { newApplyOverscan = !newApplyOverscan },
                                    isHighlighted = newApplyOverscan
                                )
                                if (newApplyOverscan) {
                                    OutlinedTextField(
                                        value = newOverscan,
                                        onValueChange = { newOverscan = it },
                                        label = { Text("Overscan sol,üst,sağ,alt (Android <=10)") },
                                        modifier = Modifier.widthIn(min = 200.dp, max = 280.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = TvCyanPrimary,
                                            unfocusedBorderColor = TvUnfocusedBorder,
                                            focusedTextColor = TvTextPrimary,
                                            unfocusedTextColor = TvTextPrimary
                                        ),
                                        singleLine = true
                                    )
                                }
                            }

                            TvFocusableButton(
                                text = "Profili Kaydet",
                                onClick = {
                                    val dpiInt = newDpi.trim().toIntOrNull()?.takeIf { it in 120..640 }
                                    val sleepMs = (newSleepSec.trim().toLongOrNull() ?: 1800L).coerceAtLeast(30L) * 1000L
                                    val cleanScale = (newScale.trim().toFloatOrNull() ?: 0.5f).coerceIn(0.25f, 2.0f).toString()
                                    val title = newTitle.trim().ifEmpty { "Özel Profil (${dpiInt ?: "Varsayılan"} DPI)" }
                                    val created = DisplayProfile(
                                        id = "custom_${System.currentTimeMillis()}",
                                        title = title,
                                        description = "DPI: ${dpiInt ?: "Varsayılan"}, Animasyon: ${cleanScale}x, Uyku: ${sleepMs / 1000}sn",
                                        dpi = dpiInt,
                                        animationScale = cleanScale,
                                        sleepTimeoutMs = sleepMs,
                                        overscan = newOverscan.trim(),
                                        applyOverscan = newApplyOverscan,
                                        isBuiltIn = false
                                    )
                                    ControlPreferencesStore.saveCustomDisplayProfile(context, created)
                                    profiles = MediaPanelManager.getAllDisplayProfiles(context)
                                    showCreateForm = false
                                    newTitle = ""
                                    isSuccess = true
                                    resultText = "'${created.title}' profil listesine kaydedildi."
                                },
                                containerColor = TvEmeraldSuccess,
                                isHighlighted = true,
                                testTag = "btn_save_custom_display_profile"
                            )
                        }
                    }
                }
            }
        }

        items(profiles, key = { it.id }) { profile ->
            TvFocusableCard(modifier = Modifier.fillMaxWidth()) { _ ->
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = profile.title,
                            color = TvTextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = profile.description,
                            color = TvTextSecondary,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "DPI: ${profile.dpi ?: "Varsayılan"} | Animasyon: ${profile.animationScale}x | Uyku: ${if (profile.sleepTimeoutMs > 100000000L) "Sürekli Açık" else "${profile.sleepTimeoutMs / 60000} dk"}",
                            color = TvCyanPrimary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TvFocusableButton(
                            text = if (isBusy) "Uygulanıyor..." else "Uygula (ADB)",
                            onClick = {
                                if (!isBusy) {
                                    isBusy = true
                                    scope.launch {
                                        val p = adbPort.toIntOrNull() ?: 5555
                                        val res = MediaPanelManager.applyDisplayProfileViaAdb(adbClient, adbIp, p, profile)
                                        isBusy = false
                                        isSuccess = res.isSuccess
                                        resultText = if (res.isSuccess) res.getOrNull() else res.exceptionOrNull()?.message
                                    }
                                }
                            },
                            isHighlighted = true,
                            enabled = !isBusy,
                            testTag = "btn_apply_profile_${profile.id}"
                        )
                        if (!profile.isBuiltIn) {
                            TvFocusableButton(
                                text = "Sil",
                                onClick = {
                                    ControlPreferencesStore.deleteCustomDisplayProfile(context, profile.id)
                                    profiles = MediaPanelManager.getAllDisplayProfiles(context)
                                },
                                containerColor = TvRoseError,
                                testTag = "btn_delete_profile_${profile.id}"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelFullScreenTester(
    mode: PanelTestMode,
    onNextMode: () -> Unit,
    onExit: () -> Unit
) {
    BackHandler { onExit() }

    var latencyPressCount by remember { mutableStateOf(0) }
    var lastTapDeltaMs by remember { mutableLongStateOf(0L) }
    var lastTapTimeMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var barPosition by remember { mutableStateOf(0f) }

    if (mode == PanelTestMode.INPUT_LATENCY) {
        LaunchedEffect(mode) {
            var lastFrame = withFrameMillis { it }
            while (true) {
                val now = withFrameMillis { it }
                val dt = (now - lastFrame).coerceIn(1L, 64L)
                lastFrame = now
                barPosition = (barPosition + dt * 0.00055f) % 1f
            }
        }
    }

    val solidBg = when (mode) {
        PanelTestMode.PIXEL_RED -> Color.Red
        PanelTestMode.PIXEL_GREEN -> Color.Green
        PanelTestMode.PIXEL_BLUE -> Color.Blue
        PanelTestMode.PIXEL_WHITE -> Color.White
        PanelTestMode.PIXEL_BLACK -> Color.Black
        else -> Color(0xFF0A0A0A)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(solidBg)
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.DirectionRight, Key.DirectionLeft -> {
                            onNextMode()
                            true
                        }
                        Key.DirectionCenter, Key.Enter -> {
                            if (mode == PanelTestMode.INPUT_LATENCY) {
                                val now = System.currentTimeMillis()
                                lastTapDeltaMs = now - lastTapTimeMs
                                lastTapTimeMs = now
                                latencyPressCount++
                            } else {
                                onNextMode()
                            }
                            true
                        }
                        Key.Back, Key.Escape -> {
                            onExit()
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (mode == PanelTestMode.INPUT_LATENCY) {
                    val now = System.currentTimeMillis()
                    lastTapDeltaMs = now - lastTapTimeMs
                    lastTapTimeMs = now
                    latencyPressCount++
                } else {
                    onNextMode()
                }
            }
    ) {
        when (mode) {
            PanelTestMode.COLOR_BANDS -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(Color.Black, Color.White)))
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(Color.Black, Color.Red)))
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(Color.Black, Color.Green)))
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(Color.Black, Color.Blue)))
                    )
                }
            }
            PanelTestMode.OVERSCAN_GRID -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Dış kenar (%0)
                    drawRect(Color.Red, Offset.Zero, Size(w, h), style = Stroke(width = 6f))
                    // %5 Güvenli TV Çerçevesi
                    drawRect(
                        Color.Green,
                        Offset(w * 0.05f, h * 0.05f),
                        Size(w * 0.90f, h * 0.90f),
                        style = Stroke(width = 4f)
                    )
                    // %10 Başlık Güvenli Çerçevesi
                    drawRect(
                        Color.Cyan,
                        Offset(w * 0.10f, h * 0.10f),
                        Size(w * 0.80f, h * 0.80f),
                        style = Stroke(width = 3f)
                    )
                    // Merkez artı ve diyagonal çizgiler
                    drawLine(Color.Yellow, Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = 2f)
                    drawLine(Color.Yellow, Offset(w / 2f, 0f), Offset(w / 2f, h), strokeWidth = 2f)
                    drawCircle(Color.White, radius = minOf(w, h) * 0.22f, style = Stroke(width = 3f))
                }
            }
            PanelTestMode.INPUT_LATENCY -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val barWidth = w * 0.06f
                    val x = barPosition * (w - barWidth)
                    val flashColor = if (latencyPressCount % 2 == 0) TvCyanPrimary else TvAmberWarning
                    drawRect(flashColor, Offset(x, 0f), Size(barWidth, h))
                }
                Column(
                    modifier = Modifier.align(Alignment.Center)
                        .background(Color.Black.copy(alpha = 0.78f), RoundedCornerShape(12.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "60Hz Akıcılık & Tepki Testi",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tepki Sayacı: $latencyPressCount  |  Son Ara: $lastTapDeltaMs ms",
                        color = TvEmeraldSuccess,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Kumanda OK tuşuna veya ekrana basarak görsel flaş gecikmesini gözlemleyin.",
                        color = TvTextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
            else -> Unit
        }

        // Alt Kontrol Çubuğu
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
                .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = mode.label,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            TvFocusableButton(
                text = "Sonraki Desen",
                onClick = onNextMode,
                testTag = "btn_panel_next"
            )
            TvFocusableButton(
                text = "Testten Çık",
                onClick = onExit,
                containerColor = TvRoseError,
                testTag = "btn_panel_exit"
            )
        }
    }
}
