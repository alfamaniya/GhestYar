package com.alfamaniya.ghestyar.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.ui.LiquidGlassCard
import com.alfamaniya.ghestyar.core.format.formatGroupedNumber
import com.alfamaniya.ghestyar.core.format.toPersianDigits
import com.alfamaniya.ghestyar.data.InstallmentItem
import com.alfamaniya.ghestyar.data.PlanItem
import com.alfamaniya.ghestyar.domain.date.epochDayOfMonthStart
import com.alfamaniya.ghestyar.domain.date.formatJalaliDate
import com.alfamaniya.ghestyar.domain.date.isValidJalaliDate
import com.alfamaniya.ghestyar.domain.date.jalaliFromEpochDay
import com.alfamaniya.ghestyar.domain.date.jalaliMonthLength
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDate
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDigits
import com.alfamaniya.ghestyar.domain.date.saturdayBasedWeekday
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private val monthNames = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
)
private val weekDays = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")

@OptIn(ExperimentalTime::class)
@Composable
fun CalendarScreen(
    installments: List<InstallmentItem>,
    plans: List<PlanItem>,
    balancesByInstallment: Map<String, Long>,
    selectedDate: String?,
    onSelectedDateChange: (String) -> Unit,
    onOpenDay: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember {
        jalaliFromEpochDay(Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.toEpochDays().toLong())
    }
    val todayString = remember(today) { formatJalaliDate(today.year, today.month, today.day) }
    val activeSelection = selectedDate
        ?.takeIf(::isValidJalaliDate)
        ?.let(::normalizeJalaliDate)
        ?: todayString
    val selectedParts = activeSelection.split("/")
    val year = selectedParts[0].toInt()
    val month = selectedParts[1].toInt()
    val selectedDay = selectedParts[2].toInt()

    var showDatePicker by remember { mutableStateOf(false) }
    var pendingMonth by remember(year, month, showDatePicker) { mutableStateOf(month) }
    var pendingYear by remember(year, showDatePicker) { mutableStateOf(year) }

    val leadingBlankDays = saturdayBasedWeekday(epochDayOfMonthStart(year, month))
    val monthLength = jalaliMonthLength(year, month)
    val installmentGroups = remember(installments) {
        installments.groupBy { item ->
            runCatching { normalizeJalaliDate(item.dueDate) }.getOrDefault(item.dueDate)
        }
    }
    val planById = remember(plans) { plans.associateBy { it.id } }
    val monthInstallments = remember(installments, year, month) {
        installments.filter { item ->
            val parts = runCatching { normalizeJalaliDate(item.dueDate).split("/") }.getOrNull()
            parts?.size == 3 &&
                parts[0].toIntOrNull() == year &&
                parts[1].toIntOrNull() == month
        }.sortedWith(compareBy<InstallmentItem> { normalizeJalaliDate(it.dueDate) }.thenBy { it.sequenceNumber })
    }
    val selectedDateInstallments = installmentGroups[activeSelection].orEmpty()
    val showTodayAction = activeSelection != todayString

    Column(
        modifier = modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = 0.dp
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val previousYear = if (month == 1) year - 1 else year
                            val previousMonth = if (month == 1) 12 else month - 1
                            if (previousYear in 1300..1500) {
                                onSelectedDateChange(formatJalaliDate(previousYear, previousMonth, 1))
                            }
                        },
                        enabled = !(year == 1300 && month == 1)
                    ) {
                        Text("›")
                    }
                    TextButton(
                        onClick = {
                            pendingMonth = month
                            pendingYear = year
                            showDatePicker = true
                        }
                    ) {
                        Text(
                            "${monthNames[month - 1]} ${toPersianDigits(year.toString())}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val nextYear = if (month == 12) year + 1 else year
                            val nextMonth = if (month == 12) 1 else month + 1
                            if (nextYear in 1300..1500) {
                                onSelectedDateChange(formatJalaliDate(nextYear, nextMonth, 1))
                            }
                        },
                        enabled = !(year == 1500 && month == 12)
                    ) {
                        Text("‹")
                    }
                }

                if (showTodayAction) {
                    TextButton(
                        onClick = { onSelectedDateChange(todayString) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("بازگشت به امروز")
                    }
                }

                Row(Modifier.fillMaxWidth()) {
                    weekDays.forEach { day ->
                        Text(
                            day.take(1),
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                for (week in 0 until 6) {
                    Row(Modifier.fillMaxWidth()) {
                        for (column in 0 until 7) {
                            val day = week * 7 + column - leadingBlankDays + 1
                            if (day in 1..monthLength) {
                                val date = formatJalaliDate(year, month, day)
                                val dayItems = installmentGroups[date].orEmpty()
                                val hasActiveInstallment = dayItems.any { planById[it.planId]?.isArchived != true }
                                val hasArchivedInstallment = dayItems.any { planById[it.planId]?.isArchived == true }
                                val isSelected = selectedDay == day
                                val isToday = today.year == year && today.month == month && today.day == day
                                Column(
                                    modifier = Modifier.weight(1f)
                                        .padding(2.dp)
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surface,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .border(
                                            width = if (isToday) 1.5.dp else 0.dp,
                                            color = if (isToday) MaterialTheme.colorScheme.tertiary
                                            else MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            onSelectedDateChange(date)
                                            if (dayItems.isNotEmpty()) onOpenDay(date)
                                        }
                                        .padding(vertical = 7.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        toPersianDigits(day.toString()),
                                        color = when {
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            isToday -> MaterialTheme.colorScheme.tertiary
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                        fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.Normal
                                    )
                                    Row(
                                        modifier = Modifier.height(4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (hasActiveInstallment) {
                                            Box(
                                                Modifier.width(9.dp).height(3.dp)
                                                    .background(
                                                        if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                        else MaterialTheme.colorScheme.primary,
                                                        RoundedCornerShape(4.dp)
                                                    )
                                            )
                                        }
                                        if (hasArchivedInstallment) {
                                            Box(
                                                Modifier.width(9.dp).height(3.dp)
                                                    .background(
                                                        if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
                                                        else MaterialTheme.colorScheme.tertiary,
                                                        RoundedCornerShape(4.dp)
                                                    )
                                            )
                                        }
                                    }
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendLine(color = MaterialTheme.colorScheme.primary, label = "قسط فعال")
                    LegendLine(color = MaterialTheme.colorScheme.tertiary, label = "قسط بایگانی‌شده")
                }
            }
        }

        LiquidGlassCard(Modifier.fillMaxWidth(), contentPadding = 14.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "روز انتخاب‌شده",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${toPersianDigits(selectedDateInstallments.size.toString())} قسط در ${toPersianDigits(activeSelection)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (selectedDateInstallments.isNotEmpty()) {
                    TextButton(
                        onClick = { onOpenDay(activeSelection) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("مشاهده جزئیات این روز")
                    }
                } else {
                    Text(
                        "برای این روز قسطی ثبت نشده است.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        Text(
            "اقساط ${monthNames[month - 1]} ${toPersianDigits(year.toString())}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        if (monthInstallments.isEmpty()) {
            Text(
                "برای این ماه قسطی ثبت نشده است.",
                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                monthInstallments.forEachIndexed { index, item ->
                    val plan = planById[item.planId]
                    val balance = balancesByInstallment[item.id] ?: item.amountMinor
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clickable { onOpenDay(normalizeJalaliDate(item.dueDate)) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1.1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                plan?.title ?: "قسط",
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                "قسط ${toPersianDigits(item.sequenceNumber.toString())}" +
                                    (item.description?.takeIf { it.isNotBlank() }?.let { " - $it" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            toPersianDigits(normalizeJalaliDate(item.dueDate).substringAfterLast('/')),
                            modifier = Modifier.weight(0.35f),
                            textAlign = TextAlign.Center
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                formatGroupedNumber(item.amountMinor) + " " + (plan?.currencyCode ?: ""),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                when {
                                    balance <= 0L -> "تسویه‌شده"
                                    balance < item.amountMinor -> "پرداخت جزئی"
                                    else -> "دارای مانده"
                                },
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    balance <= 0L -> MaterialTheme.colorScheme.primary
                                    balance < item.amountMinor -> MaterialTheme.colorScheme.tertiary
                                    else -> MaterialTheme.colorScheme.error
                                }
                            )
                        }
                    }
                    if (index != monthInstallments.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        AlertDialog(
            onDismissRequest = { showDatePicker = false },
            title = { Text("انتخاب ماه و سال") },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ماه", fontWeight = FontWeight.Bold)
                        LazyColumn(
                            modifier = Modifier.height(200.dp),
                            state = rememberLazyListState(
                                initialFirstVisibleItemIndex = (pendingMonth - 3).coerceIn(0, monthNames.lastIndex)
                            ),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            items(monthNames.size) { index ->
                                val monthValue = index + 1
                                val selected = pendingMonth == monthValue
                                Text(
                                    monthNames[index],
                                    modifier = Modifier.fillMaxWidth()
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surface,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { pendingMonth = monthValue }
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    textAlign = TextAlign.Center,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("سال شمسی", fontWeight = FontWeight.Bold)
                        LazyColumn(
                            modifier = Modifier.height(200.dp),
                            state = rememberLazyListState(
                                initialFirstVisibleItemIndex = (pendingYear - 1302).coerceIn(0, 196)
                            ),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            items(201) { index ->
                                val yearValue = 1300 + index
                                val selected = pendingYear == yearValue
                                Text(
                                    toPersianDigits(yearValue.toString()),
                                    modifier = Modifier.fillMaxWidth()
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surface,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { pendingYear = yearValue }
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    textAlign = TextAlign.Center,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val day = minOf(selectedDay, jalaliMonthLength(pendingYear, pendingMonth))
                    onSelectedDateChange(formatJalaliDate(pendingYear, pendingMonth, day))
                    showDatePicker = false
                }) { Text("تأیید") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun LegendLine(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier.width(14.dp).height(3.dp)
                .background(color, RoundedCornerShape(4.dp))
        )
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}
