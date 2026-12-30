package com.alfamaniya.ghestyar.domain.model

import com.alfamaniya.ghestyar.domain.date.epochDayOfMonthStart
import com.alfamaniya.ghestyar.domain.date.isValidJalaliDate
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDate

/** A derived, read-only summary of one plan and its actual installment rows. */
data class InstallmentPlanSummary(
    val totalCount: Int,
    val paidCount: Int,
    val remainingCount: Int,
    val totalAmountMinor: Long,
    val paidAmountMinor: Long,
    val remainingAmountMinor: Long,
    val uniformInstallmentAmountMinor: Long?,
    val hasUnpaidInstallments: Boolean,
    val daysUntilNextDue: Long?,
    val status: InstallmentPlanStatus
) {
    val progress: Float
        get() = if (totalCount == 0) 0f else paidCount.toFloat() / totalCount.toFloat()
}

enum class InstallmentPlanStatus {
    EMPTY,
    NOT_STARTED,
    IN_PROGRESS,
    SETTLED
}

/**
 * Derives card metrics from the same installment rows used by the rest of the app.
 * The plan amount is the sum of scheduled installment amounts; no separate loan-principal
 * field currently exists in the persisted domain model.
 */
fun summarizeInstallmentPlan(
    planId: String,
    installments: List<InstallmentItem>,
    todayJalaliDate: String
): InstallmentPlanSummary {
    val planInstallments = installments.filter { it.planId == planId }
    val paidInstallments = planInstallments.filter { it.isPaid }
    val unpaidInstallments = planInstallments.filterNot { it.isPaid }
    val amounts = planInstallments.map { it.amountMinor }.distinct()
    val todayEpochDay = jalaliEpochDay(todayJalaliDate)
    val nextDueEpochDay = unpaidInstallments
        .mapNotNull { jalaliEpochDay(it.dueDate) }
        .minOrNull()

    return InstallmentPlanSummary(
        totalCount = planInstallments.size,
        paidCount = paidInstallments.size,
        remainingCount = unpaidInstallments.size,
        totalAmountMinor = planInstallments.sumOf { it.amountMinor },
        paidAmountMinor = paidInstallments.sumOf { it.amountMinor },
        remainingAmountMinor = unpaidInstallments.sumOf { it.amountMinor },
        uniformInstallmentAmountMinor = amounts.singleOrNull(),
        hasUnpaidInstallments = unpaidInstallments.isNotEmpty(),
        daysUntilNextDue = if (todayEpochDay != null && nextDueEpochDay != null) {
            nextDueEpochDay - todayEpochDay
        } else {
            null
        },
        status = when {
            planInstallments.isEmpty() -> InstallmentPlanStatus.EMPTY
            unpaidInstallments.isEmpty() -> InstallmentPlanStatus.SETTLED
            paidInstallments.isEmpty() -> InstallmentPlanStatus.NOT_STARTED
            else -> InstallmentPlanStatus.IN_PROGRESS
        }
    )
}

private fun jalaliEpochDay(value: String): Long? {
    val normalized = normalizeJalaliDate(value)
    if (!isValidJalaliDate(normalized)) return null

    val parts = normalized.split("/")
    val year = parts[0].toIntOrNull() ?: return null
    val month = parts[1].toIntOrNull() ?: return null
    val day = parts[2].toIntOrNull() ?: return null
    return epochDayOfMonthStart(year, month) + day - 1L
}
