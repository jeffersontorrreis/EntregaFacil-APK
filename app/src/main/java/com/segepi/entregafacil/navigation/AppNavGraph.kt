package com.segepi.entregafacil.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.segepi.entregafacil.ui.screens.CatalogoEpisScreen
import com.segepi.entregafacil.ui.screens.EntregasEpiScreen
import com.segepi.entregafacil.ui.screens.GerenciarSolicitacaoScreen
import com.segepi.entregafacil.ui.screens.HomeScreen
import com.segepi.entregafacil.ui.screens.LoginScreen
import com.segepi.entregafacil.ui.screens.MinhasSolicitacoesScreen
import com.segepi.entregafacil.viewmodel.AuthViewModel
import com.segepi.entregafacil.viewmodel.CatalogoViewModel
import com.segepi.entregafacil.viewmodel.EntregasViewModel
import com.segepi.entregafacil.viewmodel.MinhasSolicitacoesViewModel

@Composable
fun AppNavGraph() {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel()
    val cataloViewModel: CatalogoViewModel = viewModel()
    val minhasSolicitacoesViewModel: MinhasSolicitacoesViewModel = viewModel()
    val entregasViewModel: EntregasViewModel = viewModel()

    NavHost(navController = navController, startDestination = AppDestination.Login.route) {

        composable(AppDestination.Login.route) {
            LoginScreen(
                viewModel = authViewModel,
                onLoginSucesso = {
                    navController.navigate(AppDestination.Home.route) {
                        popUpTo(AppDestination.Login.route) { inclusive = true }
                    }
                }
            )
        }

        composable(AppDestination.Home.route) {
            HomeScreen(
                onMinhasSolicitacoes = { navController.navigate(AppDestination.MinhasSolicitacoes.route) },
                onCatalogo = { navController.navigate(AppDestination.CatalogoEpis.route) },
                onEntregas = { navController.navigate(AppDestination.EntregasEpi.route) },
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(AppDestination.Login.route) {
                        popUpTo(AppDestination.Home.route) { inclusive = true }
                    }
                }
            )
        }

        composable(AppDestination.CatalogoEpis.route) {
            CatalogoEpisScreen(
                viewModel = cataloViewModel,
                onVoltar = { navController.popBackStack() }
            )
        }

        composable(AppDestination.MinhasSolicitacoes.route) {
            MinhasSolicitacoesScreen(
                viewModel = minhasSolicitacoesViewModel,
                onVoltar = { navController.popBackStack() }
            )
        }

        composable(AppDestination.EntregasEpi.route) {
            EntregasEpiScreen(
                viewModel = entregasViewModel,
                onSolicitacaoClick = { id ->
                    navController.navigate(AppDestination.GerenciarSolicitacao.createRoute(id))
                },
                onVoltar = { navController.popBackStack() }
            )
        }

        composable(
            route = AppDestination.GerenciarSolicitacao.route,
            arguments = listOf(navArgument("solicitacaoId") { type = NavType.LongType })
        ) { backStackEntry ->
            val solicitacaoId = backStackEntry.arguments?.getLong("solicitacaoId") ?: 0L
            GerenciarSolicitacaoScreen(
                solicitacaoId = solicitacaoId,
                viewModel = entregasViewModel,
                onSucesso = {
                    entregasViewModel.resetarGerenciar()
                    navController.popBackStack()
                },
                onVoltar = { navController.popBackStack() }
            )
        }
    }
}
