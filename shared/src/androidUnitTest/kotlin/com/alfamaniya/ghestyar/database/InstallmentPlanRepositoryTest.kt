package com.alfamaniya.ghestyar.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.alfamaniya.ghestyar.data.local.InstallmentLocalDataSource
import com.alfamaniya.ghestyar.data.repository.SqlDelightInstallmentRepository
import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.model.PlanItem
import com.alfamaniya.ghestyar.domain.usecase.AddPlan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InstallmentPlanRepositoryTest {
    @Test
    fun persistsPlanDefaultAmountSeparatelyFromInitialInstallmentAmounts() {
        withDatabase { database ->
            val repository = SqlDelightInstallmentRepository(InstallmentLocalDataSource(database))
            val plan = PlanItem(
                id = "plan-default-amount",
                title = "وام نمونه",
                bankName = "بانک نمونه",
                accountIdentifier = null,
                firstDueDate = "1405/01/10",
                currencyCode = "IRR",
                installmentCount = 2L,
                createdDate = "1405/01/01",
                defaultAmountMinor = 5_000L
            )
            val initialInstallments = listOf(
                InstallmentItem(
                    id = "initial-installment-1",
                    planId = plan.id,
                    sequenceNumber = 1L,
                    dueDate = "1405/01/10",
                    amountMinor = 2_500L,
                    isPaid = false
                ),
                InstallmentItem(
                    id = "initial-installment-2",
                    planId = plan.id,
                    sequenceNumber = 2L,
                    dueDate = "1405/02/10",
                    amountMinor = 3_000L,
                    isPaid = false
                )
            )

            AddPlan(repository)(plan, initialInstallments)

            assertEquals(plan, repository.getPlans().single())
            assertEquals(initialInstallments, repository.getInstallments(plan.id))
            assertEquals(5_000L, repository.getPlans().single().defaultAmountMinor)
            assertEquals(listOf(2_500L, 3_000L), repository.getInstallments(plan.id).map { it.amountMinor })
        }
    }

    @Test
    fun planWithoutDefaultAmountRemainsUnsetWhenNoInitialInstallmentsExist() {
        withDatabase { database ->
            val repository = SqlDelightInstallmentRepository(InstallmentLocalDataSource(database))
            val plan = PlanItem(
                id = "plan-no-default",
                title = "برنامه بدون مبلغ پیش‌فرض",
                bankName = null,
                accountIdentifier = null,
                firstDueDate = "1405/01/10",
                currencyCode = "IRR",
                installmentCount = null,
                createdDate = "1405/01/01",
                defaultAmountMinor = null
            )

            AddPlan(repository)(plan, emptyList())

            assertEquals(plan, repository.getPlans().single())
            assertNull(repository.getPlans().single().defaultAmountMinor)
            assertEquals(emptyList(), repository.getInstallments(plan.id))
        }
    }

    private fun withDatabase(block: (GhestYarDatabase) -> Unit) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            driver.execute(null, "PRAGMA foreign_keys = ON", 0)
            GhestYarDatabase.Schema.create(driver)
            block(GhestYarDatabase(driver))
        } finally {
            driver.close()
        }
    }
}
