package com.segepi.entregafacil.model

enum class StatusSolicitacao(val descricao: String) {
    EmAnalise("Em análise"),
    AguardandoEntrega("Aguardando Entrega"),
    Entregue("Entregue"),
    Recusado("Recusado")
}
