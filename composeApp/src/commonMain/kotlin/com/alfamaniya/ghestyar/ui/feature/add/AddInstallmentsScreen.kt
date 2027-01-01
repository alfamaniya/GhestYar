package com.alfamaniya.ghestyar.ui.feature.add

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.format.formatGroupedNumber
import com.alfamaniya.ghestyar.core.format.toPersianDigits
import com.alfamaniya.ghestyar.core.ui.LiquidGlassCard
import com.alfamaniya.ghestyar.data.InstallmentItem
import com.alfamaniya.ghestyar.data.PlanItem
import com.alfamaniya.ghestyar.domain.date.JalaliDate
import com.alfamaniya.ghestyar.domain.date.addJalaliMonths
import com.alfamaniya.ghestyar.domain.date.formatJalaliDate
import com.alfamaniya.ghestyar.domain.date.isValidJalaliDate
import com.alfamaniya.ghestyar.domain.date.jalaliFromEpochDay
import com.alfamaniya.ghestyar.domain.date.jalaliMonthLength
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDate
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDigits
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

private enum class DateTarget {
    CREATION,
    FIRST_DUE
}

@OptIn(ExperimentalTime::class)
@Composable
fun AddInstallmentsScreen(
    modifier: Modifier = Modifier,
    onSave: (PlanItem, List<InstallmentItem>) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var title by remember { mutableStateOf("") }
    var bank by remember { mutableStateOf("") }
    var account by remember { mutableStateOf("") }
    var firstDueDate by remember { mutableStateOf("") }
    var count by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var defaultAmount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val today = remember {
        jalaliFromEpochDay(
            Clock.System.todayIn(TimeZone.currentSystemDefault()).toEpochDays().toLong()
        )
    }
    val todayText = remember(today) {
        toPersianDigits(formatJalaliDate(today.year, today.month, today.day))
    }
    var creationDate by remember(todayText) { mutableStateOf(todayText) }

    var showDatePicker by remember { mutableStateOf(false) }
    var dateTarget by remember { mutableStateOf(DateTarget.FIRST_DUE) }
    var pickerYear by remember { mutableStateOf(today.year) }
    var pickerMonth by remember { mutableStateOf(today.month) }
    var pickerDay by remember { mutableStateOf(today.day) }

    fun openDatePicker(target: DateTarget) {
        dateTarget = target
        val currentText = if (target == DateTarget.CREATION) creationDate else firstDueDate
        val initial = parseJalaliDate(currentText) ?: today
        pickerYear = initial.year
        pickerMonth = initial.month
        pickerDay = initial.day
        showDatePicker = true
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "فیلدهای دارای * اجباری هستند.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.primary
            )
            Text(
                "افزودن قسط",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = colors.onSurface
            )
            Text(
                "اطلاعات قسط جدید را وارد کنید.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }

        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                FormInputRow(label = "تاریخ ایجاد") { fieldModifier ->
                    OutlinedButton(
                        onClick = { openDatePicker(DateTarget.CREATION) },
                        modifier = fieldModifier.height(56.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = colors.onSurface
                        )
                    ) {
                        Text(
                            creationDate,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                FormDivider()

                FormInputRow(label = "نام قسط *") { fieldModifier ->
                    CenteredTextField(
                        value = title,
                        onValueChange = { title = it; error = null },
                        modifier = fieldModifier,
                        placeholder = "مثلاً وام خودرو"
                    )
                }
                FormDivider()

                FormInputRow(label = "نام بانک (اختیاری)") { fieldModifier ->
                    CenteredTextField(
                        value = bank,
                        onValueChange = { bank = it },
                        modifier = fieldModifier,
                        placeholder = "نام بانک را وارد کنید"
                    )
                }
                FormDivider()

                FormInputRow(label = "شماره حساب (اختیاری)") { fieldModifier ->
                    CenteredTextField(
                        value = account,
                        onValueChange = { account = it },
                        modifier = fieldModifier,
                        placeholder = "شماره حساب اقساط"
                    )
                }
                FormDivider()

                FormInputRow(label = "تعداد اقساط (اختیاری)") { fieldModifier ->
                    CenteredTextField(
                        value = count,
                        onValueChange = {
                            count = toPersianDigits(
                                normalizeJalaliDigits(it).filter(Char::isDigit)
                            )
                            error = null
                        },
                        modifier = fieldModifier,
                        placeholder = "مثلاً ۱۲",
                        keyboardType = KeyboardType.Number
                    )
                }
                FormDivider()

                FormInputRow(label = "مبلغ اولیه (ریال)") { fieldModifier ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CenteredTextField(
                            value = amount,
                            onValueChange = {
                                amount = normalizeJalaliDigits(it)
                                    .filter(Char::isDigit)
                                    .toLongOrNull()
                                    ?.let(::formatGroupedNumber) ?: ""
                                error = null
                            },
                            modifier = fieldModifier,
                            placeholder = "مبلغ هر قسط اولیه",
                            keyboardType = KeyboardType.Number
                        )
                        Text(
                            "فقط مبلغ قسط‌هایی را تعیین می‌کند که هنگام ایجاد برنامه ساخته می‌شوند.",
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                FormDivider()

                FormInputRow(label = "پیش‌فرض اقساط بعدی") { fieldModifier ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CenteredTextField(
                            value = defaultAmount,
                            onValueChange = {
                                defaultAmount = normalizeJalaliDigits(it)
                                    .filter(Char::isDigit)
                                    .toLongOrNull()
                                    ?.let(::formatGroupedNumber) ?: ""
                                error = null
                            },
                            modifier = fieldModifier,
                            placeholder = "مبلغ پیشنهادی برای اقساط بعدی",
                            keyboardType = KeyboardType.Number
                        )
                        Text(
                            "این مبلغ اختیاری و به ریال است؛ هنگام افزودن قسط به برنامه پیشنهاد می‌شود و اقساط ثبت‌شده را تغییر نمی‌دهد.",
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }

        FormInputRow(label = "تاریخ شروع اقساط *") { fieldModifier ->
            OutlinedButton(
                onClick = { openDatePicker(DateTarget.FIRST_DUE) },
                modifier = fieldModifier.height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = colors.onSurface
                )
            ) {
                Text(
                    firstDueDate.ifBlank { "انتخاب تاریخ" },
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (error != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = colors.errorContainer),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    error.orEmpty(),
                    modifier = Modifier.padding(14.dp),
                    color = colors.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Button(
            onClick = {
                val installmentCount = normalizeJalaliDigits(count).toLongOrNull()
                val initialAmountDraft = normalizeJalaliDigits(amount).filter(Char::isDigit)
                val defaultAmountDraft = normalizeJalaliDigits(defaultAmount).filter(Char::isDigit)
                val initialAmount = initialAmountDraft.takeIf(String::isNotEmpty)?.toLongOrNull()
                val defaultAmountMinor = defaultAmountDraft.takeIf(String::isNotEmpty)?.toLongOrNull()
                val baseAmount = initialAmount ?: 0L

                if (title.isBlank() || !isValidJalaliDate(firstDueDate)) {
                    error = "نام قسط و تاریخ شروع معتبر را وارد کنید."
                } else if (count.isNotBlank() &&
                    (installmentCount == null || installmentCount !in 1..600)
                ) {
                    error = "تعداد اقساط باید بین ۱ تا ۶۰۰ باشد."
                } else if (amount.isNotBlank() && initialAmount == null) {
                    error = "مبلغ اقساط اولیه معتبر نیست."
                } else if (defaultAmount.isNotBlank() && defaultAmountMinor == null) {
                    error = "مبلغ پیش‌فرض اقساط بعدی معتبر نیست."
                } else {
                    val id = Random.nextLong().toString()
                    val normalizedDueDate = normalizeJalaliDate(firstDueDate)
                    val plan = PlanItem(
                        id = id,
                        title = title.trim(),
                        bankName = bank.ifBlank { null },
                        accountIdentifier = account.ifBlank { null },
                        firstDueDate = normalizedDueDate,
                        currencyCode = "IRR",
                        installmentCount = installmentCount,
                        createdDate = normalizeJalaliDate(creationDate),
                        defaultAmountMinor = defaultAmountMinor
                    )
                    val installments = if (installmentCount != null) {
                        (1..installmentCount.toInt()).map { index ->
                            InstallmentItem(
                                Random.nextLong().toString(),
                                id,
                                index.toLong(),
                                addJalaliMonths(normalizedDueDate, index - 1),
                                baseAmount,
                                false
                            )
                        }
                    } else {
                        emptyList()
                    }
                    onSave(plan, installments)
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
        ) {
            Text(
                "ذخیره و ایجاد اقساط",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showDatePicker) {
        AlertDialog(
            onDismissRequest = { showDatePicker = false },
            title = {
                Text(
                    if (dateTarget == DateTarget.CREATION) {
                        "انتخاب تاریخ ایجاد"
                    } else {
                        "انتخاب تاریخ شروع اقساط"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        "انگشت خود را روی مقدار نگه دارید و برای تغییر، به بالا یا پایین بکشید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DateNumberWheel(
                            label = "روز",
                            value = pickerDay,
                            range = 1..jalaliMonthLength(pickerYear, pickerMonth),
                            modifier = Modifier.weight(1f),
                            onValueChange = { pickerDay = it }
                        )
                        DateNumberWheel(
                            label = "ماه",
                            value = pickerMonth,
                            range = 1..12,
                            modifier = Modifier.weight(1f),
                            displayValue = { jalaliMonthNames[it - 1] },
                            onValueChange = {
                                pickerMonth = it
                                pickerDay = minOf(
                                    pickerDay,
                                    jalaliMonthLength(pickerYear, pickerMonth)
                                )
                            }
                        )
                        DateNumberWheel(
                            label = "سال",
                            value = pickerYear,
                            range = 1300..1500,
                            modifier = Modifier.weight(1f),
                            onValueChange = {
                                pickerYear = it
                                pickerDay = minOf(
                                    pickerDay,
                                    jalaliMonthLength(pickerYear, pickerMonth)
                                )
                            }
                        )
                    }
                    Text(
                        "تاریخ انتخاب‌شده: " +
                            toPersianDigits(formatJalaliDate(pickerYear, pickerMonth, pickerDay)),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val selectedDate = toPersianDigits(
                        formatJalaliDate(pickerYear, pickerMonth, pickerDay)
                    )
                    if (dateTarget == DateTarget.CREATION) {
                        creationDate = selectedDate
                    } else {
                        firstDueDate = selectedDate
                    }
                    error = null
                    showDatePicker = false
                }) {
                    Text("انتخاب تاریخ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
private fun FormInputRow(
    label: String,
    content: @Composable (Modifier) -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                label,
                modifier = Modifier.width(104.dp),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Box(modifier = Modifier.weight(1f)) {
                content(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun CenteredTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    val colors = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = {
            Text(
                placeholder,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                color = colors.onSurfaceVariant.copy(alpha = 0.7f)
            )
        },
        textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center),
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.primary,
            focusedLabelColor = colors.primary,
            cursorColor = colors.primary
        )
    )
}

@Composable
private fun FormDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    )
}

private val jalaliMonthNames = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
)

@Composable
private fun DateNumberWheel(
    label: String,
    value: Int,
    range: IntRange,
    modifier: Modifier = Modifier,
    displayValue: (Int) -> String = { toPersianDigits(it.toString()) },
    onValueChange: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val stepPx = with(LocalDensity.current) { 18.dp.toPx() }
    val latestValue by rememberUpdatedState(value)
    val latestOnValueChange by rememberUpdatedState(onValueChange)

    Column(
        modifier = modifier
            .background(colors.surfaceVariant.copy(alpha = 0.9f), RoundedCornerShape(16.dp))
            .padding(horizontal = 5.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurface,
            fontWeight = FontWeight.Bold
        )
        Text(
            displayValue(if (value > range.first) value - 1 else range.last),
            modifier = Modifier.fillMaxWidth().height(27.dp).clickable {
                latestOnValueChange(if (latestValue > range.first) latestValue - 1 else range.last)
            },
            textAlign = TextAlign.Center,
            color = colors.onSurface,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.primaryContainer, RoundedCornerShape(10.dp))
                .height(42.dp)
                .pointerInput(range, stepPx) {
                    var dragOffset = 0f
                    var draggedValue = latestValue
                    detectDragGestures(
                        onDragStart = {
                            dragOffset = 0f
                            draggedValue = latestValue
                        },
                        onDragEnd = { dragOffset = 0f },
                        onDragCancel = { dragOffset = 0f }
                    ) { _, dragAmount ->
                        dragOffset += dragAmount.y
                        while (dragOffset <= -stepPx) {
                            draggedValue = if (draggedValue < range.last) {
                                draggedValue + 1
                            } else {
                                range.first
                            }
                            latestOnValueChange(draggedValue)
                            dragOffset += stepPx
                        }
                        while (dragOffset >= stepPx) {
                            draggedValue = if (draggedValue > range.first) {
                                draggedValue - 1
                            } else {
                                range.last
                            }
                            latestOnValueChange(draggedValue)
                            dragOffset -= stepPx
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                displayValue(value),
                color = colors.onPrimaryContainer,
                style = if (label == "ماه") MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Text(
            displayValue(if (value < range.last) value + 1 else range.first),
            modifier = Modifier.fillMaxWidth().height(27.dp).clickable {
                latestOnValueChange(if (latestValue < range.last) latestValue + 1 else range.first)
            },
            textAlign = TextAlign.Center,
            color = colors.onSurface,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun parseJalaliDate(value: String): JalaliDate? {
    if (!isValidJalaliDate(value)) return null
    val parts = normalizeJalaliDate(value).split("/")
    return JalaliDate(
        year = parts[0].toInt(),
        month = parts[1].toInt(),
        day = parts[2].toInt()
    )
}
