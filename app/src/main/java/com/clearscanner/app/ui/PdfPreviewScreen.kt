package com.clearscanner.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.clearscanner.app.scanner.PdfGenerator
import com.clearscanner.app.scanner.PdfPageSize
import com.clearscanner.app.scanner.WatermarkHelper
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfPreviewScreen(
    doc: ScanDocument,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onPdfChanged: () -> Unit
) {
    val context = LocalContext.current
    var topMenuOpen by remember { mutableStateOf(false) }
    var sizeMenuOpen by remember { mutableStateOf(false) }
    var showWatermarkSheet by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var quality by remember { mutableStateOf(PdfGenerator.Quality.Actual) }
    var pageSize by remember { mutableStateOf(PdfGenerator.PAGE_SIZES[1]) }
    var orientation by remember { mutableStateOf(PdfGenerator.Orientation.Auto) }
    var scaleMode by remember { mutableStateOf(PdfGenerator.ScaleMode.FitPage) }
    var isProcessing by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableStateOf(0) }
    var wmPreview by remember { mutableStateOf<WatermarkPreview?>(null) }

    val pageFiles = remember(doc.dir.absolutePath, refreshKey) {
        doc.dir.listFiles { f -> f.name.startsWith("page_") && f.name.endsWith(".jpg") }
            ?.sortedBy { it.name } ?: emptyList()
    }
    val pdfFile = doc.pdfFile
    val actualSize = remember(pdfFile, refreshKey) {
        pdfFile?.length() ?: pageFiles.sumOf { it.length() }
    }
    val listState = rememberLazyListState()
    val currentPage = listState.firstVisibleItemIndex + 1

    fun formatSize(bytes: Long): String {
        return when {
            bytes >= 1024 * 1024 -> String.format("%.2f MB", bytes / 1024.0 / 1024.0)
            bytes >= 1024 -> String.format("~%d KB", bytes / 1024)
            else -> "$bytes B"
        }
    }

    fun estimatedSize(q: PdfGenerator.Quality): Long {
        return when (q) {
            PdfGenerator.Quality.Actual -> actualSize
            PdfGenerator.Quality.Media -> (actualSize * 0.27).toLong()
            PdfGenerator.Quality.Pequeno -> (actualSize * 0.20).toLong()
            PdfGenerator.Quality.MasPequeno -> (actualSize * 0.15).toLong()
        }
    }

    fun regeneratePdf(newQuality: PdfGenerator.Quality) {
        if (isProcessing) return
        isProcessing = true
        quality = newQuality
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val out = File(doc.dir, "output.pdf")
                PdfGenerator.createPdf(pageFiles, out, pageSize, orientation, scaleMode, newQuality)
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    refreshKey++
                    onPdfChanged()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    android.widget.Toast.makeText(context, "Error: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun regeneratePdfWithSettings(
        newPageSize: PdfPageSize,
        newOrientation: PdfGenerator.Orientation,
        newScale: PdfGenerator.ScaleMode
    ) {
        if (isProcessing) return
        isProcessing = true
        pageSize = newPageSize
        orientation = newOrientation
        scaleMode = newScale
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val out = File(doc.dir, "output.pdf")
                PdfGenerator.createPdf(pageFiles, out, newPageSize, newOrientation, newScale, quality)
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    refreshKey++
                    onPdfChanged()
                    android.widget.Toast.makeText(context, tr("Ajustes del PDF aplicados"), android.widget.Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    android.widget.Toast.makeText(context, "Error: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun applyWatermarkToPdf(
        text: String?,
        imageUri: Uri?,
        fontName: String,
        sizePx: Float,
        color: Int,
        opacity: Int,
        rotation: Float,
        cols: Int,
        rows: Int
    ) {
        if (isProcessing) return
        isProcessing = true
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val watermarked = mutableListOf<File>()
                pageFiles.forEachIndexed { index, file ->
                    val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return@forEachIndexed
                    val result = if (text != null) {
                        WatermarkHelper.applyTextWatermark(
                            bmp,
                            text,
                            WatermarkHelper.typefaceFor(fontName),
                            sizePx,
                            color,
                            opacity,
                            rotation,
                            cols,
                            rows
                        )
                    } else if (imageUri != null) {
                        val wm = try {
                            val stream = context.contentResolver.openInputStream(imageUri)
                            val decoded = BitmapFactory.decodeStream(stream)
                            stream?.close()
                            decoded
                        } catch (e: Exception) { null }
                        if (wm != null) {
                            val r = WatermarkHelper.applyImageWatermark(bmp, wm, opacity, rotation, cols, rows)
                            wm.recycle()
                            r
                        } else {
                            bmp
                        }
                    } else {
                        bmp
                    }
                    val out = File(context.cacheDir, "wm_${index}_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(out).use { result.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                    if (result !== bmp) result.recycle()
                    bmp.recycle()
                    watermarked.add(out)
                }
                val outPdf = File(doc.dir, "output.pdf")
                PdfGenerator.createPdf(watermarked, outPdf, pageSize, orientation, scaleMode, quality)
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    refreshKey++
                    onPdfChanged()
                    android.widget.Toast.makeText(context, tr("Marca de agua aplicada"), Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    android.widget.Toast.makeText(context, "Error: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (showSettings) {
        PdfSettingsScreen(
            pageSize = pageSize,
            orientation = orientation,
            scaleMode = scaleMode,
            onBack = { showSettings = false },
            onApply = { newSize, newOrientation, newScale ->
                showSettings = false
                regeneratePdfWithSettings(newSize, newOrientation, newScale)
            }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${doc.name}.pdf") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Atrás")
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { topMenuOpen = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Más opciones")
                        }
                        DropdownMenu(expanded = topMenuOpen, onDismissRequest = { topMenuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(tr("Ajustes del PDF")) },
                                leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                                onClick = { topMenuOpen = false; showSettings = true }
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
            Column {
                if (showWatermarkSheet) {
                    WatermarkEditorPanel(
                        onClose = { showWatermarkSheet = false; wmPreview = null },
                        onPreviewChange = { wmPreview = it },
                        onApplyText = { text, fontName, sizePx, color, opacity, rotation, cols, rows ->
                            showWatermarkSheet = false
                            applyWatermarkToPdf(text, null, fontName, sizePx, color, opacity, rotation, cols, rows)
                        },
                        onApplyImage = { uri, opacity, rotation, cols, rows ->
                            showWatermarkSheet = false
                            applyWatermarkToPdf(null, uri, "Sans Serif", 32f, AndroidColor.BLACK, opacity, rotation, cols, rows)
                        }
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().background(Color.Black).padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box {
                                IconButton(onClick = { sizeMenuOpen = true }) {
                                    Icon(Icons.Default.Description, contentDescription = "Tamaño del archivo", tint = Color.White)
                                }
                                DropdownMenu(expanded = sizeMenuOpen, onDismissRequest = { sizeMenuOpen = false }) {
                                    PdfGenerator.Quality.values().forEach { q ->
                                        DropdownMenuItem(
                                            text = { Text("${q.label} (${formatSize(estimatedSize(q))})") },
                                            onClick = {
                                                sizeMenuOpen = false
                                                regeneratePdf(q)
                                            }
                                        )
                                    }
                                }
                            }
                            Text("Tamaño del archivo", color = Color.White, style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
                            Text(formatSize(actualSize), color = Color.White, style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(onClick = { showWatermarkSheet = true }) {
                                Icon(Icons.Default.Description, contentDescription = "Marca de agua", tint = Color.White)
                            }
                            Text("Marca de agua", color = Color.White, style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(onClick = onShare) {
                                Icon(Icons.Default.Share, contentDescription = "Compartir", tint = Color.White)
                            }
                            Text(tr("Compartir"), color = Color.White, style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding).background(Color(0xFFEEEEEE))) {
            if (pageFiles.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(tr("Sin páginas"))
                }
            } else {
                // Preview renders the real PDF (via PdfRenderer) so an applied
                // watermark is visible here, not just in the saved file.
                val pdfPath = pdfFile?.absolutePath
                val renderedPages = remember(pdfPath, pdfFile?.lastModified(), refreshKey) {
                    renderPdfPages(pdfFile, 2000)
                }
                val previewCount = if (renderedPages.isNotEmpty()) renderedPages.size else pageFiles.size
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                    items(previewCount) { index ->
                        val wm = wmPreview
                        val bmp = remember(pdfPath, index, refreshKey, wm, renderedPages.size) {
                            val base = if (renderedPages.isNotEmpty()) {
                                renderedPages.getOrNull(index)?.copy(Bitmap.Config.ARGB_8888, true)
                            } else {
                                pageFiles.getOrNull(index)?.let { decodeScaled(it, 1200) }
                            } ?: return@remember null
                            if (wm == null) {
                                base
                            } else if (wm.text != null) {
                                val result = WatermarkHelper.applyTextWatermark(
                                    base, wm.text, WatermarkHelper.typefaceFor(wm.fontName),
                                    wm.sizePx, wm.color, wm.opacity, wm.rotation, wm.cols, wm.rows
                                )
                                if (result !== base) base.recycle()
                                result
                            } else if (wm.imageUri != null) {
                                val wmBmp = try {
                                    val stream = context.contentResolver.openInputStream(wm.imageUri)
                                    val decoded = BitmapFactory.decodeStream(stream)
                                    stream?.close()
                                    decoded
                                } catch (e: Exception) { null }
                                if (wmBmp != null) {
                                    val result = WatermarkHelper.applyImageWatermark(base, wmBmp, wm.opacity, wm.rotation, wm.cols, wm.rows)
                                    wmBmp.recycle()
                                    if (result !== base) base.recycle()
                                    result
                                } else {
                                    base
                                }
                            } else {
                                base
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .background(Color.White)
                        ) {
                            if (bmp != null) {
                                androidx.compose.foundation.Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Página ${index + 1}",
                                    modifier = Modifier.fillMaxWidth().aspectRatio(bmp.width.toFloat() / bmp.height.toFloat()),
                                    contentScale = ContentScale.Fit
                                )
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("$currentPage", color = Color.White)
                }
                if (isProcessing) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Procesando...", color = Color.Black)
                    }
                }
            }
        }
    }
}

data class WatermarkPreview(
    val text: String?,
    val imageUri: Uri?,
    val fontName: String,
    val sizePx: Float,
    val color: Int,
    val opacity: Int,
    val rotation: Float,
    val cols: Int,
    val rows: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WatermarkEditorPanel(
    onClose: () -> Unit,
    onPreviewChange: (WatermarkPreview?) -> Unit,
    onApplyText: (String, String, Float, Int, Int, Float, Int, Int) -> Unit,
    onApplyImage: (Uri, Int, Float, Int, Int) -> Unit
) {
    val context = LocalContext.current
    var watermarkType by remember { mutableStateOf<String?>(null) }
    var watermarkText by remember { mutableStateOf("Confidential") }
    var fontName by remember { mutableStateOf("Sans Serif") }
    var fontSize by remember { mutableStateOf(32f) }
    var watermarkColor by remember { mutableStateOf(AndroidColor.GRAY) }
    var opacity by remember { mutableStateOf(32f) }
    var cols by remember { mutableStateOf(6f) }
    var rows by remember { mutableStateOf(4f) }
    var rotation by remember { mutableStateOf(45f) }
    var editorTab by remember { mutableStateOf(0) }
    var watermarkEnabled by remember { mutableStateOf(true) }
    var showTextDialog by remember { mutableStateOf(false) }
    var showFontDialog by remember { mutableStateOf(false) }
    var showColorDialog by remember { mutableStateOf(false) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            imageUri = uri
            watermarkType = "Imagen"
        }
    }

    // Live preview: report current watermark settings so the PDF pages show it
    androidx.compose.runtime.LaunchedEffect(
        watermarkType, watermarkText, fontName, fontSize, watermarkColor,
        opacity, cols, rows, rotation, imageUri, watermarkEnabled
    ) {
        if (watermarkType != null && watermarkEnabled) {
            onPreviewChange(
                WatermarkPreview(
                    text = if (watermarkType == "Texto") watermarkText else null,
                    imageUri = if (watermarkType == "Imagen") imageUri else null,
                    fontName = fontName,
                    sizePx = fontSize * 3,
                    color = watermarkColor,
                    opacity = opacity.toInt(),
                    rotation = rotation,
                    cols = cols.toInt(),
                    rows = rows.toInt()
                )
            )
        } else {
            onPreviewChange(null)
        }
    }

    if (showTextDialog) {
        var newText by remember { mutableStateOf(watermarkText) }
        AlertDialog(
            onDismissRequest = { showTextDialog = false },
            title = { Text(tr("Ingrese texto")) },
            text = {
                OutlinedTextField(
                    value = newText,
                    onValueChange = { newText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    watermarkText = newText
                    showTextDialog = false
                }) { Text(tr("Aceptar")) }
            },
            dismissButton = {
                TextButton(onClick = { showTextDialog = false }) { Text(tr("Cancelar")) }
            }
        )
    }

    if (showFontDialog) {
        AlertDialog(
            onDismissRequest = { showFontDialog = false },
            title = { Text(tr("Elegir fuente")) },
            text = {
                Column {
                    WatermarkHelper.FONT_NAMES.forEach { name ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                fontName = name
                                showFontDialog = false
                            }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(name, modifier = Modifier.weight(1f))
                            if (fontName == name) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF00ABA9))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFontDialog = false }) { Text(tr("Cerrar")) }
            }
        )
    }

    if (showColorDialog) {
        var selectedColor by remember { mutableStateOf(watermarkColor) }
        AlertDialog(
            onDismissRequest = { showColorDialog = false },
            title = { Text(tr("Selecciona un color")) },
            text = {
                Column {
                    val colors = listOf(
                        AndroidColor.GRAY, AndroidColor.RED, AndroidColor.MAGENTA,
                        AndroidColor.rgb(255, 0, 255), AndroidColor.rgb(128, 0, 128),
                        AndroidColor.rgb(75, 0, 130), AndroidColor.BLUE, AndroidColor.rgb(0, 150, 255),
                        AndroidColor.rgb(0, 170, 255), AndroidColor.CYAN, AndroidColor.rgb(0, 150, 136),
                        AndroidColor.GREEN, AndroidColor.rgb(139, 195, 74), AndroidColor.YELLOW,
                        AndroidColor.rgb(255, 235, 59), AndroidColor.rgb(255, 152, 0), AndroidColor.rgb(121, 85, 72),
                        AndroidColor.rgb(96, 125, 139), AndroidColor.LTGRAY, AndroidColor.WHITE,
                        AndroidColor.rgb(200, 200, 200), AndroidColor.rgb(160, 160, 160), AndroidColor.rgb(120, 120, 120),
                        AndroidColor.BLACK
                    )
                    val rowsList = colors.chunked(4)
                    rowsList.forEach { rowColors ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                            rowColors.forEach { c ->
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(
                                            Color(
                                                AndroidColor.red(c) / 255f,
                                                AndroidColor.green(c) / 255f,
                                                AndroidColor.blue(c) / 255f,
                                                AndroidColor.alpha(c) / 255f
                                            ),
                                            CircleShape
                                        )
                                        .border(
                                            2.dp,
                                            if (selectedColor == c) Color(0xFF00ABA9) else Color.Transparent,
                                            CircleShape
                                        )
                                        .clickable { selectedColor = c }
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { showColorDialog = false }) { Text(tr("Personalizar")) }
                        TextButton(onClick = {
                            watermarkColor = selectedColor
                            showColorDialog = false
                        }) { Text(tr("Seleccionar")) }
                    }
                }
            },
            confirmButton = {}
        )
    }

    Column(modifier = Modifier.fillMaxWidth().background(Color.DarkGray).padding(12.dp)) {
        if (watermarkType == null) {
            Text("Elegir tipo de marca de agua", color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { watermarkType = "Texto" }.padding(12.dp)) {
                    Icon(Icons.Default.Description, contentDescription = "Texto", tint = Color.White, modifier = Modifier.size(32.dp))
                    Text(tr("Texto"), color = Color.White)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { imagePicker.launch("image/*") }.padding(12.dp)) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = "Imagen", tint = Color.White, modifier = Modifier.size(32.dp))
                    Text(tr("Imagen"), color = Color.White)
                }
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onClose) { Text(tr("Cerrar"), color = Color.White) }
            }
        } else {
            // Editor toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { editorTab = 0 }) {
                    Icon(Icons.Default.Description, contentDescription = "Texto", tint = if (editorTab == 0) Color(0xFF00ABA9) else Color.White)
                }
                IconButton(onClick = { editorTab = 1 }) {
                    Icon(Icons.Default.Tune, contentDescription = "Color", tint = if (editorTab == 1) Color(0xFF00ABA9) else Color.White)
                }
                IconButton(onClick = { editorTab = 2 }) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = "Patrón", tint = if (editorTab == 2) Color(0xFF00ABA9) else Color.White)
                }
                IconButton(onClick = { editorTab = 3 }) {
                    Icon(Icons.Default.Tune, contentDescription = "Ajustes", tint = if (editorTab == 3) Color(0xFF00ABA9) else Color.White)
                }
                Switch(
                    checked = watermarkEnabled,
                    onCheckedChange = { enabled ->
                        watermarkEnabled = enabled
                        if (!enabled) {
                            if (watermarkType == "Texto") {
                                onApplyText(watermarkText, fontName, fontSize * 3, watermarkColor, opacity.toInt(), rotation, cols.toInt(), rows.toInt())
                            } else if (imageUri != null) {
                                onApplyImage(imageUri!!, opacity.toInt(), rotation, cols.toInt(), rows.toInt())
                            }
                        }
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
            when (editorTab) {
                0 -> {
                    if (watermarkType == "Texto") {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Tt", color = Color.White, modifier = Modifier.width(32.dp))
                            Text(watermarkText, color = Color.White, modifier = Modifier.weight(1f))
                            IconButton(onClick = { showTextDialog = true }) {
                                Icon(Icons.Default.Edit, contentDescription = "Editar texto", tint = Color.White)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("A", color = Color.White, modifier = Modifier.width(32.dp))
                            Text(fontName, color = Color.White, modifier = Modifier.weight(1f))
                            IconButton(onClick = { showFontDialog = true }) {
                                Icon(Icons.Default.Edit, contentDescription = "Editar fuente", tint = Color.White)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(tr("Tamaño"), color = Color.White, modifier = Modifier.width(70.dp))
                            Slider(
                                value = fontSize,
                                onValueChange = { fontSize = it },
                                valueRange = 8f..72f,
                                modifier = Modifier.weight(1f)
                            )
                            Text("${fontSize.toInt()}", color = Color.White, modifier = Modifier.width(32.dp))
                        }
                    } else {
                        Text("Imagen seleccionada", color = Color.White)
                    }
                }
                1 -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            AndroidColor.BLACK, AndroidColor.DKGRAY, AndroidColor.GRAY,
                            AndroidColor.LTGRAY, AndroidColor.WHITE, AndroidColor.BLUE
                        ).forEach { c ->
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(
                                        Color(
                                            AndroidColor.red(c) / 255f,
                                            AndroidColor.green(c) / 255f,
                                            AndroidColor.blue(c) / 255f,
                                            AndroidColor.alpha(c) / 255f
                                        ),
                                        CircleShape
                                    )
                                    .border(
                                        2.dp,
                                        if (watermarkColor == c) Color(0xFF00ABA9) else Color.Transparent,
                                        CircleShape
                                    )
                                    .clickable { showColorDialog = true; watermarkColor = c }
                            )
                        }
                        IconButton(onClick = { showColorDialog = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Más colores", tint = Color.White)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Opacidad", color = Color.White, modifier = Modifier.width(70.dp))
                        Slider(
                            value = opacity,
                            onValueChange = { opacity = it },
                            valueRange = 0f..100f,
                            modifier = Modifier.weight(1f)
                        )
                        Text("${opacity.toInt()}", color = Color.White, modifier = Modifier.width(32.dp))
                    }
                }
                2 -> {
                    val patterns = listOf(2 to 2, 3 to 2, 4 to 2, 2 to 3, 3 to 3, 4 to 3, 2 to 4, 3 to 4, 4 to 4)
                    Column {
                        patterns.chunked(3).forEach { rowPatterns ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                                rowPatterns.forEach { (pc, pr) ->
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .background(
                                                if (cols.toInt() == pc && rows.toInt() == pr) Color(0xFF00ABA9) else Color.Gray,
                                                RoundedCornerShape(4.dp)
                                            )
                                            .clickable { cols = pc.toFloat(); rows = pr.toFloat() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Canvas(modifier = Modifier.size(40.dp)) {
                                            val cw = size.width / pc
                                            val ch = size.height / pr
                                            for (r in 0 until pr) {
                                                for (c in 0 until pc) {
                                                    drawRect(
                                                        color = androidx.compose.ui.graphics.Color.White,
                                                        topLeft = androidx.compose.ui.geometry.Offset(c * cw + 2f, r * ch + 2f),
                                                        size = androidx.compose.ui.geometry.Size(cw - 4f, ch - 4f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Columnas", color = Color.White, modifier = Modifier.width(80.dp))
                        Slider(
                            value = cols,
                            onValueChange = { cols = it },
                            valueRange = 1f..6f,
                            modifier = Modifier.weight(1f)
                        )
                        Text("${cols.toInt()}", color = Color.White, modifier = Modifier.width(32.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Filas", color = Color.White, modifier = Modifier.width(80.dp))
                        Slider(
                            value = rows,
                            onValueChange = { rows = it },
                            valueRange = 1f..6f,
                            modifier = Modifier.weight(1f)
                        )
                        Text("${rows.toInt()}", color = Color.White, modifier = Modifier.width(32.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Rotación", color = Color.White, modifier = Modifier.width(80.dp))
                        Slider(
                            value = rotation,
                            onValueChange = { rotation = it },
                            valueRange = 0f..90f,
                            modifier = Modifier.weight(1f)
                        )
                        Text("${rotation.toInt()}°", color = Color.White, modifier = Modifier.width(40.dp))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onClose) { Text(tr("Cerrar"), color = Color.White) }
                TextButton(onClick = {
                    if (watermarkType == "Texto") {
                        onApplyText(watermarkText, fontName, fontSize * 3, watermarkColor, opacity.toInt(), rotation, cols.toInt(), rows.toInt())
                    } else if (imageUri != null) {
                        onApplyImage(imageUri!!, opacity.toInt(), rotation, cols.toInt(), rows.toInt())
                    }
                }) { Text(tr("Aplicar"), color = Color.White) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PdfSettingsScreen(
    pageSize: PdfPageSize,
    orientation: PdfGenerator.Orientation,
    scaleMode: PdfGenerator.ScaleMode,
    onBack: () -> Unit,
    onApply: (PdfPageSize, PdfGenerator.Orientation, PdfGenerator.ScaleMode) -> Unit
) {
    var selectedSize by remember { mutableStateOf(pageSize) }
    var selectedOrientation by remember { mutableStateOf(orientation) }
    var selectedScale by remember { mutableStateOf(scaleMode) }
    var sizeMenuOpen by remember { mutableStateOf(false) }
    var orientationMenuOpen by remember { mutableStateOf(false) }
    var scaleMenuOpen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Ajustes del PDF")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Atrás")
                    }
                },
                actions = {
                    IconButton(onClick = { onApply(selectedSize, selectedOrientation, selectedScale) }) {
                        Icon(Icons.Default.Check, contentDescription = "Aplicar")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text(tr("Tamaño de la página"), modifier = Modifier.weight(1f))
                Box {
                    Button(onClick = { sizeMenuOpen = true }) { Text(selectedSize.name) }
                    DropdownMenu(expanded = sizeMenuOpen, onDismissRequest = { sizeMenuOpen = false }) {
                        PdfGenerator.PAGE_SIZES.forEach { size ->
                            DropdownMenuItem(
                                text = { Text(size.name) },
                                onClick = { selectedSize = size; sizeMenuOpen = false }
                            )
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text(tr("Orientación de la página"), modifier = Modifier.weight(1f))
                Box {
                    Button(onClick = { orientationMenuOpen = true }) {
                        Text(
                            when (selectedOrientation) {
                                PdfGenerator.Orientation.Auto -> tr("Auto")
                                PdfGenerator.Orientation.Vertical -> tr("Vertical")
                                PdfGenerator.Orientation.Horizontal -> tr("Horizontal")
                            }
                        )
                    }
                    DropdownMenu(expanded = orientationMenuOpen, onDismissRequest = { orientationMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(tr("Vertical")) },
                            onClick = { selectedOrientation = PdfGenerator.Orientation.Vertical; orientationMenuOpen = false }
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Horizontal")) },
                            onClick = { selectedOrientation = PdfGenerator.Orientation.Horizontal; orientationMenuOpen = false }
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Auto")) },
                            onClick = { selectedOrientation = PdfGenerator.Orientation.Auto; orientationMenuOpen = false }
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text(tr("Escala de la imagen"), modifier = Modifier.weight(1f))
                Box {
                    Button(onClick = { scaleMenuOpen = true }) {
                        Text(
                            when (selectedScale) {
                                PdfGenerator.ScaleMode.FitWidthOrHeight -> "Adaptar a anchura o altura"
                                PdfGenerator.ScaleMode.FitPage -> "Adaptar a página entera"
                            }
                        )
                    }
                    DropdownMenu(expanded = scaleMenuOpen, onDismissRequest = { scaleMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(tr("Adaptar a anchura o altura")) },
                            onClick = { selectedScale = PdfGenerator.ScaleMode.FitWidthOrHeight; scaleMenuOpen = false }
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Adaptar a página entera")) },
                            onClick = { selectedScale = PdfGenerator.ScaleMode.FitPage; scaleMenuOpen = false }
                        )
                    }
                }
            }
        }
    }
}

private fun renderPdfPages(pdfFile: File?, maxWidth: Int): List<Bitmap> {
    if (pdfFile == null || !pdfFile.exists()) return emptyList()
    return try {
        val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
        val renderer = PdfRenderer(pfd)
        val pages = mutableListOf<Bitmap>()
        for (i in 0 until renderer.pageCount) {
            val page = renderer.openPage(i)
            val scale = maxWidth.toFloat() / page.width
            val w = (page.width * scale).toInt().coerceAtLeast(100)
            val h = (page.height * scale).toInt().coerceAtLeast(100)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()
            pages.add(bmp)
        }
        renderer.close()
        pfd.close()
        pages
    } catch (e: Exception) {
        emptyList()
    }
}

private fun decodeScaled(file: File, maxDim: Int): Bitmap? {
    return try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        if (opts.outWidth <= 0) return null
        var sample = 1
        while (maxOf(opts.outWidth, opts.outHeight) / sample > maxDim) sample *= 2
        val o2 = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(file.absolutePath, o2)
    } catch (e: Exception) {
        null
    }
}
