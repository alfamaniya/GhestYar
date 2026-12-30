package com.alfamaniya.ghestyar.domain.model

/**
 * A single scheduled payment belonging to an installment plan.
 */
data class InstallmentItem(
    val id: String,
    val planId: String,
    val sequenceNumber: Long,
    val dueDate: String,
    val amountMinor: Long,
    val isPaid: Boolean,
    /** Optional user-defined short note; does not affect installment identity or calculations. */
    val description: String? = null
)
