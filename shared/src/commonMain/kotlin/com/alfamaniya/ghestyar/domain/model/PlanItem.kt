package com.alfamaniya.ghestyar.domain.model

/**
 * A named installment plan and its shared metadata.
 *
 * Amounts are stored on individual installments in the currency's minor unit.
 */
data class PlanItem(
    val id: String,
    val title: String,
    val bankName: String?,
    val accountIdentifier: String?,
    val firstDueDate: String,
    val currencyCode: String,
    /** Planned target count only; the actual count is derived from Installment rows. */
    val installmentCount: Long?,
    val isArchived: Boolean = false,
    val createdDate: String? = null,
    /** Default amount used when creating installments later; it is not a payment. */
    val defaultAmountMinor: Long? = null
)
