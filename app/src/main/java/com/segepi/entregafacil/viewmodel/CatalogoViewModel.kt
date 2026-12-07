package com.segepi.entregafacil.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.segepi.entregafacil.auth.SessionManager
import com.segepi.entregafacil.model.EpiCatalogo
import com.segepi.entregafacil.model.StatusSolicitacao
import com.segepi.entregafacil.repository.EpiRepository
import com.segepi.entregafacil.repository.FakeEpiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CatalogoUiState(
    val loading: Boolean = false,
    val catalogo: List<EpiCatalogo> = emptyList(),
    val episSolicitados: Set<Long> = emptySet(), // EPIs com solicitação ativa (EmAnalise ou Agendado)
    val erro: String? = null,
    val solicitandoEpiId: Long? = null,
    val bloqueado90Dias: Boolean = false,
    val sucessoEpiNome: String? = null
)

class CatalogoViewModel(
    private val repository: EpiRepository = FakeEpiRepository
) : ViewModel() {

    private val _state = MutableStateFlow(CatalogoUiState())
    val state: StateFlow<CatalogoUiState> = _state.asStateFlow()

    fun carregarCatalogo() {
        val usuarioId = SessionManager.usuarioLogado?.id ?: return
        _state.value = _state.value.copy(loading = true, erro = null)
        viewModelScope.launch {
            runCatching {
                val catalogo = repository.getCatalogo()
                val minhasSols = repository.getMinhasSolicitacoes(usuarioId)
                val episSolicitados = minhasSols
                    .filter { it.status == StatusSolicitacao.EmAnalise || it.status == StatusSolicitacao.AguardandoEntrega }
                    .map { it.epi.id }
                    .toSet()
                Pair(catalogo, episSolicitados)
            }
                .onSuccess { (catalogo, episSolicitados) ->
                    _state.value = _state.value.copy(loading = false, catalogo = catalogo, episSolicitados = episSolicitados)
                }
                .onFailure { _state.value = _state.value.copy(loading = false, erro = it.message) }
        }
    }

    fun solicitarEpi(epi: EpiCatalogo) {
        val usuarioId = SessionManager.usuarioLogado?.id ?: return
        _state.value = _state.value.copy(
            solicitandoEpiId = epi.id,
            bloqueado90Dias = false,
            sucessoEpiNome = null,
            erro = null
        )
        viewModelScope.launch {
            val pode = runCatching { repository.podeSolicitarEpi(usuarioId, epi.id) }.getOrDefault(false)
            if (!pode) {
                _state.value = _state.value.copy(solicitandoEpiId = null, bloqueado90Dias = true)
                return@launch
            }

            runCatching { repository.criarSolicitacao(usuarioId, epi.id) }
                .onSuccess {
                    _state.value = _state.value.copy(
                        solicitandoEpiId = null,
                        sucessoEpiNome = epi.nome,
                        episSolicitados = _state.value.episSolicitados + epi.id
                    )
                }
                .onFailure { _state.value = _state.value.copy(solicitandoEpiId = null, erro = it.message) }
        }
    }

    fun limparFeedback() {
        _state.value = _state.value.copy(
            bloqueado90Dias = false,
            sucessoEpiNome = null,
            erro = null
        )
    }
}
