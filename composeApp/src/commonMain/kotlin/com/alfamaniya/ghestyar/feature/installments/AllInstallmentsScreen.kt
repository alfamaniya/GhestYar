package com.alfamaniya.ghestyar.feature.installments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.ui.LiquidGlassCard
import com.alfamaniya.ghestyar.core.format.formatGroupedNumber
import com.alfamaniya.ghestyar.core.format.formatPersianDate
import com.alfamaniya.ghestyar.core.format.toPersianDigits
import com.alfamaniya.ghestyar.data.InstallmentItem
import com.alfamaniya.ghestyar.data.PlanItem
import com.alfamaniya.ghestyar.domain.date.jalaliFromEpochDay
import com.alfamaniya.ghestyar.domain.repository.FinancialLedgerRepository
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@Composable
fun AllInstallmentsScreen(
    plans: List<PlanItem>,
    installments: List<InstallmentItem>,
    financialLedgerRepository: FinancialLedgerRepository,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<InstallmentItem?>(null) }
    val today = remember { currentJalaliDate() }
    val balancesByInstallment = remember(plans, installments) {
        plans.flatMap { plan ->
            financialLedgerRepository.getInstallmentBalances(plan.id)
        }.associateBy { it.installmentId }
    }
    val installmentsByPlan = remember(plans, installments) {
        plans.associate { plan ->
            plan.id to installments.filter { it.planId == plan.id }.sortedBy { it.dueDate }
        }
    }

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text(
            "همه اقساط",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
        )
        Text(
            "وضعیت و مانده از دفتر مالی محاسبه می‌شود؛ نشانگر قدیمی پرداخت به‌تنهایی مبنای تسویه نیست.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        if (installments.isEmpty()) {
            LiquidGlassCard(Modifier.fillMaxWidth(), contentPadding = 0.dp) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("هنوز قسطی ثبت نشده است.", fontWeight = FontWeight.Bold)
                    Text(
                        "پس از افزودن اقساط، همه آن‌ها در این بخش نمایش داده می‌شوند.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(plans, key = { it.id }) { plan ->
                    val planItems = installmentsByPlan[plan.id].orEmpty()
                    if (planItems.isNotEmpty()) {
                        val overdueItems = planItems.filter {
                            (balancesByInstallment[it.id]?.balanceMinor ?: it.amountMinor) > 0L && it.dueDate < today
                        }
                        val upcomingItems = planItems.filter {
                            (balancesByInstallment[it.id]?.balanceMinor ?: it.amountMinor) > 0L && it.dueDate >= today
                        }
                        val settledItems = planItems.filter {
                            (balancesByInstallment[it.id]?.balanceMinor ?: it.amountMinor) <= 0L
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassCard(Modifier.fillMaxWidth(), contentPadding = 0.dp) {
                                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                    Text(plan.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "بانک: ${plan.bankName?.takeIf { it.isNotBlank() } ?: "ثبت نشده"}  •  ${toPersianDigits(planItems.size.toString())} قسط",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (overdueItems.isNotEmpty()) {
                                Text("دارای مانده و سررسید گذشته (${toPersianDigits(overdueItems.size.toString())})",
                                    color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                overdueItems.forEach { item ->
                                    InstallmentManagementCard(
                                        item = item,
                                        currencyCode = plan.currencyCode,
                                        balanceMinor = balancesByInstallment[item.id]?.balanceMinor ?: item.amountMinor,
                                        onEdit = { onEdit(item.id) },
                                        onDelete = { pendingDelete = item }
                                    )
                                }
                            }
                            if (upcomingItems.isNotEmpty()) {
                                Text("دارای مانده (${toPersianDigits(upcomingItems.size.toString())})",
                                    color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                                upcomingItems.forEach { item ->
                                    InstallmentManagementCard(
                                        item = item,
                                        currencyCode = plan.currencyCode,
                                        balanceMinor = balancesByInstallment[item.id]?.balanceMinor ?: item.amountMinor,
                                        onEdit = { onEdit(item.id) },
                                        onDelete = { pendingDelete = item }
                                    )
                                }
                            }
                            if (settledItems.isNotEmpty()) {
                                Text("تسویه‌شده در دفتر مالی (${toPersianDigits(settledItems.size.toString())})",
                                    color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                settledItems.forEach { item ->
                                    InstallmentManagementCard(
                                        item = item,
                                        currencyCode = plan.currencyCode,
                                        balanceMinor = balancesByInstallment[item.id]?.balanceMinor ?: 0L,
                                        onEdit = { onEdit(item.id) },
                                        onDelete = { pendingDelete = item }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("حذف قسط") },
            text = { Text("قسط شماره ${toPersianDigits(item.sequenceNumber.toString())} حذف شود؟ این عملیات قابل بازگشت نیست.") },
            confirmButton = {
                Button(onClick = {
                    onDelete(item.id)
                    pendingDelete = null
                }) { Text("حذف قسط") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun InstallmentManagementCard(
    item: InstallmentItem,
    currencyCode: String,
    balanceMinor: Long,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    LiquidGlassCard(Modifier.fillMaxWidth(), contentPadding = 0.dp) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "قسط ${toPersianDigits(item.sequenceNumber.toString())}" +
                            (item.description?.takeIf { it.isNotBlank() }?.let { " - $it" } ?: ""),
                        fontWeight = FontWeight.Bold
                    )
                    Text("سررسید: ${formatPersianDate(item.dueDate)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    if (balanceMinor <= 0L) "تسویه‌شده" else "دارای مانده",
                    color = if (balanceMinor <= 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }
            Text(
                "مبلغ قسط: ${formatGroupedNumber(item.amountMinor)} $currencyCode",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.End)
            )
            Text(
                "مانده پایه قسط: ${formatGroupedNumber(balanceMinor.coerceAtLeast(0L))} $currencyCode",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.End)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) { Text("ویرایش") }
                OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) { Text("حذف") }
            }
        }
    }
}

@OptIn(kotlin.time.ExperimentalTime::class)
private fun currentJalaliDate(): String {
    val localDate = Clock.System.now()
        .toLocalDateTime(TimeZone.currentSystemDefault())
        .date
    val date = jalaliFromEpochDay(localDate.toEpochDays().toLong())
    return "${date.year.toString().padStart(4, '0')}/${date.month.toString().padStart(2, '0')}/${date.day.toString().padStart(2, '0')}"
}
