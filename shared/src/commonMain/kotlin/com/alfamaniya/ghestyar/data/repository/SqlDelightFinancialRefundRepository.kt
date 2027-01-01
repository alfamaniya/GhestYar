package com.alfamaniya.ghestyar.data.repository

import com.alfamaniya.ghestyar.database.GhestYarDatabase
import com.alfamaniya.ghestyar.domain.date.isValidJalaliDate
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDate

/**
 * Immutable input for a confirmed refund.
 *
 * The repository always writes the refund with status CONFIRMED. A refund of
 * unallocated payment money may have no allocation reversals.
 */
data class ConfirmedPaymentRefund(
    val id: String,
    val paymentId: String,
    val amountMinor: Long,
    val currencyCode: String,
    val refundDate: String?,
    val recordedAt: Long,
    val referenceNumber: String?,
    val reason: String?,
    val createdAt: Long
)

/** Part of a refund that reverses money previously assigned to an allocation. */
data class RefundAllocationReversal(
    val id: String,
    val paymentAllocationId: String,
    val amountMinor: Long,
    val createdAt: Long,
    val createdByDeviceId: String
)

/**
 * Coordinates the two writes that make up a refund.
 *
 * The PaymentRefund and all related PaymentAllocationReversal rows are committed
 * in one SQLite transaction. If any row violates a database constraint, the
 * entire operation rolls back. The sum of reversals may be lower than the refund
 * amount when part (or all) of the refund comes from unallocated payment money.
 */
class SqlDelightFinancialRefundRepository(
    private val database: GhestYarDatabase
) {
    fun recordConfirmedRefund(
        refund: ConfirmedPaymentRefund,
        allocationReversals: List<RefundAllocationReversal>
    ) {
        require(refund.amountMinor > 0L) {
            "Refund amount must be greater than zero."
        }
        val normalizedRefundDate = refund.refundDate
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let(::normalizeJalaliDate)
        require(normalizedRefundDate == null || isValidJalaliDate(normalizedRefundDate)) {
            "Refund date must be a valid Jalali date."
        }

        var reversedAmount = 0L
        allocationReversals.forEach { reversal ->
            require(reversal.amountMinor > 0L) {
                "Reversal amount must be greater than zero."
            }
            require(reversal.amountMinor <= refund.amountMinor - reversedAmount) {
                "Total allocation reversals cannot exceed the refund amount."
            }
            reversedAmount += reversal.amountMinor
        }

        database.transaction {
            database.financialLedgerQueries.insertPaymentRefund(
                refund.id,
                refund.paymentId,
                refund.amountMinor,
                refund.currencyCode,
                normalizedRefundDate,
                refund.recordedAt,
                refund.referenceNumber,
                "CONFIRMED",
                refund.reason,
                refund.createdAt
            )

            allocationReversals.forEach { reversal ->
                database.financialLedgerQueries.insertPaymentAllocationReversal(
                    reversal.id,
                    refund.paymentId,
                    reversal.paymentAllocationId,
                    refund.id,
                    reversal.amountMinor,
                    "REFUND",
                    reversal.createdAt,
                    reversal.createdByDeviceId
                )
            }
        }
    }
}