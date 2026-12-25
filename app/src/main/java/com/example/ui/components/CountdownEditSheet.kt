package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.home.CountdownCalculator
import com.example.data.settings.CountdownItemConfig
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.Year
import java.time.ZoneOffset

private val SheetBg = Color(0xFF1D0B19)
private val FieldBg = Color(0xFF240D1E)
private val FieldBorder = Color(0xFF6E2352)
private val PinkAccent = Color(0xFFFF5CAB)
private val PinkTitle = Color(0xFFFF8CC6)
private val TextMain = Color(0xFFFBEAF3)
private val TextMuted = Color(0xFFA8869B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountdownEditSheet(
    initialConfig: CountdownItemConfig,
    onDismiss: () -> Unit,
    onSave: (name: String, year: Int, month: Int, day: Int, hour: Int, minute: Int, repeatYearly: Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val safeInitialDate = remember(initialConfig) {
        val safeYear = initialConfig.year.coerceIn(1900, 2200)
        val safeMonth = initialConfig.month.coerceIn(1, 12)
        val maxDay = Month.of(safeMonth).length(Year.isLeap(safeYear.toLong()))
        val safeDay = initialConfig.day.coerceIn(1, maxDay)
        LocalDate.of(safeYear, safeMonth, safeDay)
    }

    var nameInput by remember(initialConfig) { mutableStateOf(initialConfig.name.take(24)) }
    var selectedDate by remember(initialConfig) { mutableStateOf<LocalDate?>(safeInitialDate) }
    var repeatYearly by remember(initialConfig) { mutableStateOf(initialConfig.repeatYearly) }

    var showDateDialog by remember { mutableStateOf(false) }

    val topShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetBg,
        contentColor = TextMain,
        scrimColor = Color(0xBB050104),
        shape = topShape,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    drawContent()
                    val strokePx = 1.5.dp.toPx()
                    val cornerPx = 24.dp.toPx()
                    val path = Path().apply {
                        moveTo(0f, cornerPx)
                        arcTo(
                            rect = androidx.compose.ui.geometry.Rect(0f, 0f, cornerPx * 2f, cornerPx * 2f),
                            startAngleDegrees = 180f,
                            sweepAngleDegrees = 90f,
                            forceMoveTo = false,
                        )
                        lineTo(size.width - cornerPx, 0f)
                        arcTo(
                            rect = androidx.compose.ui.geometry.Rect(
                                size.width - cornerPx * 2f,
                                0f,
                                size.width,
                                cornerPx * 2f,
                            ),
                            startAngleDegrees = 270f,
                            sweepAngleDegrees = 90f,
                            forceMoveTo = false,
                        )
                    }
                    drawPath(
                        path = path,
                        color = PinkAccent,
                        style = Stroke(width = strokePx),
                    )
                }
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 22.dp),
        ) {
            Text(
                text = "Ubah hitung mundur",
                fontFamily = CrimsonTextFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = PinkTitle,
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Nama (maksimal 24 huruf)
            Text(
                text = "Nama",
                fontFamily = DmSansFontFamily,
                fontSize = 12.sp,
                color = TextMain,
                modifier = Modifier.padding(top = 11.dp, bottom = 5.dp),
            )
            OutlinedTextField(
                value = nameInput,
                onValueChange = { if (it.length <= 24) nameInput = it },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = DmSansFontFamily,
                    fontSize = 14.sp,
                    color = Color.White,
                ),
                placeholder = {
                    Text(
                        text = initialConfig.name,
                        fontFamily = DmSansFontFamily,
                        fontSize = 14.sp,
                        color = TextMuted.copy(alpha = 0.7f),
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = FieldBg,
                    unfocusedContainerColor = FieldBg,
                    focusedBorderColor = PinkAccent,
                    unfocusedBorderColor = FieldBorder,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = PinkAccent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("countdown_name_input"),
            )

            // Tanggal
            Text(
                text = "Tanggal",
                fontFamily = DmSansFontFamily,
                fontSize = 12.sp,
                color = TextMain,
                modifier = Modifier.padding(top = 11.dp, bottom = 5.dp),
            )
            val dateFieldText = selectedDate?.let { d ->
                CountdownCalculator.formatFullDate(d.year, d.monthValue, d.dayOfMonth)
            } ?: "Pilih tanggal"
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = FieldBg,
                border = BorderStroke(1.dp, FieldBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showDateDialog = true }
                    .testTag("countdown_date_field"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 13.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = dateFieldText,
                        fontFamily = DmSansFontFamily,
                        fontSize = 14.sp,
                        color = if (selectedDate != null) Color.White else TextMuted,
                    )
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "Pilih tanggal",
                        tint = PinkTitle.copy(alpha = 0.9f),
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Switch "Ulangi tiap tahun"
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { repeatYearly = !repeatYearly }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("countdown_yearly_checkbox"),
            ) {
                Text(
                    text = "Ulangi tiap tahun",
                    fontFamily = DmSansFontFamily,
                    fontSize = 13.5.sp,
                    color = TextMain,
                )
                Switch(
                    checked = repeatYearly,
                    onCheckedChange = { repeatYearly = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFFE0309A),
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFF3A2A38),
                        uncheckedBorderColor = FieldBorder,
                    ),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tombol Batal & Simpan
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val btnShape = RoundedCornerShape(12.dp)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(btnShape)
                        .background(SheetBg)
                        .border(1.5.dp, PinkAccent, btnShape)
                        .clickable(onClick = onDismiss)
                        .testTag("countdown_cancel_button"),
                ) {
                    Text(
                        text = "Batal",
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = TextMain,
                    )
                }

                val canSave = selectedDate != null
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(btnShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = if (canSave) {
                                    listOf(Color(0xFFF0519B), Color(0xFFB8127A))
                                } else {
                                    listOf(Color(0xFF6B284E), Color(0xFF4A1835))
                                },
                            ),
                        )
                        .border(1.5.dp, PinkAccent, btnShape)
                        .clickable(enabled = canSave) {
                            val d = selectedDate ?: return@clickable
                            onSave(
                                nameInput.trim().take(24).ifBlank { initialConfig.name },
                                d.year,
                                d.monthValue,
                                d.dayOfMonth,
                                0,
                                0,
                                repeatYearly,
                            )
                        }
                        .testTag("countdown_save_button"),
                ) {
                    Text(
                        text = "Simpan",
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.White,
                    )
                }
            }
        }
    }

    if (showDateDialog) {
        val current = selectedDate ?: safeInitialDate
        val initialMillis = current.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            yearRange = 2000..2100,
        )
        DatePickerDialog(
            onDismissRequest = { showDateDialog = false },
            colors = DatePickerDefaults.colors(
                containerColor = SheetBg,
            ),
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedMillis = datePickerState.selectedDateMillis
                        if (pickedMillis != null) {
                            selectedDate = Instant.ofEpochMilli(pickedMillis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                        }
                        showDateDialog = false
                    },
                    modifier = Modifier.testTag("countdown_date_confirm"),
                ) {
                    Text("Pilih", color = PinkAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateDialog = false }) {
                    Text("Batal", color = TextMuted)
                }
            },
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = SheetBg,
                    titleContentColor = PinkTitle,
                    headlineContentColor = TextMain,
                    weekdayContentColor = TextMuted,
                    subheadContentColor = PinkTitle,
                    navigationContentColor = PinkTitle,
                    yearContentColor = TextMain,
                    disabledYearContentColor = TextMuted.copy(alpha = 0.4f),
                    currentYearContentColor = PinkAccent,
                    selectedYearContentColor = Color.White,
                    selectedYearContainerColor = PinkAccent,
                    dayContentColor = TextMain,
                    disabledDayContentColor = TextMuted.copy(alpha = 0.4f),
                    selectedDayContentColor = Color.White,
                    selectedDayContainerColor = PinkAccent,
                    todayContentColor = PinkTitle,
                    todayDateBorderColor = PinkAccent,
                    dividerColor = FieldBorder,
                ),
            )
        }
    }
}
