package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.ProjectDocument
import com.example.ui.components.ProjectSelectorDropdown
import com.example.ui.theme.LocalWadeColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CameraTabScreen(
    projects: List<ProjectDocument>,
    currentLaserMeters: Double = 0.0,
    onSnipeLaser: () -> Double = { 0.0 },
    onSavePhotoToProject: (projectId: String, base64Jpeg: String, caption: String) -> Unit,
    onTransferPhotoWallToBoq: ((length: Double, height: Double, label: String) -> Unit)? = null,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val wade = LocalWadeColors.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) onShowMessage("صلاحية الكاميرا مطلوبة لتوثيق صور الموقع")
    }

    var selectedProjectId by remember {
        mutableStateOf(projects.firstOrNull()?.id)
    }
    LaunchedEffect(projects) {
        if (selectedProjectId == null || projects.none { it.id == selectedProjectId }) {
            selectedProjectId = projects.firstOrNull()?.id
        }
    }
    val selectedProjectName = projects.firstOrNull { it.id == selectedProjectId }?.name ?: ""

    var cameraHandle by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var flashOn by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }
    var editorBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Zero-permission Photo Picker to annotate existing site photos from gallery!
    val galleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
                if (bmp != null) {
                    editorBitmap = bmp
                } else {
                    onShowMessage("تعذر فتح الصورة من المعرض")
                }
            }
        }
    }

    // Re-bind camera whenever permission, lens direction, or previewView changes
    LaunchedEffect(hasCameraPermission, useFrontCamera, previewViewRef) {
        val pv = previewViewRef ?: return@LaunchedEffect
        if (!hasCameraPermission) return@LaunchedEffect
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = pv.surfaceProvider
                }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()
                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                provider.unbindAll()
                val cam = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                cameraHandle = cam
                imageCapture = capture
                if (useFrontCamera) {
                    flashOn = false
                } else {
                    cam.cameraControl.enableTorch(flashOn)
                }
            } catch (_: Exception) {
                onShowMessage("تعذر تشغيل الكاميرا على هذا الجهاز")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    LaunchedEffect(flashOn, cameraHandle) {
        try {
            cameraHandle?.cameraControl?.enableTorch(flashOn && !useFrontCamera)
        } catch (_: Exception) {
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ProjectSelectorDropdown(
            projects = projects,
            selectedProjectId = selectedProjectId,
            onSelectProject = { selectedProjectId = it },
            placeholder = "اختر مشروعاً لحفظ صور القياس فيه...",
            testTag = "camera_project_selector"
        )

        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, wade.glassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (!hasCameraPermission) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = wade.cyberBlue,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "ستوديو القياس فوق الصور",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "التقط صوراً للموقع أو اختر من المعرض، ارسم أسهم القياس فوق الصورة مع الختم الهندسي واحفظها في المشروع.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = wade.cyberBlue),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("request_camera_permission_button")
                    ) {
                        Text("تفعيل الكاميرا")
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("اختيار صورة من المعرض للقياس")
                    }
                }
            } else {
                val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
                DisposableEffect(lifecycleOwner) {
                    onDispose {
                        try {
                            cameraHandle?.cameraControl?.enableTorch(false)
                            cameraProviderFuture.get().unbindAll()
                        } catch (_: Exception) {
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        factory = { ctx ->
                            PreviewView(ctx).apply {
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                                previewViewRef = this
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Top controls: Live badge + Flash + Flip Camera
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (useFrontCamera) {
                                    onShowMessage("الفلاش متاح مع الكاميرا الخلفية")
                                } else {
                                    flashOn = !flashOn
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (flashOn) wade.dataYellow.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.55f)
                                )
                                .testTag("camera_flash_button")
                        ) {
                            Icon(
                                imageVector = if (flashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = "تشغيل أو إطفاء الفلاش",
                                tint = if (flashOn) Color.Black else Color.White
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.Black.copy(alpha = 0.58f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                        ) {
                            Text(
                                text = "كاميرا القياس والتوثيق",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }

                        IconButton(
                            onClick = { useFrontCamera = !useFrontCamera },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .testTag("camera_flip_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.FlipCameraAndroid,
                                contentDescription = "تبديل الكاميرا",
                                tint = Color.White
                            )
                        }
                    }

                    // Bottom bar: Gallery Pick + Shutter
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(bottom = 22.dp, start = 28.dp, end = 28.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Pick from gallery to annotate
                        IconButton(
                            onClick = {
                                galleryPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f))
                                .border(1.5.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                                .testTag("camera_gallery_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = "اختيار صورة من المعرض",
                                tint = Color.White
                            )
                        }

                        // Shutter Button
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(CircleShape)
                                .border(4.dp, Color.White, CircleShape)
                                .background(Color.White.copy(alpha = 0.22f))
                                .clickable(enabled = !isCapturing) {
                                    val cap = imageCapture
                                    if (cap == null) {
                                        onShowMessage("الكاميرا قيد التحضير...")
                                        return@clickable
                                    }
                                    isCapturing = true
                                    cap.takePicture(
                                        ContextCompat.getMainExecutor(context),
                                        object : ImageCapture.OnImageCapturedCallback() {
                                            override fun onCaptureSuccess(image: ImageProxy) {
                                                val rot = image.imageInfo.rotationDegrees
                                                val rawBmp = imageProxyToBitmap(image)
                                                image.close()
                                                isCapturing = false
                                                if (rawBmp != null) {
                                                    val upright = if (rot != 0) {
                                                        val matrix = Matrix().apply { postRotate(rot.toFloat()) }
                                                        Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, matrix, true)
                                                    } else {
                                                        rawBmp
                                                    }
                                                    editorBitmap = upright
                                                } else {
                                                    onShowMessage("تعذر معالجة الصورة")
                                                }
                                            }

                                            override fun onError(exception: ImageCaptureException) {
                                                isCapturing = false
                                                onShowMessage("تعذر التقاط الصورة")
                                            }
                                        }
                                    )
                                }
                                .testTag("camera_shutter_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCapturing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    color = Color.White,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }

                        // Spacer to balance gallery icon
                        Spacer(Modifier.size(52.dp))
                    }
                }
            }
        }
    }

    // Full-screen Photo-Dimension Studio when a photo is captured or picked
    editorBitmap?.let { bmp ->
        PhotoDimensionEditor(
            sourceBitmap = bmp,
            projectName = selectedProjectName,
            currentLaserMeters = currentLaserMeters,
            onSnipeLaser = onSnipeLaser,
            onSaveAnnotated = { b64, finalCaption ->
                val pid = selectedProjectId
                if (pid.isNullOrBlank()) {
                    onShowMessage("يرجى إنشاء مشروع واختياره أولاً من القائمة بالأعلى")
                } else {
                    editorBitmap = null
                    onSavePhotoToProject(pid, b64, finalCaption)
                }
            },
            onTransferWallToBoq = onTransferPhotoWallToBoq?.let { cb ->
                { l, h, lbl ->
                    cb(l, h, lbl)
                    onShowMessage("تم ترحيل أبعاد الجدار من الصورة إلى الذرعة الشاملة")
                }
            },
            onShowMessage = onShowMessage,
            onDismiss = { editorBitmap = null }
        )
    }
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
    val buffer = image.planes.firstOrNull()?.buffer ?: return null
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
}
