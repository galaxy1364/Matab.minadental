package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.local.PinLockState
import com.example.data.model.AuditActionType
import com.example.data.model.AuditLog
import com.example.data.model.ClinicProfile
import com.example.data.model.ClinicStaff
import com.example.data.model.UiState
import com.example.domain.PersianDateUtil
import com.example.ui.components.formatToman
import com.example.ui.state.OperatorSession
import com.example.ui.theme.ClinicError
import com.example.ui.theme.ClinicErrorContainer
import com.example.ui.theme.ClinicInfo
import com.example.ui.theme.ClinicInfoContainer
import com.example.ui.theme.ClinicOnErrorContainer
import com.example.ui.theme.ClinicSuccess
import com.example.ui.theme.ClinicSuccessContainer
import com.example.ui.theme.ClinicWarning
import com.example.ui.theme.ClinicWarningContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.google.firebase.Timestamp
import java.util.Calendar
import java.util.Locale

@Composable
fun AdminManagementScreen(
    operatorSession: OperatorSession,
    userEmail: String?,
    clinicProfileState: UiState<ClinicProfile?>,
    staffState: UiState<List<ClinicStaff>>,
    auditLogsState: UiState<List<AuditLog>> = UiState.Loading,
    pinLockState: PinLockState,
    biometricAvailable: Boolean = false,
    onEditProfile: () -> Unit,
    onOpenPinSetup: () -> Unit,
    onDisablePin: () -> Unit,
    onLockNow: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit = {},
    onToggleScreenPrivacy: (Boolean) -> Unit,
    onAddStaff: () -> Unit,
    onEditStaff: (ClinicStaff) -> Unit,
    onSwitchToStaffMode: (ClinicStaff) -> Unit,
    onReturnToDoctorAdmin: () -> Unit,
    onToggleStaffActive: (String, Boolean) -> Unit,
    onDeleteStaff: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    val profile = (clinicProfileState as? UiState.Success)?.data
    val staffList = (staffState as? UiState.Success)?.data.orEmpty()
    var showAllAuditLogsDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (operatorSession is OperatorSession.StaffDesk) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "شما در حالت میز کار همکار (${operatorSession.staff.fullName}) هستید",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        Text(
                            text = "تنظیمات کلینیک، مدیریت کادر، گزارش ممیزی و قفل امنیتی فقط برای پزشک و مدیر کلینیک قابل تغییر است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        Button(
                            onClick = onReturnToDoctorAdmin,
                            modifier = Modifier.fillMaxWidth().testTag("admin_return_doctor_button"),
                        ) {
                            Text("بازگشت به دسترسی کامل پزشک / مدیر")
                        }
                    }
                }
            }
        }

        // 1. Clinic & Doctor Admin Profile Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.large,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = "پنل پزشک و مدیر",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "مشخصات مطب و پزشک مدیر",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (operatorSession.canManageClinicAdmin) {
                            IconButton(
                                onClick = onEditProfile,
                                modifier = Modifier.testTag("admin_edit_profile_button"),
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش مشخصات")
                            }
                        }
                    }

                    HorizontalDivider()

                    if (profile == null) {
                        Text(
                            text = "مشخصات مطب هنوز ثبت نشده است.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (operatorSession.canManageClinicAdmin) {
                            Button(onClick = onEditProfile) {
                                Text("ثبت مشخصات مطب")
                            }
                        }
                    } else {
                        ProfileInfoLine("نام مطب", profile.clinicName)
                        ProfileInfoLine("پزشک / مدیر", profile.doctorName)
                        if (profile.specialty.isNotBlank()) ProfileInfoLine("تخصص", profile.specialty)
                        if (profile.medicalLicenseNo.isNotBlank()) ProfileInfoLine("شماره نظام پزشکی", profile.medicalLicenseNo)
                        ProfileInfoLine("تعرفه پیش‌فرض ویزیت", formatToman(profile.defaultVisitFee))
                        if (profile.phone.isNotBlank()) ProfileInfoLine("تلفن", profile.phone)
                        if (profile.address.isNotBlank()) ProfileInfoLine("آدرس", profile.address)
                    }
                }
            }
        }

        // 2. Security Lock & Biometric Card
        if (operatorSession.canManageClinicAdmin) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = "امنیت و قفل صفحه",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "قفل امنیتی و حفاظت از پرونده‌ها",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = if (pinLockState.isLockEnabled) {
                                "قفل ۴ رقمی فعال است. با لمس دکمه قفل، دسترسی به پرونده‌ها تا ورود رمز یا اثر انگشت مسدود می‌شود."
                            } else {
                                "برای جلوگیری از دسترسی ناخواسته هنگام ترک میز کار، رمز ۴ رقمی تنظیم کنید."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = onOpenPinSetup,
                                modifier = Modifier.weight(1f).testTag("configure_pin_button"),
                            ) {
                                Text(if (pinLockState.isLockEnabled) "تغییر رمز ۴ رقمی" else "تنظیم رمز قفل")
                            }
                            if (pinLockState.isLockEnabled) {
                                Button(
                                    onClick = onLockNow,
                                    modifier = Modifier.weight(1f).testTag("admin_lock_now_button"),
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("قفل فوری")
                                }
                            }
                        }
                        if (pinLockState.isLockEnabled) {
                            OutlinedButton(
                                onClick = onDisablePin,
                                modifier = Modifier.fillMaxWidth().testTag("disable_pin_button"),
                            ) {
                                Text("غیرفعال‌سازی قفل ۴ رقمی", color = ClinicError)
                            }
                        }
                        if (biometricAvailable) {
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "ورود بیومتریک پزشک (اثر انگشت / چهره)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = if (pinLockState.isLockEnabled) {
                                            "باز کردن سریع قفل مطب با سنسور بیومتریک دستگاه"
                                        } else {
                                            "ابتدا رمز ۴ رقمی پشتیبان را در بالا فعال کنید"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = pinLockState.biometricUnlockEnabled,
                                    enabled = pinLockState.isLockEnabled,
                                    onCheckedChange = onToggleBiometric,
                                    modifier = Modifier.testTag("biometric_unlock_switch"),
                                )
                            }
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "محافظت از صفحه (منع اسکرین‌شات)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "جلوگیری از تصویربرداری و نمایش در لیست برنامه‌های اخیر",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = pinLockState.screenPrivacyEnabled,
                                onCheckedChange = onToggleScreenPrivacy,
                                modifier = Modifier.testTag("screen_privacy_switch"),
                            )
                        }
                    }
                }
            }

            // 3. Immutable Audit Log Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = "گزارش ممیزی",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Column {
                                    Text(
                                        text = "گزارش ممیزی تغییرناپذیر مطب",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "ثبت خودکار وقایع بدون امکان ویرایش یا حذف",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        HorizontalDivider()

                        when (auditLogsState) {
                            is UiState.Loading -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                }
                            }
                            is UiState.Error -> {
                                Text(
                                    text = auditLogsState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ClinicError,
                                )
                            }
                            is UiState.Success -> {
                                val logs = auditLogsState.data
                                if (logs.isEmpty()) {
                                    Text(
                                        text = "هنوز رویدادی ثبت نشده است. تمامی عملیات ثبت، ویرایش، مالی، بایگانی و امنیتی به صورت خودکار اینجا درج می‌شوند.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    logs.take(6).forEachIndexed { index, entry ->
                                        AuditLogRow(entry = entry)
                                        if (index < logs.take(6).lastIndex) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                        }
                                    }
                                    if (logs.size > 6) {
                                        TextButton(
                                            onClick = { showAllAuditLogsDialog = true },
                                            modifier = Modifier
                                                .align(Alignment.End)
                                                .testTag("view_all_audit_logs_button"),
                                        ) {
                                            Text("مشاهده کامل وقایع (${PersianDateUtil.toPersianDigits(logs.size.toString())})")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Staff & Permissions Roster Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "کادر مطب و سطوح دسترسی (${PersianDateUtil.toPersianDigits(staffList.size.toString())})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    FilledTonalButton(
                        onClick = onAddStaff,
                        modifier = Modifier.testTag("add_staff_button"),
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("همکار جدید")
                    }
                }
            }

            if (staffList.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    ) {
                        Text(
                            text = "هنوز همکار یا منشی ثبت نشده است. پزشک و مدیر می‌توانند سطح دسترسی پذیرش و مالی را برای هر عضو تعریف کرده و دستگاه را در حالت میز کار همکار قرار دهند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                        )
                    }
                }
            } else {
                items(staffList, key = { it.id }) { member ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = member.fullName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = buildString {
                                            append(member.safeRole.labelFa)
                                            if (member.phone.isNotBlank()) append(" • ${member.phone}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = member.active,
                                    onCheckedChange = { onToggleStaffActive(member.id, it) },
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = buildString {
                                        if (member.canEditPatients) append("ویرایش پرونده")
                                        if (member.canEditPatients && member.canManageBilling) append(" • ")
                                        if (member.canManageBilling) append("مدیریت مالی")
                                        if (!member.canEditPatients && !member.canManageBilling) append("فقط مشاهده")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Row {
                                    if (member.active) {
                                        IconButton(
                                            onClick = { onSwitchToStaffMode(member) },
                                            modifier = Modifier.testTag("switch_staff_${member.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.SwitchAccount,
                                                contentDescription = "فعال‌سازی میز کار همکار",
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onEditStaff(member) }) {
                                        Icon(Icons.Default.Edit, contentDescription = "ویرایش همکار")
                                    }
                                    IconButton(onClick = { onDeleteStaff(member.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف همکار", tint = ClinicError)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Account & Sign Out
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.large,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "حساب کاربری متصل",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = userEmail ?: "حساب گوگل احراز هویت شده",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onSignOut,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("خروج امن از حساب")
                    }
                }
            }
        }

        // 6. Version & Build Badge
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "نسخه برنامه: ${com.example.BuildConfig.VERSION_NAME} (بیلد ${com.example.BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "سیستم هوشمند مدیریت مطب و کلینیک • به‌روزرسانی خودکار فعال",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }

    if (showAllAuditLogsDialog) {
        val allLogs = (auditLogsState as? UiState.Success)?.data.orEmpty()
        AlertDialog(
            onDismissRequest = { showAllAuditLogsDialog = false },
            title = { Text("تاریخچه کامل ممیزی مطب") },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(allLogs, key = { it.id }) { entry ->
                        AuditLogRow(entry = entry)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAllAuditLogsDialog = false }) {
                    Text("بستن")
                }
            },
        )
    }
}

@Composable
private fun AuditLogRow(entry: AuditLog) {
    val actionType = entry.safeActionType
    val (bgColor, fgColor) = when (actionType) {
        AuditActionType.CREATE, AuditActionType.RESTORE -> ClinicSuccessContainer to ClinicSuccess
        AuditActionType.UPDATE, AuditActionType.STATUS_CHANGE, AuditActionType.SECURITY -> ClinicInfoContainer to ClinicInfo
        AuditActionType.PAYMENT, AuditActionType.EXPORT, AuditActionType.ARCHIVE -> ClinicWarningContainer to ClinicWarning
        AuditActionType.DELETE -> ClinicErrorContainer to ClinicOnErrorContainer
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = bgColor,
            ) {
                Text(
                    text = actionType.labelFa,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = fgColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Text(
                text = formatAuditTimestamp(entry.createdAt),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = entry.summary,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
        )
        Text(
            text = "عامل: ${entry.actorName} (${entry.actorRole})",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun formatAuditTimestamp(createdAt: Timestamp?): String {
    val date = createdAt?.toDate() ?: return "در حال ثبت..."
    val cal = Calendar.getInstance().apply { time = date }
    val jalaliShort = PersianDateUtil.todayJalali(cal).toPersianShortString()
    val hh = PersianDateUtil.toPersianDigits(String.format(Locale.US, "%02d", cal.get(Calendar.HOUR_OF_DAY)))
    val mm = PersianDateUtil.toPersianDigits(String.format(Locale.US, "%02d", cal.get(Calendar.MINUTE)))
    return "$jalaliShort • $hh:$mm"
}

@Composable
private fun ProfileInfoLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
