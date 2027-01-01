package com.alfamaniya.ghestyar.feature.installments

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.format.formatGroupedNumber
import com.alfamaniya.ghestyar.core.format.formatPersianDate
import com.alfamaniya.ghestyar.core.format.toPersianDigits
import com.alfamaniya.ghestyar.core.ui.LiquidGlassCard
import com.alfamaniya.ghestyar.domain.date.formatJalaliDate
import com.alfamaniya.ghestyar.domain.date.jalaliFromEpochDay
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDigits
import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.model.InstallmentPlanStatus
import com.alfamaniya.ghestyar.domain.model.InstallmentPlanSummary
import com.alfamaniya.ghestyar.domain.model.PlanItem
import com.alfamaniya.ghestyar.domain.model.summarizeInstallmentPlan
import com.alfamaniya.ghestyar.domain.repository.FinancialLedgerRepository
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/** Lists active installment plans using summaries derived from their actual installment rows. */
@OptIn(ExperimentalTime::class)
@Composable
fun InstallmentManagementScreen(
    plans: List<PlanItem>,
    installments: List<InstallmentItem>,
    financialLedgerRepository: FinancialLedgerRepository,
    onOpenPlan: (String) -> Unit,
    onSavePlan: (PlanItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayJalaliDate = remember {
        val epochDay = Clock.System.todayIn(TimeZone.currentSystemDefault())
            .toEpochDays()
            .toLong()
        val today = jalaliFromEpochDay(epochDay)
        toPersianDigits(formatJalaliDate(today.year, today.month, today.day))
    }
    val summaries = plans.associate { plan ->
        val ledgerBalances = financialLedgerRepository.getInstallmentBalances(plan.id)
            .associate { it.installmentId to it.balanceMinor }
        val activeReductions = financialLedgerRepository.getCharges()
            .asSequence()
            .filter { it.planId == plan.id && it.effect == "REDUCE" && it.status == "ACTIVE" }
            .groupBy { it.installmentId }
            .mapNotNull { (installmentId, charges) ->
                installmentId?.let { it to charges.sumOf { charge -> charge.amountMinor } }
            }
            .toMap()
        val addChargeOutstandingMinor = financialLedgerRepository.getChargeBalances(plan.id)
            .sumOf { it.balanceMinor }
            .coerceAtLeast(0L)
        plan.id to summarizeInstallmentPlan(
            planId = plan.id,
            installments = installments,
            todayJalaliDate = todayJalaliDate,
            ledgerBalances = ledgerBalances,
            activeReductionAmounts = activeReductions,
            addChargeOutstandingMinor = addChargeOutstandingMinor
        )
    }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (plans.isEmpty()) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("هنوز مجموعه فعالی ثبت نشده است.", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "از دکمه «افزودن اقساط» برای ثبت اولین مجموعه استفاده کن.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(plans, key = { it.id }) { plan ->
                    val summary = summaries.getValue(plan.id)
                    InstallmentOverviewCard(
                        plan = plan,
                        summary = summary,
                        onOpen = { onOpenPlan(plan.id) },
                        onSavePlan = onSavePlan
                    )
                }
            }
        }
    }
}

@Composable
private fun InstallmentOverviewCard(
    plan: PlanItem,
    summary: InstallmentPlanSummary,
    onOpen: () -> Unit,
    onSavePlan: (PlanItem) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val currency = if (plan.currencyCode == "IRR") "ریال" else plan.currencyCode
    val progressPercent = (summary.progress.coerceIn(0f, 1f) * 100).toInt()
    val daysUntilNextDue = summary.daysUntilNextDue
    var showEditDialog by remember(plan.id) { mutableStateOf(false) }
    var titleDraft by remember(plan.id) { mutableStateOf(plan.title) }
    var bankNameDraft by remember(plan.id) { mutableStateOf(plan.bankName.orEmpty()) }
    var accountIdentifierDraft by remember(plan.id) { mutableStateOf(plan.accountIdentifier.orEmpty()) }
    var firstDueDateDraft by remember(plan.id) { mutableStateOf(plan.firstDueDate) }
    var createdDateDraft by remember(plan.id) { mutableStateOf(plan.createdDate.orEmpty()) }
    var installmentCountDraft by remember(plan.id) { mutableStateOf(plan.installmentCount?.toString().orEmpty()) }
    var defaultAmountDraft by remember(plan.id) { mutableStateOf(plan.defaultAmountMinor?.toString().orEmpty()) }
    var editError by remember(plan.id) { mutableStateOf<String?>(null) }

    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 0.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(plan.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        plan.bankName?.takeIf { it.isNotBlank() } ?: "بانک ثبت نشده",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    PlanStatusBadge(summary.status)
                    TextButton(
                        onClick = {
                            titleDraft = plan.title
                            bankNameDraft = plan.bankName.orEmpty()
                            accountIdentifierDraft = plan.accountIdentifier.orEmpty()
                            firstDueDateDraft = plan.firstDueDate
                            createdDateDraft = plan.createdDate.orEmpty()
                            installmentCountDraft = plan.installmentCount?.toString().orEmpty()
                            defaultAmountDraft = plan.defaultAmountMinor?.toString().orEmpty()
                            editError = null
                            showEditDialog = true
                        }
                    ) { Text("ویرایش اطلاعات") }
                }
            }

            Box(
                Modifier.fillMaxWidth().height(1.dp)
                    .background(colors.outlineVariant.copy(alpha = 0.55f))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OverviewValue(
                    label = "مجموع مبلغ اقساط",
                    value = "${formatGroupedNumber(summary.totalAmountMinor)} $currency",
                    modifier = Modifier.weight(1f)
                )
                OverviewValue(
                    label = "مبلغ هر قسط",
                    value = installmentAmountLabel(summary, currency),
                    modifier = Modifier.weight(1f)
                )
            }

            if (summary.addChargeOutstandingMinor > 0L) {
                OverviewValue(
                    label = "هزینه‌های افزایشی ADD",
                    value = "${formatGroupedNumber(summary.addChargeOutstandingMinor)} $currency",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PaymentSummary(
                    label = "پرداخت‌شده",
                    count = summary.paidCount,
                    amount = summary.paidAmountMinor,
                    currency = currency,
                    modifier = Modifier.weight(1f)
                )
                PaymentSummary(
                    label = "باقی‌مانده",
                    count = summary.remainingCount,
                    amount = summary.remainingAmountMinor,
                    currency = currency,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("پیشرفت بازپرداخت", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "${toPersianDigits(progressPercent.toString())}٪",
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                }
                Box(
                    modifier = Modifier.fillMaxWidth().height(8.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(summary.progress.coerceIn(0f, 1f))
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(colors.primary)
                    )
                }
                Text(
                    "${toPersianDigits(summary.paidCount.toString())} قسط از ${toPersianDigits(summary.totalCount.toString())} قسط پرداخت شده است",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("اولین سررسید", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        formatPersianDate(plan.firstDueDate),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    nextDueDescription(summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (daysUntilNextDue != null && daysUntilNextDue < 0L) {
                        colors.error
                    } else {
                        colors.onSurfaceVariant
                    }
                )
            }

            Text(
                "مشاهده جزئیات",
                modifier = Modifier.align(Alignment.End),
                color = colors.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("ویرایش اطلاعات برنامه") },
            text = {
                Column(
                    modifier = Modifier.height(440.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it; editError = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("نام قسط/وام") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = bankNameDraft,
                        onValueChange = { bankNameDraft = it; editError = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("نام بانک (اختیاری)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = accountIdentifierDraft,
                        onValueChange = { accountIdentifierDraft = it; editError = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("شماره حساب / شناسه قرارداد (اختیاری)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = firstDueDateDraft,
                        onValueChange = { firstDueDateDraft = it; editError = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("اولین سررسید شمسی") },
                        placeholder = { Text("۱۴۰۵/۰۱/۱۰") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = createdDateDraft,
                        onValueChange = { createdDateDraft = it; editError = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("تاریخ ایجاد (اختیاری)") },
                        placeholder = { Text("۱۴۰۵/۰۱/۰۱") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = installmentCountDraft,
                        onValueChange = { installmentCountDraft = normalizeJalaliDigits(it).filter(Char::isDigit); editError = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("تعداد برنامه‌ریزی‌شده (اختیاری، ۱ تا ۶۰۰)") },
                        singleLine = true
                    )
                    Text(
                        "تعداد واقعی ثبت‌شده: ${toPersianDigits(summary.totalCount.toString())} قسط. این مقدار از ردیف‌های واقعی محاسبه می‌شود؛ تغییر تعداد برنامه‌ریزی‌شده، قسطی ایجاد یا حذف نمی‌کند. برای افزودن قسط از صفحه جزئیات برنامه استفاده کن.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = defaultAmountDraft,
                        onValueChange = { defaultAmountDraft = it.filter(Char::isDigit); editError = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("مبلغ پیش‌فرض هر قسط به ریال (اختیاری)") },
                        singleLine = true
                    )
                    Text(
                        "واحد پول: ریال (در نسخه فعلی قابل تغییر نیست تا محاسبات و تخصیص‌های مالی ناسازگار نشوند).",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                    editError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val countValue = normalizeJalaliDigits(installmentCountDraft).filter(Char::isDigit).toLongOrNull()
                        val amountValue = normalizeJalaliDigits(defaultAmountDraft).filter(Char::isDigit).toLongOrNull()
                        when {
                            titleDraft.isBlank() -> editError = "نام قسط/وام نمی‌تواند خالی باشد."
                            installmentCountDraft.isNotBlank() && (countValue == null || countValue !in 1L..600L) ->
                                editError = "تعداد اقساط باید بین ۱ تا ۶۰۰ باشد."
                            defaultAmountDraft.isNotBlank() && amountValue == null ->
                                editError = "مبلغ پیش‌فرض معتبر نیست."
                            else -> {
                                try {
                                    onSavePlan(
                                        plan.copy(
                                            title = titleDraft.trim(),
                                            bankName = bankNameDraft.trim().takeIf(String::isNotEmpty),
                                            accountIdentifier = accountIdentifierDraft.trim().takeIf(String::isNotEmpty),
                                            firstDueDate = firstDueDateDraft.trim(),
                                            createdDate = createdDateDraft.trim().takeIf(String::isNotEmpty),
                                            installmentCount = if (installmentCountDraft.isBlank()) null else countValue,
                                            defaultAmountMinor = if (defaultAmountDraft.isBlank()) null else amountValue
                                        )
                                    )
                                    showEditDialog = false
                                    editError = null
                                } catch (error: Exception) {
                                    editError = error.message ?: "ذخیره تغییرات انجام نشد. تاریخ‌ها را بررسی کن."
                                }
                            }
                        }
                    }
                ) { Text("ذخیره اطلاعات") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("انصراف") } }
        )
    }
}

@Composable
private fun OverviewValue(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.58f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PaymentSummary(
    label: String,
    count: Int,
    amount: Long,
    currency: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.42f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            "${toPersianDigits(count.toString())} قسط",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            "${formatGroupedNumber(amount)} $currency",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PlanStatusBadge(status: InstallmentPlanStatus) {
    val colors = MaterialTheme.colorScheme
    val (label, background, foreground) = when (status) {
        InstallmentPlanStatus.EMPTY -> Triple("بدون قسط", colors.surfaceVariant, colors.onSurfaceVariant)
        InstallmentPlanStatus.NOT_STARTED -> Triple("در انتظار پرداخت", colors.tertiaryContainer, colors.onTertiaryContainer)
        InstallmentPlanStatus.IN_PROGRESS -> Triple("در حال پرداخت", colors.secondaryContainer, colors.onSecondaryContainer)
        InstallmentPlanStatus.SETTLED -> Triple("تسویه‌شده", colors.primaryContainer, colors.onPrimaryContainer)
    }
    Surface(color = background, shape = RoundedCornerShape(50)) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            color = foreground,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun installmentAmountLabel(summary: InstallmentPlanSummary, currency: String): String {
    val uniformAmount = summary.uniformInstallmentAmountMinor
    return when {
        summary.totalCount == 0 -> "ثبت نشده"
        uniformAmount == null -> "متغیر"
        else -> "${formatGroupedNumber(uniformAmount)} $currency"
    }
}

private fun nextDueDescription(summary: InstallmentPlanSummary): String {
    val daysUntilNextDue = summary.daysUntilNextDue
    return when {
        summary.status == InstallmentPlanStatus.EMPTY -> "هنوز قسطی برای این مجموعه ثبت نشده است."
        !summary.hasUnpaidInstallments -> "تمام اقساط تسویه شده‌اند"
        daysUntilNextDue == null -> "تاریخ سررسید قسط بعدی معتبر نیست."
        daysUntilNextDue > 0L -> "${toPersianDigits(daysUntilNextDue.toString())} روز مانده تا سررسید بعدی"
        daysUntilNextDue == 0L -> "سررسید قسط بعدی امروز است"
        else -> "${toPersianDigits((-daysUntilNextDue).toString())} روز از سررسید گذشته است"
    }
}
