package com.alfamaniya.ghestyar.data.local

import com.alfamaniya.ghestyar.database.GhestYarDatabase
import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.model.PlanItem

/**
 * SQLDelight-backed local data access and mapping.
 * Generated database types stay inside the data layer.
 */
class InstallmentLocalDataSource(private val database: GhestYarDatabase) {
    fun getPlans(): List<PlanItem> =
        database.planQueries.selectPlans().executeAsList().map {
            PlanItem(
                id = it.id,
                title = it.title,
                bankName = it.bankName,
                accountIdentifier = it.accountIdentifier,
                firstDueDate = it.firstDueDate,
                currencyCode = it.currencyCode,
                installmentCount = it.installmentCount,
                isArchived = it.isArchived != 0L,
                createdDate = it.createdDate,
                defaultAmountMinor = it.defaultAmountMinor
            )
        }

    fun getInstallments(planId: String): List<InstallmentItem> =
        database.planQueries.selectInstallmentsForPlan(planId).executeAsList().map {
            InstallmentItem(
                id = it.id,
                planId = it.planId,
                sequenceNumber = it.sequenceNumber,
                dueDate = it.dueDate,
                amountMinor = it.amountMinor,
                isPaid = it.isPaid != 0L,
                description = it.description
            )
        }

    fun addPlan(plan: PlanItem, installments: List<InstallmentItem>) {
        database.transaction {
            database.planQueries.insertPlan(
                plan.id,
                plan.title,
                plan.bankName,
                plan.accountIdentifier,
                plan.firstDueDate,
                plan.createdDate,
                plan.currencyCode,
                plan.installmentCount,
                plan.defaultAmountMinor,
                if (plan.isArchived) 1L else 0L
            )
            installments.forEach { item ->
                database.planQueries.insertInstallment(
                    item.id,
                    item.planId,
                    item.sequenceNumber,
                    item.dueDate,
                    item.amountMinor,
                    if (item.isPaid) 1L else 0L,
                    item.description
                )
            }
        }
    }

    /**
     * Appends only new rows. The transaction rechecks the active plan and sequence boundary so
     * a stale UI cannot overwrite or renumber existing installments.
     */
    fun addInstallments(planId: String, installments: List<InstallmentItem>) {
        require(installments.isNotEmpty()) { "حداقل یک قسط باید اضافه شود." }
        database.transaction {
            val plan = database.planQueries.selectPlans().executeAsList()
                .firstOrNull { it.id == planId }
                ?: throw IllegalArgumentException("برنامه اقساط پیدا نشد.")
            require(plan.isArchived == 0L) { "به برنامه بایگانی‌شده نمی‌توان قسط اضافه کرد." }

            val existing = database.planQueries.selectInstallmentsForPlan(planId).executeAsList()
            val nextSequence = (existing.maxOfOrNull { it.sequenceNumber } ?: 0L) + 1L
            val lastSequence = nextSequence + installments.size - 1L
            require(lastSequence <= 600L) { "تعداد کل اقساط نمی‌تواند از ۶۰۰ بیشتر شود." }

            val ordered = installments.sortedBy { it.sequenceNumber }
            val expectedSequences = (nextSequence..lastSequence).toList()
            require(ordered.map { it.sequenceNumber } == expectedSequences) {
                "شماره اقساط جدید باید پیوسته و پس از آخرین قسط باشد."
            }
            require(ordered.all { it.planId == planId }) {
                "تمام اقساط جدید باید متعلق به همین برنامه باشند."
            }
            require(ordered.all { it.amountMinor >= 0L && !it.isPaid }) {
                "قسط جدید باید مبلغ غیرمنفی و وضعیت پرداخت‌نشده داشته باشد."
            }
            val existingIds = existing.map { it.id }.toSet()
            val newIds = ordered.map { it.id }
            require(newIds.distinct().size == newIds.size && newIds.none { it in existingIds }) {
                "شناسه اقساط جدید تکراری است."
            }

            ordered.forEach { item ->
                database.planQueries.insertInstallment(
                    item.id,
                    item.planId,
                    item.sequenceNumber,
                    item.dueDate,
                    item.amountMinor,
                    0L,
                    item.description
                )
            }
        }
    }

    /** Updates user-editable plan metadata while preserving identity, currency and sync metadata. */
    fun updatePlan(plan: PlanItem) {
        database.planQueries.updatePlanDetails(
            plan.title,
            plan.bankName,
            plan.accountIdentifier,
            plan.firstDueDate,
            plan.installmentCount,
            plan.defaultAmountMinor,
            plan.createdDate,
            plan.id
        )
    }

    fun updateInstallment(item: InstallmentItem) {
        database.planQueries.updateInstallment(
            item.dueDate,
            item.amountMinor,
            if (item.isPaid) 1L else 0L,
            item.description,
            item.id
        )
    }

    fun updateInstallmentDescription(installmentId: String, description: String?) {
        database.planQueries.updateInstallmentDescription(description, installmentId)
    }

    fun updateInstallmentAmount(installmentId: String, amountMinor: Long) {
        require(amountMinor >= 0L) { "مبلغ قسط نمی‌تواند منفی باشد." }
        database.planQueries.updateInstallmentAmount(amountMinor, installmentId)
    }

    fun updateInstallmentDueDate(installmentId: String, dueDate: String) {
        database.planQueries.updateInstallmentDueDate(dueDate, installmentId)
    }

    fun deleteInstallment(installmentId: String) {
        database.planQueries.deleteInstallment(installmentId)
    }

    fun deletePlan(planId: String) {
        database.planQueries.deletePlan(planId)
    }

    fun archivePlan(planId: String) {
        database.planQueries.archivePlan(planId)
    }

    fun restorePlan(planId: String) {
        database.planQueries.restorePlan(planId)
    }
}
