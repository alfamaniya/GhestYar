package com.alfamaniya.ghestyar.ui.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.alfamaniya.ghestyar.domain.date.isValidJalaliDate
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDate
import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.model.PlanItem
import com.alfamaniya.ghestyar.domain.model.visibleCharacterCount
import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository
import com.alfamaniya.ghestyar.domain.usecase.AddInstallmentsToPlan
import com.alfamaniya.ghestyar.domain.usecase.AddPlan
import com.alfamaniya.ghestyar.domain.usecase.ArchivePlan
import com.alfamaniya.ghestyar.domain.usecase.DeleteInstallment
import com.alfamaniya.ghestyar.domain.usecase.GetInstallments
import com.alfamaniya.ghestyar.domain.usecase.GetPlans
import com.alfamaniya.ghestyar.domain.usecase.UpdateInstallment
import com.alfamaniya.ghestyar.domain.usecase.UpdatePlan

/**
 * Presentation state and actions for installment-plan management.
 *
 * Keeps repository use cases and data refreshes out of the root navigation composable.
 */
class InstallmentManagementState(private val repository: InstallmentRepository) {
    private val getPlans = GetPlans(repository)
    private val getInstallments = GetInstallments(repository)
    private val addPlan = AddPlan(repository)
    private val addInstallmentsToPlan = AddInstallmentsToPlan(repository)
    private val updatePlanUseCase = UpdatePlan(repository)
    private val updateInstallment = UpdateInstallment(repository)
    private val deleteInstallment = DeleteInstallment(repository)
    private val archivePlan = ArchivePlan(repository)

    var selectedPlanId by mutableStateOf<String?>(null)
        private set

    var selectedInstallmentId by mutableStateOf<String?>(null)
        private set

    var plans by mutableStateOf<List<PlanItem>>(emptyList())
        private set

    var allInstallments by mutableStateOf<List<InstallmentItem>>(emptyList())
        private set

    var selectedPlanInstallments by mutableStateOf<List<InstallmentItem>>(emptyList())
        private set

    val activePlans: List<PlanItem>
        get() = plans.filterNot { it.isArchived }

    val archivedPlans: List<PlanItem>
        get() = plans.filter { it.isArchived }

    val activeInstallments: List<InstallmentItem>
        get() {
            val activeIds = activePlans.map { it.id }.toSet()
            return allInstallments.filter { it.planId in activeIds }
        }

    val selectedPlan: PlanItem?
        get() = plans.firstOrNull { it.id == selectedPlanId }

    val selectedInstallment: InstallmentItem?
        get() = allInstallments.firstOrNull { it.id == selectedInstallmentId }

    init {
        refresh()
    }

    fun refresh() {
        plans = getPlans()
        allInstallments = plans.flatMap { getInstallments(it.id) }
        selectedPlanInstallments = selectedPlanId?.let(getInstallments::invoke).orEmpty()
    }

    fun selectPlan(planId: String) {
        selectedPlanId = planId
        selectedPlanInstallments = getInstallments(planId)
    }

    fun selectInstallment(installmentId: String) {
        selectedInstallmentId = installmentId
    }

    fun addPlan(plan: PlanItem, installments: List<InstallmentItem>) {
        addPlan.invoke(plan, installments)
        refresh()
    }

    fun addInstallmentsToSelectedPlan(planId: String, count: Int, amountMinor: Long?) {
        addInstallmentsToPlan(planId, count, amountMinor)
        refresh()
    }

    fun updatePlan(plan: PlanItem) {
        updatePlanUseCase.invoke(plan)
        refresh()
    }

    fun updateInstallment(installment: InstallmentItem) {
        updateInstallment.invoke(installment)
        refresh()
    }

    fun updateInstallmentDescription(installmentId: String, description: String?) {
        val normalized = description?.trim()?.takeIf { it.isNotEmpty() }
        require((normalized?.let(::visibleCharacterCount) ?: 0) <= 10) { "توضیح قسط حداکثر ۱۰ نویسه است." }
        repository.updateInstallmentDescription(installmentId, normalized)
        refresh()
    }

    fun updateInstallmentAmount(installmentId: String, amountMinor: Long) {
        require(amountMinor >= 0L) { "مبلغ قسط نمی‌تواند منفی باشد." }
        repository.updateInstallmentAmount(installmentId, amountMinor)
        refresh()
    }

    fun updateInstallmentDueDate(installmentId: String, dueDate: String) {
        val normalized = normalizeJalaliDate(dueDate)
        require(isValidJalaliDate(normalized)) { "تاریخ شمسی معتبر نیست." }
        repository.updateInstallmentDueDate(installmentId, normalized)
        refresh()
    }

    fun deleteInstallment(installmentId: String) {
        deleteInstallment.invoke(installmentId)
        refresh()
    }

    fun archivePlan(planId: String) {
        archivePlan.invoke(planId)
        if (selectedPlanId == planId) {
            selectedPlanId = null
            selectedPlanInstallments = emptyList()
        }
        refresh()
    }

    fun restorePlan(planId: String) {
        repository.restorePlan(planId)
        refresh()
    }

    fun permanentlyDeletePlan(planId: String) {
        repository.deletePlan(planId)
        if (selectedPlanId == planId) {
            selectedPlanId = null
            selectedPlanInstallments = emptyList()
        }
        refresh()
    }
}
