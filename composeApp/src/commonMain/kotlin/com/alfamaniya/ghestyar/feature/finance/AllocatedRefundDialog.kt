package com.alfamaniya.ghestyar.feature.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.format.formatGroupedNumber
import com.alfamaniya.ghestyar.domain.repository.FinancialPaymentSummary
import com.alfamaniya.ghestyar.domain.repository.RefundableAllocation

@Composable
internal fun AllocatedRefundDialog(
    payment: FinancialPaymentSummary,
    allocations: List<RefundableAllocation>,
    onDismiss: () -> Unit,
    onSave: (Long, String, String, String, Map<String, Long>) -> Unit
) {
    val reversalAmounts = remember(payment.id) { mutableStateMapOf<String, String>() }
    var freeAmount by remember(payment.id) { mutableStateOf("0") }
    var date by remember(payment.id) { mutableStateOf("") }
    var referenceNumber by remember(payment.id) { mutableStateOf("") }
    var reason by remember(payment.id) { mutableStateOf("") }

    val parsedReversals = allocations.mapNotNull { allocation ->
        val amount = reversalAmounts[allocation.allocationId]?.toLongOrNull() ?: 0L
        if (amount > 0L) allocation.allocationId to amount else null
    }.toMap()
    val invalidReversal = allocations.any { allocation ->
        val raw = reversalAmounts[allocation.allocationId]
        raw != null && raw.isNotBlank() &&
            ((raw.toLongOrNull() ?: Long.MAX_VALUE) > allocation.remainingAmountMinor)
    }
    val free = freeAmount.toLongOrNull() ?: -1L
    val reversedTotal = parsedReversals.values.fold(0L) { sum, amount ->
        if (amount > Long.MAX_VALUE - sum) Long.MAX_VALUE else sum + amount
    }
    val total = if (free >= 0L && reversedTotal <= Long.MAX_VALUE - free) reversedTotal + free else Long.MAX_VALUE

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("بازپرداخت وجه") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("مانده آزاد پرداخت: ${formatGroupedNumber(payment.unallocatedAmountMinor)} ریال")
                if (allocations.isEmpty()) {
                    Text("برای این پرداخت تخصیص قابل برگشتی وجود ندارد؛ بازپرداخت فقط از مانده آزاد انجام می‌شود.")
                } else {
                    Text("برای هر تخصیص، مبلغی را که باید به آن برگردد وارد کن. می‌توانی چند تخصیص را انتخاب کنی.")
                    allocations.forEach { allocation ->
                        Text("تخصیص ${allocation.allocationId.takeLast(8)} — مانده قابل برگشت ${formatGroupedNumber(allocation.remainingAmountMinor)} ریال")
                        OutlinedTextField(
                            value = reversalAmounts[allocation.allocationId].orEmpty(),
                            onValueChange = { value -> reversalAmounts[allocation.allocationId] = value.filter(Char::isDigit) },
                            label = { Text("مبلغ برگشت از این تخصیص (ریال)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                OutlinedTextField(
                    value = freeAmount,
                    onValueChange = { freeAmount = it.filter(Char::isDigit) },
                    label = { Text("بازپرداخت از مانده آزاد (حداکثر ${formatGroupedNumber(payment.unallocatedAmountMinor)} ریال)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("تاریخ شمسی (اختیاری)") }, singleLine = true)
                OutlinedTextField(value = referenceNumber, onValueChange = { referenceNumber = it }, label = { Text("شماره مرجع بازپرداخت (اختیاری)") }, singleLine = true)
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("دلیل (اختیاری)") }, singleLine = true)
                Text("جمع بازپرداخت: ${formatGroupedNumber(total)} ریال", style = MaterialTheme.typography.titleSmall)
                if (invalidReversal || free < 0L || free > payment.unallocatedAmountMinor) {
                    Text("مبلغ واردشده معتبر نیست یا از مانده قابل برگشت بیشتر است.", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = total > 0L && total < Long.MAX_VALUE && !invalidReversal &&
                    free >= 0L && free <= payment.unallocatedAmountMinor,
                onClick = { onSave(free, date, referenceNumber, reason, parsedReversals) }
            ) { Text("ثبت بازپرداخت") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
