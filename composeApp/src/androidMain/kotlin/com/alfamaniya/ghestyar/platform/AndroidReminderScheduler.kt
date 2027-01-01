package com.alfamaniya.ghestyar.platform

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.alfamaniya.ghestyar.domain.date.epochDayOfMonthStart
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDate
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDigits
import com.alfamaniya.ghestyar.domain.date.isValidJalaliDate
import com.alfamaniya.ghestyar.domain.repository.FinancialLedgerRepository
import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository
import com.alfamaniya.ghestyar.feature.reminders.data.ReminderPreferences
import java.time.LocalDate
import java.time.ZoneId

/** Android-owned local reminder scheduler. Alarms are inexact by design. */
class AndroidReminderScheduler(
    context: Context,
    private val repository: InstallmentRepository,
    private val financialLedgerRepository: FinancialLedgerRepository,
    private val preferences: ReminderPreferences
) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val notificationManager =
        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val state = appContext.getSharedPreferences("ghestyar_reminder_runtime", Context.MODE_PRIVATE)

    fun rescheduleAll() {
        val previouslyKnownIds = state.getStringSet(KEY_KNOWN_IDS, emptySet()).orEmpty().toSet()
        cancelPreviouslyScheduled()
        val settings = preferences.getSettings()
        if (!settings.enabled || !notificationsAllowed()) {
            previouslyKnownIds.forEach { notificationManager.cancel(it.hashCode()) }
            state.edit().remove(KEY_KNOWN_IDS).apply()
            return
        }

        createNotificationChannel()
        val today = LocalDate.now()
        val scheduledIds = mutableSetOf<String>()
        val activeUnpaidIds = mutableSetOf<String>()
        repository.getPlans().filterNot { it.isArchived }.forEach { plan ->
            val balances = financialLedgerRepository
                .getInstallmentBalances(plan.id)
                .associate { it.installmentId to it.balanceMinor }
            repository.getInstallments(plan.id)
                .filter { (balances[it.id] ?: it.amountMinor) > 0L }
                .forEach installmentLoop@{ installment ->
                activeUnpaidIds += installment.id
                val jalali = parseJalaliDate(installment.dueDate) ?: return@installmentLoop
                val due = LocalDate.ofEpochDay(
                    epochDayOfMonthStart(jalali.year, jalali.month) + jalali.day - 1
                )
                val overdue = due.isBefore(today)
                if (overdue && !settings.overdueEnabled) return@installmentLoop

                val firstAllowed = if (overdue) today else due.minusDays(settings.daysBeforeDue.toLong())
                val lastAllowed = if (overdue || settings.onDueDate) due else due.minusDays(1)
                if (!overdue && lastAllowed.isBefore(firstAllowed)) return@installmentLoop

                var nextDate = maxOf(today, firstAllowed)
                val lastNotified = state.getString(lastNotifiedKey(installment.id, installment.dueDate), null)
                    ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                if (lastNotified != null && !lastNotified.isAfter(today) && !lastNotified.isBefore(nextDate)) {
                    nextDate = lastNotified.plusDays(1)
                }
                if (!overdue && nextDate.isAfter(lastAllowed) &&
                    !(settings.overdueEnabled && !today.isBefore(due))
                ) return@installmentLoop

                val snoozeUntil = state.getLong(snoozeKey(installment.id, installment.dueDate), 0L)
                val triggerAt = if (snoozeUntil > System.currentTimeMillis()) {
                    snoozeUntil
                } else {
                    reminderTimeMillis(nextDate, settings.reminderTime)
                }
                scheduleAlarm(installment.id, triggerAt)
                scheduledIds += installment.id
            }
        }
        state.edit()
            .putStringSet(KEY_SCHEDULED_IDS, scheduledIds)
            .putStringSet(KEY_KNOWN_IDS, activeUnpaidIds)
            .apply()
        previouslyKnownIds.filterNot { it in activeUnpaidIds }
            .forEach { notificationManager.cancel(it.hashCode()) }
    }

    fun handleReminder(installmentId: String) {
        val settings = preferences.getSettings()
        if (!settings.enabled || !notificationsAllowed()) {
            rescheduleAll()
            return
        }
        val plan = repository.getPlans().firstOrNull { candidate ->
            if (candidate.isArchived) return@firstOrNull false
            val balance = financialLedgerRepository
                .getInstallmentBalances(candidate.id)
                .firstOrNull { it.installmentId == installmentId }
                ?.balanceMinor
            val installment = repository.getInstallments(candidate.id)
                .firstOrNull { it.id == installmentId }
            balance != null && installment != null && balance > 0L
        } ?: run {
            rescheduleAll()
            return
        }
        val balance = financialLedgerRepository
            .getInstallmentBalances(plan.id)
            .firstOrNull { it.installmentId == installmentId }
            ?.balanceMinor
            ?: return
        val installment = repository.getInstallments(plan.id)
            .firstOrNull { it.id == installmentId }
            ?.takeIf { balance > 0L }
            ?: run { rescheduleAll(); return }

        val dueJalali = parseJalaliDate(installment.dueDate)
        val dueDate = dueJalali?.let { LocalDate.ofEpochDay(epochDayOfMonthStart(it.year, it.month) + it.day - 1) }
        val overdue = dueDate?.isBefore(LocalDate.now()) == true
        createNotificationChannel()
        val notificationId = installmentId.hashCode()
        val openIntent = appContext.packageManager.getLaunchIntentForPackage(appContext.packageName)
        val contentPendingIntent = openIntent?.let {
            PendingIntent.getActivity(
                appContext, notificationId, it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        val snoozeIntent = Intent(appContext, InstallmentReminderReceiver::class.java).apply {
            action = ACTION_SNOOZE
            data = Uri.parse("ghestyar://reminder/snooze/" + installmentId)
            putExtra(EXTRA_INSTALLMENT_ID, installmentId)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            appContext, notificationId, snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.Notification.Builder(appContext, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            android.app.Notification.Builder(appContext)
        }
        val privateBody = "برای مشاهده جزئیات، قسط‌یار را باز کنید."
        val notification = builder
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("یادآوری قسط‌یار")
            .setContentText(privateBody)
            .setStyle(android.app.Notification.BigTextStyle().bigText(privateBody))
            .setVisibility(android.app.Notification.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setCategory(android.app.Notification.CATEGORY_REMINDER)
            .apply {
                if (overdue && settings.overdueEnabled) {
                    addAction(android.app.Notification.Action.Builder(
                        android.R.drawable.ic_lock_idle_alarm,
                        "تعویق " + settings.snoozeDays + " روزه",
                        snoozePendingIntent
                    ).build())
                }
                if (contentPendingIntent != null) setContentIntent(contentPendingIntent)
            }
            .build()

        notificationManager.notify(notificationId, notification)
        state.edit()
            .putString(lastNotifiedKey(installmentId, installment.dueDate), LocalDate.now().toString())
            .remove(snoozeKey(installmentId, installment.dueDate))
            .apply()
        rescheduleAll()
    }

    fun snooze(installmentId: String) {
        val settings = preferences.getSettings()
        if (!settings.enabled || !settings.overdueEnabled || settings.snoozeDays !in 1..10) return
        val activePlans = repository.getPlans().filterNot { it.isArchived }
        val installment = activePlans.asSequence()
            .flatMap { plan ->
                val balances = financialLedgerRepository
                    .getInstallmentBalances(plan.id)
                    .associate { it.installmentId to it.balanceMinor }
                repository.getInstallments(plan.id)
                    .asSequence()
                    .filter { (balances[it.id] ?: it.amountMinor) > 0L }
            }
            .firstOrNull { it.id == installmentId } ?: return
        val dueJalali = parseJalaliDate(installment.dueDate) ?: return
        val dueDate = LocalDate.ofEpochDay(epochDayOfMonthStart(dueJalali.year, dueJalali.month) + dueJalali.day - 1)
        if (!dueDate.isBefore(LocalDate.now())) return
        val hour = settings.reminderTime.substringBefore(':').toIntOrNull()?.coerceIn(0, 23) ?: 9
        val minute = settings.reminderTime.substringAfter(':').toIntOrNull()?.coerceIn(0, 59) ?: 0
        val until = LocalDate.now().plusDays(settings.snoozeDays.toLong())
            .atTime(hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        state.edit().putLong(snoozeKey(installmentId, installment.dueDate), until).apply()
        notificationManager.cancel(installmentId.hashCode())
        scheduleAlarm(installmentId, until)
    }

    private fun cancelPreviouslyScheduled() {
        val previousIds = state.getStringSet(KEY_SCHEDULED_IDS, emptySet()).orEmpty().toSet()
        previousIds.forEach(::cancelAlarm)
        state.edit().remove(KEY_SCHEDULED_IDS).apply()
    }

    private fun scheduleAlarm(installmentId: String, triggerAt: Long) {
        val intent = Intent(appContext, InstallmentReminderReceiver::class.java).apply {
            action = ACTION_REMIND
            data = Uri.parse("ghestyar://reminder/" + installmentId)
            putExtra(EXTRA_INSTALLMENT_ID, installmentId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext, installmentId.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            maxOf(triggerAt, System.currentTimeMillis() + 1_000L),
            pendingIntent
        )
    }

    private fun cancelAlarm(installmentId: String) {
        val intent = Intent(appContext, InstallmentReminderReceiver::class.java).apply {
            action = ACTION_REMIND
            data = Uri.parse("ghestyar://reminder/" + installmentId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext, installmentId.hashCode(), intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pendingIntent?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
    }

    private fun reminderTimeMillis(date: LocalDate, value: String): Long {
        val hour = value.substringBefore(':').toIntOrNull()?.coerceIn(0, 23) ?: 9
        val minute = value.substringAfter(':').toIntOrNull()?.coerceIn(0, 59) ?: 0
        val scheduled = date.atTime(hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return if (scheduled <= System.currentTimeMillis()) System.currentTimeMillis() + 1_000L else scheduled
    }

    private fun parseJalaliDate(value: String): com.alfamaniya.ghestyar.domain.date.JalaliDate? {
        val normalized = normalizeJalaliDate(normalizeJalaliDigits(value))
        if (!isValidJalaliDate(normalized)) return null
        val parts = normalized.split("/")
        return com.alfamaniya.ghestyar.domain.date.JalaliDate(
            parts[0].toInt(), parts[1].toInt(), parts[2].toInt()
        )
    }

    private fun notificationsAllowed(): Boolean =
        (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            appContext.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED) &&
            notificationManager.areNotificationsEnabled()

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationManager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID, "یادآوری اقساط", NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "یادآوری سررسید و اقساط معوق در قسط‌یار" }
            )
        }
    }

    private fun lastNotifiedKey(id: String, dueDate: String) = "last_notified_" + id + "_" + dueDate
    private fun snoozeKey(id: String, dueDate: String) = "snooze_until_" + id + "_" + dueDate

    companion object {
        const val ACTION_REMIND = "com.alfamaniya.ghestyar.action.REMIND"
        const val ACTION_SNOOZE = "com.alfamaniya.ghestyar.action.SNOOZE"
        const val EXTRA_INSTALLMENT_ID = "installment_id"
        private const val CHANNEL_ID = "installment_reminders"
        private const val KEY_SCHEDULED_IDS = "scheduled_ids"
        private const val KEY_KNOWN_IDS = "known_installment_ids"
    }
}
