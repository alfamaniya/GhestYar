package com.alfamaniya.ghestyar.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InstallmentPlanSummaryTest {
    @Test
    fun summaryUsesActualRowsAndCalculatesPaidAndRemainingAmounts() {
        val installments = listOf(
            installment(id = "paid", sequence = 1, dueDate = "1405/01/01", amount = 1_000, paid = true),
            installment(id = "late-sequence", sequence = 2, dueDate = "۱۴۰۵/۰۲/۲۰", amount = 2_000),
            installment(id = "earlier-date", sequence = 3, dueDate = "1405/02/15", amount = 3_000),
            installment(id = "other-plan", planId = "another-plan", sequence = 1, dueDate = "1405/02/11", amount = 99_000)
        )

        val summary = summarizeInstallmentPlan("plan-1", installments, "۱۴۰۵/۰۲/۱۰")

        assertEquals(3, summary.totalCount)
        assertEquals(1, summary.paidCount)
        assertEquals(2, summary.remainingCount)
        assertEquals(6_000L, summary.totalAmountMinor)
        assertEquals(1_000L, summary.paidAmountMinor)
        assertEquals(5_000L, summary.remainingAmountMinor)
        assertNull(summary.uniformInstallmentAmountMinor)
        assertEquals(5L, summary.daysUntilNextDue)
        assertEquals(InstallmentPlanStatus.IN_PROGRESS, summary.status)
        assertEquals(1f / 3f, summary.progress)
    }

    @Test
    fun summaryReportsUniformInstallmentAmountAndTodayAsNextDue() {
        val installments = listOf(
            installment(id = "paid", sequence = 1, dueDate = "1405/02/01", amount = 500, paid = true),
            installment(id = "unpaid", sequence = 2, dueDate = "1405/02/10", amount = 500)
        )

        val summary = summarizeInstallmentPlan("plan-1", installments, "1405/02/10")

        assertEquals(500L, summary.uniformInstallmentAmountMinor)
        assertEquals(0L, summary.daysUntilNextDue)
        assertEquals(0.5f, summary.progress)
        assertTrue(summary.hasUnpaidInstallments)
    }

    @Test
    fun settledPlanHasNoNextDueDateAndFullProgress() {
        val installments = listOf(
            installment(id = "one", sequence = 1, dueDate = "1405/01/01", amount = 700, paid = true),
            installment(id = "two", sequence = 2, dueDate = "1405/02/01", amount = 800, paid = true)
        )

        val summary = summarizeInstallmentPlan("plan-1", installments, "1405/02/10")

        assertEquals(InstallmentPlanStatus.SETTLED, summary.status)
        assertEquals(0, summary.remainingCount)
        assertEquals(0L, summary.remainingAmountMinor)
        assertNull(summary.daysUntilNextDue)
        assertEquals(1f, summary.progress)
    }

    @Test
    fun emptyPlanDoesNotDivideByZeroOrAppearSettled() {
        val summary = summarizeInstallmentPlan("plan-1", emptyList(), "1405/02/10")

        assertEquals(InstallmentPlanStatus.EMPTY, summary.status)
        assertEquals(0, summary.totalCount)
        assertEquals(0f, summary.progress)
        assertEquals(0L, summary.totalAmountMinor)
        assertNull(summary.uniformInstallmentAmountMinor)
        assertNull(summary.daysUntilNextDue)
    }

    private fun installment(
        id: String,
        planId: String = "plan-1",
        sequence: Long,
        dueDate: String,
        amount: Long,
        paid: Boolean = false
    ) = InstallmentItem(
        id = id,
        planId = planId,
        sequenceNumber = sequence,
        dueDate = dueDate,
        amountMinor = amount,
        isPaid = paid
    )
}
