package com.alfamaniya.ghestyar.feature.calendar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.alfamaniya.ghestyar.data.InstallmentItem
import com.alfamaniya.ghestyar.data.PlanItem
import com.alfamaniya.ghestyar.domain.repository.FinancialLedgerRepository

/**
 * Adapts the existing calendar presentation to financial-ledger balances.
 * The legacy isPaid flag is never used as a source of current settlement state.
 */
@Composable
fun FinancialCalendarScreen(
    installments: List<InstallmentItem>,
    plans: List<PlanItem>,
    financialLedgerRepository: FinancialLedgerRepository,
    modifier: Modifier = Modifier
) {
    val financialInstallments = remember(installments, plans) {
        val balances = plans
            .flatMap { plan -> financialLedgerRepository.getInstallmentBalances(plan.id) }
            .associate { it.installmentId to it.balanceMinor }

        installments.map { installment ->
            val balance = balances[installment.id] ?: installment.amountMinor
            installment.copy(isPaid = balance <= 0L)
        }
    }

    CalendarScreen(
        installments = financialInstallments,
        plans = plans,
        modifier = modifier
    )
}
