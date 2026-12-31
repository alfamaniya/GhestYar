package com.alfamaniya.ghestyar.database

/** Indicates that a legacy Plan/Installment-only backup cannot safely replace ledger data. */
class BackupRestoreBlockedException(message: String) : IllegalStateException(message)

/** Blocks incomplete v1–v4 restores whenever any financial ledger record exists. */
object BackupRestoreGuard {
    fun requireSafe(database: GhestYarDatabase) {
        val financial = database.backupRestoreGuardQueries
            .selectBackupRestoreFinancialCounts()
            .executeAsOne()

        if (
            financial.paymentCount > 0L ||
            financial.refundCount > 0L ||
            financial.allocationCount > 0L ||
            financial.chargeCount > 0L ||
            financial.legacyStateCount > 0L
        ) {
            throw BackupRestoreBlockedException(
                "بازیابی انجام نشد؛ فایل پشتیبان نسخه‌های ۱ تا ۴ اطلاعات دفتر مالی را ندارد. " +
                    "این دستگاه سوابق مالی دارد و بازیابی فایل قدیمی می‌تواند اطلاعات را ناقص کند. " +
                    "هیچ داده‌ای تغییر نکرد."
            )
        }
    }
}
