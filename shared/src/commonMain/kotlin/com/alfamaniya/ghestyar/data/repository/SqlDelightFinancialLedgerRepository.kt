package com.alfamaniya.ghestyar.data.repository

import com.alfamaniya.ghestyar.database.GhestYarDatabase
import com.alfamaniya.ghestyar.domain.repository.FinancialChargeSummary
import com.alfamaniya.ghestyar.domain.repository.FinancialLedgerRepository
import com.alfamaniya.ghestyar.domain.repository.FinancialPaymentSummary
import com.alfamaniya.ghestyar.domain.repository.FinancialRefundSummary
import com.alfamaniya.ghestyar.domain.repository.FinancialInstallmentBalance
import com.alfamaniya.ghestyar.domain.repository.FinancialChargeBalance
import com.alfamaniya.ghestyar.domain.repository.NewInstallmentCharge
import com.alfamaniya.ghestyar.domain.repository.NewPayment
import com.alfamaniya.ghestyar.domain.repository.NewPaymentAllocation
import com.alfamaniya.ghestyar.domain.repository.NewUnallocatedRefund
import com.alfamaniya.ghestyar.domain.repository.NewRefundReversal
import com.alfamaniya.ghestyar.domain.repository.RefundableAllocation

class SqlDelightFinancialLedgerRepository(
    private val database: GhestYarDatabase
) : FinancialLedgerRepository {

    override fun getPayments(): List<FinancialPaymentSummary> {
        val detailsById = database.financialPaymentDetailsQueries
            .selectFinancialPaymentDetails()
            .executeAsList()
            .associateBy { it.paymentId }
        return database.financialLedgerQueries.selectFinancialPayments().executeAsList().map { payment ->
            val details = detailsById[payment.id]
            FinancialPaymentSummary(
                id = payment.id,
                amountMinor = payment.amountMinor,
                currencyCode = payment.currencyCode,
                paymentDate = payment.paymentDate,
                recordedAt = payment.recordedAt,
                status = payment.status,
                source = payment.source,
                unallocatedAmountMinor = payment.unallocatedAmountMinor,
                methodCode = details?.methodCode,
                methodLabel = details?.methodLabel,
                transactionReference = details?.transactionReference,
                voidReason = details?.voidReason
            )
        }
    }

    override fun getRefunds(): List<FinancialRefundSummary> =
        database.financialLedgerQueries.selectFinancialRefunds().executeAsList().map {
            FinancialRefundSummary(
                id = it.id, paymentId = it.paymentId, amountMinor = it.amountMinor,
                currencyCode = it.currencyCode, refundDate = it.refundDate,
                recordedAt = it.recordedAt, status = it.status,
                referenceNumber = it.referenceNumber, reason = it.reason
            )
        }

    override fun getCharges(): List<FinancialChargeSummary> =
        database.financialLedgerQueries.selectFinancialCharges().executeAsList().map {
            FinancialChargeSummary(
                id = it.id, planId = it.planId, installmentId = it.installmentId,
                type = it.type, effect = it.effect, title = it.title,
                amountMinor = it.amountMinor, effectiveDate = it.effectiveDate,
                status = it.status, description = it.description, balanceMinor = it.balanceMinor
            )
        }

    override fun getInstallmentBalances(planId: String): List<FinancialInstallmentBalance> =
        database.financialLedgerQueries.selectFinancialInstallmentBalances(planId).executeAsList().map {
            FinancialInstallmentBalance(it.installmentId, it.planId, it.amountMinor, it.balanceMinor)
        }

    override fun getChargeBalances(planId: String): List<FinancialChargeBalance> =
        database.financialLedgerQueries.selectFinancialChargeBalances(planId).executeAsList().map {
            FinancialChargeBalance(it.chargeId, it.planId, it.installmentId, it.balanceMinor)
        }

    override fun recordPayment(payment: NewPayment) {
        require(payment.id.isNotBlank())
        require(payment.amountMinor > 0L) { "مبلغ پرداخت باید بیشتر از صفر باشد." }
        require(payment.currencyCode.isNotBlank()) { "واحد پول مشخص نشده است." }
        database.transaction {
            database.financialLedgerQueries.insertPayment(
                payment.id, payment.amountMinor, payment.currencyCode, payment.paymentDate,
                payment.recordedAt, payment.methodCode, payment.methodLabel,
                payment.transactionReference, "CONFIRMED", "MANUAL", null, null, null,
                payment.createdAt
            )
        }
    }

    override fun allocatePayment(allocation: NewPaymentAllocation) {
        require(allocation.id.isNotBlank())
        require(allocation.amountMinor > 0L) { "مبلغ تخصیص باید بیشتر از صفر باشد." }
        require((allocation.installmentId != null) xor (allocation.chargeId != null)) {
            "تخصیص باید دقیقاً به یک قسط یا یک هزینه متصل باشد."
        }
        database.transaction {
            val status = database.financialLedgerQueries
                .selectPaymentStatusForUpdate(allocation.paymentId).executeAsOneOrNull()
            require(status == "CONFIRMED") { "فقط پرداخت تأییدشده قابل تخصیص است." }
            val unallocated = database.financialLedgerQueries
                .selectPaymentUnallocatedBalanceForUpdate(allocation.paymentId).executeAsOneOrNull()
                ?: error("پرداخت موردنظر پیدا نشد.")
            require(allocation.amountMinor <= unallocated) {
                "مبلغ تخصیص از اعتبار تخصیص‌نیافته پرداخت بیشتر است."
            }
            val destinationBalance = if (allocation.installmentId != null) {
                database.financialLedgerQueries.selectInstallmentBalanceForUpdate(allocation.installmentId)
                    .executeAsOneOrNull()
            } else {
                database.financialLedgerQueries.selectChargeBalanceForUpdate(requireNotNull(allocation.chargeId))
                    .executeAsOneOrNull()
            } ?: error("مانده مقصد برای تخصیص پیدا نشد.")
            require(allocation.amountMinor <= destinationBalance) {
                "مبلغ تخصیص از مانده قابل پرداخت مقصد بیشتر است."
            }
            database.financialLedgerQueries.insertPaymentAllocation(
                allocation.id, allocation.paymentId, allocation.planId, allocation.installmentId,
                allocation.chargeId, allocation.amountMinor, allocation.createdAt
            )
        }
    }

    override fun recordUnallocatedRefund(refund: NewUnallocatedRefund) {
        require(refund.id.isNotBlank())
        require(refund.amountMinor > 0L) { "مبلغ بازپرداخت باید بیشتر از صفر باشد." }
        require(refund.currencyCode.isNotBlank())
        database.transaction {
            val available = database.financialLedgerQueries
                .selectPaymentUnallocatedBalanceForUpdate(refund.paymentId).executeAsOneOrNull()
                ?: error("پرداخت موردنظر پیدا نشد.")
            require(refund.amountMinor <= available) {
                "بازپرداخت از مانده تخصیص‌نیافته پرداخت بیشتر است. برای بازپرداخت وجه تخصیص‌یافته، باید معکوس‌سازی تخصیص هم ثبت شود."
            }
            database.financialLedgerQueries.insertPaymentRefund(
                refund.id, refund.paymentId, refund.amountMinor, refund.currencyCode,
                refund.refundDate, refund.recordedAt, refund.referenceNumber,
                "CONFIRMED", refund.reason, refund.createdAt
            )
        }
    }

    override fun getRefundableAllocations(paymentId: String): List<RefundableAllocation> =
        database.financialLedgerQueries.selectRefundableAllocationsForPayment(paymentId).executeAsList().map {
            RefundableAllocation(it.allocationId, it.netAllocationMinor)
        }

    override fun recordRefund(refund: NewUnallocatedRefund, reversals: List<NewRefundReversal>) {
        require(refund.id.isNotBlank())
        require(refund.amountMinor > 0L) { "مبلغ بازپرداخت باید بیشتر از صفر باشد." }
        require(refund.currencyCode.isNotBlank())
        require(reversals.all { it.amountMinor > 0L && it.id.isNotBlank() && it.createdByDeviceId.isNotBlank() })
        require(reversals.map { it.allocationId }.distinct().size == reversals.size) {
            "هر تخصیص فقط یک‌بار در فهرست معکوس‌سازی وارد شود."
        }
        val reversedTotal = reversals.fold(0L) { total, item ->
            require(item.amountMinor <= Long.MAX_VALUE - total) { "مجموع مبلغ معکوس‌سازی بیش از حد مجاز است." }
            total + item.amountMinor
        }
        require(reversedTotal <= refund.amountMinor) {
            "مجموع معکوس‌سازی نمی‌تواند از مبلغ بازپرداخت بیشتر باشد."
        }
        database.transaction {
            val unallocated = database.financialLedgerQueries
                .selectPaymentUnallocatedBalanceForUpdate(refund.paymentId).executeAsOneOrNull()
                ?: error("پرداخت موردنظر پیدا نشد.")
            val refundable = database.financialLedgerQueries
                .selectRefundableAllocationsForPayment(refund.paymentId).executeAsList()
                .associate { it.allocationId to it.netAllocationMinor }
            reversals.forEach { reversal ->
                val remaining = refundable[reversal.allocationId]
                    ?: error("تخصیص موردنظر برای این پرداخت قابل بازپرداخت نیست.")
                require(reversal.amountMinor <= remaining) {
                    "مبلغ معکوس‌سازی از مانده تخصیص بیشتر است."
                }
            }
            require(refund.amountMinor - reversedTotal <= unallocated) {
                "بخش تخصیص‌نیافته بازپرداخت از مانده آزاد پرداخت بیشتر است."
            }
            database.financialLedgerQueries.insertPaymentRefund(
                refund.id, refund.paymentId, refund.amountMinor, refund.currencyCode,
                refund.refundDate, refund.recordedAt, refund.referenceNumber,
                "CONFIRMED", refund.reason, refund.createdAt
            )
            reversals.forEach { reversal ->
                database.financialLedgerQueries.insertPaymentAllocationReversal(
                    reversal.id, refund.paymentId, reversal.allocationId, refund.id,
                    reversal.amountMinor, "REFUND", reversal.createdAt, reversal.createdByDeviceId
                )
            }
        }
    }

    override fun addCharge(charge: NewInstallmentCharge) {
        require(charge.id.isNotBlank())
        require(charge.amountMinor > 0L) { "مبلغ هزینه یا تخفیف باید بیشتر از صفر باشد." }
        require(charge.type in setOf("LATE_FEE", "FEE", "DISCOUNT", "WAIVER", "OTHER"))
        require(charge.effect == "ADD" || charge.effect == "REDUCE")
        require(charge.effect != "REDUCE" || charge.installmentId != null) {
            "تخفیف یا کاهش مبلغ باید به یک قسط مشخص متصل باشد."
        }
        require(charge.title.isNotBlank())
        require(charge.effectiveDate.isNotBlank())
        database.transaction {
            database.financialLedgerQueries.insertInstallmentCharge(
                charge.id, charge.planId, charge.installmentId, charge.type, charge.effect,
                charge.title, charge.amountMinor, charge.effectiveDate, "ACTIVE",
                charge.description, charge.createdAt, charge.modifiedAt
            )
        }
    }

    override fun voidPayment(paymentId: String, reason: String) {
        require(paymentId.isNotBlank())
        require(reason.isNotBlank()) { "برای باطل‌کردن پرداخت، دلیل لازم است." }
        database.transaction {
            val status = database.financialLedgerQueries
                .selectPaymentStatusForUpdate(paymentId).executeAsOneOrNull()
            require(status == "CONFIRMED") { "پرداخت تأییدشده پیدا نشد یا قبلاً باطل شده است." }
            database.financialLedgerQueries.updatePaymentStatus("VOIDED", reason, paymentId)
        }
    }

    override fun voidCharge(chargeId: String, modifiedAt: Long) {
        require(chargeId.isNotBlank())
        database.transaction {
            val status = database.financialLedgerQueries
                .selectInstallmentChargeStatusForUpdate(chargeId).executeAsOneOrNull()
            require(status == "ACTIVE") { "هزینه یا تخفیف فعال پیدا نشد یا قبلاً باطل شده است." }
            database.financialLedgerQueries.updateInstallmentChargeStatus("VOIDED", modifiedAt, chargeId)
        }
    }
}
