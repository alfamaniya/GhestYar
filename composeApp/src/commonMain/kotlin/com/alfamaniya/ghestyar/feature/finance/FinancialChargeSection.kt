package com.alfamaniya.ghestyar.feature.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.format.formatGroupedNumber
import com.alfamaniya.ghestyar.core.format.formatPersianDate
import com.alfamaniya.ghestyar.core.time.currentEpochMillis
import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.model.PlanItem
import com.alfamaniya.ghestyar.domain.repository.FinancialLedgerRepository
import com.alfamaniya.ghestyar.domain.repository.NewInstallmentCharge
import kotlin.random.Random

@Composable
internal fun FinancialChargeSection(
    repository: FinancialLedgerRepository,
    plans: List<PlanItem>,
    installments: List<InstallmentItem>,
    onLocalDataChanged: () -> Unit
) {
    var refreshKey by remember { mutableIntStateOf(0) }
    val charges = remember(refreshKey) { repository.getCharges() }
    var showAddDialog by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("هزینه‌ها و تخفیف‌ها", style = MaterialTheme.typography.titleLarge)
        Button(onClick = { showAddDialog = true }, modifier = Modifier.fillMaxWidth()) {
            Text("ثبت هزینه یا تخفیف")
        }
        if (charges.isEmpty()) {
            Text("هنوز هزینه یا تخفیفی ثبت نشده است.", style = MaterialTheme.typography.bodyMedium)
        } else {
            charges.forEach { charge ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(charge.title, style = MaterialTheme.typography.titleMedium)
                        val planName = plans.firstOrNull { it.id == charge.planId }?.title.orEmpty()
                        Text("برنامه: $planName")
                        Text(if (charge.effect == "ADD") "افزایش بدهی" else "کاهش بدهی")
                        Text("مبلغ: ${formatGroupedNumber(charge.amountMinor)} ریال")
                        Text("مانده قابل پرداخت: ${formatGroupedNumber(charge.balanceMinor)} ریال")
                        Text("تاریخ: ${formatPersianDate(charge.effectiveDate)}")
                        Text(if (charge.status == "ACTIVE") "فعال" else "باطل‌شده")
                        if (charge.status == "ACTIVE") {
                            TextButton(onClick = {
                                try {
                                    repository.voidCharge(charge.id, currentEpochMillis())
                                    error = null
                                    refreshKey++
                                    onLocalDataChanged()
                                } catch (failure: Exception) {
                                    error = failure.message ?: "باطل‌کردن مورد انجام نشد."
                                }
                            }) { Text("باطل‌کردن بدون حذف سابقه") }
                        }
                    }
                }
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }

    if (showAddDialog) {
        AddChargeDialog(
            plans = plans.filterNot { it.isArchived },
            installments = installments,
            onDismiss = { showAddDialog = false },
            onSave = { planId, installmentId, type, effect, title, amount, date, description ->
                try {
                    val now = currentEpochMillis()
                    repository.addCharge(
                        NewInstallmentCharge(
                            id = "charge-$now-${Random.nextInt(1000, 9999)}",
                            planId = planId,
                            installmentId = installmentId,
                            type = type,
                            effect = effect,
                            title = title,
                            amountMinor = amount,
                            effectiveDate = date,
                            description = description.takeIf { it.isNotBlank() },
                            createdAt = now,
                            modifiedAt = now
                        )
                    )
                    showAddDialog = false
                    error = null
                    refreshKey++
                    onLocalDataChanged()
                } catch (failure: Exception) {
                    error = failure.message ?: "ثبت هزینه یا تخفیف انجام نشد."
                }
            }
        )
    }
}

@Composable
private fun AddChargeDialog(
    plans: List<PlanItem>,
    installments: List<InstallmentItem>,
    onDismiss: () -> Unit,
    onSave: (String, String?, String, String, String, Long, String, String) -> Unit
) {
    var planId by remember { mutableStateOf(plans.firstOrNull()?.id.orEmpty()) }
    var installmentId by remember { mutableStateOf<String?>(null) }
    var type by remember { mutableStateOf("FEE") }
    var effect by remember { mutableStateOf("ADD") }
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    val planInstallments = installments.filter { it.planId == planId }
    val valid = planId.isNotBlank() && title.isNotBlank() &&
        (amount.toLongOrNull() ?: 0L) > 0L && date.isNotBlank() &&
        (effect != "REDUCE" || installmentId != null)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت هزینه یا تخفیف") },
        text = {
            Column(
                modifier = Modifier.height(440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("برنامه اقساط")
                plans.forEach { plan ->
                    TextButton(onClick = { planId = plan.id; installmentId = null }) {
                        Text((if (planId == plan.id) "✓ " else "") + plan.title)
                    }
                }
                Text("نوع مورد")
                listOf("FEE" to "هزینه", "LATE_FEE" to "جریمه دیرکرد", "DISCOUNT" to "تخفیف", "WAIVER" to "بخشودگی", "OTHER" to "سایر").forEach { (code, label) ->
                    TextButton(onClick = { type = code; effect = if (code == "DISCOUNT" || code == "WAIVER") "REDUCE" else "ADD" }) {
                        Text((if (type == code) "✓ " else "") + label)
                    }
                }
                Text("اثر مالی")
                TextButton(onClick = { effect = "ADD" }) { Text((if (effect == "ADD") "✓ " else "") + "افزایش بدهی") }
                TextButton(onClick = { effect = "REDUCE" }) { Text((if (effect == "REDUCE") "✓ " else "") + "کاهش بدهی") }
                if (effect == "REDUCE") {
                    Text("تخفیف باید به یک قسط مشخص متصل باشد.")
                } else {
                    TextButton(onClick = { installmentId = null }) { Text(if (installmentId == null) "✓ کل برنامه" else "کل برنامه") }
                }
                planInstallments.forEach { installment ->
                    TextButton(onClick = { installmentId = installment.id }) {
                        Text((if (installmentId == installment.id) "✓ " else "") + "قسط ${installment.sequenceNumber}")
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان") }, singleLine = true)
                OutlinedTextField(value = amount, onValueChange = { amount = it.filter(Char::isDigit) }, label = { Text("مبلغ به ریال") }, singleLine = true)
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("تاریخ شمسی") }, placeholder = { Text("۱۴۰۵/۰۱/۱۰") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات (اختیاری)") })
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                onSave(planId, installmentId, type, effect, title.trim(), amount.toLong(), date.trim(), description.trim())
            }) { Text("ثبت") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
