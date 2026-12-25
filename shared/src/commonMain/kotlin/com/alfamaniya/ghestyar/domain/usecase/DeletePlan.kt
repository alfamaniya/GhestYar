package com.alfamaniya.ghestyar.domain.usecase

import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository

class DeletePlan(private val repository: InstallmentRepository) {
    operator fun invoke(planId: String) {
        repository.deletePlan(planId)
    }
}
