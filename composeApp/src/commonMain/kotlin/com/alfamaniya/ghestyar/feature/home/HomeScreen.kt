package com.alfamaniya.ghestyar.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
    modifier: Modifier = Modifier
) {
    val totalAmount = installments.sumOf { it.amountMinor }
    val unpaidCount = installments.count { !it.isPaid }
    val nearestItems = installments.sortedBy { it.dueDate }.take(3)
    val planNames = plans.associate { it.id to it.title }

    LazyColumn(
        modifier = modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0878D8), Color(0xFFB7D8FF), Color(0xFFE4E8FF))))
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("قسط‌یار", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                Text("یادآور هوشمند اقساط", color = Color.White.copy(alpha = 0.95f), fontSize = 15.sp)
            }
        }
        item {
            LiquidGlassCard(Modifier.fillMaxWidth()) {
                Text("مجموع مبالغ اقساط ثبت‌شده", color = Color(0xFF092A72), fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("$totalAmount ریال", color = Color(0xFF0758D8), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Text("${plans.size} مجموعه اقساط", color = Color(0xFF284878))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LiquidGlassCard(Modifier.weight(1f)) {
                    Text("اقساط پرداخت‌نشده", color = Color(0xFF092A72), fontWeight = FontWeight.Bold)
                    Text(unpaidCount.toString(), color = Color(0xFFB42345), fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                }
                LiquidGlassCard(Modifier.weight(1f)) {
                    Text("تعداد کل اقساط", color = Color(0xFF092A72), fontWeight = FontWeight.Bold)
                    Text(installments.size.toString(), color = Color(0xFF087C53), fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("سررسیدهای ثبت‌شده", color = Color(0xFF092A72), fontSize = 19.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = onAdd) { Text("افزودن +") }
            }
        }
        if (nearestItems.isEmpty()) {
            item {
                LiquidGlassCard(Modifier.fillMaxWidth()) {
                    Text("هنوز قسطی ثبت نشده است.", color = Color(0xFF092A72))
                    Text("برای شروع، دکمه افزودن اقساط را بزن.", color = Color(0xFF284878))
                }
            }
        } else {
            items(nearestItems, key = { it.id }) { installment ->
                LiquidGlassCard(Modifier.fillMaxWidth()) {
                    Text(planNames[installment.planId] ?: "قسط", color = Color(0xFF092A72), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("قسط ${installment.sequenceNumber}", color = Color(0xFF284878))
                        Text(installment.dueDate, color = Color(0xFF284878), fontWeight = FontWeight.Bold)
                    }
                    Text("${installment.amountMinor} ریال", color = Color(0xFF0758D8), fontWeight = FontWeight.Bold)
                    Text(if (installment.isPaid) "پرداخت‌شده" else "پرداخت‌نشده",
                        color = if (installment.isPaid) Color(0xFF087C53) else Color(0xFFB42345))
                }
            }
        }
        item {
            Button(onClick = { plans.firstOrNull()?.let { onOpenPlan(it.id) } ?: onAdd() },
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                Text("مشاهده مجموعه‌های اقساط")
            }
        }
    }
}
