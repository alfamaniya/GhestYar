package com.alfamaniya.ghestyar.feature.installments

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.format.formatGroupedNumber
import com.alfamaniya.ghestyar.core.format.toPersianDigits
import com.alfamaniya.ghestyar.core.ui.LiquidGlassCard
import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.model.PlanItem

/** Lists the user's active, registered installment plans. */
@Composable
fun InstallmentManagementScreen(
    plans: List<PlanItem>,
    installments: List<InstallmentItem>,
    onOpenPlan: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "مجموعه‌های فعال و ثبت‌شده",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            "برای مشاهده و مدیریت اقساط هر مجموعه، کارت آن را انتخاب کن.",
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (plans.isEmpty()) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("هنوز مجموعه فعالی ثبت نشده است.", textAlign = TextAlign.Center)
                    Text(
                        "از دکمه «افزودن اقساط» برای ثبت اولین مجموعه استفاده کن.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(plans, key = { it.id }) { plan ->
                    val rows = installments.filter { it.planId == plan.id }
                    val paidCount = rows.count { it.isPaid }
                    val totalAmount = rows.sumOf { it.amountMinor }
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenPlan(plan.id) },
                        contentPadding = 0.dp
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                plan.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                plan.bankName?.takeIf { it.isNotBlank() } ?: "بانک ثبت نشده",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                "تعداد اقساط: ${toPersianDigits(rows.size.toString())}",
                                textAlign = TextAlign.Center
                            )
                            Text(
                                "پرداخت‌شده: ${toPersianDigits(paidCount.toString())}  •  باقی‌مانده: ${toPersianDigits((rows.size - paidCount).toString())}",
                                textAlign = TextAlign.Center
                            )
                            Text(
                                if (rows.isNotEmpty() && paidCount == rows.size) "تسویه‌شده" else "فعال",
                                color = if (rows.isNotEmpty() && paidCount == rows.size)
                                    MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                "مجموع مبالغ: ${formatGroupedNumber(totalAmount)} ${plan.currencyCode}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                "مشاهده اقساط مجموعه",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
