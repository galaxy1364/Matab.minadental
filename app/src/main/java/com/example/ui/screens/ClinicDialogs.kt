package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.PinVerifyResult
import com.example.data.model.BloodType
import com.example.data.model.ClinicProfile
import com.example.data.model.ClinicStaff
import com.example.data.model.Gender
import com.example.data.model.InsuranceType
import com.example.data.model.Patient
import com.example.data.model.PaymentStatus
import com.example.data.model.StaffRole
import com.example.domain.ClinicValidators
import com.example.domain.PersianDateUtil
import com.example.ui.components.JalaliDateField

@Composable
fun ClinicProfileDialog(
    initial: ClinicProfile?,
    defaultDoctorName: String,
    onDismiss: () -> Unit,
    onSave: (
        clinicName: String,
        doctorName: String,
        specialty: String,
        medicalLicenseNo: String,
        phone: String,
        address: String,
        defaultVisitFee: Long,
    ) -> Unit,
) {
    var clinicName by remember { mutableStateOf(initial?.clinicName.orEmpty().ifBlank { "مطب تخصصی سلامت" }) }
    var doctorName by remember { mutableStateOf(initial?.doctorName.orEmpty().ifBlank { defaultDoctorName }) }
    var specialty by remember { mutableStateOf(initial?.specialty.orEmpty()) }
    var licenseNo by remember { mutableStateOf(initial?.medicalLicenseNo.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var address by remember { mutableStateOf(initial?.address.orEmpty()) }
    var feeText by remember { mutableStateOf((initial?.defaultVisitFee ?: 350000L).toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "راه‌اندازی مطب و پروفایل پزشک" else "ویرایش مشخصات مطب",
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
                OutlinedTextField(
                    value = clinicName,
                    onValueChange = { clinicName = it; errorMsg = null },
                    label = { Text("نام مطب یا کلینیک *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("clinic_name_input"),
                )
                OutlinedTextField(
                    value = doctorName,
                    onValueChange = { doctorName = it; errorMsg = null },
                    label = { Text("نام پزشک / مدیر مسئول *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("doctor_name_input"),
                )
                OutlinedTextField(
                    value = specialty,
                    onValueChange = { specialty = it },
                    label = { Text("تخصص پزشکی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = licenseNo,
                    onValueChange = { licenseNo = it },
                    label = { Text("شماره نظام پزشکی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it.filter { ch -> ch.isDigit() }; errorMsg = null },
                    label = { Text("تعرفه ویزیت پیش‌فرض (تومان)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("تلفن تماس مطب") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("آدرس مطب") },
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
        },
        confirmButton = {
            Button(
                onClick = {
                    val check = ClinicValidators.validateClinicProfile(clinicName, doctorName, feeText)
                    if (!check.isValid) {
                        errorMsg = check.errorOrNull
                        return@Button
                    }
                    val fee = ClinicValidators.normalizeDigits(feeText).toLongOrNull() ?: 350000L
                    onSave(clinicName, doctorName, specialty, licenseNo, phone, address, fee)
                },
                modifier = Modifier.testTag("save_clinic_profile_button"),
            ) {
                Text("ذخیره مشخصات")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditPatientDialog(
    initial: Patient?,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        nationalCode: String,
        phone: String,
        age: Long,
        gender: Gender,
        bloodType: BloodType,
        insuranceType: InsuranceType,
        allergies: String,
        chronicConditions: String,
        notes: String,
    ) -> Unit,
) {
    var fullName by remember { mutableStateOf(initial?.fullName.orEmpty()) }
    var nationalCode by remember { mutableStateOf(initial?.nationalCode.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var ageText by remember { mutableStateOf(if (initial != null && initial.age > 0) initial.age.toString() else "") }
    var gender by remember { mutableStateOf(initial?.safeGender ?: Gender.MALE) }
    var bloodType by remember { mutableStateOf(initial?.safeBloodType ?: BloodType.UNKNOWN) }
    var insuranceType by remember { mutableStateOf(initial?.safeInsuranceType ?: InsuranceType.NONE) }
    var allergies by remember { mutableStateOf(initial?.allergies.orEmpty()) }
    var chronic by remember { mutableStateOf(initial?.chronicConditions.orEmpty()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "ثبت پرونده بیمار جدید" else "ویرایش پرونده بیمار",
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
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; errorMsg = null },
                    label = { Text("نام و نام خانوادگی *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("patient_name_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter { ch -> ch.isDigit() }.take(3); errorMsg = null },
                        label = { Text("سن *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("patient_age_input"),
                    )
                    OutlinedTextField(
                        value = nationalCode,
                        onValueChange = { nationalCode = it.take(10); errorMsg = null },
                        label = { Text("کد ملی (۱۰ رقم)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1.4f).testTag("patient_national_code_input"),
                    )
                }
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(15); errorMsg = null },
                    label = { Text("شماره تماس") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("جنسیت", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Gender.entries.forEach { g ->
                        FilterChip(
                            selected = gender == g,
                            onClick = { gender = g },
                            label = { Text(g.labelFa) },
                        )
                    }
                }
                Text("گروه خونی", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BloodType.entries.forEach { bt ->
                        FilterChip(
                            selected = bloodType == bt,
                            onClick = { bloodType = bt },
                            label = { Text(bt.label) },
                        )
                    }
                }
                Text("بیمه پایه / تکمیلی", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    InsuranceType.entries.forEach { ins ->
                        FilterChip(
                            selected = insuranceType == ins,
                            onClick = { insuranceType = ins },
                            label = { Text(ins.labelFa) },
                        )
                    }
                }
                OutlinedTextField(
                    value = allergies,
                    onValueChange = { allergies = it.take(300) },
                    label = { Text("حساسیت‌های دارویی / غذایی") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = chronic,
                    onValueChange = { chronic = it.take(300) },
                    label = { Text("بیماری‌های زمینه‌ای") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(500) },
                    label = { Text("یادداشت بالینی پزشک") },
                    maxLines = 3,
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
        },
        confirmButton = {
            Button(
                onClick = {
                    val check = ClinicValidators.validatePatient(fullName, nationalCode, phone, ageText)
                    if (!check.isValid) {
                        errorMsg = check.errorOrNull
                        return@Button
                    }
                    val age = (ClinicValidators.normalizeDigits(ageText).toLongOrNull() ?: 30L).coerceIn(0L, 130L)
                    onSave(
                        fullName,
                        ClinicValidators.normalizeDigits(nationalCode),
                        ClinicValidators.normalizeDigits(phone),
                        age,
                        gender,
                        bloodType,
                        insuranceType,
                        allergies,
                        chronic,
                        notes,
                    )
                },
                modifier = Modifier.testTag("save_patient_button"),
            ) {
                Text("ذخیره پرونده")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateAppointmentDialog(
    patients: List<Patient>,
    preselectedPatient: Patient?,
    defaultFee: Long,
    onDismiss: () -> Unit,
    onSave: (
        patient: Patient,
        visitReason: String,
        dateLabel: String,
        timeSlot: String,
        feeToman: Long,
        insuranceShareToman: Long,
        paymentStatus: PaymentStatus,
        doctorNotes: String,
    ) -> Unit,
) {
    val today = remember { PersianDateUtil.todayShortString() }
    var selectedPatient by remember { mutableStateOf(preselectedPatient ?: patients.firstOrNull()) }
    var visitReason by remember { mutableStateOf("") }
    var dateLabel by remember { mutableStateOf(today) }
    var timeSlot by remember { mutableStateOf("10:30") }
    var feeText by remember { mutableStateOf(defaultFee.toString()) }
    var insuranceShareText by remember { mutableStateOf("0") }
    var paymentStatus by remember { mutableStateOf(PaymentStatus.UNPAID) }
    var notes by remember { mutableStateOf("") }

    val quickSlots = listOf("09:00", "09:30", "10:00", "10:30", "11:00", "16:30", "17:00", "18:00")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت نوبت جدید", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (patients.isEmpty()) {
                    Text(
                        text = "ابتدا باید حداقل یک بیمار در بخش بیماران ثبت کنید.",
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    Text("انتخاب بیمار *", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        patients.take(12).forEach { p ->
                            FilterChip(
                                selected = selectedPatient?.id == p.id,
                                onClick = { selectedPatient = p },
                                label = { Text(p.fullName) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = visitReason,
                        onValueChange = { visitReason = it.take(200) },
                        label = { Text("علت مراجعه / شکایت اصلی *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("appointment_reason_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        JalaliDateField(
                            label = "تاریخ (شمسی) *",
                            dateShortString = dateLabel,
                            onDateSelected = { dateLabel = it },
                            modifier = Modifier.weight(1.25f),
                            testTag = "appointment_date_field",
                        )
                        OutlinedTextField(
                            value = timeSlot,
                            onValueChange = { timeSlot = it.take(20) },
                            label = { Text("ساعت *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        quickSlots.forEach { slot ->
                            FilterChip(
                                selected = timeSlot == slot,
                                onClick = { timeSlot = slot },
                                label = { Text(slot) },
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = feeText,
                            onValueChange = { feeText = ClinicValidators.normalizeDigits(it).filter { ch -> ch.isDigit() } },
                            label = { Text("سهم بیمار (تومان)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = insuranceShareText,
                            onValueChange = { insuranceShareText = ClinicValidators.normalizeDigits(it).filter { ch -> ch.isDigit() } },
                            label = { Text("سهم بیمه (تومان)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text("وضعیت پرداخت", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentStatus.entries.forEach { ps ->
                            FilterChip(
                                selected = paymentStatus == ps,
                                onClick = { paymentStatus = ps },
                                label = { Text(ps.labelFa) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it.take(500) },
                        label = { Text("توضیحات پذیرش یا پزشک") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val patient = selectedPatient ?: return@Button
                    onSave(
                        patient,
                        visitReason,
                        dateLabel,
                        timeSlot,
                        feeText.toLongOrNull() ?: defaultFee,
                        insuranceShareText.toLongOrNull() ?: 0L,
                        paymentStatus,
                        notes,
                    )
                },
                enabled = selectedPatient != null && visitReason.trim().isNotEmpty() && dateLabel.trim().length >= 4,
                modifier = Modifier.testTag("save_appointment_button"),
            ) {
                Text("ثبت نوبت")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatePrescriptionDialog(
    patients: List<Patient>,
    preselectedPatient: Patient?,
    onDismiss: () -> Unit,
    onSave: (
        patient: Patient,
        diagnosis: String,
        bloodPressure: String,
        heartRate: Long,
        temperatureC: String,
        medications: List<String>,
        instructions: String,
        visitDateLabel: String,
    ) -> Unit,
) {
    val today = remember { PersianDateUtil.todayShortString() }
    var selectedPatient by remember { mutableStateOf(preselectedPatient ?: patients.firstOrNull()) }
    var diagnosis by remember { mutableStateOf("") }
    var bp by remember { mutableStateOf("120/80") }
    var hrText by remember { mutableStateOf("74") }
    var temp by remember { mutableStateOf("36.8") }
    var newMedText by remember { mutableStateOf("") }
    val medList = remember { mutableStateListOf<String>() }
    var instructions by remember { mutableStateOf("") }
    var visitDate by remember { mutableStateOf(today) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("صدور نسخه پزشکی جدید", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (patients.isEmpty()) {
                    Text(
                        text = "ابتدا بیمار را در بخش بیماران ثبت کنید.",
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    Text("بیمار *", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        patients.take(12).forEach { p ->
                            FilterChip(
                                selected = selectedPatient?.id == p.id,
                                onClick = { selectedPatient = p },
                                label = { Text(p.fullName) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = diagnosis,
                        onValueChange = { diagnosis = it.take(200) },
                        label = { Text("تشخیص بالینی *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("rx_diagnosis_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = bp,
                            onValueChange = { bp = it.take(20) },
                            label = { Text("فشار خون") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = hrText,
                            onValueChange = { hrText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("ضربان") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.8f),
                        )
                        OutlinedTextField(
                            value = temp,
                            onValueChange = { temp = it.take(10) },
                            label = { Text("دما °C") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f),
                        )
                    }
                    Text("اقلام دارویی *", style = MaterialTheme.typography.labelMedium)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedTextField(
                            value = newMedText,
                            onValueChange = { newMedText = it.take(150) },
                            label = { Text("نام دارو، دوز و دستور مصرف") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("rx_med_input"),
                        )
                        IconButton(
                            onClick = {
                                val clean = newMedText.trim()
                                if (clean.isNotEmpty() && medList.size < 20) {
                                    medList.add(clean)
                                    newMedText = ""
                                }
                            },
                            modifier = Modifier.testTag("rx_add_med_button"),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "افزودن دارو")
                        }
                    }
                    medList.forEachIndexed { idx, med ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${idx + 1}. $med",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { medList.removeAt(idx) },
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "حذف دارو")
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = instructions,
                        onValueChange = { instructions = it.take(500) },
                        label = { Text("توصیه‌های مراقبتی و پیگیری") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    JalaliDateField(
                        label = "تاریخ ویزیت (شمسی) *",
                        dateShortString = visitDate,
                        onDateSelected = { visitDate = it },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "rx_date_field",
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val patient = selectedPatient ?: return@Button
                    val finalMeds = buildList {
                        addAll(medList)
                        val pending = newMedText.trim()
                        if (pending.isNotEmpty()) add(pending)
                    }
                    if (finalMeds.isEmpty()) return@Button
                    onSave(
                        patient,
                        diagnosis,
                        bp,
                        (hrText.toLongOrNull() ?: 72L).coerceIn(0L, 300L),
                        temp,
                        finalMeds,
                        instructions,
                        visitDate,
                    )
                },
                enabled = selectedPatient != null &&
                    diagnosis.trim().isNotEmpty() &&
                    (medList.isNotEmpty() || newMedText.trim().isNotEmpty()),
                modifier = Modifier.testTag("save_prescription_button"),
            ) {
                Text("ثبت نسخه")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StaffMemberDialog(
    initial: ClinicStaff?,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        roleTitle: StaffRole,
        phone: String,
        canEditPatients: Boolean,
        canManageBilling: Boolean,
        active: Boolean,
    ) -> Unit,
) {
    var fullName by remember { mutableStateOf(initial?.fullName.orEmpty()) }
    var role by remember { mutableStateOf(initial?.safeRole ?: StaffRole.RECEPTIONIST) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var canEditPatients by remember { mutableStateOf(initial?.canEditPatients ?: true) }
    var canManageBilling by remember { mutableStateOf(initial?.canManageBilling ?: false) }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "افزودن همکار مطب" else "ویرایش دسترسی همکار") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it.take(80) },
                    label = { Text("نام و نام خانوادگی *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("staff_name_input"),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(30) },
                    label = { Text("شماره تماس") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("سمت سازمانی", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StaffRole.entries.forEach { sr ->
                        FilterChip(
                            selected = role == sr,
                            onClick = { role = sr },
                            label = { Text(sr.labelFa) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("دسترسی ویرایش پرونده بیماران", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = canEditPatients, onCheckedChange = { canEditPatients = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("دسترسی مدیریت مالی و صندوق", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = canManageBilling, onCheckedChange = { canManageBilling = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("وضعیت دسترسی فعال", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(fullName, role, phone, canEditPatients, canManageBilling, active) },
                enabled = fullName.trim().length >= 2,
                modifier = Modifier.testTag("save_staff_button"),
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        },
    )
}

@Composable
fun PinSetupDialog(
    onDismiss: () -> Unit,
    onSavePin: (String) -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    val valid = pin.length == 4 && pin.all { it.isDigit() } && pin == confirmPin

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تنظیم قفل امنیتی ۴ رقمی") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "با تنظیم رمز ۴ رقمی، می‌توانید بین ویزیت‌ها صفحه را قفل کرده و همچنین بازگشت از حالت میز کار همکار به دسترسی پزشک و مدیر را محافظت کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("رمز ۴ رقمی جدید") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth().testTag("pin_setup_input"),
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { confirmPin = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("تکرار رمز ۴ رقمی") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth().testTag("pin_confirm_input"),
                )
                if (confirmPin.length == 4 && pin != confirmPin) {
                    Text(
                        text = "رمز و تکرار آن یکسان نیستند.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSavePin(pin) },
                enabled = valid,
                modifier = Modifier.testTag("save_pin_button"),
            ) {
                Text("فعال‌سازی قفل", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        },
    )
}

@Composable
fun ElevateToDoctorDialog(
    onDismiss: () -> Unit,
    onVerifyPin: (String, (PinVerifyResult) -> Unit) -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("بازگشت به دسترسی پزشک و مدیر") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "برای خروج از حالت میز کار همکار و فعال‌سازی دسترسی کامل پزشک و مدیر، رمز ۴ رقمی مطب را وارد کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = ClinicValidators.normalizeDigits(it).filter { ch -> ch.isDigit() }.take(4)
                        error = null
                    },
                    label = { Text("رمز ۴ رقمی مطب") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth().testTag("elevate_pin_input"),
                )
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onVerifyPin(pin) { result ->
                        when (result) {
                            PinVerifyResult.Success -> Unit
                            is PinVerifyResult.WrongPin -> {
                                error = "رمز نادرست (${PersianDateUtil.toPersianDigits(result.remainingAttemptsBeforeLockout.toString())} تلاش باقی‌مانده)."
                                pin = ""
                            }
                            is PinVerifyResult.LockedOut -> {
                                error = "ورود رمز به مدت ${PersianDateUtil.toPersianDigits(result.remainingSeconds.toString())} ثانیه محدود شد."
                                pin = ""
                            }
                        }
                    }
                },
                enabled = pin.length == 4,
                modifier = Modifier.testTag("confirm_elevate_button"),
            ) {
                Text("تایید و ارتقای دسترسی")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        },
    )
}
