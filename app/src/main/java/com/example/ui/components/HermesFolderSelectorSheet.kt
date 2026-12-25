package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.files.HermesFileItem
import com.example.data.files.HermesFileRepository
import com.example.ui.FolderBreadcrumb
import com.example.ui.theme.MagentaAccentText
import com.example.ui.theme.MagentaBannerBg
import com.example.ui.theme.MagentaBorder
import com.example.ui.theme.MagentaCard
import com.example.ui.theme.MagentaChipBg
import com.example.ui.theme.MagentaInputBg
import com.example.ui.theme.MagentaPrimary
import com.example.ui.theme.MagentaText
import com.example.ui.theme.MagentaTextMuted
import com.example.ui.theme.StatusGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HermesFolderSelectorSheet(
    currentTreeUri: String?,
    currentFolderLabel: String,
    browserStack: List<FolderBreadcrumb>,
    browserDirs: List<HermesFileItem>,
    browserLoading: Boolean,
    browserError: String?,
    onLaunchSystemPicker: (Uri?) -> Unit,
    onEnterBrowserDir: (HermesFileItem) -> Unit,
    onBrowserBreadcrumbClick: (Int) -> Unit,
    onRefreshBrowser: () -> Unit,
    onConfirmBrowserFolder: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isTermuxTree = HermesFileRepository.isTermuxTreeUri(currentTreeUri)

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = MagentaAccentText,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pemilih Folder Hermes Termux",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MagentaText,
                    )
                    Text(
                        text = "Pilih lokasi Folder Hermes di sistem file lokal Termux",
                        style = MaterialTheme.typography.bodySmall,
                        color = MagentaTextMuted,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Active folder status card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MagentaInputBg,
                border = BorderStroke(1.dp, MagentaBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lokasi aktif saat ini",
                            style = MaterialTheme.typography.labelSmall,
                            color = MagentaTextMuted,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = currentFolderLabel.ifBlank { "Belum dipilih" },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (currentFolderLabel.isBlank()) MagentaTextMuted else MagentaText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!currentTreeUri.isNullOrBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = if (isTermuxTree) StatusGreen.copy(alpha = 0.16f) else MagentaChipBg,
                            border = BorderStroke(
                                1.dp,
                                if (isTermuxTree) StatusGreen.copy(alpha = 0.6f) else MagentaBorder,
                            ),
                        ) {
                            Text(
                                text = if (isTermuxTree) "Termux" else "Lokal",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isTermuxTree) StatusGreen else MagentaAccentText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Akses Cepat Sistem File Termux",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = MagentaAccentText,
            )
            Spacer(modifier = Modifier.height(8.dp))

            MagentaPillButton(
                text = "Pilih ~/hermes di Termux",
                onClick = {
                    onLaunchSystemPicker(
                        HermesFileRepository.buildTermuxInitialUri(HermesFileRepository.TERMUX_HERMES_PATH),
                    )
                },
                icon = Icons.Rounded.Terminal,
                testTag = "folder_selector_termux_hermes",
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                DarkOutlinedPillButton(
                    text = "Home Termux (~/)",
                    onClick = {
                        onLaunchSystemPicker(
                            HermesFileRepository.buildTermuxInitialUri(HermesFileRepository.TERMUX_HOME_PATH),
                        )
                    },
                    icon = Icons.Rounded.Folder,
                    testTag = "folder_selector_termux_home",
                    modifier = Modifier.weight(1f),
                )
                DarkOutlinedPillButton(
                    text = "Pilih Lainnya",
                    onClick = { onLaunchSystemPicker(null) },
                    icon = Icons.Rounded.CreateNewFolder,
                    testTag = "folder_selector_system",
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MagentaBannerBg.copy(alpha = 0.28f),
                border = BorderStroke(1.dp, MagentaBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MagentaAccentText,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Di pemilih Android, buka menu ☰ → pilih Termux → buka folder tujuan (mis. hermes) → ketuk \"Gunakan folder ini\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = MagentaTextMuted,
                    )
                }
            }

            if (!currentTreeUri.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MagentaBorder.copy(alpha = 0.7f))
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Jelajahi Subfolder Tersimpan",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            color = MagentaAccentText,
                        )
                        Text(
                            text = "Pilih subfolder langsung di dalam izin folder saat ini",
                            style = MaterialTheme.typography.bodySmall,
                            color = MagentaTextMuted,
                        )
                    }
                    IconButton(
                        onClick = onRefreshBrowser,
                        modifier = Modifier.testTag("folder_selector_refresh"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Muat ulang subfolder",
                            tint = MagentaAccentText,
                        )
                    }
                }

                if (browserStack.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        itemsIndexed(browserStack) { index, crumb ->
                            if (index > 0) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MagentaTextMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (index == browserStack.lastIndex) MagentaBannerBg else MagentaChipBg,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onBrowserBreadcrumbClick(index) },
                            ) {
                                Text(
                                    text = crumb.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (index == browserStack.lastIndex) MagentaText else MagentaAccentText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 90.dp, max = 210.dp),
                ) {
                    when {
                        browserLoading -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp),
                            ) {
                                CircularProgressIndicator(
                                    color = MagentaAccentText,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }

                        browserError != null -> {
                            Text(
                                text = browserError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MagentaAccentText,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }

                        browserDirs.isEmpty() -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MagentaInputBg.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, MagentaBorder.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Tidak ada subfolder lagi di direktori ini. Ketuk tombol di bawah untuk menjadikannya Folder Hermes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MagentaTextMuted,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                )
                            }
                        }

                        else -> {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.heightIn(max = 210.dp),
                            ) {
                                items(browserDirs, key = { it.documentId }) { dir ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MagentaInputBg,
                                        border = BorderStroke(1.dp, MagentaBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onEnterBrowserDir(dir) }
                                            .testTag("folder_selector_dir_item"),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Folder,
                                                contentDescription = null,
                                                tint = MagentaAccentText,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = dir.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                color = MagentaText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = "Buka subfolder",
                                                tint = MagentaTextMuted,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                DarkOutlinedPillButton(
                    text = "Gunakan Folder Ini Sebagai Hermes",
                    onClick = onConfirmBrowserFolder,
                    icon = Icons.Rounded.CheckCircle,
                    testTag = "folder_selector_confirm_current",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
