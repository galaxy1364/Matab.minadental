package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Appointment
import com.example.data.model.CheckStatus
import com.example.data.model.Patient
import com.example.data.model.PatientCheck
import com.example.data.model.Prescription
import com.example.domain.PersianDateUtil
import com.example.ui.components.PatientAvatar
import com.example.ui.components.formatToman
import com.example.ui.theme.ClinicError
import com.example.ui.theme.ClinicErrorContainer
import com.example.ui.theme.ClinicOnErrorContainer
import com.example.ui.theme.ClinicWarning
import com.example.ui.theme.ClinicWarningContainer
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun PatientDossierContent(
    patient: Patient,
    patientAppointments: List<Appointment>,
    patientPrescriptions: List<Prescription>,
    patientChecks: List<PatientCheck>,
    showCloseButton: Boolean,
    onClose: () -> Unit,
    onEditPatient: (Patient) -> Unit,
    onBookAppointmentForPatient: (Patient) -> Unit,
    onWritePrescriptionForPatient: (Patient) -> Unit,
    onAddCheckForPatient: (Patient) -> Unit,
    onArchivePatient: (Patient) -> Unit,
    onRestorePatient: (Patient) -> Unit,
    onDeletePatient: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val openChecksAmount = patientChecks
        .filter { it.safeStatus == CheckStatus.HELD || it.safeStatus == CheckStatus.DEPOSITED }
        .sumOf { it.amountToman }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PatientAvatar(name = patient.fullName, modifier = Modifier.size(52.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = patient.fullName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${PersianDateUtil.toPersianDigits(patient.age.toString())} ساله • ${patient.safeGender.labelFa} • ${patient.safeInsuranceType.labelFa} • ${patient.safeBloodType.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!patient.archived) {
                IconButton(
                    onClick = { onEditPatient(patient) },
                    modifier = Modifier.testTag("edit_patient_dossier_button"),
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "ویرایش بیمار")
                }
            }
            if (showCloseButton) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_patient_dossier_button"),
                ) {
                    Icon(Icons.Default.Close, contentDescription = "بستن پرونده")
                }
            }
        }

        if (patient.archived) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = ClinicWarningContainer,
            ) {
                Text(
                    text = "این پرونده در وضعیت بایگانی قرار دارد و در صف فعال نمایش داده نمی‌شود.",
                    style = MaterialTheme.typography.labelMedium,
                    color = ClinicWarning,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                )
            }
        }

        if (patient.phone.isNotBlank() || patient.nationalCode.isNotBlank()) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if (patient.phone.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            text = patient.phone,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        )
                    }
                }
                if (patient.nationalCode.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Default.Bloodtype, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            text = "کدملی: ${patient.nationalCode}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }

        if (patient.allergies.isNotBlank()) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = ClinicErrorContainer,
            ) {
                Text(
                    text = "هشدار حساسیت: ${patient.allergies}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ClinicOnErrorContainer,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                )
            }
        }

        if (patient.chronicConditions.isNotBlank()) {
            Text(
                text = "سوابق بیماری زمینه‌ای: ${patient.chronicConditions}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (patient.notes.isNotBlank()) {
            Text(
                text = "یادداشت پزشک: ${patient.notes}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (!patient.archived) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onWritePrescriptionForPatient(patient) },
                    modifier = Modifier.weight(1f).testTag("dossier_write_rx_button"),
                ) {
                    Icon(Icons.Default.Medication, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("صدور نسخه")
                }
                OutlinedButton(
                    onClick = { onBookAppointmentForPatient(patient) },
                    modifier = Modifier.weight(1f).testTag("dossier_book_apt_button"),
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("نوبت جدید")
                }
            }

            OutlinedButton(
                onClick = { onAddCheckForPatient(patient) },
                modifier = Modifier.fillMaxWidth().testTag("dossier_add_check_button"),
            ) {
                Text(
                    if (patientChecks.isEmpty()) "ثبت چک صیادی برای بیمار"
                    else "ثبت چک جدید (چک‌های باز: ${formatToman(openChecksAmount)})"
                )
            }
        } else {
            Button(
                onClick = { onRestorePatient(patient) },
                modifier = Modifier.fillMaxWidth().testTag("restore_patient_button"),
            ) {
                Icon(Icons.Default.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("بازگردانی پرونده از بایگانی")
            }
        }

        HorizontalDivider()
        Text(
            text = "سوابق بالینی و مالی (${patientPrescriptions.size} نسخه • ${patientAppointments.size} نوبت • ${patientChecks.size} چک)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        if (patientPrescriptions.isEmpty()) {
            Text(
                text = "هنوز نسخه‌ای برای این بیمار ثبت نشده است.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            patientPrescriptions.take(5).forEach { rx ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "${rx.diagnosis} (${PersianDateUtil.toPersianDigits(rx.visitDateLabel)})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        rx.medications.forEach { med ->
                            Text("• $med", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!patient.archived) {
                OutlinedButton(
                    onClick = { onArchivePatient(patient) },
                    modifier = Modifier.testTag("archive_patient_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Archive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("بایگانی پرونده")
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            TextButton(
                onClick = { onDeletePatient(patient.id) },
                modifier = Modifier.testTag("delete_patient_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = ClinicError,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("حذف دائم", color = ClinicError)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}
