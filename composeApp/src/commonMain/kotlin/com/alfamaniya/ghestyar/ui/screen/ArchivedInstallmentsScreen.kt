package com.alfamaniya.ghestyar.ui.screen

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
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.ui.LiquidGlassCard
import com.alfamaniya.ghestyar.core.format.formatGroupedNumber
import com.alfamaniya.ghestyar.core.format.formatPersianDate
import com.alfamaniya.ghestyar.core.format.toPersianDigits
import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.model.PlanItem

@Composable
fun ArchivedInstallmentsScreen(
    plans: List<PlanItem>,
    installments: List<InstallmentItem>,
    onRestore: (String) -> Unit,
    onPermanentlyDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<PlanItem?>(null) }

    Column(modifier.fillMaxSize().padding(16.dp)) {
        Text("مدیریت اقساط بایگانی‌شده", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("مجموعه‌های بایگانی‌شده را بررسی کن، به فهرست فعال برگردان یا در صورت نیاز برای همیشه حذف کن.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))

        if (plans.isEmpty()) {
            LiquidGlassCard(contentPadding = 0.dp) {
                Column(Modifier.fillMaxWidth().padding(24.dp)) {
                    Text("مجموعه بایگانی‌شده‌ای وجود ندارد.", fontWeight = FontWeight.SemiBold)
                    Text("هر مجموعه‌ای که از بخش مجموعه‌های اقساط بایگانی کنی، در این قسمت نمایش داده می‌شود.")
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(plans, key = { it.id }) { plan ->
                    val rows = installments.filter { it.planId == plan.id }
                    LiquidGlassCard(Modifier.fillMaxWidth(), contentPadding = 0.dp) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(plan.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("بانک: ${plan.bankName?.takeIf { it.isNotBlank() } ?: "ثبت نشده"}")
                            Text("تعداد اقساط: ${toPersianDigits(rows.size.toString())}")
                            Text("مجموع مبالغ: ${formatGroupedNumber(rows.sumOf { it.amountMinor })} ${plan.currencyCode}")
                            Text("اقساط:")
                            rows.forEach { installment ->
                                Text("قسط ${toPersianDigits(installment.sequenceNumber.toString())}" + (installment.description?.takeIf { it.isNotBlank() }?.let { " - $it" } ?: "") + " • ${formatPersianDate(installment.dueDate)} • ${formatGroupedNumber(installment.amountMinor)} ${plan.currencyCode}",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onRestore(plan.id) }, modifier = Modifier.weight(1f)) { Text("بازگردانی") }
                                OutlinedButton(onClick = { pendingDelete = plan }, modifier = Modifier.weight(1f)) { Text("حذف دائمی") }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { plan ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("حذف دائمی مجموعه") },
            text = { Text("مجموعه «${plan.title}» و تمام اقساط آن برای همیشه حذف می‌شوند. این کار قابل بازگشت نیست.") },
            confirmButton = {
                Button(onClick = { onPermanentlyDelete(plan.id); pendingDelete = null }) { Text("حذف دائمی") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("انصراف") } }
        )
    }
}
