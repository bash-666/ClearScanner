package com.clearscanner.app.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

class AppSettings(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("clearscanner_settings", Context.MODE_PRIVATE)

    // Tema: Sistema / Claro / Oscuro
    var theme: String
        get() = prefs.getString("theme", "Sistema") ?: "Sistema"
        set(value) = prefs.edit { putString("theme", value) }

    // Idioma de la app: es (español, por defecto), en, fr, pt
    var appLanguage: String
        get() = prefs.getString("app_language", "es") ?: "es"
        set(value) = prefs.edit { putString("app_language", value) }

    // Color de acento (ARGB int)
    var accentColor: Int
        get() = prefs.getInt("accent_color", 0xFF00ABA9.toInt())
        set(value) = prefs.edit { putInt("accent_color", value) }

    // Escaneo
    var customCamera: Boolean
        get() = prefs.getBoolean("custom_camera", true)
        set(value) = prefs.edit { putBoolean("custom_camera", value) }

    // Resolución de captura seleccionada con la tuerca (ej. "3840x2160").
    // El valor se corrige solo al abrir la app según lo que soporta la cámara.
    var captureResolution: String
        get() = prefs.getString("capture_resolution", "3840x2160") ?: "3840x2160"
        set(value) = prefs.edit { putString("capture_resolution", value) }

    // La auto-configuración de cámara (resolución real + calidad Alta)
    // ya se aplicó una vez; no se vuelve a tocar la calidad que elija el usuario
    var cameraAutoConfigured: Boolean
        get() = prefs.getBoolean("camera_auto_configured", false)
        set(value) = prefs.edit { putBoolean("camera_auto_configured", value) }

    // Motor de cámara: CameraX / Camera1
    var cameraEngine: String
        get() = prefs.getString("camera_engine", "CameraX") ?: "CameraX"
        set(value) = prefs.edit { putString("camera_engine", value) }

    // Usar la cámara del sistema (la app de cámara del teléfono) en vez
    // de la cámara integrada de ClearScanner
    var useSystemCamera: Boolean
        get() = prefs.getBoolean("use_system_camera", false)
        set(value) = prefs.edit { putBoolean("use_system_camera", value) }

    // Carpeta elegida para "Guardar en almacenamiento" (URI SAF, "" = ninguna)
    var saveFolderUri: String
        get() = prefs.getString("save_folder_uri", "") ?: ""
        set(value) = prefs.edit { putString("save_folder_uri", value) }

    var shutterSound: Boolean
        get() = prefs.getBoolean("shutter_sound", true)
        set(value) = prefs.edit { putBoolean("shutter_sound", value) }

    // Calidad de imagen: Baja / Media / Alta (compresión JPEG al guardar;
    // no cambia el tamaño en píxeles). Alta por defecto: la letra queda más nítida.
    var imageQuality: String
        get() = prefs.getString("image_quality", "Alta") ?: "Alta"
        set(value) = prefs.edit { putString("image_quality", value) }

    var saveScannedImage: Boolean
        get() = prefs.getBoolean("save_scanned_image", false)
        set(value) = prefs.edit { putBoolean("save_scanned_image", value) }

    // Formato del nombre de archivo: Solo ID de página / Nombre del documento
    var fileNameFormat: String
        get() = prefs.getString("file_name_format", "Solo ID de página") ?: "Solo ID de página"
        set(value) = prefs.edit { putString("file_name_format", value) }

    // PDF
    var docName: String
        get() = prefs.getString("doc_name", "Documento") ?: "Documento"
        set(value) = prefs.edit { putString("doc_name", value) }

    var pageSize: String
        get() = prefs.getString("page_size", "A4") ?: "A4"
        set(value) = prefs.edit { putString("page_size", value) }

    // Resolución: 150 / 300 DPI
    var dpi: Int
        get() = prefs.getInt("dpi", 150)
        set(value) = prefs.edit { putInt("dpi", value) }

    // Orientación: Auto / Vertical / Horizontal
    var orientation: String
        get() = prefs.getString("orientation", "Auto") ?: "Auto"
        set(value) = prefs.edit { putString("orientation", value) }

    // Escala: Adaptar a anchura o altura / Adaptar a página entera
    var scaleMode: String
        get() = prefs.getString("scale_mode", "Adaptar a anchura o altura") ?: "Adaptar a anchura o altura"
        set(value) = prefs.edit { putString("scale_mode", value) }

    // Correo por defecto
    var defaultEmailTo: String
        get() = prefs.getString("default_email_to", "ninguno") ?: "ninguno"
        set(value) = prefs.edit { putString("default_email_to", value) }

    var defaultEmailSubject: String
        get() = prefs.getString("default_email_subject", "ninguno") ?: "ninguno"
        set(value) = prefs.edit { putString("default_email_subject", value) }

    // OCR
    var ocrLanguage: String
        get() = prefs.getString("ocr_language", "Spanish - Español") ?: "Spanish - Español"
        set(value) = prefs.edit { putString("ocr_language", value) }

    // Código Tesseract del idioma elegido en Configuración (antes el
    // selector no hacía nada: siempre se usaba "spa+eng").
    fun ocrLanguageCode(): String {
        val name = ocrLanguage.substringBefore(" - ").trim()
        return LANGUAGE_CODES[name] ?: "spa"
    }

    // Idiomas que usa Tesseract: el elegido más inglés (para los términos
    // en inglés de los apuntes), salvo que el elegido ya sea inglés.
    fun ocrTessLang(): String {
        val code = ocrLanguageCode()
        return if (code == "eng") "eng" else "$code+eng"
    }

    // Herramientas IA (menú "Herramientas IA" de la barra lateral)
    var useAiPageDetection: Boolean
        get() = prefs.getBoolean("use_ai_page_detection", true)
        set(value) = prefs.edit { putBoolean("use_ai_page_detection", value) }

    var aiOcrEnabled: Boolean
        get() = prefs.getBoolean("ai_ocr_enabled", true)
        set(value) = prefs.edit { putBoolean("ai_ocr_enabled", value) }


    companion object {
        val ACCENT_COLORS = listOf(
            0xFF2F4F4F.toInt(), // verde oscuro
            0xFF00ABA9.toInt(), // turquesa (predeterminado)
            0xFF4CAF50.toInt(), // verde
            0xFFFF9800.toInt(), // naranja
            0xFFFF5722.toInt()  // rojo-naranja
        )

        val OCR_LANGUAGES = listOf(
            "Arabic - العربية", "Bulgarian - Български", "Catalan - Català",
            "Chinese - 中文", "Croatian - Hrvatski", "Czech - Čeština",
            "Danish - Dansk", "Dutch - Nederlands", "English - English",
            "Estonian - Eesti", "Finnish - Suomi", "French - Français",
            "German - Deutsch", "Greek - Ελληνικά", "Hebrew - עברית",
            "Hindi - हिन्दी", "Hungarian - Magyar", "Indonesian - Bahasa Indonesia",
            "Italian - Italiano", "Japanese - 日本語", "Korean - 한국어",
            "Latvian - Latviešu", "Lithuanian - Lietuvių", "Malay - Bahasa Melayu",
            "Marathi - मराठी", "Nepali - नेपाली", "Norwegian - Norsk",
            "Polish - Polski", "Portuguese - Português", "Romanian - Română",
            "Serbian - Српски (латиница)", "Slovak - Slovenčina", "Slovenian - Slovenščina",
            "Spanish - Español", "Swedish - Svenska", "Turkish - Türkçe",
            "Vietnamese - Tiếng Việt"
        )

        // Nombre en inglés (lo que va antes de " - ") -> código Tesseract
        val LANGUAGE_CODES = mapOf(
            "Arabic" to "ara", "Bulgarian" to "bul", "Catalan" to "cat",
            "Chinese" to "chi_sim", "Croatian" to "hrv", "Czech" to "ces",
            "Danish" to "dan", "Dutch" to "nld", "English" to "eng",
            "Estonian" to "est", "Finnish" to "fin", "French" to "fra",
            "German" to "deu", "Greek" to "ell", "Hebrew" to "heb",
            "Hindi" to "hin", "Hungarian" to "hun", "Indonesian" to "ind",
            "Italian" to "ita", "Japanese" to "jpn", "Korean" to "kor",
            "Latvian" to "lav", "Lithuanian" to "lit", "Malay" to "msa",
            "Marathi" to "mar", "Nepali" to "nep", "Norwegian" to "nor",
            "Polish" to "pol", "Portuguese" to "por", "Romanian" to "ron",
            "Serbian" to "srp_latn", "Slovak" to "slk", "Slovenian" to "slv",
            "Spanish" to "spa", "Swedish" to "swe", "Turkish" to "tur",
            "Vietnamese" to "vie"
        )
    }
}
