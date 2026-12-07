package com.segepi.entregafacil.model

import java.util.Date

data class MovimentacaoEpi(
    val id: Long = 0L,
    val requisicao: Requisicao = Requisicao(),
    val funcionario: Funcionario = Funcionario(),
    val motivo: MotivoDistribuicao = MotivoDistribuicao.Admissao,
    val itens: List<ItemEpi> = emptyList(),
    val dataCriacao: Date = Date()
)
