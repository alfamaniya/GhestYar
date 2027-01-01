package com.alfamaniya.ghestyar.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class InstallmentReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        Thread {
            try {
                val dependencies = AndroidAppDependencies.create(context)
                val scheduler = AndroidReminderScheduler(
                    context,
                    dependencies.installmentRepository,
                    dependencies.financialLedgerRepository,
                    dependencies.reminderPreferences
                )
                when (intent.action) {
                    AndroidReminderScheduler.ACTION_SNOOZE -> {
                        intent.getStringExtra(AndroidReminderScheduler.EXTRA_INSTALLMENT_ID)
                            ?.let(scheduler::snooze)
                    }
                    AndroidReminderScheduler.ACTION_REMIND -> {
                        intent.getStringExtra(AndroidReminderScheduler.EXTRA_INSTALLMENT_ID)
                            ?.let(scheduler::handleReminder)
                    }
                    Intent.ACTION_BOOT_COMPLETED,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED,
                    Intent.ACTION_MY_PACKAGE_REPLACED -> scheduler.rescheduleAll()
                }
            } catch (_: Exception) {
                android.util.Log.e("GhestYarReminders", "Failed to process reminder broadcast")
            } finally {
                pendingResult.finish()
            }
        }.start()
    }
}
