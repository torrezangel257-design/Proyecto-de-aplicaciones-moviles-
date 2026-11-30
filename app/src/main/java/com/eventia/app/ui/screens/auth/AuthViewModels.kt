package com.eventia.app.ui.screens.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eventia.app.core.common.AppError
import com.eventia.app.core.common.AppResult
import com.eventia.app.domain.model.User
import com.eventia.app.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Estado del formulario de login/registro (RF-11). */
data class AuthFormState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val generalError: String? = null,
    val isLoading: Boolean = false,
    val success: Boolean = false,
)

object AuthValidator {
    const val MIN_PASSWORD = 8
    fun email(v: String): String? = when {
        v.isBlank() -> "Ingresa tu correo"
        !Patterns.EMAIL_ADDRESS.matcher(v.trim()).matches() -> "Correo no válido"
        else -> null
    }
    fun password(v: String): String? = if (v.length < MIN_PASSWORD) "Mínimo $MIN_PASSWORD caracteres" else null
    fun name(v: String): String? = if (v.isBlank()) "Ingresa tu nombre" else null
}

abstract class BaseAuthViewModel : ViewModel() {
    protected val _state = MutableStateFlow(AuthFormState())
    val state: StateFlow<AuthFormState> = _state.asStateFlow()

    fun onEmail(v: String) = _state.update { it.copy(email = v, emailError = null, generalError = null) }
    fun onPassword(v: String) = _state.update { it.copy(password = v, passwordError = null, generalError = null) }
    fun onName(v: String) = _state.update { it.copy(name = v, nameError = null, generalError = null) }

    protected fun execute(block: suspend () -> AppResult<User>) {
        if (_state.value.isLoading) return
        _state.update { it.copy(isLoading = true, generalError = null) }
        viewModelScope.launch {
            when (val r = block()) {
                is AppResult.Success -> _state.update { it.copy(isLoading = false, success = true) }
                is AppResult.Failure -> _state.update { s -> applyError(s.copy(isLoading = false), r.error) }
            }
        }
    }

    /** Muestra los errores del servidor junto al campo correspondiente (400/422). */
    private fun applyError(s: AuthFormState, error: AppError): AuthFormState = when (error) {
        is AppError.Validation -> {
            val f = error.fields
            val mapped = s.copy(
                nameError = f["name"] ?: s.nameError,
                emailError = f["email"] ?: s.emailError,
                passwordError = f["password"] ?: s.passwordError,
            )
            if (f.keys.none { it in setOf("name", "email", "password") }) mapped.copy(generalError = error.message) else mapped
        }
        is AppError.Unauthorized -> s.copy(generalError = "Correo o contraseña incorrectos.")
        is AppError.Conflict -> s.copy(emailError = error.message)
        else -> s.copy(generalError = error.message)
    }
}

@HiltViewModel
class LoginViewModel @Inject constructor(private val auth: AuthRepository) : BaseAuthViewModel() {
    fun submit() {
        val s = _state.value
        val emailErr = AuthValidator.email(s.email)
        val passErr = AuthValidator.password(s.password)
        if (emailErr != null || passErr != null) {
            _state.update { it.copy(emailError = emailErr, passwordError = passErr) }
            return
        }
        execute { auth.login(s.email, s.password) }
    }
}

@HiltViewModel
class RegisterViewModel @Inject constructor(private val auth: AuthRepository) : BaseAuthViewModel() {
    fun submit() {
        val s = _state.value
        val nameErr = AuthValidator.name(s.name)
        val emailErr = AuthValidator.email(s.email)
        val passErr = AuthValidator.password(s.password)
        if (nameErr != null || emailErr != null || passErr != null) {
            _state.update { it.copy(nameError = nameErr, emailError = emailErr, passwordError = passErr) }
            return
        }
        execute { auth.register(s.name, s.email, s.password) }
    }
}
