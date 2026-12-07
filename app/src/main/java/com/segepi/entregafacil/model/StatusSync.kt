package com.segepi.entregafacil.model

enum class StatusSync(val descricao: String) {
    Pendente("Pendente"),
    Sincronizado("Sincronizado"),
    Erro("Erro ao sincronizar")
}
