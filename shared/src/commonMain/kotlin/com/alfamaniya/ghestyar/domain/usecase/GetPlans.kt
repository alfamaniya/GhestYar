package com.alfamaniya.ghestyar.domain.usecase

import com.alfamaniya.ghestyar.domain.model.PlanItem
import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository

class GetPlans(private val repository: InstallmentRepository) {
    operator fun invoke(): List<PlanItem> = repository.getPlans()
}
