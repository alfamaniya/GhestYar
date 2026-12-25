package com.alfamaniya.ghestyar.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.data.InstallmentItem
import com.alfamaniya.ghestyar.data.PlanItem
import io.github.faridsolgi.persiandatetime.extensions.nowPersianDate
import io.github.faridsolgi.persiandatetime.extensions.monthLength
import io.github.faridsolgi.persiandatetime.extensions.toLocalDate
import io.github.faridsolgi.persiandatetime.domain.PersianDateTime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber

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
        Clock.System.nowPersianDate(TimeZone.currentSystemDefault())
    }
    var year by remember { mutableStateOf(today.year) }
    var month by remember { mutableStateOf(today.month) }
    var selectedDay by remember { mutableStateOf(today.day) }

    val firstDay = remember(year, month) { PersianDateTime(year, month, 1) }
    val leadingBlankDays = (firstDay.toLocalDate().dayOfWeek.isoDayNumber + 1) % 7
    val monthLength = firstDay.monthLength()
    val selectedDate = jalaliDate(year, month, selectedDay)
    val selectedInstallments = installments.filter { normalizeDate(it.dueDate) == selectedDate }
    val planById = remember(plans) { plans.associateBy { it.id } }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                    Text("${monthNames[month - 1]} $year", style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold)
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
                                val date = jalaliDate(year, month, day)
                                val hasInstallment = installments.any { normalizeDate(it.dueDate) == date }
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
                                    Text(day.toString(), color = if (isSelected)
                                        MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.Normal)
                                    Spacer(Modifier.size(5.dp).background(
                                        if (hasInstallment) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surface,
                                        CircleShape
                                    ))
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
                Text("نقطه رنگی نشان‌دهنده وجود قسط در آن روز است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Text(
            "اقساط روز $selectedDay ${monthNames[month - 1]} $year",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        if (selectedInstallments.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Text("برای این روز قسطی ثبت نشده است.",
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(selectedInstallments, key = { it.id }) { item ->
                    val plan = planById[item.planId]
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(plan?.title ?: "قسط", fontWeight = FontWeight.Bold)
                            Text("قسط شماره ${item.sequenceNumber}")
                            Text("مبلغ: ${item.amountMinor} ${plan?.currencyCode ?: ""}")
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
}

private fun normalizeDate(value: String): String {
    val persian = "۰۱۲۳۴۵۶۷۸۹"
    val arabic = "٠١٢٣٤٥٦٧٨٩"
    return value.map { char ->
        val p = persian.indexOf(char)
        val a = arabic.indexOf(char)
        when {
            p >= 0 -> ('0'.code + p).toChar()
            a >= 0 -> ('0'.code + a).toChar()
            else -> char
        }
    }.joinToString("").replace('-', '/')
}

private fun jalaliDate(year: Int, month: Int, day: Int): String =
    "${year.toString().padStart(4, '0')}/${month.toString().padStart(2, '0')}/${day.toString().padStart(2, '0')}"
