package com.alfamaniya.ghestyar.data.repository

import com.alfamaniya.ghestyar.database.GhestYarDatabase
import com.alfamaniya.ghestyar.domain.date.normalizeOptionalJalaliDate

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
        val normalizedRefundDate = normalizeOptionalJalaliDate(refund.refundDate, "بازپرداخت")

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

        require(refund.id.isNotBlank() && refund.paymentId.isNotBlank()) {
            "Refund and payment identifiers must not be blank."
        }
        require(refund.currencyCode.isNotBlank()) { "Refund currency must not be blank." }
        require(allocationReversals.all {
            it.id.isNotBlank() && it.paymentAllocationId.isNotBlank() &&
                it.createdByDeviceId.isNotBlank()
        }) { "Reversal identifiers must not be blank." }
        require(allocationReversals.map { it.id }.distinct().size == allocationReversals.size) {
            "Reversal identifiers must be unique within one refund."
        }
        require(allocationReversals.map { it.paymentAllocationId }.distinct().size == allocationReversals.size) {
            "Each allocation may appear only once in a refund."
        }

        database.transaction {
            val existingRefund = database.financialLedgerQueries
                .selectPaymentRefundById(refund.id).executeAsOneOrNull()
            if (existingRefund != null) {
                require(
                    existingRefund.id == refund.id &&
                        existingRefund.paymentId == refund.paymentId &&
                        existingRefund.amountMinor == refund.amountMinor &&
                        existingRefund.currencyCode == refund.currencyCode &&
                        existingRefund.refundDate == normalizedRefundDate &&
                        existingRefund.recordedAt == refund.recordedAt &&
                        existingRefund.referenceNumber == refund.referenceNumber &&
                        existingRefund.status == "CONFIRMED" &&
                        existingRefund.reason == refund.reason &&
                        existingRefund.createdAt == refund.createdAt
                ) { "Refund identifier was already used with a different payload." }

                val existingReversals = database.financialLedgerQueries
                    .selectPaymentRefundReversals(refund.id).executeAsList().sortedBy { it.id }
                val requestedReversals = allocationReversals.sortedBy { it.id }
                require(existingReversals.size == requestedReversals.size) {
                    "Refund identifier was already used with a different reversal set."
                }
                requestedReversals.zip(existingReversals).forEach { (requested, existing) ->
                    require(
                        existing.id == requested.id &&
                            existing.paymentId == refund.paymentId &&
                            existing.paymentAllocationId == requested.paymentAllocationId &&
                            existing.refundId == refund.id &&
                            existing.amountMinor == requested.amountMinor &&
                            existing.reasonCode == "REFUND" &&
                            existing.createdAt == requested.createdAt &&
                            existing.createdByDeviceId == requested.createdByDeviceId
                    ) { "Reversal identifier was already used with a different payload." }
                }
                return@transaction
            }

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
