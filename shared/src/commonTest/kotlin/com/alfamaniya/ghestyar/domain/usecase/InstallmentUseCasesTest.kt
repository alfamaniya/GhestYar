package com.alfamaniya.ghestyar.domain.usecase

import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.model.PlanItem
import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository
import kotlin.test.Test
import kotlin.test.assertEquals

class InstallmentUseCasesTest {
    private class FakeInstallmentRepository : InstallmentRepository {
        val storedPlans = mutableListOf<PlanItem>()
        val installments = mutableListOf<InstallmentItem>()
        var deletedInstallmentId: String? = null
        var deletedPlanId: String? = null
        var archivedPlanId: String? = null
        var restoredPlanId: String? = null

        override fun getPlans(): List<PlanItem> = storedPlans.toList()
        override fun getInstallments(planId: String): List<InstallmentItem> =
            installments.filter { it.planId == planId }

        override fun addPlan(plan: PlanItem, installments: List<InstallmentItem>) {
            storedPlans += plan
            this.installments += installments
        }

        override fun updateInstallment(item: InstallmentItem) {
            val index = installments.indexOfFirst { it.id == item.id }
            if (index >= 0) installments[index] = item
        }

        override fun deleteInstallment(installmentId: String) {
            deletedInstallmentId = installmentId
            installments.removeAll { it.id == installmentId }
        }

        override fun deletePlan(planId: String) {
            deletedPlanId = planId
            storedPlans.removeAll { it.id == planId }
        }

        override fun archivePlan(planId: String) {
            archivedPlanId = planId
            val index = storedPlans.indexOfFirst { it.id == planId }
            if (index >= 0) storedPlans[index] = storedPlans[index].copy(isArchived = true)
        }

        override fun restorePlan(planId: String) {
            restoredPlanId = planId
            val index = storedPlans.indexOfFirst { it.id == planId }
            if (index >= 0) storedPlans[index] = storedPlans[index].copy(isArchived = false)
        }
    }

    private val plan = PlanItem(
        id = "plan-1",
        title = "قسط آزمایشی",
        bankName = null,
        accountIdentifier = null,
        firstDueDate = "1405/01/01",
        currencyCode = "IRR",
        installmentCount = 1
    )
    private val installment = InstallmentItem(
        id = "installment-1",
        planId = plan.id,
        sequenceNumber = 1,
        dueDate = "1405/01/01",
        amountMinor = 1000,
        isPaid = false
    )

    @Test
    fun readUseCasesReturnRepositoryData() {
        val repository = FakeInstallmentRepository().apply {
            storedPlans += plan
            installments += installment
        }

        assertEquals(listOf(plan), GetPlans(repository)())
        assertEquals(listOf(installment), GetInstallments(repository)(plan.id))
    }

    @Test
    fun writeUseCasesDelegatePlanAndInstallmentOperations() {
        val repository = FakeInstallmentRepository()

        AddPlan(repository)(plan, listOf(installment))
        assertEquals(listOf(plan), repository.storedPlans)
        assertEquals(listOf(installment), repository.installments)

        val updated = installment.copy(isPaid = true)
        UpdateInstallment(repository)(updated)
        assertEquals(updated, repository.installments.single())

        ArchivePlan(repository)(plan.id)
        assertEquals(plan.id, repository.archivedPlanId)
        assertEquals(true, repository.storedPlans.single().isArchived)
        assertEquals(listOf(updated), repository.installments)

        RestorePlan(repository)(plan.id)
        assertEquals(plan.id, repository.restoredPlanId)
        assertEquals(false, repository.storedPlans.single().isArchived)

        DeleteInstallment(repository)(installment.id)
        assertEquals(installment.id, repository.deletedInstallmentId)
        assertEquals(emptyList(), repository.installments)

        DeletePlan(repository)(plan.id)
        assertEquals(plan.id, repository.deletedPlanId)
        assertEquals(emptyList(), repository.storedPlans)
    }
}
