package com.alfamaniya.ghestyar.database

import app.cash.sqldelight.db.SqlDriver

/**
 * Installs SQLite triggers that SQLDelight's .sq parser cannot model.
 * The migration also installs these triggers for upgraded databases.
 */
object FinancialLedgerTriggerInstaller {
    private val statements = listOf(
        "CREATE TRIGGER IF NOT EXISTS PaymentAllocation_validate_insert\nBEFORE INSERT ON PaymentAllocation\nBEGIN\n    SELECT CASE\n        WHEN NOT EXISTS (\n            SELECT 1\n            FROM Payment p\n            JOIN InstallmentPlan plan ON plan.id = NEW.planId\n            WHERE p.id = NEW.paymentId\n              AND p.status = 'CONFIRMED'\n              AND p.currencyCode = plan.currencyCode\n        )\n        THEN RAISE(ABORT, 'Payment must be confirmed and match plan currency')\n    END;\n\n    SELECT CASE\n        WHEN NEW.chargeId IS NOT NULL\n          AND NOT EXISTS (\n            SELECT 1\n            FROM InstallmentCharge c\n            WHERE c.id = NEW.chargeId\n              AND c.planId = NEW.planId\n              AND c.effect = 'ADD'\n              AND c.status = 'ACTIVE'\n        )\n        THEN RAISE(ABORT, 'Allocation target must be an active ADD charge')\n    END;\n\n    SELECT CASE\n        WHEN COALESCE((\n            SELECT SUM(a.netAllocationMinor)\n            FROM EffectivePaymentAllocation a\n            WHERE a.paymentId = NEW.paymentId\n        ), 0) + NEW.allocatedAmountMinor >\n        COALESCE((\n            SELECT p.amountMinor - COALESCE((\n                SELECT SUM(r.amountMinor)\n                FROM PaymentRefund r\n                WHERE r.paymentId = p.id AND r.status = 'CONFIRMED'\n            ), 0)\n            FROM Payment p\n            WHERE p.id = NEW.paymentId AND p.status = 'CONFIRMED'\n        ), 0)\n        THEN RAISE(ABORT, 'Allocation exceeds net confirmed payment')\n    END;\nEND;",
        "CREATE TRIGGER IF NOT EXISTS PaymentAllocation_immutable_update\nBEFORE UPDATE ON PaymentAllocation\nBEGIN\n    SELECT RAISE(ABORT, 'PaymentAllocation is append-only; use a reversal');\nEND;",
        "CREATE TRIGGER IF NOT EXISTS PaymentRefund_validate_insert\nBEFORE INSERT ON PaymentRefund\nWHEN NEW.status = 'CONFIRMED'\nBEGIN\n    SELECT CASE\n        WHEN NOT EXISTS (\n            SELECT 1 FROM Payment p\n            WHERE p.id = NEW.paymentId AND p.status = 'CONFIRMED'\n        )\n        THEN RAISE(ABORT, 'A VOIDED payment cannot have a confirmed refund')\n    END;\n\n    SELECT CASE\n        WHEN COALESCE((\n            SELECT SUM(r.amountMinor)\n            FROM PaymentRefund r\n            WHERE r.paymentId = NEW.paymentId AND r.status = 'CONFIRMED'\n        ), 0) + NEW.amountMinor >\n        (SELECT p.amountMinor FROM Payment p WHERE p.id = NEW.paymentId)\n        THEN RAISE(ABORT, 'Confirmed refunds exceed payment amount')\n    END;\nEND;",
        "CREATE TRIGGER IF NOT EXISTS PaymentRefund_validate_status_update\nBEFORE UPDATE OF status ON PaymentRefund\nWHEN NEW.status = 'CONFIRMED'\nBEGIN\n    SELECT CASE\n        WHEN NOT EXISTS (\n            SELECT 1 FROM Payment p\n            WHERE p.id = NEW.paymentId AND p.status = 'CONFIRMED'\n        )\n        THEN RAISE(ABORT, 'A VOIDED payment cannot have a confirmed refund')\n    END;\n\n    SELECT CASE\n        WHEN COALESCE((\n            SELECT SUM(r.amountMinor)\n            FROM PaymentRefund r\n            WHERE r.paymentId = NEW.paymentId\n              AND r.status = 'CONFIRMED'\n              AND r.id <> OLD.id\n        ), 0) + NEW.amountMinor >\n        (SELECT p.amountMinor FROM Payment p WHERE p.id = NEW.paymentId)\n        THEN RAISE(ABORT, 'Confirmed refunds exceed payment amount')\n    END;\nEND;",
        "CREATE TRIGGER IF NOT EXISTS PaymentRefund_immutable_fields\nBEFORE UPDATE OF paymentId, amountMinor, currencyCode, refundDate, recordedAt, referenceNumber, reason, createdAt\nON PaymentRefund\nBEGIN\n    SELECT RAISE(ABORT, 'Refund details are immutable; change status only');\nEND;",
        "CREATE TRIGGER IF NOT EXISTS Payment_validate_void\nBEFORE UPDATE OF status ON Payment\nWHEN NEW.status = 'VOIDED'\nBEGIN\n    SELECT CASE\n        WHEN EXISTS (\n            SELECT 1 FROM PaymentRefund r\n            WHERE r.paymentId = OLD.id AND r.status = 'CONFIRMED'\n        )\n        THEN RAISE(ABORT, 'Void confirmed refunds before voiding payment')\n    END;\nEND;",
        "CREATE TRIGGER IF NOT EXISTS Payment_immutable_financial_fields\nBEFORE UPDATE OF amountMinor, currencyCode, paymentDate, recordedAt, methodCode, methodLabel,\n                 transactionReference, source, idempotencyScope, idempotencyKey, createdAt\nON Payment\nBEGIN\n    SELECT RAISE(ABORT, 'Payment details are immutable; void and create a corrected payment');\nEND;",
        "CREATE TRIGGER IF NOT EXISTS PaymentAllocationReversal_validate_insert\nBEFORE INSERT ON PaymentAllocationReversal\nBEGIN\n    SELECT CASE\n        WHEN COALESCE((\n            SELECT SUM(\n                CASE\n                    WHEN r.refundId IS NULL THEN r.amountMinor\n                    WHEN refund.status = 'CONFIRMED' THEN r.amountMinor\n                    ELSE 0\n                END\n            )\n            FROM PaymentAllocationReversal r\n            LEFT JOIN PaymentRefund refund\n                ON refund.id = r.refundId AND refund.paymentId = r.paymentId\n            WHERE r.paymentAllocationId = NEW.paymentAllocationId\n        ), 0)\n        + CASE\n            WHEN NEW.refundId IS NULL THEN NEW.amountMinor\n            WHEN EXISTS (\n                SELECT 1 FROM PaymentRefund r\n                WHERE r.id = NEW.refundId AND r.paymentId = NEW.paymentId AND r.status = 'CONFIRMED'\n            ) THEN NEW.amountMinor\n            ELSE 0\n          END\n        >\n        (SELECT a.allocatedAmountMinor\n         FROM PaymentAllocation a\n         WHERE a.id = NEW.paymentAllocationId AND a.paymentId = NEW.paymentId)\n        THEN RAISE(ABORT, 'Reversals exceed original allocation')\n    END;\n\n    SELECT CASE\n        WHEN NEW.refundId IS NOT NULL\n         AND EXISTS (\n            SELECT 1 FROM PaymentRefund r\n            WHERE r.id = NEW.refundId AND r.paymentId = NEW.paymentId AND r.status = 'CONFIRMED'\n         )\n         AND COALESCE((\n            SELECT SUM(r.amountMinor)\n            FROM PaymentAllocationReversal r\n            WHERE r.refundId = NEW.refundId AND r.paymentId = NEW.paymentId\n         ), 0) + NEW.amountMinor >\n         (SELECT f.amountMinor\n          FROM PaymentRefund f\n          WHERE f.id = NEW.refundId AND f.paymentId = NEW.paymentId)\n        THEN RAISE(ABORT, 'Reversals exceed linked refund amount')\n    END;\nEND;",
        "CREATE TRIGGER IF NOT EXISTS PaymentAllocationReversal_immutable_update\nBEFORE UPDATE ON PaymentAllocationReversal\nBEGIN\n    SELECT RAISE(ABORT, 'PaymentAllocationReversal is append-only');\nEND;",
        "CREATE TRIGGER IF NOT EXISTS InstallmentCharge_validate_insert\nBEFORE INSERT ON InstallmentCharge\nWHEN NEW.effect = 'REDUCE' AND NEW.status = 'ACTIVE'\nBEGIN\n    SELECT CASE\n        WHEN COALESCE((\n            SELECT SUM(c.amountMinor)\n            FROM InstallmentCharge c\n            WHERE c.installmentId = NEW.installmentId\n              AND c.effect = 'REDUCE'\n              AND c.status = 'ACTIVE'\n        ), 0) + NEW.amountMinor >\n        (SELECT i.amountMinor FROM Installment i WHERE i.id = NEW.installmentId)\n        THEN RAISE(ABORT, 'Active reductions exceed installment base amount')\n    END;\nEND;",
        "CREATE TRIGGER IF NOT EXISTS InstallmentCharge_validate_void\nBEFORE UPDATE OF status ON InstallmentCharge\nWHEN NEW.status = 'VOIDED' AND OLD.status = 'ACTIVE'\nBEGIN\n    SELECT CASE\n        WHEN COALESCE((\n            SELECT SUM(a.netAllocationMinor)\n            FROM EffectivePaymentAllocation a\n            WHERE a.chargeId = OLD.id\n        ), 0) > 0\n        THEN RAISE(ABORT, 'Reverse charge allocations before voiding the charge')\n    END;\nEND;",
        "CREATE TRIGGER IF NOT EXISTS InstallmentCharge_immutable_fields\nBEFORE UPDATE OF planId, installmentId, type, effect, title, amountMinor, effectiveDate, description, createdAt\nON InstallmentCharge\nBEGIN\n    SELECT RAISE(ABORT, 'Charge details are immutable; void and create a corrected charge');\nEND;",
        "CREATE TRIGGER IF NOT EXISTS Installment_validate_nonnegative_amount_insert\nBEFORE INSERT ON Installment\nWHEN NEW.amountMinor < 0\nBEGIN\n    SELECT RAISE(ABORT, 'Installment amount cannot be negative');\nEND;",
        "CREATE TRIGGER IF NOT EXISTS Installment_validate_nonnegative_amount_update\nBEFORE UPDATE OF amountMinor ON Installment\nWHEN NEW.amountMinor < 0\nBEGIN\n    SELECT RAISE(ABORT, 'Installment amount cannot be negative');\nEND;"
     )

    // Rebuild revised guards instead of relying on CREATE IF NOT EXISTS:
    // existing databases may already contain the older definitions.
    private val invariantRevisionStatements = listOf(
        """DROP TRIGGER IF EXISTS PaymentAllocation_validate_insert""",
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
                WHEN COALESCE((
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
                WHEN NEW.installmentId IS NOT NULL
                 AND NEW.allocatedAmountMinor > COALESCE((
                    SELECT balanceMinor
                    FROM InstallmentFinancialBalance
                    WHERE installmentId = NEW.installmentId
                 ), 0)
                THEN RAISE(ABORT, 'Allocation exceeds installment outstanding balance')
            END;

            SELECT CASE
                WHEN NEW.chargeId IS NOT NULL
                 AND NEW.allocatedAmountMinor > COALESCE((
                    SELECT balanceMinor
                    FROM ChargeFinancialBalance
                    WHERE chargeId = NEW.chargeId
                 ), 0)
                THEN RAISE(ABORT, 'Allocation exceeds charge outstanding balance')
            END;
        END
        """.trimIndent(),
        """DROP TRIGGER IF EXISTS InstallmentCharge_validate_insert""",
        """
        CREATE TRIGGER InstallmentCharge_validate_insert
        BEFORE INSERT ON InstallmentCharge
        WHEN NEW.effect = 'REDUCE' AND NEW.status = 'ACTIVE'
        BEGIN
            SELECT CASE
                WHEN COALESCE((
                    SELECT SUM(c.amountMinor)
                    FROM InstallmentCharge c
                    WHERE c.installmentId = NEW.installmentId
                      AND c.effect = 'REDUCE'
                      AND c.status = 'ACTIVE'
                ), 0)
                + NEW.amountMinor
                + COALESCE((
                    SELECT SUM(a.netAllocationMinor)
                    FROM EffectivePaymentAllocation a
                    WHERE a.installmentId = NEW.installmentId
                ), 0)
                > (
                    SELECT i.amountMinor
                    FROM Installment i
                    WHERE i.id = NEW.installmentId
                )
                THEN RAISE(ABORT, 'Active reductions plus prior allocations exceed installment base amount')
            END;
        END
        """.trimIndent(),
        """DROP TRIGGER IF EXISTS Installment_validate_financial_balance_update""",
        """
        CREATE TRIGGER Installment_validate_financial_balance_update
        BEFORE UPDATE OF amountMinor ON Installment
        WHEN NEW.amountMinor < (
            COALESCE((
                SELECT SUM(c.amountMinor)
                FROM InstallmentCharge c
                WHERE c.installmentId = OLD.id
                  AND c.effect = 'REDUCE'
                  AND c.status = 'ACTIVE'
            ), 0)
            + COALESCE((
                SELECT SUM(a.netAllocationMinor)
                FROM EffectivePaymentAllocation a
                WHERE a.installmentId = OLD.id
            ), 0)
        )
        BEGIN
            SELECT RAISE(ABORT, 'Installment amount cannot be lower than active reductions and net allocations');
        END
        """.trimIndent(),
        """DROP TRIGGER IF EXISTS Payment_prevent_reactivation""",
        """
        CREATE TRIGGER Payment_prevent_reactivation
        BEFORE UPDATE OF status ON Payment
        WHEN OLD.status = 'VOIDED' AND NEW.status = 'CONFIRMED'
        BEGIN
            SELECT RAISE(ABORT, 'A voided payment is terminal; create a new corrected payment');
        END
        """.trimIndent(),
        """DROP TRIGGER IF EXISTS PaymentRefund_prevent_reactivation""",
        """
        CREATE TRIGGER PaymentRefund_prevent_reactivation
        BEFORE UPDATE OF status ON PaymentRefund
        WHEN OLD.status = 'VOIDED' AND NEW.status = 'CONFIRMED'
        BEGIN
            SELECT RAISE(ABORT, 'A voided refund is terminal; create a new refund record');
        END
        """.trimIndent(),
        """DROP TRIGGER IF EXISTS InstallmentCharge_prevent_reactivation""",
        """
        CREATE TRIGGER InstallmentCharge_prevent_reactivation
        BEFORE UPDATE OF status ON InstallmentCharge
        WHEN OLD.status = 'VOIDED' AND NEW.status = 'ACTIVE'
        BEGIN
            SELECT RAISE(ABORT, 'A voided charge is terminal; create a corrected charge');
        END
        """.trimIndent()
    )

    fun install(driver: SqlDriver) {
        statements.forEach { statement ->
            driver.execute(null, statement, 0)
        }
        invariantRevisionStatements.forEach { statement ->
            driver.execute(null, statement, 0)
        }
    }
}
