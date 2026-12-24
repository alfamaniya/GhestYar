package com.alfamaniya.ghestyar.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.data.*
import com.alfamaniya.ghestyar.core.ui.GhestYarBottomBar
import com.alfamaniya.ghestyar.core.ui.GhestYarNavigationDrawerContent
import com.alfamaniya.ghestyar.feature.home.HomeScreen
import com.alfamaniya.ghestyar.ui.feature.about.AboutScreen
import kotlin.random.Random
import kotlinx.coroutines.launch

private enum class Screen { HOME, PLANS, ADD, ROWS, EDIT, ABOUT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(repository: InstallmentRepository) {
    var screen by remember { mutableStateOf(Screen.HOME) }
    var planId by remember { mutableStateOf<String?>(null) }
    var rowId by remember { mutableStateOf<String?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    val plans = remember(revision) { repository.getPlans() }
    val allInstallments = remember(revision, plans) { plans.flatMap { repository.getInstallments(it.id) } }
    val rows = remember(revision, planId) { planId?.let(repository::getInstallments).orEmpty() }
    val plan = plans.firstOrNull { it.id == planId }
    val row = rows.firstOrNull { it.id == rowId }

    MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF176B58))) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                GhestYarNavigationDrawerContent(
                    onReportsClick = { coroutineScope.launch { drawerState.close() } },
                    onAboutClick = { screen = Screen.ABOUT; coroutineScope.launch { drawerState.close() } }
                )
            }
        ) {
            Scaffold(
                bottomBar = {
                    GhestYarBottomBar(onHome = { screen = Screen.HOME }, onAdd = { screen = Screen.ADD })
                },
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                when (screen) {
                                    Screen.HOME -> "قسط‌یار"
                                    Screen.PLANS -> "مجموعه‌های اقساط"
                                    Screen.ADD -> "افزودن اقساط"
                                    Screen.ROWS -> plan?.title ?: "فهرست اقساط"
                                    Screen.EDIT -> "ویرایش قسط"
                                    Screen.ABOUT -> "درباره برنامه"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            if (screen == Screen.HOME) {
                                IconButton(onClick = { coroutineScope.launch { drawerState.open() } }) {
                                    Text("☰", fontSize = MaterialTheme.typography.titleLarge.fontSize)
                                }
                            } else {
                                TextButton(onClick = {
                                    screen = when (screen) {
                                        Screen.EDIT -> Screen.ROWS
                                        Screen.ROWS -> Screen.PLANS
                                        Screen.ABOUT -> Screen.HOME
                                        else -> Screen.HOME
                                    }
                                }) { Text("بازگشت") }
                            }
                        }
                    )
                },
                floatingActionButton = {
                    if (screen == Screen.PLANS) FloatingActionButton(onClick = { screen = Screen.ADD }) { Text("+") }
                }
            ) { pad ->
                when (screen) {
                    Screen.HOME -> HomeScreen(plans, allInstallments, { screen = Screen.ADD },
                        { planId = it; screen = Screen.ROWS }, { screen = Screen.PLANS }, Modifier.padding(pad))
                    Screen.PLANS -> PlansPage(plans, Modifier.padding(pad)) { planId = it; screen = Screen.ROWS }
                    Screen.ADD -> AddPage(Modifier.padding(pad)) { p, items ->
                        repository.addPlan(p, items); revision++; screen = Screen.PLANS
                    }
                    Screen.ROWS -> RowsPage(plan, rows, Modifier.padding(pad),
                        { item -> repository.updateInstallment(item.copy(isPaid = !item.isPaid)); revision++ },
                        { rowId = it; screen = Screen.EDIT })
                    Screen.ABOUT -> AboutScreen(Modifier.padding(pad))
                    Screen.EDIT -> row?.let {
                        EditPage(it, Modifier.padding(pad)) { repository.updateInstallment(it); revision++; screen = Screen.ROWS }
                    }
                }
            }
        }
    }
}

@Composable private fun PlansPage(plans: List<PlanItem>, modifier: Modifier, onSelect: (String) -> Unit) {
    Column(modifier.fillMaxSize().padding(20.dp)) {
        Text("مجموعه‌های اقساط", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp)); Text("اطلاعات اقساطت را یک‌جا مدیریت کن.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        if (plans.isEmpty()) Card(shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("هنوز مجموعه‌ای ثبت نکرده‌ای"); Text("برای شروع، دکمه + را بزن.")
            }
        } else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(plans, key = { it.id }) { p ->
                Card(Modifier.fillMaxWidth().clickable { onSelect(p.id) }) {
                    Column(Modifier.padding(16.dp)) {
                        Text(p.title, fontWeight = FontWeight.Bold)
                        Text("سررسید اول: ${p.firstDueDate}  •  ${p.installmentCount ?: "بدون تعداد"} قسط")
                    }
                }
            }
        }
    }
}

@Composable private fun AddPage(modifier: Modifier, onSave: (PlanItem, List<InstallmentItem>) -> Unit) {
    var title by remember { mutableStateOf("") }; var bank by remember { mutableStateOf("") }; var account by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }; var count by remember { mutableStateOf("") }; var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    Column(modifier.fillMaxSize().padding(20.dp)) {
        Text("مشخصات مجموعه", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Spacer(Modifier.height(12.dp))
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("نام اقساط *") }, singleLine = true)
        OutlinedTextField(bank, { bank = it }, Modifier.fillMaxWidth(), label = { Text("نام بانک (اختیاری)") }, singleLine = true)
        OutlinedTextField(account, { account = it }, Modifier.fillMaxWidth(), label = { Text("شماره حساب اقساط (اختیاری)") }, singleLine = true)
        OutlinedTextField(date, { date = it }, Modifier.fillMaxWidth(), label = { Text("تاریخ سررسید قسط اول شمسی *") }, placeholder = { Text("۱۴۰۵/۰۱/۱۵") }, singleLine = true)
        OutlinedTextField(count, { count = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text("تعداد اقساط (اختیاری)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
        OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text("مبلغ هر قسط به ریال (اختیاری)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
        Spacer(Modifier.height(8.dp)); Text("واحد پول این نسخه آزمایشی: ریال", color = MaterialTheme.colorScheme.onSurfaceVariant)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }; Spacer(Modifier.height(14.dp))
        Button(onClick = {
            val n = count.toLongOrNull(); val a = amount.toLongOrNull() ?: 0L
            if (title.isBlank() || !validJalali(date)) error = "نام اقساط و تاریخ شمسی معتبر را وارد کن."
            else if (count.isNotBlank() && (n == null || n !in 1..600)) error = "تعداد اقساط باید بین ۱ تا ۶۰۰ باشد."
            else {
                val id = Random.nextLong().toString(); val normalized = digits(date)
                val p = PlanItem(id, title.trim(), bank.ifBlank { null }, account.ifBlank { null }, normalized, "IRR", n)
                val items = if (n != null) (1..n.toInt()).map { i ->
                    InstallmentItem(Random.nextLong().toString(), id, i.toLong(), plusMonths(normalized, i - 1), a, false)
                } else emptyList()
                onSave(p, items)
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("ذخیره مجموعه") }
    }
}

@Composable private fun RowsPage(plan: PlanItem?, rows: List<InstallmentItem>, modifier: Modifier,
    onToggle: (InstallmentItem) -> Unit, onEdit: (String) -> Unit) {
    Column(modifier.fillMaxSize().padding(16.dp)) {
        plan?.let { Text(it.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Text("بانک: ${it.bankName ?: "ثبت نشده"}") }
        Spacer(Modifier.height(12.dp))
        if (rows.isEmpty()) Text("برای این مجموعه هنوز قسطی ثبت نشده است.")
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(rows, key = { it.id }) { r ->
                Card(Modifier.fillMaxWidth().clickable { onEdit(r.id) }) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(r.isPaid, { onToggle(r) })
                        Column(Modifier.weight(1f)) {
                            Text("قسط ${r.sequenceNumber}", fontWeight = FontWeight.Bold)
                            Text("سررسید: ${r.dueDate}"); Text("مبلغ: ${r.amountMinor} ریال")
                        }
                        Text(if (r.isPaid) "پرداخت‌شده" else "پرداخت‌نشده",
                            color = if (r.isPaid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable private fun EditPage(row: InstallmentItem, modifier: Modifier, onSave: (InstallmentItem) -> Unit) {
    var date by remember(row.id) { mutableStateOf(row.dueDate) }; var amount by remember(row.id) { mutableStateOf(row.amountMinor.toString()) }
    var paid by remember(row.id) { mutableStateOf(row.isPaid) }; var error by remember { mutableStateOf<String?>(null) }
    Column(modifier.fillMaxSize().padding(20.dp)) {
        Text("جزئیات قسط ${row.sequenceNumber}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Spacer(Modifier.height(16.dp))
        OutlinedTextField(date, { date = it }, Modifier.fillMaxWidth(), label = { Text("تاریخ سررسید شمسی") })
        OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text("مبلغ به ریال") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(paid, { paid = it }); Text("این قسط پرداخت شده است") }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }; Spacer(Modifier.height(16.dp))
        Button(onClick = {
            val v = amount.toLongOrNull()
            if (!validJalali(date) || v == null) error = "تاریخ یا مبلغ معتبر نیست."
            else onSave(row.copy(dueDate = digits(date), amountMinor = v, isPaid = paid))
        }, modifier = Modifier.fillMaxWidth()) { Text("ذخیره تغییرات") }
    }
}

private fun digits(s: String): String {
    val fa = "۰۱۲۳۴۵۶۷۸۹"; val ar = "٠١٢٣٤٥٦٧٨٩"
    return s.map { c -> val p = fa.indexOf(c); val a = ar.indexOf(c); when {
        p >= 0 -> ('0'.code + p).toChar(); a >= 0 -> ('0'.code + a).toChar(); else -> c
    } }.joinToString("")
}
private fun validJalali(s: String): Boolean {
    val p = digits(s).split("/"); if (p.size != 3) return false
    val y = p[0].toIntOrNull() ?: return false; val m = p[1].toIntOrNull() ?: return false; val d = p[2].toIntOrNull() ?: return false
    val max = if (m in 1..6) 31 else if (m in 7..11) 30 else if (m == 12 && isJalaliLeap(y)) 30 else if (m == 12) 29 else 0
    return y in 1300..1500 && d in 1..max
}
private fun plusMonths(date: String, offset: Int): String {
    val p = date.split("/"); val y = p[0].toInt(); val m = p[1].toInt(); val d = p[2].toInt()
    val total = y * 12 + m - 1 + offset; val ny = total / 12; val nm = total % 12 + 1
    val max = if (nm <= 6) 31 else if (nm <= 11) 30 else if (isJalaliLeap(ny)) 30 else 29
    return ny.toString().padStart(4, '0') + "/" + nm.toString().padStart(2, '0') + "/" + minOf(d, max).toString().padStart(2, '0')
}
private fun isJalaliLeap(year: Int): Boolean = year % 33 in listOf(1, 5, 9, 13, 17, 22, 26, 30)
