package com.alfamaniya.ghestyar.domain.usecase

import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository

class DeleteInstallment(private val repository: InstallmentRepository) {
    operator fun invoke(installmentId: String) {
        repository.deleteInstallment(installmentId)
    }
}
