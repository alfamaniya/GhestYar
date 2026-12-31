package com.alfamaniya.ghestyar.feature.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import com.alfamaniya.ghestyar.domain.repository.FinancialChargeSummary
import com.alfamaniya.ghestyar.domain.repository.FinancialLedgerRepository

@Composable
internal fun ChargeAllocationDialog(
    repository: FinancialLedgerRepository,
    charges: List<FinancialChargeSummary>,
    availableAmount: Long,
    onDismiss: () -> Unit,
    onSave: (FinancialChargeSummary, Long) -> Unit
) {
    var selected by remember { mutableStateOf<FinancialChargeSummary?>(null) }
    var amount by remember { mutableStateOf("") }
    val entered = amount.toLongOrNull() ?: 0L
    val maxAmount = selected?.let { minOf(availableAmount, it.balanceMinor) } ?: 0L
    val availableCharges = charges.filter { it.status == "ACTIVE" && it.effect == "ADD" && it.balanceMinor > 0L }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تخصیص پرداخت به هزینه") },
        text = {
            Column(
                modifier = Modifier.height(360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("اعتبار پرداخت: ${formatGroupedNumber(availableAmount)} ریال")
                availableCharges.forEach { charge ->
                    TextButton(
                        onClick = {
                            selected = charge
                            amount = minOf(availableAmount, charge.balanceMinor).toString()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            (if (selected?.id == charge.id) "✓ " else "") +
                                "${charge.title} — مانده ${formatGroupedNumber(charge.balanceMinor)} ریال"
                        )
                    }
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter(Char::isDigit) },
                    label = { Text("مبلغ تخصیص (حداکثر ${formatGroupedNumber(maxAmount)} ریال)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = selected != null && entered > 0L &&
                    entered <= availableAmount && entered <= (selected?.balanceMinor ?: 0L),
                onClick = { selected?.let { onSave(it, entered) } }
            ) { Text("تخصیص") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
