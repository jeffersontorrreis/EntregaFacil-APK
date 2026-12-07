package com.segepi.entregafacil.model

data class RequisicaoListItem(
    val codigo: Long = 0L,
    val totalAprovado: Int = 0,
    val totalDistribuido: Int = 0,
    val nDistribuicoes: Int = 0
) {
    val itensPendentes get() = totalAprovado - totalDistribuido > 0
}
