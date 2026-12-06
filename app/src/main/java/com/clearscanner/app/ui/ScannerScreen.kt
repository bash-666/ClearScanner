package com.clearscanner.app.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InvertColors
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.clearscanner.app.scanner.EdgeDetector
import com.clearscanner.app.scanner.ImageFilters
import com.clearscanner.app.scanner.OcrHelper
import com.clearscanner.app.scanner.PdfGenerator
import com.clearscanner.app.scanner.PdfPageSize
import com.clearscanner.app.scanner.PdfImporter
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Screen { Home, Camera, EdgeAdjust, Edit, DocumentDetail, PdfViewer, Etiqueta, PdfPreview, Signature, Settings, Backup, Trash, Tutorial, About, SaveToStorage, CameraInfo, AiTools, Storage }
private enum class FilterMode { Original, Grises, BlancoNegro, Contraste, Foto, Doc, Claro, Color }
private enum class SortMode { FechaCreacionDesc, FechaCreacionAsc, FechaModificacionDesc, FechaModificacionAsc, NombreAsc, NombreDesc }

data class ScanDocument(
    val dir: File,
    val name: String,
    val pdfFile: File?,
    val thumbFile: File?,
    val pageCount: Int,
    val sizeBytes: Long,
    val createdAt: Long,
    val isFolder: Boolean
)

private data class PenStroke(
    val points: List<Offset>,
    val color: Int,
    val size: Float,
    val opacity: Float,
    val isEraser: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerApp() {
    val context = LocalContext.current
    val appSettings = remember { com.clearscanner.app.settings.AppSettings(context) }
    // Auto-configuración según el log de la cámara: lee las capacidades
    // reales (tamaños JPEG que soporta) y ajusta la resolución a la más
    // alta real. La calidad se pone en Alta solo la primera vez; después
    // se respeta lo que elija el usuario.
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            cleanTempFiles(context)
            try {
                val info = queryBackCameraInfo(context)
                val max = info.maxJpeg
                if (max != null) {
                    val supported = info.jpegSizes.map { "${it.width}x${it.height}" }
                    if (appSettings.captureResolution.substringBefore(" ").trim() !in supported) {
                        appSettings.captureResolution = formatCameraResolution(max)
                    }
                }
                if (!appSettings.cameraAutoConfigured) {
                    if (appSettings.imageQuality != "Alta") {
                        appSettings.imageQuality = "Alta"
                    }
                    appSettings.cameraAutoConfigured = true
                }
            } catch (_: Exception) { }
        }
    }
    var screen by remember { mutableStateOf(Screen.Home) }
    var pendingCaptureFile by remember { mutableStateOf<File?>(null) }
    var edgeAdjustPageIndex by remember { mutableStateOf<Int?>(null) }
    // Import into an existing document: the images go through Ajuste del
    // borde -> filtros (Edit) and are appended as pages to this document
    var importTargetDoc by remember { mutableStateOf<ScanDocument?>(null) }
    var importQueue by remember { mutableStateOf<List<File>>(emptyList()) }
    var saveTargetDoc by remember { mutableStateOf<ScanDocument?>(null) }
    var selectedDocument by remember { mutableStateOf<ScanDocument?>(null) }
    var saveDoc by remember { mutableStateOf<ScanDocument?>(null) }
    var viewerDoc by remember { mutableStateOf<ScanDocument?>(null) }
    var previewDoc by remember { mutableStateOf<ScanDocument?>(null) }
    var viewerPageIndex by remember { mutableStateOf(0) }
    var etiquetaPageFile by remember { mutableStateOf<File?>(null) }
    var pendingSignature by remember { mutableStateOf<File?>(null) }
    val pages = remember { mutableStateListOf<File>() }
    val originalBackup = remember { mutableMapOf<String, File>() }
    val documents = remember { mutableStateListOf<ScanDocument>() }
    var currentFolder by remember { mutableStateOf<File?>(null) }
    var gridView by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf(SortMode.FechaCreacionDesc) }
    var searchQuery by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<String>() }
    var showSortDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showOcrDialog by remember { mutableStateOf(false) }
    val drawerState = androidx.compose.material3.rememberDrawerState(androidx.compose.material3.DrawerValue.Closed)
    val drawerScope = androidx.compose.runtime.rememberCoroutineScope()
    // Double back-press to exit (only on Home); anywhere else the system
    // back gesture / back button goes to the previous screen.
    var lastBackPressMs by remember { mutableStateOf(0L) }
    fun goBack() {
        when (screen) {
            Screen.Home -> {
                if (drawerState.isOpen) {
                    drawerScope.launch { drawerState.close() }
                } else {
                    val now = System.currentTimeMillis()
                    if (now - lastBackPressMs < 2000) {
                        (context as? android.app.Activity)?.finish()
                    } else {
                        lastBackPressMs = now
                        Toast.makeText(context, tr("Pulsa de nuevo para salir"), Toast.LENGTH_SHORT).show()
                    }
                }
            }
            Screen.Camera -> {
                screen = if (pages.isEmpty()) Screen.Home else Screen.Edit
            }
            Screen.EdgeAdjust -> {
                val idx = edgeAdjustPageIndex
                edgeAdjustPageIndex = null
                pendingCaptureFile = null
                if (importTargetDoc != null) {
                    if (importQueue.isNotEmpty()) {
                        pendingCaptureFile = importQueue.first()
                        importQueue = importQueue.drop(1)
                        screen = Screen.EdgeAdjust
                    } else {
                        importTargetDoc = null
                        screen = Screen.DocumentDetail
                    }
                } else {
                    screen = if (idx != null) Screen.Edit else Screen.Home
                }
            }
            Screen.Edit -> {
                pages.clear()
                originalBackup.clear()
                if (saveTargetDoc != null) {
                    saveTargetDoc = null
                    importTargetDoc = null
                    importQueue = emptyList()
                    screen = Screen.DocumentDetail
                } else {
                    screen = Screen.Home
                }
            }
            Screen.DocumentDetail -> screen = Screen.Home
            Screen.SaveToStorage -> screen = if (selectedDocument != null) Screen.DocumentDetail else Screen.Home
            Screen.CameraInfo -> screen = Screen.Settings
            Screen.Storage -> screen = Screen.Settings
            Screen.AiTools -> screen = Screen.Home
            Screen.PdfViewer -> screen = Screen.DocumentDetail
            Screen.Etiqueta -> screen = Screen.PdfViewer
            Screen.Signature -> screen = Screen.Etiqueta
            Screen.PdfPreview -> screen = Screen.Home
            else -> screen = Screen.Home
        }
    }
    BackHandler(enabled = true) { goBack() }
    var ocrText by remember { mutableStateOf("") }
    var ocrTitle by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }
    var ocrProgress by remember { mutableStateOf(0f) }
    var ocrProgressText by remember { mutableStateOf("") }
    var showOcrProgress by remember { mutableStateOf(false) }

    // El OCR corre en IO: el avance se publica en el hilo principal.
    fun updateOcrProgress(done: Int, total: Int) {
        CoroutineScope(Dispatchers.Main).launch {
            ocrProgress = if (total > 0) done.toFloat() / total else 0f
            ocrProgressText = if (total > 0) "Página $done de $total (${done * 100 / total}%)" else "Procesando…"
        }
    }
    var filterMode by remember { mutableStateOf(FilterMode.Original) }
    // B/N independiente: se aplica ENCIMA del filtro elegido (Doc+B/N, Claro+B/N...)
    var isBlackWhite by remember { mutableStateOf(false) }
    var pdfSettingsDoc by remember { mutableStateOf<ScanDocument?>(null) }

    fun openUrl(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(context, tr("No se pudo abrir el enlace"), Toast.LENGTH_SHORT).show()
        }
    }

    fun rootDir(): File {
        val base = context.getExternalFilesDir("scans") ?: context.filesDir
        return File(base, "scans").apply { mkdirs() }
    }

    fun currentDir(): File = currentFolder ?: rootDir()

    fun trashDir(): File {
        // MUST be on the same storage as the documents: File.renameTo()
        // fails silently across filesystems, and the docs live in
        // getExternalFilesDir while the old trash lived in filesDir.
        // That is why delete only showed the toast and nothing moved.
        return File(rootDir().parentFile, "papelera").apply { mkdirs() }
    }

    fun moveToTrash(source: File, dest: File): Boolean {
        if (dest.exists()) dest.deleteRecursively()
        if (source.renameTo(dest)) return true
        // Fallback when rename is not possible: copy + delete
        return try {
            if (source.isDirectory) source.copyRecursively(dest, overwrite = true)
            else source.copyTo(dest, overwrite = true)
            source.deleteRecursively()
            dest.exists()
        } catch (_: Exception) {
            false
        }
    }

    fun refresh() {
        documents.clear()
        val dir = currentDir()
        val entries = dir.listFiles() ?: return
        val docs = mutableListOf<ScanDocument>()
        entries.forEach { f ->
            if (f.isDirectory) {
                val pdf = File(f, "output.pdf")
                val pagesCount = f.listFiles { file -> file.name.startsWith("page_") && file.name.endsWith(".jpg") }?.size ?: 0
                val thumb = File(f, "thumb.jpg").takeIf { it.exists() }
                    ?: f.listFiles { file -> file.name.startsWith("page_") }?.sortedBy { it.name }?.firstOrNull()
                if (pdf.exists() || pagesCount > 0) {
                    docs.add(
                        ScanDocument(
                            dir = f,
                            name = f.name,
                            pdfFile = pdf.takeIf { it.exists() },
                            thumbFile = thumb,
                            pageCount = pagesCount,
                            sizeBytes = if (pdf.exists()) pdf.length() else f.listFiles()?.sumOf { it.length() } ?: 0L,
                            createdAt = f.lastModified(),
                            isFolder = false
                        )
                    )
                } else {
                    docs.add(
                        ScanDocument(
                            dir = f,
                            name = f.name,
                            pdfFile = null,
                            thumbFile = null,
                            pageCount = 0,
                            sizeBytes = 0L,
                            createdAt = f.lastModified(),
                            isFolder = true
                        )
                    )
                }
            } else if (f.name.endsWith(".pdf", ignoreCase = true)) {
                docs.add(
                    ScanDocument(
                        dir = f.parentFile ?: dir,
                        name = f.nameWithoutExtension,
                        pdfFile = f,
                        thumbFile = null,
                        pageCount = 0,
                        sizeBytes = f.length(),
                        createdAt = f.lastModified(),
                        isFolder = false
                    )
                )
            }
        }
        val sorted = when (sortMode) {
            SortMode.FechaCreacionDesc -> docs.sortedByDescending { it.createdAt }
            SortMode.FechaCreacionAsc -> docs.sortedBy { it.createdAt }
            SortMode.FechaModificacionDesc -> docs.sortedByDescending { it.dir.lastModified() }
            SortMode.FechaModificacionAsc -> docs.sortedBy { it.dir.lastModified() }
            SortMode.NombreAsc -> docs.sortedBy { it.name.lowercase() }
            SortMode.NombreDesc -> docs.sortedByDescending { it.name.lowercase() }
        }
        val filtered = if (searchQuery.isBlank()) sorted else sorted.filter { it.name.contains(searchQuery, ignoreCase = true) }
        documents.addAll(filtered)
    }

    LaunchedEffect(sortMode, currentFolder, searchQuery) { refresh() }

    fun sharePdf(file: File) {
        try {
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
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

    fun shareText(text: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, title)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir texto"))
    }

    fun nextDocName(): String {
        val dir = currentDir()
        val base = appSettings.docName.ifBlank { "Documento" }
        if (!File(dir, base).exists()) return base
        var n = 1
        while (File(dir, "$base $n").exists()) n++
        return "$base $n"
    }

    fun saveDocument() {
        if (pages.isEmpty()) {
            Toast.makeText(context, tr("Agrega al menos una página"), Toast.LENGTH_SHORT).show()
            return
        }
        isProcessing = true
        val targetDoc = saveTargetDoc
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (targetDoc != null) {
                    // Append the pages to the existing document
                    val docDir = targetDoc.dir
                    val existingPages = docDir.listFiles { f -> f.name.startsWith("page_") && f.name.endsWith(".jpg") }
                        ?.sortedBy { it.name }?.toMutableList() ?: mutableListOf()
                    val startIndex = existingPages.size
                    pages.forEachIndexed { i, src ->
                        val dest = File(docDir, "page_${startIndex + i + 1}.jpg")
                        src.copyTo(dest, overwrite = true)
                        existingPages.add(dest)
                    }
                    if (!File(docDir, "thumb.jpg").exists() && existingPages.isNotEmpty()) {
                        val bmp = decodeScaled(existingPages.first(), 400)
                        if (bmp != null) {
                            FileOutputStream(File(docDir, "thumb.jpg")).use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                            bmp.recycle()
                        }
                    }
                    val pdfOut = File(docDir, "output.pdf")
                    PdfGenerator.createPdf(existingPages, pdfOut)
                    withContext(Dispatchers.Main) {
                        pages.clear()
                        originalBackup.clear()
                        filterMode = FilterMode.Original
                        isBlackWhite = false
                        isProcessing = false
                        refresh()
                        selectedDocument = documents.firstOrNull { it.dir.absolutePath == targetDoc.dir.absolutePath }
                        if (importQueue.isNotEmpty()) {
                            // Next imported image: edge adjust -> filters
                            pendingCaptureFile = importQueue.first()
                            importQueue = importQueue.drop(1)
                            importTargetDoc = targetDoc
                            saveTargetDoc = null
                            screen = Screen.EdgeAdjust
                        } else {
                            saveTargetDoc = null
                            screen = Screen.DocumentDetail
                            Toast.makeText(context, tr("Página agregada al documento"), Toast.LENGTH_SHORT).show()
                        }
                    }
                    return@launch
                }
                val parent = currentDir()
                val name = nextDocName()
                val docDir = File(parent, name).apply { mkdirs() }
                val savedPages = mutableListOf<File>()
                pages.forEachIndexed { i, src ->
                    val dest = File(docDir, "page_${i + 1}.jpg")
                    src.copyTo(dest, overwrite = true)
                    savedPages.add(dest)
                }
                val first = savedPages.firstOrNull()
                if (first != null) {
                    val bmp = decodeScaled(first, 400)
                    if (bmp != null) {
                        FileOutputStream(File(docDir, "thumb.jpg")).use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                        bmp.recycle()
                    }
                }
                val pdfOut = File(docDir, "output.pdf")
                PdfGenerator.createPdf(savedPages, pdfOut)
                withContext(Dispatchers.Main) {
                    pages.clear()
                    originalBackup.clear()
                    filterMode = FilterMode.Original
                    isBlackWhite = false
                    screen = Screen.Home
                    isProcessing = false
                    refresh()
                    Toast.makeText(context, "Documento guardado: $name", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    Toast.makeText(context, "Error al guardar: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val importImagesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        isProcessing = true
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
                isProcessing = false
                if (added.isEmpty()) {
                    Toast.makeText(context, tr("No se pudieron importar las imágenes"), Toast.LENGTH_SHORT).show()
                } else if (screen == Screen.DocumentDetail && selectedDocument != null) {
                    // Import into the open document: first image goes through
                    // Ajuste del borde and then the filters (Edit); the rest
                    // wait in the queue and follow one by one.
                    importTargetDoc = selectedDocument
                    importQueue = added.drop(1)
                    pendingCaptureFile = added.first()
                    edgeAdjustPageIndex = null
                    screen = Screen.EdgeAdjust
                } else {
                    pages.clear()
                    pages.addAll(added)
                    filterMode = FilterMode.Original
                    isBlackWhite = false
                    screen = Screen.Edit
                }
            }
        }
    }

    val importPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isProcessing = true
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val parent = currentDir()
                val name = nextDocName()
                val docDir = File(parent, name).apply { mkdirs() }
                val rendered = PdfImporter.importPdf(context, uri, docDir)
                if (rendered.isEmpty()) throw Exception("PDF sin páginas")
                val first = rendered.first()
                val bmp = decodeScaled(first, 400)
                if (bmp != null) {
                    FileOutputStream(File(docDir, "thumb.jpg")).use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                    bmp.recycle()
                }
                val pdfCopy = File(docDir, "output.pdf")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    pdfCopy.outputStream().use { output -> input.copyTo(output) }
                }
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    refresh()
                    Toast.makeText(context, "PDF importado: $name (${rendered.size} págs)", Toast.LENGTH_LONG).show()
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    Toast.makeText(context, "Error al importar PDF: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // Cámara del sistema: usa la app de cámara del teléfono en vez de la
    // integrada (se activa en Configuración). La foto vuelve aquí y sigue
    // el flujo normal (Ajuste del borde -> filtros).
    var pendingSystemCaptureFile by remember { mutableStateOf<File?>(null) }
    val systemCameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingSystemCaptureFile
        pendingSystemCaptureFile = null
        if (success && file != null && file.exists() && file.length() > 0) {
            normalizePhotoOrientation(file)
            pendingCaptureFile = file
            screen = Screen.EdgeAdjust
        } else {
            file?.delete()
        }
    }

    fun openCamera() {
        if (appSettings.useSystemCamera) {
            try {
                val dir = File(context.cacheDir, "pages").apply { mkdirs() }
                val file = File(dir, "page_${System.currentTimeMillis()}.jpg")
                file.createNewFile()
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                pendingSystemCaptureFile = file
                systemCameraLauncher.launch(uri)
            } catch (e: Exception) {
                Toast.makeText(context, tr("No se pudo abrir la cámara del sistema, usando la de la app"), Toast.LENGTH_SHORT).show()
                screen = Screen.Camera
            }
        } else {
            screen = Screen.Camera
        }
    }

    fun applyFilter(mode: FilterMode, force: Boolean = false) {
        if (pages.isEmpty() || (mode == filterMode && !force)) {
            filterMode = mode
            return
        }
        // Actualizar el modo al instante: la vista previa en vivo lo usa
        // para mostrar el filtro sin esperar al archivo de alta resolución.
        filterMode = mode
        isProcessing = true
        // Crear el respaldo AHORA (síncrono) para que la vista previa en
        // vivo decodifique del original y no del archivo ya filtrado.
        pages.forEach { src ->
            originalBackup.getOrPut(src.absolutePath) {
                val b = File(context.cacheDir, "backup_${src.name.hashCode()}_${System.currentTimeMillis()}.jpg")
                try { src.copyTo(b, overwrite = true); b } catch (e: Exception) { src }
            }
        }
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val newPages = mutableListOf<File>()
                pages.forEach { src ->
                    // Keep original backup so filters are reversible (B/N -> Color)
                    val backup = originalBackup[src.absolutePath] ?: src
                    val bmp = BitmapFactory.decodeFile(backup.absolutePath) ?: return@forEach
                    var filtered = when (mode) {
                        FilterMode.Original -> bmp
                        FilterMode.Grises -> ImageFilters.grayscale(bmp)
                        FilterMode.BlancoNegro -> ImageFilters.grayscale(bmp) // B/N = gris suave, no umbral binario
                        FilterMode.Contraste -> ImageFilters.enhanceContrast(bmp)
                        FilterMode.Foto -> ImageFilters.enhanceContrast(bmp)
                        FilterMode.Doc -> ImageFilters.docFilter(bmp)
                        FilterMode.Claro -> ImageFilters.magicFilter(bmp)
                        FilterMode.Color -> ImageFilters.colorEnhance(bmp)
                    }
                    // B/N encima del filtro elegido (salvo que el filtro ya sea B/N)
                    if (isBlackWhite && mode != FilterMode.BlancoNegro) {
                        val g = ImageFilters.grayscale(filtered)
                        if (g !== filtered) filtered.recycle()
                        filtered = g
                    }
                    if (filtered !== bmp) bmp.recycle()
                    val out = File(src.parentFile, src.name)
                    FileOutputStream(out).use { filtered.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                    filtered.recycle()
                    newPages.add(out)
                }
                withContext(Dispatchers.Main) {
                    pages.clear()
                    pages.addAll(newPages)
                    isProcessing = false
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    Toast.makeText(context, "Error al aplicar filtro: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun toggleBlackWhite() {
        isBlackWhite = !isBlackWhite
        applyFilter(filterMode, force = true)
    }

    fun autoCropAll() {
        if (pages.isEmpty()) return
        isProcessing = true
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val newPages = mutableListOf<File>()
                pages.forEach { src ->
                    val bmp = BitmapFactory.decodeFile(src.absolutePath)
                    if (bmp == null) {
                        newPages.add(src)
                        return@forEach
                    }
                    val cropped = EdgeDetector.autoCrop(bmp)
                    if (cropped !== bmp) bmp.recycle()
                    val out = File(src.parentFile, src.name)
                    FileOutputStream(out).use { cropped.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                    cropped.recycle()
                    newPages.add(out)
                }
                withContext(Dispatchers.Main) {
                    pages.clear()
                    pages.addAll(newPages)
                    isProcessing = false
                    Toast.makeText(context, tr("Recorte aplicado"), Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    Toast.makeText(context, "Error en recorte: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun insertBlankPage() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dir = File(context.cacheDir, "pages").apply { mkdirs() }
                val out = File(dir, "page_${System.currentTimeMillis()}.jpg")
                val bmp = Bitmap.createBitmap(1240, 1754, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                canvas.drawColor(Color.WHITE)
                FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
                bmp.recycle()
                withContext(Dispatchers.Main) {
                    pages.add(out)
                    Toast.makeText(context, tr("Página en blanco insertada"), Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun runOcrForDocument(doc: ScanDocument) {
        if (!appSettings.aiOcrEnabled) {
            Toast.makeText(context, tr("OCR apagado (actívalo en Herramientas IA)"), Toast.LENGTH_LONG).show()
            return
        }
        isProcessing = true
        showOcrProgress = true
        ocrProgress = 0f
        ocrProgressText = "Preparando…"
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val pageFiles = doc.dir.listFiles { f -> f.name.startsWith("page_") && f.name.endsWith(".jpg") }
                    ?.sortedBy { it.name } ?: emptyList()
                val ocrLog = context.getExternalFilesDir(null)?.let { File(it, "ocr_log.txt") }
                val text = if (pageFiles.isEmpty()) "[Sin páginas de imagen para OCR]" else OcrHelper.extractAll(pageFiles, ocrLog, context.filesDir, appSettings.ocrTessLang()) { done, total -> updateOcrProgress(done, total) }
                try {
                    File(doc.dir, "texto.txt").writeText(text)
                } catch (_: Exception) { }
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    showOcrProgress = false
                    ocrTitle = doc.name
                    ocrText = text
                    showOcrDialog = true
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    showOcrProgress = false
                    Toast.makeText(context, tr("No se pudo leer el texto. Inténtalo de nuevo."), Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun runOcrForPages() {
        if (!appSettings.aiOcrEnabled) {
            Toast.makeText(context, tr("OCR apagado (actívalo en Herramientas IA)"), Toast.LENGTH_LONG).show()
            return
        }
        if (pages.isEmpty()) return
        isProcessing = true
        showOcrProgress = true
        ocrProgress = 0f
        ocrProgressText = "Preparando…"
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val ocrLog = context.getExternalFilesDir(null)?.let { File(it, "ocr_log.txt") }
                val text = OcrHelper.extractAll(pages.toList(), ocrLog, context.filesDir, appSettings.ocrTessLang()) { done, total -> updateOcrProgress(done, total) }
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    showOcrProgress = false
                    ocrTitle = "Páginas actuales"
                    ocrText = text
                    showOcrDialog = true
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    showOcrProgress = false
                    Toast.makeText(context, tr("No se pudo leer el texto. Inténtalo de nuevo."), Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun deleteDocuments(docs: List<ScanDocument>) {
        var moved = 0
        docs.forEach { doc ->
            try {
                val movedOk = if (doc.isFolder) {
                    moveToTrash(doc.dir, File(trashDir(), doc.dir.name))
                } else if (doc.pdfFile != null && doc.pdfFile!!.parentFile == doc.dir && doc.dir.name == doc.name) {
                    moveToTrash(doc.dir, File(trashDir(), doc.dir.name))
                } else {
                    doc.pdfFile?.let { file ->
                        moveToTrash(file, File(trashDir(), file.name))
                    } ?: false
                }
                if (movedOk) moved++
            } catch (_: Exception) { }
        }
        selected.clear()
        selectionMode = false
        refresh()
        if (moved > 0) {
            Toast.makeText(context, tr("Movido a la papelera"), Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, tr("No se pudo mover a la papelera"), Toast.LENGTH_LONG).show()
        }
    }

    var renameTarget by remember { mutableStateOf<ScanDocument?>(null) }
    var moveTarget by remember { mutableStateOf<ScanDocument?>(null) }

    fun previewPdf(doc: ScanDocument) {
        previewDoc = doc
        screen = Screen.PdfPreview
    }

    fun sharePdf(doc: ScanDocument) {
        val pdf = doc.pdfFile ?: return
        try {
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdf)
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

    fun sendEmail(doc: ScanDocument) {
        val pdf = doc.pdfFile ?: return
        try {
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdf)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "message/rfc822"
                putExtra(Intent.EXTRA_SUBJECT, doc.name)
                putExtra(Intent.EXTRA_TEXT, "Te comparto el documento ${doc.name}")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Enviar correo"))
        } catch (e: Exception) {
            Toast.makeText(context, "No se pudo enviar: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun printPdf(doc: ScanDocument) {
        val pdf = doc.pdfFile ?: return
        try {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
            val jobName = doc.name
            val printAdapter = object : android.print.PrintDocumentAdapter() {
                override fun onLayout(oldAttrs: PrintAttributes?, newAttrs: PrintAttributes?, cancellationSignal: android.os.CancellationSignal?, callback: LayoutResultCallback?, extras: android.os.Bundle?) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onLayoutCancelled()
                        return
                    }
                    val info = android.print.PrintDocumentInfo.Builder(jobName).setContentType(android.print.PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).build()
                    callback?.onLayoutFinished(info, true)
                }
                override fun onWrite(pages: Array<out android.print.PageRange>?, destination: android.os.ParcelFileDescriptor?, cancellationSignal: android.os.CancellationSignal?, callback: WriteResultCallback?) {
                    try {
                        pdf.inputStream().use { input ->
                            android.os.ParcelFileDescriptor.AutoCloseOutputStream(destination).use { output ->
                                input.copyTo(output)
                            }
                        }
                        callback?.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback?.onWriteFailed(e.message)
                    }
                }
            }
            printManager.print(jobName, printAdapter, PrintAttributes.Builder().build())
        } catch (e: Exception) {
            Toast.makeText(context, "No se pudo imprimir: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun saveToAlbum(doc: ScanDocument) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val pageFiles = doc.dir.listFiles { f -> f.name.startsWith("page_") && f.name.endsWith(".jpg") }
                    ?.sortedBy { it.name } ?: emptyList()
                val source = pageFiles.firstOrNull() ?: doc.thumbFile
                if (source == null) throw Exception("Sin imágenes")
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "${doc.name}.jpg")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/ClearScanner")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw Exception("No se pudo crear imagen")
                resolver.openOutputStream(uri)?.use { out ->
                    source.inputStream().use { it.copyTo(out) }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, tr("Guardado en el álbum"), Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Error al guardar en álbum: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun renameDocument(doc: ScanDocument, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        try {
            val dest = File(doc.dir.parentFile, clean)
            if (dest.exists()) {
                Toast.makeText(context, tr("Ya existe un documento con ese nombre"), Toast.LENGTH_SHORT).show()
                return
            }
            if (doc.dir.renameTo(dest)) {
                refresh()
                Toast.makeText(context, tr("Nombre cambiado"), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, tr("No se pudo renombrar"), Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun moveDocument(doc: ScanDocument, destFolder: File) {
        try {
            val dest = File(destFolder, doc.dir.name)
            if (dest.exists()) {
                Toast.makeText(context, tr("Ya existe en esa carpeta"), Toast.LENGTH_SHORT).show()
                return
            }
            if (doc.dir.renameTo(dest)) {
                refresh()
                Toast.makeText(context, tr("Movido"), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, tr("No se pudo mover"), Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun insertBlankPageIntoDocument(doc: ScanDocument) {
        try {
            val existing = doc.dir.listFiles { f -> f.name.startsWith("page_") && f.name.endsWith(".jpg") }?.size ?: 0
            val blank = Bitmap.createBitmap(1240, 1754, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(blank)
            canvas.drawColor(android.graphics.Color.WHITE)
            val out = File(doc.dir, "page_${existing + 1}.jpg")
            FileOutputStream(out).use { blank.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            blank.recycle()
            // Regenerate PDF
            val pagesNow = doc.dir.listFiles { f -> f.name.startsWith("page_") && f.name.endsWith(".jpg") }
                ?.sortedBy { it.name } ?: emptyList()
            val pdfFile = File(doc.dir, "output.pdf")
            PdfGenerator.createPdf(pagesNow, pdfFile)
            Toast.makeText(context, tr("Página en blanco insertada"), Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    // Ajustes del PDF del documento (detalle): tamaño, orientación y escala.
    // Aplica los ajustes regenerando el PDF del documento.
    val settingsDoc = pdfSettingsDoc
    if (settingsDoc != null) {
        PdfSettingsDialog(
            initialSizeName = appSettings.pageSize,
            initialOrientation = runCatching { PdfGenerator.Orientation.valueOf(appSettings.orientation) }.getOrDefault(PdfGenerator.Orientation.Auto),
            initialScale = if (appSettings.scaleMode == "Adaptar a página entera") PdfGenerator.ScaleMode.FitPage else PdfGenerator.ScaleMode.FitWidthOrHeight,
            onDismiss = { pdfSettingsDoc = null },
            onApply = { size, orientation, scale ->
                appSettings.pageSize = size.name
                appSettings.orientation = orientation.name
                appSettings.scaleMode = if (scale == PdfGenerator.ScaleMode.FitPage) "Adaptar a página entera" else "Adaptar a anchura o altura"
                pdfSettingsDoc = null
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val pagesNow = settingsDoc.dir.listFiles { f -> f.name.startsWith("page_") && f.name.endsWith(".jpg") }
                            ?.sortedBy { it.name } ?: emptyList()
                        if (pagesNow.isNotEmpty()) {
                            PdfGenerator.createPdf(pagesNow, File(settingsDoc.dir, "output.pdf"), size, orientation, scale, PdfGenerator.Quality.Actual)
                        }
                    } catch (_: Exception) { }
                    withContext(Dispatchers.Main) {
                        refresh()
                        selectedDocument = documents.firstOrNull { it.dir.absolutePath == settingsDoc.dir.absolutePath }
                        Toast.makeText(context, tr("PDF actualizado"), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }

    if (renameTarget != null) {
        var newName by remember { mutableStateOf(renameTarget!!.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(tr("Cambiar nombre")) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(tr("Nombre")) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    renameDocument(renameTarget!!, newName)
                    renameTarget = null
                }) { Text(tr("Guardar")) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text(tr("Cancelar")) }
            }
        )
    }

    if (moveTarget != null) {
        val root = rootDir()
        val folders = remember {
            root.listFiles { f -> f.isDirectory }?.filter { it.absolutePath != moveTarget!!.dir.absolutePath } ?: emptyList()
        }
        AlertDialog(
            onDismissRequest = { moveTarget = null },
            title = { Text(tr("Mover a carpeta")) },
            text = {
                Column {
                    if (folders.isEmpty()) {
                        Text(tr("No hay carpetas. Crea una con Nueva carpeta."))
                    } else {
                        folders.forEach { folder ->
                            TextButton(onClick = {
                                moveDocument(moveTarget!!, folder)
                                moveTarget = null
                            }) { Text(folder.name) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { moveTarget = null }) { Text(tr("Cerrar")) } }
        )
    }

    if (showSortDialog) {
        AlertDialog(
            onDismissRequest = { showSortDialog = false },
            title = { Text(tr("Ordenar documentos por")) },
            text = {
                Column {
                    SortMode.entries.forEach { mode ->
                        val label = when (mode) {
                            SortMode.FechaCreacionAsc -> "Fecha de creación ascendente"
                            SortMode.FechaCreacionDesc -> "Fecha de creación descendente"
                            SortMode.FechaModificacionAsc -> "Fecha de modificación ascendente"
                            SortMode.FechaModificacionDesc -> "Fecha de modificación descendente"
                            SortMode.NombreAsc -> "Nombre ascendente"
                            SortMode.NombreDesc -> "Nombre descendente"
                        }
                        TextButton(onClick = {
                            sortMode = mode
                            showSortDialog = false
                        }) { Text(label) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSortDialog = false }) { Text(tr("Cerrar")) } }
        )
    }

    var folderName by remember { mutableStateOf("") }
    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text(tr("Nueva carpeta")) },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text(tr("Nombre de la carpeta")) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = folderName.trim()
                    if (name.isNotEmpty()) {
                        File(currentDir(), name).mkdirs()
                        refresh()
                        Toast.makeText(context, "Carpeta creada: $name", Toast.LENGTH_SHORT).show()
                    }
                    folderName = ""
                    showNewFolderDialog = false
                }) { Text(tr("Crear")) }
            },
            dismissButton = {
                TextButton(onClick = { folderName = ""; showNewFolderDialog = false }) { Text(tr("Cancelar")) }
            }
        )
    }

    if (showOcrProgress) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text(tr("Extrayendo texto…")) },
            text = {
                Column {
                    LinearProgressIndicator(
                        progress = { ocrProgress },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(ocrProgressText)
                }
            },
            confirmButton = { }
        )
    }

    if (showOcrDialog) {
        AlertDialog(
            onDismissRequest = { showOcrDialog = false },
            title = { Text("Texto OCR — $ocrTitle") },
            text = {
                Column {
                    Text(
                        ocrText.ifBlank { "(Sin texto detectado)" },
                        modifier = Modifier.height(300.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    shareText(ocrText, ocrTitle)
                }) { Text(tr("Compartir")) }
            },
            dismissButton = {
                TextButton(onClick = { showOcrDialog = false }) { Text(tr("Cerrar")) }
            }
        )
    }

    androidx.compose.material3.ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            androidx.compose.material3.ModalDrawerSheet {
                Column(modifier = Modifier.fillMaxSize().padding(vertical = 16.dp)) {
                    Text(
                        "ClearScanner",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    Text(
                        "Versión 2.0.9",
                        color = androidx.compose.ui.graphics.Color.Gray,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                    Divider()
                    val drawerItems = listOf(
                        Triple("Configuración", Icons.Default.Settings) { screen = Screen.Settings },
                        Triple("Herramientas IA", Icons.Default.Tune) { screen = Screen.AiTools },
                        Triple("Copia de seguridad", Icons.Default.Backup) { screen = Screen.Backup },
                        Triple("Papelera", Icons.Default.Delete) { screen = Screen.Trash },
                        Triple("Tutorial", Icons.Default.MenuBook) { screen = Screen.Tutorial },
                        Triple("¡Me encanta esta app!", Icons.Default.Favorite) { openUrl("https://github.com/bash-666/ClearScanner") },
                        Triple("Contacto", Icons.Default.Mail) { openUrl("https://github.com/bash-666/ClearScanner/issues") },
                        Triple("Acerca de", Icons.Default.Info) { screen = Screen.About }
                    )
                    drawerItems.forEach { (label, icon, action) ->
                        androidx.compose.material3.NavigationDrawerItem(
                            label = { Text(label) },
                            icon = { Icon(icon, contentDescription = label) },
                            selected = false,
                            onClick = {
                                drawerScope.launch { drawerState.close() }
                                action()
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        },
        gesturesEnabled = screen == Screen.Home
    ) {
    Scaffold(
        topBar = {
            if (screen == Screen.Home) {
            TopAppBar(
                title = {
                    if (searchActive) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(tr("Buscar...")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(currentFolder?.name ?: "Mis documentos")
                    }
                },
                navigationIcon = {
                    if (currentFolder != null && screen == Screen.Home) {
                        IconButton(onClick = {
                            val parent = currentFolder!!.parentFile
                            currentFolder = if (parent != null && parent.absolutePath.startsWith(rootDir().absolutePath) && parent.absolutePath != rootDir().absolutePath) parent else null
                            refresh()
                        }) { Icon(Icons.Default.ArrowBack, contentDescription = "Atrás") }
                    } else if (screen == Screen.Home) {
                        IconButton(onClick = {
                            drawerScope.launch { drawerState.open() }
                        }) { Icon(Icons.Default.Menu, contentDescription = "Menú") }
                    }
                },
                actions = {
                    if (screen == Screen.Home) {
                        IconButton(onClick = {
                            searchActive = !searchActive
                            if (!searchActive) searchQuery = ""
                        }) {
                            Icon(if (searchActive) Icons.Default.Close else Icons.Default.Search, contentDescription = "Buscar")
                        }
                        var menuOpen by remember { mutableStateOf(false) }
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Más opciones")
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text(if (selectionMode) "Salir de selección" else "Seleccionar") },
                                    leadingIcon = { Icon(Icons.Default.Check, contentDescription = null) },
                                    onClick = {
                                        selectionMode = !selectionMode
                                        selected.clear()
                                        menuOpen = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (gridView) "Ver lista" else "Ver cuadrícula") },
                                    leadingIcon = { Icon(Icons.Default.Menu, contentDescription = null) },
                                    onClick = {
                                        gridView = !gridView
                                        menuOpen = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(tr("Ordenar")) },
                                    leadingIcon = { Icon(Icons.Default.Menu, contentDescription = null) },
                                    onClick = {
                                        showSortDialog = true
                                        menuOpen = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(tr("Importar PDF")) },
                                    leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                                    onClick = {
                                        importPdfLauncher.launch(arrayOf("application/pdf"))
                                        menuOpen = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(tr("Importar imágenes")) },
                                    leadingIcon = { Icon(Icons.Default.PhotoLibrary, contentDescription = null) },
                                    onClick = {
                                        importImagesLauncher.launch(arrayOf("image/*"))
                                        menuOpen = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(tr("Nueva carpeta")) },
                                    leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null) },
                                    onClick = {
                                        showNewFolderDialog = true
                                        menuOpen = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(tr("Insertar página en blanco")) },
                                    leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                                    onClick = {
                                        pages.clear()
                                        insertBlankPage()
                                        screen = Screen.Edit
                                        menuOpen = false
                                    }
                                )
                            }
                        }
                    }
                }
            )
            }
        },
        bottomBar = {
            if (screen == Screen.Home) {
                if (selectionMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${selected.size} seleccionados")
                        OutlinedButton(onClick = {
                            val toDelete = documents.filter { selected.contains(it.dir.absolutePath + "|" + it.name) }
                            deleteDocuments(toDelete)
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Eliminar"))
                        }
                        OutlinedButton(onClick = {
                            selectionMode = false
                            selected.clear()
                        }) { Text(tr("Cancelar")) }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Button(
                            onClick = { importImagesLauncher.launch(arrayOf("image/*")) },
                            modifier = Modifier.weight(1f).height(56.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = "Importar imágenes")
                            Spacer(Modifier.width(8.dp))
                            Text(tr("Importar"))
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                pages.clear()
                                openCamera()
                            },
                            modifier = Modifier.weight(1f).height(56.dp)
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = "Escanear")
                            Spacer(Modifier.width(8.dp))
                            Text(tr("Escanear"))
                        }
                    }
                }
            }
        }
    ) { padding ->
        when (screen) {
            Screen.Home -> HomeContent(
                padding = padding,
                documents = documents,
                gridView = gridView,
                selectionMode = selectionMode,
                selected = selected,
                isProcessing = isProcessing,
                onOpenFolder = { doc ->
                    if (doc.isFolder) {
                        currentFolder = doc.dir
                        refresh()
                    }
                },
                onShare = { doc -> doc.pdfFile?.let { sharePdf(it) } },
                onDelete = { doc -> deleteDocuments(listOf(doc)) },
                onOcr = { doc -> runOcrForDocument(doc) },
                onPreview = { doc -> selectedDocument = doc; screen = Screen.DocumentDetail },
                onEmail = { doc -> sendEmail(doc) },
                onPrint = { doc -> printPdf(doc) },
                onSaveAlbum = { doc -> saveToAlbum(doc) },
                onSaveStorage = { doc -> saveDoc = doc; screen = Screen.SaveToStorage },
                onRename = { doc -> renameTarget = doc },
                onMove = { doc -> moveTarget = doc },
                onToggleSelect = { doc ->
                    val key = doc.dir.absolutePath + "|" + doc.name
                    if (selected.contains(key)) selected.remove(key) else selected.add(key)
                }
            )
            Screen.Camera -> CameraScreen(
                padding = padding,
                onBack = { screen = if (pages.isEmpty()) Screen.Home else Screen.Edit },
                onCaptured = { file ->
                    pendingCaptureFile = file
                    screen = Screen.EdgeAdjust
                }
            )
            Screen.EdgeAdjust -> {
                val file = pendingCaptureFile
                if (file == null) {
                    LaunchedEffect(Unit) { screen = Screen.Home }
                } else {
                    EdgeAdjustScreen(
                        imageFile = file,
                        onConfirm = { cropped ->
                            val idx = edgeAdjustPageIndex
                            if (importTargetDoc != null) {
                                pages.clear()
                                pages.add(cropped)
                                saveTargetDoc = importTargetDoc
                                importTargetDoc = null
                                edgeAdjustPageIndex = null
                                pendingCaptureFile = null
                                screen = Screen.Edit
                            } else if (idx != null && idx < pages.size) {
                                pages[idx] = cropped
                                edgeAdjustPageIndex = null
                                pendingCaptureFile = null
                                screen = Screen.Edit
                            } else {
                                pages.add(cropped)
                                edgeAdjustPageIndex = null
                                pendingCaptureFile = null
                                screen = Screen.Edit
                            }
                        },
                        onCancel = {
                            val idx = edgeAdjustPageIndex
                            edgeAdjustPageIndex = null
                            pendingCaptureFile = null
                            if (importTargetDoc != null) {
                                if (importQueue.isNotEmpty()) {
                                    pendingCaptureFile = importQueue.first()
                                    importQueue = importQueue.drop(1)
                                    screen = Screen.EdgeAdjust
                                } else {
                                    importTargetDoc = null
                                    screen = Screen.DocumentDetail
                                }
                            } else {
                                screen = if (idx != null) Screen.Edit else Screen.Home
                            }
                        }
                    )
                }
            }
            Screen.Edit -> EditScreen(
                padding = padding,
                pages = pages,
                filterMode = filterMode,
                isBlackWhite = isBlackWhite,
                originalBackup = originalBackup,
                isProcessing = isProcessing,
                onBack = {
                    pages.clear()
                    originalBackup.clear()
                    if (saveTargetDoc != null) {
                        saveTargetDoc = null
                        importTargetDoc = null
                        importQueue = emptyList()
                        screen = Screen.DocumentDetail
                    } else {
                        screen = Screen.Home
                    }
                },
                onAddPhoto = { openCamera() },
                onImport = { importImagesLauncher.launch(arrayOf("image/*")) },
                onInsertBlank = { insertBlankPage() },
                onRemoveLast = { if (pages.isNotEmpty()) pages.removeAt(pages.lastIndex) },
                onFilter = { applyFilter(it) },
                onToggleBlackWhite = { toggleBlackWhite() },
                onAutoCrop = { autoCropAll() },
                onAdjustEdges = { index ->
                    if (index < pages.size) {
                        edgeAdjustPageIndex = index
                        pendingCaptureFile = pages[index]
                        screen = Screen.EdgeAdjust
                    }
                },
                onOcr = { runOcrForPages() },
                onSave = { saveDocument() }
            )
            Screen.PdfPreview -> {
                val doc = previewDoc
                if (doc == null) {
                    LaunchedEffect(Unit) { screen = Screen.Home }
                } else {
                    PdfPreviewScreen(
                        doc = doc,
                        onBack = { screen = Screen.Home },
                        onShare = { sharePdf(doc) },
                        onPdfChanged = { refresh() }
                    )
                }
            }
            Screen.Settings -> {
                SettingsScreen(
                    settings = appSettings,
                    onBack = { screen = Screen.Home },
                    onOpenCameraInfo = { screen = Screen.CameraInfo },
                    onOpenStorage = { screen = Screen.Storage }
                )
            }
            Screen.AiTools -> {
                AiToolsScreen(
                    settings = appSettings,
                    onBack = { screen = Screen.Home }
                )
            }
            Screen.SaveToStorage -> {
                val doc = saveDoc
                if (doc == null) {
                    LaunchedEffect(Unit) { screen = Screen.Home }
                } else {
                    SaveToStorageScreen(
                        doc = doc,
                        onBack = { screen = if (selectedDocument != null) Screen.DocumentDetail else Screen.Home }
                    )
                }
            }
            Screen.CameraInfo -> {
                CameraInfoScreen(onBack = { screen = Screen.Settings })
            }
            Screen.Storage -> {
                StorageScreen(onBack = { screen = Screen.Settings })
            }
            Screen.Backup -> {
                BackupScreen(
                    scansDir = rootDir(),
                    onBack = { screen = Screen.Home }
                )
            }
            Screen.Trash -> {
                TrashScreen(
                    trashDir = trashDir(),
                    onBack = { screen = Screen.Home },
                    onRestore = { file ->
                        val dest = File(rootDir(), file.name)
                        if (dest.exists()) dest.deleteRecursively()
                        file.renameTo(dest)
                        refresh()
                        Toast.makeText(context, tr("Restaurado"), Toast.LENGTH_SHORT).show()
                    },
                    onDeleteForever = { refresh() },
                    onEmptyTrash = { refresh() }
                )
            }
            Screen.Tutorial -> {
                TutorialScreen(onBack = { screen = Screen.Home })
            }
            Screen.About -> {
                AboutScreen(version = "2.0.9", onBack = { screen = Screen.Home })
            }
            Screen.DocumentDetail -> {
                val doc = selectedDocument
                if (doc == null) {
                    LaunchedEffect(Unit) { screen = Screen.Home }
                } else {
                    DocumentDetailScreen(
                        doc = doc,
                        onBack = { screen = Screen.Home },
                        onPreviewPdf = { previewPdf(doc) },
                        onShare = { doc.pdfFile?.let { sharePdf(it) } },
                        onEmail = { sendEmail(doc) },
                        onPrint = { printPdf(doc) },
                        onSaveAlbum = { saveToAlbum(doc) },
                        onSaveStorage = { saveDoc = doc; screen = Screen.SaveToStorage },
                        onRename = { renameTarget = doc },
                        onImportPdf = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                        onImportImages = { importImagesLauncher.launch(arrayOf("image/*")) },
                        onInsertBlank = {
                            insertBlankPageIntoDocument(doc)
                            refresh()
                        },
                        onOpenPage = { index ->
                            viewerDoc = doc
                            viewerPageIndex = index
                            screen = Screen.PdfViewer
                        },
                        onScanNew = {
                            pages.clear()
                            openCamera()
                        },
                        onOcr = { runOcrForDocument(doc) },
                        onDeletePages = { files ->
                            files.forEach { it.delete() }
                            val remaining = doc.dir.listFiles { f -> f.name.startsWith("page_") && f.name.endsWith(".jpg") }
                                ?.sortedBy { it.name } ?: emptyList()
                            if (remaining.isNotEmpty()) {
                                PdfGenerator.createPdf(remaining, File(doc.dir, "output.pdf"))
                                val bmp = decodeScaled(remaining.first(), 400)
                                if (bmp != null) {
                                    FileOutputStream(File(doc.dir, "thumb.jpg")).use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                                    bmp.recycle()
                                }
                            } else {
                                File(doc.dir, "output.pdf").delete()
                                File(doc.dir, "thumb.jpg").delete()
                            }
                            refresh()
                            selectedDocument = documents.firstOrNull { it.dir.absolutePath == doc.dir.absolutePath }
                            Toast.makeText(context, tr("Páginas eliminadas"), Toast.LENGTH_SHORT).show()
                        },
                        onPdfSettings = { pdfSettingsDoc = doc }
                    )
                }
            }
            Screen.PdfViewer -> {
                val doc = viewerDoc
                if (doc == null) {
                    LaunchedEffect(Unit) { screen = Screen.Home }
                } else {
                    PdfViewerScreen(
                        doc = doc,
                        initialPage = viewerPageIndex,
                        onBack = { screen = Screen.DocumentDetail },
                        onCrop = { pageFile ->
                            etiquetaPageFile = pageFile
                            screen = Screen.Etiqueta
                        },
                        onEdit = { pageFile ->
                            etiquetaPageFile = pageFile
                            screen = Screen.Etiqueta
                        },
                        onOcr = { runOcrForDocument(doc) },
                        onShare = { doc.pdfFile?.let { sharePdf(it) } },
                        onEmail = { sendEmail(doc) },
                        onPrint = { printPdf(doc) },
                        onSaveAlbum = { saveToAlbum(doc) },
                        onSaveStorage = { saveDoc = doc; screen = Screen.SaveToStorage }
                    )
                }
            }
            Screen.Etiqueta -> {
                val file = etiquetaPageFile
                if (file == null) {
                    LaunchedEffect(Unit) { screen = Screen.PdfViewer }
                } else {
                    EtiquetaScreen(
                        pageFile = file,
                        onBack = { screen = Screen.PdfViewer },
                        onDone = {
                            // The signature/pen strokes are saved into the page JPG,
                            // but the PDF still has the old page. Regenerate it so
                            // the signature shows in every preview and in the export.
                            val doc = viewerDoc
                            if (doc != null) {
                                CoroutineScope(Dispatchers.IO).launch {
                                    try {
                                        val pageFiles = doc.dir.listFiles { f -> f.name.startsWith("page_") && f.name.endsWith(".jpg") }
                                            ?.sortedBy { it.name } ?: emptyList()
                                        if (pageFiles.isNotEmpty()) {
                                            PdfGenerator.createPdf(pageFiles, File(doc.dir, "output.pdf"))
                                        }
                                    } catch (_: Exception) { }
                                    withContext(Dispatchers.Main) {
                                        refresh()
                                        selectedDocument = documents.firstOrNull { it.dir.absolutePath == doc.dir.absolutePath }
                                        screen = Screen.PdfViewer
                                    }
                                }
                            } else {
                                screen = Screen.PdfViewer
                            }
                        },
                        signatureFile = pendingSignature,
                        onSignatureConsumed = { pendingSignature = null },
                        onCreateSignature = { screen = Screen.Signature },
                        scannedPages = documents.flatMap { d ->
                            d.dir.listFiles { f -> f.name.startsWith("page_") && f.name.endsWith(".jpg") }?.toList() ?: emptyList()
                        }
                    )
                }
            }
            Screen.Signature -> {
                SignatureScreen(
                    onBack = { screen = Screen.Etiqueta },
                    onDone = { file ->
                        pendingSignature = file
                        screen = Screen.Etiqueta
                    }
                )
            }
        }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PdfSettingsDialog(
    initialSizeName: String,
    initialOrientation: PdfGenerator.Orientation,
    initialScale: PdfGenerator.ScaleMode,
    onDismiss: () -> Unit,
    onApply: (PdfPageSize, PdfGenerator.Orientation, PdfGenerator.ScaleMode) -> Unit
) {
    var selectedSize by remember { mutableStateOf(PdfGenerator.PAGE_SIZES.firstOrNull { it.name == initialSizeName } ?: PdfGenerator.PAGE_SIZES[1]) }
    var selectedOrientation by remember { mutableStateOf(initialOrientation) }
    var selectedScale by remember { mutableStateOf(initialScale) }
    var sizeMenuOpen by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Ajustes del PDF")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Tamaño de página", style = MaterialTheme.typography.labelMedium)
                Box {
                    TextButton(onClick = { sizeMenuOpen = true }) {
                        Text(selectedSize.name)
                    }
                    DropdownMenu(expanded = sizeMenuOpen, onDismissRequest = { sizeMenuOpen = false }) {
                        PdfGenerator.PAGE_SIZES.forEach { size ->
                            DropdownMenuItem(
                                text = { Text(size.name) },
                                onClick = { selectedSize = size; sizeMenuOpen = false }
                            )
                        }
                    }
                }
                Text("Orientación", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(PdfGenerator.Orientation.Auto, PdfGenerator.Orientation.Vertical, PdfGenerator.Orientation.Horizontal).forEach { o ->
                        TextButton(
                            onClick = { selectedOrientation = o },
                            modifier = Modifier.background(
                                if (selectedOrientation == o) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else androidx.compose.ui.graphics.Color.Transparent,
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
                            )
                        ) { Text(o.name) }
                    }
                }
                Text("Escala", style = MaterialTheme.typography.labelMedium)
                Column {
                    listOf(
                        PdfGenerator.ScaleMode.FitPage to "Adaptar a página entera",
                        PdfGenerator.ScaleMode.FitWidthOrHeight to "Adaptar a anchura o altura"
                    ).forEach { (mode, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { selectedScale = mode }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.material3.RadioButton(
                                selected = selectedScale == mode,
                                onClick = { selectedScale = mode }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(label)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(selectedSize, selectedOrientation, selectedScale) }) {
                Text(tr("Aplicar"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Cancelar")) }
        }
    )
}

// Image with pinch-to-zoom (1x-5x) and double-tap to zoom in/out.
// Used by the page viewer and the edit preview.
@Composable
private fun ZoomableImage(
    bitmap: androidx.compose.ui.graphics.ImageBitmap,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    var scale by remember(bitmap) { mutableStateOf(1f) }
    var offset by remember(bitmap) { mutableStateOf(Offset.Zero) }
    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 5f)
                    scale = newScale
                    offset = if (newScale <= 1f) Offset.Zero else offset + pan
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
            contentScale = ContentScale.Fit
        )
    }
}

// Signature scan: white paper becomes transparent so only the ink stays.
private fun makeWhiteTransparent(src: Bitmap, threshold: Int = 235): Bitmap {
    val scaled = if (maxOf(src.width, src.height) > 800) {
        val s = 800f / maxOf(src.width, src.height)
        Bitmap.createScaledBitmap(src, (src.width * s).toInt(), (src.height * s).toInt(), true)
    } else {
        src
    }
    val out = scaled.copy(Bitmap.Config.ARGB_8888, true)
    val pixels = IntArray(out.width * out.height)
    out.getPixels(pixels, 0, out.width, 0, 0, out.width, out.height)
    for (i in pixels.indices) {
        val px = pixels[i]
        if (android.graphics.Color.red(px) > threshold &&
            android.graphics.Color.green(px) > threshold &&
            android.graphics.Color.blue(px) > threshold
        ) {
            pixels[i] = 0
        }
    }
    out.setPixels(pixels, 0, out.width, 0, 0, out.width, out.height)
    return out
}

// Text sticker: renders the typed text into a bitmap.
private fun textBitmap(text: String, sizePx: Float, color: Int): Bitmap {
    val paint = android.graphics.Paint().apply {
        this.color = color
        textSize = sizePx
        isAntiAlias = true
    }
    val w = (paint.measureText(text) + 16).toInt().coerceAtLeast(10)
    val fm = paint.fontMetrics
    val h = (fm.bottom - fm.top + 16).toInt().coerceAtLeast(10)
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(out)
    canvas.drawText(text, 8f, -fm.top + 8f, paint)
    return out
}

// La cámara del sistema guarda la orientación en EXIF y la app decodifica
// sin aplicarla, así que la foto podía salir girada. Normaliza el archivo
// para que el ajuste del borde lo vea derecho.
private fun normalizePhotoOrientation(file: File) {
    try {
        val exif = android.media.ExifInterface(file.absolutePath)
        val orientation = exif.getAttributeInt(
            android.media.ExifInterface.TAG_ORIENTATION,
            android.media.ExifInterface.ORIENTATION_NORMAL
        )
        val degrees = when (orientation) {
            android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return
        val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return
        val matrix = android.graphics.Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
        FileOutputStream(file).use { rotated.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        bmp.recycle()
        rotated.recycle()
        exif.setAttribute(
            android.media.ExifInterface.TAG_ORIENTATION,
            android.media.ExifInterface.ORIENTATION_NORMAL.toString()
        )
        exif.saveAttributes()
    } catch (_: Exception) { }
}

private fun decodeScaled(file: File, maxDim: Int): Bitmap? {
    return try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
        // inSampleSize solo baja en potencias de 2: una foto de 3264px pedida
        // a 1600px quedaba en 816px y por eso todo se veía suave en la app.
        // Ahora se muestrea sin bajar de maxDim y se escala exacto a maxDim.
        var sample = 1
        while (maxOf(opts.outWidth, opts.outHeight) / (sample * 2) >= maxDim) sample *= 2
        val o2 = BitmapFactory.Options().apply { inSampleSize = sample }
        val sampled = BitmapFactory.decodeFile(file.absolutePath, o2) ?: return null
        val longest = maxOf(sampled.width, sampled.height)
        if (longest <= maxDim) return sampled
        val scale = maxDim.toFloat() / longest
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

private fun formatSize(bytes: Long): String {
    return when {
        bytes >= 1024 * 1024 -> String.format(Locale.getDefault(), "%.2f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024 -> String.format(Locale.getDefault(), "%.0f KB", bytes / 1024.0)
        else -> "$bytes B"
    }
}

// Borra los archivos temporales de sesiones anteriores. Cada escaneo
// deja varios (captura, recorte, respaldo del filtro...) de 1-3 MB y
// nunca se borraban, por eso la caché crecía sin parar. Se hace al
// abrir la app, cuando no hay ningún flujo en curso.
private fun cleanTempFiles(context: android.content.Context) {
    try {
        val cache = context.cacheDir ?: return
        val prefixes = listOf("cropped_", "post_", "firma_", "wm_", "save_", "backup_")
        cache.listFiles()?.forEach { f ->
            if (!f.isDirectory && prefixes.any { f.name.startsWith(it) }) f.delete()
        }
        java.io.File(cache, "pages").listFiles()?.forEach { it.deleteRecursively() }
    } catch (_: Exception) { }
}

private fun formatDate(ts: Long): String {
    return SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(ts))
}

@Composable
private fun HomeContent(
    padding: PaddingValues,
    documents: List<ScanDocument>,
    gridView: Boolean,
    selectionMode: Boolean,
    selected: List<String>,
    isProcessing: Boolean,
    onOpenFolder: (ScanDocument) -> Unit,
    onShare: (ScanDocument) -> Unit,
    onDelete: (ScanDocument) -> Unit,
    onOcr: (ScanDocument) -> Unit,
    onPreview: (ScanDocument) -> Unit,
    onEmail: (ScanDocument) -> Unit,
    onPrint: (ScanDocument) -> Unit,
    onSaveAlbum: (ScanDocument) -> Unit,
    onSaveStorage: (ScanDocument) -> Unit,
    onRename: (ScanDocument) -> Unit,
    onMove: (ScanDocument) -> Unit,
    onToggleSelect: (ScanDocument) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(padding)) {
        if (isProcessing) {
            Text(
                "Procesando...",
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        if (documents.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Sin documentos", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Toca Escanear o Importar para crear tu primer documento.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else if (gridView) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize().padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(documents, key = { it.dir.absolutePath + "|" + it.name }) { doc ->
                    GridDocCard(
                        doc = doc,
                        selectionMode = selectionMode,
                        selected = selected.contains(doc.dir.absolutePath + "|" + doc.name),
                        onClick = {
                            if (selectionMode) onToggleSelect(doc)
                            else if (doc.isFolder) onOpenFolder(doc)
                            else onShare(doc)
                        },
                        onToggleSelect = { onToggleSelect(doc) }
                    )
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(documents, key = { it.dir.absolutePath + "|" + it.name }) { doc ->
                    ListDocRow(
                        doc = doc,
                        selectionMode = selectionMode,
                        selected = selected.contains(doc.dir.absolutePath + "|" + doc.name),
                        onClick = {
                            if (selectionMode) onToggleSelect(doc)
                            else if (doc.isFolder) onOpenFolder(doc)
                            else onPreview(doc)
                        },
                        onShare = { onShare(doc) },
                        onDelete = { onDelete(doc) },
                        onOcr = { onOcr(doc) },
                        onPreview = { onPreview(doc) },
                        onEmail = { onEmail(doc) },
                        onPrint = { onPrint(doc) },
                        onSaveAlbum = { onSaveAlbum(doc) },
                        onSaveStorage = { onSaveStorage(doc) },
                        onRename = { onRename(doc) },
                        onMove = { onMove(doc) },
                        onToggleSelect = { onToggleSelect(doc) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GridDocCard(
    doc: ScanDocument,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onToggleSelect: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                if (doc.isFolder) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(48.dp))
                    }
                } else if (doc.thumbFile != null) {
                    val bmp = remember(doc.thumbFile.absolutePath + doc.thumbFile.lastModified()) {
                        decodeScaled(doc.thumbFile, 400)
                    }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = doc.name,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(48.dp))
                        }
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(48.dp))
                    }
                }
                if (selectionMode) {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = { onToggleSelect() },
                        modifier = Modifier.align(Alignment.TopStart)
                    )
                }
                if (doc.pageCount > 0) {
                    Text(
                        "${doc.pageCount}",
                        modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).background(MaterialTheme.colorScheme.surface).padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(doc.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(formatSize(doc.sizeBytes), style = MaterialTheme.typography.bodySmall)
            Text(formatDate(doc.createdAt), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ListDocRow(
    doc: ScanDocument,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onOcr: () -> Unit,
    onPreview: () -> Unit,
    onEmail: () -> Unit,
    onPrint: () -> Unit,
    onSaveAlbum: () -> Unit,
    onSaveStorage: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onToggleSelect: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionMode) {
            Checkbox(checked = selected, onCheckedChange = { onToggleSelect() })
            Spacer(Modifier.width(8.dp))
        }
        Box(modifier = Modifier.size(width = 72.dp, height = 54.dp)) {
            if (doc.isFolder) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(32.dp))
                }
            } else if (doc.thumbFile != null) {
                val bmp = remember(doc.thumbFile.absolutePath + doc.thumbFile.lastModified()) {
                    decodeScaled(doc.thumbFile, 300)
                }
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = doc.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Description, contentDescription = null)
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Description, contentDescription = null)
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(doc.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatSize(doc.sizeBytes), style = MaterialTheme.typography.bodySmall)
                if (doc.pageCount > 0) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "${doc.pageCount}",
                        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 6.dp, vertical = 1.dp),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            Text(formatDate(doc.createdAt), style = MaterialTheme.typography.bodySmall)
        }
        if (!selectionMode) {
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Opciones")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (doc.isFolder) {
                        DropdownMenuItem(text = { Text(tr("Abrir")) }, leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null) }, onClick = { menuOpen = false; onClick() })
                        DropdownMenuItem(text = { Text(tr("Cambiar nombre")) }, leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) }, onClick = { menuOpen = false; onRename() })
                        DropdownMenuItem(text = { Text(tr("Eliminar")) }, leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) }, onClick = { menuOpen = false; onDelete() })
                    } else {
                        DropdownMenuItem(text = { Text(tr("Vista previa de PDF")) }, leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) }, onClick = { menuOpen = false; onPreview() })
                        DropdownMenuItem(text = { Text(tr("Compartir")) }, leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) }, onClick = { menuOpen = false; onShare() })
                        DropdownMenuItem(text = { Text(tr("Enviar correo")) }, leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) }, onClick = { menuOpen = false; onEmail() })
                        DropdownMenuItem(text = { Text(tr("Imprimir")) }, leadingIcon = { Icon(Icons.Default.Print, contentDescription = null) }, onClick = { menuOpen = false; onPrint() })
                        DropdownMenuItem(text = { Text(tr("Guardar en el álbum")) }, leadingIcon = { Icon(Icons.Default.PhotoLibrary, contentDescription = null) }, onClick = { menuOpen = false; onSaveAlbum() })
                        DropdownMenuItem(text = { Text(tr("Guardar en almacenamiento")) }, leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null) }, onClick = { menuOpen = false; onSaveStorage() })
                        DropdownMenuItem(text = { Text(tr("Cambiar nombre")) }, leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) }, onClick = { menuOpen = false; onRename() })
                        DropdownMenuItem(text = { Text(tr("Mover")) }, leadingIcon = { Icon(Icons.Default.ArrowForward, contentDescription = null) }, onClick = { menuOpen = false; onMove() })
                        DropdownMenuItem(text = { Text(tr("Eliminar")) }, leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) }, onClick = { menuOpen = false; onDelete() })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditScreen(
    padding: PaddingValues,
    pages: List<File>,
    filterMode: FilterMode,
    isBlackWhite: Boolean,
    originalBackup: Map<String, File>,
    isProcessing: Boolean,
    onBack: () -> Unit,
    onAddPhoto: () -> Unit,
    onImport: () -> Unit,
    onInsertBlank: () -> Unit,
    onRemoveLast: () -> Unit,
    onFilter: (FilterMode) -> Unit,
    onToggleBlackWhite: () -> Unit,
    onAutoCrop: () -> Unit,
    onAdjustEdges: (Int) -> Unit,
    onOcr: () -> Unit,
    onSave: () -> Unit
) {
    val context = LocalContext.current
    var selectedPage by remember { mutableStateOf(0) }
    var showAdjust by remember { mutableStateOf(false) }
    var showEraser by remember { mutableStateOf(false) }
    var brightness by remember { mutableStateOf(0) }
    var contrast by remember { mutableStateOf(0) }
    var saturation by remember { mutableStateOf(0) }
    val undoStack = remember { mutableListOf<Bitmap>() }
    val redoStack = remember { mutableListOf<Bitmap>() }

    if (selectedPage >= pages.size && pages.isNotEmpty()) {
        selectedPage = pages.size - 1
    }

    fun rotateCurrentPage(degrees: Float) {
        if (pages.isEmpty()) return
        val idx = selectedPage.coerceIn(0, pages.size - 1)
        val file = pages[idx]
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return@launch
                val rotated = com.clearscanner.app.scanner.PerspectiveCropper.rotate(bmp, degrees)
                bmp.recycle()
                val out = File(file.parentFile, "page_${System.currentTimeMillis()}.jpg")
                FileOutputStream(out).use { rotated.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                rotated.recycle()
                withContext(Dispatchers.Main) {
                    // Replace in list via callback hack: remove and insert at same index
                    // pages is List<File> (read-only view of StateList), cast to MutableList
                    @Suppress("UNCHECKED_CAST")
                    val mutablePages = pages as? MutableList<File>
                    mutablePages?.let {
                        it[idx] = out
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Error al girar: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun applyAdjustmentsToCurrentPage() {
        if (brightness == 0 && contrast == 0 && saturation == 0) return
        if (pages.isEmpty()) return
        val idx = selectedPage.coerceIn(0, pages.size - 1)
        val file = pages[idx]
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return@launch
                val adjusted = ImageFilters.adjust(bmp, brightness, contrast, saturation)
                bmp.recycle()
                val out = File(file.parentFile, file.name)
                FileOutputStream(out).use { adjusted.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                adjusted.recycle()
                withContext(Dispatchers.Main) {
                    brightness = 0; contrast = 0; saturation = 0
                }
            } catch (e: Exception) {}
        }
    }

    if (showEraser && pages.isNotEmpty()) {
        val idx = selectedPage.coerceIn(0, pages.size - 1)
        val file = pages[idx]
        val initialBmp = remember(file.absolutePath + file.lastModified()) {
            decodeScaled(file, 2400)
        }
        EraserScreen(
            initialBitmap = initialBmp,
            eraserColor = android.graphics.Color.WHITE,
            eraserSize = 100f,
            undoStack = undoStack,
            redoStack = redoStack,
            onColorChange = {},
            onSizeChange = {},
            onDone = { resultBitmap ->
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val out = File(file.parentFile, file.name)
                        FileOutputStream(out).use { resultBitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                        withContext(Dispatchers.Main) {
                            showEraser = false
                            Toast.makeText(context, tr("Borrador aplicado"), Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) {
                            showEraser = false
                        }
                    }
                }
            },
            onCancel = { showEraser = false }
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize().padding(padding)) {
        // Filter tabs: Original | Foto | Doc | Claro | Color | B/N (B/N va encima del filtro)
        Row(
            modifier = Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Color.Black).padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf(
                FilterMode.Original to "Original",
                FilterMode.Foto to "Foto",
                FilterMode.Doc to "Doc",
                FilterMode.Claro to "Claro",
                FilterMode.Color to "Color"
            ).forEach { (mode, label) ->
                val selected = filterMode == mode
                val icon = when (mode) {
                    FilterMode.Original -> Icons.Default.Image
                    FilterMode.Foto -> Icons.Default.PhotoLibrary
                    FilterMode.Doc -> Icons.Default.Description
                    FilterMode.Claro -> Icons.Default.WbSunny
                    FilterMode.Color -> Icons.Default.Palette
                    else -> Icons.Default.Image
                }
                Column(
                    modifier = Modifier
                        .background(
                            if (selected) androidx.compose.ui.graphics.Color(0xFF00ABA9) else androidx.compose.ui.graphics.Color.Transparent,
                            androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
                        )
                        .clickable { onFilter(mode) }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(icon, contentDescription = label, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(20.dp))
                    Text(label, color = androidx.compose.ui.graphics.Color.White, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                }
            }
            Column(
                modifier = Modifier
                    .background(
                        if (isBlackWhite) androidx.compose.ui.graphics.Color(0xFF00ABA9) else androidx.compose.ui.graphics.Color.Transparent,
                        androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
                    )
                    .clickable { onToggleBlackWhite() }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.InvertColors, contentDescription = "B/N", tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(20.dp))
                Text(
                    "B/N",
                    color = androidx.compose.ui.graphics.Color.White,
                    fontWeight = if (isBlackWhite) FontWeight.Bold else FontWeight.Normal
                )
            }
        }

        // Large preview
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth().background(androidx.compose.ui.graphics.Color.LightGray),
            contentAlignment = Alignment.Center
        ) {
            if (pages.isEmpty()) {
                Text("Sin páginas. Agrega una foto o importa imágenes.")
            } else {
                val idx = selectedPage.coerceIn(0, pages.size - 1)
                val file = pages[idx]
                // Vista previa EN VIVO: se decodifica del respaldo original
                // y se le aplica el filtro + B/N + ajustes en memoria, así
                // el cambio se ve al instante, sin esperar al archivo.
                val bmp = remember(file.absolutePath + file.lastModified() + filterMode + isBlackWhite + brightness + contrast + saturation) {
                    val baseFile = originalBackup[file.absolutePath] ?: file
                    val decoded = decodeScaled(baseFile, 2400) ?: return@remember null
                    var result = when (filterMode) {
                        FilterMode.Original -> decoded
                        FilterMode.Grises -> ImageFilters.grayscale(decoded)
                        FilterMode.BlancoNegro -> ImageFilters.grayscale(decoded)
                        FilterMode.Contraste -> ImageFilters.enhanceContrast(decoded)
                        FilterMode.Foto -> ImageFilters.enhanceContrast(decoded)
                        FilterMode.Doc -> ImageFilters.docFilter(decoded)
                        FilterMode.Claro -> ImageFilters.magicFilter(decoded)
                        FilterMode.Color -> ImageFilters.colorEnhance(decoded)
                    }
                    if (result !== decoded) decoded.recycle()
                    if (isBlackWhite && filterMode != FilterMode.BlancoNegro) {
                        val g = ImageFilters.grayscale(result)
                        if (g !== result) result.recycle()
                        result = g
                    }
                    if (brightness != 0 || contrast != 0 || saturation != 0) {
                        val adj = ImageFilters.adjust(result, brightness, contrast, saturation)
                        if (adj !== result) result.recycle()
                        result = adj
                    }
                    result
                }
                if (bmp != null) {
                    ZoomableImage(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Vista previa",
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text("Página ${idx + 1}")
                }
            }
        }

        // Thumbnails
        if (pages.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(pages) { index, file ->
                    Box(
                        modifier = Modifier
                            .clickable { selectedPage = index }
                            .then(
                                if (index == selectedPage) Modifier.background(
                                    androidx.compose.ui.graphics.Color(0xFF00ABA9),
                                    androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
                                ).padding(2.dp) else Modifier
                            )
                    ) {
                        PageThumb(file = file, index = index + 1)
                    }
                }
            }
        }

        // Secondary actions
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(onClick = onOcr, enabled = !isProcessing) { Text(tr("Extraer texto")) }
            OutlinedButton(onClick = onAddPhoto) { Text(tr("Agregar foto")) }
            OutlinedButton(onClick = onImport) { Text(tr("Importar")) }
            OutlinedButton(onClick = onInsertBlank) { Text(tr("Página en blanco")) }
            OutlinedButton(onClick = onRemoveLast) { Text(tr("Quitar última")) }
            OutlinedButton(onClick = onAutoCrop, enabled = !isProcessing) { Text(tr("Recorte automático")) }
            OutlinedButton(onClick = onBack) { Text(tr("Descartar")) }
        }

        if (isProcessing) {
            Text("Procesando...", modifier = Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.bodyMedium)
        }

        // Adjustments panel
        if (showAdjust) {
            Column(
                modifier = Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Color.DarkGray).padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Brillo", color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.width(80.dp))
                    Slider(
                        value = brightness.toFloat(),
                        onValueChange = { brightness = it.toInt() },
                        valueRange = -100f..100f,
                        modifier = Modifier.weight(1f)
                    )
                    Text("$brightness", color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.width(36.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Contraste", color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.width(80.dp))
                    Slider(
                        value = contrast.toFloat(),
                        onValueChange = { contrast = it.toInt() },
                        valueRange = -100f..100f,
                        modifier = Modifier.weight(1f)
                    )
                    Text("$contrast", color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.width(36.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Saturación", color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.width(80.dp))
                    Slider(
                        value = saturation.toFloat(),
                        onValueChange = { saturation = it.toInt() },
                        valueRange = -100f..100f,
                        modifier = Modifier.weight(1f)
                    )
                    Text("$saturation", color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.width(36.dp))
                }
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Restablecer",
                        color = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.clickable {
                            brightness = 0; contrast = 0; saturation = 0
                        }.padding(8.dp)
                    )
                }
            }
        }

        // Bottom toolbar like reference
        Row(
            modifier = Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Color.Black).padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                if (pages.isNotEmpty()) onAdjustEdges(selectedPage.coerceIn(0, pages.size - 1))
            }) {
                Icon(Icons.Default.Crop, contentDescription = "Ajustar borde", tint = androidx.compose.ui.graphics.Color.White)
            }
            IconButton(onClick = { rotateCurrentPage(-90f) }) {
                Icon(Icons.Default.Refresh, contentDescription = "Girar izquierda", tint = androidx.compose.ui.graphics.Color.White)
            }
            IconButton(onClick = { rotateCurrentPage(90f) }) {
                Icon(Icons.Default.Refresh, contentDescription = "Girar derecha", tint = androidx.compose.ui.graphics.Color.White)
            }
            IconButton(onClick = { showEraser = true }) {
                Icon(Icons.Default.Delete, contentDescription = "Borrador", tint = androidx.compose.ui.graphics.Color.White)
            }
            IconButton(onClick = { showAdjust = !showAdjust }) {
                Icon(
                    Icons.Default.Tune,
                    contentDescription = "Ajustes",
                    tint = if (showAdjust) androidx.compose.ui.graphics.Color(0xFF00ABA9) else androidx.compose.ui.graphics.Color.White
                )
            }
            IconButton(onClick = {
                applyAdjustmentsToCurrentPage()
                onSave()
            }, enabled = !isProcessing && pages.isNotEmpty()) {
                Icon(Icons.Default.Check, contentDescription = "Guardar", tint = androidx.compose.ui.graphics.Color.White)
            }
        }
    }
}

@Composable
private fun PageThumb(file: File, index: Int) {
    val bmp = remember(file.absolutePath + file.lastModified()) {
        decodeScaled(file, 300)
    }
    Card(modifier = Modifier.size(width = 64.dp, height = 86.dp)) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Página $index",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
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

@OptIn(ExperimentalMaterial3Api::class)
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
    var cameraControl by remember { mutableStateOf<androidx.camera.core.CameraControl?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    // Apagar la linterna al salir de la cámara (si no, queda encendida
    // hasta cerrar la app porque la cámara sigue vinculada al ciclo de vida).
    // Apagar la linterna al salir de la cámara. El efecto depende de
    // cameraControl (no de Unit): si se crea cuando aún es null, el
    // onDispose capturaba ese null y la luz quedaba prendida al pasar
    // a Ajuste del borde o a los filtros.
    androidx.compose.runtime.DisposableEffect(cameraControl) {
        onDispose {
            try { cameraControl?.enableTorch(false) } catch (_: Exception) { }
        }
    }
    var autoCapture by remember { mutableStateOf(false) }
    var orientationLocked by remember { mutableStateOf(false) }
    var captureMode by remember { mutableStateOf("Sencillo") }
    var zoomRatio by remember { mutableStateOf(1f) }
    var maxZoom by remember { mutableStateOf(4f) }
    var showSettings by remember { mutableStateOf(false) }
    val camSettings = remember { com.clearscanner.app.settings.AppSettings(context) }
    var selectedResolution by remember { mutableStateOf(camSettings.captureResolution) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var focusRingVisible by remember { mutableStateOf(false) }
    var batchCount by remember { mutableStateOf(0) }
    var tiltX by remember { mutableStateOf(0f) }
    var tiltY by remember { mutableStateOf(0f) }
    var showLevel by remember { mutableStateOf(true) }
    var autoCountdown by remember { mutableStateOf(0) }
    var isCapturing by remember { mutableStateOf(false) }

    fun focusCenter() {
        try {
            val factory = previewView.meteringPointFactory
            val point = factory.createPoint(0.5f, 0.5f)
            val action = androidx.camera.core.FocusMeteringAction.Builder(point)
                .setAutoCancelDuration(3, java.util.concurrent.TimeUnit.SECONDS)
                .build()
            cameraControl?.startFocusAndMetering(action)
        } catch (_: Exception) { }
    }

    // Resoluciones reales que soporta la cámara (del log de la cámara),
    // no una lista escrita a mano: este teléfono llega a 3840x2160,
    // no a 4032x3024. Si no se pueden leer, se usa la lista de siempre.
    val fallbackResolutions = listOf(
        "3840x2160 (16:9, 8.3MP)",
        "3264x2448 (4:3, 7.6MP)",
        "2560x1920 (4:3, 4.7MP)",
        "1920x1080 (16:9, 2.0MP)",
        "1920x1440 (4:3, 2.8MP)",
        "1800x1080 (5:3, 1.9MP)",
        "1600x1200 (4:3, 1.8MP)",
        "1520x720 (19:9, 1.0MP)",
        "1440x1080 (4:3, 1.5MP)",
        "1440x720 (2:1, 1.0MP)",
        "1280x720 (16:9, 0.9MP)",
        "1280x960 (4:3, 1.2MP)",
        "1080x720 (3:2, 0.7MP)",
        "960x720 (4:3, 0.7MP)"
    )

    var supportedResolutions by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            try {
                val info = queryBackCameraInfo(context)
                val list = info.jpegSizes.map { formatCameraResolution(it) }
                val supportedKeys = info.jpegSizes.map { "${it.width}x${it.height}" }
                withContext(Dispatchers.Main) {
                    if (list.isNotEmpty()) {
                        supportedResolutions = list
                        if (selectedResolution.substringBefore(" ").trim() !in supportedKeys) {
                            selectedResolution = list.first()
                        }
                    }
                }
            } catch (_: Exception) { }
        }
    }
    val resolutions = if (supportedResolutions.isNotEmpty()) supportedResolutions else fallbackResolutions

    fun parseResolution(s: String): android.util.Size {
        val part = s.substringBefore(" ").trim()
        val (w, h) = part.split("x")
        return android.util.Size(w.toInt(), h.toInt())
    }

    fun bindCamera() {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val provider = ProcessCameraProvider.getInstance(context).get()
                val previewBuilder = Preview.Builder()
                androidx.camera.camera2.interop.Camera2Interop.Extender(previewBuilder)
                    .setCaptureRequestOption(
                        android.hardware.camera2.CaptureRequest.CONTROL_AF_MODE,
                        android.hardware.camera2.CaptureRequest.CONTROL_AF_MODE_AUTO
                    )
                val preview = previewBuilder.build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val size = parseResolution(selectedResolution)
                val resolutionSelector = androidx.camera.core.resolutionselector.ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        androidx.camera.core.resolutionselector.ResolutionStrategy(
                            size,
                            androidx.camera.core.resolutionselector.ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    )
                    .build()
                val captureBuilder = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .setResolutionSelector(resolutionSelector)
                androidx.camera.camera2.interop.Camera2Interop.Extender(captureBuilder)
                    .setCaptureRequestOption(
                        android.hardware.camera2.CaptureRequest.CONTROL_AF_MODE,
                        android.hardware.camera2.CaptureRequest.CONTROL_AF_MODE_AUTO
                    )
                val capture = captureBuilder.build()
                imageCapture = capture
                provider.unbindAll()
                val camera = provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    capture
                )
                cameraControl = camera.cameraControl
                maxZoom = camera.cameraInfo.zoomState.value?.maxZoomRatio ?: 4f
                // Las hojas blancas queman la foto: baja 1 paso la exposición
                // para que el papel no salga sobreexpuesto y la tinta no se borre
                try {
                    val evRange = camera.cameraInfo.exposureState.exposureCompensationRange
                    if (evRange.contains(-1)) camera.cameraControl.setExposureCompensationIndex(-1)
                } catch (_: Exception) { }
                // Enfoque automático al centro al abrir la cámara
                focusCenter()
            } catch (e: Exception) {
                Toast.makeText(context, "No se pudo abrir la cámara: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    LaunchedEffect(selectedResolution) {
        camSettings.captureResolution = selectedResolution
        bindCamera()
    }

    LaunchedEffect(Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let {
                    tiltX = (it.values[0] / 9.8f).coerceIn(-1f, 1f)
                    tiltY = (it.values[1] / 9.8f).coerceIn(-1f, 1f)
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
    }

    fun takePicture() {
        val capture = imageCapture ?: return
        if (isCapturing) return
        isCapturing = true
        val dir = File(context.cacheDir, "pages").apply { mkdirs() }
        val file = File(dir, "page_${System.currentTimeMillis()}.jpg")
        val options = ImageCapture.OutputFileOptions.Builder(file).build()
        capture.takePicture(
            options,
            androidx.core.content.ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    isCapturing = false
                    // Aplicar la calidad de imagen de Configuración (Baja/Media/Alta)
                    val quality = when (camSettings.imageQuality) {
                        "Baja" -> 70
                        "Alta" -> 95
                        else -> 85
                    }
                    try {
                        val bmp = BitmapFactory.decodeFile(file.absolutePath)
                        if (bmp != null) {
                            FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.JPEG, quality, it) }
                            bmp.recycle()
                        }
                    } catch (_: Exception) { }
                    if (captureMode == "Lotes") {
                        batchCount++
                        Toast.makeText(context, "Página $batchCount capturada", Toast.LENGTH_SHORT).show()
                    } else {
                        onCaptured(file)
                    }
                }
                override fun onError(exception: ImageCaptureException) {
                    isCapturing = false
                    Toast.makeText(context, "Error al capturar: ${exception.message}", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    LaunchedEffect(autoCapture) {
        if (autoCapture) {
            Toast.makeText(context, tr("Captura automática Activado"), Toast.LENGTH_SHORT).show()
            while (autoCapture) {
                // Cuenta atrás para colocar la hoja. El enfoque se hace AL
                // FINAL, justo antes de disparar: antes se enfocaba al
                // inicio y si el usuario se movía en esos 5 segundos la
                // foto salía velada (el enfoque quedaba viejo).
                for (s in 5 downTo 1) {
                    autoCountdown = s
                    kotlinx.coroutines.delay(1000)
                    if (!autoCapture) break
                }
                autoCountdown = 0
                if (autoCapture) {
                    focusCenter()
                    kotlinx.coroutines.delay(1200)
                    if (autoCapture) takePicture()
                }
            }
            autoCountdown = 0
        } else {
            autoCountdown = 0
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text(tr("Resolución")) },
            text = {
                Column(modifier = Modifier.height(420.dp).verticalScroll(rememberScrollState())) {
                    Text(
                        "Tamaño de la foto en píxeles (ancho × alto). Más píxeles = más detalle. Solo se muestran los tamaños que tu cámara soporta.",
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    resolutions.forEach { res ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedResolution = res
                                showSettings = false
                            }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.material3.RadioButton(
                                selected = selectedResolution == res,
                                onClick = {
                                    selectedResolution = res
                                    showSettings = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(res)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text(tr("Cancelar")) } }
        )
    }

    Box(modifier = Modifier.fillMaxSize().padding(padding).background(ComposeColor.Black)) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                detectTapGestures { tap ->
                    focusPoint = tap
                    focusRingVisible = true
                    try {
                        val factory = previewView.meteringPointFactory
                        val point = factory.createPoint(tap.x, tap.y)
                        val action = androidx.camera.core.FocusMeteringAction.Builder(point)
                            .setAutoCancelDuration(3, java.util.concurrent.TimeUnit.SECONDS)
                            .build()
                        cameraControl?.startFocusAndMetering(action)
                    } catch (_: Exception) { }
                    CoroutineScope(Dispatchers.Main).launch {
                        kotlinx.coroutines.delay(1200)
                        focusRingVisible = false
                    }
                }
            }
        )
        // Focus ring where the user tapped
        if (focusRingVisible && focusPoint != null) {
            val fp = focusPoint!!
            Canvas(modifier = Modifier.size(90.dp).align(Alignment.TopStart).offset {
                androidx.compose.ui.unit.IntOffset(
                    (fp.x.toInt() - 45.dp.roundToPx()).coerceAtLeast(0),
                    (fp.y.toInt() - 45.dp.roundToPx()).coerceAtLeast(0)
                )
            }) {
                drawCircle(color = ComposeColor(0xFF00ABA9), radius = size.minDimension / 2f - 4f, center = center, style = Stroke(width = 4f))
                drawCircle(color = ComposeColor.White, radius = 8f, center = center)
            }
        }
        if (showLevel) {
            Canvas(modifier = Modifier.align(Alignment.TopCenter).padding(top = 76.dp).size(88.dp).padding(12.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.width / 2f - 4f
                drawCircle(color = ComposeColor.White.copy(alpha = 0.35f), radius = r, center = Offset(cx, cy))
                drawCircle(color = ComposeColor.White, radius = r, center = Offset(cx, cy), style = Stroke(width = 2f))
                drawLine(color = ComposeColor.White, start = Offset(cx - r, cy), end = Offset(cx + r, cy), strokeWidth = 1.5f)
                drawLine(color = ComposeColor.White, start = Offset(cx, cy - r), end = Offset(cx, cy + r), strokeWidth = 1.5f)
                drawCircle(color = ComposeColor.White, radius = r * 0.3f, center = Offset(cx, cy), style = Stroke(width = 1.5f))
                val bx = (cx + tiltX * r * 0.7f).coerceIn(cx - r + 6f, cx + r - 6f)
                val by = (cy + tiltY * r * 0.7f).coerceIn(cy - r + 6f, cy + r - 6f)
                drawCircle(color = ComposeColor(0xFF00ABA9), radius = 9f, center = Offset(bx, by))
            }
        }
        // El cuadro blanco solo se muestra con la captura automática activada
        if (autoCapture) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width * 0.85f
                val h = when (captureMode) {
                    "Carné de identidad" -> w * 0.63f
                    "Pasaporte" -> w * 0.71f
                    else -> size.height * 0.55f
                }
                val left = (size.width - w) / 2f
                val top = (size.height - h) / 2f - 40.dp.toPx()
                drawRect(
                    color = ComposeColor.White,
                    topLeft = Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(w, h),
                    style = Stroke(width = 3f)
                )
            }
        }
        // Cuenta atrás de la captura automática (5 segundos de enfoque)
        if (autoCapture && autoCountdown > 0) {
            Box(
                modifier = Modifier.align(Alignment.Center).size(96.dp)
                    .background(ComposeColor.Black.copy(alpha = 0.6f), androidx.compose.foundation.shape.CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "$autoCountdown",
                    color = ComposeColor.White,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().background(ComposeColor.Black.copy(alpha = 0.7f)).padding(horizontal = 8.dp, vertical = 8.dp).align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                orientationLocked = !orientationLocked
                val activity = context as? ComponentActivity
                activity?.requestedOrientation = if (orientationLocked) {
                    android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                } else {
                    android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
                if (orientationLocked) {
                    Toast.makeText(context, tr("Modo vertical activado"), Toast.LENGTH_SHORT).show()
                }
            }) {
                Icon(Icons.Default.ScreenRotation, contentDescription = "Bloqueo de orientación", tint = if (orientationLocked) ComposeColor(0xFF00ABA9) else ComposeColor.White)
            }
            IconButton(onClick = {
                autoCapture = !autoCapture
                if (!autoCapture) {
                    Toast.makeText(context, tr("Captura automática Desactivado"), Toast.LENGTH_SHORT).show()
                }
            }) {
                Icon(Icons.Default.CameraAlt, contentDescription = "Captura automática", tint = if (autoCapture) ComposeColor(0xFF00ABA9) else ComposeColor.White)
            }
            IconButton(onClick = {
                torchOn = !torchOn
                cameraControl?.enableTorch(torchOn)
            }) {
                Icon(Icons.Default.FlashlightOn, contentDescription = "Linterna", tint = if (torchOn) ComposeColor(0xFF00ABA9) else ComposeColor.White)
            }
            IconButton(onClick = { showLevel = !showLevel }) {
                Icon(Icons.Default.Straighten, contentDescription = "Nivel", tint = if (showLevel) ComposeColor(0xFF00ABA9) else ComposeColor.White)
            }
            IconButton(onClick = { showSettings = true }) {
                Icon(Icons.Default.Settings, contentDescription = "Ajustes", tint = ComposeColor.White)
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().background(ComposeColor.Black.copy(alpha = 0.85f)).align(Alignment.BottomCenter).padding(bottom = 16.dp)
        ) {
            Slider(
                value = zoomRatio,
                onValueChange = {
                    zoomRatio = it
                    cameraControl?.setZoomRatio(it)
                },
                valueRange = 1f..maxZoom,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
            )
            val modes = listOf("Sencillo", "Lotes", "Carné de identidad", "Pasaporte")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                modes.forEach { mode ->
                    val selectedMode = captureMode == mode
                    TextButton(
                        onClick = { captureMode = mode },
                        modifier = Modifier.background(
                            if (selectedMode) ComposeColor.Gray else ComposeColor.Transparent,
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                        )
                    ) {
                        Text(mode, color = ComposeColor.White)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Text(tr("Cancelar"), color = ComposeColor.White)
                }
                if (captureMode == "Lotes" && batchCount > 0) {
                    TextButton(onClick = {
                        Toast.makeText(context, "Lotes: $batchCount páginas capturadas", Toast.LENGTH_SHORT).show()
                        onBack()
                    }) {
                        Text("Listo ($batchCount)", color = ComposeColor.White)
                    }
                }
                Box(
                    modifier = Modifier.size(72.dp).background(ComposeColor.White, shape = androidx.compose.foundation.shape.CircleShape).clickable {
                        if (!isCapturing) {
                            focusCenter()
                            CoroutineScope(Dispatchers.Main).launch {
                                // Esperar a que el autofoco se asiente (en luz baja 0.6s no alcanzaba)
                                kotlinx.coroutines.delay(1200)
                                takePicture()
                            }
                        }
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Box(modifier = Modifier.size(60.dp).background(ComposeColor.LightGray, shape = androidx.compose.foundation.shape.CircleShape))
                }
                Spacer(Modifier.width(48.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DocumentDetailScreen(
    doc: ScanDocument,
    onBack: () -> Unit,
    onPreviewPdf: () -> Unit,
    onShare: () -> Unit,
    onEmail: () -> Unit,
    onPrint: () -> Unit,
    onSaveAlbum: () -> Unit,
    onSaveStorage: () -> Unit,
    onRename: () -> Unit,
    onImportPdf: () -> Unit,
    onImportImages: () -> Unit,
    onInsertBlank: () -> Unit,
    onOpenPage: (Int) -> Unit,
    onScanNew: () -> Unit,
    onOcr: () -> Unit,
    onDeletePages: (List<File>) -> Unit = {},
    onPdfSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    var topMenuOpen by remember { mutableStateOf(false) }
    var bottomMenuOpen by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf(0) }
    // Selection mode: the detail screen's own function (was a toast).
    var selectMode by remember { mutableStateOf(false) }
    var selectedPages by remember { mutableStateOf(setOf<File>()) }

    val pageFiles = remember(doc.dir.absolutePath) {
        doc.dir.listFiles { f -> f.name.startsWith("page_") && f.name.endsWith(".jpg") }
            ?.sortedBy { it.name } ?: emptyList()
    }
    // "Ordenar" actually reorders the grid now (it used to cycle a state
    // nobody read): 0 = orden original, 1 = invertido.
    val shownPages = remember(pageFiles, sortMode) {
        if (sortMode == 1) pageFiles.reversed() else pageFiles
    }
    val totalSize = remember(doc) {
        pageFiles.sumOf { it.length() }
    }
    val sizeText = remember(totalSize) {
        String.format("%.2f MB", totalSize / 1024.0 / 1024.0)
    }
    val dateText = remember(doc) {
        formatDate(doc.createdAt)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (selectMode) "${selectedPages.size} seleccionadas" else doc.name) },
                navigationIcon = {
                    IconButton(onClick = {
                        if (selectMode) {
                            selectMode = false
                            selectedPages = emptySet()
                        } else {
                            onBack()
                        }
                    }) {
                        Icon(
                            if (selectMode) Icons.Default.Close else Icons.Default.ArrowBack,
                            contentDescription = "Atrás"
                        )
                    }
                },
                actions = {
                    if (selectMode) {
                        IconButton(
                            onClick = {
                                if (selectedPages.isNotEmpty()) {
                                    onDeletePages(selectedPages.toList())
                                    selectedPages = emptySet()
                                    selectMode = false
                                }
                            },
                            enabled = selectedPages.isNotEmpty()
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar seleccionadas")
                        }
                    } else {
                        IconButton(onClick = onPreviewPdf) {
                            Icon(Icons.Default.Description, contentDescription = "PDF")
                        }
                    }
                    Box {
                        IconButton(onClick = { topMenuOpen = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Más opciones")
                        }
                        DropdownMenu(expanded = topMenuOpen, onDismissRequest = { topMenuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(tr("Seleccionar")) },
                                leadingIcon = { Icon(Icons.Default.Check, contentDescription = null) },
                                onClick = {
                                    topMenuOpen = false
                                    selectMode = true
                                    selectedPages = emptySet()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(tr("Ordenar")) },
                                leadingIcon = { Icon(Icons.Default.Menu, contentDescription = null) },
                                onClick = {
                                    topMenuOpen = false
                                    sortMode = (sortMode + 1) % 2
                                    Toast.makeText(
                                        context,
                                        if (sortMode == 0) "Orden: original" else "Orden: invertido",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(tr("Importar PDF")) },
                                leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                                onClick = { topMenuOpen = false; onImportPdf() }
                            )
                            DropdownMenuItem(
                                text = { Text(tr("Importar imágenes")) },
                                leadingIcon = { Icon(Icons.Default.PhotoLibrary, contentDescription = null) },
                                onClick = { topMenuOpen = false; onImportImages() }
                            )
                            DropdownMenuItem(
                                text = { Text(tr("Insertar una página en blanco")) },
                                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                                onClick = { topMenuOpen = false; onInsertBlank() }
                            )
                            DropdownMenuItem(
                                text = { Text(tr("Cambiar nombre")) },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                onClick = { topMenuOpen = false; onRename() }
                            )
                            DropdownMenuItem(
                                text = { Text(tr("Ajustes del PDF")) },
                                leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                                onClick = {
                                    topMenuOpen = false
                                    onPdfSettings()
                                }
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onImportImages) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = "Importar")
                }
                IconButton(onClick = onScanNew) {
                    Icon(Icons.Default.CameraAlt, contentDescription = "Escanear")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = onShare) {
                        Icon(Icons.Default.Share, contentDescription = "Compartir")
                    }
                    Text(tr("Compartir"), style = MaterialTheme.typography.labelSmall)
                }
                Box {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(onClick = { bottomMenuOpen = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Más")
                        }
                        Text("Más", style = MaterialTheme.typography.labelSmall)
                    }
                    DropdownMenu(expanded = bottomMenuOpen, onDismissRequest = { bottomMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(tr("Enviar correo")) },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                            onClick = { bottomMenuOpen = false; onEmail() }
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Imprimir")) },
                            leadingIcon = { Icon(Icons.Default.Print, contentDescription = null) },
                            onClick = { bottomMenuOpen = false; onPrint() }
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Guardar en el álbum")) },
                            leadingIcon = { Icon(Icons.Default.PhotoLibrary, contentDescription = null) },
                            onClick = { bottomMenuOpen = false; onSaveAlbum() }
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Guardar en almacenamiento")) },
                            leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null) },
                            onClick = { bottomMenuOpen = false; onSaveStorage() }
                        )
                    }
                }
            }
        }
    ) { padding ->
        if (pageFiles.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(tr("Sin páginas"))
            }
        } else {
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize().padding(padding).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                gridItemsIndexed(shownPages) { index, file ->
                    // Map back to the original page order: the viewer opens
                    // pages by their index in pageFiles, not in shownPages.
                    val originalIndex = pageFiles.indexOf(file)
                    val isSelected = file in selectedPages
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.75f)
                            .border(
                                width = if (isSelected) 3.dp else 0.dp,
                                color = if (isSelected) androidx.compose.ui.graphics.Color(0xFF00ABA9) else androidx.compose.ui.graphics.Color.Transparent
                            )
                            .clickable {
                                if (selectMode) {
                                    selectedPages = if (isSelected) selectedPages - file else selectedPages + file
                                } else {
                                    onOpenPage(originalIndex)
                                }
                            }
                    ) {
                        val bmp = remember(file.absolutePath + file.lastModified()) {
                            decodeScaled(file, 600)
                        }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Página ${index + 1}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                                Text("${index + 1}")
                            }
                        }
                        if (selectMode) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(28.dp)
                                    .background(
                                        if (isSelected) androidx.compose.ui.graphics.Color(0xFF00ABA9) else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
                                        shape = androidx.compose.foundation.shape.CircleShape
                                    )
                                    .border(2.dp, androidx.compose.ui.graphics.Color(0xFF00ABA9), shape = androidx.compose.foundation.shape.CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = "Seleccionada", tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.6f))
                                .padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                String.format("%02d", index + 1),
                                color = androidx.compose.ui.graphics.Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.border(1.dp, androidx.compose.ui.graphics.Color.White).padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "$dateText, $sizeText",
                                color = androidx.compose.ui.graphics.Color.White,
                                style = MaterialTheme.typography.labelSmall
                            )
                            if (File(doc.dir, "nota_${originalIndex + 1}.txt").exists()) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    Icons.Default.Description,
                                    contentDescription = "Tiene nota",
                                    tint = androidx.compose.ui.graphics.Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PdfViewerScreen(
    doc: ScanDocument,
    initialPage: Int,
    onBack: () -> Unit,
    onCrop: (File) -> Unit,
    onEdit: (File) -> Unit,
    onOcr: () -> Unit,
    onShare: () -> Unit,
    onEmail: () -> Unit,
    onPrint: () -> Unit,
    onSaveAlbum: () -> Unit,
    onSaveStorage: () -> Unit
) {
    val context = LocalContext.current
    var currentPage by remember { mutableStateOf(initialPage) }
    var topMenuOpen by remember { mutableStateOf(false) }
    var bottomMenuOpen by remember { mutableStateOf(false) }
    // Note: one text file per page, nota_<n>.txt inside the document folder.
    var showNoteDialog by remember { mutableStateOf(false) }
    var noteText by remember { mutableStateOf("") }
    var noteVersion by remember { mutableStateOf(0) }
    fun noteFile(page: Int) = File(doc.dir, "nota_${page + 1}.txt")
    val hasNote = remember(currentPage, noteVersion) { noteFile(currentPage).exists() }

    val pageFiles = remember(doc.dir.absolutePath) {
        doc.dir.listFiles { f -> f.name.startsWith("page_") && f.name.endsWith(".jpg") }
            ?.sortedBy { it.name } ?: emptyList()
    }
    if (currentPage >= pageFiles.size && pageFiles.isNotEmpty()) {
        currentPage = pageFiles.size - 1
    }

    if (showNoteDialog) {
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("Nota — página ${currentPage + 1}") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text(tr("Escribe tu nota")) },
                    modifier = Modifier.fillMaxWidth().height(180.dp),
                    minLines = 4
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    try {
                        val f = noteFile(currentPage)
                        if (noteText.isBlank()) f.delete() else f.writeText(noteText)
                        noteVersion++
                        Toast.makeText(context, tr("Nota guardada"), Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                    showNoteDialog = false
                }) { Text(tr("Guardar")) }
            },
            dismissButton = { TextButton(onClick = { showNoteDialog = false }) { Text(tr("Cancelar")) } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("<Sin título>")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Atrás")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (pageFiles.isNotEmpty()) onCrop(pageFiles[currentPage])
                    }) {
                        Icon(Icons.Default.Crop, contentDescription = "Recortar")
                    }
                    IconButton(onClick = {
                        if (pageFiles.isNotEmpty()) onEdit(pageFiles[currentPage])
                    }) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar")
                    }
                    Box {
                        IconButton(onClick = { topMenuOpen = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Más opciones")
                        }
                        DropdownMenu(expanded = topMenuOpen, onDismissRequest = { topMenuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(tr("Extraer texto (OCR)")) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                onClick = { topMenuOpen = false; onOcr() }
                            )
                            DropdownMenuItem(
                                text = { Text(tr("Compartir")) },
                                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                onClick = { topMenuOpen = false; onShare() }
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = {
                        noteText = try {
                            noteFile(currentPage).takeIf { it.exists() }?.readText() ?: ""
                        } catch (_: Exception) { "" }
                        showNoteDialog = true
                    }) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Description, contentDescription = "Nota")
                            if (hasNote) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.dp)
                                        .background(
                                            androidx.compose.ui.graphics.Color(0xFF00ABA9),
                                            androidx.compose.foundation.shape.CircleShape
                                        )
                                )
                            }
                        }
                    }
                    Text("Nota", style = MaterialTheme.typography.labelSmall)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = onOcr) {
                        Icon(Icons.Default.Search, contentDescription = "OCR")
                    }
                    Text("OCR", style = MaterialTheme.typography.labelSmall)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = onShare) {
                        Icon(Icons.Default.Share, contentDescription = "Compartir")
                    }
                    Text(tr("Compartir"), style = MaterialTheme.typography.labelSmall)
                }
                Box {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(onClick = { bottomMenuOpen = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Más")
                        }
                        Text("Más", style = MaterialTheme.typography.labelSmall)
                    }
                    DropdownMenu(expanded = bottomMenuOpen, onDismissRequest = { bottomMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(tr("Enviar correo")) },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                            onClick = { bottomMenuOpen = false; onEmail() }
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Imprimir")) },
                            leadingIcon = { Icon(Icons.Default.Print, contentDescription = null) },
                            onClick = { bottomMenuOpen = false; onPrint() }
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Guardar en el álbum")) },
                            leadingIcon = { Icon(Icons.Default.PhotoLibrary, contentDescription = null) },
                            onClick = { bottomMenuOpen = false; onSaveAlbum() }
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Guardar en almacenamiento")) },
                            leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null) },
                            onClick = { bottomMenuOpen = false; onSaveStorage() }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding).background(androidx.compose.ui.graphics.Color.Black)) {
            if (pageFiles.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(tr("Sin páginas"), color = androidx.compose.ui.graphics.Color.White)
                }
            } else {
                val file = pageFiles[currentPage]
                val bmp = remember(file.absolutePath + file.lastModified()) {
                    decodeScaled(file, 2400)
                }
                if (bmp != null) {
                    ZoomableImage(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Página ${currentPage + 1}",
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Página ${currentPage + 1}", color = androidx.compose.ui.graphics.Color.White)
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp)
                        .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.6f), androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(onClick = { if (currentPage > 0) currentPage-- }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Anterior", tint = androidx.compose.ui.graphics.Color.White)
                    }
                    Text(
                        "${currentPage + 1} / ${pageFiles.size}",
                        color = androidx.compose.ui.graphics.Color.White
                    )
                    IconButton(onClick = { if (currentPage < pageFiles.size - 1) currentPage++ }) {
                        Icon(Icons.Default.ArrowForward, contentDescription = "Siguiente", tint = androidx.compose.ui.graphics.Color.White)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EtiquetaScreen(
    pageFile: File,
    onBack: () -> Unit,
    onDone: () -> Unit,
    signatureFile: File? = null,
    onSignatureConsumed: () -> Unit = {},
    onCreateSignature: () -> Unit = {},
    scannedPages: List<File> = emptyList()
) {
    val context = LocalContext.current
    var bitmap by remember(pageFile.absolutePath) {
        mutableStateOf(decodeScaled(pageFile, 2400))
    }
    var isEraser by remember { mutableStateOf(false) }
    var penColor by remember { mutableStateOf(android.graphics.Color.BLACK) }
    var penSize by remember { mutableStateOf(8f) }
    var penOpacity by remember { mutableStateOf(100f) }
    var showPlusMenu by remember { mutableStateOf(false) }
    var sigBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var sigCenter by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
    var sigScale by remember { mutableStateOf(1f) }
    var sigRotation by remember { mutableStateOf(0f) }
    var sigSelected by remember { mutableStateOf(true) }
    var sigColor by remember { mutableStateOf(android.graphics.Color.BLACK) }
    var showGrid by remember { mutableStateOf(false) }
    var showTextDialog by remember { mutableStateOf(false) }
    var showScannedDialog by remember { mutableStateOf(false) }
    var textStickerText by remember { mutableStateOf("") }
    var textStickerSize by remember { mutableStateOf(64f) }
    val penStrokes = remember { mutableStateListOf<PenStroke>() }
    var currentPenPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }

    var imageSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }

    // Rectángulo real donde se dibuja la página dentro del Box
    // (ContentScale.Fit): la imagen NO llena todo el Box cuando el
    // aspecto difiere. La firma y los trazos se medían contra el Box
    // entero, así que al guardar quedaban desplazados. Ahora se miden
    // contra la imagen mostrada (dispW/dispH con su desplazamiento).
    val dispScale = if (bitmap != null && imageSize.width > 0f && imageSize.height > 0f) {
        minOf(imageSize.width / bitmap!!.width, imageSize.height / bitmap!!.height)
    } else 1f
    val dispW = (bitmap?.width ?: 0) * dispScale
    val dispH = (bitmap?.height ?: 0) * dispScale
    val dispOffX = (imageSize.width - dispW) / 2f
    val dispOffY = (imageSize.height - dispH) / 2f

    // Commit pen strokes onto a bitmap copy (only on save, never during drawing)
    fun commitPenStrokes(base: Bitmap): Bitmap {
        if (penStrokes.isEmpty() && currentPenPoints.size < 2) return base
        val out = base.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = android.graphics.Canvas(out)
        val all = penStrokes.toList() + if (currentPenPoints.size > 1) {
            listOf(PenStroke(currentPenPoints, penColor, penSize, penOpacity, isEraser))
        } else {
            emptyList()
        }
        all.forEach { stroke ->
            val paint = android.graphics.Paint().apply {
                color = if (stroke.isEraser) android.graphics.Color.WHITE else stroke.color
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = stroke.size * (out.width / dispW.coerceAtLeast(1f))
                strokeCap = android.graphics.Paint.Cap.ROUND
                isAntiAlias = true
                alpha = (stroke.opacity * 255 / 100).toInt()
            }
            val path = android.graphics.Path()
            stroke.points.forEachIndexed { i, pt ->
                val x = pt.x * out.width
                val y = pt.y * out.height
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            canvas.drawPath(path, paint)
        }
        return out
    }
    val undoStack = remember { mutableListOf<Bitmap>() }

    androidx.compose.runtime.LaunchedEffect(signatureFile) {
        if (signatureFile != null) {
            val loaded = decodeScaled(signatureFile, 800)
            if (loaded != null) {
                sigBitmap = loaded
                sigCenter = Offset(0.5f, 0.5f)
                sigScale = 1f
                sigRotation = 0f
                sigSelected = true
            }
            onSignatureConsumed()
        }
    }

    // Any image/text becomes a sticker using the same move/resize/rotate
    // machinery as the signature.
    fun placeSticker(bmp: Bitmap?) {
        if (bmp == null) return
        sigBitmap = bmp
        sigCenter = Offset(0.5f, 0.5f)
        sigScale = 1f
        sigRotation = 0f
        sigSelected = true
    }

    val pickImageSticker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val bmp = try {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            } catch (_: Exception) { null }
            if (bmp != null) {
                val scaled = if (maxOf(bmp.width, bmp.height) > 800) {
                    val s = 800f / maxOf(bmp.width, bmp.height)
                    Bitmap.createScaledBitmap(bmp, (bmp.width * s).toInt(), (bmp.height * s).toInt(), true)
                } else {
                    bmp
                }
                placeSticker(scaled)
            }
        }
    }

    val scanSignature = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) placeSticker(makeWhiteTransparent(bmp))
    }

    fun pushUndo() {
        bitmap?.let {
            undoStack.add(it.copy(Bitmap.Config.ARGB_8888, true))
            if (undoStack.size > 10) undoStack.removeAt(0)
        }
    }

    fun tintBitmap(src: Bitmap, color: Int): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        val paint = android.graphics.Paint()
        canvas.drawBitmap(src, 0f, 0f, paint)
        paint.colorFilter = android.graphics.PorterDuffColorFilter(color, android.graphics.PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    fun compositeSignature(base: Bitmap): Bitmap {
        val sig = sigBitmap ?: return base
        val out = base.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = android.graphics.Canvas(out)
        val matrix = android.graphics.Matrix()
        val sigW = base.width * 0.4f * sigScale
        val sigH = sigW * sig.height / sig.width
        // Girar sobre el CENTRO de la firma, como lo muestra la vista
        // previa (graphicsLayer gira sobre el centro). Antes giraba
        // sobre la esquina (0,0) y la firma quedaba desplazada al guardar.
        matrix.postTranslate(-sig.width / 2f, -sig.height / 2f)
        matrix.postScale(sigW / sig.width, sigH / sig.height)
        matrix.postRotate(sigRotation)
        matrix.postTranslate(sigCenter.x * base.width, sigCenter.y * base.height)
        canvas.drawBitmap(sig, matrix, null)
        return out
    }

    if (showTextDialog) {
        AlertDialog(
            onDismissRequest = { showTextDialog = false },
            title = { Text(tr("Agregar texto")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = textStickerText,
                        onValueChange = { textStickerText = it },
                        label = { Text(tr("Texto")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("Tamaño"))
                        Spacer(Modifier.width(8.dp))
                        Slider(
                            value = textStickerSize,
                            onValueChange = { textStickerSize = it },
                            valueRange = 32f..160f,
                            modifier = Modifier.weight(1f)
                        )
                        Text("${textStickerSize.toInt()}")
                    }
                    Text("Usa el color del lápiz seleccionado", style = MaterialTheme.typography.labelSmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (textStickerText.isNotBlank()) {
                        placeSticker(textBitmap(textStickerText, textStickerSize, penColor))
                        textStickerText = ""
                    }
                    showTextDialog = false
                }) { Text(tr("Agregar")) }
            },
            dismissButton = { TextButton(onClick = { showTextDialog = false }) { Text(tr("Cancelar")) } }
        )
    }

    if (showScannedDialog) {
        AlertDialog(
            onDismissRequest = { showScannedDialog = false },
            title = { Text(tr("Imágenes digitalizadas")) },
            text = {
                if (scannedPages.isEmpty()) {
                    Text(tr("Aún no hay imágenes digitalizadas"))
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(360.dp)) {
                        items(scannedPages.size) { idx ->
                            val file = scannedPages[idx]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        placeSticker(decodeScaled(file, 800))
                                        showScannedDialog = false
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val thumb = remember(file.absolutePath) { decodeScaled(file, 200) }
                                if (thumb != null) {
                                    Image(
                                        bitmap = thumb.asImageBitmap(),
                                        contentDescription = null,
                                        modifier = Modifier.size(56.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(file.parentFile?.name ?: file.name)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showScannedDialog = false }) { Text(tr("Cerrar")) } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Etiqueta")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Atrás")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (penStrokes.isNotEmpty()) {
                            penStrokes.removeAt(penStrokes.lastIndex)
                        } else if (undoStack.isNotEmpty()) {
                            bitmap = undoStack.removeAt(undoStack.lastIndex)
                        }
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Deshacer")
                    }
                    IconButton(onClick = {
                        val bmp = bitmap ?: return@IconButton
                        CoroutineScope(Dispatchers.IO).launch {
                            try {
                                val withStrokes = commitPenStrokes(bmp)
                                val finalBmp = compositeSignature(withStrokes)
                                FileOutputStream(pageFile).use { finalBmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                                if (finalBmp !== bmp) finalBmp.recycle()
                                if (withStrokes !== bmp && withStrokes !== finalBmp) withStrokes.recycle()
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, tr("Guardado"), Toast.LENGTH_SHORT).show()
                                    onDone()
                                }
                            } catch (e: Exception) {
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }) {
                        Icon(Icons.Default.Check, contentDescription = "Guardar")
                    }
                }
            )
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Color.Black).padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Firma", color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.weight(1f))
                    IconButton(onClick = { isEraser = false }) {
                        Icon(Icons.Default.Edit, contentDescription = "Lápiz", tint = if (!isEraser) androidx.compose.ui.graphics.Color(0xFF00ABA9) else androidx.compose.ui.graphics.Color.White)
                    }
                    Box {
                        IconButton(onClick = { showPlusMenu = true }) {
                            Icon(Icons.Default.Add, contentDescription = "Agregar", tint = androidx.compose.ui.graphics.Color.White)
                        }
                        DropdownMenu(expanded = showPlusMenu, onDismissRequest = { showPlusMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(tr("Imágenes digitalizadas")) },
                                leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                                onClick = {
                                    showPlusMenu = false
                                    showScannedDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(tr("Crear firma")) },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                onClick = {
                                    showPlusMenu = false
                                    onCreateSignature()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(tr("Escanea tu firma")) },
                                leadingIcon = { Icon(Icons.Default.CameraAlt, contentDescription = null) },
                                onClick = {
                                    showPlusMenu = false
                                    scanSignature.launch(null)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(tr("Imagen")) },
                                leadingIcon = { Icon(Icons.Default.PhotoLibrary, contentDescription = null) },
                                onClick = {
                                    showPlusMenu = false
                                    pickImageSticker.launch("image/*")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(tr("Texto")) },
                                leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                                onClick = {
                                    showPlusMenu = false
                                    showTextDialog = true
                                }
                            )
                        }
                    }
                    IconButton(onClick = { isEraser = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Borrador", tint = if (isEraser) androidx.compose.ui.graphics.Color(0xFF00ABA9) else androidx.compose.ui.graphics.Color.White)
                    }
                    IconButton(onClick = { showGrid = !showGrid }) {
                        Icon(
                            Icons.Default.Menu,
                            contentDescription = "Cuadrícula",
                            tint = if (showGrid) androidx.compose.ui.graphics.Color(0xFF00ABA9) else androidx.compose.ui.graphics.Color.White
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Tamaño"), color = androidx.compose.ui.graphics.Color.White)
                    Spacer(Modifier.width(8.dp))
                    Slider(
                        value = penSize,
                        onValueChange = { penSize = it },
                        valueRange = 2f..40f,
                        modifier = Modifier.weight(1f)
                    )
                    Text("${penSize.toInt()}", color = androidx.compose.ui.graphics.Color.White)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Opacidad", color = androidx.compose.ui.graphics.Color.White)
                    Spacer(Modifier.width(8.dp))
                    Slider(
                        value = penOpacity,
                        onValueChange = { penOpacity = it },
                        valueRange = 0f..100f,
                        modifier = Modifier.weight(1f)
                    )
                    Text("${penOpacity.toInt()}", color = androidx.compose.ui.graphics.Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "HECHO",
                        color = androidx.compose.ui.graphics.Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            val bmp = bitmap ?: return@clickable
                            CoroutineScope(Dispatchers.IO).launch {
                                try {
                                    val withStrokes = commitPenStrokes(bmp)
                                    val finalBmp = compositeSignature(withStrokes)
                                    FileOutputStream(pageFile).use { finalBmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                                    if (finalBmp !== bmp) finalBmp.recycle()
                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(context, tr("Guardado"), Toast.LENGTH_SHORT).show()
                                        onDone()
                                    }
                                } catch (e: Exception) {}
                            }
                        }.padding(8.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        android.graphics.Color.BLACK,
                        android.graphics.Color.RED,
                        android.graphics.Color.BLUE,
                        android.graphics.Color.rgb(0, 150, 0),
                        android.graphics.Color.WHITE
                    ).forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(
                                    androidx.compose.ui.graphics.Color(
                                        android.graphics.Color.red(c) / 255f,
                                        android.graphics.Color.green(c) / 255f,
                                        android.graphics.Color.blue(c) / 255f,
                                        android.graphics.Color.alpha(c) / 255f
                                    ),
                                    androidx.compose.foundation.shape.CircleShape
                                )
                                .border(2.dp, if (penColor == c) androidx.compose.ui.graphics.Color(0xFF00ABA9) else androidx.compose.ui.graphics.Color.Transparent, androidx.compose.foundation.shape.CircleShape)
                                .clickable {
                                    penColor = c; isEraser = false
                                    if (sigBitmap != null && sigSelected) {
                                        sigBitmap = tintBitmap(sigBitmap!!, c)
                                        sigColor = c
                                    }
                                }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding).background(androidx.compose.ui.graphics.Color.LightGray)) {
            val bmp = bitmap
            if (bmp == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(tr("Sin imagen"))
                }
            } else {
                Box(modifier = Modifier.fillMaxSize().onSizeChanged { imageSize = androidx.compose.ui.geometry.Size(it.width.toFloat(), it.height.toFloat()) }) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Etiqueta",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                    // Pen drawing overlay: strokes are kept as state and drawn live
                    // (the bitmap is never mutated while drawing, which caused the crash)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(isEraser, penColor, penSize, penOpacity, imageSize) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        if (dispW > 0 && dispH > 0) {
                                            currentPenPoints = listOf(
                                                Offset(
                                                    ((offset.x - dispOffX) / dispW).coerceIn(0f, 1f),
                                                    ((offset.y - dispOffY) / dispH).coerceIn(0f, 1f)
                                                )
                                            )
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        if (dispW > 0 && dispH > 0) {
                                            currentPenPoints = currentPenPoints + Offset(
                                                ((change.position.x - dispOffX) / dispW).coerceIn(0f, 1f),
                                                ((change.position.y - dispOffY) / dispH).coerceIn(0f, 1f)
                                            )
                                        }
                                    },
                                    onDragEnd = {
                                        if (currentPenPoints.size > 1) {
                                            penStrokes.add(
                                                PenStroke(currentPenPoints, penColor, penSize, penOpacity, isEraser)
                                            )
                                        }
                                        currentPenPoints = emptyList()
                                    }
                                )
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val all = penStrokes.toList() + if (currentPenPoints.size > 1) {
                                listOf(PenStroke(currentPenPoints, penColor, penSize, penOpacity, isEraser))
                            } else {
                                emptyList()
                            }
                            all.forEach { stroke ->
                                val path = androidx.compose.ui.graphics.Path()
                                stroke.points.forEachIndexed { i, pt ->
                                    val x = dispOffX + pt.x * dispW
                                    val y = dispOffY + pt.y * dispH
                                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                drawPath(
                                    path = path,
                                    color = if (stroke.isEraser) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color(
                                        android.graphics.Color.red(stroke.color) / 255f,
                                        android.graphics.Color.green(stroke.color) / 255f,
                                        android.graphics.Color.blue(stroke.color) / 255f,
                                        android.graphics.Color.alpha(stroke.color) / 255f
                                    ),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                                        width = stroke.size * 3,
                                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                                    ),
                                    alpha = stroke.opacity / 100f
                                )
                            }
                        }
                    }
                    // Grid overlay (Cuadrícula): faint guide lines, never saved.
                    if (showGrid) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stepX = size.width / 8f
                            val stepY = size.height / 8f
                            for (i in 1..7) {
                                drawLine(
                                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.5f),
                                    start = Offset(stepX * i, 0f),
                                    end = Offset(stepX * i, size.height),
                                    strokeWidth = 1f
                                )
                                drawLine(
                                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.5f),
                                    start = Offset(0f, stepY * i),
                                    end = Offset(size.width, stepY * i),
                                    strokeWidth = 1f
                                )
                            }
                            drawLine(
                                color = androidx.compose.ui.graphics.Color(0xFF00ABA9),
                                start = Offset(size.width / 2f, 0f),
                                end = Offset(size.width / 2f, size.height),
                                strokeWidth = 2f
                            )
                            drawLine(
                                color = androidx.compose.ui.graphics.Color(0xFF00ABA9),
                                start = Offset(0f, size.height / 2f),
                                end = Offset(size.width, size.height / 2f),
                                strokeWidth = 2f
                            )
                        }
                    }
                    // Signature sticker overlay
                    val sig = sigBitmap
                    if (sig != null && dispW > 0 && dispH > 0) {
                        val stickerW = dispW * 0.4f * sigScale
                        val stickerH = stickerW * sig.height / sig.width
                        val cx = dispOffX + sigCenter.x * dispW
                        val cy = dispOffY + sigCenter.y * dispH
                        val widthMm = (stickerW / dispW * 210f)
                        val heightMm = (stickerH / dispH * 297f)
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .offset(
                                        with(LocalDensity.current) { (cx - stickerW / 2f).toDp() },
                                        with(LocalDensity.current) { (cy - stickerH / 2f).toDp() }
                                    )
                                    .size(
                                        with(LocalDensity.current) { stickerW.toDp() },
                                        with(LocalDensity.current) { stickerH.toDp() }
                                    )
                                    .graphicsLayer { rotationZ = sigRotation }
                                    .border(
                                        if (sigSelected) 2.dp else 0.dp,
                                        if (sigSelected) androidx.compose.ui.graphics.Color.Green else androidx.compose.ui.graphics.Color.Transparent
                                    )
                                    .pointerInput(sig, sigScale, sigRotation) {
                                        detectDragGestures(
                                            onDragStart = { sigSelected = true },
                                            onDrag = { change, _ ->
                                                if (dispW > 0 && dispH > 0) {
                                                    sigCenter = Offset(
                                                        (sigCenter.x + (change.position.x - change.previousPosition.x) / dispW).coerceIn(0.05f, 0.95f),
                                                        (sigCenter.y + (change.position.y - change.previousPosition.y) / dispH).coerceIn(0.05f, 0.95f)
                                                    )
                                                }
                                            }
                                        )
                                    }
                            ) {
                                Image(
                                    bitmap = sig.asImageBitmap(),
                                    contentDescription = "Firma",
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (sigSelected) {
                                    // Size label
                                    Text(
                                        String.format("%.1f x %.1f mm", widthMm, heightMm),
                                        color = androidx.compose.ui.graphics.Color.White,
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .offset(y = (-24).dp)
                                            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.7f))
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                    // Delete handle (top-left)
                                    IconButton(
                                        onClick = { sigBitmap = null },
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .offset(x = (-16).dp, y = (-16).dp)
                                            .size(28.dp)
                                            .background(androidx.compose.ui.graphics.Color.Red, androidx.compose.foundation.shape.CircleShape)
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Eliminar firma", tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(16.dp))
                                    }
                                    // Rotate handle (top-right)
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 16.dp, y = (-16).dp)
                                            .size(28.dp)
                                            .background(androidx.compose.ui.graphics.Color.Green, androidx.compose.foundation.shape.CircleShape)
                                            .pointerInput(Unit) {
                                                detectDragGestures(
                                                    onDrag = { change, _ ->
                                                        val angle = kotlin.math.atan2(
                                                            change.position.y - 14f,
                                                            change.position.x - 14f
                                                        ) * 180f / kotlin.math.PI.toFloat()
                                                        sigRotation = angle
                                                    }
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Girar", tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(16.dp))
                                    }
                                    // Resize handle (bottom-right)
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .offset(x = 16.dp, y = 16.dp)
                                            .size(28.dp)
                                            .background(androidx.compose.ui.graphics.Color.Green, androidx.compose.foundation.shape.CircleShape)
                                            .pointerInput(Unit) {
                                                detectDragGestures(
                                                    onDrag = { change, _ ->
                                                        val dist = kotlin.math.sqrt(
                                                            (change.position.x * change.position.x + change.position.y * change.position.y).toDouble()
                                                        ).toFloat()
                                                        sigScale = (sigScale + (change.position.x - change.previousPosition.x) / 200f).coerceIn(0.3f, 3f)
                                                    }
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Fullscreen, contentDescription = "Tamaño", tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
