package com.alfamaniya.ghestyar.domain.usecase

import com.alfamaniya.ghestyar.domain.model.PlanItem
import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository

/** Updates only the display name and bank name of an installment plan. */
class UpdatePlan(private val repository: InstallmentRepository) {
    operator fun invoke(plan: PlanItem) {
        require(plan.title.isNotBlank()) { "Plan title cannot be blank." }
        repository.updatePlan(plan.copy(title = plan.title.trim(), bankName = plan.bankName?.trim()?.takeIf(String::isNotEmpty)))
    }
}
