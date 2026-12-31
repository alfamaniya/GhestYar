package com.alfamaniya.ghestyar.domain.repository

/**
 * Input for a confirmed payment received by the user.
 * Amounts are stored as integer minor units in the plan currency (IRR is rial).
 */
data class NewPayment(
    val id: String,
    val amountMinor: Long,
    val currencyCode: String,
    val paymentDate: String?,
    val recordedAt: Long,
    val methodCode: String?,
    val methodLabel: String?,
    val transactionReference: String?,
    val createdAt: Long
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
    val unallocatedAmountMinor: Long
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
 * Financial operations exposed to the product layer.
 * Implementations must keep each mutation atomic and leave balance invariants
 * to the database triggers as the final source of truth.
 */
interface FinancialLedgerRepository {
    fun getPayments(): List<FinancialPaymentSummary>
    fun getRefunds(): List<FinancialRefundSummary>
    fun getInstallmentBalances(planId: String): List<FinancialInstallmentBalance>
    fun getChargeBalances(planId: String): List<FinancialChargeBalance>
    fun recordPayment(payment: NewPayment)
    fun allocatePayment(allocation: NewPaymentAllocation)
    fun recordUnallocatedRefund(refund: NewUnallocatedRefund)
    fun addCharge(charge: NewInstallmentCharge)
    fun voidPayment(paymentId: String, reason: String)
    fun voidCharge(chargeId: String, modifiedAt: Long)
}
