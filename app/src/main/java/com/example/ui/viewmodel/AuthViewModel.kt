package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.GymRepository
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
  val isLoading: Boolean = false,
  val isRegisterMode: Boolean = false,
  val errorMessage: String? = null,
)

class AuthViewModel(private val repository: GymRepository) : ViewModel() {

  val currentOwnerId: StateFlow<Long?> =
    repository.currentOwnerId.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = null,
    )

  val themeMode: StateFlow<ThemeMode> =
    repository.themeMode.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = ThemeMode.LIGHT,
    )

  private val _authState = MutableStateFlow(AuthUiState())
  val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

  fun setRegisterMode(register: Boolean) {
    _authState.update { it.copy(isRegisterMode = register, errorMessage = null) }
  }

  fun clearError() {
    _authState.update { it.copy(errorMessage = null) }
  }

  fun login(email: String, password: String) {
    viewModelScope.launch {
      _authState.update { it.copy(isLoading = true, errorMessage = null) }
      val result = repository.loginOwner(email, password)
      _authState.update { state ->
        state.copy(
          isLoading = false,
          errorMessage = result.exceptionOrNull()?.message,
        )
      }
    }
  }

  fun register(fullName: String, email: String, gymName: String, password: String) {
    viewModelScope.launch {
      _authState.update { it.copy(isLoading = true, errorMessage = null) }
      val result = repository.registerOwner(fullName, email, gymName, password)
      _authState.update { state ->
        state.copy(
          isLoading = false,
          errorMessage = result.exceptionOrNull()?.message,
        )
      }
    }
  }

  fun signInDemo() {
    viewModelScope.launch {
      _authState.update { it.copy(isLoading = true, errorMessage = null) }
      try {
        repository.signInDemoGym()
        _authState.update { it.copy(isLoading = false) }
      } catch (e: Exception) {
        _authState.update {
          it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Failed to load demo gym.")
        }
      }
    }
  }

  fun cycleThemeMode() {
    viewModelScope.launch {
      val next =
        when (themeMode.value) {
          ThemeMode.LIGHT -> ThemeMode.DARK
          ThemeMode.DARK -> ThemeMode.LIGHT
          ThemeMode.SYSTEM -> ThemeMode.DARK
        }
      repository.setThemeMode(next)
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { repository.setThemeMode(mode) }
  }

  fun logout() {
    viewModelScope.launch { repository.logout() }
  }

  class Factory(private val repository: GymRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return AuthViewModel(repository) as T
    }
  }
}
