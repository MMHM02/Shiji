package com.shiji.app.ui.camera

import com.shiji.app.ui.components.feedbackClick

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.shiji.app.ui.components.LoadingState
import com.shiji.app.ui.foodconfirm.EditableFoodItem
import com.shiji.app.ui.foodconfirm.FoodConfirmContent
import com.shiji.app.ui.i18n.t
import java.io.File
import java.time.LocalDate

private enum class CameraStep { PREVIEW, PHOTO_CONFIRM, ANALYZING, RESULT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScreen(
    onBack: () -> Unit = {},
    onSaved: () -> Unit = {},
    selectedDate: LocalDate = LocalDate.now(),
    onNavigateToAiSettings: () -> Unit = {},
    onNavigateToTextRecord: () -> Unit = {},
    viewModel: CameraViewModel = hiltViewModel()
) {
    LaunchedEffect(selectedDate) { viewModel.selectedDate = selectedDate }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var step by remember { mutableStateOf(CameraStep.PREVIEW) }

    // ---- permissions ----
    var hasCameraPermission by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }
    LaunchedEffect(Unit) {
        hasCameraPermission = ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!hasCameraPermission) permissionLauncher.launch(android.Manifest.permission.CAMERA)
    }

    // ---- gallery picker ----
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onPhotoReady(uri)
            step = CameraStep.PHOTO_CONFIRM
        }
    }

    // Navigate back after a successful save.
    LaunchedEffect(uiState.saved) {
        if (uiState.saved) { onSaved(); viewModel.retake() }
    }

    Scaffold { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (step) {
                CameraStep.PREVIEW -> {
                    if (hasCameraPermission) {
                        CameraPreviewContent(
                            onPhotoCaptured = { uri ->
                                viewModel.onPhotoReady(uri)
                                step = CameraStep.PHOTO_CONFIRM
                            },
                            onGalleryClick = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onBack = onBack
                        )
                    } else {
                        PermissionRequestContent(
                            onRequest = { permissionLauncher.launch(android.Manifest.permission.CAMERA) },
                            onGalleryClick = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onBack = onBack
                        )
                    }
                }

                CameraStep.PHOTO_CONFIRM -> PhotoConfirmContent(
                    photoUri = uiState.photoUri,
                    onRetake = { viewModel.retake(); step = CameraStep.PREVIEW },
                    onUse = {
                        step = CameraStep.ANALYZING
                        viewModel.analyze(context)
                    }
                )

                CameraStep.ANALYZING -> {
                    when (val analysis = uiState.analysisState) {
                        is CameraViewModel.AnalysisState.Analyzing,
                        is CameraViewModel.AnalysisState.Idle -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    LoadingState(message = t("AI 正在识别食物...", "AI 正在辨識食物...", "Analyzing your meal...", "AI が食事を解析中...", "Analizando comida...", "Analyse en cours..."))
                                    Spacer(Modifier.height(8.dp))
                                    TextButton(onClick = feedbackClick {
                                        viewModel.cancelAnalysis(); step = CameraStep.PHOTO_CONFIRM
                                    }) { Text(t("取消", "取消", "Cancel", "キャンセル", "Cancelar", "Annuler")) }
                                }
                            }
                        }
                        is CameraViewModel.AnalysisState.Success -> {
                            LaunchedEffect(Unit) { step = CameraStep.RESULT }
                        }
                        is CameraViewModel.AnalysisState.NoFood -> {
                            AnalysisErrorContent(
                                emoji = "🍽️",
                                title = t("没有识别到食物", "沒有辨識到食物", "No Food Detected", "食べ物が検出されませんでした", "No se detectó comida", "Aucun aliment détecté"),
                                body = t("照片中没有检测到食物，请重新拍摄清晰的餐食照片", "照片中沒有偵測到食物，請重新拍攝清晰的餐點照片", "No meal was found in this photo. Please try a clearer angle.", "食事が写っていないようです。明るくはっきり撮影してください。", "No hay comida visible. Intenta otra foto más clara.", "Aucun plat reconnu. Prenez une photo plus nette."),
                                primaryLabel = t("重新拍摄", "重新拍攝", "Retake Photo", "撮り直す", "Repetir foto", "Reprendre"),
                                onPrimary = { viewModel.retake(); step = CameraStep.PREVIEW },
                                secondaryLabel = t("改用文字记录", "改用文字紀錄", "Enter as Text", "テキスト入力へ", "Escribir texto", "Saisir en texte"),
                                onSecondary = onNavigateToTextRecord
                            )
                        }
                        is CameraViewModel.AnalysisState.Failed -> {
                            if (analysis.visionMissing) {
                                AnalysisErrorContent(
                                    emoji = "👁️",
                                    title = t("未配置视觉模型", "未設定視覺模型", "No Vision Model Configured", "画像認識モデルが未設定", "Sin modelo visual", "Aucun modèle vision"),
                                    body = t("拍照识食需要视觉模型（如 GLM-4V / Qwen-VL / GPT-4o）。你也可以改用文字描述记录。", "拍照辨識需要視覺模型（如 GLM-4V / Qwen-VL / GPT-4o）。您也可改用文字描述紀錄。", "Scanning meals requires a vision-capable model (e.g., GPT-4o / Qwen-VL / GLM-4V), or log via text.", "写真記録には画像対応モデル（GPT-4o / Qwen-VL 等）が必要です。テキスト入力も利用できます。", "Escanear platos requiere un modelo visual (GPT-4o, Qwen-VL, GLM-4V) o usa texto.", "L'analyse photo requiert un modèle vision (GPT-4o, Qwen-VL, GLM-4V) ou la saisie texte."),
                                    primaryLabel = t("去配置视觉模型", "去設定視覺模型", "Configure Vision Model", "モデルを設定する", "Configurar modelo", "Configurer l'IA"),
                                    onPrimary = onNavigateToAiSettings,
                                    secondaryLabel = t("改用文字记录", "改用文字紀錄", "Enter as Text", "テキスト入力へ", "Escribir texto", "Saisir en texte"),
                                    onSecondary = onNavigateToTextRecord
                                )
                            } else {
                                AnalysisErrorContent(
                                    emoji = "⚠️",
                                    title = t("分析失败", "分析失敗", "Analysis Failed", "解析に失敗しました", "Error de análisis", "Échec de l'analyse"),
                                    body = analysis.message,
                                    primaryLabel = t("重试", "重試", "Retry", "再試行", "Reintentar", "Réessayer"),
                                    onPrimary = { viewModel.analyze(context) },
                                    secondaryLabel = t("重新拍摄", "重新拍攝", "Retake Photo", "撮り直す", "Repetir foto", "Reprendre"),
                                    onSecondary = { viewModel.retake(); step = CameraStep.PREVIEW }
                                )
                            }
                        }
                    }
                }

                CameraStep.RESULT -> ResultConfirmContent(
                    uiState = uiState,
                    onSetMealType = viewModel::setMealType,
                    onUpdateItem = viewModel::updateItem,
                    onRemoveItem = viewModel::removeItem,
                    onAddToLibrary = { viewModel.addToLibrary(it) },
                    libraryStatus = viewModel.libraryAdded.collectAsStateWithLifecycle().value,
                    onRetake = { viewModel.retake(); step = CameraStep.PREVIEW },
                    onSave = { viewModel.save(context) }
                )
            }
        }
    }
}

// ==================== camera preview ====================

@Composable
private fun CameraPreviewContent(
    onPhotoCaptured: (Uri) -> Unit,
    onGalleryClick: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val imageCapture = remember { mutableStateOf<ImageCapture?>(null) }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val capture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()
                    try {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture
                        )
                        imageCapture.value = capture
                    } catch (_: Exception) { /* camera unavailable — gallery still works */ }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        // top bar
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = feedbackClick(onBack)) { Icon(Icons.Filled.Close, t("返回", "返回", "Back", "戻る", "Volver", "Retour"), tint = Color.White) }
            Spacer(Modifier.weight(1f))
            Text(t("拍照识食", "拍照辨識", "Scan Meal", "写真で記録", "Escanear plato", "Scanner un repas"), color = Color.White, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.size(48.dp))
        }

        // bottom controls
        Row(
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 36.dp),
            horizontalArrangement = Arrangement.spacedBy(48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = feedbackClick(onGalleryClick), modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.PhotoLibrary, t("相册", "相簿", "Gallery", "アルバム", "Galería", "Galerie"), tint = Color.White, modifier = Modifier.size(30.dp))
            }
            // capture button
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = feedbackClick {
                        val capture = imageCapture.value ?: return@feedbackClick
                        val photoFile = File(
                            context.cacheDir, "capture_${System.currentTimeMillis()}.jpg"
                        )
                        val output = ImageCapture.OutputFileOptions.Builder(photoFile).build()
                        capture.takePicture(
                            output, ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(results: ImageCapture.OutputFileResults) {
                                    onPhotoCaptured(Uri.fromFile(photoFile))
                                }
                                override fun onError(exception: ImageCaptureException) { /* keep preview */ }
                            }
                        )
                    },
                    modifier = Modifier.size(64.dp).clip(CircleShape).background(Color.White)
                ) {}
            }
            Spacer(Modifier.size(48.dp)) // keeps the shutter centered
        }
    }
}

@Composable
private fun PermissionRequestContent(
    onRequest: () -> Unit,
    onGalleryClick: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("📷", style = MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(16.dp))
        Text(t("需要相机权限", "需要相機權限", "Camera Access Needed", "カメラ権限が必要です", "Se necesita permiso de cámara", "Accès caméra requis"),
            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(
            t(
                "拍摄食物照片后，AI 将自动识别并估算营养。照片仅保存在本机。",
                "拍攝食物照片後，AI 將自動辨識並估算營養。照片僅儲存在本機。",
                "Take a meal photo for AI macro estimation. Photos stay on your device.",
                "食事の写真を撮影すると AI が栄養を推定します。写真は端末内にのみ保存されます。",
                "Toma una foto para estimar nutrientes con IA. Las fotos se guardan solo localmente.",
                "Prenez votre plat en photo pour l'analyse IA. Les photos restent en local."
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = feedbackClick(onRequest), shape = RoundedCornerShape(26.dp)) {
            Text(t("授权相机", "授權相機", "Allow Camera", "カメラを許可", "Permitir cámara", "Autoriser la caméra"))
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = feedbackClick(onGalleryClick), shape = RoundedCornerShape(26.dp)) {
            Text(t("从相册选择", "從相簿選擇", "Choose from Album", "アルバムから選択", "Elegir de galería", "Choisir dans l'album"))
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = feedbackClick(onBack)) {
            Text(t("返回", "返回", "Back", "戻る", "Volver", "Retour"))
        }
    }
}

@Composable
private fun PhotoConfirmContent(
    photoUri: Uri?,
    onRetake: () -> Unit,
    onUse: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxWidth().weight(1f).background(Color.Black)) {
            AsyncImage(
                model = photoUri,
                contentDescription = t("拍摄的食物照片", "拍攝的食物照片", "Captured meal photo", "撮影した食事の写真", "Foto de comida", "Photo du repas"),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = feedbackClick(onRetake),
                modifier = Modifier.weight(1f).height(52.dp),
                shape = RoundedCornerShape(26.dp)
            ) { Text(t("重拍", "重拍", "Retake", "撮り直す", "Repetir", "Reprendre")) }
            Button(
                onClick = feedbackClick(onUse),
                modifier = Modifier.weight(1f).height(52.dp),
                shape = RoundedCornerShape(26.dp)
            ) { Text(t("使用照片", "使用照片", "Use Photo", "この写真を使う", "Usar foto", "Utiliser")) }
        }
    }
}

@Composable
private fun AnalysisErrorContent(
    emoji: String,
    title: String,
    body: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String,
    onSecondary: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(emoji, style = MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        Button(onClick = feedbackClick(onPrimary), shape = RoundedCornerShape(26.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)) { Text(primaryLabel) }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = feedbackClick(onSecondary), shape = RoundedCornerShape(26.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)) { Text(secondaryLabel) }
    }
}

// ==================== result confirmation ====================

@Composable
private fun ResultConfirmContent(
    uiState: CameraViewModel.CameraUiState,
    onSetMealType: (String) -> Unit,
    onUpdateItem: (String, (EditableFoodItem) -> EditableFoodItem) -> Unit,
    onRemoveItem: (String) -> Unit,
    onAddToLibrary: (EditableFoodItem) -> Unit,
    libraryStatus: Map<String, Boolean>,
    onRetake: () -> Unit,
    onSave: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(model = uiState.photoUri, contentDescription = null,
                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(t("确认识别结果", "確認辨識結果", "Review Results", "認識結果を確認", "Confirmar análisis", "Vérifier l'analyse"),
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text("${t("识别自", "辨識自", "Analyzed by", "モデル:", "Analizado por", "Analysé par")} ${(uiState.analysisState as? CameraViewModel.AnalysisState.Success)?.modelLabel ?: "AI"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        FoodConfirmContent(
            items = uiState.items,
            selectedMealType = uiState.selectedMealType,
            onSetMealType = onSetMealType,
            onUpdateItem = onUpdateItem,
            onRemoveItem = onRemoveItem,
            onAddToLibrary = onAddToLibrary,
            onCancel = onRetake,
            onSave = onSave,
            cancelLabel = t("重拍", "重拍", "Retake", "撮り直す", "Repetir", "Reprendre"),
            libraryStatus = libraryStatus
        )
    }
}
