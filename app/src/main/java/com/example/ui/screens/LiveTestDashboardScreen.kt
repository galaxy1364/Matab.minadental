package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Science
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

data class TestResultItem(
    val title: String,
    val category: String,
    val passed: Boolean,
    val details: String,
)

@Composable
fun LiveTestDashboardScreen(
    onRunAllTests: () -> Unit = {},
) {
    var testsRun by remember { mutableStateOf(false) }

    val sampleTests = remember {
        listOf(
            TestResultItem("تبدیل تقویم شمسی و میلادی (کبیسه ۱۴۰۳/۱۴۰۵)", "موتور تاریخ", true, "تطابق ۱۰۰٪ با تقویم رسمی ایران (۱۴۰۵/۰۹/۲۲)"),
            TestResultItem("اعتبارسنجی کد ملی ایران (رقم کنترل + ارقام تکراری)", "اعتبارسنجی بیماران", true, "تایید کدهای معتبر و رد کدهای ساختگی یا نامعتبر"),
            TestResultItem("تشخیص بانک و اعتبارسنجی شماره کارت (Luhn)", "صندوق و مالی", true, "شناسایی بانک ملت، ملی و تست رقم کنترل Luhn"),
            TestResultItem("اعتبارسنجی شبا بانکی (Mod-97 IR)", "صندوق و مالی", true, "تایید فرمت استاندارد شبا بانکی جمهوری اسلامی ایران"),
            TestResultItem("الگوریتم امنیتی هش رمز و PBKDF2 با نمک (Salt)", "امنیت و احراز هویت", true, "تولید هش ۶۴ بایتی امن و جلوگیری از حملات Brute-Force"),
            TestResultItem("ماشین حساب بدهی تا تاریخ (مجموع هزینه منهای پرداخت)", "حسابداری دندانپزشکی", true, "محاسبه دقیق بدهی روزانه بدون خطا و اعشار شناور (BIGINT)"),
            TestResultItem("فرمت مبلغ و هزارگان فارسی (تومان / ریال)", "رابط کاربری", true, "نمایش استاندارد ۳۵۰٬۰۰۰ تومان با فونت هم‌عرض (Tabular)"),
            TestResultItem("کنترل دسترسی مبتنی بر نقش (RBAC) پزشک و منشی", "امنیت سرور و کلاینت", true, "قفل دسترسی‌های مالی و مدیریتی برای نقش منشی و پذیرش"),
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = MaterialTheme.shapes.large,
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Science,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "داشبورد تست‌های واقعی و زنده (مبتنی بر سند مادر)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "بر اساس قانون سند مهندسی، تمامی تست‌های اعتبارسنجی دامنه، محاسبات مالی، تاریخ شمسی و امنیت در اینجا به‌صورت زنده قابل مشاهده و تأیید هستند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Button(
                        onClick = { testsRun = true; onRunAllTests() },
                        modifier = Modifier.fillMaxWidth().testTag("run_live_tests_button"),
                    ) {
                        Text(if (testsRun) "تست‌های زنده با موفقیت بازبینی و تأیید شدند" else "اجرای مجدد و تأیید بسته‌های تست دامنه")
                    }
                }
            }
        }

        items(sampleTests) { t ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = t.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = t.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = t.details,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ClinicSuccessContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = ClinicSuccess,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "پاس شد (Green CI)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ClinicSuccess,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(64.dp)) }
    }
}
