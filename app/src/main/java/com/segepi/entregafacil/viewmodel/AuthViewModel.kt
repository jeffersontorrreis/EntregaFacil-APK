package com.segepi.entregafacil.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.segepi.entregafacil.auth.SessionManager
import com.segepi.entregafacil.repository.FakeEpiRepository
import com.segepi.entregafacil.repository.EpiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LoginUiState(
    val loading: Boolean = false,
    val sucesso: Boolean = false,
    val erro: String? = null
)

class AuthViewModel(
    private val repository: EpiRepository = FakeEpiRepository
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun login(login: String, senha: String) {
        if (login.isBlank() || senha.isBlank()) {
            _state.value = LoginUiState(erro = "Preencha usuário e senha")
            return
        }
        _state.value = LoginUiState(loading = true)
        viewModelScope.launch {
            runCatching { repository.login(login.trim(), senha) }
                .onSuccess { usuario ->
                    if (usuario != null) {
                        SessionManager.usuarioLogado = usuario
                        _state.value = LoginUiState(sucesso = true)
                    } else {
                        _state.value = LoginUiState(erro = "Usuário ou senha incorretos")
                    }
                }
                .onFailure {
                    _state.value = LoginUiState(erro = "Erro ao fazer login")
                }
        }
    }

    fun logout() {
        SessionManager.usuarioLogado = null
        _state.value = LoginUiState()
    }

    fun limparErro() {
        _state.value = LoginUiState()
    }
}
