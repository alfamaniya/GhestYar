package com.alfamaniya.ghestyar.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.theme.AppColors
import com.alfamaniya.ghestyar.core.theme.GhestYarTheme
import com.alfamaniya.ghestyar.core.ui.GhestYarBottomBar
import com.alfamaniya.ghestyar.core.ui.GhestYarNavigationDrawerContent
import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository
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
import com.alfamaniya.ghestyar.ui.screen.EditPage
import com.alfamaniya.ghestyar.ui.screen.PlansPage
import com.alfamaniya.ghestyar.ui.screen.RowsPage
import com.alfamaniya.ghestyar.ui.state.InstallmentManagementState
import com.alfamaniya.ghestyar.ui.navigation.AppScreen
import com.alfamaniya.ghestyar.ui.navigation.AppNavigationState
import kotlinx.coroutines.launch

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
    val navigationState = remember { AppNavigationState() }
    val screen = navigationState.currentScreen
    var primaryColorHex by remember {
        mutableStateOf(themePreferences.getPrimaryColorHex() ?: AppColors.toHex(AppColors.defaultPrimary))
    }
    val primaryColor = AppColors.parseHex(primaryColorHex) ?: AppColors.defaultPrimary
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    val installmentState = remember(repository) { InstallmentManagementState(repository) }
    val plans = installmentState.plans
    val allInstallments = installmentState.allInstallments
    val rows = installmentState.selectedPlanInstallments
    val plan = installmentState.selectedPlan
    val row = installmentState.selectedInstallment
    LaunchedEffect(driveBackupState.restoreGeneration) {
        if (driveBackupState.restoreGeneration > 0) installmentState.refresh()
    }

    GhestYarTheme(primaryColor) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                GhestYarNavigationDrawerContent(
                    onReportsClick = { coroutineScope.launch { drawerState.close() } },
                    onAboutClick = { navigationState.navigateTo(AppScreen.ABOUT); coroutineScope.launch { drawerState.close() } }
                )
            }
        ) {
            Scaffold(
                bottomBar = {
                    GhestYarBottomBar(
                        onHome = { navigationState.navigateTo(AppScreen.HOME) },
                        onAdd = { navigationState.navigateTo(AppScreen.ADD) },
                        onSettings = { navigationState.navigateTo(AppScreen.SETTINGS) },
                        onCalendar = { navigationState.navigateTo(AppScreen.CALENDAR) },
                        selectedTab = screen.bottomTab()
                    )
                },
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                screen.title(plan?.title),
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            if (screen == AppScreen.HOME) {
                                IconButton(onClick = { coroutineScope.launch { drawerState.open() } }) {
                                    Text("☰", fontSize = MaterialTheme.typography.titleLarge.fontSize)
                                }
                            } else {
                                TextButton(onClick = {
                                    navigationState.goBack()
                                }) { Text("بازگشت") }
                            }
                        }
                    )
                },
                floatingActionButton = {
                    if (screen == AppScreen.PLANS) FloatingActionButton(onClick = { navigationState.navigateTo(AppScreen.ADD) }) { Text("+") }
                }
            ) { pad ->
                when (screen) {
                    AppScreen.HOME -> HomeScreen(plans, allInstallments, { navigationState.navigateTo(AppScreen.ADD) },
                        { installmentState.selectPlan(it); navigationState.navigateTo(AppScreen.ROWS) }, { navigationState.navigateTo(AppScreen.ALL_INSTALLMENTS) }, Modifier.padding(pad))
                    AppScreen.ALL_INSTALLMENTS -> AllInstallmentsScreen(
                        plans = plans,
                        installments = allInstallments,
                        onTogglePayment = { item -> installmentState.updateInstallment(item.copy(isPaid = !item.isPaid)); onLocalDataChanged() },
                        onEdit = { id ->
                            val selected = allInstallments.firstOrNull { it.id == id }
                            if (selected != null) { installmentState.selectPlan(selected.planId); installmentState.selectInstallment(id); navigationState.openEditor(AppScreen.ALL_INSTALLMENTS) }
                        },
                        onDelete = { id -> installmentState.deleteInstallment(id); onLocalDataChanged() },
                        modifier = Modifier.padding(pad)
                    )
                    AppScreen.PLANS -> PlansPage(plans, Modifier.padding(pad)) { installmentState.selectPlan(it); navigationState.navigateTo(AppScreen.ROWS) }
                    AppScreen.ADD -> AddInstallmentsScreen(Modifier.padding(pad)) { p, items ->
                        installmentState.addPlan(p, items); onLocalDataChanged(); navigationState.navigateTo(AppScreen.PLANS)
                    }
                    AppScreen.ROWS -> RowsPage(plan, rows, Modifier.padding(pad),
                        { item -> installmentState.updateInstallment(item.copy(isPaid = !item.isPaid)); onLocalDataChanged() },
                        { installmentState.selectInstallment(it); navigationState.openEditor(AppScreen.ROWS) })
                    AppScreen.ABOUT -> AboutScreen(appVersion = appVersion, modifier = Modifier.padding(pad))
                    AppScreen.CALENDAR -> CalendarScreen(allInstallments, plans, Modifier.padding(pad))
                    AppScreen.SETTINGS -> SettingsScreen(
                        onOpenColorSettings = { navigationState.navigateTo(AppScreen.COLOR_SETTINGS) },
                        onOpenAbout = { navigationState.navigateTo(AppScreen.ABOUT) },
                        onOpenBackup = { navigationState.navigateTo(AppScreen.BACKUP) },
                        modifier = Modifier.padding(pad)
                    )
                    AppScreen.BACKUP -> BackupScreen(
                        state = driveBackupState,
                        onConnect = onConnectDrive,
                        onBackupNow = onBackupNow,
                        onRestore = onRestoreDrive,
                        onSetAutomatic = onSetAutomaticBackup,
                        onDisconnect = onDisconnectDrive,
                        modifier = Modifier.padding(pad)
                    )
                    AppScreen.COLOR_SETTINGS -> ColorSettingsScreen(
                        currentColorHex = primaryColorHex,
                        onApplyColor = { selectedHex ->
                            primaryColorHex = selectedHex
                            themePreferences.savePrimaryColorHex(selectedHex)
                            navigationState.navigateTo(AppScreen.SETTINGS)
                        },
                        modifier = Modifier.padding(pad)
                    )
                    AppScreen.EDIT -> row?.let {
                        EditPage(it, Modifier.padding(pad)) { installmentState.updateInstallment(it); onLocalDataChanged(); navigationState.finishEditing() }
                    }
                }
            }
        }
    }
}
