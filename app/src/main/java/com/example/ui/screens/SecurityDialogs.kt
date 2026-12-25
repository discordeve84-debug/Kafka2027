package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.security.SecurityCheckId
import com.example.data.security.SecurityCheckResult
import com.example.data.security.SecurityScanRecord
import com.example.data.security.SecurityScanner
import com.example.data.security.SecuritySeverity
import com.example.data.settings.LocationMode
import com.example.ui.components.MagentaPillButton
import com.example.ui.theme.MagentaAccentText
import com.example.ui.theme.MagentaCard
import com.example.ui.theme.MagentaInputBg
import com.example.ui.theme.MagentaPrimaryBright
import com.example.ui.theme.MagentaSecurityBorder
import com.example.ui.theme.MagentaText
import com.example.ui.theme.MagentaTextMuted
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusSecurityDanger
import com.example.ui.theme.StatusSecurityWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun severityColor(severity: SecuritySeverity): Color = when (severity) {
    SecuritySeverity.AMAN -> StatusGreen
    SecuritySeverity.WASPADA -> StatusSecurityWarning
    SecuritySeverity.BAHAYA -> StatusSecurityDanger
    SecuritySeverity.TIDAK_BISA_DIPERIKSA -> StatusSecurityWarning
}

internal fun formatScanTimestamp(timestampMs: Long): String {
    val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    return formatter.format(Date(timestampMs))
}

@Composable
internal fun SecurityCheckDetailDialog(
    checkId: SecurityCheckId,
    result: SecurityCheckResult?,
    locationMode: LocationMode = LocationMode.OFF,
    onDismiss: () -> Unit,
) {
    val description = result?.detailExplanation ?: when (checkId) {
        SecurityCheckId.ROUTER ->
            "Memeriksa alamat 9Router di Pengaturan, apakah port 20128/4096 terbuka di IP jaringan lokal HP ini, dan apakah 9Router lokal bisa diakses tanpa API key."
        SecurityCheckId.API_KEY ->
            "Memeriksa apakah API key di penyimpanan lokal terenkripsi dengan Android Keystore (awalan v1:) atau masih tersimpan sebagai teks biasa."
        SecurityCheckId.PERMISSIONS ->
            "Memeriksa izin aplikasi lewat PackageManager.\n\n${SecurityScanner.formatLocationPermissionStatusLine(locationMode)}\n\nCatatan: com.termux.permission.RUN_COMMAND adalah izin kuat karena bisa menjalankan perintah di Termux."
        SecurityCheckId.HERMES_FOLDER ->
            "Memeriksa izin folder SAF yang tersimpan. File di penyimpanan bersama bisa dibaca aplikasi lain yang punya izin penyimpanan, jadi jangan simpan password di sana."
        SecurityCheckId.APP_CODE ->
            "Memeriksa apakah mode debug (FLAG_DEBUGGABLE) atau cadangan data (FLAG_ALLOW_BACKUP) aktif pada aplikasi."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MagentaCard,
        titleContentColor = MagentaText,
        textContentColor = MagentaText,
        title = {
            Column {
                Text(
                    text = checkId.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                if (result != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = result.statusBadge,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = severityColor(result.severity),
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MagentaText,
                )
                if (!result?.adviceFix.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MagentaInputBg,
                        border = BorderStroke(1.dp, MagentaSecurityBorder),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Saran perbaikan:",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MagentaAccentText,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = result?.adviceFix.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MagentaTextMuted,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = MagentaPrimaryBright),
            ) {
                Text("Tutup")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SecurityAdviceSheet(
    record: SecurityScanRecord,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val findings = record.items.filter { it.severity != SecuritySeverity.AMAN }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MagentaCard,
        contentColor = MagentaText,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = "Saran Perbaikan",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MagentaText,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Penjelasan tiap temuan dan langkah memperbaikinya secara manual.",
                style = MaterialTheme.typography.bodySmall,
                color = MagentaTextMuted,
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (findings.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MagentaInputBg,
                    border = BorderStroke(1.dp, StatusGreen.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Tidak ada temuan bahaya atau waspada pada pemeriksaan ini. Tetap jaga kerahasiaan API key dan folder penyimpanan Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MagentaText,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                ) {
                    items(findings, key = { it.checkId.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MagentaInputBg,
                            border = BorderStroke(1.dp, MagentaSecurityBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = item.checkId.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MagentaText,
                                    )
                                    Text(
                                        text = item.statusBadge,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = severityColor(item.severity),
                                    )
                                }
                                if (!item.adviceProblem.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Masalah: ${item.adviceProblem}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MagentaText,
                                    )
                                }
                                if (!item.adviceFix.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Cara memperbaiki: ${item.adviceFix}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MagentaAccentText,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SecurityReportSheet(
    record: SecurityScanRecord?,
    onCopied: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MagentaCard,
        contentColor = MagentaText,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Laporan Keamanan",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MagentaText,
                )
                if (record != null) {
                    val formatted = remember(record.timestampMs) { formatScanTimestamp(record.timestampMs) }
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(record.buildPlainTextReport(formatted)))
                            onCopied("Laporan disalin ke clipboard")
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("security_copy_report_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Salin laporan",
                            tint = MagentaAccentText,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Salin", color = MagentaAccentText)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (record == null) {
                Text(
                    text = "Belum ada hasil pemindaian. Tekan \"Mulai pindai\" untuk membuat laporan pertama.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MagentaTextMuted,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            } else {
                val formattedDate = remember(record.timestampMs) { formatScanTimestamp(record.timestampMs) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MagentaInputBg,
                        border = BorderStroke(1.dp, MagentaSecurityBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Tanggal: $formattedDate",
                                style = MaterialTheme.typography.labelMedium,
                                color = MagentaTextMuted,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${record.overallTitle} • ${record.summaryLine}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = severityColor(record.overallSeverity),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    SelectionContainer {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            record.items.forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MagentaInputBg,
                                    border = BorderStroke(1.dp, MagentaSecurityBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = item.checkId.title,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = MagentaText,
                                            )
                                            Text(
                                                text = item.statusBadge,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = severityColor(item.severity),
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = item.detailExplanation,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MagentaTextMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MagentaSecurityBorder)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = SecurityScanRecord.SECURITY_REPORT_DISCLAIMER,
                        style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
                        color = MagentaTextMuted,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                MagentaPillButton(
                    text = "Salin laporan",
                    icon = Icons.Rounded.ContentCopy,
                    onClick = {
                        clipboard.setText(AnnotatedString(record.buildPlainTextReport(formattedDate)))
                        onCopied("Laporan disalin ke clipboard")
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SecurityHistorySheet(
    history: List<SecurityScanRecord>,
    onSelectRecord: (SecurityScanRecord) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MagentaCard,
        contentColor = MagentaText,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = "Riwayat Pindai (${history.size}/20)",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MagentaText,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Ketuk salah satu riwayat untuk melihat laporan lengkapnya.",
                style = MaterialTheme.typography.bodySmall,
                color = MagentaTextMuted,
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (history.isEmpty()) {
                Text(
                    text = "Belum ada riwayat pemindaian tersimpan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MagentaTextMuted,
                    modifier = Modifier.padding(vertical = 18.dp),
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                ) {
                    items(history, key = { it.timestampMs }) { record ->
                        val dateText = remember(record.timestampMs) {
                            formatScanTimestamp(record.timestampMs)
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MagentaInputBg,
                            border = BorderStroke(1.dp, MagentaSecurityBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectRecord(record) },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = record.overallTitle,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = severityColor(record.overallSeverity),
                                    )
                                    Text(
                                        text = "$dateText • ${record.summaryLine}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MagentaTextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
