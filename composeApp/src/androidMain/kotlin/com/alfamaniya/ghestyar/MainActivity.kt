package com.alfamaniya.ghestyar

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import com.alfamaniya.ghestyar.backup.DriveBackupController
import com.alfamaniya.ghestyar.backup.DriveBackupScheduler
import com.alfamaniya.ghestyar.platform.AndroidAppDependencies
import com.alfamaniya.ghestyar.platform.AndroidReminderScheduler
import com.alfamaniya.ghestyar.ui.MainScreen
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private lateinit var drive: DriveBackupController
    private lateinit var reminderScheduler: AndroidReminderScheduler
    private var notificationPermissionCallback: ((Boolean) -> Unit)? = null
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            notificationPermissionCallback?.invoke(granted)
            notificationPermissionCallback = null
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appDependencies = AndroidAppDependencies.create(this)
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            val reminderSettings = appDependencies.reminderPreferences.getSettings()
            if (reminderSettings.enabled) {
                appDependencies.reminderPreferences.saveSettings(reminderSettings.copy(enabled = false))
            }
        }
        drive = DriveBackupController(this, savedInstanceState)
        reminderScheduler = AndroidReminderScheduler(
            this,
            appDependencies.installmentRepository,
            appDependencies.financialLedgerRepository,
            appDependencies.reminderPreferences
        )
        reminderScheduler.rescheduleAll()

        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                var showSplash by remember { mutableStateOf(true) }
                LaunchedEffect(Unit) {
                    delay(1800)
                    showSplash = false
                }
                if (showSplash) {
                    LaunchSplashScreen()
                } else {
                    MainScreen(
                        repository = appDependencies.installmentRepository,
                        financialLedgerRepository = appDependencies.financialLedgerRepository,
                        themePreferences = appDependencies.themePreferences,
                        welcomePreferences = appDependencies.welcomePreferences,
                        reminderPreferences = appDependencies.reminderPreferences,
                        appVersion = appDependencies.appVersion,
                        driveBackupState = drive.state,
                        onConnectDrive = drive::connect,
                        onBackupNow = drive::backupNow,
                        onRestoreDrive = drive::restore,
                        onSetAutomaticBackup = drive::setAutomatic,
                        onDisconnectDrive = drive::disconnect,
                        onLocalDataChanged = {
                            DriveBackupScheduler.schedule(this)
                            reminderScheduler.rescheduleAll()
                        },
                        onReminderSettingsChanged = reminderScheduler::rescheduleAll,
                        hasInternetConnection = { hasValidatedInternetConnection() },
                        onRequestNotificationPermission = { onResult ->
                            if (
                                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                            ) {
                                onResult(true)
                            } else {
                                notificationPermissionCallback = onResult
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    )
                }
            }
        }
    }

    private fun hasValidatedInternetConnection(): Boolean {
        val manager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    override fun onResume() {
        super.onResume()
        drive.refresh()
        if (::reminderScheduler.isInitialized) reminderScheduler.rescheduleAll()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        drive.save(outState)
    }
}

@androidx.compose.runtime.Composable
private fun LaunchSplashScreen() {
    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.linearGradient(
                listOf(Color(0xFF6D28D9), Color(0xFFF4EAFE), Color(0xFFB77AF2))
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(224.dp)
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF9B4DFF), Color(0xFF4B0A9B))),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(48.dp)
                    )
                    .padding(22.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = "لوگوی قسط‌یار",
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(Modifier.size(28.dp))
            Text(
                "قسط‌یار",
                fontSize = 54.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF3D087F),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.size(8.dp))
            Text(
                "مدیریت آسان اقساط",
                fontSize = 23.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF5B21B6),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.size(30.dp))
            Text(
                "علیرضا ممقانیان",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF4C168C),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.size(28.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(30.dp),
                color = Color(0xFF6D28D9),
                strokeWidth = 3.dp
            )
        }
    }
}
