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
