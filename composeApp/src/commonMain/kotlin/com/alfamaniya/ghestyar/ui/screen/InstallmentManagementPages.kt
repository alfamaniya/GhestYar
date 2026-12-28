package com.alfamaniya.ghestyar.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDigits
import com.alfamaniya.ghestyar.domain.date.isValidJalaliDate
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDate
import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.model.PlanItem

@Composable
fun PlansPage(
    plans: List<PlanItem>,
    installments: List<InstallmentItem>,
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
                    val paidCount = rows.count { it.isPaid }
                    LiquidGlassCard(Modifier.fillMaxWidth(), contentPadding = 0.dp) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(plan.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("بانک: ${plan.bankName?.takeIf { it.isNotBlank() } ?: "ثبت نشده"}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("شناسه حساب: ${plan.accountIdentifier?.takeIf { it.isNotBlank() }?.let(::toPersianDigits) ?: "ثبت نشده"}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("اولین سررسید: ${formatPersianDate(plan.firstDueDate)}")
                            Text("تعداد اقساط: ${toPersianDigits((plan.installmentCount ?: rows.size).toString())}  •  ثبت‌شده: ${toPersianDigits(rows.size.toString())}")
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

@Composable
fun RowsPage(plan: PlanItem?, rows: List<InstallmentItem>, modifier: Modifier,
    onToggle: (InstallmentItem) -> Unit, onEdit: (String) -> Unit) {
    Column(modifier.fillMaxSize().padding(16.dp)) {
        plan?.let { Text(it.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Text("بانک: ${it.bankName ?: "ثبت نشده"}") }
        Spacer(Modifier.height(12.dp))
        if (rows.isEmpty()) Text("برای این مجموعه هنوز قسطی ثبت نشده است.")
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(rows, key = { it.id }) { r ->
                LiquidGlassCard(Modifier.fillMaxWidth().clickable { onEdit(r.id) }, contentPadding = 0.dp) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(r.isPaid, { onToggle(r) })
                        Column(Modifier.weight(1f)) {
                            Text("قسط ${toPersianDigits(r.sequenceNumber.toString())}", fontWeight = FontWeight.Bold)
                            Text("سررسید: ${formatPersianDate(r.dueDate)}"); Text("مبلغ: ${formatGroupedNumber(r.amountMinor)} ریال")
                        }
                        Text(if (r.isPaid) "پرداخت‌شده" else "پرداخت‌نشده",
                            color = if (r.isPaid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
fun EditPage(row: InstallmentItem, modifier: Modifier, onSave: (InstallmentItem) -> Unit) {
    var date by remember(row.id) { mutableStateOf(formatPersianDate(row.dueDate)) }; var amount by remember(row.id) { mutableStateOf(formatGroupedNumber(row.amountMinor)) }
    var paid by remember(row.id) { mutableStateOf(row.isPaid) }; var error by remember { mutableStateOf<String?>(null) }
    Column(modifier.fillMaxSize().padding(20.dp)) {
        Text("جزئیات قسط ${toPersianDigits(row.sequenceNumber.toString())}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Spacer(Modifier.height(16.dp))
        OutlinedTextField(date, { date = toPersianDigits(normalizeJalaliDigits(it)) }, Modifier.fillMaxWidth(), label = { Text("تاریخ سررسید شمسی") })
        OutlinedTextField(amount, { amount = normalizeJalaliDigits(it).filter(Char::isDigit).toLongOrNull()?.let(::formatGroupedNumber) ?: "" }, Modifier.fillMaxWidth(), label = { Text("مبلغ به ریال") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(paid, { paid = it }); Text("این قسط پرداخت شده است") }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }; Spacer(Modifier.height(16.dp))
        Button(onClick = {
            val v = normalizeJalaliDigits(amount).filter(Char::isDigit).toLongOrNull()
            if (!isValidJalaliDate(date) || v == null) error = "تاریخ یا مبلغ معتبر نیست."
            else onSave(row.copy(dueDate = normalizeJalaliDate(date), amountMinor = v, isPaid = paid))
        }, modifier = Modifier.fillMaxWidth()) { Text("ذخیره تغییرات") }
    }
}
