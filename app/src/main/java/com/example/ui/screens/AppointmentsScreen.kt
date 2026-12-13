package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Appointment
import com.example.data.model.AppointmentStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.UiState
import com.example.domain.PersianDateUtil
import com.example.ui.components.AppointmentStatusPill
import com.example.ui.components.EmptyClinicCard
import com.example.ui.components.PatientAvatar
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.formatToman
import com.example.ui.theme.ClinicError
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun AppointmentsScreen(
    appointmentsState: UiState<List<Appointment>>,
    onAddAppointment: () -> Unit,
    onUpdateStatus: (String, AppointmentStatus) -> Unit,
    onUpdatePayment: (String, PaymentStatus, Long) -> Unit,
    onArchiveAppointment: (Appointment) -> Unit = {},
    onRestoreAppointment: (Appointment) -> Unit = {},
    onDeleteAppointment: (String) -> Unit,
) {
    var selectedFilter by remember { mutableStateOf<AppointmentStatus?>(null) }
    var showArchived by remember { mutableStateOf(false) }

    val allAppointments = (appointmentsState as? UiState.Success)?.data.orEmpty()
    val archivedCount = allAppointments.count { it.archived }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = !showArchived && selectedFilter == null,
                onClick = {
                    showArchived = false
                    selectedFilter = null
                },
                label = { Text("همه نوبت‌ها") },
                modifier = Modifier.testTag("filter_appointments_all"),
            )
            AppointmentStatus.entries.forEach { st ->
                FilterChip(
                    selected = !showArchived && selectedFilter == st,
                    onClick = {
                        showArchived = false
                        selectedFilter = st
                    },
                    label = { Text(st.labelFa) },
                    modifier = Modifier.testTag("filter_appointments_${st.name.lowercase()}"),
                )
            }
            FilterChip(
                selected = showArchived,
                onClick = { showArchived = true },
                label = { Text("بایگانی (${PersianDateUtil.toPersianDigits(archivedCount.toString())})") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Archive,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                modifier = Modifier.testTag("filter_appointments_archived"),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        when (appointmentsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                EmptyClinicCard(
                    title = "خطا در دریافت نوبت‌ها",
                    subtitle = appointmentsState.message,
                )
            }
            is UiState.Success -> {
                val filtered = appointmentsState.data.filter { apt ->
                    if (showArchived) {
                        apt.archived
                    } else {
                        !apt.archived && (selectedFilter == null || apt.safeStatus == selectedFilter)
                    }
                }
                if (filtered.isEmpty()) {
                    EmptyClinicCard(
                        title = if (showArchived) "نوبتی در بایگانی وجود ندارد" else "نوبتی در این بخش ثبت نشده است",
                        subtitle = if (showArchived) {
                            "نوبت‌هایی که بایگانی می‌شوند در اینجا قابل مشاهده و بازگردانی هستند."
                        } else {
                            "می‌توانید برای بیماران ثبت‌شده نوبت ویزیت با ساعت و تعرفه مشخص تنظیم کنید."
                        },
                        actionLabel = if (showArchived) null else "ثبت نوبت جدید",
                        onAction = if (showArchived) null else onAddAppointment,
                        testTag = "appointments_empty_add_button",
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(filtered, key = { it.id }) { apt ->
                            val isTerminal = apt.safeStatus == AppointmentStatus.COMPLETED ||
                                apt.safeStatus == AppointmentStatus.CANCELLED
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        PatientAvatar(name = apt.patientName)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = apt.patientName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = apt.visitReason,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                text = "${PersianDateUtil.toPersianDigits(apt.dateLabel)} • ساعت ${PersianDateUtil.toPersianDigits(apt.timeSlot)}",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = JetBrainsMonoFontFamily
                                                ),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            AppointmentStatusPill(status = apt.safeStatus)
                                            PaymentStatusPill(status = apt.safePaymentStatus)
                                        }
                                    }

                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "تعرفه: ${formatToman(apt.feeToman)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                if (!apt.archived && apt.safePaymentStatus != PaymentStatus.PAID) {
                                                    FilledTonalButton(
                                                        onClick = {
                                                            onUpdatePayment(
                                                                apt.id,
                                                                PaymentStatus.PAID,
                                                                apt.feeToman,
                                                            )
                                                        },
                                                        modifier = Modifier.testTag("mark_paid_${apt.id}"),
                                                    ) {
                                                        Text("ثبت تسویه")
                                                    }
                                                }
                                                if (!apt.archived) {
                                                    IconButton(
                                                        onClick = { onArchiveAppointment(apt) },
                                                        modifier = Modifier.testTag("archive_apt_${apt.id}"),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Archive,
                                                            contentDescription = "بایگانی نوبت",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                } else {
                                                    IconButton(
                                                        onClick = { onRestoreAppointment(apt) },
                                                        modifier = Modifier.testTag("restore_apt_${apt.id}"),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.RestoreFromTrash,
                                                            contentDescription = "بازگردانی نوبت از بایگانی",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { onDeleteAppointment(apt.id) },
                                                    modifier = Modifier.testTag("delete_apt_${apt.id}"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = "حذف دائم نوبت",
                                                        tint = ClinicError,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (!apt.archived && !isTerminal) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            if (apt.safeStatus == AppointmentStatus.WAITING) {
                                                FilledTonalButton(
                                                    onClick = {
                                                        onUpdateStatus(apt.id, AppointmentStatus.IN_PROGRESS)
                                                    },
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Icon(
                                                        Icons.Default.PlayArrow,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("شروع ویزیت")
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    onUpdateStatus(apt.id, AppointmentStatus.COMPLETED)
                                                },
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Icon(
                                                    Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("تکمیل")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    onUpdateStatus(apt.id, AppointmentStatus.CANCELLED)
                                                },
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Icon(
                                                    Icons.Default.Cancel,
                                                    contentDescription = null,
                                                    tint = ClinicError,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("لغو", color = ClinicError)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
