package com.segepi.entregafacil.repository

import com.segepi.entregafacil.model.EpiCatalogo
import com.segepi.entregafacil.model.SolicitacaoEpi
import com.segepi.entregafacil.model.Usuario
import java.util.Date

interface EpiRepository {
    suspend fun login(login: String, senha: String): Usuario?
    suspend fun getCatalogo(): List<EpiCatalogo>
    suspend fun podeSolicitarEpi(usuarioId: Long, epiId: Long): Boolean
    suspend fun getSolicitacaoAtiva(usuarioId: Long, epiId: Long): SolicitacaoEpi?
    suspend fun criarSolicitacao(usuarioId: Long, epiId: Long): SolicitacaoEpi
    suspend fun cancelarSolicitacao(id: Long)
    suspend fun getMinhasSolicitacoes(usuarioId: Long): List<SolicitacaoEpi>
    suspend fun getSolicitacoesPendentes(): List<SolicitacaoEpi>
    suspend fun getSolicitacao(id: Long): SolicitacaoEpi?
    suspend fun aprovarSolicitacao(id: Long, dataAgendada: Date): SolicitacaoEpi
    suspend fun recusarSolicitacao(id: Long, motivo: String): SolicitacaoEpi
    suspend fun confirmarEntrega(id: Long): SolicitacaoEpi
    suspend fun reagendarEntrega(id: Long, novaData: Date): SolicitacaoEpi
}
