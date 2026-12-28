package com.alfamaniya.ghestyar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.theme.AppColors
import com.alfamaniya.ghestyar.core.theme.GhestYarTheme
import com.alfamaniya.ghestyar.core.ui.GhestYarBottomBar
import com.alfamaniya.ghestyar.core.ui.GhestYarNavigationDrawerContent
import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository
import com.alfamaniya.ghestyar.feature.backup.DriveBackupUiState
import com.alfamaniya.ghestyar.feature.onboarding.WelcomeScreen
import com.alfamaniya.ghestyar.feature.onboarding.data.WelcomePreferences
import com.alfamaniya.ghestyar.feature.settings.data.ThemePreferences
import com.alfamaniya.ghestyar.feature.reminders.data.ReminderPreferences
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
    welcomePreferences: WelcomePreferences,
    reminderPreferences: ReminderPreferences,
    appVersion: String,
    driveBackupState: DriveBackupUiState,
    onConnectDrive: () -> Unit,
    onBackupNow: () -> Unit,
    onRestoreDrive: () -> Unit,
    onSetAutomaticBackup: (Boolean) -> Unit,
    onDisconnectDrive: () -> Unit,
    onLocalDataChanged: () -> Unit,
    onReminderSettingsChanged: () -> Unit,
    hasInternetConnection: () -> Boolean,
    onRequestNotificationPermission: ((Boolean) -> Unit) -> Unit
) {
    val navigationState = remember {
        AppNavigationState(AppScreen.HOME)
    }
    val screen = navigationState.currentScreen
    var primaryColorHex by remember {
        mutableStateOf(themePreferences.getPrimaryColorHex() ?: AppColors.toHex(AppColors.defaultPrimary))
    }
    var welcomeCompleted by remember {
        mutableStateOf(welcomePreferences.hasCompletedWelcome())
    }
    var showBackupWarning by remember { mutableStateOf(false) }
    val primaryColor = AppColors.parseHex(primaryColorHex) ?: AppColors.defaultPrimary
    val headerColor = Color(primaryColor.red * 0.88f, primaryColor.green * 0.88f, primaryColor.blue * 0.88f, primaryColor.alpha)
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    val installmentState = remember(repository) { InstallmentManagementState(repository) }
    val plan = installmentState.selectedPlan

    LaunchedEffect(driveBackupState.restoreGeneration) {
        if (driveBackupState.restoreGeneration > 0) {
            installmentState.refresh()
            onReminderSettingsChanged()
        }
    }

    GhestYarTheme(primaryColor) {
        if (!welcomeCompleted) {
            WelcomeScreen(
                onContinue = {
                    welcomePreferences.markWelcomeCompleted()
                    welcomeCompleted = true
                }
            )
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    GhestYarNavigationDrawerContent(
                        onBackupClick = { navigationState.navigateTo(AppScreen.BACKUP); coroutineScope.launch { drawerState.close() } },
                        onReminderSettingsClick = { navigationState.navigateTo(AppScreen.REMINDER_SETTINGS); coroutineScope.launch { drawerState.close() } },
                        onArchivedInstallmentsClick = { navigationState.navigateTo(AppScreen.ARCHIVED_INSTALLMENTS); coroutineScope.launch { drawerState.close() } },
                        onAppearanceClick = { navigationState.navigateTo(AppScreen.COLOR_SETTINGS); coroutineScope.launch { drawerState.close() } },
                        onAboutClick = { navigationState.navigateTo(AppScreen.ABOUT); coroutineScope.launch { drawerState.close() } },
                        onReportsClick = { coroutineScope.launch { drawerState.close() } },
                        onContactClick = { navigationState.navigateTo(AppScreen.CONTACT); coroutineScope.launch { drawerState.close() } }
                    )
                }
            ) {
                Scaffold(
                    containerColor = Color.Transparent,
                    bottomBar = {
                        GhestYarBottomBar(
                            onHome = { navigationState.navigateTo(AppScreen.HOME) },
                            onAdd = { navigationState.navigateTo(AppScreen.ADD) },
                            onManagement = { navigationState.navigateTo(AppScreen.MANAGEMENT) },
                            onCalendar = { navigationState.navigateTo(AppScreen.CALENDAR) },
                            onBackup = { navigationState.navigateTo(AppScreen.BACKUP) },
                            selectedTab = screen.bottomTab()
                        )
                    },
                    topBar = {
                        CenterAlignedTopAppBar(
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = headerColor,
                                titleContentColor = Color.White,
                                navigationIconContentColor = Color.White,
                                actionIconContentColor = Color.White
                            ),
                            title = {
                                Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                                    Text(
                                        if (screen == AppScreen.HOME) "قسط‌یار" else screen.title(plan?.title),
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (screen == AppScreen.HOME) {
                                        Text(
                                            "یادآور هوشمند اقساط",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.9f)
                                        )
                                    }
                                }
                            },
                            navigationIcon = {
                                if (screen == AppScreen.HOME) {
                                    IconButton(onClick = { coroutineScope.launch { drawerState.open() } }) {
                                        Text("☰", fontSize = MaterialTheme.typography.titleLarge.fontSize, color = Color.White)
                                    }
                                } else {
                                    TextButton(onClick = { navigationState.goBack() }) {
                                        Text("بازگشت", color = Color.White)
                                    }
                                }
                            },
                            actions = {}
                        )
                    },
                    floatingActionButton = {
                        if (screen == AppScreen.PLANS) {
                            FloatingActionButton(onClick = { navigationState.navigateTo(AppScreen.ADD) }) { Text("+") }
                        }
                    }
                ) { pad ->
                    Box(
                        modifier = Modifier.padding(pad).fillMaxSize().background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        )
                    ) {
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
                            onReminderSettingsChanged = onReminderSettingsChanged,
                            reminderPreferences = reminderPreferences,
                            onRequestNotificationPermission = onRequestNotificationPermission,
                            onAfterPlanSaved = {
                                showBackupWarning = !driveBackupState.automaticEnabled || !hasInternetConnection()
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        if (showBackupWarning) {
                            AlertDialog(
                                onDismissRequest = { showBackupWarning = false },
                                title = { Text("هشدار درباره امنیت اطلاعات") },
                                text = {
                                    Text(
                                        "پشتیبان‌گیری ابری در حال حاضر انجام نمی‌شود یا اتصال اینترنت در دسترس نیست. " +
                                            "اطلاعات اقساط روی همین گوشی ذخیره شده‌اند و در صورت حذف برنامه یا پاک شدن داده‌های آن، ممکن است برای همیشه از بین بروند. " +
                                            "برای محافظت از اطلاعات، اتصال اینترنت و پشتیبان‌گیری Google Drive را بررسی کنید."
                                    )
                                },
                                confirmButton = {
                                    TextButton(onClick = {
                                        showBackupWarning = false
                                        navigationState.navigateTo(AppScreen.BACKUP)
                                    }) { Text("بررسی پشتیبان‌گیری") }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showBackupWarning = false }) { Text("متوجه شدم") }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
