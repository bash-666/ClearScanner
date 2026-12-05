package com.clearscanner.app.ui

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.clearscanner.app.scanner.PdfGenerator
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Screen { Home, Camera }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerApp() {
    val context = LocalContext.current
    var screen by remember { mutableStateOf(Screen.Home) }
    val pages = remember { mutableStateListOf<File>() }
    val pdfs = remember { mutableStateListOf<File>() }

    fun refreshPdfs() {
        pdfs.clear()
        val dir = context.getExternalFilesDir("scans") ?: return
        dir.listFiles { f -> f.name.endsWith(".pdf") }
            ?.sortedByDescending { it.lastModified() }
            ?.let { pdfs.addAll(it) }
    }

    LaunchedEffect(Unit) { refreshPdfs() }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        CoroutineScope(Dispatchers.IO).launch {
            val dir = File(context.cacheDir, "pages").apply { mkdirs() }
            val added = mutableListOf<File>()
            uris.forEach { uri ->
                try {
                    val out = File(dir, "page_${System.currentTimeMillis()}_${added.size}.jpg")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        out.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (out.exists() && out.length() > 0) added.add(out)
                } catch (_: Exception) { }
            }
            withContext(Dispatchers.Main) {
                pages.addAll(added)
                if (added.isEmpty()) {
                    Toast.makeText(context, "No se pudieron importar las imágenes", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun sharePdf(file: File) {
        try {
            val uri: Uri = FileProvider.getUriForFile(
                context, "${context.packageName}.fileprovider", file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Compartir PDF"))
        } catch (e: Exception) {
            Toast.makeText(context, "No se pudo compartir: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun generatePdf() {
        if (pages.isEmpty()) {
            Toast.makeText(context, "Agrega al menos una página", Toast.LENGTH_SHORT).show()
            return
        }
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dir = context.getExternalFilesDir("scans") ?: context.filesDir
                dir.mkdirs()
                val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                val out = File(dir, "ClearScanner_$stamp.pdf")
                PdfGenerator.createPdf(pages.toList(), out)
                withContext(Dispatchers.Main) {
                    refreshPdfs()
                    Toast.makeText(context, "PDF listo: ${out.name}", Toast.LENGTH_LONG).show()
                    sharePdf(out)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Error al generar PDF: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("ClearScanner") })
        }
    ) { padding ->
        when (screen) {
            Screen.Home -> HomeScreen(
                padding = padding,
                pages = pages,
                pdfs = pdfs,
                onScan = { screen = Screen.Camera },
                onImport = { importLauncher.launch(arrayOf("image/*")) },
                onRemoveLast = { if (pages.isNotEmpty()) pages.removeAt(pages.lastIndex) },
                onClear = { pages.clear() },
                onGenerate = { generatePdf() },
                onSharePdf = { sharePdf(it) },
                onRefreshPdfs = { refreshPdfs() }
            )
            Screen.Camera -> CameraScreen(
                padding = padding,
                onBack = { screen = Screen.Home },
                onCaptured = { file ->
                    pages.add(file)
                    screen = Screen.Home
                }
            )
        }
    }
}

@Composable
private fun HomeScreen(
    padding: PaddingValues,
    pages: List<File>,
    pdfs: List<File>,
    onScan: () -> Unit,
    onImport: () -> Unit,
    onRemoveLast: () -> Unit,
    onClear: () -> Unit,
    onGenerate: () -> Unit,
    onSharePdf: (File) -> Unit,
    onRefreshPdfs: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Escanea documentos y guárdalos en PDF, sin anuncios.",
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(Modifier.height(8.dp))
        }
        item {
            Button(onClick = onScan, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.CameraAlt, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Escanear con cámara")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onImport, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Importar imágenes")
            }
        }
        if (pages.isNotEmpty()) {
            item {
                Text("Páginas (${pages.size})", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(pages) { index, file ->
                        PageThumb(file = file, index = index + 1)
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onRemoveLast, modifier = Modifier.weight(1f)) {
                        Text("Quitar última")
                    }
                    OutlinedButton(onClick = onClear, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Clear, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Limpiar")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = onGenerate, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Generar PDF y compartir")
                }
            }
        } else {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Aún no hay páginas.", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Toma una foto o importa imágenes para crear tu primer PDF.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("PDFs guardados", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = onRefreshPdfs) { Text("Actualizar") }
            }
            Spacer(Modifier.height(8.dp))
        }
        if (pdfs.isEmpty()) {
            item { Text("Todavía no hay PDFs.", style = MaterialTheme.typography.bodyMedium) }
        } else {
            items(pdfs, key = { it.absolutePath }) { file ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file.name, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${file.length() / 1024} KB",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        OutlinedButton(onClick = { onSharePdf(file) }) {
                            Icon(Icons.Default.Share, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Compartir")
                        }
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(8.dp))
            Text(
                "v0.1 — Foto + PDF. Próximo: recorte automático de bordes y OCR.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun PageThumb(file: File, index: Int) {
    val bitmap = remember(file.absolutePath) {
        try {
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) { null }
    }
    Card(modifier = Modifier.size(width = 96.dp, height = 128.dp)) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Página $index",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("$index")
                }
            }
            Text(
                "$index",
                modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun CameraScreen(
    padding: PaddingValues,
    onBack: () -> Unit,
    onCaptured: (File) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var flashOn by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val provider = ProcessCameraProvider.getInstance(context).get()
        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }
        val capture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
        imageCapture = capture
        try {
            provider.unbindAll()
            provider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                capture
            )
        } catch (e: Exception) {
            Toast.makeText(context, "No se pudo abrir la cámara: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(padding)) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = onBack) { Text("Cancelar") }
            Button(onClick = {
                val capture = imageCapture ?: return@Button
                val dir = File(context.cacheDir, "pages").apply { mkdirs() }
                val file = File(dir, "page_${System.currentTimeMillis()}.jpg")
                val options = ImageCapture.OutputFileOptions.Builder(file).build()
                capture.takePicture(
                    options,
                    ContextCompatMainExecutor(context),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                            onCaptured(file)
                        }
                        override fun onError(exception: ImageCaptureException) {
                            Toast.makeText(
                                context,
                                "Error al capturar: ${exception.message}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Capturar")
            }
            OutlinedButton(onClick = {
                flashOn = !flashOn
                imageCapture?.flashMode = if (flashOn) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
            }) { Text(if (flashOn) "Flash ON" else "Flash OFF") }
        }
    }
}

private fun ContextCompatMainExecutor(context: android.content.Context) =
    androidx.core.content.ContextCompat.getMainExecutor(context)
