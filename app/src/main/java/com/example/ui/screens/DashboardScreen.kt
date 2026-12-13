package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Appointment
import com.example.data.model.AppointmentStatus
import com.example.data.model.ClinicProfile
import com.example.data.model.Patient
import com.example.data.model.PaymentStatus
import com.example.data.model.Prescription
import com.example.data.model.UiState
import com.example.domain.PersianDateUtil
import com.example.ui.components.AppointmentStatusPill
import com.example.ui.components.ClinicStatCard
import com.example.ui.components.EmptyClinicCard
import com.example.ui.components.PatientAvatar
import com.example.ui.components.formatToman
import com.example.ui.state.OperatorSession
import com.example.ui.theme.ClinicInfo
import com.example.ui.theme.ClinicSuccess
import com.example.ui.theme.ClinicWarning
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun DashboardScreen(
    operatorSession: OperatorSession,
    clinicProfileState: UiState<ClinicProfile?>,
    patientsState: UiState<List<Patient>>,
    appointmentsState: UiState<List<Appointment>>,
    prescriptionsState: UiState<List<Prescription>>,
    onEditProfile: () -> Unit,
    onAddPatient: () -> Unit,
    onAddAppointment: () -> Unit,
    onAddPrescription: () -> Unit,
    onLockScreen: () -> Unit,
    onUpdateAppointmentStatus: (String, AppointmentStatus) -> Unit,
    onOpenAppointmentsTab: () -> Unit,
    onReturnToDoctorAdmin: () -> Unit,
) {
    val todayLabel = remember { PersianDateUtil.todayLongString() }
    val profile = (clinicProfileState as? UiState.Success)?.data
    val patients = (patientsState as? UiState.Success)?.data.orEmpty().filter { !it.archived }
    val appointments = (appointmentsState as? UiState.Success)?.data.orEmpty().filter { !it.archived }
    val prescriptions = (prescriptionsState as? UiState.Success)?.data.orEmpty()

    val activeQueue = appointments.filter {
        it.safeStatus == AppointmentStatus.IN_PROGRESS || it.safeStatus == AppointmentStatus.WAITING
    }
    val settledRevenue = appointments
        .filter { it.safePaymentStatus == PaymentStatus.PAID }
        .sumOf { it.feeToman }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (operatorSession is OperatorSession.StaffDesk) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "میز کار همکار: ${operatorSession.staff.fullName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                            Text(
                                text = "${operatorSession.staff.safeRole.labelFa} • دسترسی محدود مطابق مجوز پزشک",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                        FilledTonalButton(
                            onClick = onReturnToDoctorAdmin,
                            modifier = Modifier.testTag("banner_return_doctor_button"),
                        ) {
                            Text("بازگشت به پزشک")
                        }
                    }
                }
            }
        }

        // 1. Clinic Identity Header Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    Color(0xFF063632),
                                )
                            )
                        )
                        .padding(18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.16f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = "دسترسی پزشک و مدیر",
                                        tint = Color(0xFF6EE7B7),
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = if (operatorSession.isFullAccess) "دسترسی کامل پزشک / مدیر" else "حالت پذیرش",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = onLockScreen,
                                    modifier = Modifier.testTag("dashboard_lock_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "قفل سریع صفحه",
                                        tint = Color.White,
                                    )
                                }
                                if (operatorSession.canManageClinicAdmin) {
                                    IconButton(
                                        onClick = onEditProfile,
                                        modifier = Modifier.testTag("dashboard_edit_profile_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "ویرایش مشخصات مطب",
                                            tint = Color.White,
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = todayLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFA7F3E6),
                        )

                        if (clinicProfileState is UiState.Loading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp,
                            )
                        } else if (profile == null) {
                            Text(
                                text = "مطب خود را راه‌اندازی کنید",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Text(
                                text = "نام مطب، شماره نظام پزشکی و تعرفه ویزیت را ثبت کنید تا در نسخه‌ها و قبض‌ها درج شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.84f),
                            )
                            if (operatorSession.canManageClinicAdmin) {
                                Button(
                                    onClick = onEditProfile,
                                    modifier = Modifier.testTag("setup_clinic_cta_button"),
                                ) {
                                    Text("تکمیل مشخصات مطب")
                                }
                            }
                        } else {
                            Text(
                                text = profile.clinicName,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Text(
                                text = buildString {
                                    append(profile.doctorName)
                                    if (profile.specialty.isNotBlank()) append(" • ${profile.specialty}")
                                    if (profile.medicalLicenseNo.isNotBlank()) append(" • نظام پزشکی: ${profile.medicalLicenseNo}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }
        }

        // 2. Quick Clinical Actions Dock
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickActionTile(
                    label = "بیمار جدید",
                    icon = Icons.Default.PersonAdd,
                    onClick = onAddPatient,
                    tag = "quick_add_patient",
                    modifier = Modifier.weight(1f),
                )
                QuickActionTile(
                    label = "نوبت جدید",
                    icon = Icons.Default.CalendarMonth,
                    onClick = onAddAppointment,
                    tag = "quick_add_appointment",
                    modifier = Modifier.weight(1f),
                )
                QuickActionTile(
                    label = "نسخه جدید",
                    icon = Icons.Default.Medication,
                    onClick = onAddPrescription,
                    tag = "quick_add_prescription",
                    modifier = Modifier.weight(1f),
                )
                QuickActionTile(
                    label = "قفل مطب",
                    icon = Icons.Default.Lock,
                    onClick = onLockScreen,
                    tag = "quick_lock_clinic",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 3. Asymmetric KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ClinicStatCard(
                        title = "صف فعال مطب",
                        value = "${activeQueue.size} نفر",
                        subtitle = "در انتظار و در حال ویزیت",
                        icon = Icons.Default.Schedule,
                        accentColor = ClinicWarning,
                        modifier = Modifier.weight(1f),
                    )
                    ClinicStatCard(
                        title = "پرونده بیماران",
                        value = "${patients.size} پرونده",
                        subtitle = "ثبت‌شده در سیستم",
                        icon = Icons.Default.Groups,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ClinicStatCard(
                        title = "نسخه‌های صادرشده",
                        value = "${prescriptions.size} نسخه",
                        subtitle = "آرشیو دیجیتال",
                        icon = Icons.Default.Medication,
                        accentColor = ClinicInfo,
                        modifier = Modifier.weight(1f),
                    )
                    ClinicStatCard(
                        title = "درآمد تسویه‌شده",
                        value = formatToman(settledRevenue),
                        subtitle = "جمع ویزیت‌های پرداخت‌شده",
                        icon = Icons.Default.AccountBalanceWallet,
                        accentColor = ClinicSuccess,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 4. Live Queue Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "صف ویزیت جاری",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "مشاهده همه",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenAppointmentsTab() }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
        }

        if (appointmentsState is UiState.Loading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (activeQueue.isEmpty()) {
            item {
                EmptyClinicCard(
                    title = "صف ویزیت در حال حاضر خالی است",
                    subtitle = "برای شروع پذیرش، ابتدا بیمار را ثبت کرده و اولین نوبت را ایجاد کنید.",
                    actionLabel = "ثبت نوبت جدید",
                    onAction = onAddAppointment,
                    testTag = "dashboard_empty_add_appointment",
                )
            }
        } else {
            items(activeQueue.take(6), key = { it.id }) { apt ->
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
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = apt.visitReason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = apt.timeSlot,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                                AppointmentStatusPill(status = apt.safeStatus)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (apt.safeStatus == AppointmentStatus.WAITING) {
                                FilledTonalButton(
                                    onClick = {
                                        onUpdateAppointmentStatus(apt.id, AppointmentStatus.IN_PROGRESS)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("start_visit_${apt.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("شروع ویزیت")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    onUpdateAppointmentStatus(apt.id, AppointmentStatus.COMPLETED)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("complete_visit_${apt.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("اتمام ویزیت")
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .testTag(tag)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
