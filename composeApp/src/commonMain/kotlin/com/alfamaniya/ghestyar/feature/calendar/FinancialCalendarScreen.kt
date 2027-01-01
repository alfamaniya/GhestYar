package com.alfamaniya.ghestyar.feature.calendar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.alfamaniya.ghestyar.data.InstallmentItem
import com.alfamaniya.ghestyar.data.PlanItem
import com.alfamaniya.ghestyar.domain.repository.FinancialLedgerRepository

/**
 * Supplies ledger-derived balances directly to the calendar.
 * The legacy Installment.isPaid flag is not copied or read for calendar status.
 */
@Composable
fun FinancialCalendarScreen(
    installments: List<InstallmentItem>,
    plans: List<PlanItem>,
    financialLedgerRepository: FinancialLedgerRepository,
    selectedDate: String?,
    onSelectedDateChange: (String) -> Unit,
    onOpenDay: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val balancesByInstallment = remember(installments, plans, financialLedgerRepository) {
        plans.flatMap { plan ->
            financialLedgerRepository.getInstallmentBalances(plan.id)
        }.associate { it.installmentId to it.balanceMinor }
    }

    CalendarScreen(
        installments = installments,
        plans = plans,
        balancesByInstallment = balancesByInstallment,
        selectedDate = selectedDate,
        onSelectedDateChange = onSelectedDateChange,
        onOpenDay = onOpenDay,
        modifier = modifier
    )
}
