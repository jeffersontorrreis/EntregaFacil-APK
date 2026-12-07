package com.segepi.entregafacil.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.segepi.entregafacil.model.SolicitacaoEpi
import com.segepi.entregafacil.repository.EpiRepository
import com.segepi.entregafacil.repository.FakeEpiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Date

data class EntregasListUiState(
    val loading: Boolean = false,
    val solicitacoes: List<SolicitacaoEpi> = emptyList(),
    val erro: String? = null
)

data class GerenciarUiState(
    val loading: Boolean = false,
    val solicitacao: SolicitacaoEpi? = null,
    val processando: Boolean = false,
    val sucesso: Boolean = false,
    val erro: String? = null
)

class EntregasViewModel(
    private val repository: EpiRepository = FakeEpiRepository
) : ViewModel() {

    private val _listState = MutableStateFlow(EntregasListUiState())
    val listState: StateFlow<EntregasListUiState> = _listState.asStateFlow()

    private val _gerenciarState = MutableStateFlow(GerenciarUiState())
    val gerenciarState: StateFlow<GerenciarUiState> = _gerenciarState.asStateFlow()

    fun carregarPendentes() {
        _listState.value = EntregasListUiState(loading = true)
        viewModelScope.launch {
            runCatching { repository.getSolicitacoesPendentes() }
                .onSuccess { _listState.value = EntregasListUiState(solicitacoes = it) }
                .onFailure { _listState.value = EntregasListUiState(erro = it.message) }
        }
    }

    fun carregarSolicitacao(id: Long) {
        _gerenciarState.value = GerenciarUiState(loading = true)
        viewModelScope.launch {
            runCatching { repository.getSolicitacao(id) }
                .onSuccess { _gerenciarState.value = GerenciarUiState(solicitacao = it) }
                .onFailure { _gerenciarState.value = GerenciarUiState(erro = it.message) }
        }
    }

    fun aprovar(id: Long, dataAgendada: Date) {
        _gerenciarState.value = _gerenciarState.value.copy(processando = true)
        viewModelScope.launch {
            runCatching { repository.aprovarSolicitacao(id, dataAgendada) }
                .onSuccess { _gerenciarState.value = GerenciarUiState(solicitacao = it, sucesso = true) }
                .onFailure { _gerenciarState.value = _gerenciarState.value.copy(processando = false, erro = it.message) }
        }
    }

    fun recusar(id: Long, motivo: String) {
        _gerenciarState.value = _gerenciarState.value.copy(processando = true)
        viewModelScope.launch {
            runCatching { repository.recusarSolicitacao(id, motivo) }
                .onSuccess { _gerenciarState.value = GerenciarUiState(solicitacao = it, sucesso = true) }
                .onFailure { _gerenciarState.value = _gerenciarState.value.copy(processando = false, erro = it.message) }
        }
    }

    fun confirmarEntrega(id: Long) {
        _gerenciarState.value = _gerenciarState.value.copy(processando = true)
        viewModelScope.launch {
            runCatching { repository.confirmarEntrega(id) }
                .onSuccess { _gerenciarState.value = GerenciarUiState(solicitacao = it, sucesso = true) }
                .onFailure { _gerenciarState.value = _gerenciarState.value.copy(processando = false, erro = it.message) }
        }
    }

    fun reagendar(id: Long, novaData: Date) {
        _gerenciarState.value = _gerenciarState.value.copy(processando = true)
        viewModelScope.launch {
            runCatching { repository.reagendarEntrega(id, novaData) }
                .onSuccess { _gerenciarState.value = GerenciarUiState(solicitacao = it, sucesso = true) }
                .onFailure { _gerenciarState.value = _gerenciarState.value.copy(processando = false, erro = it.message) }
        }
    }

    fun resetarGerenciar() {
        _gerenciarState.value = GerenciarUiState()
    }
}
