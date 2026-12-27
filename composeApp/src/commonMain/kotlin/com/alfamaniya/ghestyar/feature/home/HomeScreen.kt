package com.alfamaniya.ghestyar.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alfamaniya.ghestyar.core.format.formatGroupedNumber
import com.alfamaniya.ghestyar.core.format.formatPersianDate
import com.alfamaniya.ghestyar.core.ui.LiquidGlassCard
import com.alfamaniya.ghestyar.data.InstallmentItem
import com.alfamaniya.ghestyar.data.PlanItem
import com.alfamaniya.ghestyar.domain.date.addJalaliMonths
import com.alfamaniya.ghestyar.domain.date.formatJalaliDate
import com.alfamaniya.ghestyar.domain.date.jalaliFromEpochDay
import com.alfamaniya.ghestyar.domain.date.jalaliMonthLength
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDate
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

private enum class HomeMonthRange { CURRENT, NEXT }

@OptIn(ExperimentalTime::class)
@Composable
fun HomeScreen(
    plans: List<PlanItem>,
    installments: List<InstallmentItem>,
    onOpenPlan: (String) -> Unit,
    onOpenInstallments: () -> Unit,
    onOpenPlans: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val today = remember {
        jalaliFromEpochDay(Clock.System.todayIn(TimeZone.currentSystemDefault()).toEpochDays().toLong())
    }
    val todayDate = remember(today) { formatJalaliDate(today.year, today.month, today.day) }
    var selectedRange by remember { mutableStateOf(HomeMonthRange.CURRENT) }

    val currentMonthStart = formatJalaliDate(today.year, today.month, 1)
    val selectedMonthStart = if (selectedRange == HomeMonthRange.CURRENT) currentMonthStart
        else addJalaliMonths(currentMonthStart, 1)
    val selectedMonthParts = selectedMonthStart.split("/")
    val selectedYear = selectedMonthParts[0].toInt()
    val selectedMonth = selectedMonthParts[1].toInt()
    val selectedMonthEnd = formatJalaliDate(
        selectedYear, selectedMonth, jalaliMonthLength(selectedYear, selectedMonth)
    )

    val planById = remember(plans) { plans.associateBy { it.id } }
    val unpaidInstallments = installments.filterNot { it.isPaid }
    val monthlyUnpaid = unpaidInstallments.filter {
        val dueDate = normalizeJalaliDate(it.dueDate)
        dueDate >= todayDate && dueDate >= selectedMonthStart && dueDate <= selectedMonthEnd
    }
    val overdueInstallments = unpaidInstallments.filter {
        normalizeJalaliDate(it.dueDate) < todayDate
    }
    val fiveUpcomingAndOverdue = unpaidInstallments
        .sortedBy { normalizeJalaliDate(it.dueDate) }
        .take(5)

    LazyColumn(
        modifier = modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.primary, colors.primaryContainer, colors.background)))
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LiquidGlassCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("مجموع اقساط پرداخت‌نشده", color = colors.onSurface,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonthRangeOption("ماه جاری", selectedRange == HomeMonthRange.CURRENT) {
                            selectedRange = HomeMonthRange.CURRENT
                        }
                        Spacer(Modifier.width(22.dp))
                        MonthRangeOption("ماه آینده", selectedRange == HomeMonthRange.NEXT) {
                            selectedRange = HomeMonthRange.NEXT
                        }
                    }
                    CurrencyTotals(
                        monthlyUnpaid, planById, "۰", colors.primary,
                        amountSize = 30.sp
                    )
                }
            }
        }

        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                LiquidGlassCard(Modifier.weight(1f).heightIn(min = 156.dp), contentPadding = 12.dp) {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text("تعداد کل اقساط", color = colors.onSurface,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Text(formatGroupedNumber(installments.size.toLong()), color = colors.primary,
                            fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                        HorizontalDivider(color = colors.onSurface.copy(alpha = 0.12f))
                        Text("جمع کل اقساط", color = colors.onSurfaceVariant,
                            fontSize = 11.sp, textAlign = TextAlign.Center)
                        CurrencyTotals(installments, planById, "۰", colors.onSurface, amountSize = 17.sp)
                    }
                }
                LiquidGlassCard(Modifier.weight(1f).heightIn(min = 156.dp), contentPadding = 12.dp) {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text("اقساط معوق", color = colors.onSurface,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Text(formatGroupedNumber(overdueInstallments.size.toLong()), color = colors.error,
                            fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                        HorizontalDivider(color = colors.onSurface.copy(alpha = 0.12f))
                        Text("جمع کل اقساط معوق", color = colors.onSurfaceVariant,
                            fontSize = 11.sp, textAlign = TextAlign.Center)
                        CurrencyTotals(overdueInstallments, planById, "۰", colors.error, amountSize = 17.sp)
                    }
                }
            }
        }

        item {
            LiquidGlassCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("۵ قسط معوق و آینده", color = colors.onSurface,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    if (fiveUpcomingAndOverdue.isEmpty()) {
                        Text("قسط پرداخت‌نشده‌ای برای نمایش وجود ندارد.",
                            Modifier.fillMaxWidth(), color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center, fontSize = 12.sp)
                    } else {
                        fiveUpcomingAndOverdue.forEachIndexed { index, installment ->
                            val plan = planById[installment.planId]
                            val dueDate = normalizeJalaliDate(installment.dueDate)
                            val status = when {
                                dueDate < todayDate -> "معوق"
                                dueDate == todayDate -> "امروز"
                                else -> formatPersianDate(dueDate)
                            }
                            val statusColor = when {
                                dueDate < todayDate -> colors.error
                                dueDate == todayDate -> colors.tertiary
                                else -> colors.primary
                            }
                            val statusBackground = when {
                                dueDate < todayDate -> colors.errorContainer
                                dueDate == todayDate -> colors.tertiaryContainer
                                else -> colors.primaryContainer
                            }
                            Row(
                                Modifier.fillMaxWidth().clickable { onOpenPlan(installment.planId) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(plan?.title ?: "قسط", Modifier.weight(1.1f), color = colors.onSurface,
                                    fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                                Text("${formatGroupedNumber(installment.amountMinor)} ${plan?.currencyCode?.let(::currencyLabel).orEmpty()}",
                                    Modifier.weight(1.25f), color = colors.onSurface, fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                                Text(status, Modifier.weight(1f).background(statusBackground, CircleShape)
                                    .padding(horizontal = 5.dp, vertical = 4.dp),
                                    color = statusColor, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                            }
                            if (index != fiveUpcomingAndOverdue.lastIndex) {
                                HorizontalDivider(color = colors.onSurface.copy(alpha = 0.10f))
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                LiquidGlassCard(
                    Modifier.weight(1f).heightIn(min = 112.dp).clickable(onClick = onOpenPlans),
                    contentPadding = 12.dp
                ) {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("مجموعه‌های فعال", color = colors.onSurface,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Text(formatGroupedNumber(plans.size.toLong()), color = colors.primary,
                            fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                    }
                }
                LiquidGlassCard(
                    Modifier.weight(1f).heightIn(min = 112.dp).clickable(onClick = onOpenInstallments),
                    contentPadding = 12.dp
                ) {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("مشاهده اقساط", color = colors.onSurface,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Text(formatGroupedNumber(installments.size.toLong()), color = colors.primary,
                            fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthRangeOption(title: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick, modifier = Modifier.size(20.dp))
        Text(title, color = if (selected) colors.onSurface else colors.onSurfaceVariant,
            fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun CurrencyTotals(
    items: List<InstallmentItem>,
    planById: Map<String, PlanItem>,
    emptyText: String,
    amountColor: androidx.compose.ui.graphics.Color,
    amountSize: androidx.compose.ui.unit.TextUnit = 17.sp
) {
    val totals = items.groupBy { planById[it.planId]?.currencyCode.orEmpty() }
        .filterKeys { it.isNotBlank() }
        .toSortedMap()
    if (totals.isEmpty()) {
        Text(emptyText, color = amountColor, fontWeight = FontWeight.ExtraBold, fontSize = amountSize, textAlign = TextAlign.Center)
    } else {
        totals.forEach { (currencyCode, currencyItems) ->
            Text("${formatGroupedNumber(currencyItems.sumOf { it.amountMinor })} ${currencyLabel(currencyCode)}",
                color = amountColor, fontWeight = FontWeight.ExtraBold, fontSize = amountSize,
                textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun currencyLabel(currencyCode: String): String =
    if (currencyCode.equals("IRR", ignoreCase = true)) "ریال" else currencyCode
