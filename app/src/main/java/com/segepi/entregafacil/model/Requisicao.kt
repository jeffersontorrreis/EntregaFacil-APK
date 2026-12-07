package com.segepi.entregafacil.model

data class Requisicao(
    val codigo: Long = 0L,
    val itens: List<ItemEpi> = emptyList()
)
