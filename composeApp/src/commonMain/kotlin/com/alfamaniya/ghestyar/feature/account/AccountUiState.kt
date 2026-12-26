package com.alfamaniya.ghestyar.feature.account

data class AccountUiState(
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    val email: String? = null,
    val error: String? = null
)
