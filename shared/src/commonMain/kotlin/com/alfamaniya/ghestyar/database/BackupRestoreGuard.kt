package com.alfamaniya.ghestyar.database

/**
 * Indicates that the legacy Plan/Installment-only backup cannot safely replace
 * data while financial records still reference the current plans or installments.
 */
class BackupRestoreBlockedException(message: String) : IllegalStateException(message)

/**
 * Protects the current financial ledger from an incomplete legacy backup restore.
 *
 * All three tables contain direct foreign-key dependencies on InstallmentPlan
 * or Installment. Rows are counted regardless of status: VOIDED records still
 * reference their targets and must not be orphaned or deleted.
 */
object BackupRestoreGuard {
    fun requireSafe(database: GhestYarDatabase) {
        val dependencies = database.financialLedgerQueries
            .selectBackupRestoreDependencyCounts()
            .executeAsOne()

        if (
            dependencies.paymentAllocationCount > 0L ||
            dependencies.installmentChargeCount > 0L ||
            dependencies.legacyStateCount > 0L
        ) {
            throw BackupRestoreBlockedException(
                "بازیابی انجام نشد؛ این دستگاه سوابق مالی وابسته به برنامه‌ها یا اقساط دارد، " +
                    "اما فایل پشتیبان نسخهٔ ۴ فقط برنامه‌ها و اقساط را نگهداری می‌کند. " +
                    "برای جلوگیری از حذف یا ناقص‌شدن سوابق پرداخت، تخصیص، هزینه و وضعیت‌های قدیمی، " +
                    "بازیابی متوقف شد. هیچ داده‌ای تغییر نکرد."
            )
        }
    }
}
