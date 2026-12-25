package com.alfamaniya.ghestyar.domain.usecase

import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository

class GetInstallments(private val repository: InstallmentRepository) {
    operator fun invoke(planId: String): List<InstallmentItem> =
        repository.getInstallments(planId)
}
