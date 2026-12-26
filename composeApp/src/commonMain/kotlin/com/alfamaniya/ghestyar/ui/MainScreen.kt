package com.alfamaniya.ghestyar.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
    initialAccountMode: String?,
    googleAccountName: String?,
    googleAccountEmail: String?,
    onSelectLocalMode: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onGoogleSignOut: () -> Unit,
    onConnectDrive: () -> Unit,
    onBackupNow: () -> Unit,
    onRestoreDrive: () -> Unit,
    onSetAutomaticBackup: (Boolean) -> Unit,
    onDisconnectDrive: () -> Unit,
    onLocalDataChanged: () -> Unit
) {
    val navigationState = remember {
        AppNavigationState(if (initialAccountMode == null) AppScreen.ACCOUNT else AppScreen.HOME)
    }
    val screen = navigationState.currentScreen
    var accountMode by remember { mutableStateOf(initialAccountMode) }
    LaunchedEffect(initialAccountMode) {
        accountMode = initialAccountMode
    }
    var primaryColorHex by remember {
        mutableStateOf(themePreferences.getPrimaryColorHex() ?: AppColors.toHex(AppColors.defaultPrimary))
    }
    val primaryColor = AppColors.parseHex(primaryColorHex) ?: AppColors.defaultPrimary
    val headerColor = Color(primaryColor.red * 0.88f, primaryColor.green * 0.88f, primaryColor.blue * 0.88f, primaryColor.alpha)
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
                    if (screen != AppScreen.ACCOUNT) {
                        GhestYarBottomBar(
                            onHome = { navigationState.navigateTo(AppScreen.HOME) },
                            onAdd = { navigationState.navigateTo(AppScreen.ADD) },
                            onSettings = { navigationState.navigateTo(AppScreen.SETTINGS) },
                            onCalendar = { navigationState.navigateTo(AppScreen.CALENDAR) },
                            selectedTab = screen.bottomTab()
                        )
                    }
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
                                    Text("یادآور هوشمند اقساط", style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.9f))
                                }
                            }
                        },
                        navigationIcon = {
                            if (screen == AppScreen.HOME) {
                                IconButton(onClick = { coroutineScope.launch { drawerState.open() } }) {
                                    Text("☰", fontSize = MaterialTheme.typography.titleLarge.fontSize, color = Color.White)
                                }
                            } else if (screen != AppScreen.ACCOUNT || accountMode != null) {
                                TextButton(onClick = { navigationState.goBack() }) {
                                    Text("بازگشت", color = Color.White)
                                }
                            }
                        },
                        actions = {
                            if (screen != AppScreen.ACCOUNT) {
                                IconButton(onClick = { navigationState.navigateTo(AppScreen.ACCOUNT) }) {
                                    Text("👤", fontSize = MaterialTheme.typography.titleLarge.fontSize)
                                }
                            }
                        }
                    )
                },
                floatingActionButton = {
                    if (screen == AppScreen.PLANS) {
                        FloatingActionButton(onClick = { navigationState.navigateTo(AppScreen.ADD) }) { Text("+") }
                    }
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
                    onGoogleSignIn = onGoogleSignIn,
                    onGoogleSignOut = {
                        onGoogleSignOut()
                        accountMode = "local"
                    },
                    isGoogleAccountActive = initialAccountMode == "google",
                    googleAccountName = googleAccountName,
                    googleAccountEmail = googleAccountEmail,
                    onContinueLocally = {
                        onSelectLocalMode()
                        accountMode = "local"
                        navigationState.navigateTo(AppScreen.HOME)
                    },
                    modifier = Modifier.padding(pad)
                )
            }
        }
    }
}
