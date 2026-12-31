package com.alfamaniya.ghestyar.feature.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.alfamaniya.ghestyar.domain.repository.FinancialInstallmentBalance
import com.alfamaniya.ghestyar.domain.repository.FinancialLedgerRepository
import com.alfamaniya.ghestyar.domain.repository.FinancialPaymentSummary
import com.alfamaniya.ghestyar.domain.repository.NewPayment
import com.alfamaniya.ghestyar.domain.repository.NewPaymentAllocation
import com.alfamaniya.ghestyar.domain.repository.NewUnallocatedRefund
import kotlin.random.Random

@Composable
fun FinancialLedgerScreen(
    repository: FinancialLedgerRepository,
    plans: List<PlanItem>,
    installments: List<InstallmentItem>,
    onLocalDataChanged: () -> Unit,
    modifier: Modifier = Modifier
) {
    var refreshKey by remember { mutableIntStateOf(0) }
    val payments = remember(refreshKey) { repository.getPayments() }
    val refunds = remember(refreshKey) { repository.getRefunds() }
    val charges = remember(refreshKey) { repository.getCharges() }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var allocationPaymentId by remember { mutableStateOf<String?>(null) }
    var chargeAllocationPaymentId by remember { mutableStateOf<String?>(null) }
    var refundPayment by remember { mutableStateOf<FinancialPaymentSummary?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("دفتر مالی", style = MaterialTheme.typography.headlineSmall)
        Text(
            "پرداخت‌ها مستقل از برنامه اقساط ثبت می‌شوند. مبلغ تخصیص‌نیافته تا زمان تخصیص صریح، از بدهی هیچ برنامه‌ای کم نمی‌شود.",
            style = MaterialTheme.typography.bodyMedium
        )
        Button(onClick = { showPaymentDialog = true }, modifier = Modifier.fillMaxWidth()) {
            Text("ثبت دریافت وجه")
        }

        Text("پرداخت‌ها", style = MaterialTheme.typography.titleLarge)
        if (payments.isEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text("هنوز پرداختی ثبت نشده است.", modifier = Modifier.padding(16.dp))
            }
        } else {
            payments.forEach { payment ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("پرداخت ${payment.id.takeLast(8)}", style = MaterialTheme.typography.titleMedium)
                        Text("مبلغ: ${formatGroupedNumber(payment.amountMinor)} ریال")
                        payment.paymentDate?.let { Text("تاریخ: ${formatPersianDate(it)}") }
                        Text("مانده تخصیص‌نیافته: ${formatGroupedNumber(payment.unallocatedAmountMinor)} ریال")
                        Text(
                            if (payment.status == "CONFIRMED") "تأییدشده" else "باطل‌شده",
                            color = if (payment.status == "CONFIRMED") MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error
                        )
                        if (payment.status == "CONFIRMED" && payment.unallocatedAmountMinor > 0L) {
                            TextButton(onClick = { allocationPaymentId = payment.id }) {
                                Text("تخصیص به قسط")
                            }
                            if (charges.any { it.status == "ACTIVE" && it.effect == "ADD" && it.balanceMinor > 0L }) {
                                TextButton(onClick = { chargeAllocationPaymentId = payment.id }) {
                                    Text("تخصیص به هزینه")
                                }
                            }
                            TextButton(onClick = { refundPayment = payment }) {
                                Text("ثبت بازپرداخت از مانده تخصیص‌نیافته")
                            }
                        }
                    }
                }
            }
        }

        Text("تاریخچه بازپرداخت", style = MaterialTheme.typography.titleLarge)
        if (refunds.isEmpty()) {
            Text("هنوز بازپرداختی ثبت نشده است.", style = MaterialTheme.typography.bodyMedium)
        } else {
            refunds.forEach { refund ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("بازپرداخت ${refund.id.takeLast(8)}", style = MaterialTheme.typography.titleMedium)
                        Text("پرداخت مرجع: ${refund.paymentId.takeLast(8)}")
                        Text("مبلغ: ${formatGroupedNumber(refund.amountMinor)} ریال")
                        refund.refundDate?.let { Text("تاریخ: ${formatPersianDate(it)}") }
                        refund.reason?.takeIf { it.isNotBlank() }?.let { Text("دلیل: $it") }
                        Text(if (refund.status == "CONFIRMED") "ثبت‌شده" else "باطل‌شده")
                    }
                }
            }
        }
        FinancialChargeSection(
            repository = repository,
            plans = plans,
            installments = installments,
            onLocalDataChanged = onLocalDataChanged
        )
        errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }

    if (showPaymentDialog) {
        NewPaymentDialog(
            onDismiss = { showPaymentDialog = false },
            onSave = { amount, date ->
                try {
                    val now = currentEpochMillis()
                    repository.recordPayment(
                        NewPayment(
                            id = "payment-$now-${Random.nextInt(1000, 9999)}",
                            amountMinor = amount,
                            currencyCode = "IRR",
                            paymentDate = date.trim().takeIf { it.isNotEmpty() },
                            recordedAt = now,
                            methodCode = null,
                            methodLabel = null,
                            transactionReference = null,
                            createdAt = now
                        )
                    )
                    showPaymentDialog = false
                    errorMessage = null
                    refreshKey++
                    onLocalDataChanged()
                } catch (error: Exception) {
                    errorMessage = error.message ?: "ثبت پرداخت انجام نشد."
                }
            }
        )
    }

    refundPayment?.let { payment ->
        UnallocatedRefundDialog(
            payment = payment,
            onDismiss = { refundPayment = null },
            onSave = { amount, date, reason ->
                try {
                    val now = currentEpochMillis()
                    repository.recordUnallocatedRefund(
                        NewUnallocatedRefund(
                            id = "refund-$now-${Random.nextInt(1000, 9999)}",
                            paymentId = payment.id,
                            amountMinor = amount,
                            currencyCode = payment.currencyCode,
                            refundDate = date.trim().takeIf { it.isNotEmpty() },
                            recordedAt = now,
                            referenceNumber = null,
                            reason = reason.trim().takeIf { it.isNotEmpty() },
                            createdAt = now
                        )
                    )
                    refundPayment = null
                    errorMessage = null
                    refreshKey++
                    onLocalDataChanged()
                } catch (error: Exception) {
                    errorMessage = error.message ?: "ثبت بازپرداخت انجام نشد."
                }
            }
        )
    }

    chargeAllocationPaymentId?.let { paymentId ->
        val payment = payments.firstOrNull { it.id == paymentId }
        if (payment != null) {
            ChargeAllocationDialog(
                charges = charges,
                availableAmount = payment.unallocatedAmountMinor,
                onDismiss = { chargeAllocationPaymentId = null },
                onSave = { charge, amount ->
                    try {
                        val now = currentEpochMillis()
                        repository.allocatePayment(
                            NewPaymentAllocation(
                                id = "allocation-" + now + "-" + Random.nextInt(1000, 9999),
                                paymentId = paymentId,
                                planId = charge.planId,
                                installmentId = null,
                                chargeId = charge.id,
                                amountMinor = amount,
                                createdAt = now
                            )
                        )
                        chargeAllocationPaymentId = null
                        errorMessage = null
                        refreshKey++
                        onLocalDataChanged()
                    } catch (error: Exception) {
                        errorMessage = error.message ?: "تخصیص پرداخت به هزینه انجام نشد."
                    }
                }
            )
        }
    }

    allocationPaymentId?.let { paymentId ->
        val payment = payments.firstOrNull { it.id == paymentId }
        if (payment != null) {
            val activePlans = plans.filterNot { it.isArchived }
            val balances = activePlans.flatMap { repository.getInstallmentBalances(it.id) }
            AllocationDialog(
                paymentId = paymentId,
                availableAmount = payment.unallocatedAmountMinor,
                plans = activePlans,
                installments = installments,
                balances = balances,
                onDismiss = { allocationPaymentId = null },
                onSave = { installment, amount ->
                    try {
                        val now = currentEpochMillis()
                        repository.allocatePayment(
                            NewPaymentAllocation(
                                id = "allocation-$now-${Random.nextInt(1000, 9999)}",
                                paymentId = paymentId,
                                planId = installment.planId,
                                installmentId = installment.id,
                                chargeId = null,
                                amountMinor = amount,
                                createdAt = now
                            )
                        )
                        allocationPaymentId = null
                        errorMessage = null
                        refreshKey++
                        onLocalDataChanged()
                    } catch (error: Exception) {
                        errorMessage = error.message ?: "تخصیص پرداخت انجام نشد."
                    }
                }
            )
        }
    }
}

@Composable
private fun NewPaymentDialog(onDismiss: () -> Unit, onSave: (Long, String) -> Unit) {
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت دریافت وجه") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = amount, onValueChange = { amount = it.filter(Char::isDigit) }, label = { Text("مبلغ به ریال") }, singleLine = true)
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("تاریخ شمسی (اختیاری)") }, placeholder = { Text("۱۴۰۵/۰۱/۱۰") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(enabled = (amount.toLongOrNull() ?: 0L) > 0L, onClick = { onSave(amount.toLong(), date.trim()) }) { Text("ثبت") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun UnallocatedRefundDialog(
    payment: FinancialPaymentSummary,
    onDismiss: () -> Unit,
    onSave: (Long, String, String) -> Unit
) {
    var amount by remember { mutableStateOf(payment.unallocatedAmountMinor.toString()) }
    var date by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    val entered = amount.toLongOrNull() ?: 0L
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت بازپرداخت") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("حداکثر مبلغ قابل بازپرداخت: ${formatGroupedNumber(payment.unallocatedAmountMinor)} ریال")
                OutlinedTextField(value = amount, onValueChange = { amount = it.filter(Char::isDigit) }, label = { Text("مبلغ بازپرداخت به ریال") }, singleLine = true)
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("تاریخ شمسی (اختیاری)") }, singleLine = true)
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("دلیل (اختیاری)") }, singleLine = true)
                Text("این عملیات فقط از مانده تخصیص‌نیافته بازپرداخت می‌کند. برگشت وجه تخصیص‌یافته در مرحله بعد اضافه می‌شود.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(enabled = entered > 0L && entered <= payment.unallocatedAmountMinor, onClick = { onSave(entered, date, reason) }) { Text("ثبت بازپرداخت") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun AllocationDialog(
    paymentId: String,
    availableAmount: Long,
    plans: List<PlanItem>,
    installments: List<InstallmentItem>,
    balances: List<FinancialInstallmentBalance>,
    onDismiss: () -> Unit,
    onSave: (InstallmentItem, Long) -> Unit
) {
    var selectedInstallment by remember { mutableStateOf<InstallmentItem?>(null) }
    var amount by remember { mutableStateOf(availableAmount.toString()) }
    val balancesByInstallment = balances.associateBy { it.installmentId }
    val activeInstallments = installments.filter { item ->
        plans.any { it.id == item.planId } && (balancesByInstallment[item.id]?.balanceMinor ?: 0L) > 0L
    }
    val selectedBalance = selectedInstallment?.let { balancesByInstallment[it.id]?.balanceMinor ?: 0L } ?: 0L
    val enteredAmount = amount.toLongOrNull() ?: 0L
    val maximumAllocation = minOf(availableAmount, selectedBalance)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تخصیص پرداخت") },
        text = {
            Column(modifier = Modifier.height(320.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("پرداخت: ${paymentId.takeLast(8)}")
                Text("اعتبار تخصیص‌نیافته: ${formatGroupedNumber(availableAmount)} ریال")
                Text("فقط اقساط دارای مانده نمایش داده می‌شوند:")
                activeInstallments.forEach { installment ->
                    val planTitle = plans.firstOrNull { it.id == installment.planId }?.title.orEmpty()
                    val balance = balancesByInstallment[installment.id]?.balanceMinor ?: 0L
                    TextButton(onClick = { selectedInstallment = installment; amount = minOf(availableAmount, balance).toString() }, modifier = Modifier.fillMaxWidth()) {
                        Text((if (selectedInstallment?.id == installment.id) "✓ " else "") + "$planTitle — قسط ${installment.sequenceNumber} — مانده ${formatGroupedNumber(balance)} ریال")
                    }
                }
                OutlinedTextField(value = amount, onValueChange = { amount = it.filter(Char::isDigit) }, label = { Text("مبلغ تخصیص (حداکثر ${formatGroupedNumber(maximumAllocation)} ریال)") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(enabled = selectedInstallment != null && enteredAmount > 0L && enteredAmount <= availableAmount && enteredAmount <= selectedBalance, onClick = { selectedInstallment?.let { onSave(it, enteredAmount) } }) { Text("تخصیص") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
