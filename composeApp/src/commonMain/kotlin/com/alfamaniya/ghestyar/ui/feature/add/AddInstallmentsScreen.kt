package com.alfamaniya.ghestyar.ui.feature.add

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.format.formatGroupedNumber
import com.alfamaniya.ghestyar.core.format.toPersianDigits
import com.alfamaniya.ghestyar.core.ui.LiquidGlassCard
import com.alfamaniya.ghestyar.data.InstallmentItem
import com.alfamaniya.ghestyar.data.PlanItem
import com.alfamaniya.ghestyar.domain.date.addJalaliMonths
import com.alfamaniya.ghestyar.domain.date.epochDayOfMonthStart
import com.alfamaniya.ghestyar.domain.date.formatJalaliDate
import com.alfamaniya.ghestyar.domain.date.jalaliFromEpochDay
import com.alfamaniya.ghestyar.domain.date.jalaliMonthLength
import com.alfamaniya.ghestyar.domain.date.saturdayBasedWeekday
import com.alfamaniya.ghestyar.domain.date.isValidJalaliDate
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDate
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDigits
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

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
    var date by remember { mutableStateOf("") }
    var count by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val today = remember { jalaliFromEpochDay(Clock.System.todayIn(TimeZone.currentSystemDefault()).toEpochDays().toLong()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var pickerYear by remember { mutableStateOf(today.year) }
    var pickerMonth by remember { mutableStateOf(today.month) }
    var pickerDay by remember { mutableStateOf(today.day) }
    var pickerYearInput by remember { mutableStateOf(toPersianDigits(today.year.toString())) }
    var showMonthMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("یک قدم تا نظم مالی بیشتر", color = colors.primary,
                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(7.dp))
            Text("ثبت مجموعه اقساط", style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold, color = colors.onSurface)
            Spacer(Modifier.height(5.dp))
            Text("اطلاعات اصلی را وارد کن؛ جزئیات هر قسط بعداً قابل ویرایش است.",
                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }

        FormSectionCard(title = "اطلاعات اصلی", subtitle = "این دو مورد برای ثبت مجموعه ضروری هستند.") {
            FormField(title, { title = it; error = null }, "نام مجموعه اقساط",
                "مثلاً وام مسکن یا خرید خودرو", required = true)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("تاریخ سررسید اولین قسط *", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = date, onValueChange = {}, readOnly = true, singleLine = true,
                    modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true },
                    placeholder = { Text("برای انتخاب تاریخ لمس کن") },
                    trailingIcon = { TextButton(onClick = { showDatePicker = true }) { Text("تقویم") } }
                )
                Text("تاریخ را از تقویم شمسی انتخاب کن.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }

        FormSectionCard(title = "اطلاعات تکمیلی", subtitle = "تکمیل این بخش اختیاری است.") {
            FormField(bank, { bank = it }, "نام بانک یا مؤسسه", "نام بانک")
            FormField(account, { account = it }, "شناسه یا شماره حساب اقساط", "در صورت نیاز وارد کن")
        }

        FormSectionCard(title = "برنامه پرداخت", subtitle = "در صورت مشخص بودن، تعداد و مبلغ را وارد کن.") {
            FormField(count, { count = toPersianDigits(normalizeJalaliDigits(it).filter(Char::isDigit)); error = null },
                "تعداد اقساط", "مثلاً ۱۲", keyboardType = KeyboardType.Number,
                supporting = "بین ۱ تا ۶۰۰ قسط")
            FormField(amount, { amount = normalizeJalaliDigits(it).filter(Char::isDigit).toLongOrNull()?.let(::formatGroupedNumber) ?: ""; error = null },
                "مبلغ پایه هر قسط", "مثلاً ۵۰۰۰۰۰۰", keyboardType = KeyboardType.Number,
                supporting = "واحد پول: ریال")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("ریال", color = colors.primary, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.weight(1f))
                Text("مبلغ هر قسط بعداً جداگانه قابل ویرایش است.",
                    color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }

        if (error != null) {
            Card(colors = CardDefaults.cardColors(containerColor = colors.errorContainer),
                shape = RoundedCornerShape(16.dp)) {
                Text(error!!, modifier = Modifier.padding(14.dp), color = colors.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium)
            }
        }

        Button(
            onClick = {
                val n = normalizeJalaliDigits(count).toLongOrNull()
                val a = normalizeJalaliDigits(amount).filter(Char::isDigit).toLongOrNull() ?: 0L
                if (title.isBlank() || !isValidJalaliDate(date)) {
                    error = "نام مجموعه و تاریخ شمسی معتبر را وارد کن."
                } else if (count.isNotBlank() && (n == null || n !in 1..600)) {
                    error = "تعداد اقساط باید بین ۱ تا ۶۰۰ باشد."
                } else {
                    val id = Random.nextLong().toString()
                    val normalized = normalizeJalaliDate(date)
                    val plan = PlanItem(id, title.trim(), bank.ifBlank { null },
                        account.ifBlank { null }, normalized, "IRR", n)
                    val installments = if (n != null) (1..n.toInt()).map { index ->
                        InstallmentItem(Random.nextLong().toString(), id, index.toLong(),
                            addJalaliMonths(normalized, index - 1), a, false)
                    } else emptyList()
                    onSave(plan, installments)
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
        ) {
            Text("ذخیره مجموعه اقساط", style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showDatePicker) {
        AlertDialog(
            onDismissRequest = { showDatePicker = false },
            title = { Text("انتخاب تاریخ سررسید") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        "روز، ماه و سال را مانند رمز سه‌چرخ انتخاب کن.",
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
                            displayValue = { jalaliMonthNames[it - 1].take(3) },
                            onValueChange = {
                                pickerMonth = it
                                pickerDay = minOf(pickerDay, jalaliMonthLength(pickerYear, pickerMonth))
                            }
                        )
                        DateNumberWheel(
                            label = "سال",
                            value = pickerYear,
                            range = 1300..1500,
                            modifier = Modifier.weight(1f),
                            onValueChange = {
                                pickerYear = it
                                pickerYearInput = toPersianDigits(it.toString())
                                pickerDay = minOf(pickerDay, jalaliMonthLength(pickerYear, pickerMonth))
                            }
                        )
                    }
                    Text(
                        "تاریخ انتخاب‌شده: ${toPersianDigits(formatJalaliDate(pickerYear, pickerMonth, pickerDay))}",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                }
            },
confirmButton = {
                Button(onClick = {
                    val selectedYear = normalizeJalaliDigits(pickerYearInput).toIntOrNull()
                    if (selectedYear != null && selectedYear in 1300..1500) {
                        date = toPersianDigits(
                            formatJalaliDate(
                                selectedYear,
                                pickerMonth,
                                minOf(pickerDay, jalaliMonthLength(selectedYear, pickerMonth))
                            )
                        )
                        error = null
                        showDatePicker = false
                    }
                }) { Text("انتخاب تاریخ") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("انصراف") } }
        )
    }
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
    Column(
        modifier = modifier
            .background(colors.surfaceVariant.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(horizontal = 5.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold)
        Text(
            displayValue(if (value > range.first) value - 1 else range.last),
            modifier = Modifier.fillMaxWidth().height(27.dp).clickable {
                onValueChange(if (value > range.first) value - 1 else range.last)
            },
            textAlign = TextAlign.Center,
            color = colors.onSurfaceVariant.copy(alpha = 0.65f),
            style = MaterialTheme.typography.bodyMedium
        )
        Box(
            modifier = Modifier.fillMaxWidth()
                .background(colors.primaryContainer, RoundedCornerShape(10.dp))
                .height(42.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(displayValue(value), color = colors.onPrimaryContainer,
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        }
        Text(
            displayValue(if (value < range.last) value + 1 else range.first),
            modifier = Modifier.fillMaxWidth().height(27.dp).clickable {
                onValueChange(if (value < range.last) value + 1 else range.first)
            },
            textAlign = TextAlign.Center,
            color = colors.onSurfaceVariant.copy(alpha = 0.65f),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun FormSectionCard(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            content()
        }
    }
}

@Composable
private fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    supporting: String? = null,
    required: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(if (required) "$label *" else label,
            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
            color = colors.onSurface)
        OutlinedTextField(value, onValueChange, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(placeholder, color = colors.onSurfaceVariant.copy(alpha = 0.7f)) },
            singleLine = true, shape = RoundedCornerShape(15.dp),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.primary,
                focusedLabelColor = colors.primary, cursorColor = colors.primary))
        if (supporting != null) Text(supporting, style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant)
    }
}

