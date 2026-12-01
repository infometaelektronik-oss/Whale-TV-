package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.TvFocusableButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldSuccess
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import java.io.File
import java.io.FileWriter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportScreen(
    reportText: String,
    onRegenerate: () -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Başlık ve Eylemler
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Assessment,
                            contentDescription = "Rapor",
                            tint = TvCyanPrimary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "Tam Teşhis ve Sistem İnceleme Raporu",
                            color = TvTextPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Whale OS ve SQ 80 F2 HA televizyonunun tüm tespit edilen verilerini içeren resmi döküm",
                        color = TvTextSecondary,
                        fontSize = 14.sp
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TvFocusableButton(
                        text = "Panoya Kopyala",
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val clip = ClipData.newPlainText("Whale TV Diagnostic Report", reportText)
                            clipboard?.setPrimaryClip(clip)
                            Toast.makeText(context, "Tam Teşhis Raporu Panoya Kopyalandı!", Toast.LENGTH_SHORT).show()
                        },
                        containerColor = TvCyanPrimary,
                        testTag = "btn_copy_report"
                    )

                    TvFocusableButton(
                        text = "TXT Olarak Kaydet",
                        onClick = {
                            saveReportToFile(context, reportText)
                        },
                        containerColor = TvEmeraldSuccess,
                        isHighlighted = true,
                        testTag = "btn_save_report_txt"
                    )

                    TvFocusableButton(
                        text = "Metni Paylaş",
                        onClick = {
                            try {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Whale OS SQ 80 F2 HA TV Teşhis Raporu")
                                    putExtra(Intent.EXTRA_TEXT, reportText)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Raporu Paylaş").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            } catch (e: Exception) {
                                Toast.makeText(context, "TV'de paylaşım uygulaması bulunamadı. 'Panoya Kopyala' veya 'TXT Kaydet' kullanabilirsiniz.", Toast.LENGTH_LONG).show()
                            }
                        },
                        testTag = "btn_share_report"
                    )
                }
            }
        }

        // Rapor İçeriği Monospace Kartı
        item {
            TvFocusableCard(
                onClick = null,
                testTag = "card_report_content"
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Text(
                        text = "CANLI RAPOR ÇIKTISI (TXT DÖKÜMÜ):",
                        color = TvTextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF060911), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(8.dp))
                            .padding(16.dp)
                    ) {
                        Text(
                            text = reportText,
                            color = Color(0xFFE2E8F0),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }
    }
}

private fun saveReportToFile(context: Context, reportText: String) {
    try {
        val dir = context.getExternalFilesDir(null) ?: context.filesDir
        val file = File(dir, "WhaleOS_SQ80F2HA_Diagnostic_Report.txt")
        val writer = FileWriter(file)
        writer.write(reportText)
        writer.flush()
        writer.close()
        Toast.makeText(context, "Rapor Başarıyla Kaydedildi:\n${file.absolutePath}", Toast.LENGTH_LONG).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Kayıt hatası: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}
