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
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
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
import com.alfamaniya.ghestyar.data.InstallmentItem
import com.alfamaniya.ghestyar.data.PlanItem

@Composable
fun AllInstallmentsScreen(
    plans: List<PlanItem>,
    installments: List<InstallmentItem>,
    onTogglePayment: (InstallmentItem) -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<InstallmentItem?>(null) }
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
            "اقساط بر اساس مجموعه و وضعیت پرداخت دسته‌بندی شده‌اند.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        if (installments.isEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("هنوز قسطی ثبت نشده است.", fontWeight = FontWeight.Bold)
                    Text("پس از افزودن اقساط، همه آن‌ها در این بخش نمایش داده می‌شوند.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(plans, key = { it.id }) { plan ->
                    val planItems = installmentsByPlan[plan.id].orEmpty()
                    if (planItems.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                    Text(plan.title, fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "بانک: ${plan.bankName?.takeIf { it.isNotBlank() } ?: "ثبت نشده"}  •  ${planItems.size} قسط",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            val unpaidItems = planItems.filterNot { it.isPaid }
                            val paidItems = planItems.filter { it.isPaid }
                            if (unpaidItems.isNotEmpty()) {
                                Text("پرداخت‌نشده (${unpaidItems.size})",
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold)
                                unpaidItems.forEach { item ->
                                    InstallmentManagementCard(
                                        item = item,
                                        currencyCode = plan.currencyCode,
                                        onTogglePayment = { onTogglePayment(item) },
                                        onEdit = { onEdit(item.id) },
                                        onDelete = { pendingDelete = item }
                                    )
                                }
                            }
                            if (paidItems.isNotEmpty()) {
                                Text("پرداخت‌شده (${paidItems.size})",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold)
                                paidItems.forEach { item ->
                                    InstallmentManagementCard(
                                        item = item,
                                        currencyCode = plan.currencyCode,
                                        onTogglePayment = { onTogglePayment(item) },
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
            text = { Text("قسط شماره ${item.sequenceNumber} حذف شود؟ این عملیات قابل بازگشت نیست.") },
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
    onTogglePayment: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = item.isPaid, onCheckedChange = { onTogglePayment() })
                Column(Modifier.weight(1f)) {
                    Text("قسط ${item.sequenceNumber}", fontWeight = FontWeight.Bold)
                    Text("سررسید: ${item.dueDate}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(if (item.isPaid) "پرداخت‌شده" else "پرداخت‌نشده",
                    color = if (item.isPaid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
            }
            Text("${item.amountMinor} $currencyCode", fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.End))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) { Text("ویرایش") }
                OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) { Text("حذف") }
            }
        }
    }
}
