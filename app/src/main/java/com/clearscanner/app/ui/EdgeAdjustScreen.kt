package com.clearscanner.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.clearscanner.app.scanner.PerspectiveCropper
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.opencv.core.Point

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EdgeAdjustScreen(
    imageFile: File,
    onConfirm: (File) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    var bitmap by remember(imageFile.absolutePath) {
        mutableStateOf(decodeScaledForEdit(imageFile))
    }
    // Corners in normalized 0..1 coordinates: TL, TR, BR, BL
    var corners by remember {
        mutableStateOf(
            listOf(
                Offset(0.08f, 0.08f),
                Offset(0.92f, 0.08f),
                Offset(0.92f, 0.92f),
                Offset(0.08f, 0.92f)
            )
        )
    }
    var autoDetected by remember { mutableStateOf(false) }

    // Primero la IA (U²-Net-p) si está prendida y el modelo está descargado;
    // si no, la detección clásica de siempre. Devuelve las esquinas y si
    // fue la IA quien las encontró.
    fun detectPage(bmp: android.graphics.Bitmap): Pair<Array<org.opencv.core.Point>?, Boolean> {
        val aiOn = com.clearscanner.app.settings.AppSettings(context).useAiPageDetection
        if (aiOn) {
            try {
                val modelsDir = java.io.File(context.filesDir, "models")
                if (com.clearscanner.app.scanner.PageSegmenter.isModelReady(modelsDir)) {
                    val ai = com.clearscanner.app.scanner.PageSegmenter.detectPageCorners(
                        bmp, com.clearscanner.app.scanner.PageSegmenter.modelFile(modelsDir)
                    )
                    if (ai != null && ai.size == 4) return ai to true
                }
            } catch (_: Exception) { }
        }
        return com.clearscanner.app.scanner.EdgeDetector.detectCorners(bmp) to false
    }

    androidx.compose.runtime.LaunchedEffect(bitmap) {
        if (!autoDetected) {
            autoDetected = true
            val bmp = bitmap
            if (bmp != null) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    try {
                        val (detected, usedAi) = detectPage(bmp)
                        if (detected != null && detected.size == 4) {
                            val normalized = detected.map {
                                Offset(
                                    (it.x / bmp.width).toFloat().coerceIn(0f, 1f),
                                    (it.y / bmp.height).toFloat().coerceIn(0f, 1f)
                                )
                            }
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                corners = normalized
                                android.widget.Toast.makeText(context, if (usedAi) "Borde detectado con IA" else "Borde detectado", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                android.widget.Toast.makeText(context, tr("No se detectó el borde, ajústalo a mano"), android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    } catch (e: Exception) {}
                }
            }
        }
    }
    var boxSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }
    var rotationDeg by remember { mutableStateOf(0f) }
    var draggingIndex by remember { mutableStateOf(-1) }
    var isProcessing by remember { mutableStateOf(false) }

    fun resetCorners() {
        corners = listOf(
            Offset(0.08f, 0.08f),
            Offset(0.92f, 0.08f),
            Offset(0.92f, 0.92f),
            Offset(0.08f, 0.92f)
        )
    }

    fun rotateBitmap(degrees: Float) {
        val bmp = bitmap ?: return
        rotationDeg = (rotationDeg + degrees) % 360f
        val rotated = PerspectiveCropper.rotate(bmp, degrees)
        bitmap = rotated
        resetCorners()
    }

    fun confirmCrop() {
        val bmp = bitmap ?: return
        if (isProcessing) return
        isProcessing = true
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Warp the full-resolution image (the 900px preview loses quality)
                val full = BitmapFactory.decodeFile(imageFile.absolutePath) ?: bmp
                val rotatedFull = if (rotationDeg != 0f) PerspectiveCropper.rotate(full, rotationDeg) else full
                if (rotatedFull !== full) full.recycle()
                val pts = corners.map {
                    Point(it.x.toDouble() * rotatedFull.width, it.y.toDouble() * rotatedFull.height)
                }.toTypedArray()
                val warped = PerspectiveCropper.warp(rotatedFull, pts)
                rotatedFull.recycle()
                val out = File(context.cacheDir, "cropped_${System.currentTimeMillis()}.jpg")
                FileOutputStream(out).use { warped.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                warped.recycle()
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    onConfirm(out)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    android.widget.Toast.makeText(context, "Error al recortar: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Ajuste del borde")) },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Atrás")
                    }
                }
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier.fillMaxWidth().background(Color.Black).padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    // Re-run auto-detect
                    val bmp = bitmap
                    if (bmp != null) {
                        CoroutineScope(Dispatchers.IO).launch {
                            try {
                                val (detected, usedAi) = detectPage(bmp)
                                if (detected != null && detected.size == 4) {
                                    val normalized = detected.map {
                                        Offset(
                                            (it.x / bmp.width).toFloat().coerceIn(0f, 1f),
                                            (it.y / bmp.height).toFloat().coerceIn(0f, 1f)
                                        )
                                    }
                                    withContext(Dispatchers.Main) {
                                        corners = normalized
                                        android.widget.Toast.makeText(context, if (usedAi) "Borde detectado con IA" else "Borde detectado", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    withContext(Dispatchers.Main) {
                                        android.widget.Toast.makeText(context, tr("No se detectó el borde, ajústalo a mano"), android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                }
                            } catch (e: Exception) {}
                        }
                    }
                }) {
                    Icon(Icons.Default.Crop, contentDescription = "Auto", tint = Color.White)
                }
                IconButton(onClick = { resetCorners() }) {
                    Icon(Icons.Default.Fullscreen, contentDescription = "Pantalla completa", tint = Color.White)
                }
                IconButton(onClick = { rotateBitmap(-90f) }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Girar izquierda", tint = Color.White)
                }
                IconButton(onClick = { rotateBitmap(90f) }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Girar derecha", tint = Color.White)
                }
                IconButton(onClick = { confirmCrop() }) {
                    Icon(Icons.Default.Check, contentDescription = "Confirmar", tint = Color.White)
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding).background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            val bmp = bitmap
            if (bmp == null) {
                Text(tr("No se pudo cargar la imagen"), color = Color.White)
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { boxSize = androidx.compose.ui.geometry.Size(it.width.toFloat(), it.height.toFloat()) }
                ) {
                    // The image is shown with ContentScale.Fit, so it is letterboxed
                    // inside the box. Corners must be mapped through the displayed
                    // image rect, NOT the whole box (that cropped top/bottom).
                    val dispScale = if (boxSize.width > 0) {
                        minOf(boxSize.width / bmp.width, boxSize.height / bmp.height)
                    } else 1f
                    val dispW = bmp.width * dispScale
                    val dispH = bmp.height * dispScale
                    val dispOffX = (boxSize.width - dispW) / 2f
                    val dispOffY = (boxSize.height - dispH) / 2f
                    fun toNormalized(screen: Offset): Offset = Offset(
                        ((screen.x - dispOffX) / dispW).coerceIn(0f, 1f),
                        ((screen.y - dispOffY) / dispH).coerceIn(0f, 1f)
                    )
                    fun toScreen(norm: Offset): Offset = Offset(
                        dispOffX + norm.x * dispW,
                        dispOffY + norm.y * dispH
                    )
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Imagen a recortar",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(boxSize) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        if (boxSize.width > 0 && boxSize.height > 0) {
                                        val normalized = toNormalized(offset)
                                        var closest = -1
                                        var minDist = Float.MAX_VALUE
                                        corners.forEachIndexed { i, c ->
                                            val d = (normalized - c).getDistance()
                                            if (d < minDist) {
                                                minDist = d
                                                closest = i
                                            }
                                        }
                                        // Also check edge midpoints
                                        val midpoints = listOf(
                                            (corners[0] + corners[1]) / 2f,
                                            (corners[1] + corners[2]) / 2f,
                                            (corners[2] + corners[3]) / 2f,
                                            (corners[3] + corners[0]) / 2f
                                        )
                                        midpoints.forEachIndexed { i, m ->
                                            val d = (normalized - m).getDistance()
                                            if (d < minDist && d < 0.08f) {
                                                minDist = d
                                                // Map midpoint drag to its two corners: move both
                                                draggingIndex = 10 + i
                                            }
                                        }
                                        if (draggingIndex == -1 && minDist < 0.08f) {
                                            draggingIndex = closest
                                        }
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        if (boxSize.width > 0 && boxSize.height > 0) {
                                        val normalized = toNormalized(change.position)
                                        when {
                                            draggingIndex in 0..3 -> {
                                                val newCorners = corners.toMutableList()
                                                newCorners[draggingIndex] = normalized
                                                corners = newCorners
                                            }
                                            draggingIndex in 10..13 -> {
                                                val idx = draggingIndex - 10
                                                val pair = when (idx) {
                                                    0 -> Pair(0, 1)
                                                    1 -> Pair(1, 2)
                                                    2 -> Pair(2, 3)
                                                    else -> Pair(3, 0)
                                                }
                                                val newCorners = corners.toMutableList()
                                                val oldMid = (newCorners[pair.first] + newCorners[pair.second]) / 2f
                                                val delta = normalized - oldMid
                                                val a = newCorners[pair.first]
                                                val b = newCorners[pair.second]
                                                newCorners[pair.first] = Offset(
                                                    (a.x + delta.x).coerceIn(0f, 1f),
                                                    (a.y + delta.y).coerceIn(0f, 1f)
                                                )
                                                newCorners[pair.second] = Offset(
                                                    (b.x + delta.x).coerceIn(0f, 1f),
                                                    (b.y + delta.y).coerceIn(0f, 1f)
                                                )
                                                corners = newCorners
                                            }
                                        }
                                        }
                                    },
                                    onDragEnd = { draggingIndex = -1 },
                                    onDragCancel = { draggingIndex = -1 }
                                )
                            }
                    ) {
                        if (boxSize.width > 0 && boxSize.height > 0) {
                            val pts = corners.map { toScreen(it) }
                            // Polygon lines
                            for (i in pts.indices) {
                                val a = pts[i]
                                val b = pts[(i + 1) % pts.size]
                                drawLine(color = Color.Green, start = a, end = b, strokeWidth = 4f)
                            }
                            // Corner circles
                            pts.forEach { p ->
                                drawCircle(color = Color.Green, radius = 18f, center = p)
                                drawCircle(color = Color.White, radius = 8f, center = p)
                            }
                            // Edge midpoint squares
                            val midpoints = listOf(
                                (pts[0] + pts[1]) / 2f,
                                (pts[1] + pts[2]) / 2f,
                                (pts[2] + pts[3]) / 2f,
                                (pts[3] + pts[0]) / 2f
                            )
                            midpoints.forEach { m ->
                                drawRect(
                                    color = Color.Green,
                                    topLeft = Offset(m.x - 12f, m.y - 12f),
                                    size = androidx.compose.ui.geometry.Size(24f, 24f),
                                    style = Stroke(width = 3f)
                                )
                            }
                        }
                    }
                    // Magnifier loupe while dragging a corner
                    if (draggingIndex in 0..3) {
                        val dragCorner = corners.getOrNull(draggingIndex) ?: corners.firstOrNull()
                        val bmpMag = bitmap
                        if (dragCorner != null && bmpMag != null) {
                            Box(
                                modifier = Modifier
                                    .size(140.dp)
                                    .align(Alignment.TopStart)
                                    .padding(16.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .border(3.dp, Color.Green, androidx.compose.foundation.shape.CircleShape)
                                    .background(Color.Black)
                            ) {
                                Image(
                                    bitmap = bmpMag.asImageBitmap(),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize().graphicsLayer {
                                        scaleX = 2.5f
                                        scaleY = 2.5f
                                        translationX = (0.5f - dragCorner.x) * size.width * 2.5f
                                        translationY = (0.5f - dragCorner.y) * size.height * 2.5f
                                    },
                                    contentScale = ContentScale.FillBounds
                                )
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawLine(Color.Green, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 2f)
                                    drawLine(Color.Green, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 2f)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun decodeScaledForEdit(file: java.io.File): Bitmap? {
    return try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        if (opts.outWidth <= 0) return null
        // Igual que decodeScaled: muestreo sin bajar de 2400px y escala
        // exacta (antes la vista previa quedaba en 816px y se veía suave).
        var sample = 1
        while (maxOf(opts.outWidth, opts.outHeight) / (sample * 2) >= 2400) sample *= 2
        val o2 = BitmapFactory.Options().apply { inSampleSize = sample }
        val sampled = BitmapFactory.decodeFile(file.absolutePath, o2) ?: return null
        val longest = maxOf(sampled.width, sampled.height)
        if (longest <= 2400) return sampled
        val scale = 2400f / longest
        val exact = Bitmap.createScaledBitmap(
            sampled,
            (sampled.width * scale).toInt().coerceAtLeast(1),
            (sampled.height * scale).toInt().coerceAtLeast(1),
            true
        )
        sampled.recycle()
        exact
    } catch (e: Exception) {
        null
    }
}
