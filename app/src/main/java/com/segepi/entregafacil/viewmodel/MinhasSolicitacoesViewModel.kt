package com.segepi.entregafacil.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.segepi.entregafacil.auth.SessionManager
import com.segepi.entregafacil.model.SolicitacaoEpi
import com.segepi.entregafacil.repository.EpiRepository
import com.segepi.entregafacil.repository.FakeEpiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MinhasSolicitacoesUiState(
    val loading: Boolean = false,
    val solicitacoes: List<SolicitacaoEpi> = emptyList(),
    val erro: String? = null,
    val confirmandoCancelamentoId: Long? = null,
    val cancelando: Boolean = false
)

class MinhasSolicitacoesViewModel(
    private val repository: EpiRepository = FakeEpiRepository
) : ViewModel() {

    private val _state = MutableStateFlow(MinhasSolicitacoesUiState())
    val state: StateFlow<MinhasSolicitacoesUiState> = _state.asStateFlow()

    fun carregar() {
        val usuarioId = SessionManager.usuarioLogado?.id ?: return
        _state.value = MinhasSolicitacoesUiState(loading = true)
        viewModelScope.launch {
            runCatching { repository.getMinhasSolicitacoes(usuarioId) }
                .onSuccess { _state.value = MinhasSolicitacoesUiState(solicitacoes = it) }
                .onFailure { _state.value = MinhasSolicitacoesUiState(erro = it.message) }
        }
    }

    fun solicitarCancelamento(id: Long) {
        _state.value = _state.value.copy(confirmandoCancelamentoId = id)
    }

    fun descartarCancelamento() {
        _state.value = _state.value.copy(confirmandoCancelamentoId = null)
    }

    fun confirmarCancelamento() {
        val id = _state.value.confirmandoCancelamentoId ?: return
        _state.value = _state.value.copy(confirmandoCancelamentoId = null, cancelando = true)
        viewModelScope.launch {
            runCatching { repository.cancelarSolicitacao(id) }
                .onSuccess {
                    _state.value = _state.value.copy(cancelando = false)
                    carregar()
                }
                .onFailure { _state.value = _state.value.copy(cancelando = false, erro = it.message) }
        }
    }
}
