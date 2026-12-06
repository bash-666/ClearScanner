package com.clearscanner.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.remember
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.clearscanner.app.ui.ScannerApp
import com.clearscanner.app.ui.theme.ClearScannerTheme
import org.opencv.android.OpenCVLoader

class MainActivity : ComponentActivity() {

    private val cameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* handled in UI */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Idioma de la app guardado (es/en/fr/pt): se aplica al arrancar
        // para que toda la interfaz salga en ese idioma.
        try {
            val lang = com.clearscanner.app.settings.AppSettings(applicationContext).appLanguage
            com.clearscanner.app.ui.AppLang.code = lang
            val locale = java.util.Locale(lang)
            java.util.Locale.setDefault(locale)
            val config = android.content.res.Configuration(resources.configuration)
            config.setLocale(locale)
            @Suppress("DEPRECATION")
            resources.updateConfiguration(config, resources.displayMetrics)
        } catch (_: Exception) { }
        try {
            OpenCVLoader.initLocal()
        } catch (_: Throwable) { }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED
        ) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
        setContent {
            val settings = remember { com.clearscanner.app.settings.AppSettings(applicationContext) }
            val themeChoice = settings.theme
            val darkTheme = when (themeChoice) {
                "Claro" -> false
                "Oscuro" -> true
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            val accent = androidx.compose.ui.graphics.Color(settings.accentColor)
            ClearScannerTheme(darkTheme = darkTheme, accentColor = accent) {
                ScannerApp()
            }
        }
    }
}
