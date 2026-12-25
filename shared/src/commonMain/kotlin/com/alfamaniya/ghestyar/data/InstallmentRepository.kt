package com.alfamaniya.ghestyar.data

import com.alfamaniya.ghestyar.domain.model.InstallmentItem as DomainInstallmentItem
import com.alfamaniya.ghestyar.domain.model.PlanItem as DomainPlanItem
import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository as DomainInstallmentRepository

/**
 * Compatibility aliases for existing presentation and platform call sites.
 *
 * New code should depend on domain.model and domain.repository directly.
 * These aliases keep this refactor behavior-preserving while call sites are
 * migrated in later modularization steps.
 */
typealias PlanItem = DomainPlanItem
typealias InstallmentItem = DomainInstallmentItem
typealias InstallmentRepository = DomainInstallmentRepository
