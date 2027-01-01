package com.alfamaniya.ghestyar.domain.repository

data class NewPayment(
    val id: String,
    val amountMinor: Long,
    val currencyCode: String,
    val paymentDate: String?,
    val recordedAt: Long,
    val methodCode: String?,
    val methodLabel: String?,
    val transactionReference: String?,
    val createdAt: Long,
    /** Optional stable key supplied by an importer or caller retrying the same logical payment. */
    val idempotencyScope: String? = null,
    val idempotencyKey: String? = null
)

data class NewPaymentAllocation(
    val id: String,
    val paymentId: String,
    val planId: String,
    val installmentId: String?,
    val chargeId: String?,
    val amountMinor: Long,
    val createdAt: Long
)

data class NewInstallmentCharge(
    val id: String,
    val planId: String,
    val installmentId: String?,
    val type: String,
    val effect: String,
    val title: String,
    val amountMinor: Long,
    val effectiveDate: String,
    val description: String?,
    val createdAt: Long,
    val modifiedAt: Long
)

data class FinancialPaymentSummary(
    val id: String,
    val amountMinor: Long,
    val currencyCode: String,
    val paymentDate: String?,
    val recordedAt: Long,
    val status: String,
    val source: String,
    val unallocatedAmountMinor: Long,
    val methodCode: String? = null,
    val methodLabel: String? = null,
    val transactionReference: String? = null,
    val voidReason: String? = null
)

data class FinancialRefundSummary(
    val id: String,
    val paymentId: String,
    val amountMinor: Long,
    val currencyCode: String,
    val refundDate: String?,
    val recordedAt: Long,
    val status: String,
    val referenceNumber: String?,
    val reason: String?
)

data class FinancialChargeSummary(
    val id: String,
    val planId: String,
    val installmentId: String?,
    val type: String,
    val effect: String,
    val title: String,
    val amountMinor: Long,
    val effectiveDate: String,
    val status: String,
    val description: String?,
    val balanceMinor: Long
)

data class FinancialInstallmentHistoryEntry(
    val eventId: String,
    val eventType: String,
    val amountMinor: Long,
    val currencyCode: String,
    val eventDate: String?,
    val recordedAt: Long,
    val status: String,
    val title: String,
    val description: String?,
    val referenceNumber: String?,
    val paymentId: String?,
    val allocationId: String?,
    val remainingAmountMinor: Long
)

data class RefundableAllocation(
    val allocationId: String,
    val remainingAmountMinor: Long
)

data class NewRefundReversal(
    val id: String,
    val allocationId: String,
    val amountMinor: Long,
    val createdAt: Long,
    val createdByDeviceId: String
)

/** Reverses an allocation, optionally reallocating the same amount to another installment atomically. */
data class NewInstallmentAllocationCorrection(
    val reversalId: String,
    val allocationId: String,
    val amountMinor: Long,
    val reasonCode: String,
    val targetInstallmentId: String?,
    val replacementAllocationId: String?,
    val createdAt: Long,
    val createdByDeviceId: String
)

data class NewUnallocatedRefund(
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

data class FinancialInstallmentBalance(
    val installmentId: String,
    val planId: String,
    val amountMinor: Long,
    val balanceMinor: Long
)

data class FinancialChargeBalance(
    val chargeId: String,
    val planId: String,
    val installmentId: String?,
    val balanceMinor: Long
)

/**
 * Snapshot of a legacy paid marker that was preserved during the v5 ledger migration.
 * It is reconciliation metadata only and never represents a Payment by itself.
 */
data class LegacyInstallmentPaymentStateSummary(
    val installmentId: String,
    val legacyIsPaid: Boolean,
    val resolutionStatus: String,
    val resolvedPaymentId: String?
)

interface FinancialLedgerRepository {
    fun getPayments(): List<FinancialPaymentSummary>
    fun getRefunds(): List<FinancialRefundSummary>
    fun getCharges(): List<FinancialChargeSummary>
    fun getInstallmentBalances(planId: String): List<FinancialInstallmentBalance>
    fun getChargeBalances(planId: String): List<FinancialChargeBalance>
    fun getInstallmentHistory(installmentId: String): List<FinancialInstallmentHistoryEntry>
    fun getLegacyInstallmentPaymentStates(planId: String): List<LegacyInstallmentPaymentStateSummary>
    fun confirmLegacyInstallmentPaymentState(installmentId: String, paymentId: String)
    fun rejectLegacyInstallmentPaymentState(installmentId: String)
    fun recordPayment(payment: NewPayment)

    /** Records a payment and allocates its full amount to the specified installment atomically. */
    fun recordPaymentForInstallment(payment: NewPayment, allocation: NewPaymentAllocation)

    fun allocatePayment(allocation: NewPaymentAllocation)
    fun correctInstallmentAllocation(correction: NewInstallmentAllocationCorrection)
    fun getRefundableAllocations(paymentId: String): List<RefundableAllocation>
    fun recordRefund(refund: NewUnallocatedRefund, reversals: List<NewRefundReversal>)
    fun recordUnallocatedRefund(refund: NewUnallocatedRefund)
    fun addCharge(charge: NewInstallmentCharge)
    fun voidPayment(paymentId: String, reason: String)
    fun voidCharge(chargeId: String, modifiedAt: Long)
}
