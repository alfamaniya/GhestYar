package com.alfamaniya.ghestyar.domain.usecase

import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.model.PlanItem
import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class InstallmentUseCasesTest {
    private class FakeInstallmentRepository : InstallmentRepository {
        val storedPlans = mutableListOf<PlanItem>()
        val installments = mutableListOf<InstallmentItem>()
        var deletedInstallmentId: String? = null
        var deletedPlanId: String? = null
        var archivedPlanId: String? = null

        override fun getPlans(): List<PlanItem> = storedPlans.toList()
        override fun getInstallments(planId: String): List<InstallmentItem> =
            installments.filter { it.planId == planId }

        override fun addPlan(plan: PlanItem, installments: List<InstallmentItem>) {
            storedPlans += plan
            this.installments += installments
        }

        override fun addInstallments(planId: String, installments: List<InstallmentItem>) {
            require(storedPlans.any { it.id == planId && !it.isArchived })
            this.installments += installments
        }

        override fun updatePlan(plan: PlanItem) {
            val index = storedPlans.indexOfFirst { it.id == plan.id }
            if (index >= 0) storedPlans[index] = storedPlans[index].copy(
                title = plan.title,
                bankName = plan.bankName,
                accountIdentifier = plan.accountIdentifier,
                firstDueDate = plan.firstDueDate,
                installmentCount = plan.installmentCount,
                createdDate = plan.createdDate,
                defaultAmountMinor = plan.defaultAmountMinor
            )
        }

        override fun updateInstallment(item: InstallmentItem) {
            val index = installments.indexOfFirst { it.id == item.id }
            if (index >= 0) installments[index] = item
        }

        override fun updateInstallmentDescription(installmentId: String, description: String?) {
            val index = installments.indexOfFirst { it.id == installmentId }
            if (index >= 0) installments[index] = installments[index].copy(description = description)
        }

        override fun updateInstallmentAmount(installmentId: String, amountMinor: Long) {
            require(amountMinor >= 0L)
            val index = installments.indexOfFirst { it.id == installmentId }
            if (index >= 0) installments[index] = installments[index].copy(amountMinor = amountMinor)
        }

        override fun updateInstallmentDueDate(installmentId: String, dueDate: String) {
            val index = installments.indexOfFirst { it.id == installmentId }
            if (index >= 0) installments[index] = installments[index].copy(dueDate = dueDate)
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
            val index = storedPlans.indexOfFirst { it.id == planId }
            if (index >= 0) storedPlans[index] = storedPlans[index].copy(isArchived = false)
        }
    }

    private val plan = PlanItem(
        id = "plan-1",
        title = "قسط آزمایشی",
        bankName = null,
        accountIdentifier = "account-123",
        firstDueDate = "1405/01/01",
        currencyCode = "IRR",
        installmentCount = 1,
        createdDate = "1405/10/30"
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
    fun updatePlanPersistsAllEditableFieldsAndKeepsInstallmentRows() {
        val repository = FakeInstallmentRepository().apply {
            storedPlans += plan
            installments += installment
        }
        UpdatePlan(repository)(
            plan.copy(
                title = "  وام خودرو  ",
                bankName = "  بانک نمونه  ",
                accountIdentifier = "  contract-456  ",
                firstDueDate = "۱۴۰۵/۰۲/۰۳",
                installmentCount = 24L,
                createdDate = "۱۴۰۵/۰۱/۰۲",
                defaultAmountMinor = 2500L
            )
        )
        val stored = repository.storedPlans.single()
        assertEquals("وام خودرو", stored.title)
        assertEquals("بانک نمونه", stored.bankName)
        assertEquals("contract-456", stored.accountIdentifier)
        assertEquals("1405/02/03", stored.firstDueDate)
        assertEquals("1405/01/02", stored.createdDate)
        assertEquals(24L, stored.installmentCount)
        assertEquals(2500L, stored.defaultAmountMinor)
        assertEquals(plan.id, stored.id)
        assertEquals(plan.currencyCode, stored.currencyCode)
        assertEquals(plan.isArchived, stored.isArchived)
        assertEquals(listOf(installment), repository.installments)
    }

    @Test
    fun updatePlanCanClearOptionalMetadataWithoutChangingInstallments() {
        val repository = FakeInstallmentRepository().apply {
            storedPlans += plan.copy(
                bankName = "بانک قبلی",
                accountIdentifier = "account-old",
                createdDate = "1404/12/01",
                installmentCount = 12L,
                defaultAmountMinor = 900L
            )
            installments += installment
        }
        UpdatePlan(
            repository
        )(
            plan.copy(
                bankName = "   ",
                accountIdentifier = "   ",
                createdDate = null,
                installmentCount = null,
                defaultAmountMinor = null
            )
        )
        val stored = repository.storedPlans.single()
        assertEquals(null, stored.bankName)
        assertEquals(null, stored.accountIdentifier)
        assertEquals(null, stored.createdDate)
        assertEquals(null, stored.installmentCount)
        assertEquals(null, stored.defaultAmountMinor)
        assertEquals(plan.title, stored.title)
        assertEquals(listOf(installment), repository.installments)
    }

    @Test
    fun updatePlanRejectsBlankTitle() {
        val repository = FakeInstallmentRepository().apply { storedPlans += plan }
        assertFailsWith<IllegalArgumentException> { UpdatePlan(repository)(plan.copy(title = "   ")) }
        assertEquals(listOf(plan), repository.storedPlans)
    }

    @Test
    fun updatePlanRejectsInvalidDatesCountAndDefaultAmount() {
        val repository = FakeInstallmentRepository().apply { storedPlans += plan }
        val update = UpdatePlan(repository)

        assertFailsWith<IllegalArgumentException> {
            update(plan.copy(firstDueDate = "1405/13/01"))
        }
        assertFailsWith<IllegalArgumentException> {
            update(plan.copy(createdDate = "1405/13/01"))
        }
        assertFailsWith<IllegalArgumentException> {
            update(plan.copy(installmentCount = 0L))
        }
        assertFailsWith<IllegalArgumentException> {
            update(plan.copy(installmentCount = 601L))
        }
        assertFailsWith<IllegalArgumentException> {
            update(plan.copy(defaultAmountMinor = -1L))
        }

        assertEquals(listOf(plan), repository.storedPlans)
    }

    @Test
    fun independentFieldUpdatesPreserveOtherInstallmentValues() {
        val second = installment.copy(id = "installment-2", sequenceNumber = 2)
        val repository = FakeInstallmentRepository().apply { installments += listOf(installment, second) }

        repository.updateInstallmentDescription(installment.id, "کارمزد")
        repository.updateInstallmentAmount(installment.id, 2500L)
        repository.updateInstallmentDueDate(installment.id, "1405/02/10")

        assertEquals("کارمزد", repository.installments.first().description)
        assertEquals(2500L, repository.installments.first().amountMinor)
        assertEquals("1405/02/10", repository.installments.first().dueDate)
        assertEquals(false, repository.installments.first().isPaid)
        assertEquals(second, repository.installments.last())
    }

    @Test
    fun negativeInstallmentAmountIsRejected() {
        val repository = FakeInstallmentRepository().apply { installments += installment }
        assertFailsWith<IllegalArgumentException> {
            repository.updateInstallmentAmount(installment.id, -1L)
        }
        assertEquals(installment, repository.installments.single())
    }

    @Test
    fun appendingBatchUsesDefaultAmountAndContinuesSequenceAndDates() {
        val existingSecond = installment.copy(
            id = "installment-2",
            sequenceNumber = 2,
            dueDate = "1405/03/15",
            amountMinor = 1700L
        )
        val planWithDefault = plan.copy(defaultAmountMinor = 4500L)
        val repository = FakeInstallmentRepository().apply {
            storedPlans += planWithDefault
            installments += listOf(installment, existingSecond)
        }

        val added = AddInstallmentsToPlan(repository)(plan.id, count = 2)

        assertEquals(listOf(3L, 4L), added.map { it.sequenceNumber })
        assertEquals(listOf("1405/04/15", "1405/05/15"), added.map { it.dueDate })
        assertEquals(listOf(4500L, 4500L), added.map { it.amountMinor })
        assertEquals(listOf(installment, existingSecond) + added, repository.installments)
        assertEquals(planWithDefault, repository.storedPlans.single())
        assertEquals(false, added.any { it.isPaid })
    }

    @Test
    fun emptyPlanStartsAtItsConfiguredFirstDueDate() {
        val planWithDefault = plan.copy(defaultAmountMinor = 3000L)
        val repository = FakeInstallmentRepository().apply { storedPlans += planWithDefault }

        val added = AddInstallmentsToPlan(repository)(plan.id, count = 2)

        assertEquals(listOf(1L, 2L), added.map { it.sequenceNumber })
        assertEquals(listOf("1405/01/01", "1405/02/01"), added.map { it.dueDate })
        assertEquals(listOf(3000L, 3000L), added.map { it.amountMinor })
    }

    @Test
    fun explicitAmountOverridesPlanDefault() {
        val repository = FakeInstallmentRepository().apply {
            storedPlans += plan.copy(defaultAmountMinor = 3000L)
        }

        val added = AddInstallmentsToPlan(repository)(plan.id, count = 1, amountMinor = 7000L)

        assertEquals(7000L, added.single().amountMinor)
    }

    @Test
    fun appendingRejectsArchivedPlanMissingAmountAndLimitOverflow() {
        val archivedRepository = FakeInstallmentRepository().apply {
            storedPlans += plan.copy(isArchived = true, defaultAmountMinor = 1000L)
        }
        assertFailsWith<IllegalArgumentException> {
            AddInstallmentsToPlan(archivedRepository)(plan.id, count = 1)
        }

        val missingAmountRepository = FakeInstallmentRepository().apply { storedPlans += plan }
        assertFailsWith<IllegalArgumentException> {
            AddInstallmentsToPlan(missingAmountRepository)(plan.id, count = 1)
        }

        val fullRepository = FakeInstallmentRepository().apply {
            storedPlans += plan.copy(defaultAmountMinor = 1000L)
            installments += installment.copy(sequenceNumber = 600L)
        }
        assertFailsWith<IllegalArgumentException> {
            AddInstallmentsToPlan(fullRepository)(plan.id, count = 1)
        }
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

        DeleteInstallment(repository)(installment.id)
        assertEquals(installment.id, repository.deletedInstallmentId)
        assertEquals(emptyList(), repository.installments)

        DeletePlan(repository)(plan.id)
        assertEquals(plan.id, repository.deletedPlanId)
        assertEquals(emptyList(), repository.storedPlans)
    }
}
