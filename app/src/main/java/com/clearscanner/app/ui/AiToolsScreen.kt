package com.clearscanner.app.ui

import android.widget.Toast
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.clearscanner.app.scanner.ModelDownloader
import com.clearscanner.app.scanner.PageSegmenter
import com.clearscanner.app.settings.AppSettings
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Herramientas IA: descargas de los modelos locales (U²-Net-p para la
// hoja, datos de Tesseract para el OCR) con su avance, y los interruptores
// para prender y apagar cada herramienta.
private data class DownloadItem(
    val id: String,
    val name: String,
    val sizeLabel: String,
    val file: File,
    val url: String,
    val minSize: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiToolsScreen(
    settings: AppSettings,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val modelsDir = remember { File(context.filesDir, "models").apply { mkdirs() } }
    val tessdataDir = remember { File(context.filesDir, "tessdata").apply { mkdirs() } }
    var useAi by remember { mutableStateOf(settings.useAiPageDetection) }
    var ocrOn by remember { mutableStateOf(settings.aiOcrEnabled) }
    var downloading by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf(0f) }
    var refreshTick by remember { mutableStateOf(0) }

    val tessLang = settings.ocrTessLang()
    val tessLangs = tessLang.split("+").filter { it.isNotBlank() }
    val u2Item = remember {
        DownloadItem(
            id = "u2netp",
            name = "Modelo U²-Net-p (detecta la hoja)",
            sizeLabel = "4.7 MB",
            file = PageSegmenter.modelFile(modelsDir),
            url = PageSegmenter.MODEL_URL,
            minSize = PageSegmenter.MODEL_MIN_SIZE
        )
    }
    val tessItems = remember(refreshTick, tessLang) {
        tessLangs.map { lang ->
            DownloadItem(
                id = "tess_$lang",
                name = "Datos de OCR ($lang.traineddata)",
                sizeLabel = "",
                file = File(tessdataDir, "$lang.traineddata"),
                url = "https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main/$lang.traineddata",
                minSize = 500_000
            )
        }
    }

    fun isDownloaded(item: DownloadItem): Boolean {
        return item.file.exists() && item.file.length() >= item.minSize
    }

    fun startDownload(item: DownloadItem) {
        downloading = item.id
        progress = 0f
        scope.launch(Dispatchers.IO) {
            try {
                var lastReported = 0f
                ModelDownloader.download(item.url, item.file) { done, total ->
                    val p = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
                    if (p - lastReported >= 0.02f || p >= 1f) {
                        lastReported = p
                        scope.launch(Dispatchers.Main) { progress = p }
                    }
                }
                if (item.file.length() < item.minSize) {
                    item.file.delete()
                    throw Exception("Descarga incompleta")
                }
                withContext(Dispatchers.Main) {
                    downloading = null
                    progress = 0f
                    refreshTick++
                    Toast.makeText(context, "${item.name} descargado", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                item.file.delete()
                withContext(Dispatchers.Main) {
                    downloading = null
                    progress = 0f
                    Toast.makeText(context, "No se pudo descargar: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    @Composable
    fun DownloadRow(item: DownloadItem) {
        val downloaded = isDownloaded(item)
        val isDownloading = downloading == item.id
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.name)
                    Text(
                        if (isDownloading) "Descargando ${(progress * 100).toInt()}%"
                        else if (downloaded) "Descargado" + if (item.sizeLabel.isNotEmpty()) " (${item.sizeLabel})" else ""
                        else "No descargado" + if (item.sizeLabel.isNotEmpty()) " (${item.sizeLabel})" else "",
                        color = Color.Gray
                    )
                }
                Spacer(Modifier.width(8.dp))
                if (downloaded && !isDownloading) {
                    IconButton(onClick = {
                        item.file.delete()
                        refreshTick++
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar")
                    }
                }
                Button(
                    onClick = { if (!isDownloading) startDownload(item) },
                    enabled = !isDownloading && downloading == null
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (downloaded) "Volver a bajar" else "Descargar")
                }
            }
            if (isDownloading) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Herramientas IA")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Atrás")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp).verticalScroll(rememberScrollState())
        ) {
            Text("Detección de hoja (IA)", modifier = Modifier.padding(vertical = 8.dp))
            Text(
                "U²-Net-p encuentra la hoja como un objeto, así el marco verde ya no se confunde con las tablas ni con los dibujos de la tela. Se descarga una vez (4.7 MB) y luego corre en el teléfono, sin internet.",
                color = Color.Gray
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Detección de hoja con IA", modifier = Modifier.weight(1f))
                Switch(
                    checked = useAi,
                    onCheckedChange = {
                        useAi = it
                        settings.useAiPageDetection = it
                    }
                )
            }
            DownloadRow(u2Item)
            Spacer(Modifier.height(16.dp))
            Text("OCR", modifier = Modifier.padding(vertical = 8.dp))
            Text(
                "Lee el texto de las páginas. Idioma seleccionado en Configuración: ${settings.ocrLanguage} (usa $tessLang). Si cambias el idioma, descarga aquí sus datos.",
                color = Color.Gray
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("OCR", modifier = Modifier.weight(1f))
                Switch(
                    checked = ocrOn,
                    onCheckedChange = {
                        ocrOn = it
                        settings.aiOcrEnabled = it
                    }
                )
            }
            tessItems.forEach { DownloadRow(it) }
            Spacer(Modifier.height(24.dp))
        }
    }
}
