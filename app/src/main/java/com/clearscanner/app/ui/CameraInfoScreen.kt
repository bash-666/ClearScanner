package com.clearscanner.app.ui

import android.content.Context
import android.content.Intent
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Informe de las APIs de cámara del teléfono: qué cámaras hay, qué nivel
// de Camera2 exponen, qué tamaños JPEG soportan y cuál conviene usar.
// También se guarda como log en camera_log.txt para compartirlo.

// Capacidades de la cámara trasera (la que usa el escáner), leídas en
// vivo de Camera2. La app usa esto para auto-configurarse: el log es
// solo la versión legible de estos mismos datos.
data class BackCameraInfo(
    val level: String,
    val maxJpeg: android.util.Size?,
    val jpegSizes: List<android.util.Size>
)

fun queryBackCameraInfo(context: Context): BackCameraInfo {
    var level = "desconocido"
    var sizes: List<android.util.Size> = emptyList()
    try {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        for (id in manager.cameraIdList) {
            val c = manager.getCameraCharacteristics(id)
            if (c.get(CameraCharacteristics.LENS_FACING) != CameraCharacteristics.LENS_FACING_BACK) continue
            level = when (c.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)) {
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY -> "LEGACY"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "LIMITED"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "FULL"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "LEVEL_3"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_EXTERNAL -> "EXTERNAL"
                else -> "desconocido"
            }
            val map = c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            sizes = map?.getOutputSizes(ImageFormat.JPEG)
                ?.sortedByDescending { it.width * it.height }
                ?.distinct() ?: emptyList()
            break
        }
    } catch (_: Exception) { }
    return BackCameraInfo(level, sizes.firstOrNull(), sizes)
}

// "3840x2160 (16:9, 8.3MP)" — el mismo formato que muestra la tuerca
// de la cámara, para que la resolución guardada coincida con la lista.
fun formatCameraResolution(size: android.util.Size): String {
    val mp = size.width * size.height / 1_000_000.0
    val g = gcd(size.width, size.height)
    val ratio = "${size.width / g}:${size.height / g}"
    return "${size.width}x${size.height} ($ratio, ${String.format(Locale.US, "%.1f", mp)}MP)"
}

private fun gcd(a: Int, b: Int): Int {
    var x = a
    var y = b
    while (y != 0) {
        val t = x % y
        x = y
        y = t
    }
    return x
}
fun buildCameraReport(context: Context): String {
    val sb = StringBuilder()
    val date = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
    sb.appendLine("APIs de cámara — ClearScanner")
    sb.appendLine("Fecha: $date")
    sb.appendLine("Teléfono: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})")
    sb.appendLine()
    sb.appendLine("LO QUE USA LA APP AHORA:")
    sb.appendLine("- CameraX (Jetpack) 1.4.2, sobre la API Camera2 de Android.")
    sb.appendLine("- NO usa la vieja API Camera1 ni la app de cámara del sistema,")
    sb.appendLine("  salvo que actives 'Usar cámara del sistema' en Configuración.")
    sb.appendLine("- Enfoque automático (CONTROL_AF_MODE_AUTO), con")
    sb.appendLine("  enfoque al centro antes de disparar.")
    sb.appendLine("- Exposición: -1 paso para que las hojas blancas no se quemen.")
    sb.appendLine("- La app lee las capacidades de la cámara y se configura sola")
    sb.appendLine("  (resolución a la más alta real, calidad Alta para documentos).")
    sb.appendLine("- Captura: JPEG, resolución elegida en la tuerca de la cámara")
    sb.appendLine("  (por defecto la más alta que soporta tu cámara), calidad Alta.")
    sb.appendLine()
    sb.appendLine("CÁMARAS DEL TELÉFONO:")
    var backLevel = ""
    var backMaxMp = 0.0
    try {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        for (id in manager.cameraIdList) {
            val c = manager.getCameraCharacteristics(id)
            val facing = when (c.get(CameraCharacteristics.LENS_FACING)) {
                CameraCharacteristics.LENS_FACING_BACK -> "trasera"
                CameraCharacteristics.LENS_FACING_FRONT -> "frontal"
                CameraCharacteristics.LENS_FACING_EXTERNAL -> "externa"
                else -> "?"
            }
            val level = when (c.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)) {
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY -> "LEGACY"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "LIMITED"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "FULL"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "LEVEL_3"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_EXTERNAL -> "EXTERNAL"
                else -> "desconocido"
            }
            val caps = c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)?.toList() ?: emptyList()
            val raw = caps.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW)
            val map = c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            val jpegSizes = map?.getOutputSizes(ImageFormat.JPEG)?.sortedByDescending { it.width * it.height }
            val maxJpeg = jpegSizes?.firstOrNull()
            val maxMp = if (maxJpeg != null) maxJpeg.width * maxJpeg.height / 1_000_000.0 else 0.0
            if (facing == "trasera") {
                backLevel = level
                backMaxMp = maxMp
            }
            sb.appendLine("- Cámara $id ($facing): nivel $level, JPEG máx. " +
                (if (maxJpeg != null) "${maxJpeg.width}x${maxJpeg.height} (%.1f MP)".format(maxMp) else "?") +
                ", RAW: " + if (raw) "sí" else "no")
        }
    } catch (e: Exception) {
        sb.appendLine("No se pudo leer la lista de cámaras: ${e.message}")
    }
    sb.appendLine()
    sb.appendLine("RECOMENDACIÓN (cámara trasera, nivel $backLevel, %.1f MP):".format(backMaxMp))
    when (backLevel) {
        "FULL", "LEVEL_3" -> {
            sb.appendLine("Usa la cámara de la app (CameraX): el teléfono expone")
            sb.appendLine("control total (enfoque, exposición, resolución). Déjala")
            sb.appendLine("como está; la cámara del sistema no aportaría nada.")
        }
        "LIMITED" -> {
            sb.appendLine("La cámara de la app funciona, pero el fabricante limita")
            sb.appendLine("el control manual. Si las fotos salen mal enfocadas o")
            sb.appendLine("quemadas, prueba 'Usar cámara del sistema' en")
            sb.appendLine("Configuración: la app del fabricante optimiza mejor")
            sb.appendLine("este sensor.")
        }
        "LEGACY" -> {
            sb.appendLine("Usa la cámara del sistema: este teléfono solo expone")
            sb.appendLine("la API antigua. La app del fabricante aprovecha mejor")
            sb.appendLine("el sensor que CameraX aquí.")
        }
        else -> {
            sb.appendLine("No se pudo determinar el nivel. Prueba la cámara de la")
            sb.appendLine("app y, si las fotos salen mal, la cámara del sistema.")
        }
    }
    return sb.toString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraInfoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val report = remember { buildCameraReport(context) }
    var logPath by remember { androidx.compose.runtime.mutableStateOf("") }
    LaunchedEffect(Unit) {
        try {
            val dir = context.getExternalFilesDir(null) ?: context.filesDir
            val logFile = File(dir, "camera_log.txt")
            logFile.writeText(report)
            logPath = logFile.absolutePath
        } catch (_: Exception) { }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Información de cámara")) },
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
                .verticalScroll(rememberScrollState())
        ) {
            Text(report)
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    try {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Log de cámara — ClearScanner")
                            putExtra(Intent.EXTRA_TEXT, report)
                        }
                        context.startActivity(Intent.createChooser(intent, "Compartir log"))
                    } catch (e: Exception) {
                        Toast.makeText(context, "No se pudo compartir: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(tr("Compartir log"))
            }
            Spacer(Modifier.height(8.dp))
            if (logPath.isNotBlank()) {
                Text("Log guardado en: $logPath", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
