package com.alfamaniya.ghestyar.domain.usecase

import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository

class UpdateInstallment(private val repository: InstallmentRepository) {
    operator fun invoke(installment: InstallmentItem) {
        repository.updateInstallment(installment)
    }
}
