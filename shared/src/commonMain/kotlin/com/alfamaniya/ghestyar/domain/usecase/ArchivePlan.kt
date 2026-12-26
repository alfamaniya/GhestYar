package com.alfamaniya.ghestyar.domain.usecase

import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository

/** Moves a plan and its installments to the archive without deleting any data. */
class ArchivePlan(private val repository: InstallmentRepository) {
    operator fun invoke(planId: String) = repository.archivePlan(planId)
}
