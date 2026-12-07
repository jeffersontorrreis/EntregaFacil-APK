package com.segepi.entregafacil.navigation

sealed class AppDestination(val route: String) {
    data object Login : AppDestination("login")
    data object Home : AppDestination("home")
    data object CatalogoEpis : AppDestination("catalogo_epis")
    data object MinhasSolicitacoes : AppDestination("minhas_solicitacoes")
    data object EntregasEpi : AppDestination("entregas_epi")

    data object SolicitarEpi : AppDestination("solicitar_epi/{epiId}") {
        fun createRoute(epiId: Long) = "solicitar_epi/$epiId"
    }

    data object GerenciarSolicitacao : AppDestination("gerenciar_solicitacao/{solicitacaoId}") {
        fun createRoute(solicitacaoId: Long) = "gerenciar_solicitacao/$solicitacaoId"
    }
}
