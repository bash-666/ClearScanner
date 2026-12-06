package com.clearscanner.app.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import com.clearscanner.app.scanner.PdfGenerator
import com.clearscanner.app.scanner.PdfSecurity
import com.clearscanner.app.settings.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// Pantalla "Guardar en almacenamiento": formato, nombre, tamaño, contraseña
// opcional (solo PDF), carpeta de destino (selector del sistema) y
// sobrescritura. Guarda el PDF regenerado con la calidad elegida, o una
// imagen JPG por página.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveToStorageScreen(
    doc: ScanDocument,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val appSettings = remember { AppSettings(context) }

    var format by remember { mutableStateOf("pdf") }
    var fileName by remember { mutableStateOf(doc.name) }
    var quality by remember { mutableStateOf(PdfGenerator.Quality.Actual) }
    var passwordOn by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var folderUri by remember { mutableStateOf(appSettings.saveFolderUri) }
    var folderName by remember { mutableStateOf("") }
    var overwrite by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var formatMenuOpen by remember { mutableStateOf(false) }
    var sizeMenuOpen by remember { mutableStateOf(false) }

    // Nombre de la carpeta elegida (o vacío si no hay ninguna)
    fun refreshFolderName(uriString: String) {
        folderName = try {
            if (uriString.isBlank()) "" else
                DocumentFile.fromTreeUri(context, Uri.parse(uriString))?.name ?: ""
        } catch (_: Exception) { "" }
    }
    androidx.compose.runtime.LaunchedEffect(folderUri) { refreshFolderName(folderUri) }

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: Exception) { }
            appSettings.saveFolderUri = uri.toString()
            folderUri = uri.toString()
            refreshFolderName(uri.toString())
        }
    }

    val pageFiles = remember(doc.dir.absolutePath) {
        doc.dir.listFiles { f -> f.name.startsWith("page_") && f.name.endsWith(".jpg") }
            ?.sortedBy { it.name } ?: emptyList()
    }
    val actualBytes = remember(doc) { doc.pdfFile?.length() ?: pageFiles.sumOf { it.length() } }
    fun formatSize(bytes: Long): String {
        return if (bytes >= 1024 * 1024) String.format("%.2f MB", bytes / 1024.0 / 1024.0)
        else String.format("%d KB", bytes / 1024)
    }
    // Estimación del tamaño según la calidad (mismas proporciones que la
    // vista previa de PDF): Actual 1.0, Media 0.27, Pequeño 0.20, Más 0.15
    fun sizeLabel(q: PdfGenerator.Quality): String {
        val ratio = when (q) {
            PdfGenerator.Quality.Actual -> 1.0
            PdfGenerator.Quality.Media -> 0.27
            PdfGenerator.Quality.Pequeno -> 0.20
            PdfGenerator.Quality.MasPequeno -> 0.15
        }
        return "${q.label} (${formatSize((actualBytes * ratio).toLong())})"
    }

    fun doSave() {
        if (folderUri.isBlank()) {
            Toast.makeText(context, tr("Elige primero una carpeta con el botón …"), Toast.LENGTH_SHORT).show()
            return
        }
        if (fileName.isBlank()) {
            Toast.makeText(context, tr("Escribe un nombre de archivo"), Toast.LENGTH_SHORT).show()
            return
        }
        if (format == "pdf" && passwordOn && password.isBlank()) {
            Toast.makeText(context, tr("Escribe la contraseña o quita la casilla"), Toast.LENGTH_SHORT).show()
            return
        }
        if (pageFiles.isEmpty()) {
            Toast.makeText(context, tr("El documento no tiene páginas"), Toast.LENGTH_SHORT).show()
            return
        }
        isSaving = true
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val folder = DocumentFile.fromTreeUri(context, Uri.parse(folderUri))
                    ?: throw Exception("Carpeta no válida")
                if (format == "pdf") {
                    val displayName = "$fileName.pdf"
                    val existing = folder.findFile(displayName)
                    if (existing != null) {
                        if (!overwrite) throw Exception("Ya existe un archivo con ese nombre")
                        existing.delete()
                    }
                    val tmp = File(context.cacheDir, "save_${System.currentTimeMillis()}.pdf")
                    val pageSize = PdfGenerator.PAGE_SIZES.firstOrNull { it.name == appSettings.pageSize }
                        ?: PdfGenerator.PAGE_SIZES[1]
                    val orientation = try {
                        PdfGenerator.Orientation.valueOf(appSettings.orientation)
                    } catch (_: Exception) {
                        PdfGenerator.Orientation.Auto
                    }
                    val scaleMode = if (appSettings.scaleMode == "Adaptar a página entera") {
                        PdfGenerator.ScaleMode.FitPage
                    } else {
                        PdfGenerator.ScaleMode.FitWidthOrHeight
                    }
                    PdfGenerator.createPdf(pageFiles, tmp, pageSize, orientation, scaleMode, quality)
                    val outDoc = folder.createFile("application/pdf", displayName)
                        ?: throw Exception("No se pudo crear el archivo")
                    context.contentResolver.openOutputStream(outDoc.uri)?.use { out ->
                        if (passwordOn && password.isNotBlank()) {
                            PdfSecurity.encryptPdf(tmp, out, password)
                        } else {
                            tmp.inputStream().use { it.copyTo(out) }
                        }
                    } ?: throw Exception("No se pudo escribir el archivo")
                    tmp.delete()
                } else {
                    pageFiles.forEachIndexed { i, page ->
                        val displayName = if (pageFiles.size == 1) "$fileName.jpg" else "${fileName}_${i + 1}.jpg"
                        val existing = folder.findFile(displayName)
                        if (existing != null) {
                            if (!overwrite) throw Exception("Ya existe $displayName")
                            existing.delete()
                        }
                        val outDoc = folder.createFile("image/jpeg", displayName)
                            ?: throw Exception("No se pudo crear $displayName")
                        context.contentResolver.openOutputStream(outDoc.uri)?.use { out ->
                            page.inputStream().use { it.copyTo(out) }
                        } ?: throw Exception("No se pudo escribir $displayName")
                    }
                }
                withContext(Dispatchers.Main) {
                    isSaving = false
                    Toast.makeText(
                        context,
                        "Guardado en ${folderName.ifBlank { "la carpeta elegida" }}",
                        Toast.LENGTH_LONG
                    ).show()
                    onBack()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isSaving = false
                    Toast.makeText(context, "Error al guardar: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Guardar en almacenamiento")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Atrás")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Compartir como:", modifier = Modifier.weight(1f))
                Box {
                    Button(onClick = { formatMenuOpen = true }) {
                        Text(if (format == "pdf") ".pdf" else ".jpg")
                    }
                    DropdownMenu(expanded = formatMenuOpen, onDismissRequest = { formatMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(".pdf") },
                            onClick = { format = "pdf"; formatMenuOpen = false }
                        )
                        DropdownMenuItem(
                            text = { Text(".jpg") },
                            onClick = { format = "jpg"; formatMenuOpen = false }
                        )
                    }
                }
            }
            Column {
                Text(tr("Nombre de archivo:"))
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (format == "pdf") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Tamaño del archivo:", modifier = Modifier.weight(1f))
                    Box {
                        Button(onClick = { sizeMenuOpen = true }) {
                            Text(sizeLabel(quality))
                        }
                        DropdownMenu(expanded = sizeMenuOpen, onDismissRequest = { sizeMenuOpen = false }) {
                            PdfGenerator.Quality.values().forEach { q ->
                                DropdownMenuItem(
                                    text = { Text(sizeLabel(q)) },
                                    onClick = { quality = q; sizeMenuOpen = false }
                                )
                            }
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = passwordOn,
                    onCheckedChange = { if (format == "pdf") passwordOn = it },
                    enabled = format == "pdf"
                )
                Text("Contraseña:", modifier = Modifier.padding(end = 8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    singleLine = true,
                    enabled = format == "pdf" && passwordOn,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (passwordVisible) "Ocultar" else "Mostrar"
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Column {
                Text(tr("Carpeta de almacenamiento:"))
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (folderName.isBlank()) "ninguno" else folderName,
                        color = if (folderName.isBlank()) Color.Red else Color.Unspecified,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { folderPicker.launch(null) }) {
                        Text("…")
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = overwrite, onCheckedChange = { overwrite = it })
                Text(tr("Sobrescribir el archivo existente"))
            }
            if (isSaving) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(tr("Guardando…"))
            }
            Button(
                onClick = { doSave() },
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text(tr("Guardar en almacenamiento"))
            }
        }
    }
}
