package com.segepi.entregafacil.model

import java.util.Date

data class SolicitacaoEpi(
    val id: Long = 0L,
    val usuario: Usuario = Usuario(),
    val epi: EpiCatalogo = EpiCatalogo(),
    val status: StatusSolicitacao = StatusSolicitacao.EmAnalise,
    val dataSolicitacao: Date = Date(),
    val dataAgendada: Date? = null,
    val motivoRecusa: String? = null
)
