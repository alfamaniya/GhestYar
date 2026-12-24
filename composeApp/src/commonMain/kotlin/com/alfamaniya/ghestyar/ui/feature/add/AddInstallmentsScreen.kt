package com.alfamaniya.ghestyar.ui.feature.add

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.ui.LiquidGlassCard
import com.alfamaniya.ghestyar.data.InstallmentItem
import com.alfamaniya.ghestyar.data.PlanItem
import kotlin.random.Random

private val AddPrimary = Color(0xFF176B58)
private val AddMuted = Color(0xFF667085)

@Composable
fun AddInstallmentsScreen(
    modifier: Modifier = Modifier,
    onSave: (PlanItem, List<InstallmentItem>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var bank by remember { mutableStateOf("") }
    var account by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var count by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("یک قدم تا نظم مالی بیشتر", color = AddPrimary,
                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(7.dp))
            Text("ثبت مجموعه اقساط", style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold, color = Color(0xFF172B4D))
            Spacer(Modifier.height(5.dp))
            Text("اطلاعات اصلی را وارد کن؛ جزئیات هر قسط بعداً قابل ویرایش است.",
                style = MaterialTheme.typography.bodyMedium, color = AddMuted)
        }

        FormSectionCard(title = "اطلاعات اصلی", subtitle = "این دو مورد برای ثبت مجموعه ضروری هستند.") {
            FormField(
                value = title,
                onValueChange = { title = it; error = null },
                label = "نام مجموعه اقساط",
                placeholder = "مثلاً وام مسکن یا خرید خودرو",
                required = true
            )
            FormField(
                value = date,
                onValueChange = { date = it; error = null },
                label = "تاریخ سررسید اولین قسط",
                placeholder = "۱۴۰۵/۰۱/۱۵",
                supporting = "تاریخ را به شمسی وارد کن.",
                required = true
            )
        }

        FormSectionCard(title = "اطلاعات تکمیلی", subtitle = "تکمیل این بخش اختیاری است.") {
            FormField(
                value = bank,
                onValueChange = { bank = it },
                label = "نام بانک یا مؤسسه",
                placeholder = "نام بانک"
            )
            FormField(
                value = account,
                onValueChange = { account = it },
                label = "شناسه یا شماره حساب اقساط",
                placeholder = "در صورت نیاز وارد کن"
            )
        }

        FormSectionCard(title = "برنامه پرداخت", subtitle = "در صورت مشخص بودن، تعداد و مبلغ را وارد کن.") {
            FormField(
                value = count,
                onValueChange = { count = it.filter(Char::isDigit); error = null },
                label = "تعداد اقساط",
                placeholder = "مثلاً ۱۲",
                keyboardType = KeyboardType.Number,
                supporting = "بین ۱ تا ۶۰۰ قسط"
            )
            FormField(
                value = amount,
                onValueChange = { amount = it.filter(Char::isDigit); error = null },
                label = "مبلغ پایه هر قسط",
                placeholder = "مثلاً ۵۰۰۰۰۰۰",
                keyboardType = KeyboardType.Number,
                supporting = "واحد پول: ریال"
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("ریال", color = AddPrimary, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.weight(1f))
                Text("مبلغ هر قسط بعداً جداگانه قابل ویرایش است.",
                    color = AddMuted, style = MaterialTheme.typography.bodySmall)
            }
        }

        if (error != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(error!!, modifier = Modifier.padding(14.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium)
            }
        }

        Button(
            onClick = {
                val n = count.toLongOrNull()
                val a = amount.toLongOrNull() ?: 0L
                if (title.isBlank() || !validJalali(date)) {
                    error = "نام مجموعه و تاریخ شمسی معتبر را وارد کن."
                } else if (count.isNotBlank() && (n == null || n !in 1..600)) {
                    error = "تعداد اقساط باید بین ۱ تا ۶۰۰ باشد."
                } else {
                    val id = Random.nextLong().toString()
                    val normalized = normalizeDigits(date)
                    val plan = PlanItem(
                        id, title.trim(), bank.ifBlank { null }, account.ifBlank { null },
                        normalized, "IRR", n
                    )
                    val installments = if (n != null) (1..n.toInt()).map { index ->
                        InstallmentItem(
                            Random.nextLong().toString(), id, index.toLong(),
                            addJalaliMonths(normalized, index - 1), a, false
                        )
                    } else emptyList()
                    onSave(plan, installments)
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AddPrimary)
        ) {
            Text("ذخیره مجموعه اقساط", style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun FormSectionCard(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, color = Color(0xFF172B4D))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = AddMuted)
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
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = if (required) "$label *" else label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF344054)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(placeholder, color = AddMuted.copy(alpha = 0.7f)) },
            singleLine = true,
            shape = RoundedCornerShape(15.dp),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AddPrimary,
                focusedLabelColor = AddPrimary,
                cursorColor = AddPrimary
            )
        )
        if (supporting != null) {
            Text(supporting, style = MaterialTheme.typography.bodySmall, color = AddMuted)
        }
    }
}

private fun normalizeDigits(value: String): String {
    val persian = "۰۱۲۳۴۵۶۷۸۹"
    val arabic = "٠١٢٣٤٥٦٧٨٩"
    return value.map { character ->
        val p = persian.indexOf(character)
        val a = arabic.indexOf(character)
        when {
            p >= 0 -> ('0'.code + p).toChar()
            a >= 0 -> ('0'.code + a).toChar()
            else -> character
        }
    }.joinToString("")
}

private fun validJalali(value: String): Boolean {
    val parts = normalizeDigits(value).split("/")
    if (parts.size != 3) return false
    val year = parts[0].toIntOrNull() ?: return false
    val month = parts[1].toIntOrNull() ?: return false
    val day = parts[2].toIntOrNull() ?: return false
    val maxDay = when (month) {
        in 1..6 -> 31
        in 7..11 -> 30
        12 -> if (isJalaliLeap(year)) 30 else 29
        else -> 0
    }
    return year in 1300..1500 && day in 1..maxDay
}

private fun addJalaliMonths(date: String, offset: Int): String {
    val parts = date.split("/")
    val year = parts[0].toInt()
    val month = parts[1].toInt()
    val day = parts[2].toInt()
    val totalMonths = year * 12 + month - 1 + offset
    val newYear = totalMonths / 12
    val newMonth = totalMonths % 12 + 1
    val maxDay = when (newMonth) {
        in 1..6 -> 31
        in 7..11 -> 30
        else -> if (isJalaliLeap(newYear)) 30 else 29
    }
    return newYear.toString().padStart(4, '0') + "/" +
        newMonth.toString().padStart(2, '0') + "/" +
        minOf(day, maxDay).toString().padStart(2, '0')
}

private fun isJalaliLeap(year: Int): Boolean =
    year % 33 in listOf(1, 5, 9, 13, 17, 22, 26, 30)
