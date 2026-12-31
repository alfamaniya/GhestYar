package com.alfamaniya.ghestyar.database

import app.cash.sqldelight.db.SqlDriver

/**
 * Keeps allocation balance guards active for normal writes while allowing a
 * complete backup restore to reinsert gross allocations before their reversals.
 */
object BackupRestoreTriggerInstaller {
    fun install(driver: SqlDriver) {
        driver.execute(null, "DROP TRIGGER IF EXISTS PaymentAllocation_validate_insert", 0)
        driver.execute(
            null,
            """
            CREATE TRIGGER PaymentAllocation_validate_insert
            BEFORE INSERT ON PaymentAllocation
            BEGIN
                SELECT CASE
                    WHEN NOT EXISTS (
                        SELECT 1
                        FROM Payment p
                        JOIN InstallmentPlan plan ON plan.id = NEW.planId
                        WHERE p.id = NEW.paymentId
                          AND p.status = 'CONFIRMED'
                          AND p.currencyCode = plan.currencyCode
                    )
                    THEN RAISE(ABORT, 'Payment must be confirmed and match plan currency')
                END;

                SELECT CASE
                    WHEN NEW.chargeId IS NOT NULL
                      AND NOT EXISTS (
                        SELECT 1
                        FROM InstallmentCharge c
                        WHERE c.id = NEW.chargeId
                          AND c.planId = NEW.planId
                          AND c.effect = 'ADD'
                          AND c.status = 'ACTIVE'
                      )
                    THEN RAISE(ABORT, 'Allocation target must be an active ADD charge')
                END;

                SELECT CASE
                    WHEN NOT EXISTS (SELECT 1 FROM BackupRestoreState WHERE id = 1)
                     AND COALESCE((
                        SELECT SUM(a.netAllocationMinor)
                        FROM EffectivePaymentAllocation a
                        WHERE a.paymentId = NEW.paymentId
                    ), 0) + NEW.allocatedAmountMinor >
                    COALESCE((
                        SELECT p.amountMinor - COALESCE((
                            SELECT SUM(r.amountMinor)
                            FROM PaymentRefund r
                            WHERE r.paymentId = p.id AND r.status = 'CONFIRMED'
                        ), 0)
                        FROM Payment p
                        WHERE p.id = NEW.paymentId AND p.status = 'CONFIRMED'
                    ), 0)
                    THEN RAISE(ABORT, 'Allocation exceeds net confirmed payment')
                END;

                SELECT CASE
                    WHEN NOT EXISTS (SELECT 1 FROM BackupRestoreState WHERE id = 1)
                     AND NEW.installmentId IS NOT NULL
                     AND NEW.allocatedAmountMinor > COALESCE((
                        SELECT balanceMinor
                        FROM InstallmentFinancialBalance
                        WHERE installmentId = NEW.installmentId
                     ), 0)
                    THEN RAISE(ABORT, 'Allocation exceeds installment outstanding balance')
                END;

                SELECT CASE
                    WHEN NOT EXISTS (SELECT 1 FROM BackupRestoreState WHERE id = 1)
                     AND NEW.chargeId IS NOT NULL
                     AND NEW.allocatedAmountMinor > COALESCE((
                        SELECT balanceMinor
                        FROM ChargeFinancialBalance
                        WHERE chargeId = NEW.chargeId
                     ), 0)
                    THEN RAISE(ABORT, 'Allocation exceeds charge outstanding balance')
                END;
            END
            """.trimIndent(),
            0
        )
    }
}
