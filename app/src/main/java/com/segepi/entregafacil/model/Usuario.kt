package com.segepi.entregafacil.model

data class Usuario(
    val id: Long = 0L,
    val login: String = "",
    val senha: String = "",
    val nome: String = "",
    val cargo: String = "",
    val departamento: String = "",
    val grupoSegurancaTrabalho: Boolean = false
)
