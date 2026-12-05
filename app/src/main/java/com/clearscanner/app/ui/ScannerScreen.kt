package com.clearscanner.app.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.clearscanner.app.scanner.EdgeDetector
import com.clearscanner.app.scanner.ImageFilters
import com.clearscanner.app.scanner.OcrHelper
import com.clearscanner.app.scanner.PdfGenerator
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

private enum class Screen { Home, Camera, Edit }
private enum class FilterMode { Original, Grises, BlancoNegro, Contraste }
private enum class SortMode { FechaDesc, FechaAsc, Nombre, Tamano }

private data class ScanDocument(
    val dir: File,
    val name: String,
    val pdfFile: File?,
    val thumbFile: File?,
    val pageCount: Int,
    val sizeBytes: Long,
    val createdAt: Long,
    val isFolder: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerApp() {
    val context = LocalContext.current
    var screen by remember { mutableStateOf(Screen.Home) }
    val pages = remember { mutableStateListOf<File>() }
    val documents = remember { mutableStateListOf<ScanDocument>() }
    var currentFolder by remember { mutableStateOf<File?>(null) }
    var gridView by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf(SortMode.FechaDesc) }
    var searchQuery by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<String>() }
    var showSortDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showOcrDialog by remember { mutableStateOf(false) }
    var ocrText by remember { mutableStateOf("") }
    var ocrTitle by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }
    var filterMode by remember { mutableStateOf(FilterMode.Original) }

    fun rootDir(): File {
        val base = context.getExternalFilesDir("scans") ?: context.filesDir
        return File(base, "scans").apply { mkdirs() }
    }

    fun currentDir(): File = currentFolder ?: rootDir()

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
            SortMode.FechaDesc -> docs.sortedByDescending { it.createdAt }
            SortMode.FechaAsc -> docs.sortedBy { it.createdAt }
            SortMode.Nombre -> docs.sortedBy { it.name.lowercase() }
            SortMode.Tamano -> docs.sortedByDescending { it.sizeBytes }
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
        var n = 1
        while (File(dir, "Documento $n").exists()) n++
        return "Documento $n"
    }

    fun saveDocument() {
        if (pages.isEmpty()) {
            Toast.makeText(context, "Agrega al menos una página", Toast.LENGTH_SHORT).show()
            return
        }
        isProcessing = true
        CoroutineScope(Dispatchers.IO).launch {
            try {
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
                    filterMode = FilterMode.Original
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
                    Toast.makeText(context, "No se pudieron importar las imágenes", Toast.LENGTH_SHORT).show()
                } else {
                    pages.clear()
                    pages.addAll(added)
                    filterMode = FilterMode.Original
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

    fun applyFilter(mode: FilterMode) {
        if (pages.isEmpty() || mode == filterMode) {
            filterMode = mode
            return
        }
        isProcessing = true
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val newPages = mutableListOf<File>()
                pages.forEach { src ->
                    val bmp = BitmapFactory.decodeFile(src.absolutePath) ?: return@forEach
                    val filtered = when (mode) {
                        FilterMode.Original -> bmp
                        FilterMode.Grises -> ImageFilters.grayscale(bmp)
                        FilterMode.BlancoNegro -> ImageFilters.blackWhite(bmp)
                        FilterMode.Contraste -> ImageFilters.enhanceContrast(bmp)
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
                    filterMode = mode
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
                    Toast.makeText(context, "Recorte aplicado", Toast.LENGTH_SHORT).show()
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
                    Toast.makeText(context, "Página en blanco insertada", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun runOcrForDocument(doc: ScanDocument) {
        isProcessing = true
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val pageFiles = doc.dir.listFiles { f -> f.name.startsWith("page_") && f.name.endsWith(".jpg") }
                    ?.sortedBy { it.name } ?: emptyList()
                val text = if (pageFiles.isEmpty()) "[Sin páginas de imagen para OCR]" else OcrHelper.extractAll(pageFiles)
                try {
                    File(doc.dir, "texto.txt").writeText(text)
                } catch (_: Exception) { }
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    ocrTitle = doc.name
                    ocrText = text
                    showOcrDialog = true
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    Toast.makeText(context, "Error OCR: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun runOcrForPages() {
        if (pages.isEmpty()) return
        isProcessing = true
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val text = OcrHelper.extractAll(pages.toList())
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    ocrTitle = "Páginas actuales"
                    ocrText = text
                    showOcrDialog = true
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    Toast.makeText(context, "Error OCR: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun deleteDocuments(docs: List<ScanDocument>) {
        docs.forEach { doc ->
            try {
                if (doc.isFolder) {
                    doc.dir.deleteRecursively()
                } else if (doc.pdfFile != null && doc.pdfFile!!.parentFile == doc.dir && doc.dir.name == doc.name) {
                    doc.dir.deleteRecursively()
                } else {
                    doc.pdfFile?.delete()
                }
            } catch (_: Exception) { }
        }
        selected.clear()
        selectionMode = false
        refresh()
    }

    if (showSortDialog) {
        AlertDialog(
            onDismissRequest = { showSortDialog = false },
            title = { Text("Ordenar por") },
            text = {
                Column {
                    SortMode.values().forEach { mode ->
                        val label = when (mode) {
                            SortMode.FechaDesc -> "Fecha (más reciente)"
                            SortMode.FechaAsc -> "Fecha (más antigua)"
                            SortMode.Nombre -> "Nombre"
                            SortMode.Tamano -> "Tamaño"
                        }
                        TextButton(onClick = {
                            sortMode = mode
                            showSortDialog = false
                        }) { Text(label) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSortDialog = false }) { Text("Cerrar") } }
        )
    }

    if (showNewFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("Nueva carpeta") },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("Nombre de la carpeta") },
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
                    showNewFolderDialog = false
                }) { Text("Crear") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancelar") }
            }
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
                }) { Text("Compartir") }
            },
            dismissButton = {
                TextButton(onClick = { showOcrDialog = false }) { Text("Cerrar") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (searchActive) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Buscar...") },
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
                            Toast.makeText(context, "Menú lateral próximamente", Toast.LENGTH_SHORT).show()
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
                        IconButton(onClick = {
                            Toast.makeText(context, "Nube próximamente", Toast.LENGTH_SHORT).show()
                        }) { Icon(Icons.Default.Cloud, contentDescription = "Nube") }
                        var menuOpen by remember { mutableStateOf(false) }
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Más opciones")
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text(if (selectionMode) "Salir de selección" else "Seleccionar") },
                                    onClick = {
                                        selectionMode = !selectionMode
                                        selected.clear()
                                        menuOpen = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (gridView) "Ver lista" else "Ver cuadrícula") },
                                    onClick = {
                                        gridView = !gridView
                                        menuOpen = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Ordenar") },
                                    onClick = {
                                        showSortDialog = true
                                        menuOpen = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Importar PDF") },
                                    onClick = {
                                        importPdfLauncher.launch(arrayOf("application/pdf"))
                                        menuOpen = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Importar imágenes") },
                                    onClick = {
                                        importImagesLauncher.launch(arrayOf("image/*"))
                                        menuOpen = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Nueva carpeta") },
                                    onClick = {
                                        showNewFolderDialog = true
                                        menuOpen = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Insertar página en blanco") },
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
                            Text("Eliminar")
                        }
                        OutlinedButton(onClick = {
                            selectionMode = false
                            selected.clear()
                        }) { Text("Cancelar") }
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
                            Text("Importar")
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                pages.clear()
                                screen = Screen.Camera
                            },
                            modifier = Modifier.weight(1f).height(56.dp)
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = "Escanear")
                            Spacer(Modifier.width(8.dp))
                            Text("Escanear")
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
                onToggleSelect = { doc ->
                    val key = doc.dir.absolutePath + "|" + doc.name
                    if (selected.contains(key)) selected.remove(key) else selected.add(key)
                }
            )
            Screen.Camera -> CameraScreen(
                padding = padding,
                onBack = { screen = if (pages.isEmpty()) Screen.Home else Screen.Edit },
                onCaptured = { file ->
                    pages.add(file)
                    screen = Screen.Edit
                }
            )
            Screen.Edit -> EditScreen(
                padding = padding,
                pages = pages,
                filterMode = filterMode,
                isProcessing = isProcessing,
                onBack = {
                    pages.clear()
                    screen = Screen.Home
                },
                onAddPhoto = { screen = Screen.Camera },
                onImport = { importImagesLauncher.launch(arrayOf("image/*")) },
                onInsertBlank = { insertBlankPage() },
                onRemoveLast = { if (pages.isNotEmpty()) pages.removeAt(pages.lastIndex) },
                onFilter = { applyFilter(it) },
                onAutoCrop = { autoCropAll() },
                onOcr = { runOcrForPages() },
                onSave = { saveDocument() }
            )
        }
    }
}

private fun decodeScaled(file: File, maxDim: Int): Bitmap? {
    return try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
        var sample = 1
        while (maxOf(opts.outWidth, opts.outHeight) / sample > maxDim) sample *= 2
        val o2 = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(file.absolutePath, o2)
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
                            else onShare(doc)
                        },
                        onShare = { onShare(doc) },
                        onDelete = { onDelete(doc) },
                        onOcr = { onOcr(doc) },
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
                            contentScale = ContentScale.Crop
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
                        contentScale = ContentScale.Crop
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
                        DropdownMenuItem(text = { Text("Abrir") }, onClick = { menuOpen = false; onClick() })
                        DropdownMenuItem(text = { Text("Eliminar") }, onClick = { menuOpen = false; onDelete() })
                    } else {
                        DropdownMenuItem(text = { Text("Compartir PDF") }, onClick = { menuOpen = false; onShare() })
                        DropdownMenuItem(text = { Text("Extraer texto (OCR)") }, onClick = { menuOpen = false; onOcr() })
                        DropdownMenuItem(text = { Text("Eliminar") }, onClick = { menuOpen = false; onDelete() })
                    }
                }
            }
        }
    }
}

@Composable
private fun EditScreen(
    padding: PaddingValues,
    pages: List<File>,
    filterMode: FilterMode,
    isProcessing: Boolean,
    onBack: () -> Unit,
    onAddPhoto: () -> Unit,
    onImport: () -> Unit,
    onInsertBlank: () -> Unit,
    onRemoveLast: () -> Unit,
    onFilter: (FilterMode) -> Unit,
    onAutoCrop: () -> Unit,
    onOcr: () -> Unit,
    onSave: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
        Text("Editar documento", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text("Páginas (${pages.size})", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        if (pages.isEmpty()) {
            Text("Sin páginas. Agrega una foto o importa imágenes.")
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(pages) { index, file ->
                    PageThumb(file = file, index = index + 1)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Filtros", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = filterMode == FilterMode.Original, onClick = { onFilter(FilterMode.Original) }, label = { Text("Original") })
            FilterChip(selected = filterMode == FilterMode.Grises, onClick = { onFilter(FilterMode.Grises) }, label = { Text("Grises") })
            FilterChip(selected = filterMode == FilterMode.BlancoNegro, onClick = { onFilter(FilterMode.BlancoNegro) }, label = { Text("B/N") })
            FilterChip(selected = filterMode == FilterMode.Contraste, onClick = { onFilter(FilterMode.Contraste) }, label = { Text("Contraste") })
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onAutoCrop, enabled = !isProcessing, modifier = Modifier.weight(1f)) { Text("Recorte automático") }
            OutlinedButton(onClick = onOcr, enabled = !isProcessing, modifier = Modifier.weight(1f)) { Text("Extraer texto") }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onAddPhoto, modifier = Modifier.weight(1f)) { Text("Agregar foto") }
            OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) { Text("Importar") }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onInsertBlank, modifier = Modifier.weight(1f)) { Text("Página en blanco") }
            OutlinedButton(onClick = onRemoveLast, modifier = Modifier.weight(1f)) { Text("Quitar última") }
        }
        Spacer(Modifier.height(12.dp))
        if (isProcessing) {
            Text("Procesando...", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
        }
        Button(onClick = onSave, enabled = !isProcessing && pages.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
            Text("Guardar documento")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Descartar") }
    }
}

@Composable
private fun PageThumb(file: File, index: Int) {
    val bmp = remember(file.absolutePath + file.lastModified()) {
        decodeScaled(file, 300)
    }
    Card(modifier = Modifier.size(width = 96.dp, height = 128.dp)) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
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
                    androidx.core.content.ContextCompat.getMainExecutor(context),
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
