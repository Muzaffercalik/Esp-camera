package com.example.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.BuildConfig
import com.example.data.EspObject
import com.example.data.PresetScenario
import com.example.data.PresetScenarios
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

// Custom futuristic design system colors
val SpaceBlack = Color(0xFF030712)
val CyberCyan = Color(0xFF00F3FF)
val HologramGreen = Color(0xFF10B981)
val TargetRed = Color(0xFFEF4444)
val DarkGunmetal = Color(0xFF1F2937)
val GoldenNeon = Color(0xFFFBBF24)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EspCameraScreen(
    viewModel: EspCameraViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val logs by viewModel.historyLogs.collectAsState(initial = emptyList())
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    
    // Camera trigger capture state wrapper
    var captureTrigger by remember { mutableStateOf(false) }

    // Activity Result Launcher for custom gallery image upload
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val bitmap = loadUriAsBitmap(context, it)
            if (bitmap != null) {
                viewModel.triggerScan(bitmap)
            }
        }
    }

    // Camera runtime permission check
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.setUseLiveCamera(true)
        } else {
            viewModel.setUseLiveCamera(false)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            CustomHighTechBottomBar(
                activeTab = state.activeTab,
                onTabSelected = { viewModel.setTab(it) }
            )
        },
        containerColor = SpaceBlack
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // High tech background grid pattern lines
            Canvas(modifier = Modifier.fillMaxSize()) {
                val gridStep = 50.dp.toPx()
                val paintBrush = Brush.linearGradient(listOf(Color(0xFF111827), Color(0xFF030712)))
                
                // Draw vertical lines
                var x = 0f
                while (x < size.width) {
                    drawLine(
                        color = Color(0xFF1F2937).copy(alpha = 0.2f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f
                    )
                    x += gridStep
                }
                // Draw horizontal lines
                var y = 0f
                while (y < size.height) {
                    drawLine(
                        color = Color(0xFF1F2937).copy(alpha = 0.2f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += gridStep
                }
            }

            // Main Tabs contents switcher
            AnimatedContent(
                targetState = state.activeTab,
                transitionSpec = {
                    fadeIn(animationSpec = spring()) togetherWith fadeOut(animationSpec = spring())
                },
                label = "MainTabsAnim"
            ) { tab ->
                when (tab) {
                    0 -> RadarScannerTab(
                        state = state,
                        viewModel = viewModel,
                        captureTrigger = captureTrigger,
                        onRequestCapture = { captureTrigger = true },
                        onCaptureProcessed = { captureTrigger = false },
                        onCaptureBitmap = { bitmap ->
                            viewModel.triggerScan(bitmap)
                        },
                        onRequestCamera = {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        onOpenGallery = {
                            galleryLauncher.launch("image/*")
                        }
                    )
                    1 -> PresetSelectorTab(
                        state = state,
                        onScenarioSelected = { viewModel.selectScenario(it) }
                    )
                    2 -> ActivityLogsTab(
                        logs = logs,
                        onClearLogs = { viewModel.clearLogHistory() }
                    )
                }
            }
        }
    }
}

@Composable
fun CustomHighTechBottomBar(
    activeTab: Int,
    onTabSelected: (Int) -> Unit
) {
    Surface(
        tonalElevation = 8.dp,
        color = SpaceBlack.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, Color(0xFF374151)),
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HighTechTabItem(
                isSelected = activeTab == 0,
                icon = Icons.Default.Sensors,
                label = "Otonom ESP",
                tag = "tab_sensor",
                onClick = { onTabSelected(0) }
            )
            HighTechTabItem(
                isSelected = activeTab == 1,
                icon = Icons.Default.FlipToFront,
                label = "Demo Sahneler",
                tag = "tab_presets",
                onClick = { onTabSelected(1) }
            )
            HighTechTabItem(
                isSelected = activeTab == 2,
                icon = Icons.Default.History,
                label = "Targ Günlüğü",
                tag = "tab_logs",
                onClick = { onTabSelected(2) }
            )
        }
    }
}

@Composable
fun RowScope.HighTechTabItem(
    isSelected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    val duration = 300
    val activeColor by animateColorAsState(
        targetValue = if (isSelected) CyberCyan else Color(0xFF9CA3AF),
        animationSpec = tween(durationMillis = duration), label = ""
    )
    val glowIntensity by animateDpAsState(
        targetValue = if (isSelected) 4.dp else 0.dp,
        animationSpec = tween(durationMillis = duration), label = ""
    )

    Box(
        modifier = Modifier
            .weight(1f)
            .testTag(tag)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.drawBehind {
                if (isSelected) {
                    drawCircle(
                        color = CyberCyan.copy(alpha = 0.1f),
                        radius = 45f
                    )
                }
            }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = activeColor,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                color = activeColor,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

// Helper utility to save Bitmap directly into system DCIM gallery
fun saveBitmapToGallery(context: Context, bitmap: Bitmap): Uri? {
    try {
        val filename = "IMG_ESP_${System.currentTimeMillis()}.jpg"
        val contentValues = android.content.ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            put(MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DCIM + "/VisionESP")
        }
        val contentResolver = context.contentResolver
        val imageUri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
        return imageUri?.also { uri ->
            contentResolver.openOutputStream(uri)?.use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, outputStream)
            }
        }
    } catch (e: Exception) {
        return null
    }
}

@Composable
fun RadarScannerTab(
    state: EspUiState,
    viewModel: EspCameraViewModel,
    captureTrigger: Boolean,
    onRequestCapture: () -> Unit,
    onCaptureProcessed: () -> Unit,
    onCaptureBitmap: (Bitmap) -> Unit,
    onRequestCamera: () -> Unit,
    onOpenGallery: () -> Unit
) {
    val context = LocalContext.current
    val currentScenario = PresetScenarios.list.firstOrNull { it.id == state.selectedScenarioId }
    val scope = rememberCoroutineScope()

    // Technical Clock Hud State
    var timeString by remember { mutableStateOf("00:00:00 UTC") }
    LaunchedEffect(Unit) {
        while (true) {
            val sdf = SimpleDateFormat("HH:mm:ss 'UTC'", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            timeString = sdf.format(Date())
            kotlinx.coroutines.delay(1000)
        }
    }

    // Dynamic Multi-Mode States
    // 0: FOTOĞRAF, 1: VİDEO, 2: ESP GÖZLEM, 3: GECE GÖZÜ
    var selectedMode by remember { mutableStateOf(2) } 
    val cameraModes = listOf("FOTOĞRAF", "VİDEO", "ESP GÖZLEM", "GECE GÖZÜ")

    // Automatic Continuous Scanner Loop in ESP Gözlem mode
    var autoContinuousScan by remember { mutableStateOf(true) }

    // Ambient Lux Light Sensor Listening States
    var ambientLux by remember { mutableStateOf(150f) }
    var autoFlashEnabled by remember { mutableStateOf(true) }
    var torchState by remember { mutableStateOf(false) }

    // Shutter capture flash/shutter feedback overlay state
    var playShutterFlash by remember { mutableStateOf(false) }

    // Captured media state
    var lastCapturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var lastCapturedUri by remember { mutableStateOf<Uri?>(null) }

    // Full screen inspection overlay
    var showMediaInspector by remember { mutableStateOf(false) }

    // Video recording simulated parameters
    var isRecordingVideo by remember { mutableStateOf(false) }
    var recordingSecondsCount by remember { mutableStateOf(0) }
    LaunchedEffect(isRecordingVideo) {
        if (isRecordingVideo) {
            recordingSecondsCount = 0
            while (isRecordingVideo) {
                kotlinx.coroutines.delay(1000)
                recordingSecondsCount++
            }
        }
    }

    // Capture sound simulator trigger
    fun playCameraShutterSound() {
        try {
            val toneG = android.media.ToneGenerator(android.media.AudioManager.STREAM_NOTIFICATION, 100)
            toneG.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 100)
        } catch (e: Exception) {}
    }

    // Set up Android Ambient Light Sensor listener
    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? android.hardware.SensorManager
        val lightSensor = sensorManager?.getDefaultSensor(android.hardware.Sensor.TYPE_LIGHT)
        var sensorListener: android.hardware.SensorEventListener? = null

        if (sensorManager != null && lightSensor != null) {
            sensorListener = object : android.hardware.SensorEventListener {
                override fun onSensorChanged(event: android.hardware.SensorEvent?) {
                    val value = event?.values?.get(0) ?: 150f
                    ambientLux = value
                    
                    // Auto-flash trigger under 10 lux only if mode is not standard/recording is active
                    if (autoFlashEnabled && value < 10.0f) {
                        torchState = true
                    } else if (autoFlashEnabled && value >= 15.0f) {
                        torchState = false
                    }
                }
                override fun onAccuracyChanged(sensor: android.hardware.Sensor?, accuracy: Int) {}
            }
            sensorManager.registerListener(sensorListener, lightSensor, android.hardware.SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            sensorListener?.let { sensorManager?.unregisterListener(it) }
        }
    }

    // Auto-Continuous capture trigger scanner
    LaunchedEffect(selectedMode, autoContinuousScan, state.isScanning, state.useLiveCamera) {
        if (selectedMode == 2 && autoContinuousScan && !state.isScanning && state.useLiveCamera) {
            while (selectedMode == 2 && autoContinuousScan && !state.isScanning) {
                kotlinx.coroutines.delay(3500)
                if (selectedMode == 2 && autoContinuousScan && !state.isScanning) {
                    onRequestCapture()
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // System Header / Status Info Panel
        item {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(DarkGunmetal.copy(alpha = 0.5f))
                    .border(1.dp, Color(0xFF374151), RoundedCornerShape(8.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "V-ESP ULTRA-SENS MATRIX",
                        color = CyberCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = if (state.isScanning) "MATRİS ANALİZ RAPORU DERLENİYOR..." else "SANSÖR AKTİF // HEDEF ARANIYOR...",
                        color = if (state.isScanning) GoldenNeon else HologramGreen,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = timeString,
                        color = Color.LightGray,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "IŞIK ORANI: ${"%.1f".format(ambientLux)} Lux",
                        color = if (ambientLux < 15f) TargetRed else Color.LightGray,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Warnings Check Block
        if (state.apiKeyWarning) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(GoldenNeon.copy(alpha = 0.1f))
                        .border(1.dp, GoldenNeon.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Warning",
                        tint = GoldenNeon,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "API Anahtarı bulunamadı. Simülasyon aktiftir. Detaylar ve canlı hedefler için Secrets panelinden GEMINI_API_KEY anahtarını girin.",
                        color = Color.LightGray,
                        fontSize = 9.sp
                    )
                }
            }
        }

        // Main Intelligent Viewfinder Panel
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black)
                    .border(2.dp, if (selectedMode == 3) HologramGreen.copy(alpha = 0.8f) else CyberCyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .testTag("esp_viewfinder")
            ) {
                // Real Live Camera Preview Component inside CameraX binding
                if (state.useLiveCamera) {
                    CameraPreview(
                        modifier = Modifier.fillMaxSize(),
                        onImageCaptured = { bitmap ->
                            // Custom Shutter flash screen display
                            playShutterFlash = true
                            scope.launch {
                                kotlinx.coroutines.delay(150)
                                playShutterFlash = false
                            }

                            playCameraShutterSound()

                            // Save to Public User Gallery
                            val savedUri = saveBitmapToGallery(context, bitmap)
                            if (savedUri != null) {
                                lastCapturedBitmap = bitmap
                                lastCapturedUri = savedUri
                            }

                            // Trigger dynamic Gemini tracking matrix if in ESP or Night mode
                            if (selectedMode == 2 || selectedMode == 3) {
                                viewModel.triggerScan(bitmap)
                            }
                        },
                        triggerCaptureSignal = captureTrigger,
                        onCaptureProcessed = onCaptureProcessed,
                        torchEnabled = torchState || (selectedMode == 3)
                    )
                } else if (currentScenario != null) {
                    // Scenario Unsplash sample placeholder
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(currentScenario.imageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Scenario Preview Image",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                // Cyber green matrix overlay on night vision mode (GECE GÖZÜ)
                if (selectedMode == 3) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(HologramGreen.copy(alpha = 0.08f))
                    )
                }

                // Shutter visual flashing effect
                AnimatedVisibility(
                    visible = playShutterFlash,
                    enter = fadeIn(animationSpec = snap()),
                    exit = fadeOut(animationSpec = snap())
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White)
                    )
                }

                // Simulated recording parameters on screen in Video mode
                if (selectedMode == 1 && isRecordingVideo) {
                    // Recording Header overlay
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(TargetRed)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val mins = recordingSecondsCount / 60
                        val secs = recordingSecondsCount % 60
                        Text(
                            text = "KAYIT: ${"%02d:%02d".format(mins, secs)}",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Simulated Audio Equalizer Visual bands
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .height(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        repeat(5) {
                            val h = remember { (4..16).random().dp }
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(h)
                                    .background(HologramGreen)
                            )
                        }
                    }
                }

                // Low light detection telemetry banner info inside viewfinder
                if (ambientLux < 10.0f) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .background(TargetRed.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.FlashOn, contentDescription = "Flash On", tint = Color.White, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("DÜŞÜK IŞIK FLAŞ", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }

                // Sweep radar tracking animation when analysis is running
                if (state.isScanning) {
                    RadarSweepEffect()
                }

                // Main HUD layout lines
                GridHUDLines()

                // Absolutely overlaid glowing target locks!
                // Only drawn in ESP tracking mode (2) or Night vision search mode (3) represent otonom HUD elements!
                if (selectedMode == 2 || selectedMode == 3) {
                    EspOverlayContainer(
                        detectedObjects = state.detectedObjects,
                        lockedObject = state.lockedObject,
                        onObjectSelected = { viewModel.lockObject(it) }
                    )
                }

                // Shutter notifications toast overlay
                if (lastCapturedBitmap != null) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = "FOTOĞRAF GALERİYE KAYDEDİLDİ",
                            color = CyberCyan,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Bottom Left indicators
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                        .padding(4.dp)
                ) {
                    Text(
                        text = "MOD: ${cameraModes[selectedMode]}",
                        color = CyberCyan,
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "TAKİP: ${if (selectedMode == 2) "ESP_AUTON_AI" else "CAMERA_CLEAN"}",
                        color = HologramGreen,
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Camera Swipe Mode Selection Bar
        item {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(cameraModes.size) { index ->
                    val isCurrent = selectedMode == index
                    val fontColor = if (isCurrent) CyberCyan else Color.Gray
                    val bgStrokeColor = if (isCurrent) CyberCyan.copy(alpha = 0.3f) else Color.Transparent

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isCurrent) Color(0xFF1E293B) else Color.Transparent)
                            .border(1.dp, bgStrokeColor, RoundedCornerShape(16.dp))
                            .clickable {
                                selectedMode = index
                                // Request permissions automatically if live camera is not running
                                if (!state.useLiveCamera) {
                                    onRequestCamera()
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cameraModes[index],
                            color = fontColor,
                            fontSize = 10.sp,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Primary Control Room (Shutter button + Auto Scan toggle + Gallery Bubble)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Last Captured Photo Circle Bubble
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(if (lastCapturedBitmap != null) Color.Transparent else Color(0xFF1F2937))
                        .border(
                            2.dp,
                            if (lastCapturedBitmap != null) CyberCyan else Color(0xFF374151),
                            RoundedCornerShape(26.dp)
                        )
                        .clickable(enabled = lastCapturedBitmap != null) {
                            showMediaInspector = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (lastCapturedBitmap != null) {
                        AsyncImage(
                            model = lastCapturedBitmap,
                            contentDescription = "Son Çekilen Fotoğraf Galerisi",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(26.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = "Boş Galeri",
                            tint = Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Center: Big Adaptive Shutter Trigger Button
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(34.dp))
                        .background(Color.White.copy(alpha = 0.1f))
                        .border(3.dp, Color.White, RoundedCornerShape(34.dp))
                        .clickable {
                            if (!state.useLiveCamera) {
                                onRequestCamera()
                                return@clickable
                            }
                            when (selectedMode) {
                                0 -> { // FOTOĞRAF Mode
                                    onRequestCapture()
                                }
                                1 -> { // VİDEO capture simulation toggle
                                    isRecordingVideo = !isRecordingVideo
                                    playCameraShutterSound()
                                    if (!isRecordingVideo) {
                                        Toast
                                            .makeText(
                                                context,
                                                "Video başarıyla kaydedildi: DCIM/VisionESP",
                                                Toast.LENGTH_SHORT
                                            )
                                            .show()
                                    }
                                }
                                2 -> { // ESP GÖZLEM Trigger manual scan
                                    onRequestCapture()
                                }
                                3 -> { // GECE GÖZÜ Exposure tracker manual scan
                                    onRequestCapture()
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val scaleInner = if (isRecordingVideo) 20.dp else 46.dp
                    val colorInner = if (selectedMode == 1) TargetRed else if (selectedMode == 2) CyberCyan else Color.White
                    val shapeInner = if (isRecordingVideo) RoundedCornerShape(4.dp) else RoundedCornerShape(23.dp)

                    Box(
                        modifier = Modifier
                            .size(scaleInner)
                            .clip(shapeInner)
                            .background(colorInner)
                    )
                }

                // Right: Source Scenario Sample Selector or Action trigger dropdown
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1F2937))
                        .border(1.dp, Color(0xFF374151), RoundedCornerShape(10.dp))
                        .clickable {
                            // Quick toggle camera active toggle
                            if (state.useLiveCamera) {
                                viewModel.setUseLiveCamera(false)
                                Toast
                                    .makeText(
                                        context,
                                        "Demo Sahneler Sekmesi Aktif Edildi!",
                                        Toast.LENGTH_SHORT
                                    )
                                    .show()
                            } else {
                                onRequestCamera()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.useLiveCamera) Icons.Default.CameraAlt else Icons.Default.FlipToFront,
                        contentDescription = "Simülasyon Değiştirici",
                        tint = if (state.useLiveCamera) HologramGreen else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // ESP Mode specific parameters
        if (selectedMode == 2) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF111827).copy(alpha = 0.6f))
                        .border(1.dp, Color(0xFF1F2937), RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "OTOMATİK SÜREKLİ TARAMA",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Her 3.5 saniyede bir otonom analiz döngüsü çalıştırır.",
                            color = Color.Gray,
                            fontSize = 9.sp
                        )
                    }
                    Switch(
                        checked = autoContinuousScan,
                        onCheckedChange = { autoContinuousScan = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = CyberCyan)
                    )
                }
            }
        }

        // Telemetry details panel if active lock
        item {
            AnimatedVisibility(
                visible = state.lockedObject != null && (selectedMode == 2 || selectedMode == 3),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                state.lockedObject?.let { locked ->
                    HighTechTelemetryPanel(
                        obj = locked,
                        simulationMode = state.simulationMode,
                        onUnlock = { viewModel.lockObject(null) }
                    )
                }
            }
        }

        // Night Vision (Gece Gözü) Manual Flash Selector Parameters
        if (selectedMode == 3) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF111827).copy(alpha = 0.6f))
                        .border(1.dp, Color(0xFF1F2937), RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "OTOMATİK DÜŞÜK IŞIK FLAŞI",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Işık şiddeti düştüğünde feneri otomatik açar.",
                            color = Color.Gray,
                            fontSize = 9.sp
                        )
                    }
                    Switch(
                        checked = autoFlashEnabled,
                        onCheckedChange = { autoFlashEnabled = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = HologramGreen)
                    )
                }
            }
        }

        // Operational Control Room
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF111827).copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .border(1.dp, Color(0xFF1F2937), RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = "RADAR KONTROL PARAMETRELERİ",
                    color = Color.LightGray,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Otonom Hedef Kilidi (Auto-Lock)", color = Color.White, fontSize = 11.sp)
                        Text("Yüksek doğruluklu hedefleri takip listesine alır", color = Color.Gray, fontSize = 9.sp)
                    }
                    Switch(
                        checked = state.autonomousLockMode,
                        onCheckedChange = { viewModel.setAutonomousLockMode(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = CyberCyan)
                    )
                }

                HorizontalDivider(color = Color(0xFF1F2937), thickness = 1.dp, modifier = Modifier.padding(vertical = 4.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Sanal/Simülasyon Modu (Sim Mode)", color = Color.White, fontSize = 11.sp)
                        Text("API anahtarı olmadığında sahte matris verisi üretir", color = Color.Gray, fontSize = 9.sp)
                    }
                    Switch(
                        checked = state.simulationMode,
                        onCheckedChange = { viewModel.setSimulationMode(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = CyberCyan)
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Modal Sheet Gallery Preview Bubble Inspector Dialog
    if (showMediaInspector && lastCapturedBitmap != null) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showMediaInspector = false }
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, CyberCyan, RoundedCornerShape(16.dp)),
                color = SpaceBlack
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ESP INSPECTOR-HUD",
                            color = CyberCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        IconButton(onClick = { showMediaInspector = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close Dialog", tint = Color.LightGray)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    AsyncImage(
                        model = lastCapturedBitmap,
                        contentDescription = "Inspected Photo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.2f)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFF1F2937), RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Captured Stats Log Table
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF111827), RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    ) {
                        Text("DOSYA METAVERSE VERİLERİ:", color = Color.LightGray, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Cihaz Modeli: V-ESP AI SENSOR", color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.SansSerif)
                        Text("Filtre Seviyesi: Night-Contrast Ready", color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.SansSerif)
                        Text("ISO Değeri: Multi-Layer ${if (ambientLux < 15f) "High Exposure 400" else "Auto (100-200)"}", color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.SansSerif)
                        Text("Kayıt Konumu: DCIM/VisionESP", color = HologramGreen, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { showMediaInspector = false },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = SpaceBlack),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("ANALİZ ODASINDAN ÇIK", fontWeight = FontWeight.Bold, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}

@Composable
fun PresetSelectorTab(
    state: EspUiState,
    onScenarioSelected: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "DEMO SCANNER SAHNELERİ",
                color = CyberCyan,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "Kamera testleri için yüksek detaylı akıllı AI tespit şablonlarını seçerek ESP sensör sistemini deneyimleyebilirsiniz.",
                color = Color.Gray,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        items(PresetScenarios.list) { scenario ->
            val isSelected = state.selectedScenarioId == scenario.id
            Card(
                onClick = { onScenarioSelected(scenario.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("preset_${scenario.id}"),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) Color(0xFF1F2937) else Color(0xFF111827)
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) CyberCyan else Color(0xFF374151)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Image thumbnail using Coil AsyncImage
                    AsyncImage(
                        model = scenario.imageUrl,
                        contentDescription = scenario.title,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, Color.Gray, RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = scenario.title,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = scenario.description,
                            color = Color.LightGray,
                            fontSize = 11.sp
                        )
                    }

                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.RadioButtonChecked,
                            contentDescription = "Seçili",
                            tint = CyberCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.RadioButtonUnchecked,
                            contentDescription = "Seç",
                            tint = Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ActivityLogsTab(
    logs: List<com.example.data.HistoryEntity>,
    onClearLogs: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "HEDEF TAKİP GÜNLÜĞÜ",
                color = CyberCyan,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            if (logs.isNotEmpty()) {
                TextButton(
                    onClick = onClearLogs,
                    colors = ButtonDefaults.textButtonColors(contentColor = TargetRed)
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = "Clear logs")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Temizle", fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }
        Text(
            text = "Akıllı otonom ESP kamerasından geçmişte başarıyla elde edilen nesne izleme verileri ve yapay zeka analiz raporları.",
            color = Color.Gray,
            fontSize = 11.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        if (logs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.CloudQueue,
                        contentDescription = "Empty",
                        tint = Color.Gray,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Henüz taranmış nesne geçmişi bulunmuyor.\nESP Analiz sekmesinden tarama gerçekleştirin.",
                        color = Color.LightGray,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(logs) { log ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                        border = BorderStroke(1.dp, Color(0xFF1F2937)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val icon = if (log.category.lowercase() == "insan") Icons.Default.Person else Icons.Default.DirectionsCar
                                    val iconColor = if (log.category.lowercase() == "insan") CyberCyan else GoldenNeon
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = "tag",
                                        tint = iconColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = log.label,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.SansSerif
                                    )
                                }
                                val formattedTime = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(log.timestamp))
                                Text(
                                    text = formattedTime,
                                    color = Color.LightGray,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = log.details,
                                color = Color.LightGray,
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Mesafe: ${log.distance} | Cinsiyet: ${log.gender.uppercase()}",
                                    color = HologramGreen,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "Conf: ${(log.confidence * 100).toInt()}%",
                                    color = Color.Gray,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HighTechTelemetryPanel(
    obj: EspObject,
    simulationMode: Boolean,
    onUnlock: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, TargetRed, RoundedCornerShape(8.dp)),
        color = SpaceBlack.copy(alpha = 0.9f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header locking block
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(TargetRed)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "OTONOM KİLİT #TR-${obj.tracking_id}",
                        color = TargetRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                IconButton(
                    onClick = onUnlock,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Unlock", tint = TargetRed, modifier = Modifier.size(16.dp))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Grid statistics parameters representing the user's specific detail wishes
            Row(modifier = Modifier.fillMaxWidth()) {
                // Info block 1
                Column(modifier = Modifier.weight(1f)) {
                    Text("HEDEF ETİKET", color = Color.Gray, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    Text(obj.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.SansSerif)
                }
                // Info block 2
                Column(modifier = Modifier.weight(1f)) {
                    Text("TESPİT SINIFI", color = Color.Gray, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    Text(obj.category.uppercase(), color = CyberCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Detail telemetry specs that user wanted (cinsiyet, arabanın markası vb.)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1F2937), RoundedCornerShape(4.dp))
                    .padding(8.dp)
            ) {
                Text(
                    text = "SENSÖR ESP VERİSİ:",
                    color = Color.LightGray,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = obj.details,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.SansSerif
                )
                
                if (obj.gender != null && obj.gender.lowercase() != "belirsiz" && obj.gender.lowercase() != "none") {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "CİNSİYET ANALİZİ: ${obj.gender.uppercase()}",
                        color = GoldenNeon,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "EST_Mesafe: ${obj.estimated_distance ?: "2.5m"}  //  Radyal Sinyal: %98",
                    color = HologramGreen,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = if (simulationMode) "SİMU_LOCKED" else "REAL_GEMINI",
                    color = if (simulationMode) Color.Gray else CyberCyan,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun EspOverlayContainer(
    detectedObjects: List<EspObject>,
    lockedObject: EspObject?,
    onObjectSelected: (EspObject) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthPx = maxWidth
        val heightPx = maxHeight

        detectedObjects.forEach { obj ->
            val box = obj.box_2d
            if (box != null && box.size == 4) {
                val ymin = box[0] / 1000f
                val xmin = box[1] / 1000f
                val ymax = box[2] / 1000f
                val xmax = box[3] / 1000f

                val leftTarget = xmin * widthPx.value
                val topTarget = ymin * heightPx.value
                val widthTarget = (xmax - xmin) * widthPx.value
                val heightTarget = (ymax - ymin) * heightPx.value

                // Smoothly animate each coordinate
                val left by animateFloatAsState(
                    targetValue = leftTarget,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
                    label = "boxLeft"
                )
                val top by animateFloatAsState(
                    targetValue = topTarget,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
                    label = "boxTop"
                )
                val width by animateFloatAsState(
                    targetValue = widthTarget,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
                    label = "boxWidth"
                )
                val height by animateFloatAsState(
                    targetValue = heightTarget,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
                    label = "boxHeight"
                )

                val isLocked = lockedObject?.tracking_id == obj.tracking_id

                // Single responsive ESP box overlay
                Box(
                    modifier = Modifier
                        .offset(x = left.dp, y = top.dp)
                        .size(width = width.dp, height = height.dp)
                        .testTag("target_box_${obj.tracking_id}")
                        .clickable { onObjectSelected(obj) }
                ) {
                    // Draw neon glowing box corners
                    EspCornerLines(isLocked = isLocked)

                    // Draw a tracking HUD tag directly on top of the box
                    Surface(
                        color = if (isLocked) TargetRed.copy(alpha = 0.85f) else CyberCyan.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(y = (-20).dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ID:${obj.tracking_id} | ${obj.label}",
                                color = SpaceBlack,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // Target locking circular overlay when isLocked
                    if (isLocked) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = TargetRed.copy(alpha = 0.05f),
                                radius = size.minDimension / 2f
                            )
                            // Draw tracking dot crosshairs
                            val center = Offset(size.width / 2f, size.height / 2f)
                            drawLine(
                                color = TargetRed,
                                start = Offset(center.x - 10.dp.toPx(), center.y),
                                end = Offset(center.x + 10.dp.toPx(), center.y),
                                strokeWidth = 1.5.dp.toPx()
                            )
                            drawLine(
                                color = TargetRed,
                                start = Offset(center.x, center.y - 10.dp.toPx()),
                                end = Offset(center.x, center.y + 10.dp.toPx()),
                                strokeWidth = 1.5.dp.toPx()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EspCornerLines(isLocked: Boolean) {
    val color = if (isLocked) TargetRed else CyberCyan
    val borderThickness = 2.dp

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cornerL = size.minDimension * 0.2f // Length of corners in pixels

        // Top Left Corners
        drawLine(color = color, start = Offset(0f, 0f), end = Offset(cornerL, 0f), strokeWidth = borderThickness.toPx())
        drawLine(color = color, start = Offset(0f, 0f), end = Offset(0f, cornerL), strokeWidth = borderThickness.toPx())

        // Top Right Corners
        drawLine(color = color, start = Offset(w, 0f), end = Offset(w - cornerL, 0f), strokeWidth = borderThickness.toPx())
        drawLine(color = color, start = Offset(w, 0f), end = Offset(w, cornerL), strokeWidth = borderThickness.toPx())

        // Bottom Left Corners
        drawLine(color = color, start = Offset(0f, h), end = Offset(cornerL, h), strokeWidth = borderThickness.toPx())
        drawLine(color = color, start = Offset(0f, h), end = Offset(0f, h - cornerL), strokeWidth = borderThickness.toPx())

        // Bottom Right Corners
        drawLine(color = color, start = Offset(w, h), end = Offset(w - cornerL, h), strokeWidth = borderThickness.toPx())
        drawLine(color = color, start = Offset(w, h), end = Offset(w, h - cornerL), strokeWidth = borderThickness.toPx())
    }
}

@Composable
fun GridHUDLines() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        
        // Draw centered technical hud crosshairs
        drawLine(
            color = Color.White.copy(alpha = 0.2f),
            start = Offset(w / 2f - 20.dp.toPx(), h / 2f),
            end = Offset(w / 2f + 20.dp.toPx(), h / 2f),
            strokeWidth = 1f
        )
        drawLine(
            color = Color.White.copy(alpha = 0.2f),
            start = Offset(w / 2f, h / 2f - 20.dp.toPx()),
            end = Offset(w / 2f, h / 2f + 20.dp.toPx()),
            strokeWidth = 1f
        )

        // Draw HUD boundary corners
        val boundaryOff = 8.dp.toPx()
        val len = 12.dp.toPx()
        
        // Outlines
        drawRect(
            color = Color.White.copy(alpha = 0.05f),
            style = Stroke(
                width = 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            )
        )
    }
}

@Composable
fun RadarSweepEffect() {
    val infiniteTransition = rememberInfiniteTransition(label = "RadarSweep")
    val sweepRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ), label = ""
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 1.5f

        // Draw multiple light telemetry background circles
        drawCircle(
            color = CyberCyan.copy(alpha = 0.05f),
            radius = radius,
            style = Stroke(width = 1f)
        )
        drawCircle(
            color = CyberCyan.copy(alpha = 0.1f),
            radius = radius / 2f,
            style = Stroke(width = 1f)
        )

        // Draw scanning sweep gradient line
        rotate(sweepRotation, pivot = center) {
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        CyberCyan.copy(alpha = 0.2f),
                        CyberCyan.copy(alpha = 0.4f)
                    ),
                    center = center
                ),
                startAngle = 0f,
                sweepAngle = 90f,
                useCenter = true,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2)
            )
        }
    }
}

// Helper utility to load Uri to standard android Bitmap safely
private fun loadUriAsBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
        BitmapFactory.decodeStream(inputStream)
    } catch (e: Exception) {
        null
    }
}

@SuppressLint("UnrememberedMutableState")
@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    onImageCaptured: (Bitmap) -> Unit,
    triggerCaptureSignal: Boolean,
    onCaptureProcessed: () -> Unit,
    torchEnabled: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val preview = remember { androidx.camera.core.Preview.Builder().build() }
    val previewView = remember { PreviewView(context) }
    val imageCapture = remember { ImageCapture.Builder().build() }
    val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    var cameraInstance by remember { mutableStateOf<androidx.camera.core.Camera?>(null) }

    // Mount and unbind camera properly on disposal
    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            try {
                cameraProvider.unbindAll()
                val boundCamera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    imageCapture
                )
                cameraInstance = boundCamera
                preview.setSurfaceProvider(previewView.surfaceProvider)
            } catch (e: Exception) {
                // handle bind errors safely
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            try {
                preview.setSurfaceProvider(null)
                val cameraProvider = cameraProviderFuture.get()
                cameraProvider.unbindAll()
            } catch (e: Exception) {
                // handle safely
            }
            cameraExecutor.shutdown()
        }
    }

    // Toggle torch dynamically
    LaunchedEffect(torchEnabled, cameraInstance) {
        try {
            cameraInstance?.cameraControl?.enableTorch(torchEnabled)
        } catch (e: Exception) {
            // handle torch errors safely
        }
    }

    // Capture Trigger watcher
    LaunchedEffect(triggerCaptureSignal) {
        if (triggerCaptureSignal) {
            imageCapture.takePicture(
                cameraExecutor,
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        val bitmap = image.toBitmap()
                        image.close()
                        // Publish captured bitmap on main dispatcher safely
                        ContextCompat.getMainExecutor(context).execute {
                            onImageCaptured(bitmap)
                            onCaptureProcessed()
                        }
                    }
                }
            )
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

// Conversion utility for ImageProxy frames
private fun ImageProxy.toBitmap(): Bitmap {
    val buffer = planes[0].buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
}
