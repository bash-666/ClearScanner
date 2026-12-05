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
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignatureScreen(
    onBack: () -> Unit,
    onDone: (File) -> Unit
) {
    val context = LocalContext.current
    var penSize by remember { mutableStateOf(8f) }
    var signatureBitmap by remember {
        mutableStateOf(
            Bitmap.createBitmap(1200, 800, Bitmap.Config.ARGB_8888).apply {
                eraseColor(android.graphics.Color.TRANSPARENT)
            }
        )
    }
    var lastPoint by remember { mutableStateOf<android.graphics.PointF?>(null) }
    var boxSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Crear firma") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Atrás")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        signatureBitmap = Bitmap.createBitmap(1200, 800, Bitmap.Config.ARGB_8888).apply {
                            eraseColor(android.graphics.Color.TRANSPARENT)
                        }
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Borrar")
                    }
                    IconButton(onClick = {
                        CoroutineScope(Dispatchers.IO).launch {
                            try {
                                val out = File(context.cacheDir, "firma_${System.currentTimeMillis()}.png")
                                FileOutputStream(out).use {
                                    signatureBitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                                }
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
                    Text("Tamaño", color = Color.White)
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
                .pointerInput(signatureBitmap, penSize) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            lastPoint = android.graphics.PointF(
                                offset.x / size.width * 1200f,
                                offset.y / size.height * 800f
                            )
                        },
                        onDrag = { change, _ ->
                            val p = lastPoint ?: return@detectDragGestures
                            val x = change.position.x / size.width * 1200f
                            val y = change.position.y / size.height * 800f
                            val canvas = android.graphics.Canvas(signatureBitmap)
                            val paint = android.graphics.Paint().apply {
                                color = android.graphics.Color.BLACK
                                style = android.graphics.Paint.Style.STROKE
                                strokeWidth = penSize * 3
                                strokeCap = android.graphics.Paint.Cap.ROUND
                                isAntiAlias = true
                            }
                            canvas.drawLine(p.x, p.y, x, y, paint)
                            lastPoint = android.graphics.PointF(x, y)
                        },
                        onDragEnd = { lastPoint = null }
                    )
                }
        ) {
            androidx.compose.foundation.Image(
                bitmap = signatureBitmap.asImageBitmap(),
                contentDescription = "Firma",
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
