package com.segepi.entregafacil.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.segepi.entregafacil.auth.SessionManager
import com.segepi.entregafacil.model.EpiCatalogo
import com.segepi.entregafacil.repository.EpiRepository
import com.segepi.entregafacil.repository.FakeEpiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SolicitarEpiUiState(
    val carregando: Boolean = true,
    val epi: EpiCatalogo? = null,
    val podeSolicitar: Boolean = false,
    val mostrarBloqueio: Boolean = false,
    val enviando: Boolean = false,
    val sucesso: Boolean = false,
    val erro: String? = null
)

class SolicitarEpiViewModel(
    private val repository: EpiRepository = FakeEpiRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SolicitarEpiUiState())
    val state: StateFlow<SolicitarEpiUiState> = _state.asStateFlow()

    fun verificarElegibilidade(epiId: Long) {
        val usuarioId = SessionManager.usuarioLogado?.id ?: return
        _state.value = SolicitarEpiUiState(carregando = true)
        viewModelScope.launch {
            runCatching {
                val catalogo = repository.getCatalogo()
                val epi = catalogo.firstOrNull { it.id == epiId }
                val pode = repository.podeSolicitarEpi(usuarioId, epiId)
                Pair(epi, pode)
            }.onSuccess { (epi, pode) ->
                _state.value = SolicitarEpiUiState(
                    carregando = false,
                    epi = epi,
                    podeSolicitar = pode,
                    mostrarBloqueio = !pode
                )
            }.onFailure {
                _state.value = SolicitarEpiUiState(carregando = false, erro = it.message)
            }
        }
    }

    fun solicitarEpi(epiId: Long) {
        val usuarioId = SessionManager.usuarioLogado?.id ?: return
        _state.value = _state.value.copy(enviando = true)
        viewModelScope.launch {
            runCatching { repository.criarSolicitacao(usuarioId, epiId) }
                .onSuccess { _state.value = _state.value.copy(enviando = false, sucesso = true) }
                .onFailure { _state.value = _state.value.copy(enviando = false, erro = it.message) }
        }
    }

    fun resetar() {
        _state.value = SolicitarEpiUiState()
    }
}
