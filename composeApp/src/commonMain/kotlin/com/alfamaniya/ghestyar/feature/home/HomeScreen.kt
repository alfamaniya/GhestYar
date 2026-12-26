package com.alfamaniya.ghestyar.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alfamaniya.ghestyar.core.format.formatGroupedNumber
import com.alfamaniya.ghestyar.core.format.formatPersianDate
import com.alfamaniya.ghestyar.core.ui.LiquidGlassCard
import com.alfamaniya.ghestyar.data.InstallmentItem
import com.alfamaniya.ghestyar.data.PlanItem

@Composable
fun HomeScreen(
    plans: List<PlanItem>,
    installments: List<InstallmentItem>,
    onAdd: () -> Unit,
    onOpenPlan: (String) -> Unit,
    onOpenInstallments: () -> Unit,
    onOpenPlans: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val totalAmount = installments.sumOf { it.amountMinor }
    val unpaidCount = installments.count { !it.isPaid }
    val nearestItems = installments.sortedBy { it.dueDate }.take(3)
    val planNames = plans.associate { it.id to it.title }

    LazyColumn(
        modifier = modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(
                colors.primary, colors.primaryContainer, colors.background
            )))
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("قسط‌یار", color = colors.onPrimary, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                Text("یادآور هوشمند اقساط", color = colors.onPrimary.copy(alpha = 0.95f), fontSize = 15.sp)
            }
        }
        item {
            LiquidGlassCard(Modifier.fillMaxWidth()) {
                Text("مجموع مبالغ اقساط ثبت‌شده", color = colors.onSurface, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("${formatGroupedNumber(totalAmount)} ریال", color = colors.primary, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Text("${formatGroupedNumber(plans.size.toLong())} مجموعه اقساط", color = colors.onSurfaceVariant)
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassCard(
                    Modifier.weight(1f).height(116.dp).clickable(onClick = onOpenPlans), contentPadding = 8.dp
                ) {
                    Column(
                        Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "اقساط در یک نگاه",
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            formatGroupedNumber(plans.size.toLong()),
                            color = colors.primary,
                            fontSize = 19.sp,
                            maxLines = 1,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                LiquidGlassCard(Modifier.weight(1f).height(116.dp), contentPadding = 8.dp) {
                    Column(
                        Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "اقساط پرداخت‌نشده",
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            formatGroupedNumber(unpaidCount.toLong()),
                            color = colors.error,
                            fontSize = 19.sp,
                            maxLines = 1,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                LiquidGlassCard(
                    Modifier.weight(1f).height(116.dp).clickable(onClick = onOpenInstallments),
                    contentPadding = 8.dp
                ) {
                    Column(
                        Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "تعداد کل اقساط",
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            formatGroupedNumber(installments.size.toLong()),
                            color = colors.primary,
                            fontSize = 19.sp,
                            maxLines = 1,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("سررسیدهای ثبت‌شده", color = colors.onSurface, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = onAdd) { Text("افزودن +") }
            }
        }
        if (nearestItems.isEmpty()) {
            item {
                LiquidGlassCard(Modifier.fillMaxWidth()) {
                    Text("هنوز قسطی ثبت نشده است.", color = colors.onSurface)
                    Text("برای شروع، دکمه افزودن اقساط را بزن.", color = colors.onSurfaceVariant)
                }
            }
        } else {
            items(nearestItems, key = { it.id }) { installment ->
                LiquidGlassCard(Modifier.fillMaxWidth()) {
                    Text(planNames[installment.planId] ?: "قسط", color = colors.onSurface, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("قسط ${formatGroupedNumber(installment.sequenceNumber)}", color = colors.onSurfaceVariant)
                        Text(formatPersianDate(installment.dueDate), color = colors.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    }
                    Text("${formatGroupedNumber(installment.amountMinor)} ریال", color = colors.primary, fontWeight = FontWeight.Bold)
                    Text(if (installment.isPaid) "پرداخت‌شده" else "پرداخت‌نشده",
                        color = if (installment.isPaid) colors.primary else colors.error)
                }
            }
        }
        item {
            Button(onClick = onOpenInstallments,
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                Text("مشاهده اقساط")
            }
        }
    }
}
