package com.alfamaniya.ghestyar.domain.repository

import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.model.PlanItem

/**
 * Domain contract for reading and managing installment plans and installments.
 *
 * Implementations belong to the data layer. This contract intentionally exposes
 * domain models only and has no dependency on SQLDelight or a platform SDK.
 */
interface InstallmentRepository {
    fun getPlans(): List<PlanItem>

    fun getInstallments(planId: String): List<InstallmentItem>

    fun addPlan(plan: PlanItem, installments: List<InstallmentItem>)

    /** Updates only the plan title and bank name; all financial and schedule fields remain unchanged. */
    fun updatePlan(plan: PlanItem)

    fun updateInstallment(item: InstallmentItem)

    fun deleteInstallment(installmentId: String)

    fun deletePlan(planId: String)

    fun archivePlan(planId: String)

    fun restorePlan(planId: String)
}
