package com.alfamaniya.ghestyar.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.ui.LiquidGlassCard
import com.alfamaniya.ghestyar.core.format.formatGroupedNumber
import com.alfamaniya.ghestyar.core.format.toPersianDigits
import com.alfamaniya.ghestyar.data.InstallmentItem
import com.alfamaniya.ghestyar.data.PlanItem
import com.alfamaniya.ghestyar.domain.date.epochDayOfMonthStart
import com.alfamaniya.ghestyar.domain.date.formatJalaliDate
import com.alfamaniya.ghestyar.domain.date.jalaliFromEpochDay
import com.alfamaniya.ghestyar.domain.date.jalaliMonthLength
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDate
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDigits
import com.alfamaniya.ghestyar.domain.date.saturdayBasedWeekday
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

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
    modifier: Modifier = Modifier
) {
    val today = remember {
        jalaliFromEpochDay(Clock.System.todayIn(TimeZone.currentSystemDefault()).toEpochDays().toLong())
    }
    var year by remember { mutableStateOf(today.year) }
    var month by remember { mutableStateOf(today.month) }
    var selectedDay by remember { mutableStateOf(today.day) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showMonthMenu by remember { mutableStateOf(false) }
    var pendingMonth by remember { mutableStateOf(today.month) }
    var yearInput by remember(showDatePicker, year) { mutableStateOf(toPersianDigits(year.toString())) }

    val leadingBlankDays = saturdayBasedWeekday(epochDayOfMonthStart(year, month))
    val monthLength = jalaliMonthLength(year, month)
    val selectedDate = formatJalaliDate(year, month, selectedDay)
    val selectedInstallments = installments.filter { normalizeJalaliDate(it.dueDate) == selectedDate }
    val monthInstallments = installments.filter { item ->
        val parts = normalizeJalaliDate(item.dueDate).split("/")
        parts.size == 3 && parts[0].toIntOrNull() == year && parts[1].toIntOrNull() == month
    }.sortedWith(compareBy<InstallmentItem> { normalizeJalaliDate(it.dueDate) }.thenBy { it.sequenceNumber })
    val planById = remember(plans) { plans.associateBy { it.id } }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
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
                    Text("ماه قبل", modifier = Modifier.clickable {
                        if (month == 1) { month = 12; year-- } else month--
                        selectedDay = 1
                    }.padding(8.dp), color = MaterialTheme.colorScheme.primary)
                    TextButton(onClick = { yearInput = toPersianDigits(year.toString()); pendingMonth = month; showDatePicker = true }) {
                        Text("${monthNames[month - 1]} ${toPersianDigits(year.toString())}",
                            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Text("ماه بعد", modifier = Modifier.clickable {
                        if (month == 12) { month = 1; year++ } else month++
                        selectedDay = 1
                    }.padding(8.dp), color = MaterialTheme.colorScheme.primary)
                }
                Row(Modifier.fillMaxWidth()) {
                    weekDays.forEach { day ->
                        Text(day.take(1), modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                for (week in 0 until 6) {
                    Row(Modifier.fillMaxWidth()) {
                        for (column in 0 until 7) {
                            val day = week * 7 + column - leadingBlankDays + 1
                            if (day in 1..monthLength) {
                                val date = formatJalaliDate(year, month, day)
                                val dayItems = installments.filter { normalizeJalaliDate(it.dueDate) == date }
                                val hasActiveInstallment = dayItems.any { planById[it.planId]?.isArchived != true }
                                val hasArchivedInstallment = dayItems.any { planById[it.planId]?.isArchived == true }
                                val isSelected = selectedDay == day
                                val isToday = today.year == year && today.month == month && today.day == day
                                Column(
                                    modifier = Modifier.weight(1f).padding(2.dp)
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surface,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { selectedDay = day }
                                        .padding(vertical = 7.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(toPersianDigits(day.toString()), color = if (isSelected)
                                        MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.Normal)
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        if (hasActiveInstallment) Spacer(Modifier.size(5.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                                        if (hasArchivedInstallment) Spacer(Modifier.size(5.dp).background(MaterialTheme.colorScheme.tertiary, CircleShape))
                                        if (!hasActiveInstallment && !hasArchivedInstallment) Spacer(Modifier.size(5.dp))
                                    }
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
                Text("نقطه اصلی: قسط فعال  •  نقطه رنگ متفاوت: قسط بایگانی‌شده",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Text(
            "تمام اقساط ${monthNames[month - 1]} ${toPersianDigits(year.toString())}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        if (monthInstallments.isEmpty()) {
            LiquidGlassCard(contentPadding = 0.dp) {
                Text(
                    "برای این ماه قسطی ثبت نشده است.",
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(monthInstallments, key = { it.id }) { item ->
                    val plan = planById[item.planId]
                    LiquidGlassCard(
                        modifier = Modifier.width(190.dp),
                        contentPadding = 0.dp
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(plan?.title ?: "قسط", fontWeight = FontWeight.Bold)
                            Text("روز ${toPersianDigits(normalizeJalaliDate(item.dueDate).substringAfterLast('/'))}")
                            Text("قسط ${toPersianDigits(item.sequenceNumber.toString())}")
                            Text(formatGroupedNumber(item.amountMinor) + " " + (plan?.currencyCode ?: ""))
                            Text(
                                if (item.isPaid) "پرداخت‌شده" else "پرداخت‌نشده",
                                color = if (item.isPaid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        Text(
            "اقساط روز ${toPersianDigits(selectedDay.toString())} ${monthNames[month - 1]} ${toPersianDigits(year.toString())}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        if (selectedInstallments.isEmpty()) {
            LiquidGlassCard(contentPadding = 0.dp) {
                Text("برای این روز قسطی ثبت نشده است.",
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(selectedInstallments, key = { it.id }) { item ->
                    val plan = planById[item.planId]
                    val isArchived = plan?.isArchived == true
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = 0.dp
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(plan?.title ?: "قسط", fontWeight = FontWeight.Bold)
                            if (isArchived) Text("بایگانی‌شده", color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                            Text("قسط شماره ${toPersianDigits(item.sequenceNumber.toString())}")
                            Text("مبلغ: ${formatGroupedNumber(item.amountMinor)} ${plan?.currencyCode ?: ""}")
                            Text(if (item.isPaid) "پرداخت‌شده" else "پرداخت‌نشده",
                                color = if (item.isPaid) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold)
                        }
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
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    androidx.compose.foundation.layout.Box {
                        TextButton(onClick = { showMonthMenu = true }) {
                            Text("ماه: ${monthNames[pendingMonth - 1]}")
                        }
                        DropdownMenu(expanded = showMonthMenu, onDismissRequest = { showMonthMenu = false }) {
                            monthNames.forEachIndexed { index, name ->
                                DropdownMenuItem(text = { Text(name) }, onClick = {
                                    pendingMonth = index + 1
                                    showMonthMenu = false
                                })
                            }
                        }
                    }
                    OutlinedTextField(
                        value = yearInput,
                        onValueChange = { yearInput = toPersianDigits(normalizeJalaliDigits(it).filter(Char::isDigit)) },
                        label = { Text("سال شمسی") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val selectedYear = normalizeJalaliDigits(yearInput).toIntOrNull()
                    if (selectedYear != null && selectedYear in 1300..1500) {
                        year = selectedYear
                        month = pendingMonth
                        selectedDay = minOf(selectedDay, jalaliMonthLength(selectedYear, pendingMonth))
                        showDatePicker = false
                    }
                }) { Text("تأیید") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("انصراف") }
            }
        )
    }

}

