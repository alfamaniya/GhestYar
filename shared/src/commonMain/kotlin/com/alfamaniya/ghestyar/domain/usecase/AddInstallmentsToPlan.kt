package com.alfamaniya.ghestyar.domain.usecase

import com.alfamaniya.ghestyar.domain.date.addJalaliMonths
import com.alfamaniya.ghestyar.domain.date.isValidJalaliDate
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDate
import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository
import kotlin.random.Random

/** Appends a monthly batch to an active plan without modifying existing installments. */
class AddInstallmentsToPlan(private val repository: InstallmentRepository) {
    operator fun invoke(
        planId: String,
        count: Int,
        amountMinor: Long? = null
    ): List<InstallmentItem> {
        require(count in 1..600) { "تعداد اقساط جدید باید بین ۱ تا ۶۰۰ باشد." }

        val plans = repository.getPlans()
        val plan = plans.firstOrNull { it.id == planId }
            ?: throw IllegalArgumentException("برنامه اقساط پیدا نشد.")
        require(!plan.isArchived) { "به برنامه بایگانی‌شده نمی‌توان قسط اضافه کرد." }

        val existing = repository.getInstallments(planId)
        val lastInstallment = existing.maxByOrNull { it.sequenceNumber }
        val lastSequence = lastInstallment?.sequenceNumber ?: 0L
        require(lastSequence in 0L..600L && lastSequence + count <= 600L) {
            "تعداد کل اقساط نمی‌تواند از ۶۰۰ بیشتر شود."
        }

        val resolvedAmount = amountMinor ?: plan.defaultAmountMinor
            ?: throw IllegalArgumentException("مبلغ قسط را وارد کنید یا ابتدا مبلغ پیش‌فرض برنامه را تعیین کنید.")
        require(resolvedAmount >= 0L) { "مبلغ قسط نمی‌تواند منفی باشد." }

        val baseDueDate = normalizeJalaliDate(lastInstallment?.dueDate ?: plan.firstDueDate)
        require(isValidJalaliDate(baseDueDate)) {
            "تاریخ سررسید مبنا معتبر نیست؛ اطلاعات برنامه یا آخرین قسط را اصلاح کنید."
        }

        val usedIds = (plans.map { it.id } + existing.map { it.id }).toMutableSet()
        val monthOffset = if (lastInstallment == null) 0 else 1
        val newInstallments = (0 until count).map { index ->
            var id: String
            do {
                id = Random.nextLong().toString()
            } while (!usedIds.add(id))

            val dueDate = addJalaliMonths(baseDueDate, index + monthOffset)
            require(isValidJalaliDate(dueDate)) {
                "تاریخ یکی از اقساط جدید خارج از محدوده تاریخ معتبر برنامه است."
            }
            InstallmentItem(
                id = id,
                planId = planId,
                sequenceNumber = lastSequence + index + 1L,
                dueDate = dueDate,
                amountMinor = resolvedAmount,
                isPaid = false
            )
        }

        repository.addInstallments(planId, newInstallments)
        return newInstallments
    }
}
