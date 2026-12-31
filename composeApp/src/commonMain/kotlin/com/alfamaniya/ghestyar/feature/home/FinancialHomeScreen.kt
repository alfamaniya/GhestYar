package com.alfamaniya.ghestyar.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.format.formatGroupedNumber
import com.alfamaniya.ghestyar.core.format.formatPersianDate
import com.alfamaniya.ghestyar.core.ui.LiquidGlassCard
import com.alfamaniya.ghestyar.core.format.toPersianDigits
import com.alfamaniya.ghestyar.data.InstallmentItem
import com.alfamaniya.ghestyar.data.PlanItem
import com.alfamaniya.ghestyar.domain.date.jalaliFromEpochDay
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDate
import com.alfamaniya.ghestyar.domain.repository.FinancialLedgerRepository
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

private data class HomeBalanceRow(
    val installment: InstallmentItem,
    val balanceMinor: Long,
    val currencyCode: String
)

private data class CurrencyBalance(val currencyCode: String, val amountMinor: Long)

@OptIn(ExperimentalTime::class)
@Composable
fun FinancialHomeScreen(
    plans: List<PlanItem>,
    installments: List<InstallmentItem>,
    financialLedgerRepository: FinancialLedgerRepository,
    onOpenPlan: (String) -> Unit,
    onOpenInstallments: () -> Unit,
    onOpenPlans: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember {
        val date = jalaliFromEpochDay(
            Clock.System.todayIn(TimeZone.currentSystemDefault()).toEpochDays().toLong()
        )
        "${date.year.toString().padStart(4, '0')}/${date.month.toString().padStart(2, '0')}/${date.day.toString().padStart(2, '0')}"
    }
    val planById = remember(plans) { plans.associateBy { it.id } }
    // Read balances on every recomposition so successful finance operations are reflected immediately.
    val rows = plans.flatMap { plan ->
        val balances = financialLedgerRepository.getInstallmentBalances(plan.id)
            .associateBy { it.installmentId }
        installments.asSequence()
            .filter { it.planId == plan.id }
            .map { item ->
                HomeBalanceRow(
                    installment = item,
                    balanceMinor = (balances[item.id]?.balanceMinor ?: item.amountMinor).coerceAtLeast(0L),
                    currencyCode = plan.currencyCode
                )
            }.toList()
    }.filter { it.balanceMinor > 0L }
    val openCharges = plans.flatMap { plan ->
        financialLedgerRepository.getChargeBalances(plan.id)
            .filter { it.balanceMinor > 0L }
            .map { CurrencyBalance(plan.currencyCode, it.balanceMinor) }
    }.groupBy { it.currencyCode }.map { (currency, entries) ->
        CurrencyBalance(currency, entries.sumOf { it.amountMinor })
    }.sortedBy { it.currencyCode }

    val overdue = rows.filter { normalizeJalaliDate(it.installment.dueDate) < today }
        .sortedBy { normalizeJalaliDate(it.installment.dueDate) }
    val upcoming = rows.filter { normalizeJalaliDate(it.installment.dueDate) >= today }
        .sortedBy { normalizeJalaliDate(it.installment.dueDate) }
    val outstandingByCurrency = rows.groupBy { it.currencyCode }.map { (currency, entries) ->
        CurrencyBalance(currency, entries.sumOf { it.balanceMinor })
    }.sortedBy { it.currencyCode }
    val overdueByCurrency = overdue.groupBy { it.currencyCode }.map { (currency, entries) ->
        CurrencyBalance(currency, entries.sumOf { it.balanceMinor })
    }.sortedBy { it.currencyCode }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 14.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LiquidGlassCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("مانده واقعی اقساط", fontWeight = FontWeight.Bold)
                    if (outstandingByCurrency.isEmpty()) {
                        Text("در حال حاضر مانده‌ای برای اقساط ثبت نشده است.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        outstandingByCurrency.forEach { total ->
                            Text(
                                "${formatGroupedNumber(total.amountMinor)} ${currencyLabel(total.currencyCode)}",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Text(
                        "پس از کسر پرداخت‌ها و تخفیف‌های ثبت‌شده؛ بدون احتساب هزینه‌های افزایشی",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        if (openCharges.isNotEmpty()) {
            item {
                LiquidGlassCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("مانده هزینه‌های افزایشی", fontWeight = FontWeight.Bold)
                        openCharges.forEach { total ->
                            Text(
                                "${formatGroupedNumber(total.amountMinor)} ${currencyLabel(total.currencyCode)}",
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LiquidGlassCard(Modifier.weight(1f), contentPadding = 12.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("اقساط دارای مانده", fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center)
                        Text(toPersianDigits(rows.size.toString()),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary)
                    }
                }
                LiquidGlassCard(Modifier.weight(1f), contentPadding = 12.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("اقساط معوق", fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center)
                        Text(toPersianDigits(overdue.size.toString()),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
        if (overdue.isNotEmpty()) {
            item {
                LiquidGlassCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("مانده اقساط معوق", fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error)
                        overdueByCurrency.forEach {
                            Text("${formatGroupedNumber(it.amountMinor)} ${currencyLabel(it.currencyCode)}",
                                fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item {
            LiquidGlassCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("نزدیک‌ترین اقساط دارای مانده", fontWeight = FontWeight.Bold)
                    val visible = (overdue + upcoming).take(5)
                    if (visible.isEmpty()) {
                        Text("قسط دارای مانده‌ای برای نمایش وجود ندارد.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        visible.forEachIndexed { index, row ->
                            val plan = planById[row.installment.planId]
                            Row(
                                Modifier.fillMaxWidth().clickable { onOpenPlan(row.installment.planId) },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(plan?.title ?: "برنامه اقساط", fontWeight = FontWeight.Medium)
                                    Text("سررسید: ${formatPersianDate(row.installment.dueDate)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${formatGroupedNumber(row.balanceMinor)} ${currencyLabel(row.currencyCode)}",
                                        fontWeight = FontWeight.Bold)
                                    Text(
                                        if (normalizeJalaliDate(row.installment.dueDate) < today) "معوق" else "دارای مانده",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (normalizeJalaliDate(row.installment.dueDate) < today)
                                            MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (index != visible.lastIndex) {
                                androidx.compose.material3.HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LiquidGlassCard(Modifier.weight(1f).clickable(onClick = onOpenPlans),
                    contentPadding = 12.dp) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("مجموعه‌های فعال", fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(toPersianDigits(plans.size.toString()),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold)
                    }
                }
                LiquidGlassCard(Modifier.weight(1f).clickable(onClick = onOpenInstallments),
                    contentPadding = 12.dp) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("مشاهده اقساط", fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(toPersianDigits(installments.size.toString()),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun currencyLabel(currencyCode: String): String =
    if (currencyCode.equals("IRR", ignoreCase = true)) "ریال" else currencyCode
