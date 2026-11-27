package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.PuzzleType
import com.example.model.StickerColor
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.concurrent.Executors
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScannerScreen(
    puzzleType: PuzzleType,
    onBack: () -> Unit,
    onFaceCaptured: (faceIndex: Int, detectedColors: List<StickerColor>) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var selectedFaceIndex by remember { mutableIntStateOf(2) } // Default F face for cubes
    val gridRows = when (selectedFaceIndex) {
        0, 3 -> if (puzzleType.isCubicGrid) puzzleType.nz else 3
        else -> if (puzzleType.isCubicGrid) puzzleType.ny else 3
    }
    val gridCols = when (selectedFaceIndex) {
        1, 4 -> if (puzzleType.isCubicGrid) puzzleType.nz else 3
        else -> if (puzzleType.isCubicGrid) puzzleType.nx else 3
    }
    var detectedColors by remember(gridRows, gridCols) {
        mutableStateOf(List(gridRows * gridCols) { StickerColor.WHITE })
    }
    var capturedFaces by remember { mutableStateOf(setOf<Int>()) }

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "สแกนสีด้วยกล้อง",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "${puzzleType.displayName} • วางหน้าลูกบาศก์ให้ตรงช่องตาราง",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("camera_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ย้อนกลับ",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Face selector row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(puzzleType.faceLabels) { idx, label ->
                    val isSelected = idx == selectedFaceIndex
                    val isCaptured = idx in capturedFaces
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedFaceIndex = idx },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isCaptured) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = EmeraldSuccess
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(label, fontSize = 12.sp)
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = DarkSurfaceElevated,
                            selectedContainerColor = NeonCyan.copy(alpha = 0.18f),
                            labelColor = TextSecondary,
                            selectedLabelColor = NeonCyan
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = DarkBorder,
                            selectedBorderColor = NeonCyan
                        )
                    )
                }
            }

            if (!hasCameraPermission) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = DarkSurface,
                        shape = RoundedCornerShape(20.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VideocamOff,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "ต้องการสิทธิ์เข้าถึงกล้อง",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "อนุญาตสิทธิ์กล้องเพื่อสแกนสีสติกเกอร์จากรูบิคจริง หรือกลับไประบายสีด้วยตนเอง",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCyan,
                                    contentColor = DarkBackground
                                ),
                                modifier = Modifier.testTag("grant_camera_button")
                            ) {
                                Text("อนุญาตการใช้งานกล้อง", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                // Live CameraX Preview + Reticle Grid Overlay
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black)
                ) {
                    val executor = remember { Executors.newSingleThreadExecutor() }
                    DisposableEffect(Unit) {
                        onDispose { executor.shutdown() }
                    }

                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            PreviewView(ctx).apply {
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                            }
                        },
                        update = { previewView ->
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                            cameraProviderFuture.addListener({
                                val cameraProvider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val analysis = ImageAnalysis.Builder()
                                    .setTargetResolution(Size(640, 480))
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                    .also { imageAnalysis ->
                                        imageAnalysis.setAnalyzer(executor) { proxy ->
                                            val sampled = sampleGridColorsFromYuv(
                                                proxy = proxy,
                                                rows = gridRows,
                                                cols = gridCols,
                                                palette = puzzleType.paletteColors
                                            )
                                            proxy.close()
                                            detectedColors = sampled
                                        }
                                    }
                                try {
                                    cameraProvider.unbindAll()
                                    cameraProvider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        analysis
                                    )
                                } catch (_: Exception) {
                                }
                            }, ContextCompat.getMainExecutor(context))
                        }
                    )

                    // Sampling Grid Overlay
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth(0.74f)
                            .aspectRatio(gridCols.toFloat() / gridRows.toFloat())
                            .border(2.dp, NeonCyan.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                            .padding(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (r in 0 until gridRows) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    for (c in 0 until gridCols) {
                                        val idx = r * gridCols + c
                                        val col = detectedColors.getOrElse(idx) { StickerColor.WHITE }
                                        val isVoidCenter = puzzleType.isVoid && r == 1 && c == 1
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                                .border(
                                                    width = 2.dp,
                                                    color = if (isVoidCenter) Color.Gray else Color.White.copy(alpha = 0.85f),
                                                    shape = RoundedCornerShape(8.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (!isVoidCenter) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(col.color)
                                                        .border(1.5.dp, Color.Black.copy(alpha = 0.6f), CircleShape)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Capture Bar
                Surface(
                    color = DarkSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ด้านที่เลือก: ${puzzleType.faceLabels[selectedFaceIndex]}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "บันทึกแล้ว ${capturedFaces.size}/${puzzleType.faceLabels.size} ด้าน",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonCyan
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = {
                                    val finalColors = detectedColors.mapIndexed { idx, col ->
                                        if (puzzleType.isVoid && idx == 4) StickerColor.EMPTY else col
                                    }
                                    onFaceCaptured(selectedFaceIndex, finalColors)
                                    capturedFaces = capturedFaces + selectedFaceIndex
                                    if (selectedFaceIndex < puzzleType.faceLabels.lastIndex) {
                                        selectedFaceIndex++
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("capture_face_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCyan,
                                    contentColor = DarkBackground
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("บันทึกด้านนี้", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onBack,
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("finish_scan_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DarkSurfaceElevated,
                                    contentColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("เสร็จสิ้น")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun sampleGridColorsFromYuv(
    proxy: ImageProxy,
    rows: Int,
    cols: Int,
    palette: List<StickerColor>
): List<StickerColor> {
    val yPlane = proxy.planes[0]
    val uPlane = proxy.planes[1]
    val vPlane = proxy.planes[2]

    val yBuf = yPlane.buffer
    val uBuf = uPlane.buffer
    val vBuf = vPlane.buffer

    val yRowStride = yPlane.rowStride
    val uvRowStride = uPlane.rowStride
    val uvPixelStride = uPlane.pixelStride

    val w = proxy.width
    val h = proxy.height
    val result = mutableListOf<StickerColor>()

    val roiStartX = w * 0.22f
    val roiWidth = w * 0.56f
    val roiStartY = h * 0.22f
    val roiHeight = h * 0.56f

    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val cx = (roiStartX + (c + 0.5f) / cols * roiWidth).toInt().coerceIn(4, w - 5)
            val cy = (roiStartY + (r + 0.5f) / rows * roiHeight).toInt().coerceIn(4, h - 5)

            var sumR = 0
            var sumG = 0
            var sumB = 0
            var samples = 0
            for (dy in -2..2 step 2) {
                for (dx in -2..2 step 2) {
                    val px = cx + dx
                    val py = cy + dy
                    val yVal = (yBuf.get(py * yRowStride + px).toInt() and 0xFF)
                    val uvIndex = (py / 2) * uvRowStride + (px / 2) * uvPixelStride
                    val uVal = (uBuf.get(uvIndex).toInt() and 0xFF) - 128
                    val vVal = (vBuf.get(uvIndex).toInt() and 0xFF) - 128

                    val rr = (yVal + 1.370705f * vVal).toInt().coerceIn(0, 255)
                    val gg = (yVal - 0.337633f * uVal - 0.698001f * vVal).toInt().coerceIn(0, 255)
                    val bb = (yVal + 1.732446f * uVal).toInt().coerceIn(0, 255)

                    sumR += rr
                    sumG += gg
                    sumB += bb
                    samples++
                }
            }
            result.add(classifyRgbToSticker(sumR / samples, sumG / samples, sumB / samples, palette))
        }
    }
    return result
}

private fun classifyRgbToSticker(
    r: Int,
    g: Int,
    b: Int,
    palette: List<StickerColor>
): StickerColor {
    val hsv = FloatArray(3)
    AndroidColor.RGBToHSV(r, g, b, hsv)
    val hue = hsv[0]
    val sat = hsv[1]
    val valBright = hsv[2]

    // Low saturation + high brightness => White
    if (sat < 0.24f && valBright > 0.45f && StickerColor.WHITE in palette) {
        return StickerColor.WHITE
    }

    // Match closest by weighted hue + RGB distance
    var best = palette.first()
    var bestScore = Float.MAX_VALUE
    val refHsv = FloatArray(3)
    for (candidate in palette) {
        if (candidate == StickerColor.WHITE && sat > 0.35f) continue
        val cr = (candidate.color.red * 255).toInt()
        val cg = (candidate.color.green * 255).toInt()
        val cb = (candidate.color.blue * 255).toInt()
        AndroidColor.RGBToHSV(cr, cg, cb, refHsv)

        var dHue = abs(hue - refHsv[0])
        if (dHue > 180f) dHue = 360f - dHue
        val dSat = abs(sat - refHsv[1]) * 80f
        val dVal = abs(valBright - refHsv[2]) * 40f
        val score = dHue * 1.4f + dSat + dVal
        if (score < bestScore) {
            bestScore = score
            best = candidate
        }
    }
    return best
}
