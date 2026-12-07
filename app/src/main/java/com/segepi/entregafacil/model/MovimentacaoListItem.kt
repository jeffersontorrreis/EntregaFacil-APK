package com.segepi.entregafacil.model

import java.util.Date

data class MovimentacaoListItem(
    val id: Long = 0L,
    val funcionarioNome: String = "",
    val funcionarioCargo: String = "",
    val nItens: Int = 0,
    val requisicaoCodigo: Long = 0L,
    val motivo: MotivoDistribuicao = MotivoDistribuicao.Admissao,
    val dataCriacao: Date = Date()
) {
    fun itensTexto() = "$nItens ${if (nItens == 1) "item" else "itens"}"
}
