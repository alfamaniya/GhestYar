package com.alfamaniya.ghestyar.feature.calendar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.format.formatGroupedNumber
import com.alfamaniya.ghestyar.core.format.formatPersianDate
import com.alfamaniya.ghestyar.core.format.toPersianDigits
import com.alfamaniya.ghestyar.core.ui.LiquidGlassCard
import com.alfamaniya.ghestyar.data.InstallmentItem
import com.alfamaniya.ghestyar.data.PlanItem
import com.alfamaniya.ghestyar.domain.date.isValidJalaliDate
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDate
import com.alfamaniya.ghestyar.domain.repository.FinancialLedgerRepository

@Composable
fun CalendarDayScreen(
    date: String?,
    installments: List<InstallmentItem>,
    plans: List<PlanItem>,
    financialLedgerRepository: FinancialLedgerRepository,
    onBack: () -> Unit,
    onOpenPlan: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val normalizedDate = date
        ?.takeIf(::isValidJalaliDate)
        ?.let(::normalizeJalaliDate)

    val planById = remember(plans) { plans.associateBy { it.id } }
    val dayInstallments = remember(installments, normalizedDate) {
        if (normalizedDate == null) emptyList()
        else installments.filter { item ->
            runCatching { normalizeJalaliDate(item.dueDate) == normalizedDate }.getOrDefault(false)
        }.sortedWith(compareBy<InstallmentItem> { it.planId }.thenBy { it.sequenceNumber })
    }
    val balancesByInstallment = remember(installments, plans, financialLedgerRepository) {
        plans.flatMap { plan ->
            financialLedgerRepository.getInstallmentBalances(plan.id)
        }.associate { it.installmentId to it.balanceMinor }
    }
    var expandedInstallmentIds by remember(normalizedDate, dayInstallments) {
        mutableStateOf(
            if (dayInstallments.size == 1) setOf(dayInstallments.single().id) else emptySet()
        )
    }

    val totalsByCurrency = dayInstallments
        .groupBy { planById[it.planId]?.currencyCode ?: "IRR" }
        .mapValues { (_, items) -> items.sumOf { it.amountMinor } }
    val balancesByCurrency = dayInstallments
        .groupBy { planById[it.planId]?.currencyCode ?: "IRR" }
        .mapValues { (_, items) ->
            items.sumOf { balancesByInstallment[it.id] ?: it.amountMinor }
        }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(onClick = onBack) {
            Text("بازگشت به تقویم")
        }

        if (normalizedDate == null) {
            LiquidGlassCard(Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                Text(
                    "تاریخ انتخاب‌شده معتبر نیست.",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            LiquidGlassCard(Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        formatPersianDate(normalizedDate),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${toPersianDigits(dayInstallments.size.toString())} قسط سررسیدشده در این روز",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (dayInstallments.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        totalsByCurrency.forEach { (currency, total) ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("مبلغ برنامه‌ریزی‌شده")
                                Text(
                                    formatGroupedNumber(total) + " " + currency,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("مانده طبق دفتر مالی")
                                Text(
                                    formatGroupedNumber(balancesByCurrency[currency] ?: 0L) + " " + currency,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            "مانده بالا فقط مربوط به اصل اقساط است؛ هزینه‌ها و تخفیف‌های افزایشی جداگانه در دفتر مالی محاسبه می‌شوند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (dayInstallments.isEmpty()) {
                LiquidGlassCard(Modifier.fillMaxWidth(), contentPadding = 20.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("در این روز قسطی ثبت نشده است.", fontWeight = FontWeight.Bold)
                        Text(
                            "از تقویم روز دیگری را انتخاب کنید.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Text(
                    "اقساط این روز",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                dayInstallments.forEach { installment ->
                    val plan = planById[installment.planId]
                    val balance = balancesByInstallment[installment.id] ?: installment.amountMinor
                    val expanded = installment.id in expandedInstallmentIds
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = 0.dp
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .clickable {
                                        expandedInstallmentIds = if (expanded) {
                                            expandedInstallmentIds - installment.id
                                        } else {
                                            expandedInstallmentIds + installment.id
                                        }
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        plan?.title ?: "برنامه اقساط",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        "قسط ${toPersianDigits(installment.sequenceNumber.toString())}",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        formatGroupedNumber(installment.amountMinor) + " " +
                                            (plan?.currencyCode ?: ""),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        when {
                                            balance <= 0L -> "تسویه‌شده"
                                            balance < installment.amountMinor -> "پرداخت جزئی"
                                            else -> "دارای مانده"
                                        },
                                        color = when {
                                            balance <= 0L -> MaterialTheme.colorScheme.primary
                                            balance < installment.amountMinor -> MaterialTheme.colorScheme.tertiary
                                            else -> MaterialTheme.colorScheme.error
                                        },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }

                            if (expanded) {
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    "سررسید: ${formatPersianDate(installment.dueDate)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "مانده اصل قسط: ${formatGroupedNumber(balance)} ${plan?.currencyCode ?: ""}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                installment.description?.takeIf { it.isNotBlank() }?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall)
                                }
                                plan?.let {
                                    Text(
                                        if (it.isArchived) "وضعیت برنامه: بایگانی‌شده"
                                        else "وضعیت برنامه: فعال",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    TextButton(
                                        onClick = { onOpenPlan(it.id) },
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Text("مشاهده برنامه اقساط")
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
