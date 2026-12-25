package com.alfamaniya.ghestyar.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.theme.AppColors
import com.alfamaniya.ghestyar.core.theme.GhestYarTheme
import com.alfamaniya.ghestyar.core.ui.GhestYarBottomBar
import com.alfamaniya.ghestyar.core.ui.GhestYarNavigationDrawerContent
import com.alfamaniya.ghestyar.domain.model.InstallmentItem
import com.alfamaniya.ghestyar.domain.model.PlanItem
import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository
import com.alfamaniya.ghestyar.domain.usecase.AddPlan
import com.alfamaniya.ghestyar.domain.usecase.DeleteInstallment
import com.alfamaniya.ghestyar.domain.usecase.GetInstallments
import com.alfamaniya.ghestyar.domain.usecase.GetPlans
import com.alfamaniya.ghestyar.domain.usecase.UpdateInstallment
import com.alfamaniya.ghestyar.domain.date.isValidJalaliDate
import com.alfamaniya.ghestyar.domain.date.normalizeJalaliDate
import com.alfamaniya.ghestyar.feature.home.HomeScreen
import com.alfamaniya.ghestyar.feature.backup.BackupScreen
import com.alfamaniya.ghestyar.feature.backup.DriveBackupUiState
import com.alfamaniya.ghestyar.feature.installments.AllInstallmentsScreen
import com.alfamaniya.ghestyar.feature.calendar.CalendarScreen
import com.alfamaniya.ghestyar.feature.settings.SettingsScreen
import com.alfamaniya.ghestyar.feature.settings.color.ColorSettingsScreen
import com.alfamaniya.ghestyar.feature.settings.data.ThemePreferences
import com.alfamaniya.ghestyar.ui.feature.about.AboutScreen
import com.alfamaniya.ghestyar.ui.feature.add.AddInstallmentsScreen
import kotlinx.coroutines.launch

private enum class Screen { HOME, PLANS, ADD, ROWS, EDIT, ABOUT, SETTINGS, COLOR_SETTINGS, CALENDAR, ALL_INSTALLMENTS, BACKUP }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    repository: InstallmentRepository,
    themePreferences: ThemePreferences,
    appVersion: String,
    driveBackupState: DriveBackupUiState,
    onConnectDrive: () -> Unit,
    onBackupNow: () -> Unit,
    onRestoreDrive: () -> Unit,
    onSetAutomaticBackup: (Boolean) -> Unit,
    onDisconnectDrive: () -> Unit,
    onLocalDataChanged: () -> Unit
) {
    var screen by remember { mutableStateOf(Screen.HOME) }
    var planId by remember { mutableStateOf<String?>(null) }
    var rowId by remember { mutableStateOf<String?>(null) }
    var editReturnScreen by remember { mutableStateOf(Screen.ROWS) }
    var revision by remember { mutableIntStateOf(0) }
    var primaryColorHex by remember {
        mutableStateOf(themePreferences.getPrimaryColorHex() ?: AppColors.toHex(AppColors.defaultPrimary))
    }
    val primaryColor = AppColors.parseHex(primaryColorHex) ?: AppColors.defaultPrimary
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    val getPlans = remember(repository) { GetPlans(repository) }
    val getInstallments = remember(repository) { GetInstallments(repository) }
    val addPlan = remember(repository) { AddPlan(repository) }
    val updateInstallment = remember(repository) { UpdateInstallment(repository) }
    val deleteInstallment = remember(repository) { DeleteInstallment(repository) }
    val plans = remember(revision) { getPlans() }
    val allInstallments = remember(revision, plans) { plans.flatMap { getInstallments(it.id) } }
    val rows = remember(revision, planId) { planId?.let(getInstallments::invoke).orEmpty() }
    LaunchedEffect(driveBackupState.restoreGeneration) { if (driveBackupState.restoreGeneration > 0) revision++ }
    val plan = plans.firstOrNull { it.id == planId }
    val row = rows.firstOrNull { it.id == rowId }

    GhestYarTheme(primaryColor) {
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
                    GhestYarBottomBar(
                        onHome = { screen = Screen.HOME },
                        onAdd = { screen = Screen.ADD },
                        onSettings = { screen = Screen.SETTINGS },
                        onCalendar = { screen = Screen.CALENDAR },
                        selectedTab = when (screen) {
                            Screen.HOME, Screen.PLANS, Screen.ROWS, Screen.EDIT, Screen.ABOUT -> "home"
                            Screen.ADD -> "add"
                            Screen.CALENDAR -> "calendar"
                            Screen.ALL_INSTALLMENTS -> "home"
                            Screen.SETTINGS, Screen.COLOR_SETTINGS, Screen.BACKUP -> "settings"
                        }
                    )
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
                                    Screen.SETTINGS -> "تنظیمات"
                                    Screen.COLOR_SETTINGS -> "رنگ‌بندی رابط کاربری"
                                    Screen.CALENDAR -> "تقویم اقساط"
                                    Screen.ALL_INSTALLMENTS -> "مشاهده اقساط"
                                    Screen.BACKUP -> "پشتیبان‌گیری و بازیابی"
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
                                        Screen.EDIT -> editReturnScreen
                                        Screen.ROWS -> Screen.PLANS
                                        Screen.COLOR_SETTINGS -> Screen.SETTINGS
                                        Screen.CALENDAR -> Screen.HOME
                                        Screen.SETTINGS, Screen.ABOUT -> Screen.HOME
                                        Screen.BACKUP -> Screen.SETTINGS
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
                        { planId = it; screen = Screen.ROWS }, { screen = Screen.ALL_INSTALLMENTS }, Modifier.padding(pad))
                    Screen.ALL_INSTALLMENTS -> AllInstallmentsScreen(
                        plans = plans,
                        installments = allInstallments,
                        onTogglePayment = { item -> updateInstallment(item.copy(isPaid = !item.isPaid)); revision++; onLocalDataChanged() },
                        onEdit = { id ->
                            val selected = allInstallments.firstOrNull { it.id == id }
                            if (selected != null) { planId = selected.planId; rowId = id; editReturnScreen = Screen.ALL_INSTALLMENTS; screen = Screen.EDIT }
                        },
                        onDelete = { id -> deleteInstallment(id); revision++; onLocalDataChanged() },
                        modifier = Modifier.padding(pad)
                    )
                    Screen.PLANS -> PlansPage(plans, Modifier.padding(pad)) { planId = it; screen = Screen.ROWS }
                    Screen.ADD -> AddInstallmentsScreen(Modifier.padding(pad)) { p, items ->
                        addPlan(p, items); revision++; onLocalDataChanged(); screen = Screen.PLANS
                    }
                    Screen.ROWS -> RowsPage(plan, rows, Modifier.padding(pad),
                        { item -> repository.updateInstallment(item.copy(isPaid = !item.isPaid)); revision++; onLocalDataChanged() },
                        { rowId = it; editReturnScreen = Screen.ROWS; screen = Screen.EDIT })
                    Screen.ABOUT -> AboutScreen(appVersion = appVersion, modifier = Modifier.padding(pad))
                    Screen.CALENDAR -> CalendarScreen(allInstallments, plans, Modifier.padding(pad))
                    Screen.SETTINGS -> SettingsScreen(
                        onOpenColorSettings = { screen = Screen.COLOR_SETTINGS },
                        onOpenAbout = { screen = Screen.ABOUT },
                        onOpenBackup = { screen = Screen.BACKUP },
                        modifier = Modifier.padding(pad)
                    )
                    Screen.BACKUP -> BackupScreen(
                        state = driveBackupState,
                        onConnect = onConnectDrive,
                        onBackupNow = onBackupNow,
                        onRestore = onRestoreDrive,
                        onSetAutomatic = onSetAutomaticBackup,
                        onDisconnect = onDisconnectDrive,
                        modifier = Modifier.padding(pad)
                    )
                    Screen.COLOR_SETTINGS -> ColorSettingsScreen(
                        currentColorHex = primaryColorHex,
                        onApplyColor = { selectedHex ->
                            primaryColorHex = selectedHex
                            themePreferences.savePrimaryColorHex(selectedHex)
                            screen = Screen.SETTINGS
                        },
                        modifier = Modifier.padding(pad)
                    )
                    Screen.EDIT -> row?.let {
                        EditPage(it, Modifier.padding(pad)) { repository.updateInstallment(it); revision++; onLocalDataChanged(); screen = editReturnScreen }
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
            if (!isValidJalaliDate(date) || v == null) error = "تاریخ یا مبلغ معتبر نیست."
            else onSave(row.copy(dueDate = normalizeJalaliDate(date), amountMinor = v, isPaid = paid))
        }, modifier = Modifier.fillMaxWidth()) { Text("ذخیره تغییرات") }
    }
}

