package com.segepi.entregafacil.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.segepi.entregafacil.facial.FacialServiceImpl
import com.segepi.entregafacil.model.StatusSolicitacao
import com.segepi.entregafacil.ui.screens.facial.CameraFacialDialog
import com.segepi.entregafacil.ui.screens.facial.FacialModo
import com.segepi.entregafacil.viewmodel.EntregasViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AcaoData { Aprovar, Reagendar }

private sealed class EntregaStep {
    object Fechado : EntregaStep()
    object InformarMatricula : EntregaStep()
    data class VerificarFacial(val matricula: Long, val nome: String, val temFacial: Boolean) : EntregaStep()
    data class CadastrarFacial(val matricula: Long, val nome: String) : EntregaStep()
    data class ValidarFacial(val matricula: Long, val nome: String) : EntregaStep()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GerenciarSolicitacaoScreen(
    solicitacaoId: Long,
    viewModel: EntregasViewModel,
    onSucesso: () -> Unit,
    onVoltar: () -> Unit
) {
    val state by viewModel.gerenciarState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showDatePicker by remember { mutableStateOf(false) }
    var acaoData by remember { mutableStateOf<AcaoData?>(null) }
    var showRecusarDialog by remember { mutableStateOf(false) }
    var motivoRecusa by remember { mutableStateOf("") }

    // Multi-step confirmar entrega
    var entregaStep by remember { mutableStateOf<EntregaStep>(EntregaStep.Fechado) }
    var matriculaInput by remember { mutableStateOf("") }
    var matriculaErro by remember { mutableStateOf("") }
    var verificandoMatricula by remember { mutableStateOf(false) }

    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())

    LaunchedEffect(solicitacaoId) {
        viewModel.carregarSolicitacao(solicitacaoId)
    }

    LaunchedEffect(state.sucesso) {
        if (state.sucesso) onSucesso()
    }

    // DatePicker Dialog
    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        when (acaoData) {
                            AcaoData.Aprovar   -> viewModel.aprovar(solicitacaoId, Date(millis))
                            AcaoData.Reagendar -> viewModel.reagendar(solicitacaoId, Date(millis))
                            null -> {}
                        }
                    }
                    showDatePicker = false
                }) { Text("Confirmar") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") } }
        ) { DatePicker(state = datePickerState) }
    }

    // Recusar Dialog
    if (showRecusarDialog) {
        AlertDialog(
            onDismissRequest = { showRecusarDialog = false },
            title = { Text("Recusar Solicitação") },
            text = {
                Column {
                    Text("Informe o motivo da recusa:")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = motivoRecusa,
                        onValueChange = { motivoRecusa = it },
                        label = { Text("Motivo") },
                        singleLine = false,
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.recusar(solicitacaoId, motivoRecusa); showRecusarDialog = false },
                    enabled = motivoRecusa.isNotBlank()
                ) { Text("Recusar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showRecusarDialog = false }) { Text("Cancelar") } }
        )
    }

    // ── Fluxo multi-step: Confirmar Entrega ──

    // Step 1: Informar matrícula
    if (entregaStep is EntregaStep.InformarMatricula) {
        AlertDialog(
            onDismissRequest = { entregaStep = EntregaStep.Fechado; matriculaInput = ""; matriculaErro = "" },
            title = { Text("Confirmar Entrega") },
            text = {
                Column {
                    Text("Informe a matrícula do funcionário que está retirando o EPI:")
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = matriculaInput,
                        onValueChange = { matriculaInput = it; matriculaErro = "" },
                        label = { Text("Matrícula") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = matriculaErro.isNotEmpty(),
                        supportingText = if (matriculaErro.isNotEmpty()) {
                            { Text(matriculaErro, color = MaterialTheme.colorScheme.error) }
                        } else null
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = matriculaInput.isNotBlank() && !verificandoMatricula,
                    onClick = {
                        val matriculaLong = matriculaInput.trim().toLongOrNull()
                        val usuarioSolicitacao = state.solicitacao?.usuario
                        if (matriculaLong == null) {
                            matriculaErro = "Matrícula inválida"
                            return@TextButton
                        }
                        if (usuarioSolicitacao == null || matriculaLong != usuarioSolicitacao.id) {
                            matriculaErro = "Matrícula não corresponde ao funcionário desta solicitação"
                            return@TextButton
                        }
                        verificandoMatricula = true
                        scope.launch {
                            val temFacial = withContext(Dispatchers.IO) {
                                FacialServiceImpl(context).temFacial(matriculaLong)
                            }
                            verificandoMatricula = false
                            entregaStep = EntregaStep.VerificarFacial(
                                matricula = matriculaLong,
                                nome = usuarioSolicitacao.nome,
                                temFacial = temFacial
                            )
                        }
                    }
                ) {
                    if (verificandoMatricula) CircularProgressIndicator(modifier = Modifier.height(16.dp))
                    else Text("Verificar")
                }
            },
            dismissButton = {
                TextButton(onClick = { entregaStep = EntregaStep.Fechado; matriculaInput = ""; matriculaErro = "" }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Step 2: Verificar facial
    val stepVerificar = entregaStep as? EntregaStep.VerificarFacial
    if (stepVerificar != null) {
        AlertDialog(
            onDismissRequest = { entregaStep = EntregaStep.Fechado },
            title = { Text("Autenticação Facial") },
            text = {
                Column {
                    Text("Funcionário: ", style = MaterialTheme.typography.labelMedium)
                    Text(stepVerificar.nome, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    if (stepVerificar.temFacial) {
                        Text("Cadastro facial encontrado. Clique em Validar para confirmar a identidade.")
                    } else {
                        Text("Este funcionário não possui cadastro facial. Deseja cadastrar agora para concluir a entrega?")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    entregaStep = if (stepVerificar.temFacial) {
                        EntregaStep.ValidarFacial(stepVerificar.matricula, stepVerificar.nome)
                    } else {
                        EntregaStep.CadastrarFacial(stepVerificar.matricula, stepVerificar.nome)
                    }
                }) {
                    Text(if (stepVerificar.temFacial) "Validar" else "Cadastrar Facial")
                }
            },
            dismissButton = {
                TextButton(onClick = { entregaStep = EntregaStep.Fechado }) { Text("Cancelar") }
            }
        )
    }

    // Step 3a: Câmera para cadastro
    val stepCadastrar = entregaStep as? EntregaStep.CadastrarFacial
    if (stepCadastrar != null) {
        CameraFacialDialog(
            modo = FacialModo.CADASTRAR,
            matricula = stepCadastrar.matricula,
            onSucesso = {
                // Após cadastro, ir para validação
                entregaStep = EntregaStep.ValidarFacial(stepCadastrar.matricula, stepCadastrar.nome)
            },
            onFechar = { entregaStep = EntregaStep.Fechado }
        )
    }

    // Step 3b: Câmera para validação
    val stepValidar = entregaStep as? EntregaStep.ValidarFacial
    if (stepValidar != null) {
        CameraFacialDialog(
            modo = FacialModo.VALIDAR,
            matricula = stepValidar.matricula,
            onSucesso = {
                entregaStep = EntregaStep.Fechado
                viewModel.confirmarEntrega(solicitacaoId)
            },
            onFechar = { entregaStep = EntregaStep.Fechado }
        )
    }

    // ── Scaffold principal ──
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gerenciar Solicitação") },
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
                state.loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                state.solicitacao == null -> Text(
                    text = "Solicitação não encontrada",
                    modifier = Modifier.align(Alignment.Center)
                )
                else -> {
                    val sol = state.solicitacao!!
                    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("pt-BR"))

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    InfoRow("Funcionário", sol.usuario.nome)
                                    InfoRow("Cargo", sol.usuario.cargo)
                                    InfoRow("Departamento", sol.usuario.departamento)
                                    InfoRow("EPI Solicitado", sol.epi.nome)
                                    InfoRow("Solicitado em", dateFormat.format(sol.dataSolicitacao))
                                    if (sol.dataAgendada != null) {
                                        InfoRow("Data agendada", dateFormat.format(sol.dataAgendada))
                                    }
                                    if (sol.motivoRecusa != null) {
                                        InfoRow("Motivo recusa", sol.motivoRecusa)
                                    }
                                }
                            }
                        }

                        if (state.processando) {
                            item {
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                        } else {
                            when (sol.status) {
                                StatusSolicitacao.EmAnalise -> {
                                    item {
                                        Button(
                                            onClick = { acaoData = AcaoData.Aprovar; showDatePicker = true },
                                            modifier = Modifier.fillMaxWidth().height(50.dp)
                                        ) { Text("Aprovar e Agendar Data") }
                                    }
                                    item {
                                        OutlinedButton(
                                            onClick = { showRecusarDialog = true },
                                            modifier = Modifier.fillMaxWidth().height(50.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                        ) { Text("Recusar Solicitação") }
                                    }
                                }
                                StatusSolicitacao.AguardandoEntrega -> {
                                    item {
                                        Button(
                                            onClick = {
                                                matriculaInput = ""
                                                matriculaErro = ""
                                                entregaStep = EntregaStep.InformarMatricula
                                            },
                                            modifier = Modifier.fillMaxWidth().height(50.dp)
                                        ) { Text("Confirmar Entrega") }
                                    }
                                    item {
                                        OutlinedButton(
                                            onClick = { acaoData = AcaoData.Reagendar; showDatePicker = true },
                                            modifier = Modifier.fillMaxWidth().height(50.dp)
                                        ) { Text("Reagendar Data") }
                                    }
                                }
                                else -> {}
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 2.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
}
