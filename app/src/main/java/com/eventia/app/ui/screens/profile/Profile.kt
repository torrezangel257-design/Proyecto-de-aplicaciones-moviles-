package com.eventia.app.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eventia.app.core.common.AppResult
import com.eventia.app.domain.model.MyAttendances
import com.eventia.app.domain.model.User
import com.eventia.app.domain.repository.AttendanceRepository
import com.eventia.app.domain.repository.AuthRepository
import com.eventia.app.ui.components.EmptyState
import com.eventia.app.ui.components.EventCard
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val user: User? = null,
    val sessionChecked: Boolean = false,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val attendances: MyAttendances? = null,
    val errorMessage: String? = null,
)

private data class AttendanceState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val data: MyAttendances? = null,
    val error: String? = null,
)

/** RF-11/12: datos del usuario y "mis inscripciones" (próximas / pasadas). */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val attendance: AttendanceRepository,
) : ViewModel() {

    private val attendanceState = MutableStateFlow(AttendanceState())

    val state: StateFlow<ProfileUiState> = combine(auth.currentUser, attendanceState) { user, a ->
        ProfileUiState(
            user = user, sessionChecked = true,
            isLoading = a.isLoading, isRefreshing = a.isRefreshing,
            attendances = a.data, errorMessage = a.error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    /** Se llama cada vez que la pantalla aparece con sesión (p. ej. tras inscribirse). */
    fun load(refresh: Boolean = false) {
        viewModelScope.launch {
            attendanceState.update {
                if (refresh) it.copy(isRefreshing = true) else it.copy(isLoading = it.data == null, error = null)
            }
            launch { auth.refreshProfile() }
            when (val r = attendance.myAttendances()) {
                is AppResult.Success -> attendanceState.update { AttendanceState(data = r.data) }
                is AppResult.Failure -> attendanceState.update {
                    it.copy(isLoading = false, isRefreshing = false, error = if (it.data == null) r.error.message else null)
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            auth.logout()
            attendanceState.value = AttendanceState()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onEventClick: (Long) -> Unit,
    onLogin: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val user = state.user

    // Recarga al entrar con sesión (y al volver del detalle tras inscribirse).
    LaunchedEffect(user?.email, state.sessionChecked) {
        if (user != null) viewModel.load()
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Perfil", fontWeight = FontWeight.Bold) }) }) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                !state.sessionChecked -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                user == null -> EmptyState(
                    title = "Inicia sesión",
                    message = "Con una cuenta puedes inscribirte a eventos y ver tus inscripciones. El catálogo, el mapa y los favoritos funcionan sin cuenta.",
                    icon = Icons.Outlined.Person,
                    actionLabel = "Iniciar sesión o registrarme",
                    onAction = onLogin,
                )
                else -> LoggedInProfile(state, user, onEventClick, viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LoggedInProfile(state: ProfileUiState, user: User, onEventClick: (Long) -> Unit, viewModel: ProfileViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val upcoming = state.attendances?.upcoming.orEmpty()
    val past = state.attendances?.past.orEmpty()
    val list = if (tab == 0) upcoming else past

    PullToRefreshBox(isRefreshing = state.isRefreshing, onRefresh = { viewModel.load(refresh = true) }, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Box(
                        Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            user.name.firstOrNull()?.uppercase() ?: "?",
                            fontSize = 26.sp, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Column(Modifier.padding(start = 16.dp)) {
                        Text(user.name.ifBlank { "Usuario" }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(user.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                TabRow(selectedTabIndex = tab, modifier = Modifier.widthIn(max = 720.dp)) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Próximos (${upcoming.size})") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Pasados (${past.size})") })
                }
            }
            when {
                state.isLoading -> item { CircularProgressIndicator(Modifier.padding(24.dp)) }
                state.errorMessage != null -> item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                        Text("No pudimos cargar tus inscripciones", fontWeight = FontWeight.Bold)
                        Text(state.errorMessage, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = { viewModel.load() }, modifier = Modifier.padding(top = 8.dp)) { Text("Reintentar") }
                    }
                }
                list.isEmpty() -> item {
                    Box(Modifier.heightIn(min = 200.dp, max = 320.dp)) {
                        EmptyState(
                            title = if (tab == 0) "Sin inscripciones próximas" else "Sin eventos pasados",
                            message = if (tab == 0) "Inscríbete desde el detalle de un evento." else "Aquí verás los eventos a los que asististe.",
                            icon = Icons.Outlined.EventAvailable,
                        )
                    }
                }
                else -> items(list, key = { "${tab}_${it.id}" }) { event ->
                    EventCard(
                        event = event,
                        onClick = { onEventClick(event.id) },
                        badge = if (tab == 0) "Inscrito" else "Asististe",
                        badgeIsStatus = true,
                        modifier = Modifier.widthIn(max = 720.dp),
                    )
                }
            }
            item {
                OutlinedButton(
                    onClick = viewModel::logout,
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(top = 16.dp).heightIn(min = 48.dp),
                ) { Text("Cerrar sesión") }
            }
        }
    }
}
