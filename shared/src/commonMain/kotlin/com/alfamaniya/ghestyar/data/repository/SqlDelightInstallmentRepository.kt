package com.alfamaniya.ghestyar.data.repository

import com.alfamaniya.ghestyar.data.local.InstallmentLocalDataSource
import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.model.PlanItem
import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository

/**
 * Data-layer implementation of the domain repository contract.
 * All SQLDelight access is delegated to the local data source.
 */
class SqlDelightInstallmentRepository(
    private val localDataSource: InstallmentLocalDataSource
) : InstallmentRepository {
    override fun getPlans(): List<PlanItem> = localDataSource.getPlans()

    override fun getInstallments(planId: String): List<InstallmentItem> =
        localDataSource.getInstallments(planId)

    override fun addPlan(plan: PlanItem, installments: List<InstallmentItem>) =
        localDataSource.addPlan(plan, installments)

    override fun addInstallments(planId: String, installments: List<InstallmentItem>) =
        localDataSource.addInstallments(planId, installments)

    override fun updatePlan(plan: PlanItem) =
        localDataSource.updatePlan(plan)

    override fun updateInstallment(item: InstallmentItem) =
        localDataSource.updateInstallment(item)

    override fun updateInstallmentDescription(installmentId: String, description: String?) =
        localDataSource.updateInstallmentDescription(installmentId, description)

    override fun updateInstallmentAmount(installmentId: String, amountMinor: Long) =
        localDataSource.updateInstallmentAmount(installmentId, amountMinor)

    override fun updateInstallmentDueDate(installmentId: String, dueDate: String) =
        localDataSource.updateInstallmentDueDate(installmentId, dueDate)

    override fun deleteInstallment(installmentId: String) =
        localDataSource.deleteInstallment(installmentId)

    override fun deletePlan(planId: String) =
        localDataSource.deletePlan(planId)

    override fun archivePlan(planId: String) =
        localDataSource.archivePlan(planId)

    override fun restorePlan(planId: String) =
        localDataSource.restorePlan(planId)
}
