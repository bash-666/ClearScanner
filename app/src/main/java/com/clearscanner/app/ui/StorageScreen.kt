package com.clearscanner.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Desglose de lo que ocupa espacio la app: documentos, papelera,
// modelos de IA, datos de OCR, resto de archivos, registros y caché.
// Sirve para encontrar de dónde salen los MB cuando el total de
// "Datos del usuario" no cuadra con los documentos visibles.

data class StorageItem(val name: String, val detail: String, val bytes: Long)

fun dirSize(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    if (dir.isFile) return dir.length()
    var total = 0L
    dir.listFiles()?.forEach { total += dirSize(it) }
    return total
}

fun formatStorageSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.2f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var items by remember { mutableStateOf<List<StorageItem>>(emptyList()) }
    var cacheBytes by remember { mutableStateOf(0L) }
    var totalData by remember { mutableStateOf(0L) }
    var computing by remember { mutableStateOf(true) }
    var refreshTick by remember { mutableStateOf(0) }

    fun compute() {
        computing = true
        CoroutineScope(Dispatchers.IO).launch {
            val extRoot = context.getExternalFilesDir(null)
            val scansBase = context.getExternalFilesDir("scans") ?: context.filesDir
            val docsDir = File(scansBase, "scans")
            val trashDir = File(scansBase, "papelera")
            val modelsDir = File(context.filesDir, "models")
            val tessDir = File(context.filesDir, "tessdata")
            val docs = dirSize(docsDir)
            val trash = dirSize(trashDir)
            val models = dirSize(modelsDir)
            val tess = dirSize(tessDir)
            val filesTotal = dirSize(context.filesDir)
            val filesOther = (filesTotal - models - tess).coerceAtLeast(0L)
            val ocrLog = extRoot?.let { File(it, "ocr_log.txt") }?.let { if (it.exists()) it.length() else 0L } ?: 0L
            val camLog = extRoot?.let { File(it, "camera_log.txt") }?.let { if (it.exists()) it.length() else 0L } ?: 0L
            val logs = ocrLog + camLog
            val scansBaseSize = dirSize(scansBase)
            val extOther = (dirSize(extRoot) - scansBaseSize - logs).coerceAtLeast(0L)
            val cache = dirSize(context.cacheDir) + dirSize(context.externalCacheDir)
            val data = docs + trash + models + tess + filesOther + logs + extOther
            val docCount = docsDir.listFiles()?.count { it.isDirectory } ?: 0
            val list = listOf(
                StorageItem("Documentos", "$docCount documento(s) escaneado(s)", docs),
                StorageItem("Papelera", "Documentos eliminados", trash),
                StorageItem("Modelos IA", "U²-Net-p (detección de hoja)", models),
                StorageItem("Datos OCR", "Tesseract (spa + eng)", tess),
                StorageItem("Otros archivos internos", "Resto de archivos de la app", filesOther),
                StorageItem("Registros", "ocr_log.txt y camera_log.txt", logs),
                StorageItem("Otros archivos externos", "Resto en almacenamiento externo", extOther)
            )
            withContext(Dispatchers.Main) {
                items = list
                cacheBytes = cache
                totalData = data
                computing = false
            }
        }
    }

    LaunchedEffect(refreshTick) { compute() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Almacenamiento")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Atrás")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)
        ) {
            if (computing) {
                Text(tr("Calculando…"))
            } else {
                items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium)
                            Text(item.detail, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(formatStorageSize(item.bytes), style = MaterialTheme.typography.titleMedium)
                    }
                    Divider()
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text("Datos de la app: ${formatStorageSize(totalData)}", style = MaterialTheme.typography.titleMedium)
                Text("Caché: ${formatStorageSize(cacheBytes)} (se puede borrar sin perder nada)", style = MaterialTheme.typography.bodyMedium)
                Text("Total: ${formatStorageSize(totalData + cacheBytes)}", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = {
                    CoroutineScope(Dispatchers.IO).launch {
                        try { context.cacheDir?.listFiles()?.forEach { it.deleteRecursively() } } catch (_: Exception) { }
                        try { context.externalCacheDir?.listFiles()?.forEach { it.deleteRecursively() } } catch (_: Exception) { }
                        withContext(Dispatchers.Main) { refreshTick++ }
                    }
                }) { Text(tr("Vaciar caché")) }
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = { refreshTick++ }) { Text(tr("Actualizar")) }
            }
        }
    }
}
