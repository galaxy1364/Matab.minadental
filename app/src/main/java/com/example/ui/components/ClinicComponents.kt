package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PinVerifyResult
import com.example.data.model.AppointmentStatus
import com.example.data.model.PaymentStatus
import com.example.domain.ClinicValidators
import com.example.domain.PersianDateUtil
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
import kotlinx.coroutines.delay

fun formatToman(amount: Long): String =
    ClinicValidators.formatTomanPersian(amount)

@Composable
fun ClinicStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.08f),
                            MaterialTheme.colorScheme.surface,
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun AppointmentStatusPill(status: AppointmentStatus) {
    val (bg, fg) = when (status) {
        AppointmentStatus.WAITING -> ClinicWarningContainer to Color(0xFF92400E)
        AppointmentStatus.IN_PROGRESS -> ClinicInfoContainer to ClinicInfo
        AppointmentStatus.COMPLETED -> ClinicSuccessContainer to ClinicSuccess
        AppointmentStatus.CANCELLED -> ClinicErrorContainer to ClinicOnErrorContainer
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
    ) {
        Text(
            text = status.labelFa,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun PaymentStatusPill(status: PaymentStatus) {
    val (bg, fg) = when (status) {
        PaymentStatus.PAID -> ClinicSuccessContainer to ClinicSuccess
        PaymentStatus.INSURANCE -> ClinicInfoContainer to ClinicInfo
        PaymentStatus.UNPAID -> ClinicWarningContainer to ClinicWarning
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
    ) {
        Text(
            text = status.labelFa,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun VitalBadge(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
fun PatientAvatar(name: String, modifier: Modifier = Modifier) {
    val initial = name.trim().firstOrNull()?.toString() ?: "ب"
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.secondary,
                    )
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

@Composable
fun EmptyClinicCard(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    testTag: String = "empty_state_action",
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_clinic_empty),
                contentDescription = title,
                modifier = Modifier
                    .size(132.dp)
                    .clip(RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Crop,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Button(
                    onClick = onAction,
                    modifier = Modifier.testTag(testTag),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun PinLockOverlay(
    clinicName: String,
    lockoutUntilEpochMillis: Long = 0L,
    showBiometricButton: Boolean = false,
    onBiometricUnlock: () -> Unit = {},
    onVerifyPin: (String, (PinVerifyResult) -> Unit) -> Unit,
    onSignOutRequested: () -> Unit,
) {
    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var remainingLockSeconds by remember { mutableLongStateOf(0L) }

    LaunchedEffect(lockoutUntilEpochMillis) {
        if (lockoutUntilEpochMillis > System.currentTimeMillis()) {
            while (true) {
                val left = ((lockoutUntilEpochMillis - System.currentTimeMillis() + 999L) / 1000L)
                if (left <= 0L) {
                    remainingLockSeconds = 0L
                    break
                }
                remainingLockSeconds = left
                delay(1000L)
            }
        } else {
            remainingLockSeconds = 0L
        }
    }

    val isLockedOut = remainingLockSeconds > 0L

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary,
                        Color(0xFF062C29),
                    )
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 380.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "قفل امنیتی مطب",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp),
                )
            }
            Text(
                text = clinicName.ifBlank { "قفل امنیتی مطب" },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (isLockedOut) {
                    "تعداد تلاش ناموفق بیش از حد مجاز است. لطفاً ${PersianDateUtil.toPersianDigits(remainingLockSeconds.toString())} ثانیه صبر کنید."
                } else {
                    "برای دسترسی به پرونده بیماران رمز ۴ رقمی را وارد کنید"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (isLockedOut) Color(0xFFFCA5A5) else Color.White.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(4) { index ->
                    val filled = index < enteredPin.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(
                                if (filled) Color(0xFF5FD4C2) else Color.White.copy(alpha = 0.28f)
                            )
                    )
                }
            }

            AnimatedVisibility(visible = errorMessage != null && !isLockedOut) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFFCA5A5),
                    textAlign = TextAlign.Center,
                )
            }

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("C", "0", "DEL"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        row.forEach { key ->
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = if (isLockedOut) 0.05f else 0.12f),
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(CircleShape)
                                    .testTag("pin_key_$key")
                                    .clickable(enabled = !isLockedOut) {
                                        errorMessage = null
                                        when (key) {
                                            "C" -> enteredPin = ""
                                            "DEL" -> if (enteredPin.isNotEmpty()) {
                                                enteredPin = enteredPin.dropLast(1)
                                            }
                                            else -> {
                                                if (enteredPin.length < 4) {
                                                    val next = enteredPin + key
                                                    enteredPin = next
                                                    if (next.length == 4) {
                                                        onVerifyPin(next) { result ->
                                                            when (result) {
                                                                PinVerifyResult.Success -> Unit
                                                                is PinVerifyResult.WrongPin -> {
                                                                    errorMessage = "رمز نادرست (${PersianDateUtil.toPersianDigits(result.remainingAttemptsBeforeLockout.toString())} تلاش باقی‌مانده)"
                                                                    enteredPin = ""
                                                                }
                                                                is PinVerifyResult.LockedOut -> {
                                                                    remainingLockSeconds = result.remainingSeconds
                                                                    enteredPin = ""
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    when (key) {
                                        "DEL" -> Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = "پاک کردن",
                                            tint = Color.White,
                                        )
                                        "C" -> Text(
                                            text = "پاک",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White.copy(alpha = 0.85f),
                                        )
                                        else -> Text(
                                            text = key,
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily
                                            ),
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showBiometricButton && !isLockedOut) {
                OutlinedButton(
                    onClick = onBiometricUnlock,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier.testTag("pin_biometric_unlock_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = "باز کردن با اثر انگشت یا چهره",
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("باز کردن با اثر انگشت / چهره")
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            TextButton(
                onClick = onSignOutRequested,
                modifier = Modifier.testTag("pin_sign_out_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.MedicalServices,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "خروج از حساب گوگل",
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }
    }
}
