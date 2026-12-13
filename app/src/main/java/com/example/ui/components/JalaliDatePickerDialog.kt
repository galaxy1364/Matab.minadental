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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.JalaliDate
import com.example.domain.PersianDateUtil
import com.example.ui.theme.ClinicError
import com.example.ui.theme.ClinicErrorContainer
import com.example.ui.theme.ClinicOnErrorContainer

@Composable
fun JalaliDateField(
    label: String,
    dateShortString: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "jalali_date_field",
) {
    var showPicker by remember { mutableStateOf(false) }
    val parsed = remember(dateShortString) { PersianDateUtil.parseJalaliDate(dateShortString) }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = parsed?.toPersianShortString() ?: PersianDateUtil.toPersianDigits(dateShortString),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                IconButton(onClick = { showPicker = true }) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = "انتخاب تاریخ از تقویم شمسی",
                    )
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { showPicker = true },
        )
    }

    if (showPicker) {
        JalaliDatePickerDialog(
            initialDate = parsed ?: PersianDateUtil.todayJalali(),
            onDismiss = { showPicker = false },
            onConfirm = { picked ->
                onDateSelected(picked.toShortString())
                showPicker = false
            },
        )
    }
}

@Composable
fun JalaliDatePickerDialog(
    initialDate: JalaliDate,
    onDismiss: () -> Unit,
    onConfirm: (JalaliDate) -> Unit,
) {
    val today = remember { PersianDateUtil.todayJalali() }
    var displayYear by remember { mutableIntStateOf(initialDate.year) }
    var displayMonth by remember { mutableIntStateOf(initialDate.month) }
    var selectedDate by remember { mutableStateOf(initialDate) }

    val firstDayOffset = remember(displayYear, displayMonth) {
        PersianDateUtil.jalaliDayOfWeek(displayYear, displayMonth, 1)
    }
    val daysCount = remember(displayYear, displayMonth) {
        PersianDateUtil.daysInJalaliMonth(displayYear, displayMonth)
    }
    val selectedWeekdayName = remember(selectedDate) {
        val dow = PersianDateUtil.jalaliDayOfWeek(selectedDate.year, selectedDate.month, selectedDate.day)
        JalaliDate.WEEKDAY_NAMES.getOrElse(dow) { "" }
    }
    val selectedHolidayTitle = remember(selectedDate) {
        PersianDateUtil.holidayTitleOrNull(selectedDate.month, selectedDate.day)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "تقویم رسمی شمسی",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "$selectedWeekdayName ${selectedDate.toLongPersianString()}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                if (selectedHolidayTitle != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ClinicErrorContainer,
                    ) {
                        Text(
                            text = selectedHolidayTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = ClinicOnErrorContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Month & Year Header Navigation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = {
                            if (displayMonth == 1) {
                                displayMonth = 12
                                displayYear--
                            } else {
                                displayMonth--
                            }
                        },
                        modifier = Modifier.testTag("jalali_prev_month"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "ماه قبل",
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = JalaliDate.MONTH_NAMES[displayMonth - 1],
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable {
                                displayYear = today.year
                                displayMonth = today.month
                                selectedDate = today
                            },
                        ) {
                            Text(
                                text = PersianDateUtil.toPersianDigits(displayYear.toString()),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            if (displayMonth == 12) {
                                displayMonth = 1
                                displayYear++
                            } else {
                                displayMonth++
                            }
                        },
                        modifier = Modifier.testTag("jalali_next_month"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "ماه بعد",
                        )
                    }
                }

                // Year step shortcuts & Today shortcut
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { displayYear-- }) {
                            Text(PersianDateUtil.toPersianDigits("${displayYear - 1}"))
                        }
                        TextButton(onClick = { displayYear++ }) {
                            Text(PersianDateUtil.toPersianDigits("${displayYear + 1}"))
                        }
                    }
                    TextButton(
                        onClick = {
                            displayYear = today.year
                            displayMonth = today.month
                            selectedDate = today
                        },
                        modifier = Modifier.testTag("jalali_today_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Today,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("امروز")
                    }
                }

                // Weekday headers (Saturday to Friday)
                Row(modifier = Modifier.fillMaxWidth()) {
                    JalaliDate.WEEKDAY_SHORT_NAMES.forEachIndexed { idx, label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (idx == 6) ClinicError else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Calendar Grid (up to 6 rows of 7 cells)
                val totalCells = firstDayOffset + daysCount
                val rowsCount = (totalCells + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (row in 0 until rowsCount) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (col in 0 until 7) {
                                val cellIndex = row * 7 + col
                                val dayNum = cellIndex - firstDayOffset + 1
                                if (dayNum !in 1..daysCount) {
                                    Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                                } else {
                                    val cellDate = JalaliDate(displayYear, displayMonth, dayNum)
                                    val isSelected = cellDate == selectedDate
                                    val isToday = cellDate == today
                                    val isHoliday = col == 6 || PersianDateUtil.holidayTitleOrNull(displayMonth, dayNum) != null

                                    val bgColor = when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        isToday -> MaterialTheme.colorScheme.primaryContainer
                                        else -> Color.Transparent
                                    }
                                    val textColor = when {
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        isHoliday -> ClinicError
                                        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                            .background(bgColor)
                                            .then(
                                                if (isToday && !isSelected) {
                                                    Modifier.border(
                                                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                                        CircleShape,
                                                    )
                                                } else Modifier
                                            )
                                            .clickable { selectedDate = cellDate }
                                            .testTag("jalali_day_$dayNum"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = PersianDateUtil.toPersianDigits(dayNum.toString()),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = textColor,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedDate) },
                modifier = Modifier.testTag("jalali_confirm_button"),
            ) {
                Text("انتخاب تاریخ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        },
    )
}
