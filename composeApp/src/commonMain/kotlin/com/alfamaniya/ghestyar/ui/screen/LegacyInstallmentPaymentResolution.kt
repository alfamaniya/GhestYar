package com.alfamaniya.ghestyar.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.repository.FinancialLedgerRepository
import com.alfamaniya.ghestyar.domain.repository.FinancialPaymentSummary

/**
 * Makes the historical isPaid marker visible without treating it as ledger evidence.
 * Reconciliation can only point to an existing, confirmed payment already allocated
 * to this installment; this UI never creates a Payment or invents its date.
 */
@Composable
internal fun LegacyInstallmentPaymentResolutionSection(
    installment: InstallmentItem,
    repository: FinancialLedgerRepository,
    installmentBalanceMinor: Long,
    onChanged: () -> Unit
) {
    var refreshKey by remember(installment.id) { mutableIntStateOf(0) }
    var showPaymentPicker by remember(installment.id) { mutableStateOf(false) }
    var showRejectConfirmation by remember(installment.id) { mutableStateOf(false) }
    var errorMessage by remember(installment.id) { mutableStateOf<String?>(null) }

    val legacyState = remember(installment.id, refreshKey) {
        repository.getLegacyInstallmentPaymentStates(installment.planId)
            .firstOrNull { it.installmentId == installment.id }
    }
    if (legacyState == null) return

    val eligiblePayments = remember(installment.id, refreshKey) {
        if (installmentBalanceMinor != 0L) {
            emptyList()
        } else {
            val linkedPaymentIds = repository.getInstallmentHistory(installment.id)
                .asSequence()
                .filter {
                    it.eventType == "ALLOCATION" &&
                        it.status == "CONFIRMED" &&
                        it.remainingAmountMinor > 0L
                }
                .mapNotNull { it.paymentId }
                .toSet()
            repository.getPayments()
                .filter { it.id in linkedPaymentIds && it.status == "CONFIRMED" }
                .sortedByDescending { it.recordedAt }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        when (legacyState.resolutionStatus) {
            "PENDING" -> {
                Text(
                    "علامت پرداخت قدیمی نیاز به بررسی دارد",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error
                )
                Text(
                    "این قسط در نسخه قبلی پرداخت‌شده علامت خورده است؛ این علامت به‌تنهایی پرداخت مالی محسوب نمی‌شود و مانده را صفر نمی‌کند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (installmentBalanceMinor == 0L && eligiblePayments.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { showPaymentPicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("تطبیق با پرداخت ثبت‌شده")
                    }
                } else {
                    Text(
                        if (installmentBalanceMinor != 0L) {
                            "برای تأیید، ابتدا پرداخت واقعی را از مسیر دفتر مالی ثبت و به این قسط تخصیص بده."
                        } else {
                            "مانده قسط صفر است، اما پرداخت تأییدشده و تخصیص‌یافته‌ای برای تطبیق پیدا نشد."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = { showRejectConfirmation = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("رد علامت پرداخت قدیمی")
                }
            }

            "CONFIRMED" -> {
                Text(
                    "علامت قدیمی با پرداخت ثبت‌شده تطبیق داده شد · " +
                        (legacyState.resolvedPaymentId ?: "شناسه نامشخص"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            "REJECTED" -> {
                Text(
                    "علامت پرداخت قدیمی رد شده است؛ وضعیت قسط فقط از دفتر مالی محاسبه می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            else -> {
                Text(
                    "وضعیت علامت قدیمی ناشناخته است: " + legacyState.resolutionStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }

    if (showPaymentPicker) {
        AlertDialog(
            onDismissRequest = { showPaymentPicker = false },
            title = { Text("انتخاب پرداخت ثبت‌شده") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "یکی از پرداخت‌های تأییدشده‌ای را انتخاب کن که از قبل به همین قسط تخصیص دارد. هیچ پرداخت یا تاریخی در این مرحله ساخته نمی‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    eligiblePayments.forEach { payment ->
                        TextButton(
                            onClick = {
                                try {
                                    repository.confirmLegacyInstallmentPaymentState(
                                        installment.id,
                                        payment.id
                                    )
                                    showPaymentPicker = false
                                    errorMessage = null
                                    refreshKey++
                                    onChanged()
                                } catch (error: Exception) {
                                    errorMessage = error.message?.takeIf { it.isNotBlank() }
                                        ?: "تطبیق پرداخت انجام نشد."
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(payment.displayForLegacyResolution())
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPaymentPicker = false }) { Text("بستن") }
            }
        )
    }

    if (showRejectConfirmation) {
        AlertDialog(
            onDismissRequest = { showRejectConfirmation = false },
            title = { Text("رد علامت پرداخت قدیمی") },
            text = {
                Text(
                    "فقط نشانگر قدیمی این قسط به وضعیت «ردشده» تغییر می‌کند. هیچ پرداخت، تخصیص یا سابقه مالی حذف یا ایجاد نخواهد شد."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        try {
                            repository.rejectLegacyInstallmentPaymentState(installment.id)
                            showRejectConfirmation = false
                            errorMessage = null
                            refreshKey++
                            onChanged()
                        } catch (error: Exception) {
                            errorMessage = error.message?.takeIf { it.isNotBlank() }
                                ?: "رد علامت قدیمی انجام نشد."
                        }
                    }
                ) { Text("تأیید رد علامت") }
            },
            dismissButton = {
                TextButton(onClick = { showRejectConfirmation = false }) { Text("انصراف") }
            }
        )
    }
}

private fun FinancialPaymentSummary.displayForLegacyResolution(): String {
    val date = paymentDate?.takeIf { it.isNotBlank() }?.let(::formatPersianDate)
        ?: "بدون تاریخ"
    val method = methodLabel?.takeIf { it.isNotBlank() }
        ?: methodCode?.takeIf { it.isNotBlank() }
        ?: "روش ثبت نشده"
    val reference = transactionReference?.takeIf { it.isNotBlank() }?.let { " · مرجع " + it }.orEmpty()
    return formatGroupedNumber(amountMinor) + " " + currencyCode + " · " + date + " · " + method + reference
}
