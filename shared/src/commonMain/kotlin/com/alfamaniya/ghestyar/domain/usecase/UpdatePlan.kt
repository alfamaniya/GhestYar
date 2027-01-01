package com.alfamaniya.ghestyar.domain.usecase

import com.alfamaniya.ghestyar.domain.date.isValidJalaliDate
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDate
import com.alfamaniya.ghestyar.domain.model.PlanItem
import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository

/**
 * Updates plan metadata without changing currency or archive state.
 * `installmentCount` is a planned target only; this use case never creates, deletes,
 * or renumbers the actual Installment rows.
 */
class UpdatePlan(private val repository: InstallmentRepository) {
    operator fun invoke(plan: PlanItem) {
        require(plan.title.isNotBlank()) { "نام برنامه نمی‌تواند خالی باشد." }
        val firstDueDate = normalizeJalaliDate(plan.firstDueDate)
        require(isValidJalaliDate(firstDueDate)) { "تاریخ اولین سررسید معتبر نیست." }
        val createdDate = plan.createdDate?.let { value ->
            normalizeJalaliDate(value).also {
                require(isValidJalaliDate(it)) { "تاریخ ایجاد معتبر نیست." }
            }
        }
        require(plan.installmentCount == null || plan.installmentCount in 1L..600L) {
            "تعداد اقساط باید بین ۱ تا ۶۰۰ باشد."
        }
        require(plan.defaultAmountMinor == null || plan.defaultAmountMinor >= 0L) {
            "مبلغ پیش‌فرض نمی‌تواند منفی باشد."
        }
        repository.updatePlan(
            plan.copy(
                title = plan.title.trim(),
                bankName = plan.bankName?.trim()?.takeIf(String::isNotEmpty),
                accountIdentifier = plan.accountIdentifier?.trim()?.takeIf(String::isNotEmpty),
                firstDueDate = firstDueDate,
                createdDate = createdDate
            )
        )
    }
}
