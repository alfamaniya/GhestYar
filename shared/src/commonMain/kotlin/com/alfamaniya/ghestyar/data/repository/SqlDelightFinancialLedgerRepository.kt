package com.alfamaniya.ghestyar.data.repository

import com.alfamaniya.ghestyar.database.GhestYarDatabase
import com.alfamaniya.ghestyar.domain.date.normalizeOptionalJalaliDate
import com.alfamaniya.ghestyar.domain.repository.FinancialChargeSummary
import com.alfamaniya.ghestyar.domain.repository.FinancialLedgerRepository
import com.alfamaniya.ghestyar.domain.repository.FinancialPaymentSummary
import com.alfamaniya.ghestyar.domain.repository.FinancialRefundSummary
import com.alfamaniya.ghestyar.domain.repository.FinancialInstallmentBalance
import com.alfamaniya.ghestyar.domain.repository.FinancialChargeBalance
import com.alfamaniya.ghestyar.domain.repository.FinancialInstallmentHistoryEntry
import com.alfamaniya.ghestyar.domain.repository.LegacyInstallmentPaymentStateSummary
import com.alfamaniya.ghestyar.domain.repository.NewInstallmentAllocationCorrection
import com.alfamaniya.ghestyar.domain.repository.NewInstallmentCharge
import com.alfamaniya.ghestyar.domain.repository.NewPayment
import com.alfamaniya.ghestyar.domain.repository.NewPaymentAllocation
import com.alfamaniya.ghestyar.domain.repository.NewUnallocatedRefund
import com.alfamaniya.ghestyar.domain.repository.NewRefundReversal
import com.alfamaniya.ghestyar.domain.repository.RefundableAllocation

class SqlDelightFinancialLedgerRepository(
    private val database: GhestYarDatabase
) : FinancialLedgerRepository {

    private data class PaymentReplayRecord(
        val id: String,
        val amountMinor: Long,
        val currencyCode: String,
        val paymentDate: String?,
        val recordedAt: Long,
        val methodCode: String?,
        val methodLabel: String?,
        val transactionReference: String?,
        val status: String,
        val source: String,
        val voidReason: String?,
        val idempotencyScope: String?,
        val idempotencyKey: String?,
        val createdAt: Long
    )

    private fun readPaymentReplayRecord(paymentId: String): PaymentReplayRecord? =
        database.financialLedgerQueries.selectPaymentById(paymentId).executeAsOneOrNull()?.let { row ->
            PaymentReplayRecord(
                row.id, row.amountMinor, row.currencyCode, row.paymentDate, row.recordedAt,
                row.methodCode, row.methodLabel, row.transactionReference, row.status,
                row.source, row.voidReason, row.idempotencyScope, row.idempotencyKey, row.createdAt
            )
        }

    private fun readPaymentReplayRecord(scope: String, key: String): PaymentReplayRecord? =
        database.financialLedgerQueries.selectPaymentByIdempotencyKey(scope, key)
            .executeAsOneOrNull()?.let { row ->
                PaymentReplayRecord(
                    row.id, row.amountMinor, row.currencyCode, row.paymentDate, row.recordedAt,
                    row.methodCode, row.methodLabel, row.transactionReference, row.status,
                    row.source, row.voidReason, row.idempotencyScope, row.idempotencyKey, row.createdAt
                )
            }

    private data class AllocationReplayRecord(
        val id: String,
        val paymentId: String,
        val planId: String,
        val installmentId: String?,
        val chargeId: String?,
        val amountMinor: Long,
        val createdAt: Long
    )

    private fun readAllocationReplayRecord(allocationId: String): AllocationReplayRecord? =
        database.financialLedgerQueries.selectPaymentAllocationById(allocationId)
            .executeAsOneOrNull()?.let { row ->
                AllocationReplayRecord(
                    row.id, row.paymentId, row.planId, row.installmentId,
                    row.chargeId, row.allocatedAmountMinor, row.createdAt
                )
            }

    private fun requireMatchingAllocationReplay(
        existing: AllocationReplayRecord,
        allocation: NewPaymentAllocation
    ) {
        require(
            existing.id == allocation.id &&
                existing.paymentId == allocation.paymentId &&
                existing.planId == allocation.planId &&
                existing.installmentId == allocation.installmentId &&
                existing.chargeId == allocation.chargeId &&
                existing.amountMinor == allocation.amountMinor &&
                existing.createdAt == allocation.createdAt
        ) { "شناسه تخصیص قبلاً با اطلاعات متفاوت استفاده شده است." }
    }

    private data class RefundReplayRecord(
        val id: String,
        val paymentId: String,
        val amountMinor: Long,
        val currencyCode: String,
        val refundDate: String?,
        val recordedAt: Long,
        val referenceNumber: String?,
        val status: String,
        val reason: String?,
        val createdAt: Long
    )

    private data class RefundReversalReplayRecord(
        val id: String,
        val paymentId: String,
        val paymentAllocationId: String,
        val refundId: String?,
        val amountMinor: Long,
        val reasonCode: String,
        val createdAt: Long,
        val createdByDeviceId: String
    )

    private data class ChargeReplayRecord(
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
        val createdAt: Long,
        val modifiedAt: Long
    )

    private fun readRefundReplayRecord(refundId: String): RefundReplayRecord? =
        database.financialLedgerQueries.selectPaymentRefundById(refundId)
            .executeAsOneOrNull()?.let { row ->
                RefundReplayRecord(
                    row.id, row.paymentId, row.amountMinor, row.currencyCode, row.refundDate,
                    row.recordedAt, row.referenceNumber, row.status, row.reason, row.createdAt
                )
            }

    private fun readRefundReversalReplayRecords(refundId: String): List<RefundReversalReplayRecord> =
        database.financialLedgerQueries.selectPaymentRefundReversals(refundId)
            .executeAsList().map { row ->
                RefundReversalReplayRecord(
                    row.id, row.paymentId, row.paymentAllocationId, row.refundId,
                    row.amountMinor, row.reasonCode, row.createdAt, row.createdByDeviceId
                )
            }

    private fun requireMatchingRefundReplay(
        existing: RefundReplayRecord,
        refund: NewUnallocatedRefund,
        normalizedRefundDate: String?
    ) {
        require(
            existing.id == refund.id &&
                existing.paymentId == refund.paymentId &&
                existing.amountMinor == refund.amountMinor &&
                existing.currencyCode == refund.currencyCode &&
                existing.refundDate == normalizedRefundDate &&
                existing.recordedAt == refund.recordedAt &&
                existing.referenceNumber == refund.referenceNumber &&
                existing.status == "CONFIRMED" &&
                existing.reason == refund.reason &&
                existing.createdAt == refund.createdAt
        ) { "شناسه بازپرداخت قبلاً با اطلاعات متفاوت استفاده شده است." }
    }

    private data class AllocationReversalReplayRecord(
        val id: String,
        val paymentId: String,
        val paymentAllocationId: String,
        val refundId: String?,
        val amountMinor: Long,
        val reasonCode: String,
        val createdAt: Long,
        val createdByDeviceId: String
    )

    private fun readAllocationReversalReplayRecord(reversalId: String): AllocationReversalReplayRecord? =
        database.financialLedgerQueries.selectPaymentAllocationReversalById(reversalId)
            .executeAsOneOrNull()?.let { row ->
                AllocationReversalReplayRecord(
                    row.id, row.paymentId, row.paymentAllocationId, row.refundId,
                    row.amountMinor, row.reasonCode, row.createdAt, row.createdByDeviceId
                )
            }

    private fun readChargeReplayRecord(chargeId: String): ChargeReplayRecord? =
        database.financialLedgerQueries.selectInstallmentChargeById(chargeId)
            .executeAsOneOrNull()?.let { row ->
                ChargeReplayRecord(
                    row.id, row.planId, row.installmentId, row.type, row.effect, row.title,
                    row.amountMinor, row.effectiveDate, row.status, row.description,
                    row.createdAt, row.modifiedAt
                )
            }

    private fun validatePaymentIdempotency(payment: NewPayment) {
        require(
            (payment.idempotencyScope == null && payment.idempotencyKey == null) ||
                (!payment.idempotencyScope.isNullOrBlank() && !payment.idempotencyKey.isNullOrBlank())
        ) { "کلید تکرارپذیری پرداخت باید همراه Scope غیرخالی ارائه شود." }
    }

    private fun requireMatchingPaymentReplay(
        existing: PaymentReplayRecord,
        payment: NewPayment,
        normalizedPaymentDate: String?
    ) {
        require(
            existing.id == payment.id &&
                existing.amountMinor == payment.amountMinor &&
                existing.currencyCode == payment.currencyCode &&
                existing.paymentDate == normalizedPaymentDate &&
                existing.recordedAt == payment.recordedAt &&
                existing.methodCode == payment.methodCode &&
                existing.methodLabel == payment.methodLabel &&
                existing.transactionReference == payment.transactionReference &&
                existing.status == "CONFIRMED" &&
                existing.source == "MANUAL" &&
                existing.voidReason == null &&
                existing.idempotencyScope == payment.idempotencyScope &&
                existing.idempotencyKey == payment.idempotencyKey &&
                existing.createdAt == payment.createdAt
        ) { "شناسه یا کلید پرداخت قبلاً با اطلاعات متفاوت استفاده شده است." }
    }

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

    override fun getInstallmentHistory(installmentId: String): List<FinancialInstallmentHistoryEntry> {
        require(installmentId.isNotBlank()) { "شناسه قسط معتبر نیست." }
        return database.financialLedgerQueries
            .selectInstallmentFinancialHistory(installmentId, installmentId, installmentId)
            .executeAsList()
            .map { event ->
                FinancialInstallmentHistoryEntry(
                    eventId = event.eventId,
                    eventType = event.eventType,
                    amountMinor = event.amountMinor,
                    currencyCode = event.currencyCode,
                    eventDate = event.eventDate,
                    recordedAt = event.recordedAt,
                    status = event.status,
                    title = event.title,
                    description = event.description,
                    referenceNumber = event.referenceNumber,
                    paymentId = event.paymentId,
                    allocationId = event.allocationId,
                    remainingAmountMinor = event.remainingAmountMinor
                )
            }
    }

    override fun getLegacyInstallmentPaymentStates(
        planId: String
    ): List<LegacyInstallmentPaymentStateSummary> {
        require(planId.isNotBlank()) { "شناسه برنامه معتبر نیست." }
        return database.financialLedgerQueries
            .selectLegacyInstallmentPaymentStatesForPlan(planId)
            .executeAsList()
            .map { state ->
                LegacyInstallmentPaymentStateSummary(
                    installmentId = state.installmentId,
                    legacyIsPaid = state.legacyIsPaid == 1L,
                    resolutionStatus = state.resolutionStatus,
                    resolvedPaymentId = state.resolvedPaymentId
                )
            }
    }

    /**
     * Links the legacy marker to an already-existing confirmed payment allocation.
     * This operation never creates or edits a Payment or its financial events.
     */
    override fun confirmLegacyInstallmentPaymentState(installmentId: String, paymentId: String) {
        require(installmentId.isNotBlank()) { "شناسه قسط معتبر نیست." }
        require(paymentId.isNotBlank()) { "شناسه پرداخت معتبر نیست." }
        database.transaction {
            val legacyState = database.financialLedgerQueries
                .selectLegacyInstallmentPaymentStateForUpdate(installmentId)
                .executeAsOneOrNull()
                ?: error("علامت پرداخت قدیمی برای این قسط پیدا نشد.")
            require(legacyState.legacyIsPaid == 1L) {
                "این قسط علامت پرداخت قدیمی ندارد."
            }
            require(legacyState.resolutionStatus == "PENDING") {
                "این علامت قدیمی قبلاً تعیین تکلیف شده است."
            }
            val balance = database.financialLedgerQueries
                .selectInstallmentBalanceForUpdate(installmentId)
                .executeAsOneOrNull()
                ?: error("قسط موردنظر پیدا نشد.")
            require(balance == 0L) {
                "برای تأیید علامت قدیمی، مانده قسط باید در دفتر مالی صفر باشد."
            }
            val matchingAllocation = database.financialLedgerQueries
                .selectConfirmableLegacyPaymentAllocation(installmentId, paymentId)
                .executeAsOneOrNull()
            require(matchingAllocation != null) {
                "پرداخت انتخاب‌شده باید یک تخصیص تأییدشده و دارای مانده مثبت به همین قسط داشته باشد."
            }

            database.financialLedgerQueries.confirmLegacyInstallmentPaymentState(paymentId, installmentId)
            val confirmedState = database.financialLedgerQueries
                .selectLegacyInstallmentPaymentStateForUpdate(installmentId)
                .executeAsOneOrNull()
            require(
                confirmedState?.resolutionStatus == "CONFIRMED" &&
                    confirmedState.resolvedPaymentId == paymentId
            ) {
                "تأیید علامت پرداخت قدیمی انجام نشد."
            }
        }
    }

    override fun rejectLegacyInstallmentPaymentState(installmentId: String) {
        require(installmentId.isNotBlank()) { "شناسه قسط معتبر نیست." }
        database.transaction {
            val legacyState = database.financialLedgerQueries
                .selectLegacyInstallmentPaymentStateForUpdate(installmentId)
                .executeAsOneOrNull()
                ?: error("علامت پرداخت قدیمی برای این قسط پیدا نشد.")
            require(legacyState.legacyIsPaid == 1L) {
                "این قسط علامت پرداخت قدیمی ندارد."
            }
            require(legacyState.resolutionStatus == "PENDING") {
                "این علامت قدیمی قبلاً تعیین تکلیف شده است."
            }
            database.financialLedgerQueries.rejectLegacyInstallmentPaymentState(installmentId)
            val rejectedState = database.financialLedgerQueries
                .selectLegacyInstallmentPaymentStateForUpdate(installmentId)
                .executeAsOneOrNull()
            require(rejectedState?.resolutionStatus == "REJECTED" &&
                rejectedState.resolvedPaymentId == null
            ) {
                "رد علامت پرداخت قدیمی انجام نشد."
            }
        }
    }

    override fun recordPayment(payment: NewPayment) {
        require(payment.id.isNotBlank()) { "شناسه پرداخت معتبر نیست." }
        require(payment.amountMinor > 0L) { "مبلغ پرداخت باید بیشتر از صفر باشد." }
        require(payment.currencyCode.isNotBlank()) { "واحد پول مشخص نشده است." }
        validatePaymentIdempotency(payment)
        val normalizedPaymentDate = normalizeOptionalJalaliDate(payment.paymentDate, "پرداخت")
        database.transaction {
            val existingById = readPaymentReplayRecord(payment.id)
            val existingByKey = if (payment.idempotencyScope != null && payment.idempotencyKey != null) {
                readPaymentReplayRecord(payment.idempotencyScope, payment.idempotencyKey)
            } else {
                null
            }
            require(existingById == null || existingByKey == null || existingById.id == existingByKey.id) {
                "شناسه و کلید تکرارپذیری به دو پرداخت متفاوت اشاره می‌کنند."
            }
            val existing = existingByKey ?: existingById
            if (existing != null) {
                requireMatchingPaymentReplay(existing, payment, normalizedPaymentDate)
                return@transaction
            }
            database.financialLedgerQueries.insertPayment(
                payment.id, payment.amountMinor, payment.currencyCode, normalizedPaymentDate,
                payment.recordedAt, payment.methodCode, payment.methodLabel,
                payment.transactionReference, "CONFIRMED", "MANUAL", null,
                payment.idempotencyScope, payment.idempotencyKey, payment.createdAt
            )
        }
    }

    /** The payment and its sole installment allocation are committed or rolled back together. */
    override fun recordPaymentForInstallment(payment: NewPayment, allocation: NewPaymentAllocation) {
        require(payment.id.isNotBlank()) { "شناسه پرداخت معتبر نیست." }
        require(payment.amountMinor > 0L) { "مبلغ پرداخت باید بیشتر از صفر باشد." }
        require(payment.currencyCode.isNotBlank()) { "واحد پول مشخص نشده است." }
        validatePaymentIdempotency(payment)
        require(allocation.id.isNotBlank()) { "شناسه تخصیص معتبر نیست." }
        require(allocation.paymentId == payment.id) { "تخصیص باید به همین پرداخت متصل باشد." }
        require(allocation.installmentId.isNullOrBlank().not() && allocation.chargeId == null) {
            "پرداخت از صفحه قسط باید فقط به همان قسط تخصیص یابد."
        }
        require(allocation.amountMinor == payment.amountMinor) {
            "تمام مبلغ پرداخت باید به قسط انتخاب‌شده تخصیص یابد."
        }
        require(allocation.amountMinor > 0L) { "مبلغ تخصیص باید بیشتر از صفر باشد." }
        val normalizedPaymentDate = normalizeOptionalJalaliDate(payment.paymentDate, "پرداخت")

        database.transaction {
            val existingById = readPaymentReplayRecord(payment.id)
            val existingByKey = if (payment.idempotencyScope != null && payment.idempotencyKey != null) {
                readPaymentReplayRecord(payment.idempotencyScope, payment.idempotencyKey)
            } else {
                null
            }
            require(existingById == null || existingByKey == null || existingById.id == existingByKey.id) {
                "شناسه و کلید تکرارپذیری به دو پرداخت متفاوت اشاره می‌کنند."
            }
            val existingPayment = existingByKey ?: existingById
            if (existingPayment != null) {
                requireMatchingPaymentReplay(existingPayment, payment, normalizedPaymentDate)
                val existingAllocation = readAllocationReplayRecord(allocation.id)
                    ?: error("پرداخت قبلی بدون تخصیص اتمیک مورد انتظار پیدا شد؛ تکرار درخواست امن نیست.")
                requireMatchingAllocationReplay(existingAllocation, allocation)
                return@transaction
            }

            val plan = database.planQueries.selectPlans().executeAsList()
                .firstOrNull { it.id == allocation.planId }
                ?: error("برنامه قسط پیدا نشد.")
            require(plan.isArchived == 0L) { "ثبت پرداخت برای برنامه بایگانی‌شده مجاز نیست." }
            require(plan.currencyCode == payment.currencyCode) {
                "واحد پول پرداخت با واحد پول برنامه یکسان نیست."
            }

            val installmentBalance = database.financialLedgerQueries
                .selectInstallmentBalanceForUpdate(requireNotNull(allocation.installmentId))
                .executeAsOneOrNull()
                ?: error("قسط انتخاب‌شده پیدا نشد.")
            require(allocation.amountMinor <= installmentBalance) {
                "مبلغ پرداخت از مانده قسط بیشتر است."
            }

            database.financialLedgerQueries.insertPayment(
                payment.id,
                payment.amountMinor,
                payment.currencyCode,
                normalizedPaymentDate,
                payment.recordedAt,
                payment.methodCode,
                payment.methodLabel,
                payment.transactionReference,
                "CONFIRMED",
                "MANUAL",
                null,
                payment.idempotencyScope,
                payment.idempotencyKey,
                payment.createdAt
            )

            val unallocatedBalance = database.financialLedgerQueries
                .selectPaymentUnallocatedBalanceForUpdate(payment.id)
                .executeAsOneOrNull()
                ?: error("پرداخت تازه ثبت‌شده پیدا نشد.")
            require(allocation.amountMinor <= unallocatedBalance) {
                "مبلغ تخصیص از اعتبار تخصیص‌نیافته پرداخت بیشتر است."
            }
            database.financialLedgerQueries.insertPaymentAllocation(
                allocation.id,
                payment.id,
                allocation.planId,
                allocation.installmentId,
                null,
                allocation.amountMinor,
                allocation.createdAt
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
            val existingAllocation = readAllocationReplayRecord(allocation.id)
            if (existingAllocation != null) {
                requireMatchingAllocationReplay(existingAllocation, allocation)
                return@transaction
            }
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

    /**
     * Appends a correction reversal. A REALLOCATION also inserts its replacement allocation
     * in the same transaction, so a partially moved amount is never left in an intermediate state.
     */
    override fun correctInstallmentAllocation(correction: NewInstallmentAllocationCorrection) {
        require(correction.reversalId.isNotBlank()) { "شناسه اصلاح تخصیص معتبر نیست." }
        require(correction.allocationId.isNotBlank()) { "شناسه تخصیص معتبر نیست." }
        require(correction.amountMinor > 0L) { "مبلغ اصلاح باید بیشتر از صفر باشد." }
        require(correction.createdByDeviceId.isNotBlank()) { "شناسه دستگاه معتبر نیست." }
        require(correction.reasonCode in setOf("CORRECTION", "REALLOCATION")) {
            "نوع اصلاح تخصیص معتبر نیست."
        }
        when (correction.reasonCode) {
            "CORRECTION" -> require(
                correction.targetInstallmentId == null && correction.replacementAllocationId == null
            ) { "اصلاح ساده نباید مقصد جدید داشته باشد." }
            "REALLOCATION" -> require(
                !correction.targetInstallmentId.isNullOrBlank() &&
                    !correction.replacementAllocationId.isNullOrBlank()
            ) { "برای انتقال تخصیص، قسط مقصد و شناسه تخصیص جدید لازم است." }
        }

        database.transaction {
            val existingReversal = readAllocationReversalReplayRecord(correction.reversalId)
            if (existingReversal != null) {
                require(
                    existingReversal.id == correction.reversalId &&
                        existingReversal.paymentAllocationId == correction.allocationId &&
                        existingReversal.refundId == null &&
                        existingReversal.amountMinor == correction.amountMinor &&
                        existingReversal.reasonCode == correction.reasonCode &&
                        existingReversal.createdAt == correction.createdAt &&
                        existingReversal.createdByDeviceId == correction.createdByDeviceId
                ) { "شناسه اصلاح تخصیص قبلاً با اطلاعات متفاوت استفاده شده است." }

                if (correction.reasonCode == "REALLOCATION") {
                    val replacement = readAllocationReplayRecord(
                        requireNotNull(correction.replacementAllocationId)
                    ) ?: error("معکوس‌سازی قبلی بدون تخصیص جایگزین مورد انتظار پیدا شد.")
                    require(
                        replacement.paymentId == existingReversal.paymentId &&
                            replacement.installmentId == correction.targetInstallmentId &&
                            replacement.chargeId == null &&
                            replacement.amountMinor == correction.amountMinor &&
                            replacement.createdAt == correction.createdAt
                    ) { "تخصیص جایگزین قبلی با درخواست تکراری مطابقت ندارد." }
                }
                return@transaction
            }

            val source = database.financialLedgerQueries
                .selectAllocationForCorrection(correction.allocationId)
                .executeAsOneOrNull()
                ?: error("تخصیص موردنظر پیدا نشد.")
            require(source.paymentStatus == "CONFIRMED") {
                "فقط تخصیص پرداخت تأییدشده قابل اصلاح است."
            }
            require(source.installmentId != null) {
                "فقط تخصیص متصل به قسط از این صفحه قابل اصلاح است."
            }
            require(correction.amountMinor <= source.netAllocationMinor) {
                "مبلغ اصلاح از مانده فعلی تخصیص بیشتر است."
            }

            if (correction.reasonCode == "REALLOCATION") {
                val targetInstallmentId = requireNotNull(correction.targetInstallmentId)
                require(targetInstallmentId != source.installmentId) {
                    "قسط مقصد باید با قسط مبدأ متفاوت باشد."
                }
                val targetPlanId = database.financialLedgerQueries
                    .selectInstallmentPlanForCorrection(targetInstallmentId)
                    .executeAsOneOrNull()
                    ?: error("قسط مقصد پیدا نشد.")
                require(targetPlanId == source.planId) {
                    "انتقال تخصیص فقط داخل همان برنامه اقساط مجاز است."
                }
                val destinationBalance = database.financialLedgerQueries
                    .selectInstallmentBalanceForUpdate(targetInstallmentId)
                    .executeAsOneOrNull()
                    ?: error("مانده قسط مقصد پیدا نشد.")
                require(correction.amountMinor <= destinationBalance) {
                    "مبلغ انتقال از مانده قسط مقصد بیشتر است."
                }
            }

            database.financialLedgerQueries.insertPaymentAllocationReversal(
                correction.reversalId,
                source.paymentId,
                correction.allocationId,
                null,
                correction.amountMinor,
                correction.reasonCode,
                correction.createdAt,
                correction.createdByDeviceId
            )

            if (correction.reasonCode == "REALLOCATION") {
                database.financialLedgerQueries.insertPaymentAllocation(
                    requireNotNull(correction.replacementAllocationId),
                    source.paymentId,
                    source.planId,
                    requireNotNull(correction.targetInstallmentId),
                    null,
                    correction.amountMinor,
                    correction.createdAt
                )
            }
        }
    }

    override fun recordUnallocatedRefund(refund: NewUnallocatedRefund) {
        require(refund.id.isNotBlank()) { "شناسه بازپرداخت معتبر نیست." }
        require(refund.amountMinor > 0L) { "مبلغ بازپرداخت باید بیشتر از صفر باشد." }
        require(refund.currencyCode.isNotBlank()) { "واحد پول بازپرداخت مشخص نشده است." }
        val normalizedRefundDate = normalizeOptionalJalaliDate(refund.refundDate, "بازپرداخت")
        database.transaction {
            val existingRefund = readRefundReplayRecord(refund.id)
            if (existingRefund != null) {
                requireMatchingRefundReplay(existingRefund, refund, normalizedRefundDate)
                require(readRefundReversalReplayRecords(refund.id).isEmpty()) {
                    "این شناسه قبلاً برای بازپرداخت دارای معکوس‌سازی استفاده شده است."
                }
                return@transaction
            }
            val available = database.financialLedgerQueries
                .selectPaymentUnallocatedBalanceForUpdate(refund.paymentId).executeAsOneOrNull()
                ?: error("پرداخت موردنظر پیدا نشد.")
            require(refund.amountMinor <= available) {
                "بازپرداخت از مانده تخصیص‌نیافته پرداخت بیشتر است. برای بازپرداخت وجه تخصیص‌یافته، باید معکوس‌سازی تخصیص هم ثبت شود."
            }
            database.financialLedgerQueries.insertPaymentRefund(
                refund.id, refund.paymentId, refund.amountMinor, refund.currencyCode,
                normalizedRefundDate, refund.recordedAt, refund.referenceNumber,
                "CONFIRMED", refund.reason, refund.createdAt
            )
        }
    }

    override fun getRefundableAllocations(paymentId: String): List<RefundableAllocation> =
        database.financialLedgerQueries.selectRefundableAllocationsForPayment(paymentId).executeAsList().map {
            RefundableAllocation(it.allocationId, it.netAllocationMinor)
        }

    override fun recordRefund(refund: NewUnallocatedRefund, reversals: List<NewRefundReversal>) {
        require(refund.id.isNotBlank()) { "شناسه بازپرداخت معتبر نیست." }
        require(refund.amountMinor > 0L) { "مبلغ بازپرداخت باید بیشتر از صفر باشد." }
        require(refund.currencyCode.isNotBlank()) { "واحد پول بازپرداخت مشخص نشده است." }
        val normalizedRefundDate = normalizeOptionalJalaliDate(refund.refundDate, "بازپرداخت")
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
            val existingRefund = readRefundReplayRecord(refund.id)
            if (existingRefund != null) {
                requireMatchingRefundReplay(existingRefund, refund, normalizedRefundDate)
                val existingReversals = readRefundReversalReplayRecords(refund.id).sortedBy { it.id }
                val requestedReversals = reversals.sortedBy { it.id }
                require(existingReversals.size == requestedReversals.size) {
                    "شناسه بازپرداخت قبلاً با مجموعه معکوس‌سازی متفاوت استفاده شده است."
                }
                requestedReversals.zip(existingReversals).forEach { (requested, existing) ->
                    require(
                        existing.id == requested.id &&
                            existing.paymentId == refund.paymentId &&
                            existing.paymentAllocationId == requested.allocationId &&
                            existing.refundId == refund.id &&
                            existing.amountMinor == requested.amountMinor &&
                            existing.reasonCode == "REFUND" &&
                            existing.createdAt == requested.createdAt &&
                            existing.createdByDeviceId == requested.createdByDeviceId
                    ) { "شناسه معکوس‌سازی قبلاً با اطلاعات متفاوت استفاده شده است." }
                }
                return@transaction
            }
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
                normalizedRefundDate, refund.recordedAt, refund.referenceNumber,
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
            val existingCharge = readChargeReplayRecord(charge.id)
            if (existingCharge != null) {
                require(
                    existingCharge.id == charge.id &&
                        existingCharge.planId == charge.planId &&
                        existingCharge.installmentId == charge.installmentId &&
                        existingCharge.type == charge.type &&
                        existingCharge.effect == charge.effect &&
                        existingCharge.title == charge.title &&
                        existingCharge.amountMinor == charge.amountMinor &&
                        existingCharge.effectiveDate == charge.effectiveDate &&
                        existingCharge.status == "ACTIVE" &&
                        existingCharge.description == charge.description &&
                        existingCharge.createdAt == charge.createdAt &&
                        existingCharge.modifiedAt == charge.modifiedAt
                ) { "شناسه هزینه قبلاً با اطلاعات متفاوت یا وضعیت غیرفعال استفاده شده است." }
                return@transaction
            }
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
