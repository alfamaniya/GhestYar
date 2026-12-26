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
import com.alfamaniya.ghestyar.feature.backup.DriveBackupUiState
import com.alfamaniya.ghestyar.feature.settings.data.ThemePreferences
import com.alfamaniya.ghestyar.ui.state.InstallmentManagementState
import com.alfamaniya.ghestyar.ui.navigation.AppScreen
import com.alfamaniya.ghestyar.ui.navigation.AppNavigationState
import com.alfamaniya.ghestyar.ui.navigation.AppScreenContent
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
    val plan = installmentState.selectedPlan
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
                AppScreenContent(
                    screen = screen,
                    navigationState = navigationState,
                    installmentState = installmentState,
                    currentColorHex = primaryColorHex,
                    onApplyColor = { selectedHex ->
                        primaryColorHex = selectedHex
                        themePreferences.savePrimaryColorHex(selectedHex)
                        navigationState.navigateTo(AppScreen.SETTINGS)
                    },
                    appVersion = appVersion,
                    driveBackupState = driveBackupState,
                    onConnectDrive = onConnectDrive,
                    onBackupNow = onBackupNow,
                    onRestoreDrive = onRestoreDrive,
                    onSetAutomaticBackup = onSetAutomaticBackup,
                    onDisconnectDrive = onDisconnectDrive,
                    onLocalDataChanged = onLocalDataChanged,
                    modifier = Modifier.padding(pad)
                )
            }
        }
    }
}
