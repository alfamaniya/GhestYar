package com.alfamaniya.ghestyar.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.alfamaniya.ghestyar.feature.backup.BackupScreen
import com.alfamaniya.ghestyar.feature.backup.DriveBackupUiState
import com.alfamaniya.ghestyar.feature.calendar.FinancialCalendarScreen
import com.alfamaniya.ghestyar.feature.help.HelpScreen
import com.alfamaniya.ghestyar.feature.finance.FinancialLedgerScreen
import com.alfamaniya.ghestyar.domain.repository.FinancialLedgerRepository
import com.alfamaniya.ghestyar.feature.home.FinancialHomeScreen
import com.alfamaniya.ghestyar.feature.installments.AllInstallmentsScreen
import com.alfamaniya.ghestyar.feature.installments.InstallmentManagementScreen
import com.alfamaniya.ghestyar.feature.settings.SettingsScreen
import com.alfamaniya.ghestyar.feature.reminders.ReminderSettingsScreen
import com.alfamaniya.ghestyar.feature.reminders.data.ReminderPreferences
import com.alfamaniya.ghestyar.feature.settings.color.ColorSettingsScreen
import com.alfamaniya.ghestyar.ui.feature.about.AboutScreen
import com.alfamaniya.ghestyar.ui.feature.contact.ContactDeveloperScreen
import com.alfamaniya.ghestyar.ui.feature.add.AddInstallmentsScreen
import com.alfamaniya.ghestyar.ui.screen.ArchivedInstallmentsScreen
import com.alfamaniya.ghestyar.ui.screen.EditPage
import com.alfamaniya.ghestyar.ui.screen.PlansPage
import com.alfamaniya.ghestyar.ui.screen.RowsPage
import com.alfamaniya.ghestyar.ui.state.InstallmentManagementState

/** Renders the selected destination and delegates each feature to its own screen. */
@Composable
fun AppScreenContent(
    screen: AppScreen,
    navigationState: AppNavigationState,
    installmentState: InstallmentManagementState,
    financialLedgerRepository: FinancialLedgerRepository,
    currentColorHex: String,
    onApplyColor: (String) -> Unit,
    appVersion: String,
    driveBackupState: DriveBackupUiState,
    onConnectDrive: () -> Unit,
    onBackupNow: () -> Unit,
    onRestoreDrive: () -> Unit,
    onSetAutomaticBackup: (Boolean) -> Unit,
    onDisconnectDrive: () -> Unit,
    onLocalDataChanged: () -> Unit,
    onReminderSettingsChanged: () -> Unit,
    onAfterPlanSaved: () -> Unit,
    reminderPreferences: ReminderPreferences,
    onRequestNotificationPermission: ((Boolean) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val allInstallments = installmentState.allInstallments
    val activePlans = installmentState.activePlans
    val archivedPlans = installmentState.archivedPlans
    val activeInstallments = installmentState.activeInstallments
    val rows = installmentState.selectedPlanInstallments
    val plan = installmentState.selectedPlan
    val row = installmentState.selectedInstallment

    when (screen) {
        AppScreen.MANAGEMENT -> InstallmentManagementScreen(
            plans = activePlans,
            installments = activeInstallments,
            onOpenPlan = { installmentState.selectPlan(it); navigationState.navigateTo(AppScreen.ROWS) },
            onSavePlan = { updatedPlan ->
                installmentState.updatePlan(updatedPlan)
                onLocalDataChanged()
            },
            modifier = modifier
        )
        AppScreen.HOME -> FinancialHomeScreen(
            plans = activePlans,
            installments = activeInstallments,
            financialLedgerRepository = financialLedgerRepository,
            onOpenPlan = { installmentState.selectPlan(it); navigationState.navigateTo(AppScreen.ROWS) },
            onOpenInstallments = { navigationState.navigateTo(AppScreen.ALL_INSTALLMENTS) },
            onOpenPlans = { navigationState.navigateTo(AppScreen.PLANS) },
            modifier = modifier
        )
        // Settlement in the all-installments list is read from financial balances, never toggled on the legacy row.
        AppScreen.ALL_INSTALLMENTS -> AllInstallmentsScreen(
            plans = activePlans,
            installments = activeInstallments,
            financialLedgerRepository = financialLedgerRepository,
            onEdit = { id ->
                val selected = allInstallments.firstOrNull { it.id == id }
                if (selected != null) {
                    installmentState.selectPlan(selected.planId)
                    installmentState.selectInstallment(id)
                    navigationState.openEditor(AppScreen.ALL_INSTALLMENTS)
                }
            },
            onDelete = { id -> installmentState.deleteInstallment(id); onLocalDataChanged() },
            modifier = modifier
        )
        AppScreen.PLANS -> PlansPage(
            plans = activePlans,
            installments = activeInstallments,
            modifier = modifier,
            onEditPlan = { installmentState.selectPlan(it); navigationState.navigateTo(AppScreen.ROWS) },
            onArchivePlan = { installmentState.archivePlan(it); onLocalDataChanged() }
        )
        AppScreen.ADD -> AddInstallmentsScreen(modifier) { newPlan, items ->
            installmentState.addPlan(newPlan, items)
            onLocalDataChanged()
            navigationState.navigateTo(AppScreen.PLANS)
            onAfterPlanSaved()
        }
        AppScreen.ROWS -> RowsPage(
            plan = plan,
            rows = rows,
            modifier = modifier,
            onUpdateDescription = { id, value ->
                installmentState.updateInstallmentDescription(id, value)
                onLocalDataChanged()
            },
            onUpdateAmount = { id, value ->
                installmentState.updateInstallmentAmount(id, value)
                onLocalDataChanged()
            },
            onUpdateDueDate = { id, value ->
                installmentState.updateInstallmentDueDate(id, value)
                onLocalDataChanged()
            }
        )
        AppScreen.ABOUT -> AboutScreen(appVersion = appVersion, modifier = modifier)
        AppScreen.CONTACT -> ContactDeveloperScreen(modifier = modifier)
        // Calendar settlement markers are derived from the financial ledger, not legacy isPaid values.
        AppScreen.CALENDAR -> FinancialCalendarScreen(
            installments = allInstallments,
            plans = installmentState.plans,
            financialLedgerRepository = financialLedgerRepository,
            modifier = modifier
        )
        AppScreen.SETTINGS -> SettingsScreen(
            onOpenColorSettings = { navigationState.navigateTo(AppScreen.COLOR_SETTINGS) },
            onOpenAbout = { navigationState.navigateTo(AppScreen.ABOUT) },
            onOpenBackup = { navigationState.navigateTo(AppScreen.BACKUP) },
            onOpenArchivedInstallments = { navigationState.navigateTo(AppScreen.ARCHIVED_INSTALLMENTS) },
            onOpenReminderSettings = { navigationState.navigateTo(AppScreen.REMINDER_SETTINGS) },
            modifier = modifier
        )
        AppScreen.ARCHIVED_INSTALLMENTS -> ArchivedInstallmentsScreen(
            plans = archivedPlans,
            installments = allInstallments,
            onRestore = { installmentState.restorePlan(it); onLocalDataChanged() },
            onPermanentlyDelete = { installmentState.permanentlyDeletePlan(it); onLocalDataChanged() },
            modifier = modifier
        )
        AppScreen.BACKUP -> BackupScreen(
            state = driveBackupState,
            onConnect = onConnectDrive,
            onBackupNow = onBackupNow,
            onRestore = onRestoreDrive,
            onSetAutomatic = onSetAutomaticBackup,
            onDisconnect = onDisconnectDrive,
            modifier = modifier
        )
        AppScreen.REMINDER_SETTINGS -> ReminderSettingsScreen(
            preferences = reminderPreferences,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onSettingsChanged = onReminderSettingsChanged,
            modifier = modifier
        )
        AppScreen.COLOR_SETTINGS -> ColorSettingsScreen(
            currentColorHex = currentColorHex,
            onApplyColor = onApplyColor,
            modifier = modifier
        )
        AppScreen.FINANCE -> FinancialLedgerScreen(
            repository = financialLedgerRepository,
            plans = activePlans,
            installments = activeInstallments,
            onLocalDataChanged = onLocalDataChanged,
            modifier = modifier
        )
        AppScreen.HELP -> HelpScreen(
            selectedArticleId = navigationState.selectedHelpArticleId,
            onOpenArticle = navigationState::openHelp,
            onBackToIndex = { navigationState.openHelp() },
            onOpenDestination = navigationState::navigateTo,
            modifier = modifier
        )
        AppScreen.EDIT -> row?.let {
            EditPage(it, modifier) {
                installmentState.updateInstallment(it)
                onLocalDataChanged()
                navigationState.finishEditing()
            }
        }
    }
}
