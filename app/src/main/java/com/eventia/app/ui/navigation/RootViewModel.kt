package com.eventia.app.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eventia.app.domain.repository.AuthRepository
import com.eventia.app.domain.repository.ConnectivityRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Estado global: conectividad y avisos de sesión expirada (401). */
@HiltViewModel
class RootViewModel @Inject constructor(
    connectivity: ConnectivityRepository,
    auth: AuthRepository,
) : ViewModel() {
    val isOnline: StateFlow<Boolean> = connectivity.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val sessionExpired: Flow<Unit> = auth.sessionExpired
}
