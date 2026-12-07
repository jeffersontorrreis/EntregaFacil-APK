package com.segepi.entregafacil.model

data class Funcionario(
    val matricula: Long = 0L,
    val nome: String = "",
    val cargo: String = "",
    val departamento: String = "",
    val temBiometriaFacial: Boolean = false
)
