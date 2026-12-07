package com.segepi.entregafacil.model

data class ItemEpi(
    val id: Long = 0L,
    val epi: Epi = Epi(),
    val qtdAprovado: Int = 0,
    val qtdSolicitado: Int = 0,
    var qtdDistribuicao: Int = 0,
    val nItem: Int = 0
) {
    var qtdDistribuido: Int = 0
    fun qtdDisponivel() = qtdAprovado - qtdDistribuido
    fun uniqueId() = "${epi.codigo}$nItem".toLong()
}
