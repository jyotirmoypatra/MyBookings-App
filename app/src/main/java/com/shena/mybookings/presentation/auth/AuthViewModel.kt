package com.shena.mybookings.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shena.mybookings.data.repository.AuthRepository
import com.shena.mybookings.data.repository.UserRepository
import com.shena.mybookings.util.Resource
import com.shena.mybookings.util.Validators
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val confirm: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmError: String? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val success: Boolean = false,
    val resetSent: Boolean = false,
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepo: AuthRepository,
    private val userRepo: UserRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state = _state.asStateFlow()

    fun onEmail(v: String) = _state.update { it.copy(email = v, emailError = null, error = null) }
    fun onPassword(v: String) = _state.update { it.copy(password = v, passwordError = null, error = null) }
    fun onConfirm(v: String) = _state.update { it.copy(confirm = v, confirmError = null, error = null) }

    fun login() {
        val s = _state.value
        val emailErr = Validators.emailError(s.email)
        val passErr = Validators.passwordError(s.password)
        if (emailErr != null || passErr != null) {
            _state.update { it.copy(emailError = emailErr, passwordError = passErr) }
            return
        }
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val r = authRepo.login(s.email, s.password)) {
                is Resource.Success -> _state.update { it.copy(loading = false, success = true) }
                is Resource.Error -> _state.update { it.copy(loading = false, error = r.message) }
                else -> Unit
            }
        }
    }

    fun register() {
        val s = _state.value
        val emailErr = Validators.emailError(s.email)
        val passErr = Validators.passwordError(s.password)
        val confErr = Validators.confirmPasswordError(s.password, s.confirm)
        if (emailErr != null || passErr != null || confErr != null) {
            _state.update { it.copy(emailError = emailErr, passwordError = passErr, confirmError = confErr) }
            return
        }
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val r = authRepo.register(s.email, s.password)) {
                is Resource.Success -> {
                    userRepo.createInitialProfile(s.email)
                    _state.update { it.copy(loading = false, success = true) }
                }
                is Resource.Error -> _state.update { it.copy(loading = false, error = r.message) }
                else -> Unit
            }
        }
    }

    fun sendReset() {
        val s = _state.value
        val emailErr = Validators.emailError(s.email)
        if (emailErr != null) {
            _state.update { it.copy(emailError = emailErr) }
            return
        }
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val r = authRepo.sendPasswordReset(s.email)) {
                is Resource.Success -> _state.update { it.copy(loading = false, resetSent = true) }
                is Resource.Error -> _state.update { it.copy(loading = false, error = r.message) }
                else -> Unit
            }
        }
    }
}
