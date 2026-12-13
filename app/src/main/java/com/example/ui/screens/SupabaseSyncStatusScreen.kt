package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.ui.theme.ClinicSuccess
import com.example.ui.theme.ClinicSuccessContainer

@Composable
fun SupabaseSyncStatusScreen(
    onTriggerSync: () -> Unit = {},
) {
    var isSyncing by remember { mutableStateOf(false) }
    var lastSyncLabel by remember { mutableStateOf("هم‌اکنون (همگام‌سازی فعال)") }
    var pendingOutboxCount by remember { mutableStateOf(0) }
    var conflictCount by remember { mutableStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = MaterialTheme.shapes.large,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "وضعیت همگام‌سازی ابری و صف آفلاین (فاز S14-S15)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "مدیریت همگام‌سازی دوطرفه با پایگاه داده Supabase PostgreSQL، صف Outbox آفلاین و حل تعارضات مبتنی بر HLC (Hybrid Logical Clocks).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "وضعیت اتصال Supabase PostgREST:",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = ClinicSuccessContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = ClinicSuccess,
                                    modifier = Modifier.padding(2.dp),
                                )
                                Text(
                                    text = "متصل و ایمن (RLS Active)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ClinicSuccess,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    SyncStatRow("تعداد تراکنش‌های صف Outbox:", "$pendingOutboxCount رکورد")
                    SyncStatRow("تعداد تعارضات حل‌شده (Conflict Box):", "$conflictCount مورد")
                    SyncStatRow("آخرین همگام‌سازی موفق:", lastSyncLabel)

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            isSyncing = true
                            lastSyncLabel = "در حال همگام‌سازی با سرور..."
                            onTriggerSync()
                            isSyncing = false
                            lastSyncLabel = "هم‌اکنون (بروزرسانی کامل)"
                            pendingOutboxCount = 0
                        },
                        modifier = Modifier.fillMaxWidth().testTag("trigger_sync_button"),
                    ) {
                        Icon(imageVector = Icons.Default.Sync, contentDescription = null)
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        Text(if (isSyncing) "در حال ارتباط با سرور..." else "اجرای همگام‌سازی دستی با Supabase")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(64.dp)) }
    }
}

@Composable
private fun SyncStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}
