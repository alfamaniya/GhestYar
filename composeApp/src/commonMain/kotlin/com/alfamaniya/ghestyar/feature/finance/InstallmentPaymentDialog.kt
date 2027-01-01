package com.alfamaniya.ghestyar.feature.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.format.formatGroupedNumber
import com.alfamaniya.ghestyar.core.format.formatPersianDate
import com.alfamaniya.ghestyar.core.time.currentEpochMillis
import com.alfamaniya.ghestyar.domain.date.isValidJalaliDate
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDate
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDigits
import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.model.PlanItem
import com.alfamaniya.ghestyar.domain.repository.FinancialLedgerRepository
import com.alfamaniya.ghestyar.domain.repository.NewPayment
import com.alfamaniya.ghestyar.domain.repository.NewPaymentAllocation
import kotlin.random.Random

@Composable
fun InstallmentPaymentDialog(
    plan: PlanItem,
    installments: List<InstallmentItem>,
    repository: FinancialLedgerRepository,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit
) {
    val balances = remember(plan.id, installments) {
        repository.getInstallmentBalances(plan.id).associate { it.installmentId to it.balanceMinor }
    }
    val payableInstallments = remember(installments, balances) {
        installments.filter { (balances[it.id] ?: 0L) > 0L }.sortedBy { it.sequenceNumber }
    }
    var selectedInstallment by remember(plan.id) { mutableStateOf<InstallmentItem?>(null) }
    var amountDraft by remember(plan.id) { mutableStateOf("") }
    var dateDraft by remember(plan.id) { mutableStateOf("") }
    var methodCode by remember(plan.id) { mutableStateOf("CARD") }
    var referenceDraft by remember(plan.id) { mutableStateOf("") }
    var errorMessage by remember(plan.id) { mutableStateOf<String?>(null) }
    val methods = listOf(
        "CASH" to "نقدی",
        "CARD" to "کارت‌خوان / کارت‌به‌کارت",
        "TRANSFER" to "انتقال بانکی",
        "CHEQUE" to "چک",
        "OTHER" to "سایر"
    )
    val currencyLabel = if (plan.currencyCode == "IRR") "ریال" else plan.currencyCode
    val selectedBalance = selectedInstallment?.let { balances[it.id] ?: 0L } ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (selectedInstallment == null) "انتخاب قسط برای پرداخت" else "ثبت پرداخت قسط ${selectedInstallment!!.sequenceNumber}") },
        text = {
            Column(
                modifier = Modifier.height(440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                if (selectedInstallment == null) {
                    Text(
                        "قسط موردنظر را انتخاب کن. پرداخت در همان عملیات به قسط تخصیص داده می‌شود و پرداخت آزاد ایجاد نمی‌کند.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (payableInstallments.isEmpty()) {
                        Text("هیچ قسطی با مانده قابل پرداخت در این برنامه وجود ندارد.")
                    } else {
                        payableInstallments.forEach { installment ->
                            val balance = balances[installment.id] ?: 0L
                            TextButton(
                                onClick = {
                                    selectedInstallment = installment
                                    amountDraft = balance.toString()
                                    errorMessage = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "قسط ${installment.sequenceNumber}  •  سررسید ${formatPersianDate(installment.dueDate)}  •  مانده ${formatGroupedNumber(balance)} $currencyLabel"
                                )
                            }
                        }
                    }
                } else {
                    TextButton(onClick = {
                        selectedInstallment = null
                        errorMessage = null
                    }) { Text("انتخاب قسط دیگر") }
                    Text(
                        "مانده قابل پرداخت: ${formatGroupedNumber(selectedBalance)} $currencyLabel",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.titleSmall
                    )
                    OutlinedTextField(
                        value = amountDraft,
                        onValueChange = {
                            amountDraft = normalizeJalaliDigits(it).filter(Char::isDigit)
                            errorMessage = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("مبلغ پرداخت به $currencyLabel") },
                        supportingText = { Text("می‌توانی بخشی از مانده را پرداخت کنی.") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = dateDraft,
                        onValueChange = { dateDraft = it; errorMessage = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("تاریخ شمسی (اختیاری)") },
                        placeholder = { Text("۱۴۰۵/۰۱/۱۰") },
                        singleLine = true
                    )
                    Text("روش پرداخت", style = MaterialTheme.typography.labelLarge)
                    methods.forEach { (code, label) ->
                        TextButton(onClick = { methodCode = code }) {
                            Text((if (methodCode == code) "✓ " else "") + label)
                        }
                    }
                    OutlinedTextField(
                        value = referenceDraft,
                        onValueChange = { referenceDraft = it; errorMessage = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("شماره پیگیری / مرجع (اختیاری)") },
                        singleLine = true
                    )
                }
                errorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            if (selectedInstallment != null) {
                val amount = normalizeJalaliDigits(amountDraft).filter(Char::isDigit).toLongOrNull()
                TextButton(
                    enabled = amount != null && amount > 0L && amount <= selectedBalance,
                    onClick = {
                        val enteredAmount = normalizeJalaliDigits(amountDraft).filter(Char::isDigit).toLongOrNull()
                        val normalizedDate = dateDraft.trim().takeIf { it.isNotEmpty() }
                            ?.let(::normalizeJalaliDate)
                        when {
                            enteredAmount == null || enteredAmount <= 0L ->
                                errorMessage = "مبلغ پرداخت باید بیشتر از صفر باشد."
                            enteredAmount > selectedBalance ->
                                errorMessage = "مبلغ پرداخت از مانده قسط بیشتر است."
                            normalizedDate != null && !isValidJalaliDate(normalizedDate) ->
                                errorMessage = "تاریخ شمسی معتبر نیست."
                            else -> {
                                try {
                                    val installment = requireNotNull(selectedInstallment)
                                    val now = currentEpochMillis()
                                    val suffix = Random.nextInt(1000, 9999)
                                    val paymentId = "payment-$now-$suffix"
                                    val allocationId = "allocation-$now-$suffix"
                                    val methodLabel = methods.first { it.first == methodCode }.second
                                    repository.recordPaymentForInstallment(
                                        payment = NewPayment(
                                            id = paymentId,
                                            amountMinor = enteredAmount,
                                            currencyCode = plan.currencyCode,
                                            paymentDate = normalizedDate,
                                            recordedAt = now,
                                            methodCode = methodCode,
                                            methodLabel = methodLabel,
                                            transactionReference = referenceDraft.trim().takeIf { it.isNotEmpty() },
                                            createdAt = now
                                        ),
                                        allocation = NewPaymentAllocation(
                                            id = allocationId,
                                            paymentId = paymentId,
                                            planId = plan.id,
                                            installmentId = installment.id,
                                            chargeId = null,
                                            amountMinor = enteredAmount,
                                            createdAt = now
                                        )
                                    )
                                    onSuccess()
                                    onDismiss()
                                } catch (error: Exception) {
                                    errorMessage = error.message ?: "ثبت و تخصیص پرداخت انجام نشد."
                                }
                            }
                        }
                    }
                ) { Text("ثبت و تخصیص پرداخت") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
