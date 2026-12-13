package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Appointment
import com.example.data.model.CheckStatus
import com.example.data.model.PatientCheck
import com.example.data.model.PaymentStatus
import com.example.data.model.Prescription
import com.example.data.model.UiState
import com.example.domain.PersianDateUtil
import com.example.ui.components.ClinicStatCard
import com.example.ui.components.EmptyClinicCard
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.VitalBadge
import com.example.ui.components.formatToman
import com.example.ui.state.OperatorSession
import com.example.ui.theme.ClinicError
import com.example.ui.theme.ClinicInfo
import com.example.ui.theme.ClinicSuccess
import com.example.ui.theme.ClinicWarning

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClinicalRecordsScreen(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    operatorSession: OperatorSession,
    prescriptionsState: UiState<List<Prescription>>,
    appointmentsState: UiState<List<Appointment>>,
    checksState: UiState<List<PatientCheck>>,
    onAddPrescription: () -> Unit,
    onSharePrescription: (Prescription) -> Unit,
    onPrintPrescription: (Prescription) -> Unit,
    onDeletePrescription: (String) -> Unit,
    onUpdateAppointmentPayment: (String, PaymentStatus, Long) -> Unit,
    onExportFinanceCsv: () -> Unit,
    onAddCheck: () -> Unit,
    onEditCheck: (PatientCheck) -> Unit,
    onUpdateCheckStatus: (String, CheckStatus) -> Unit,
    onDeleteCheck: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = selectedTab == 0,
                onClick = { onSelectTab(0) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                modifier = Modifier.testTag("tab_prescriptions"),
            ) {
                Text("نسخه‌ها", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SegmentedButton(
                selected = selectedTab == 1,
                onClick = { onSelectTab(1) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                modifier = Modifier.testTag("tab_finance"),
            ) {
                Text("صندوق و بیمه", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SegmentedButton(
                selected = selectedTab == 2,
                onClick = { onSelectTab(2) },
                shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                modifier = Modifier.testTag("tab_checks"),
            ) {
                Text("چک بیماران", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        when (selectedTab) {
            0 -> {
                when (prescriptionsState) {
                    is UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> {
                        EmptyClinicCard(
                            title = "خطا در بارگذاری نسخه‌ها",
                            subtitle = prescriptionsState.message,
                        )
                    }
                    is UiState.Success -> {
                        if (prescriptionsState.data.isEmpty()) {
                            EmptyClinicCard(
                                title = "هنوز نسخه‌ای صادر نشده است",
                                subtitle = "علائم حیاتی، تشخیص بالینی و داروهای بیمار را به‌صورت ساختاریافته ثبت، چاپ و بایگانی کنید.",
                                actionLabel = if (operatorSession.canIssuePrescriptions) "صدور اولین نسخه" else null,
                                onAction = if (operatorSession.canIssuePrescriptions) onAddPrescription else null,
                                testTag = "rx_empty_add_button",
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 88.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(prescriptionsState.data, key = { it.id }) { rx ->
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
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = rx.patientName,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                    Text(
                                                        text = "تشخیص: ${rx.diagnosis} • ${PersianDateUtil.toPersianDigits(rx.visitDateLabel)}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.SemiBold,
                                                    )
                                                }
                                                Row {
                                                    IconButton(
                                                        onClick = { onPrintPrescription(rx) },
                                                        modifier = Modifier.testTag("print_rx_${rx.id}"),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Print,
                                                            contentDescription = "چاپ یا خروجی PDF نسخه",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { onSharePrescription(rx) },
                                                        modifier = Modifier.testTag("share_rx_${rx.id}"),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Share,
                                                            contentDescription = "اشتراک‌گذاری نسخه",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                        )
                                                    }
                                                    if (operatorSession.canIssuePrescriptions) {
                                                        IconButton(onClick = { onDeletePrescription(rx.id) }) {
                                                            Icon(
                                                                imageVector = Icons.Default.Delete,
                                                                contentDescription = "حذف نسخه",
                                                                tint = ClinicError,
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                if (rx.bloodPressure.isNotBlank()) {
                                                    VitalBadge(label = "BP", value = rx.bloodPressure)
                                                }
                                                if (rx.heartRate > 0) {
                                                    VitalBadge(label = "HR", value = "${rx.heartRate}")
                                                }
                                                if (rx.temperatureC.isNotBlank()) {
                                                    VitalBadge(label = "Temp", value = "${rx.temperatureC}°C")
                                                }
                                            }

                                            HorizontalDivider()

                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                rx.medications.forEachIndexed { idx, med ->
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Medication,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                        )
                                                        Text(
                                                            text = "${PersianDateUtil.toPersianDigits((idx + 1).toString())}. $med",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                        )
                                                    }
                                                }
                                            }

                                            if (rx.instructions.isNotBlank()) {
                                                Surface(
                                                    shape = MaterialTheme.shapes.small,
                                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                                ) {
                                                    Text(
                                                        text = "توصیه پزشک: ${rx.instructions}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(10.dp),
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
            }

            1 -> {
                val appointments = (appointmentsState as? UiState.Success)?.data.orEmpty()
                val paidTotal = appointments.filter { it.safePaymentStatus == PaymentStatus.PAID }.sumOf { it.feeToman }
                val unpaidTotal = appointments.filter { it.safePaymentStatus == PaymentStatus.UNPAID }.sumOf { it.feeToman }
                val insuranceTotal = appointments.sumOf { it.insuranceShareToman }

                LazyColumn(
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ClinicStatCard(
                                title = "دریافتی قطعی صندوق",
                                value = formatToman(paidTotal),
                                subtitle = "سهم بیمار تسویه‌شده",
                                icon = Icons.Default.AccountBalanceWallet,
                                accentColor = ClinicSuccess,
                                modifier = Modifier.weight(1f),
                            )
                            ClinicStatCard(
                                title = "مطالبات معوق",
                                value = formatToman(unpaidTotal),
                                subtitle = "در انتظار تسویه",
                                icon = Icons.Default.HourglassBottom,
                                accentColor = ClinicWarning,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ClinicStatCard(
                                title = "کسور و سهم بیمه‌ها",
                                value = formatToman(insuranceTotal),
                                subtitle = "مجموع پوشش بیمه‌های پایه و تکمیلی",
                                icon = Icons.Default.HealthAndSafety,
                                accentColor = ClinicInfo,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = onExportFinanceCsv,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("export_finance_csv_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("خروجی اکسل فارسی (CSV) صندوق و چک‌ها")
                        }
                    }

                    if (appointments.isEmpty()) {
                        item {
                            EmptyClinicCard(
                                title = "تراکنش مالی ثبت نشده است",
                                subtitle = "پس از ثبت نوبت‌ها، وضعیت پرداخت و سهم بیمه بیماران در اینجا قابل مدیریت است.",
                            )
                        }
                    } else {
                        items(appointments, key = { it.id }) { apt ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = apt.patientName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = buildString {
                                                append("${PersianDateUtil.toPersianDigits(apt.dateLabel)} • سهم بیمار: ${formatToman(apt.feeToman)}")
                                                if (apt.insuranceShareToman > 0) {
                                                    append("\nسهم بیمه: ${formatToman(apt.insuranceShareToman)}")
                                                }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        PaymentStatusPill(status = apt.safePaymentStatus)
                                    }
                                    if (apt.safePaymentStatus != PaymentStatus.PAID && operatorSession.canManageBilling) {
                                        FilledTonalButton(
                                            onClick = {
                                                onUpdateAppointmentPayment(
                                                    apt.id,
                                                    PaymentStatus.PAID,
                                                    apt.feeToman,
                                                )
                                            },
                                        ) {
                                            Text("تسویه شد")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                PatientChecksTab(
                    operatorSession = operatorSession,
                    checksState = checksState,
                    onAddCheck = onAddCheck,
                    onEditCheck = onEditCheck,
                    onUpdateCheckStatus = onUpdateCheckStatus,
                    onDeleteCheck = onDeleteCheck,
                )
            }
        }
    }
}
