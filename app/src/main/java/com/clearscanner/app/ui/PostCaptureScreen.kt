package com.clearscanner.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.clearscanner.app.scanner.ImageFilters
import com.clearscanner.app.scanner.PerspectiveCropper
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class PostFilter { Original, Foto, Doc, Claro, Color, BlancoNegro }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostCaptureScreen(
    imageFile: File,
    onConfirm: (File) -> Unit,
    onBack: () -> Unit,
    onAdjustEdges: () -> Unit
) {
    val context = LocalContext.current
    var sourceBitmap by remember(imageFile.absolutePath) {
        mutableStateOf(decodeForEdit(imageFile))
    }
    var filter by remember { mutableStateOf(PostFilter.Original) }
    var brightness by remember { mutableStateOf(0) }
    var contrast by remember { mutableStateOf(0) }
    var saturation by remember { mutableStateOf(0) }
    var showAdjust by remember { mutableStateOf(false) }
    var showEraser by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }

    // Eraser state
    var eraserBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var eraserColor by remember { mutableStateOf(android.graphics.Color.WHITE) }
    var eraserSize by remember { mutableStateOf(100f) }
    val undoStack = remember { mutableListOf<Bitmap>() }
    val redoStack = remember { mutableListOf<Bitmap>() }

    fun applyPreview(): Bitmap? {
        val src = sourceBitmap ?: return null
        var bmp = src
        bmp = when (filter) {
            PostFilter.Original -> src
            PostFilter.Foto -> ImageFilters.enhanceContrast(src)
            PostFilter.Doc -> ImageFilters.docFilter(src)
            PostFilter.Claro -> ImageFilters.magicFilter(src)
            PostFilter.Color -> ImageFilters.colorEnhance(src)
            PostFilter.BlancoNegro -> ImageFilters.grayscale(src)
        }
        if (brightness != 0 || contrast != 0 || saturation != 0) {
            val adjusted = ImageFilters.adjust(bmp, brightness, contrast, saturation)
            if (bmp !== src) bmp.recycle()
            bmp = adjusted
        }
        return bmp
    }

    fun rotatePreview(degrees: Float) {
        val src = sourceBitmap ?: return
        val rotated = PerspectiveCropper.rotate(src, degrees)
        sourceBitmap = rotated
    }

    fun confirm() {
        if (isProcessing) return
        isProcessing = true
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val preview = applyPreview() ?: throw Exception("Sin imagen")
                val out = File(context.cacheDir, "post_${System.currentTimeMillis()}.jpg")
                FileOutputStream(out).use { preview.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                if (preview !== sourceBitmap) preview.recycle()
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    onConfirm(out)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    android.widget.Toast.makeText(context, "Error: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (showEraser) {
        EraserScreen(
            initialBitmap = applyPreview() ?: sourceBitmap,
            eraserColor = eraserColor,
            eraserSize = eraserSize,
            undoStack = undoStack,
            redoStack = redoStack,
            onColorChange = { eraserColor = it },
            onSizeChange = { eraserSize = it },
            onDone = { resultBitmap ->
                sourceBitmap = resultBitmap
                showEraser = false
            },
            onCancel = { showEraser = false }
        )
        return
    }

    val previewBitmap = remember(filter, brightness, contrast, saturation, sourceBitmap) {
        applyPreview()
    }

    Scaffold(
        topBar = {
            // Filter tabs like screenshots: Original | Foto | Doc | Claro | Color/BN
            Row(
                modifier = Modifier.fillMaxWidth().background(Color.Black).padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf(
                    PostFilter.Original to "Original",
                    PostFilter.Foto to "Foto",
                    PostFilter.Doc to "Doc",
                    PostFilter.Claro to "Claro"
                ).forEach { (f, label) ->
                    val selected = filter == f
                    Column(
                        modifier = Modifier
                            .background(if (selected) Color(0xFF00ABA9) else Color.Transparent, RoundedCornerShape(4.dp))
                            .clickable { filter = f }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(label, color = Color.White, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                    }
                }
                // Color / B/N toggle
                val isColorSelected = filter == PostFilter.Color || filter == PostFilter.BlancoNegro
                Column(
                    modifier = Modifier
                        .background(if (isColorSelected) Color(0xFF00ABA9) else Color.Transparent, RoundedCornerShape(4.dp))
                        .clickable { filter = if (filter == PostFilter.BlancoNegro) PostFilter.Color else PostFilter.BlancoNegro }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        if (filter == PostFilter.BlancoNegro) "B/N" else "Color",
                        color = Color.White,
                        fontWeight = if (isColorSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        },
        bottomBar = {
            Column {
                if (showAdjust) {
                    Column(
                        modifier = Modifier.fillMaxWidth().background(Color.DarkGray).padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Brillo", color = Color.White, modifier = Modifier.width(70.dp))
                            Slider(
                                value = brightness.toFloat(),
                                onValueChange = { brightness = it.toInt() },
                                valueRange = -100f..100f,
                                modifier = Modifier.weight(1f)
                            )
                            Text("$brightness", color = Color.White, modifier = Modifier.width(36.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Contraste", color = Color.White, modifier = Modifier.width(70.dp))
                            Slider(
                                value = contrast.toFloat(),
                                onValueChange = { contrast = it.toInt() },
                                valueRange = -100f..100f,
                                modifier = Modifier.weight(1f)
                            )
                            Text("$contrast", color = Color.White, modifier = Modifier.width(36.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Saturación", color = Color.White, modifier = Modifier.width(70.dp))
                            Slider(
                                value = saturation.toFloat(),
                                onValueChange = { saturation = it.toInt() },
                                valueRange = -100f..100f,
                                modifier = Modifier.weight(1f)
                            )
                            Text("$saturation", color = Color.White, modifier = Modifier.width(36.dp))
                        }
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Restablecer",
                                color = Color.White,
                                modifier = Modifier.clickable {
                                    brightness = 0; contrast = 0; saturation = 0
                                }.padding(8.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().background(Color.Black).padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onAdjustEdges) {
                        Icon(Icons.Default.Crop, contentDescription = "Ajustar borde", tint = Color.White)
                    }
                    IconButton(onClick = { rotatePreview(-90f) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Girar izquierda", tint = Color.White)
                    }
                    IconButton(onClick = { rotatePreview(90f) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Girar derecha", tint = Color.White)
                    }
                    IconButton(onClick = { showEraser = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Borrador", tint = Color.White)
                    }
                    IconButton(onClick = { showAdjust = !showAdjust }) {
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = "Ajustes",
                            tint = if (showAdjust) Color(0xFF00ABA9) else Color.White
                        )
                    }
                    IconButton(onClick = { confirm() }) {
                        Icon(Icons.Default.Check, contentDescription = "Confirmar", tint = Color.White)
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding).background(Color.LightGray),
            contentAlignment = Alignment.Center
        ) {
            val bmp = previewBitmap
            if (bmp == null) {
                Text(tr("No se pudo cargar la imagen"))
            } else {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Vista previa",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

private fun decodeForEdit(file: File): Bitmap? {
    return try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        if (opts.outWidth <= 0) return null
        var sample = 1
        while (maxOf(opts.outWidth, opts.outHeight) / sample > 1600) sample *= 2
        val o2 = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(file.absolutePath, o2)
    } catch (e: Exception) {
        null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EraserScreen(
    initialBitmap: Bitmap?,
    eraserColor: Int,
    eraserSize: Float,
    undoStack: MutableList<Bitmap>,
    redoStack: MutableList<Bitmap>,
    onColorChange: (Int) -> Unit,
    onSizeChange: (Float) -> Unit,
    onDone: (Bitmap) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    var bitmap by remember {
        mutableStateOf(initialBitmap?.copy(Bitmap.Config.ARGB_8888, true))
    }
    var currentColor by remember { mutableStateOf(eraserColor) }
    var currentSize by remember { mutableStateOf(eraserSize) }
    var imageSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }

    fun pushUndo() {
        bitmap?.let {
            undoStack.add(it.copy(Bitmap.Config.ARGB_8888, true))
            if (undoStack.size > 10) undoStack.removeAt(0)
            redoStack.clear()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Borrador")) },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Atrás")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (undoStack.isNotEmpty()) {
                            bitmap?.let { redoStack.add(it.copy(Bitmap.Config.ARGB_8888, true)) }
                            bitmap = undoStack.removeAt(undoStack.lastIndex)
                        }
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Deshacer")
                    }
                    IconButton(onClick = {
                        if (redoStack.isNotEmpty()) {
                            bitmap?.let { undoStack.add(it.copy(Bitmap.Config.ARGB_8888, true)) }
                            bitmap = redoStack.removeAt(redoStack.lastIndex)
                        }
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Rehacer")
                    }
                    IconButton(onClick = {
                        bitmap?.let { onDone(it) }
                    }) {
                        Icon(Icons.Default.Check, contentDescription = "Confirmar")
                    }
                }
            )
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth().background(Color.Black).padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Tamaño"), color = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Slider(
                        value = currentSize,
                        onValueChange = {
                            currentSize = it
                            onSizeChange(it)
                        },
                        valueRange = 10f..300f,
                        modifier = Modifier.weight(1f)
                    )
                    Text("${currentSize.toInt()}", color = Color.White)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        android.graphics.Color.WHITE,
                        android.graphics.Color.rgb(220, 220, 220),
                        android.graphics.Color.rgb(170, 170, 170),
                        android.graphics.Color.rgb(110, 110, 110),
                        android.graphics.Color.rgb(50, 50, 50),
                        android.graphics.Color.BLACK
                    ).forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    Color(
                                        android.graphics.Color.red(c) / 255f,
                                        android.graphics.Color.green(c) / 255f,
                                        android.graphics.Color.blue(c) / 255f,
                                        android.graphics.Color.alpha(c) / 255f
                                    ),
                                    CircleShape
                                )
                                .clickable {
                                    currentColor = c
                                    onColorChange(c)
                                }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding).background(Color.LightGray),
            contentAlignment = Alignment.Center
        ) {
            val bmp = bitmap
            if (bmp == null) {
                Text(tr("Sin imagen"))
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Borrador",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(bmp, currentColor, currentSize, imageSize) {
                                detectDragGestures(
                                    onDragStart = { pushUndo() },
                                    onDrag = { change, _ ->
                                        if (imageSize.width > 0 && imageSize.height > 0) {
                                        // Map touch to bitmap coordinates (Fit: image centered, letterboxed)
                                        // Simplified: assume full-size mapping
                                        val x = (change.position.x / imageSize.width * bmp.width).toInt().coerceIn(0, bmp.width - 1)
                                        val y = (change.position.y / imageSize.height * bmp.height).toInt().coerceIn(0, bmp.height - 1)
                                        val canvas = AndroidCanvas(bmp)
                                        val paint = Paint().apply {
                                            color = currentColor
                                            style = Paint.Style.FILL
                                            isAntiAlias = true
                                        }
                                        val radius = currentSize / 2f * (bmp.width / imageSize.width)
                                        canvas.drawCircle(x.toFloat(), y.toFloat(), radius, paint)
                                        }
                                    }
                                )
                            }
                    ) {
                        // Track size via onSizeChanged on parent? Use draw size
                    }
                    // Update imageSize from canvas size via layout
                    androidx.compose.runtime.LaunchedEffect(Unit) {
                        // Placeholder: use fixed mapping based on container
                    }
                }
            }
        }
    }
}
