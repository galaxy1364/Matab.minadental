package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CheckStatus
import com.example.data.model.PatientCheck
import com.example.data.model.UiState
import com.example.domain.ClinicValidators
import com.example.domain.PersianDateUtil
import com.example.ui.components.ClinicStatCard
import com.example.ui.components.EmptyClinicCard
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

@Composable
fun CheckStatusPill(status: CheckStatus) {
    val (bg, fg) = when (status) {
        CheckStatus.HELD -> ClinicWarningContainer to Color(0xFF92400E)
        CheckStatus.DEPOSITED -> ClinicInfoContainer to ClinicInfo
        CheckStatus.CLEARED -> ClinicSuccessContainer to ClinicSuccess
        CheckStatus.BOUNCED -> ClinicErrorContainer to ClinicOnErrorContainer
        CheckStatus.RETURNED -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatientChecksTab(
    operatorSession: OperatorSession,
    checksState: UiState<List<PatientCheck>>,
    onAddCheck: () -> Unit,
    onEditCheck: (PatientCheck) -> Unit,
    onUpdateCheckStatus: (String, CheckStatus) -> Unit,
    onDeleteCheck: (String) -> Unit,
) {
    var selectedStatus by remember { mutableStateOf<CheckStatus?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val today = remember { PersianDateUtil.todayJalali() }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("جستجو با نام بیمار، شناسه صیادی، شماره چک یا بانک...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "جستجوی چک") },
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
                .testTag("checks_search_input"),
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = selectedStatus == null,
                onClick = { selectedStatus = null },
                label = { Text("همه چک‌ها") },
            )
            CheckStatus.entries.forEach { st ->
                FilterChip(
                    selected = selectedStatus == st,
                    onClick = { selectedStatus = st },
                    label = { Text(st.labelFa) },
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        when (checksState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                EmptyClinicCard(
                    title = "خطا در دریافت لیست چک‌ها",
                    subtitle = checksState.message,
                )
            }
            is UiState.Success -> {
                val allChecks = checksState.data
                val pendingChecksTotal = allChecks
                    .filter { it.safeStatus == CheckStatus.HELD || it.safeStatus == CheckStatus.DEPOSITED }
                    .sumOf { it.amountToman }
                val attentionCount = allChecks.count { chk ->
                    val parsedDue = PersianDateUtil.parseJalaliDate(chk.dueDateLabel)
                    val isNearOrOverdue = parsedDue != null &&
                        (chk.safeStatus == CheckStatus.HELD || chk.safeStatus == CheckStatus.DEPOSITED) &&
                        PersianDateUtil.daysBetween(today, parsedDue) <= 3L
                    chk.safeStatus == CheckStatus.BOUNCED || isNearOrOverdue
                }

                val filtered = allChecks.filter { chk ->
                    val statusMatches = selectedStatus == null || chk.safeStatus == selectedStatus
                    val queryMatches = searchQuery.isBlank() ||
                        ClinicValidators.matchesPersianQuery(chk.patientName, searchQuery) ||
                        ClinicValidators.matchesPersianQuery(chk.sayadiId, searchQuery) ||
                        ClinicValidators.matchesPersianQuery(chk.chequeNumber, searchQuery) ||
                        ClinicValidators.matchesPersianQuery(chk.bankName, searchQuery) ||
                        ClinicValidators.matchesPersianQuery(chk.issuerName, searchQuery)
                    statusMatches && queryMatches
                }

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
                                title = "اسناد در جریان وصول",
                                value = formatToman(pendingChecksTotal),
                                subtitle = "نزد صندوق و خوابیده به بانک",
                                icon = Icons.Default.Payments,
                                accentColor = ClinicInfo,
                                modifier = Modifier.weight(1f),
                            )
                            ClinicStatCard(
                                title = "نیازمند پیگیری فوری",
                                value = "${PersianDateUtil.toPersianDigits(attentionCount.toString())} فقره",
                                subtitle = "سررسید نزدیک / معوق / برگشتی",
                                icon = Icons.Default.Warning,
                                accentColor = if (attentionCount > 0) ClinicError else ClinicSuccess,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            EmptyClinicCard(
                                title = if (allChecks.isEmpty()) "چکی ثبت نشده است" else "چکی با این فیلتر یافت نشد",
                                subtitle = "چک‌های صیادی و اقساط درمانی بیماران را با یادآور سررسید شمسی ثبت و پیگیری کنید.",
                                actionLabel = if (operatorSession.canManageBilling) "ثبت چک جدید" else null,
                                onAction = if (operatorSession.canManageBilling) onAddCheck else null,
                                testTag = "checks_empty_add_button",
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { chk ->
                            val parsedDue = PersianDateUtil.parseJalaliDate(chk.dueDateLabel)
                            val dueRelative = parsedDue?.let { PersianDateUtil.relativeDayLabel(it, today) }
                            val isOverdue = parsedDue != null &&
                                (chk.safeStatus == CheckStatus.HELD || chk.safeStatus == CheckStatus.DEPOSITED) &&
                                PersianDateUtil.daysBetween(today, parsedDue) < 0L

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("check_card_${chk.id}"),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (chk.safeStatus == CheckStatus.BOUNCED || isOverdue) ClinicError.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.outlineVariant,
                                ),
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
                                                text = chk.patientName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = buildString {
                                                    append(chk.bankName)
                                                    if (chk.branchName.isNotBlank()) append(" (${chk.branchName})")
                                                    append(" • صادرکننده: ${chk.issuerName}")
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        CheckStatusPill(status = chk.safeStatus)
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = formatToman(chk.amountToman),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isOverdue) ClinicErrorContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        ) {
                                            Text(
                                                text = buildString {
                                                    append("سررسید: ${PersianDateUtil.toPersianDigits(chk.dueDateLabel)}")
                                                    if (dueRelative != null && (chk.safeStatus == CheckStatus.HELD || chk.safeStatus == CheckStatus.DEPOSITED)) {
                                                        append(" ($dueRelative)")
                                                    }
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isOverdue) ClinicOnErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Text(
                                                text = "چک: ${PersianDateUtil.toPersianDigits(chk.chequeNumber)}",
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        }
                                        if (chk.sayadiId.isNotBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(Icons.Default.AccountBalance, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Text(
                                                    text = "صیادی: ${chk.sayadiId}",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = JetBrainsMonoFontFamily
                                                    ),
                                                )
                                            }
                                        }
                                    }

                                    if (chk.notes.isNotBlank()) {
                                        Text(
                                            text = "توضیحات: ${chk.notes}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    if (operatorSession.canManageBilling) {
                                        HorizontalDivider()
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (chk.safeStatus == CheckStatus.HELD) {
                                                    FilledTonalButton(
                                                        onClick = { onUpdateCheckStatus(chk.id, CheckStatus.DEPOSITED) },
                                                    ) {
                                                        Text("واگذاری به بانک")
                                                    }
                                                }
                                                if (chk.safeStatus == CheckStatus.HELD || chk.safeStatus == CheckStatus.DEPOSITED || chk.safeStatus == CheckStatus.BOUNCED) {
                                                    OutlinedButton(
                                                        onClick = { onUpdateCheckStatus(chk.id, CheckStatus.CLEARED) },
                                                    ) {
                                                        Text("پاس شد")
                                                    }
                                                }
                                                if (chk.safeStatus == CheckStatus.DEPOSITED) {
                                                    OutlinedButton(
                                                        onClick = { onUpdateCheckStatus(chk.id, CheckStatus.BOUNCED) },
                                                    ) {
                                                        Text("برگشت", color = ClinicError)
                                                    }
                                                }
                                            }
                                            Row {
                                                IconButton(onClick = { onEditCheck(chk) }) {
                                                    Icon(Icons.Default.Edit, contentDescription = "ویرایش چک")
                                                }
                                                if (operatorSession.isFullAccess) {
                                                    IconButton(onClick = { onDeleteCheck(chk.id) }) {
                                                        Icon(Icons.Default.Delete, contentDescription = "حذف چک", tint = ClinicError)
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
    }
}
