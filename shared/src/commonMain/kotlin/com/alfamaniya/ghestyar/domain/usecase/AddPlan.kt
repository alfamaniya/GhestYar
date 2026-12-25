package com.alfamaniya.ghestyar.domain.usecase

import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.model.PlanItem
import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository

class AddPlan(private val repository: InstallmentRepository) {
    operator fun invoke(plan: PlanItem, installments: List<InstallmentItem>) {
        repository.addPlan(plan, installments)
    }
}
