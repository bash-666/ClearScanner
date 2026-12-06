package com.clearscanner.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.clearscanner.app.scanner.PdfGenerator
import com.clearscanner.app.settings.AppSettings
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------- Helpers ----------

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        color = Color(0xFF00ABA9),
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(title)
        Text(subtitle, color = Color.Gray)
    }
    Divider()
}

@Composable
private fun SettingCheckRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, modifier = Modifier.weight(1f))
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
    }
    Divider()
}

@Composable
private fun <T> RadioDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    description: String? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                if (description != null) {
                    Text(description, modifier = Modifier.padding(bottom = 8.dp))
                }
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            onSelect(value)
                            onDismiss()
                        }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected == value, onClick = { onSelect(value); onDismiss() })
                        Text(label)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr("CANCELAR")) }
        }
    )
}

// ---------- Configuración ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onOpenCameraInfo: () -> Unit = {},
    onOpenStorage: () -> Unit = {}
) {
    val context = LocalContext.current
    var theme by remember { mutableStateOf(settings.theme) }
    var accent by remember { mutableStateOf(settings.accentColor) }
    var customCamera by remember { mutableStateOf(settings.customCamera) }
    var cameraEngine by remember { mutableStateOf(settings.cameraEngine) }
    var useSystemCamera by remember { mutableStateOf(settings.useSystemCamera) }
    var shutterSound by remember { mutableStateOf(settings.shutterSound) }
    var imageQuality by remember { mutableStateOf(settings.imageQuality) }
    var saveScanned by remember { mutableStateOf(settings.saveScannedImage) }
    var fileNameFormat by remember { mutableStateOf(settings.fileNameFormat) }
    var docName by remember { mutableStateOf(settings.docName) }
    var pageSize by remember { mutableStateOf(settings.pageSize) }
    var dpi by remember { mutableStateOf(settings.dpi) }
    var orientation by remember { mutableStateOf(settings.orientation) }
    var scaleMode by remember { mutableStateOf(settings.scaleMode) }
    var emailTo by remember { mutableStateOf(settings.defaultEmailTo) }
    var emailSubject by remember { mutableStateOf(settings.defaultEmailSubject) }
    var ocrLanguage by remember { mutableStateOf(settings.ocrLanguage) }
    var appLanguage by remember { mutableStateOf(settings.appLanguage) }

    var dialog by remember { mutableStateOf<String?>(null) }
    var showDocNameEditor by remember { mutableStateOf(false) }
    var showEmailToEditor by remember { mutableStateOf(false) }
    var showEmailSubjectEditor by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Configuración")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Atrás")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
        ) {
            SectionTitle(tr("Tema"))
            SettingRow(tr("Elegir tema"), theme) { dialog = "theme" }
            Row(
                modifier = Modifier.fillMaxWidth().clickable { dialog = "color" }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(tr("Color"), modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier.size(28.dp).background(Color(accent), CircleShape)
                )
            }
            Divider()

            SectionTitle(tr("Escaneo"))
            SettingCheckRow("Usar cámara customizada (para...)", customCamera) {
                customCamera = it; settings.customCamera = it
            }
            SettingRow(tr("Motor de cámara"), if (cameraEngine == "CameraX") "CameraX (recomendado – mejor calidad)" else "Camera1 (antiguo – mejor para dispositivos más antiguos)") { dialog = "engine" }
            SettingCheckRow("Usar cámara del sistema (la app de cámara del teléfono)", useSystemCamera) {
                useSystemCamera = it; settings.useSystemCamera = it
            }
            SettingRow("Información de cámara (qué APIs usa este teléfono)", tr("Ver log")) { onOpenCameraInfo() }
            SettingRow(tr("Almacenamiento (qué ocupa espacio)"), tr("Ver desglose")) { onOpenStorage() }
            SettingCheckRow("Sonido del obturador", shutterSound) {
                shutterSound = it; settings.shutterSound = it
            }
            SettingRow(tr("Calidad de imagen"), "$imageQuality · Compresión al guardar, no cambia el tamaño") { dialog = "quality" }
            SettingCheckRow("Guardar la imagen escaneada a l...", saveScanned) {
                saveScanned = it; settings.saveScannedImage = it
            }
            SettingRow(tr("Formato del nombre de archivo para gua..."), "$fileNameFormat\nEjemplo: 12345.jpg") { dialog = "filename" }

            SectionTitle("PDF")
            SettingRow(tr("Nombre del documento"), docName) { showDocNameEditor = true }
            SettingRow(tr("Tamaño de la página"), pageSize) { dialog = "pagesize" }
            SettingRow(tr("Resolución"), "$dpi DPI") { dialog = "dpi" }
            SettingRow(tr("Orientación de la página"), orientation) { dialog = "orientation" }
            SettingRow(tr("Escala de la imagen"), scaleMode) { dialog = "scale" }

            SectionTitle(tr("Correo por defecto"))
            SettingRow(tr("To"), emailTo) { showEmailToEditor = true }
            SettingRow(tr("Subject"), emailSubject) { showEmailSubjectEditor = true }

            SectionTitle(tr("Idioma de la app"))
            SettingRow(tr("Idioma de la app"), when (appLanguage) { "en" -> "English"; "fr" -> "Français"; "pt" -> "Português"; else -> "Español" }) { dialog = "appLanguage" }

            SectionTitle("OCR")
            SettingRow(tr("Idioma"), ocrLanguage) { dialog = "ocr" }

            Spacer(Modifier.height(24.dp))
        }
    }

    when (dialog) {
        "appLanguage" -> RadioDialog(
            title = tr("Idioma de la app"),
            options = listOf("es" to "Español", "en" to "English", "fr" to "Français", "pt" to "Português"),
            selected = appLanguage,
            onSelect = {
                appLanguage = it
                settings.appLanguage = it
                com.clearscanner.app.ui.AppLang.code = it
                dialog = null
                (context as? android.app.Activity)?.recreate()
            },
            onDismiss = { dialog = null }
        )
        "theme" -> RadioDialog(
            title = "Elegir tema",
            options = listOf("Claro" to tr("Claro"), "Oscuro" to tr("Oscuro"), "Sistema" to tr("Predeterminado del sistema")),
            selected = theme,
            onSelect = { theme = it; settings.theme = it },
            onDismiss = { dialog = null }
        )
        "color" -> {
            AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text(tr("Color")) },
                text = {
                    Column {
                        AppSettings.ACCENT_COLORS.forEach { c ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .padding(vertical = 4.dp)
                                    .background(Color(c))
                                    .clickable {
                                        accent = c
                                        settings.accentColor = c
                                        dialog = null
                                    }
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { dialog = null }) { Text(tr("CANCELAR")) }
                }
            )
        }
        "engine" -> RadioDialog(
            title = "Motor de cámara",
            options = listOf(
                "Camera1" to "Camera1 (antiguo – mejor para dispositivos más antiguos)",
                "CameraX" to "CameraX (recomendado – mejor calidad)"
            ),
            selected = cameraEngine,
            onSelect = { cameraEngine = it; settings.cameraEngine = it },
            onDismiss = { dialog = null }
        )
        "quality" -> RadioDialog(
            title = "Calidad de imagen",
            options = listOf("Baja" to "Baja", "Media" to "Media", "Alta" to "Alta"),
            selected = imageQuality,
            onSelect = { imageQuality = it; settings.imageQuality = it },
            onDismiss = { dialog = null },
            description = "Compresión JPEG al guardar la foto. Alta = letras más nítidas y archivo más grande. No cambia el tamaño en píxeles, solo qué tan limpia sale la letra."
        )
        "filename" -> RadioDialog(
            title = "Formato del nombre de archivo",
            options = listOf(
                "Solo ID de página" to "Solo ID de página",
                "Nombre del documento" to tr("Nombre del documento")
            ),
            selected = fileNameFormat,
            onSelect = { fileNameFormat = it; settings.fileNameFormat = it },
            onDismiss = { dialog = null }
        )
        "pagesize" -> RadioDialog(
            title = "Tamaño de la página",
            options = PdfGenerator.PAGE_SIZES.map { it.name to it.name },
            selected = pageSize,
            onSelect = { pageSize = it; settings.pageSize = it },
            onDismiss = { dialog = null }
        )
        "dpi" -> RadioDialog(
            title = "Resolución",
            options = listOf(150 to "150 DPI", 300 to "300 DPI"),
            selected = dpi,
            onSelect = { dpi = it; settings.dpi = it },
            onDismiss = { dialog = null }
        )
        "orientation" -> RadioDialog(
            title = "Orientación de la página",
            options = listOf("Vertical" to tr("Vertical"), "Horizontal" to tr("Horizontal"), "Auto" to tr("Auto")),
            selected = orientation,
            onSelect = { orientation = it; settings.orientation = it },
            onDismiss = { dialog = null }
        )
        "scale" -> RadioDialog(
            title = "Escala de la imagen",
            options = listOf(
                "Adaptar a anchura o altura" to tr("Adaptar a anchura o altura"),
                "Adaptar a página entera" to tr("Adaptar a página entera")
            ),
            selected = scaleMode,
            onSelect = { scaleMode = it; settings.scaleMode = it },
            onDismiss = { dialog = null }
        )
        "ocr" -> {
            AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text(tr("Idioma")) },
                text = {
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(400.dp)) {
                        items(AppSettings.OCR_LANGUAGES) { lang ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    ocrLanguage = lang
                                    settings.ocrLanguage = lang
                                    dialog = null
                                }.padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = ocrLanguage == lang, onClick = {
                                    ocrLanguage = lang
                                    settings.ocrLanguage = lang
                                    dialog = null
                                })
                                Text(lang)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { dialog = null }) { Text(tr("CANCELAR")) }
                }
            )
        }
    }

    if (showDocNameEditor) {
        var newName by remember { mutableStateOf(docName) }
        AlertDialog(
            onDismissRequest = { showDocNameEditor = false },
            title = { Text(tr("Nombre del documento")) },
            text = {
                Column {
                    Text("Muestra : $newName", color = Color.Gray)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row {
                        Button(onClick = {
                            val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                            newName = "$newName $date"
                        }) { Text(tr("+ Fecha")) }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = {
                            val time = SimpleDateFormat("HH-mm", Locale.getDefault()).format(Date())
                            newName = "$newName $time"
                        }) { Text(tr("+ Hora")) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    docName = newName.ifBlank { "Documento" }
                    settings.docName = docName
                    showDocNameEditor = false
                }) { Text(tr("Aceptar")) }
            },
            dismissButton = {
                TextButton(onClick = { showDocNameEditor = false }) { Text(tr("Cancelar")) }
            }
        )
    }

    if (showEmailToEditor) {
        var value by remember { mutableStateOf(if (emailTo == "ninguno") "" else emailTo) }
        AlertDialog(
            onDismissRequest = { showEmailToEditor = false },
            title = { Text(tr("Correo por defecto (To)")) },
            text = {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    singleLine = true,
                    placeholder = { Text("correo@ejemplo.com") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    emailTo = value.ifBlank { "ninguno" }
                    settings.defaultEmailTo = emailTo
                    showEmailToEditor = false
                }) { Text(tr("Aceptar")) }
            },
            dismissButton = {
                TextButton(onClick = { showEmailToEditor = false }) { Text(tr("Cancelar")) }
            }
        )
    }

    if (showEmailSubjectEditor) {
        var value by remember { mutableStateOf(if (emailSubject == "ninguno") "" else emailSubject) }
        AlertDialog(
            onDismissRequest = { showEmailSubjectEditor = false },
            title = { Text(tr("Correo por defecto (Subject)")) },
            text = {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    emailSubject = value.ifBlank { "ninguno" }
                    settings.defaultEmailSubject = emailSubject
                    showEmailSubjectEditor = false
                }) { Text(tr("Aceptar")) }
            },
            dismissButton = {
                TextButton(onClick = { showEmailSubjectEditor = false }) { Text(tr("Cancelar")) }
            }
        )
    }
}

// ---------- Copia de seguridad ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    scansDir: File,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showInfo by remember { mutableStateOf(false) }
    var isWorking by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }

    val createBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            isWorking = true
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        ZipOutputStream(out).use { zip ->
                            scansDir.walkTopDown().filter { it.isFile }.forEach { file ->
                                val rel = file.relativeTo(scansDir).path
                                zip.putNextEntry(ZipEntry(rel))
                                file.inputStream().use { it.copyTo(zip) }
                                zip.closeEntry()
                            }
                        }
                    }
                    withContext(Dispatchers.Main) {
                        isWorking = false
                        status = "Copia de seguridad creada"
                        android.widget.Toast.makeText(context, tr("Copia de seguridad creada"), android.widget.Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        isWorking = false
                        status = "Error: ${e.message}"
                    }
                }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            isWorking = true
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        ZipInputStream(input).use { zip ->
                            var entry = zip.nextEntry
                            while (entry != null) {
                                if (!entry.isDirectory) {
                                    val outFile = File(scansDir, entry.name)
                                    outFile.parentFile?.mkdirs()
                                    outFile.outputStream().use { zip.copyTo(it) }
                                }
                                entry = zip.nextEntry
                            }
                        }
                    }
                    withContext(Dispatchers.Main) {
                        isWorking = false
                        status = "Archivos restaurados"
                        android.widget.Toast.makeText(context, tr("Archivos restaurados"), android.widget.Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        isWorking = false
                        status = "Error: ${e.message}"
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Copia de seguridad / Restauración")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Atrás")
                    }
                },
                actions = {
                    IconButton(onClick = { showInfo = true }) {
                        Icon(Icons.Default.Info, contentDescription = "Información")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Button(
                onClick = { createBackupLauncher.launch("ClearScanner_backup.zip") },
                enabled = !isWorking,
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) { Text(tr("Crear copia de seguridad")) }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { restoreLauncher.launch("application/zip") },
                enabled = !isWorking,
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) { Text(tr("Restaurar mis archivos")) }
            Spacer(Modifier.height(16.dp))
            if (status.isNotEmpty()) Text(status)
            if (isWorking) Text(tr("Trabajando..."))
        }
    }

    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            title = { Text(tr("Copia de seguridad / Restauración")) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("• Cuando hagas una copia de seguridad de tus documentos y carpetas desde la aplicación ClearScanner, se generará un único archivo con la copia de seguridad. Contendrá todos los ficheros que haya dentro del app, hasta el momento de crear este archivo único.")
                    Spacer(Modifier.height(8.dp))
                    Text("• Te recomendamos hacer una copia de seguridad de tus archivos periódicamente, por si por ejemplo pierdes tu dispositivo o cambias a uno nuevo. Con la copia de seguridad podrás restaurar tus datos.")
                    Spacer(Modifier.height(8.dp))
                    Text("• La creación de copia de seguridad no es una operación sincronizada, por lo que solo se puede crear manualmente. La aplicación no realiza ninguna copia de seguridad de tus archivos a menos que la hagas tú mismo/a.")
                    Spacer(Modifier.height(8.dp))
                    Text("• Guarda tu copia de seguridad en otra ubicación confiable fuera del teléfono (por ejemplo, en tu computadora) para que puedas ubicar el archivo y restaurarlo más adelante, si fuese necesario. Ten en cuenta que si guardas la copia de seguridad solo en el almacenamiento local del teléfono, no podrás recuperar tus archivos en caso de que tu dispositivo se estropee o lo pierdas. El archivo que contiene la copia de tus datos desaparecerá junto con el dispositivo perdido o roto y por lo tanto no podrás acceder a él.")
                    Spacer(Modifier.height(8.dp))
                    Text("• Para optimizar el espacio, los archivos que se guardan en la copia de seguridad ya no serán editables, ya que el archivo fuente de cada uno de tus escaneos será eliminado.")
                    Spacer(Modifier.height(8.dp))
                    Text("• Lee el tutorial para obtener instrucciones concretas sobre cómo hacer una copia de seguridad de todos tus archivos localizados en la app ClearScanner.")
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfo = false }) { Text(tr("Cerrar")) }
            }
        )
    }
}

// ---------- Papelera ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(
    trashDir: File,
    onBack: () -> Unit,
    onRestore: (File) -> Unit,
    onDeleteForever: (File) -> Unit,
    onEmptyTrash: () -> Unit
) {
    var refreshKey by remember { mutableStateOf(0) }
    val items = remember(trashDir.absolutePath, refreshKey) {
        trashDir.listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Papelera")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Atrás")
                    }
                },
                actions = {
                    if (items.isNotEmpty()) {
                        IconButton(onClick = {
                            items.forEach { it.deleteRecursively() }
                            refreshKey++
                            onEmptyTrash()
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "Vaciar papelera")
                        }
                        IconButton(onClick = { refreshKey++ }) {
                            Icon(Icons.Default.Check, contentDescription = "Actualizar")
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(tr("No hay elementos"))
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                items(items) { file ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(file.name, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            onRestore(file)
                            refreshKey++
                        }) {
                            Icon(Icons.Default.Restore, contentDescription = "Restaurar")
                        }
                        IconButton(onClick = {
                            file.deleteRecursively()
                            refreshKey++
                            onDeleteForever(file)
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar para siempre")
                        }
                    }
                    Divider()
                }
            }
        }
    }
}

// ---------- Tutorial ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TutorialScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Tutorial")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Atrás")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState())
        ) {
            Text("Tutorial ClearScanner", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Text("¿Cómo empiezo a digitalizar?", fontWeight = FontWeight.Bold)
            Text("1. Empieza tomando una foto de un documento, nota, página, esbozo, etc., apretando el botón de la cámara, o importando una imagen.\n2. La aplicación detectará el contorno de la página, ajusta el contorno moviendo los puntos que verás en sus laterales y esquinas.\n3. Selecciona el tipo de filtro que quieras usar para mejorar la imagen digitalizada. También puedes escoger si quieres que tu imagen final sea en color o en blanco y negro.\n4. Guarda la página digitalizada.")
            Spacer(Modifier.height(12.dp))
            Text("¿Cómo añado más páginas a un documento?", fontWeight = FontWeight.Bold)
            Text("1. Entra en el documento al cual quieras añadir más páginas y aprieta el botón de la cámara para que la nueva captura se guarde como una página nueva dentro de ese documento existente. También puedes añadir más páginas importando una imagen a un documento ya creado.")
            Spacer(Modifier.height(12.dp))
            Text("¿Cómo utilizo el flash?", fontWeight = FontWeight.Bold)
            Text("1. Si las condiciones de luz no son óptimas, utiliza el flash mediante el botón que encontrarás en la página de captura de imagen de la aplicación.")
            Spacer(Modifier.height(12.dp))
            Text("¿Cómo cambio el nombre de un documento?", fontWeight = FontWeight.Bold)
            Text("1. Dirígete a la pantalla principal, donde están todos tus documentos.\n2. Mantén pulsado unos segundos el documento al que vayas a cambiar el nombre.\n3. Aprieta el botón \"Más\" que encontrarás en la esquina inferior derecha de la pantalla.\n4. Selecciona \"Cambiar nombre\" para cambiar el nombre del documento.")
            Spacer(Modifier.height(12.dp))
            Text("¿Cómo reordeno las páginas de un documento?", fontWeight = FontWeight.Bold)
            Text("1. Entra en el documento al que quieras reordenar sus páginas.\n2. Mantén pulsado durante unos segundos la página que quieras reordenar y simplemente arrástrala a la posición que desees.")
            Spacer(Modifier.height(12.dp))
            Text("¿Cómo crear una copia de seguridad?", fontWeight = FontWeight.Bold)
            Text("1. Haz clic en \"Crear copia de seguridad\".\n2. Elige la ubicación donde quieres guardar la copia de seguridad (por ejemplo, Google Drive).\n3. Haz clic en \"guardar\", en la esquina inferior derecha. Se ha creado un archivo de copia de seguridad y se ha guardado en la ubicación elegida.")
            Spacer(Modifier.height(12.dp))
            Text("¿Dónde guardar la copia de seguridad?", fontWeight = FontWeight.Bold)
            Text("Guárdala en un lugar seguro y accesible. Recuerda que si eliges guardar la copia de seguridad en el almacenamiento local de tu dispositivo (por ejemplo, dentro de la carpeta Descargas), entonces no podrás recuperar tus archivos en caso de que este se pierda o se estropee.")
            Spacer(Modifier.height(12.dp))
            Text("¿Cómo restaurar tus archivos?", fontWeight = FontWeight.Bold)
            Text("1. Abre la aplicación en el dispositivo y desea restaurar sus documentos y carpetas.\n2. Haz clic en \"Restaurar mis archivos\".\n3. Busca y elige el archivo de copia de seguridad para encontrar tu copia de seguridad.\n4. Ha restaurado con éxito tus archivos y carpetas.")
            Spacer(Modifier.height(12.dp))
            Text("¿Qué sucede con los archivos actuales en mi app ClearScanner si restauro una copia de seguridad?", fontWeight = FontWeight.Bold)
            Text("Cuando restauras una copia de seguridad en tu dispositivo, los archivos que ya existen en tu aplicación ClearScanner no se eliminarán ni se duplicarán. Utilizamos la función de \"fusión\" en lugar de \"reemplazo\".")
        }
    }
}

// ---------- Acerca de ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(version: String, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Acerca de")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Atrás")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(32.dp))
            Text("ClearScanner", fontWeight = FontWeight.Bold)
            Text("Versión $version")
            Spacer(Modifier.height(16.dp))
            Text("Escáner de documentos para Android, libre de anuncios.")
            Spacer(Modifier.height(8.dp))
            Text(tr("Licencia GPL-3.0"))
        }
    }
}
