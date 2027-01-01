package com.alfamaniya.ghestyar.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.format.formatPersianDate
import com.alfamaniya.ghestyar.domain.date.addJalaliMonths
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDigits
import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.model.PlanItem

@Composable
fun AddInstallmentsToPlanDialog(
    plan: PlanItem,
    existingInstallments: List<InstallmentItem>,
    onDismiss: () -> Unit,
    onConfirm: (count: Int, amountMinor: Long?) -> Boolean
) {
    var countDraft by remember(plan.id) { mutableStateOf("") }
    var amountDraft by remember(plan.id) { mutableStateOf(plan.defaultAmountMinor?.toString().orEmpty()) }
    var errorMessage by remember(plan.id) { mutableStateOf<String?>(null) }
    val lastInstallment = existingInstallments.maxByOrNull { it.sequenceNumber }
    val firstNewDueDate = remember(plan.id, existingInstallments) {
        runCatching {
            addJalaliMonths(
                lastInstallment?.dueDate ?: plan.firstDueDate,
                if (lastInstallment == null) 0 else 1
            )
        }.getOrNull()
    }
    val lastSequence = lastInstallment?.sequenceNumber ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("افزودن قسط به «${plan.title}»") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "قسط‌های جدید پس از آخرین شماره اضافه می‌شوند. اقساط قبلی و پرداخت‌های ثبت‌شده تغییر نمی‌کنند.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = countDraft,
                    onValueChange = {
                        countDraft = normalizeJalaliDigits(it).filter(Char::isDigit)
                        errorMessage = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("تعداد قسط جدید (۱ تا ۶۰۰)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = amountDraft,
                    onValueChange = {
                        amountDraft = normalizeJalaliDigits(it).filter(Char::isDigit)
                        errorMessage = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("مبلغ هر قسط به ریال") },
                    supportingText = {
                        Text("در صورت خالی‌بودن، مبلغ پیش‌فرض برنامه استفاده می‌شود.")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Text(
                    firstNewDueDate?.let { "اولین سررسید جدید: ${formatPersianDate(it)}؛ سررسیدهای بعدی ماهانه هستند." }
                        ?: "تاریخ سررسید برنامه یا آخرین قسط معتبر نیست.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "آخرین شماره ثبت‌شده: $lastSequence از سقف ۶۰۰",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                errorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val count = countDraft.toIntOrNull()
                val amount = amountDraft.takeIf { it.isNotBlank() }?.toLongOrNull()
                when {
                    count == null || count !in 1..600 -> errorMessage = "تعداد قسط جدید باید بین ۱ تا ۶۰۰ باشد."
                    amountDraft.isNotBlank() && amount == null -> errorMessage = "مبلغ واردشده معتبر نیست."
                    else -> {
                        try {
                            if (onConfirm(count, amount)) onDismiss()
                        } catch (error: Exception) {
                            errorMessage = error.message ?: "افزودن اقساط انجام نشد."
                        }
                    }
                }
            }) { Text("افزودن اقساط") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
