package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.Appointment
import com.example.data.model.InsuranceType
import com.example.data.model.Patient
import com.example.data.model.PatientCheck
import com.example.data.model.Prescription
import com.example.data.model.UiState
import com.example.domain.ClinicValidators
import com.example.domain.PersianDateUtil
import com.example.ui.components.EmptyClinicCard
import com.example.ui.components.PatientAvatar
import com.example.ui.theme.ClinicErrorContainer
import com.example.ui.theme.ClinicOnErrorContainer
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PatientsScreen(
    patientsState: UiState<List<Patient>>,
    appointments: List<Appointment>,
    prescriptions: List<Prescription>,
    checks: List<PatientCheck> = emptyList(),
    onAddPatient: () -> Unit,
    onEditPatient: (Patient) -> Unit,
    onArchivePatient: (Patient) -> Unit = {},
    onRestorePatient: (Patient) -> Unit = {},
    onDeletePatient: (String) -> Unit,
    onBookAppointmentForPatient: (Patient) -> Unit,
    onWritePrescriptionForPatient: (Patient) -> Unit,
    onAddCheckForPatient: (Patient) -> Unit = {},
) {
    var searchQuery by remember { mutableStateOf("") }
    var allergyOnly by remember { mutableStateOf(false) }
    var showArchived by remember { mutableStateOf(false) }
    var selectedPatientId by remember { mutableStateOf<String?>(null) }

    val allPatients = (patientsState as? UiState.Success)?.data.orEmpty()
    val activeCount = allPatients.count { !it.archived }
    val archivedCount = allPatients.count { it.archived }
    val selectedPatient = allPatients.firstOrNull { it.id == selectedPatientId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("جستجو بر اساس نام، کد ملی یا تلفن...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "جستجو") },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "پاک کردن جستجو")
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("patients_search_input"),
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                selected = !showArchived && !allergyOnly,
                onClick = {
                    showArchived = false
                    allergyOnly = false
                },
                label = { Text("همه بیماران (${PersianDateUtil.toPersianDigits(activeCount.toString())})") },
                modifier = Modifier.testTag("patients_filter_all"),
            )
            FilterChip(
                selected = !showArchived && allergyOnly,
                onClick = {
                    showArchived = false
                    allergyOnly = true
                },
                label = { Text("دارای حساسیت دارویی") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                modifier = Modifier.testTag("patients_filter_allergy"),
            )
            FilterChip(
                selected = showArchived,
                onClick = {
                    showArchived = true
                    allergyOnly = false
                },
                label = { Text("بایگانی (${PersianDateUtil.toPersianDigits(archivedCount.toString())})") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Archive,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                modifier = Modifier.testTag("patients_filter_archived"),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val isTwoPane = maxWidth >= 700.dp

            when (patientsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    EmptyClinicCard(
                        title = "خطا در بارگذاری پرونده بیماران",
                        subtitle = patientsState.message,
                    )
                }
                is UiState.Success -> {
                    val query = searchQuery.trim()
                    val filtered = patientsState.data.filter { p ->
                        val matchesArchive = if (showArchived) p.archived else !p.archived
                        val matchesQuery = query.isEmpty() ||
                            ClinicValidators.matchesPersianQuery(p.fullName, query) ||
                            ClinicValidators.matchesPersianQuery(p.nationalCode, query) ||
                            ClinicValidators.matchesPersianQuery(p.phone, query)
                        val matchesAllergy = !allergyOnly || p.allergies.isNotBlank()
                        matchesArchive && matchesQuery && matchesAllergy
                    }

                    if (isTwoPane) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(0.46f)
                                    .fillMaxHeight(),
                            ) {
                                PatientsListPane(
                                    filtered = filtered,
                                    isArchiveView = showArchived,
                                    selectedPatientId = selectedPatientId,
                                    highlightSelection = true,
                                    onSelectPatient = { selectedPatientId = it.id },
                                    onAddPatient = onAddPatient,
                                )
                            }
                            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Surface(
                                modifier = Modifier
                                    .weight(0.54f)
                                    .fillMaxHeight()
                                    .padding(bottom = 16.dp),
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                val dossierPatient = selectedPatient
                                if (dossierPatient != null) {
                                    PatientDossierContent(
                                        patient = dossierPatient,
                                        patientAppointments = appointments.filter { it.patientId == dossierPatient.id },
                                        patientPrescriptions = prescriptions.filter { it.patientId == dossierPatient.id },
                                        patientChecks = checks.filter { it.patientId == dossierPatient.id },
                                        showCloseButton = true,
                                        onClose = { selectedPatientId = null },
                                        onEditPatient = onEditPatient,
                                        onBookAppointmentForPatient = onBookAppointmentForPatient,
                                        onWritePrescriptionForPatient = onWritePrescriptionForPatient,
                                        onAddCheckForPatient = onAddCheckForPatient,
                                        onArchivePatient = {
                                            selectedPatientId = null
                                            onArchivePatient(it)
                                        },
                                        onRestorePatient = {
                                            selectedPatientId = null
                                            onRestorePatient(it)
                                        },
                                        onDeletePatient = { id ->
                                            selectedPatientId = null
                                            onDeletePatient(id)
                                        },
                                        modifier = Modifier.verticalScroll(rememberScrollState()),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.FolderShared,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(44.dp),
                                            )
                                            Text(
                                                text = "جزئیات پرونده بیمار",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = "یک بیمار را از ستون کناری انتخاب کنید تا سوابق بالینی، نسخه‌ها و چک‌های صیادی او در این پنل نمایش داده شود.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        PatientsListPane(
                            filtered = filtered,
                            isArchiveView = showArchived,
                            selectedPatientId = selectedPatientId,
                            highlightSelection = false,
                            onSelectPatient = { selectedPatientId = it.id },
                            onAddPatient = onAddPatient,
                        )
                    }
                }
            }

            if (!isTwoPane) {
                val dossierPatient = selectedPatient
                if (dossierPatient != null) {
                    ModalBottomSheet(onDismissRequest = { selectedPatientId = null }) {
                        PatientDossierContent(
                            patient = dossierPatient,
                            patientAppointments = appointments.filter { it.patientId == dossierPatient.id },
                            patientPrescriptions = prescriptions.filter { it.patientId == dossierPatient.id },
                            patientChecks = checks.filter { it.patientId == dossierPatient.id },
                            showCloseButton = false,
                            onClose = { selectedPatientId = null },
                            onEditPatient = {
                                selectedPatientId = null
                                onEditPatient(it)
                            },
                            onBookAppointmentForPatient = {
                                selectedPatientId = null
                                onBookAppointmentForPatient(it)
                            },
                            onWritePrescriptionForPatient = {
                                selectedPatientId = null
                                onWritePrescriptionForPatient(it)
                            },
                            onAddCheckForPatient = {
                                selectedPatientId = null
                                onAddCheckForPatient(it)
                            },
                            onArchivePatient = {
                                selectedPatientId = null
                                onArchivePatient(it)
                            },
                            onRestorePatient = {
                                selectedPatientId = null
                                onRestorePatient(it)
                            },
                            onDeletePatient = { id ->
                                selectedPatientId = null
                                onDeletePatient(id)
                            },
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PatientsListPane(
    filtered: List<Patient>,
    isArchiveView: Boolean,
    selectedPatientId: String?,
    highlightSelection: Boolean,
    onSelectPatient: (Patient) -> Unit,
    onAddPatient: () -> Unit,
) {
    if (filtered.isEmpty()) {
        EmptyClinicCard(
            title = if (isArchiveView) "پرونده‌ای در بایگانی نیست" else "بیماری با این مشخصات یافت نشد",
            subtitle = if (isArchiveView) {
                "پرونده‌هایی که از بخش جزئیات بیمار بایگانی می‌شوند در اینجا قابل مشاهده و بازگردانی هستند."
            } else {
                "با ثبت پرونده الکترونیک، سوابق بالینی، حساسیت‌ها و نسخه‌های بیمار همیشه در دسترس است."
            },
            actionLabel = if (isArchiveView) null else "ثبت بیمار جدید",
            onAction = if (isArchiveView) null else onAddPatient,
            testTag = "patients_empty_add_button",
        )
    } else {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(filtered, key = { it.id }) { patient ->
                val isSelected = highlightSelection && selectedPatientId == patient.id
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("patient_card_${patient.id}")
                        .clickable { onSelectPatient(patient) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PatientAvatar(name = patient.fullName)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = patient.fullName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = buildString {
                                    append("${PersianDateUtil.toPersianDigits(patient.age.toString())} ساله • ${patient.safeGender.labelFa}")
                                    if (patient.safeInsuranceType != InsuranceType.NONE) {
                                        append(" • ${patient.safeInsuranceType.labelFa}")
                                    }
                                    if (patient.nationalCode.isNotBlank()) {
                                        append(" • کدملی: ${patient.nationalCode}")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (patient.allergies.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = ClinicErrorContainer,
                                ) {
                                    Text(
                                        text = "حساسیت: ${patient.allergies}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ClinicOnErrorContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = patient.safeBloodType.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
