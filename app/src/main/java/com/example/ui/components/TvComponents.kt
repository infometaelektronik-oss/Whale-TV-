package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TvFeatureClassification
import com.example.ui.theme.TvAmberWarning
import com.example.ui.theme.TvCardBg
import com.example.ui.theme.TvCardFocused
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldSuccess
import com.example.ui.theme.TvFocusBorder
import com.example.ui.theme.TvRoseError
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvUnfocusedBorder

/**
 * Android TV ve D-Pad kumandalar için tek odak noktalı kart bileşeni.
 * Yalnızca onClick verildiğinde tıklanabilir/odaklanabilir olur; çift odak tuzağı oluşturmaz.
 */
@Composable
fun TvFocusableCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    testTag: String = "tv_card",
    enabled: Boolean = true,
    content: @Composable (isFocused: Boolean) -> Unit
) {
    val isInteractive = onClick != null && enabled
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val effectiveFocused = isInteractive && isFocused

    val scale by animateFloatAsState(
        targetValue = if (effectiveFocused) 1.015f else 1.0f,
        label = "tv_card_scale"
    )

    val interactiveModifier = if (isInteractive) {
        modifier
            .scale(scale)
            .testTag(testTag)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = TvCyanPrimary),
                enabled = true
            ) {
                onClick?.invoke()
            }
    } else {
        modifier.testTag(testTag)
    }

    Surface(
        modifier = interactiveModifier,
        shape = RoundedCornerShape(12.dp),
        color = if (effectiveFocused) TvCardFocused else TvCardBg,
        border = BorderStroke(
            width = if (effectiveFocused) 2.5.dp else 1.dp,
            color = if (effectiveFocused) TvFocusBorder else TvUnfocusedBorder
        ),
        tonalElevation = if (effectiveFocused) 10.dp else 2.dp,
        shadowElevation = if (effectiveFocused) 12.dp else 0.dp
    ) {
        content(effectiveFocused)
    }
}

/**
 * TV Kumanda ve Dokunmatik için Tek Odaklı Aksiyon Butonu (Minimum 48dp etkileşim alanı)
 */
@Composable
fun TvFocusableButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "tv_button",
    containerColor: Color = TvCyanPrimary,
    contentColor: Color = Color(0xFF090D16),
    isHighlighted: Boolean = false,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val effectiveFocused = isFocused && enabled

    val scale by animateFloatAsState(
        targetValue = if (effectiveFocused) 1.04f else 1.0f,
        label = "tv_btn_scale"
    )

    val currentBorder = when {
        !enabled -> BorderStroke(1.dp, TvUnfocusedBorder.copy(alpha = 0.4f))
        effectiveFocused -> BorderStroke(2.5.dp, Color.White)
        isHighlighted -> BorderStroke(1.5.dp, containerColor)
        else -> BorderStroke(1.dp, TvUnfocusedBorder)
    }

    val currentBg = when {
        !enabled -> TvCardBg.copy(alpha = 0.5f)
        effectiveFocused -> containerColor
        isHighlighted -> containerColor.copy(alpha = 0.25f)
        else -> TvCardBg
    }

    val currentTextColor = when {
        !enabled -> TvTextMuted
        effectiveFocused -> contentColor
        isHighlighted -> if (containerColor == TvCyanPrimary) TvCyanPrimary else TvTextPrimary
        else -> TvTextPrimary
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .scale(scale)
            .testTag(testTag)
            .clip(RoundedCornerShape(10.dp))
            .background(currentBg, RoundedCornerShape(10.dp))
            .border(currentBorder, RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                enabled = enabled
            ) {
                onClick()
            }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = currentTextColor,
            fontSize = 14.sp,
            fontWeight = if (effectiveFocused || isHighlighted) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}

/**
 * TV Özellik Sınıflandırma Durum Rozeti
 */
@Composable
fun TvStatusBadge(classification: TvFeatureClassification) {
    val (bgColor, textColor, label) = when (classification) {
        TvFeatureClassification.ACCESSIBLE -> Triple(TvEmeraldSuccess.copy(alpha = 0.18f), TvEmeraldSuccess, "ERİŞİLEBİLİR")
        TvFeatureClassification.HIDDEN_EXPOSED -> Triple(TvCyanPrimary.copy(alpha = 0.18f), TvCyanPrimary, "GİZLİ / AÇILDI")
        TvFeatureClassification.REQUIRES_PERM -> Triple(TvAmberWarning.copy(alpha = 0.18f), TvAmberWarning, "İZİN GEREKİR")
        TvFeatureClassification.FIRMWARE_LOCKED -> Triple(TvRoseError.copy(alpha = 0.18f), TvRoseError, "FIRMWARE KİLİTLİ")
        TvFeatureClassification.HARDWARE_UNSUPPORTED -> Triple(TvTextMuted.copy(alpha = 0.18f), TvTextMuted, "DONANIMDA YOK")
        TvFeatureClassification.UNKNOWN -> Triple(Color.Gray.copy(alpha = 0.18f), Color.Gray, "BİLİNMİYOR")
    }

    Box(
        modifier = Modifier
            .background(bgColor, RoundedCornerShape(6.dp))
            .border(1.dp, textColor.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Basit Bilgi Rozeti (Key-Value)
 */
@Composable
fun TvInfoChip(label: String, value: String, isSuccess: Boolean = false) {
    Row(
        modifier = Modifier
            .background(Color(0xFF0F172A), RoundedCornerShape(6.dp))
            .border(1.dp, if (isSuccess) TvEmeraldSuccess.copy(alpha = 0.4f) else TvUnfocusedBorder, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$label: ",
            color = TvTextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal
        )
        Text(
            text = value,
            color = if (isSuccess) TvEmeraldSuccess else TvTextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
