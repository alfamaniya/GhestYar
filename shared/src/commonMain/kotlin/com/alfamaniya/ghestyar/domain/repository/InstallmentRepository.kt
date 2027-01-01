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

    /** Appends new installment rows without changing existing rows or financial history. */
    fun addInstallments(planId: String, installments: List<InstallmentItem>)

    /** Updates editable plan metadata while preserving identity, currency and sync metadata. */
    fun updatePlan(plan: PlanItem)

    fun updateInstallment(item: InstallmentItem)

    /** Persists only the optional note attached to the selected installment. */
    fun updateInstallmentDescription(installmentId: String, description: String?)

    /** Persists only the selected installment amount; payment status and other rows are unchanged. */
    fun updateInstallmentAmount(installmentId: String, amountMinor: Long)

    /** Persists only the selected installment due date; other rows are unchanged. */
    fun updateInstallmentDueDate(installmentId: String, dueDate: String)

    fun deleteInstallment(installmentId: String)

    fun deletePlan(planId: String)

    fun archivePlan(planId: String)

    fun restorePlan(planId: String)
}
