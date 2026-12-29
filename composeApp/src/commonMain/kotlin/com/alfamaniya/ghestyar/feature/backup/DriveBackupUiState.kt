package com.alfamaniya.ghestyar.feature.backup

data class DriveBackupUiState(
    val connected: Boolean = false,
    val googleAccountName: String? = null,
    val automaticEnabled: Boolean = false,
    val lastBackupLabel: String? = null,
    val error: String? = null,
    val busy: Boolean = false,
    val restoreGeneration: Int = 0,
    val recoveryCode: String? = null
)
