package com.segepi.entregafacil.model

enum class MotivoDistribuicao(val id: Int, val descricao: String) {
    Admissao(1, "Admissão"),
    Reposicao(2, "Reposição"),
    EntregaInicial(3, "Entrega Inicial"),
    Demissao(4, "Demissão"),
    ExtravioPerda(5, "Extravio / Perda");

    companion object {
        fun fromId(id: Int) = entries.firstOrNull { it.id == id } ?: Admissao
    }
}
