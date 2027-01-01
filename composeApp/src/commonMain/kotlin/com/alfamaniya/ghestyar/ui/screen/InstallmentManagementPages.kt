package com.alfamaniya.ghestyar.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.ui.LiquidGlassCard
import com.alfamaniya.ghestyar.core.format.formatGroupedNumber
import com.alfamaniya.ghestyar.core.format.formatPersianDate
import com.alfamaniya.ghestyar.core.format.toPersianDigits
import com.alfamaniya.ghestyar.domain.date.epochDayOfMonthStart
import com.alfamaniya.ghestyar.domain.date.formatJalaliDate
import com.alfamaniya.ghestyar.domain.date.jalaliMonthLength
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDigits
import com.alfamaniya.ghestyar.domain.date.isValidJalaliDate
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDate
import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.model.PlanItem
import com.alfamaniya.ghestyar.domain.model.takeVisibleCharacters
import com.alfamaniya.ghestyar.domain.model.visibleCharacterCount
import com.alfamaniya.ghestyar.domain.repository.FinancialLedgerRepository
import com.alfamaniya.ghestyar.domain.repository.LegacyInstallmentPaymentStateSummary
import kotlinx.coroutines.launch

@Composable
fun PlansPage(
    plans: List<PlanItem>,
    installments: List<InstallmentItem>,
    financialLedgerRepository: FinancialLedgerRepository,
    modifier: Modifier,
    onEditPlan: (String) -> Unit,
    onArchivePlan: (String) -> Unit
) {
    var pendingArchive by remember { mutableStateOf<PlanItem?>(null) }
    Column(modifier.fillMaxSize().padding(16.dp)) {
        Text("مجموعه‌های اقساط", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("اطلاعات هر مجموعه و تمام اقساط ماهانه آن را مدیریت کن.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        if (plans.isEmpty()) {
            LiquidGlassCard(contentPadding = 0.dp) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("هنوز مجموعه‌ای ثبت نکرده‌ای")
                    Text("برای شروع، دکمه + را بزن.")
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(plans, key = { it.id }) { plan ->
                    val rows = installments.filter { it.planId == plan.id }
                    val totalAmount = rows.sumOf { it.amountMinor }
                    val balances = financialLedgerRepository
                        .getInstallmentBalances(plan.id)
                        .associate { it.installmentId to it.balanceMinor }
                    val paidCount = rows.count { (balances[it.id] ?: it.amountMinor) <= 0L }
                    LiquidGlassCard(Modifier.fillMaxWidth(), contentPadding = 0.dp) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(plan.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("بانک: ${plan.bankName?.takeIf { it.isNotBlank() } ?: "ثبت نشده"}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("شناسه حساب: ${plan.accountIdentifier?.takeIf { it.isNotBlank() }?.let(::toPersianDigits) ?: "ثبت نشده"}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("اولین سررسید: ${formatPersianDate(plan.firstDueDate)}")
                            Text("برنامه‌ریزی‌شده: ${toPersianDigits((plan.installmentCount ?: rows.size).toString())}  •  تعداد واقعی: ${toPersianDigits(rows.size.toString())}")
                            Text("مجموع مبالغ: ${formatGroupedNumber(totalAmount)} ${plan.currencyCode}")
                            Text("پرداخت‌شده: ${toPersianDigits(paidCount.toString())}  •  باقی‌مانده: ${toPersianDigits((rows.size - paidCount).toString())}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onEditPlan(plan.id) }, modifier = Modifier.weight(1f)) {
                                    Text("ویرایش اقساط")
                                }
                                OutlinedButton(onClick = { pendingArchive = plan }, modifier = Modifier.weight(1f)) {
                                    Text("حذف")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingArchive?.let { plan ->
        AlertDialog(
            onDismissRequest = { pendingArchive = null },
            title = { Text("حذف مجموعه اقساط") },
            text = { Text("مجموعه «${plan.title}» و تمام اقساط آن بایگانی می‌شوند. اطلاعات حذف نخواهد شد و سررسیدها در تقویم با رنگ مخصوص نمایش داده می‌شوند.") },
            confirmButton = {
                Button(onClick = {
                    onArchivePlan(plan.id)
                    pendingArchive = null
                }) { Text("حذف و بایگانی") }
            },
            dismissButton = {
                TextButton(onClick = { pendingArchive = null }) { Text("انصراف") }
            }
        )
    }
}

/**
 * Single continuous installment timeline. Every field is saved independently;
 * no whole-card save action is used.
 */
@Composable
fun RowsPage(
    plan: PlanItem?,
    rows: List<InstallmentItem>,
    financialLedgerRepository: FinancialLedgerRepository,
    modifier: Modifier,
    onUpdateDescription: (String, String?) -> Unit,
    onUpdateAmount: (String, Long) -> Unit,
    onUpdateDueDate: (String, String) -> Unit,
    onFinancialDataChanged: () -> Unit
) {
    var editMode by remember(plan?.id) { mutableStateOf(false) }
    var dirtyRows by remember(plan?.id) { mutableStateOf(emptySet<String>()) }
    var legacyRefreshKey by remember(plan?.id) { mutableIntStateOf(0) }
    val legacyStates = remember(plan?.id, rows, legacyRefreshKey) {
        plan?.let { selectedPlan ->
            financialLedgerRepository.getLegacyInstallmentPaymentStates(selectedPlan.id)
                .associateBy { it.installmentId }
        } ?: emptyMap()
    }
    val balances = remember(plan?.id, rows, legacyRefreshKey) {
        plan?.let { selectedPlan ->
            financialLedgerRepository
                .getInstallmentBalances(selectedPlan.id)
                .associate { it.installmentId to it.balanceMinor }
        } ?: emptyMap()
    }
    var showExitWarning by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val orderedRows = remember(rows) { rows.sortedBy { it.sequenceNumber } }

    fun setDirty(installmentId: String, dirty: Boolean) {
        dirtyRows = if (dirty) dirtyRows + installmentId else dirtyRows - installmentId
    }

    fun commitField(message: String, update: () -> Unit, undo: () -> Unit): Boolean {
        return try {
            update()
            snackbarHostState.currentSnackbarData?.dismiss()
            scope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = "بازگردانی",
                    withDismissAction = true
                )
                if (result == SnackbarResult.ActionPerformed) {
                    try {
                        undo()
                        snackbarHostState.showSnackbar("تغییر قبلی بازیابی شد.")
                    } catch (_: Exception) {
                        snackbarHostState.showSnackbar("بازگردانی انجام نشد؛ مقدار فعلی حفظ شد.")
                    }
                }
            }
            true
        } catch (error: Exception) {
            scope.launch {
                snackbarHostState.showSnackbar(
                    error.message?.takeIf { it.isNotBlank() } ?: "ذخیره تغییرات انجام نشد. دوباره تلاش کن."
                )
            }
            false
        }
    }

    Box(modifier.fillMaxSize().padding(16.dp)) {
        if (plan == null) {
            Text("ابتدا یک مجموعه اقساط انتخاب کن.")
        } else {
            LiquidGlassCard(Modifier.fillMaxSize(), contentPadding = 0.dp) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 72.dp)
                ) {
                    item(key = "plan-header") {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("جزئیات اقساط", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text(plan.title, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (editMode && dirtyRows.isNotEmpty()) {
                                            showExitWarning = true
                                        } else {
                                            editMode = !editMode
                                            dirtyRows = emptySet()
                                        }
                                    }
                                ) {
                                    Text(if (editMode) "پایان ویرایش" else "ویرایش")
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "شناسه حساب: ${plan.accountIdentifier?.takeIf { it.isNotBlank() }?.let(::toPersianDigits) ?: "ثبت نشده"}  •  ${toPersianDigits(orderedRows.size.toString())} قسط",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!plan.bankName.isNullOrBlank()) {
                                Text("بانک: ${plan.bankName}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (editMode) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "حالت ویرایش فعال است؛ تغییر هر فیلد پس از تأیید خودش ذخیره می‌شود.",
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        HorizontalDivider()
                    }

                    if (orderedRows.isEmpty()) {
                        item(key = "empty") {
                            Text(
                                "برای این مجموعه هنوز قسطی ثبت نشده است.",
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(orderedRows, key = { it.id }) { item ->
                            val index = orderedRows.indexOfFirst { it.id == item.id }
                            InstallmentTimelineRow(
                                item = item,
                                balances = balances,
                                legacyState = legacyStates[item.id],
                                onLegacyStateChanged = {
                                    legacyRefreshKey++
                                    onFinancialDataChanged()
                                },
                                currencyCode = plan.currencyCode,
                                editMode = editMode,
                                previousDueDate = orderedRows.getOrNull(index - 1)?.dueDate,
                                nextDueDate = orderedRows.getOrNull(index + 1)?.dueDate,
                                onDirtyChanged = { dirty -> setDirty(item.id, dirty) },
                                onCommit = ::commitField,
                                onSaveDescription = { value -> onUpdateDescription(item.id, value) },
                                onSaveAmount = { value -> onUpdateAmount(item.id, value) },
                                onSaveDueDate = { value -> onUpdateDueDate(item.id, value) },
                                installments = orderedRows,
                                financialLedgerRepository = financialLedgerRepository,
                                onFinancialDataChanged = onFinancialDataChanged
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showExitWarning) {
        AlertDialog(
            onDismissRequest = { showExitWarning = false },
            title = { Text("تغییر تأییدنشده") },
            text = { Text("هنوز مقداری را تأیید و ذخیره نکرده‌ای. با خروج، فقط تغییرهای ذخیره‌نشده لغو می‌شوند؛ تغییرهای قبلی حفظ خواهند شد.") },
            confirmButton = {
                TextButton(onClick = {
                    editMode = false
                    dirtyRows = emptySet()
                    showExitWarning = false
                }) { Text("لغو تغییر تأییدنشده و خروج") }
            },
            dismissButton = {
                TextButton(onClick = { showExitWarning = false }) { Text("بازگشت به ویرایش") }
            }
        )
    }
}

@Composable
private fun InstallmentTimelineRow(
    item: InstallmentItem,
    balances: Map<String, Long>,
    legacyState: LegacyInstallmentPaymentStateSummary?,
    onLegacyStateChanged: () -> Unit,
    currencyCode: String,
    installments: List<InstallmentItem>,
    financialLedgerRepository: FinancialLedgerRepository,
    onFinancialDataChanged: () -> Unit,
    editMode: Boolean,
    previousDueDate: String?,
    nextDueDate: String?,
    onDirtyChanged: (Boolean) -> Unit,
    onCommit: (String, () -> Unit, () -> Unit) -> Boolean,
    onSaveDescription: (String?) -> Unit,
    onSaveAmount: (Long) -> Unit,
    onSaveDueDate: (String) -> Unit
) {
    var editingField by remember(item.id, editMode) { mutableStateOf<String?>(null) }
    var descriptionDraft by remember(item.id, editMode) { mutableStateOf(item.description.orEmpty()) }
    var amountDraft by remember(item.id, editMode) { mutableStateOf(item.amountMinor.toString()) }
    var showDatePicker by remember(item.id, editMode) { mutableStateOf(false) }
    var pendingDateWarning by remember(item.id, editMode) { mutableStateOf<String?>(null) }
    var errorText by remember(item.id, editMode) { mutableStateOf<String?>(null) }

    fun beginEditing(field: String) {
        val pendingChanges = when (editingField) {
            "description" -> descriptionDraft != item.description.orEmpty()
            "amount" -> amountDraft != item.amountMinor.toString()
            else -> false
        }
        when {
            editingField == field -> Unit
            pendingChanges -> errorText = "ابتدا تغییر فعلی را تأیید یا لغو کن."
            else -> {
                editingField = field
                if (field == "description") descriptionDraft = item.description.orEmpty()
                if (field == "amount") amountDraft = item.amountMinor.toString()
                errorText = null
            }
        }
    }

    fun beginDatePicker() {
        val pendingChanges = (editingField == "description" && descriptionDraft != item.description.orEmpty()) ||
            (editingField == "amount" && amountDraft != item.amountMinor.toString())
        if (pendingChanges) {
            errorText = "ابتدا تغییر فعلی را تأیید یا لغو کن."
        } else {
            editingField = null
            showDatePicker = true
            errorText = null
            onDirtyChanged(false)
        }
    }

    fun commitDescription() {
        val normalized = descriptionDraft.trim().takeIf { it.isNotEmpty() }
        if ((normalized?.let(::visibleCharacterCount) ?: 0) > 10) {
            errorText = "توضیح حداکثر ۱۰ نویسه است."
            return
        }
        val saved = onCommit(
            "توضیح قسط ${toPersianDigits(item.sequenceNumber.toString())} ذخیره شد.",
            { onSaveDescription(normalized) },
            { onSaveDescription(item.description) }
        )
        if (saved) {
            editingField = null
            errorText = null
            onDirtyChanged(false)
        }
    }

    fun commitAmount() {
        val value = normalizeJalaliDigits(amountDraft).filter(Char::isDigit).toLongOrNull()
        if (value == null || value < 0L) {
            errorText = "مبلغ واردشده معتبر نیست."
            return
        }
        val saved = onCommit(
            "مبلغ قسط ${toPersianDigits(item.sequenceNumber.toString())} ذخیره شد.",
            { onSaveAmount(value) },
            { onSaveAmount(item.amountMinor) }
        )
        if (saved) {
            editingField = null
            errorText = null
            onDirtyChanged(false)
        }
    }

    fun saveDate(date: String) {
        val saved = onCommit(
            "تاریخ سررسید قسط ${toPersianDigits(item.sequenceNumber.toString())} ذخیره شد.",
            { onSaveDueDate(date) },
            { onSaveDueDate(item.dueDate) }
        )
        if (!saved) errorText = "ذخیره تاریخ انجام نشد."
        else {
            pendingDateWarning = null
            errorText = null
        }
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Column(
                modifier = Modifier.width(30.dp).padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier.size(22.dp).background(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.shapes.small
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        toPersianDigits(item.sequenceNumber.toString()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Box(
                    Modifier.padding(top = 3.dp).width(2.dp).height(74.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "قسط ${toPersianDigits(item.sequenceNumber.toString())}",
                        modifier = if (editMode) Modifier.clickable { beginEditing("description") } else Modifier,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (!item.description.isNullOrBlank()) {
                        Text(
                            " - ${item.description}",
                            modifier = if (editMode) Modifier.clickable { beginEditing("description") } else Modifier,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    val settled = (balances[item.id] ?: item.amountMinor) <= 0L
                    Text(
                        if (settled) "✓ پرداخت‌شده" else "○ پرداخت‌نشده",
                        color = if (settled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                if (editMode && editingField == "description") {
                    OutlinedTextField(
                        value = descriptionDraft,
                        onValueChange = {
                            descriptionDraft = takeVisibleCharacters(it, 10)
                            onDirtyChanged(descriptionDraft != item.description.orEmpty())
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("توضیح کوتاه") },
                        supportingText = { Text("${toPersianDigits(visibleCharacterCount(descriptionDraft).toString())} از ۱۰") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = ::commitDescription) { Text("تأیید و ذخیره") }
                        TextButton(onClick = {
                            descriptionDraft = item.description.orEmpty()
                            editingField = null
                            errorText = null
                            onDirtyChanged(false)
                        }) { Text("انصراف") }
                    }
                }

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("سررسید", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                        Text(
                            formatPersianDate(item.dueDate),
                            modifier = if (editMode) Modifier.clickable { beginDatePicker() } else Modifier,
                            color = if (editMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("مبلغ", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                        Text(
                            "${formatGroupedNumber(item.amountMinor)} $currencyCode",
                            modifier = if (editMode) Modifier.clickable { beginEditing("amount") } else Modifier,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (editMode && editingField == "amount") {
                    OutlinedTextField(
                        value = amountDraft,
                        onValueChange = {
                            amountDraft = normalizeJalaliDigits(it).filter(Char::isDigit)
                            onDirtyChanged(amountDraft != item.amountMinor.toString())
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("مبلغ به ${currencyCode}") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = ::commitAmount) { Text("تأیید و ذخیره") }
                        TextButton(onClick = {
                            amountDraft = item.amountMinor.toString()
                            editingField = null
                            errorText = null
                            onDirtyChanged(false)
                        }) { Text("انصراف") }
                    }
                }

                errorText?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                LegacyInstallmentPaymentResolutionSection(
                    installment = item,
                    legacyState = legacyState,
                    repository = financialLedgerRepository,
                    installmentBalanceMinor = balances[item.id] ?: item.amountMinor,
                    onChanged = onLegacyStateChanged
                )
                InstallmentFinancialHistorySection(
                    installment = item,
                    installments = installments,
                    repository = financialLedgerRepository,
                    onChanged = onFinancialDataChanged
                )
            }
        }
    }

    if (showDatePicker && editMode) {
        JalaliWheelDatePickerDialog(
            initialDate = item.dueDate,
            onDismiss = { showDatePicker = false },
            onConfirm = { date ->
                showDatePicker = false
                val selectedDayNumber = jalaliDateOrdinal(date)
                val previousDayNumber = previousDueDate?.let(::jalaliDateOrdinal)
                val nextDayNumber = nextDueDate?.let(::jalaliDateOrdinal)
                val outOfOrder = selectedDayNumber != null &&
                    ((previousDayNumber != null && selectedDayNumber < previousDayNumber) ||
                        (nextDayNumber != null && selectedDayNumber > nextDayNumber))
                if (outOfOrder) pendingDateWarning = date else saveDate(date)
            }
        )
    }

    pendingDateWarning?.let { selectedDate ->
        if (editMode) {
            AlertDialog(
                onDismissRequest = { pendingDateWarning = null },
                title = { Text("هشدار ترتیب سررسیدها") },
                text = { Text("تاریخ انتخاب‌شده با ترتیب زمانی اقساط هماهنگ نیست. آیا با همین تاریخ ادامه می‌دهی؟") },
                confirmButton = {
                    TextButton(onClick = { saveDate(selectedDate) }) { Text("ثبت تاریخ انتخاب‌شده") }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDateWarning = null }) { Text("لغو") }
                }
            )
        }
    }
}

private fun jalaliDateOrdinal(value: String): Long? {
    val normalized = normalizeJalaliDate(value)
    if (!isValidJalaliDate(normalized)) return null
    val parts = normalized.split("/")
    val year = parts[0].toInt()
    val month = parts[1].toInt()
    val day = parts[2].toInt()
    return epochDayOfMonthStart(year, month) + day - 1L
}

@Composable
private fun JalaliWheelDatePickerDialog(
    initialDate: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val normalized = normalizeJalaliDate(initialDate)
    val parts = normalized.split("/")
    var year by remember(initialDate) { mutableIntStateOf(parts.getOrNull(0)?.toIntOrNull() ?: 1405) }
    var month by remember(initialDate) { mutableIntStateOf(parts.getOrNull(1)?.toIntOrNull() ?: 1) }
    var day by remember(initialDate) { mutableIntStateOf(parts.getOrNull(2)?.toIntOrNull() ?: 1) }
    val maxDay = jalaliMonthLength(year, month)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب تاریخ شمسی") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("برای تغییر روز، ماه و سال، مقدار موردنظر را لمس کن یا فهرست را پیمایش کن.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    JalaliWheelColumn(
                        label = "سال",
                        values = (1300..1500).toList(),
                        selected = year,
                        modifier = Modifier.weight(1f),
                        onSelected = { year = it; day = day.coerceAtMost(jalaliMonthLength(it, month)) }
                    )
                    JalaliWheelColumn(
                        label = "ماه",
                        values = (1..12).toList(),
                        selected = month,
                        modifier = Modifier.weight(1f),
                        onSelected = { month = it; day = day.coerceAtMost(jalaliMonthLength(year, it)) }
                    )
                    JalaliWheelColumn(
                        label = "روز",
                        values = (1..maxDay).toList(),
                        selected = day,
                        modifier = Modifier.weight(1f),
                        onSelected = { day = it }
                    )
                }
                Text(
                    toPersianDigits(formatJalaliDate(year, month, day)),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val selected = formatJalaliDate(year, month, day)
                if (isValidJalaliDate(selected)) onConfirm(selected)
            }) { Text("تأیید") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun JalaliWheelColumn(
    label: String,
    values: List<Int>,
    selected: Int,
    modifier: Modifier,
    onSelected: (Int) -> Unit
) {
    val selectedIndex = values.indexOf(selected).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
    LaunchedEffect(selected) {
        val index = values.indexOf(selected)
        if (index >= 0) listState.animateScrollToItem(index)
    }

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().height(132.dp),
            contentPadding = PaddingValues(vertical = 42.dp)
        ) {
            items(values) { value ->
                Text(
                    toPersianDigits(value.toString()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (value == selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface
                        )
                        .clickable { onSelected(value) }
                        .padding(vertical = 7.dp),
                    color = if (value == selected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurface,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun EditPage(row: InstallmentItem, modifier: Modifier, onSave: (InstallmentItem) -> Unit) {
    var date by remember(row.id) { mutableStateOf(formatPersianDate(row.dueDate)) }; var amount by remember(row.id) { mutableStateOf(formatGroupedNumber(row.amountMinor)) }
    var error by remember { mutableStateOf<String?>(null) }
    Column(modifier.fillMaxSize().padding(20.dp)) {
        Text("جزئیات قسط ${toPersianDigits(row.sequenceNumber.toString())}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Spacer(Modifier.height(16.dp))
        OutlinedTextField(date, { date = toPersianDigits(normalizeJalaliDigits(it)) }, Modifier.fillMaxWidth(), label = { Text("تاریخ سررسید شمسی") })
        OutlinedTextField(amount, { amount = normalizeJalaliDigits(it).filter(Char::isDigit).toLongOrNull()?.let(::formatGroupedNumber) ?: "" }, Modifier.fillMaxWidth(), label = { Text("مبلغ به ریال") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }; Spacer(Modifier.height(16.dp))
        Button(onClick = {
            val v = normalizeJalaliDigits(amount).filter(Char::isDigit).toLongOrNull()
            if (!isValidJalaliDate(date) || v == null) error = "تاریخ یا مبلغ معتبر نیست."
            else onSave(row.copy(dueDate = normalizeJalaliDate(date), amountMinor = v))
        }, modifier = Modifier.fillMaxWidth()) { Text("ذخیره تغییرات") }
    }
}
