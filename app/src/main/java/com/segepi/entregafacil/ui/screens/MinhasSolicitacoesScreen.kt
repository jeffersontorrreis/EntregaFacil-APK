package com.segepi.entregafacil.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.segepi.entregafacil.model.SolicitacaoEpi
import com.segepi.entregafacil.model.StatusSolicitacao
import com.segepi.entregafacil.viewmodel.MinhasSolicitacoesViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MinhasSolicitacoesScreen(
    viewModel: MinhasSolicitacoesViewModel,
    onVoltar: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.carregar()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Modal de confirmação de cancelamento
    if (state.confirmandoCancelamentoId != null) {
        AlertDialog(
            onDismissRequest = { viewModel.descartarCancelamento() },
            title = { Text("Cancelar solicitação") },
            text = { Text("Deseja cancelar esta solicitação? O EPI poderá ser solicitado novamente.") },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmarCancelamento() }) {
                    Text("Sim, cancelar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.descartarCancelamento() }) { Text("Não") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Minhas Solicitações") },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.loading || state.cancelando -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                state.solicitacoes.isEmpty() -> Text(
                    text = "Nenhuma solicitação encontrada",
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.solicitacoes) { sol ->
                        SolicitacaoCard(
                            sol = sol,
                            onCancelar = { viewModel.solicitarCancelamento(sol.id) }
                        )
                    }
                }
            }
        }
    }
}

private val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("pt-BR"))

@Composable
private fun SolicitacaoCard(sol: SolicitacaoEpi, onCancelar: () -> Unit) {
    val podeCancel = sol.status == StatusSolicitacao.EmAnalise || sol.status == StatusSolicitacao.AguardandoEntrega

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = sol.epi.nome,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(sol.status)
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Solicitado em ${dateFormat.format(sol.dataSolicitacao)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (sol.status == StatusSolicitacao.AguardandoEntrega && sol.dataAgendada != null) {
                Text(
                    text = "Entrega agendada: ${dateFormat.format(sol.dataAgendada)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }

            if (sol.status == StatusSolicitacao.Recusado && sol.motivoRecusa != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Motivo: ${sol.motivoRecusa}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (podeCancel) {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onCancelar,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(
                        text = "Cancelar solicitação",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusChip(status: StatusSolicitacao) {
    val (label, containerColor) = when (status) {
        StatusSolicitacao.EmAnalise -> status.descricao to MaterialTheme.colorScheme.surfaceVariant
        StatusSolicitacao.AguardandoEntrega  -> status.descricao to MaterialTheme.colorScheme.primaryContainer
        StatusSolicitacao.Entregue  -> status.descricao to MaterialTheme.colorScheme.tertiaryContainer
        StatusSolicitacao.Recusado  -> status.descricao to MaterialTheme.colorScheme.errorContainer
    }
    SuggestionChip(
        onClick = {},
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        colors = SuggestionChipDefaults.suggestionChipColors(containerColor = containerColor)
    )
}
