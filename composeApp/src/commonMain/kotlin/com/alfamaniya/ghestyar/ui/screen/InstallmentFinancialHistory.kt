package com.alfamaniya.ghestyar.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDigits
import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.repository.FinancialInstallmentHistoryEntry
import com.alfamaniya.ghestyar.domain.repository.FinancialLedgerRepository
import com.alfamaniya.ghestyar.domain.repository.NewInstallmentAllocationCorrection
import kotlin.random.Random

@Composable
internal fun InstallmentFinancialHistorySection(
    installment: InstallmentItem,
    installments: List<InstallmentItem>,
    repository: FinancialLedgerRepository,
    onChanged: () -> Unit
) {
    var expanded by remember(installment.id) { mutableStateOf(false) }
    var refreshKey by remember(installment.id) { mutableStateOf(0) }
    var selectedAllocation by remember(installment.id) {
        mutableStateOf<FinancialInstallmentHistoryEntry?>(null)
    }
    var errorMessage by remember(installment.id) { mutableStateOf<String?>(null) }
    val entries = remember(installment.id, expanded, refreshKey) {
        if (expanded) repository.getInstallmentHistory(installment.id) else emptyList()
    }
    val balances = remember(installment.planId, expanded, refreshKey) {
        if (expanded) repository.getInstallmentBalances(installment.planId)
            .associate { it.installmentId to it.balanceMinor }
        else emptyMap()
    }

    TextButton(onClick = { expanded = !expanded; errorMessage = null }) {
        Text(if (expanded) "بستن تاریخچه مالی" else "مشاهده تاریخچه مالی")
    }

    if (expanded) {
        if (entries.isEmpty()) {
            Text(
                "برای این قسط هنوز رویداد مالی ثبت نشده است.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                entries.forEach { entry ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(entry.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${formatGroupedNumber(entry.amountMinor)} ${entry.currencyCode}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (entry.eventType == "REFUND" || entry.eventType == "CORRECTION" ||
                                    entry.eventType == "REALLOCATION") MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.primary
                            )
                        }
                        entry.eventDate?.takeIf { it.isNotBlank() }?.let {
                            Text("تاریخ: ${formatPersianDate(it)}", style = MaterialTheme.typography.bodySmall)
                        }
                        entry.description?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall)
                        }
                        entry.referenceNumber?.takeIf { it.isNotBlank() }?.let {
                            Text("مرجع: $it", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            when (entry.status) {
                                "CONFIRMED" -> "وضعیت: تأییدشده"
                                "VOIDED" -> "وضعیت: باطل‌شده"
                                "ACTIVE" -> "وضعیت: فعال"
                                else -> "وضعیت: ${entry.status}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (entry.status == "VOIDED") MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (entry.eventType == "ALLOCATION" && entry.status == "CONFIRMED" &&
                            entry.remainingAmountMinor > 0L && entry.allocationId != null
                        ) {
                            Text(
                                "مانده این تخصیص: ${formatGroupedNumber(entry.remainingAmountMinor)} ${entry.currencyCode}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { selectedAllocation = entry },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("اصلاح یا انتقال این تخصیص")
                            }
                        }
                    }
                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
        errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }

    selectedAllocation?.let { allocation ->
        AllocationCorrectionDialog(
            source = installment,
            allocation = allocation,
            installments = installments,
            balances = balances,
            onDismiss = { selectedAllocation = null },
            onSave = { amount, reasonCode, targetInstallmentId ->
                try {
                    val now = currentEpochMillis()
                    val suffix = Random.nextInt(1000, 9999)
                    repository.correctInstallmentAllocation(
                        NewInstallmentAllocationCorrection(
                            reversalId = "allocation-reversal-$now-$suffix",
                            allocationId = requireNotNull(allocation.allocationId),
                            amountMinor = amount,
                            reasonCode = reasonCode,
                            targetInstallmentId = targetInstallmentId,
                            replacementAllocationId = if (reasonCode == "REALLOCATION") {
                                "allocation-replacement-$now-$suffix"
                            } else null,
                            createdAt = now,
                            createdByDeviceId = "device-local"
                        )
                    )
                    selectedAllocation = null
                    errorMessage = null
                    onChanged()
                    refreshKey++
                } catch (error: Exception) {
                    errorMessage = error.message?.takeIf { it.isNotBlank() }
                        ?: "اصلاح تخصیص انجام نشد."
                }
            }
        )
    }
}

@Composable
private fun AllocationCorrectionDialog(
    source: InstallmentItem,
    allocation: FinancialInstallmentHistoryEntry,
    installments: List<InstallmentItem>,
    balances: Map<String, Long>,
    onDismiss: () -> Unit,
    onSave: (Long, String, String?) -> Unit
) {
    var reasonCode by remember(allocation.eventId) { mutableStateOf("CORRECTION") }
    var amountDraft by remember(allocation.eventId) {
        mutableStateOf(allocation.remainingAmountMinor.toString())
    }
    var targetInstallmentId by remember(allocation.eventId) { mutableStateOf<String?>(null) }
    var validationMessage by remember(allocation.eventId) { mutableStateOf<String?>(null) }
    val amount = amountDraft.toLongOrNull()
    val targets = installments.filter {
        it.planId == source.planId && it.id != source.id && (balances[it.id] ?: 0L) > 0L
    }
    val targetBalance = targetInstallmentId?.let { balances[it] } ?: 0L
    val validAmount = amount != null && amount > 0L &&
        amount <= allocation.remainingAmountMinor &&
        (reasonCode != "REALLOCATION" || (targetInstallmentId != null && amount <= targetBalance))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("اصلاح تخصیص پرداخت") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("مبلغ باقی‌مانده در تخصیص: ${formatGroupedNumber(allocation.remainingAmountMinor)} ${allocation.currencyCode}")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        reasonCode = "CORRECTION"
                        targetInstallmentId = null
                        validationMessage = null
                    }) {
                        Text(if (reasonCode == "CORRECTION") "✓ بازگرداندن به مانده آزاد" else "بازگرداندن به مانده آزاد")
                    }
                    TextButton(onClick = {
                        reasonCode = "REALLOCATION"
                        validationMessage = null
                    }) {
                        Text(if (reasonCode == "REALLOCATION") "✓ انتقال به قسط دیگر" else "انتقال به قسط دیگر")
                    }
                }
                Text(
                    if (reasonCode == "CORRECTION") {
                        "مبلغ انتخاب‌شده از این تخصیص خارج و به مانده تخصیص‌نیافته همان پرداخت برمی‌گردد؛ بازپرداخت وجه ثبت نمی‌شود."
                    } else {
                        "مبلغ انتخاب‌شده از این قسط خارج و در همین تراکنش به قسط دیگری از همین برنامه تخصیص داده می‌شود."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = amountDraft,
                    onValueChange = { amountDraft = normalizeJalaliDigits(it).filter(Char::isDigit); validationMessage = null },
                    label = { Text("مبلغ اصلاح (حداکثر ${formatGroupedNumber(allocation.remainingAmountMinor)})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (reasonCode == "REALLOCATION") {
                    Text("قسط مقصد", style = MaterialTheme.typography.labelLarge)
                    if (targets.isEmpty()) {
                        Text(
                            "قسط دیگری با مانده مثبت در این برنامه وجود ندارد.",
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        targets.forEach { target ->
                            val balance = balances[target.id] ?: 0L
                            TextButton(
                                onClick = { targetInstallmentId = target.id; validationMessage = null },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    (if (targetInstallmentId == target.id) "✓ " else "") +
                                        "قسط ${target.sequenceNumber} — مانده ${formatGroupedNumber(balance)} ${allocation.currencyCode}"
                                )
                            }
                        }
                    }
                }
                validationMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = validAmount,
                onClick = {
                    if (!validAmount || amount == null) {
                        validationMessage = "مبلغ یا قسط مقصد معتبر نیست."
                    } else {
                        onSave(amount, reasonCode, targetInstallmentId)
                    }
                }
            ) { Text(if (reasonCode == "REALLOCATION") "انتقال و ثبت" else "اصلاح و ثبت") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
