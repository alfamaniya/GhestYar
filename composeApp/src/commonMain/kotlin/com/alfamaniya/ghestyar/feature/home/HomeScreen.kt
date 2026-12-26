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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
                Text("$totalAmount ریال", color = colors.primary, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Text("${plans.size} مجموعه اقساط", color = colors.onSurfaceVariant)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassCard(Modifier.weight(1f).clickable(onClick = onOpenPlans)) {
                    Text("اقساط در یک نگاه", color = colors.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(plans.size.toString(), color = colors.primary, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                }
                LiquidGlassCard(Modifier.weight(1f)) {
                    Text("اقساط پرداخت‌نشده", color = colors.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(unpaidCount.toString(), color = colors.error, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                }
                LiquidGlassCard(Modifier.weight(1f).clickable(onClick = onOpenInstallments)) {
                    Text("تعداد کل اقساط", color = colors.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(installments.size.toString(), color = colors.primary, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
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
                        Text("قسط ${installment.sequenceNumber}", color = colors.onSurfaceVariant)
                        Text(installment.dueDate, color = colors.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    }
                    Text("${installment.amountMinor} ریال", color = colors.primary, fontWeight = FontWeight.Bold)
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
