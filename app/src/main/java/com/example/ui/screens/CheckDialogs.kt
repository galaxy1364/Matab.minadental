package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CheckStatus
import com.example.data.model.Patient
import com.example.data.model.PatientCheck
import com.example.domain.ClinicValidators
import com.example.domain.PersianDateUtil
import com.example.ui.components.JalaliDateField

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateEditCheckDialog(
    initial: PatientCheck?,
    patients: List<Patient>,
    preselectedPatient: Patient?,
    onDismiss: () -> Unit,
    onSave: (
        patient: Patient,
        sayadiId: String,
        chequeNumber: String,
        bankName: String,
        branchName: String,
        issuerName: String,
        amountToman: Long,
        dueDateLabel: String,
        status: CheckStatus,
        notes: String,
    ) -> Unit,
) {
    val defaultDue = remember {
        PersianDateUtil.addDays(PersianDateUtil.todayJalali(), 30).toShortString()
    }
    var selectedPatient by remember {
        mutableStateOf(
            initial?.let { chk -> patients.firstOrNull { it.id == chk.patientId } }
                ?: preselectedPatient
                ?: patients.firstOrNull()
        )
    }
    var sayadiId by remember { mutableStateOf(initial?.sayadiId.orEmpty()) }
    var chequeNumber by remember { mutableStateOf(initial?.chequeNumber.orEmpty()) }
    var bankName by remember { mutableStateOf(initial?.bankName.orEmpty().ifBlank { "بانک ملت" }) }
    var branchName by remember { mutableStateOf(initial?.branchName.orEmpty()) }
    var issuerName by remember { mutableStateOf(initial?.issuerName.orEmpty().ifBlank { selectedPatient?.fullName.orEmpty() }) }
    var amountText by remember { mutableStateOf(if (initial != null && initial.amountToman > 0) initial.amountToman.toString() else "") }
    var dueDate by remember { mutableStateOf(initial?.dueDateLabel.orEmpty().ifBlank { defaultDue }) }
    var status by remember { mutableStateOf(initial?.safeStatus ?: CheckStatus.HELD) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val quickBanks = listOf("بانک ملت", "بانک ملی ایران", "بانک صادرات", "بانک تجارت", "بانک سامان", "بانک پارسیان", "بانک پاسارگاد", "بانک سپه")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "ثبت چک صیادی بیمار" else "ویرایش مشخصات چک",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (patients.isEmpty()) {
                    Text(
                        text = "ابتدا حداقل یک بیمار در بخش بیماران ثبت کنید.",
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    Text("بیمار مرتبط *", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        patients.take(12).forEach { p ->
                            FilterChip(
                                selected = selectedPatient?.id == p.id,
                                onClick = {
                                    selectedPatient = p
                                    if (issuerName.isBlank()) issuerName = p.fullName
                                },
                                label = { Text(p.fullName) },
                                enabled = initial == null,
                            )
                        }
                    }

                    OutlinedTextField(
                        value = sayadiId,
                        onValueChange = {
                            sayadiId = ClinicValidators.normalizeDigits(it).filter { ch -> ch.isDigit() }.take(16)
                            errorMsg = null
                        },
                        label = { Text("شناسه ۱۶ رقمی صیادی") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("check_sayadi_input"),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = chequeNumber,
                            onValueChange = {
                                chequeNumber = ClinicValidators.normalizeDigits(it).take(30)
                                errorMsg = null
                            },
                            label = { Text("شماره سریال چک *") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("check_number_input"),
                        )
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = {
                                amountText = ClinicValidators.normalizeDigits(it).filter { ch -> ch.isDigit() }.take(10)
                                errorMsg = null
                            },
                            label = { Text("مبلغ (تومان) *") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("check_amount_input"),
                        )
                    }

                    Text("بانک صادرکننده *", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        quickBanks.forEach { bank ->
                            FilterChip(
                                selected = bankName == bank,
                                onClick = { bankName = bank; errorMsg = null },
                                label = { Text(bank) },
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bankName,
                            onValueChange = { bankName = it.take(60); errorMsg = null },
                            label = { Text("نام بانک *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = branchName,
                            onValueChange = { branchName = it.take(60) },
                            label = { Text("شعبه") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f),
                        )
                    }

                    OutlinedTextField(
                        value = issuerName,
                        onValueChange = { issuerName = it.take(80); errorMsg = null },
                        label = { Text("نام صاحب حساب / صادرکننده *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("check_issuer_input"),
                    )

                    JalaliDateField(
                        label = "تاریخ سررسید (شمسی) *",
                        dateShortString = dueDate,
                        onDateSelected = { dueDate = it; errorMsg = null },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "check_due_date_field",
                    )

                    Text("وضعیت فعلی چک", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CheckStatus.entries.forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st.labelFa) },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it.take(500) },
                        label = { Text("بابت / توضیحات قسط درمان") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (errorMsg != null) {
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val patient = selectedPatient ?: return@Button
                    val check = ClinicValidators.validatePatientCheck(
                        sayadiId = sayadiId,
                        chequeNumber = chequeNumber,
                        bankName = bankName,
                        issuerName = issuerName,
                        amountText = amountText,
                        dueDateLabel = dueDate,
                    )
                    if (!check.isValid) {
                        errorMsg = check.errorOrNull
                        return@Button
                    }
                    val amount = ClinicValidators.normalizeDigits(amountText).toLongOrNull() ?: 0L
                    onSave(
                        patient,
                        sayadiId,
                        chequeNumber,
                        bankName,
                        branchName,
                        issuerName,
                        amount,
                        dueDate,
                        status,
                        notes,
                    )
                },
                enabled = selectedPatient != null,
                modifier = Modifier.testTag("save_check_button"),
            ) {
                Text(if (initial == null) "ثبت چک" else "ذخیره تغییرات")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        },
    )
}
