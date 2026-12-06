package com.clearscanner.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// A stroke is a list of points in canvas coordinates (0..1 fraction of canvas size)
private data class SigStroke(val points: List<Offset>, val size: Float)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignatureScreen(
    onBack: () -> Unit,
    onDone: (File) -> Unit
) {
    val context = LocalContext.current
    var penSize by remember { mutableStateOf(8f) }
    val strokes = remember { mutableStateListOf<SigStroke>() }
    var currentPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }

    fun commitToBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(1200, 800, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.TRANSPARENT)
        val canvas = android.graphics.Canvas(bmp)
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.BLACK
            style = android.graphics.Paint.Style.STROKE
            strokeCap = android.graphics.Paint.Cap.ROUND
            isAntiAlias = true
        }
        val allStrokes = strokes.toList() + if (currentPoints.size > 1) listOf(SigStroke(currentPoints, penSize)) else emptyList()
        allStrokes.forEach { stroke ->
            paint.strokeWidth = stroke.size * 3
            val path = android.graphics.Path()
            stroke.points.forEachIndexed { i, p ->
                val x = p.x * 1200f
                val y = p.y * 800f
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            canvas.drawPath(path, paint)
        }
        return bmp
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Crear firma")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Atrás")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        strokes.clear()
                        currentPoints = emptyList()
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Borrar")
                    }
                    IconButton(onClick = {
                        CoroutineScope(Dispatchers.IO).launch {
                            try {
                                val bmp = commitToBitmap()
                                val out = File(context.cacheDir, "firma_${System.currentTimeMillis()}.png")
                                FileOutputStream(out).use {
                                    bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
                                }
                                bmp.recycle()
                                withContext(Dispatchers.Main) { onDone(out) }
                            } catch (e: Exception) {}
                        }
                    }) {
                        Icon(Icons.Default.Check, contentDescription = "Guardar firma")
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
                        value = penSize,
                        onValueChange = { penSize = it },
                        valueRange = 2f..20f,
                        modifier = Modifier.weight(1f)
                    )
                    Text("${penSize.toInt()}", color = Color.White)
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color.White)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            if (size.width > 0 && size.height > 0) {
                                currentPoints = listOf(Offset(offset.x / size.width, offset.y / size.height))
                            }
                        },
                        onDrag = { change, _ ->
                            if (size.width > 0 && size.height > 0) {
                                currentPoints = currentPoints + Offset(change.position.x / size.width, change.position.y / size.height)
                            }
                        },
                        onDragEnd = {
                            if (currentPoints.size > 1) {
                                strokes.add(SigStroke(currentPoints, penSize))
                            }
                            currentPoints = emptyList()
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                canvasSize = size
                val allStrokes = strokes.toList() + if (currentPoints.size > 1) listOf(SigStroke(currentPoints, penSize)) else emptyList()
                allStrokes.forEach { stroke ->
                    val path = Path()
                    stroke.points.forEachIndexed { i, p ->
                        val x = p.x * size.width
                        val y = p.y * size.height
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = Color.Black,
                        style = Stroke(width = stroke.size * 3, cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}
