package com.segepi.entregafacil.ui.screens.facial

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.segepi.entregafacil.facial.BrightnessLevel
import com.segepi.entregafacil.facial.FaceEmbeddingProcessor
import com.segepi.entregafacil.facial.FacialService
import com.segepi.entregafacil.facial.FacialServiceImpl
import com.segepi.entregafacil.facial.toBitmapCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

private const val SIMILARITY_THRESHOLD = 0.8f
private const val AUTO_CAPTURE_FRAMES = 8

enum class FacialModo { CADASTRAR, VALIDAR }

@Composable
fun CameraFacialDialog(
    modo: FacialModo,
    matricula: Long,
    onSucesso: () -> Unit,
    onFechar: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var guidanceMsg by remember { mutableStateOf("Posicione o rosto no oval") }
    var faceReady by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf("") }
    var statusIsError by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var sucesso by remember { mutableStateOf(false) }
    var isFrontCamera by remember { mutableStateOf(true) }

    var latestBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var readyFrameCount by remember { mutableIntStateOf(0) }
    var isProcessing by remember { mutableStateOf(false) }

    var permissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    // true = mostrar dialog explicativo antes de pedir de novo (negou 1x)
    var showRationale by remember { mutableStateOf(false) }
    // true = negou permanentemente (não pode mais pedir pelo launcher)
    var permissionPermanentlyDenied by remember { mutableStateOf(false) }

    val processor = remember { FaceEmbeddingProcessor(context) }
    val facialService: FacialService = remember { FacialServiceImpl(context) }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    // LifecycleCameraController — a API Compose-nativa do CameraX
    val cameraController = remember {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(LifecycleCameraController.IMAGE_ANALYSIS)
            setImageAnalysisAnalyzer(cameraExecutor) { imageProxy ->
                latestBitmap = imageProxy.toBitmapCompat()
                imageProxy.close()
            }
            imageAnalysisBackpressureStrategy = ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
            cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
        }
    }

    LaunchedEffect(lifecycleOwner) {
        cameraController.bindToLifecycle(lifecycleOwner)
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraController.unbind()
            cameraExecutor.shutdown()
            processor.close()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionGranted = true
        } else {
            val activity = context as? Activity
            val canAskAgain = activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
            if (canAskAgain) {
                showRationale = true
            } else {
                permissionPermanentlyDenied = true
            }
        }
    }

    // Solicita a permissão automaticamente ao abrir (igual ao STME)
    LaunchedEffect(Unit) {
        if (!permissionGranted) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Dialog de rationale: explica por que precisa e oferece tentar de novo
    if (showRationale) {
        AlertDialog(
            onDismissRequest = { showRationale = false; onFechar() },
            title = { Text("Permissão de câmera") },
            text = { Text("A câmera é necessária para a autenticação facial. Sem ela não é possível confirmar a identidade do funcionário.") },
            confirmButton = {
                TextButton(onClick = {
                    showRationale = false
                    permissionLauncher.launch(Manifest.permission.CAMERA)
                }) { Text("Permitir") }
            },
            dismissButton = {
                TextButton(onClick = { showRationale = false; onFechar() }) { Text("Cancelar") }
            }
        )
    }

    // Loop de guidance + auto-captura após AUTO_CAPTURE_FRAMES frames prontos
    LaunchedEffect(permissionGranted, sucesso) {
        if (!permissionGranted || sucesso) return@LaunchedEffect
        while (isActive) {
            delay(200)
            val bitmap = latestBitmap ?: continue
            if (isProcessing) continue
            try {
                val guidance = withContext(Dispatchers.IO) { processor.analyzeForGuidance(bitmap) }
                guidanceMsg = when {
                    guidance.brightnessLevel == BrightnessLevel.TOO_DARK  -> "Ambiente muito escuro"
                    guidance.brightnessLevel == BrightnessLevel.TOO_BRIGHT -> "Ambiente muito claro"
                    !guidance.faceDetected   -> "Posicione o rosto no oval"
                    guidance.tooClose        -> "Afaste o rosto da câmera"
                    !guidance.isProperSize   -> "Aproxime o rosto da câmera"
                    guidance.verticalOffset < -0.15f -> "Mova o rosto para baixo"
                    guidance.verticalOffset >  0.15f -> "Mova o rosto para cima"
                    !guidance.isCentered     -> "Centralize o rosto"
                    else                     -> "Mantenha firme..."
                }
                faceReady = guidance.isReady

                if (guidance.isReady && !isProcessing) {
                    readyFrameCount++
                    if (readyFrameCount >= AUTO_CAPTURE_FRAMES) {
                        readyFrameCount = 0
                        isProcessing = true
                        loading = true
                        scope.launch(Dispatchers.IO) {
                            processarCaptura(
                                bitmap = bitmap,
                                modo = modo,
                                matricula = matricula,
                                processor = processor,
                                facialService = facialService,
                                onErro = { msg ->
                                    withContext(Dispatchers.Main) {
                                        statusMsg = msg
                                        statusIsError = true
                                        loading = false
                                        isProcessing = false
                                    }
                                },
                                onSucessoCaptura = {
                                    withContext(Dispatchers.Main) {
                                        sucesso = true
                                        loading = false
                                        isProcessing = false
                                    }
                                    delay(2000)
                                    withContext(Dispatchers.Main) { onSucesso() }
                                }
                            )
                        }
                    }
                } else {
                    if (statusIsError) { statusIsError = false; statusMsg = "" }
                    readyFrameCount = 0
                }
            } catch (_: Exception) {}
        }
    }

    Dialog(
        onDismissRequest = onFechar,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {

            if (!permissionGranted) {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (permissionPermanentlyDenied) {
                        Text(
                            text = "Permissão de câmera negada permanentemente. Acesse Configurações > Aplicativos > EntregaFácil > Permissões para habilitar.",
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(onClick = onFechar) { Text("Fechar") }
                    } else {
                        // Aguardando o dialog do SO aparecer (LaunchedEffect já disparou)
                        CircularProgressIndicator(color = Color.White)
                    }
                }
            } else {
                // ── Preview da câmera via PreviewView ligada ao LifecycleCameraController ──
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            controller = cameraController
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // ── Overlay oval desenhado com Canvas Compose (sem AndroidView) ──
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()

                            // Fundo semi-transparente
                            drawRect(Color.Black.copy(alpha = 0.55f))

                            // Oval "transparente" recortado no fundo
                            val ovalW = size.width * 0.72f
                            val ovalH = ovalW * 1.35f
                            val left = (size.width - ovalW) / 2f
                            val top = (size.height - ovalH) / 2f
                            drawOval(
                                color = Color.Transparent,
                                topLeft = Offset(left, top),
                                size = Size(ovalW, ovalH),
                                blendMode = BlendMode.Clear
                            )

                            // Borda do oval: branca em espera, verde quando rosto ok
                            drawOval(
                                color = if (faceReady) Color.Green else Color.White,
                                topLeft = Offset(left, top),
                                size = Size(ovalW, ovalH),
                                style = Stroke(width = 4.dp.toPx())
                            )
                        }
                )

                // ── Barra superior: voltar + título + trocar câmera ──
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, start = 8.dp, end = 8.dp)
                        .align(Alignment.TopStart)
                ) {
                    IconButton(onClick = onFechar, modifier = Modifier.align(Alignment.CenterStart)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Fechar", tint = Color.White)
                    }
                    Text(
                        text = if (modo == FacialModo.CADASTRAR) "Cadastrar Facial" else "Validar Facial",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    IconButton(
                        onClick = {
                            isFrontCamera = !isFrontCamera
                            cameraController.cameraSelector = if (isFrontCamera)
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            else
                                CameraSelector.DEFAULT_BACK_CAMERA
                        },
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        Icon(Icons.Default.Cameraswitch, contentDescription = "Trocar câmera", tint = Color.White)
                    }
                }

                // ── Área inferior: sucesso ou guidance/loading ──
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = 56.dp, start = 32.dp, end = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (sucesso) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color.Green,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (modo == FacialModo.CADASTRAR) "Facial cadastrado!" else "Identidade validada!",
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.titleMedium
                        )
                    } else {
                        if (loading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(32.dp))
                            Spacer(Modifier.height(8.dp))
                        }
                        Text(
                            text = if (statusIsError) statusMsg else guidanceMsg,
                            color = if (statusIsError) Color.Red else Color.White,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

private suspend fun processarCaptura(
    bitmap: Bitmap,
    modo: FacialModo,
    matricula: Long,
    processor: FaceEmbeddingProcessor,
    facialService: FacialService,
    onErro: suspend (String) -> Unit,
    onSucessoCaptura: suspend () -> Unit
) {
    if (!processor.isModelLoaded) {
        onErro("Modelo facial não encontrado nos assets")
        return
    }
    val embedding = processor.detectAndEmbed(bitmap)
    if (embedding == null) {
        onErro("Rosto não detectado. Tente novamente.")
        return
    }
    when (modo) {
        FacialModo.CADASTRAR -> {
            facialService.salvarFacial(matricula, processor.toBase64(embedding))
            onSucessoCaptura()
        }
        FacialModo.VALIDAR -> {
            val stored = facialService.getFacial(matricula)
            if (stored == null) {
                onErro("Nenhum cadastro facial encontrado.")
                return
            }
            val similarity = processor.cosineSimilarity(embedding, processor.fromBase64(stored))
            if (similarity >= SIMILARITY_THRESHOLD) {
                onSucessoCaptura()
            } else {
                onErro("Facial não reconhecido (${(similarity * 100).toInt()}%). Tente novamente.")
            }
        }
    }
}
