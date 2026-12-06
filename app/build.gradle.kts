import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Keystore fija: se lee aquí arriba con imports (en el script de Gradle
// el nombre `java` es el accesorio del plugin Java y tapa el paquete java).
// Solo se usa si el archivo YA está subido al repo; mientras tanto se
// sigue firmando con debug y el build no se rompe.
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties()
if (keystorePropsFile.exists()) keystoreProps.load(FileInputStream(keystorePropsFile))
val keystoreFile = (keystoreProps["storeFile"] as? String)?.let { rootProject.file(it) }
val useReleaseKeystore = keystoreFile != null && keystoreFile.exists()

android {
    namespace = "com.clearscanner.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.clearscanner.app"
        minSdk = 28
        targetSdk = 37
        versionCode = 34
        versionName = "2.0.5"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    // Un APK por ABI (arm64-v8a y armeabi-v7a) en vez de uno solo con
    // las librerías nativas de las dos: cada APK pesa casi la mitad.
    // El workflow sube app/build/outputs/apk/release/*.apk, así que
    // recoge los dos sin cambiar nada.
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a")
            isUniversalApk = false
        }
    }

    androidResources {
        localeFilters += listOf("es", "en")
    }

    // Firma release con una keystore fija (keystore.properties en la raíz
    // del repo + keystore/clearscanner-release.keystore). Con la clave debug
    // cada build de Actions generaba una firma distinta y Android se negaba
    // a actualizar: había que desinstalar siempre. Con esta keystore la
    // firma es siempre la misma (solo hay que desinstalar UNA última vez
    // al pasar de la firma debug a esta). Sin keystore.properties, usa debug.
    signingConfigs {
        create("release") {
            if (useReleaseKeystore) {
                storeFile = keystoreFile
                storePassword = keystoreProps["storePassword"] as String
                keyAlias = keystoreProps["keyAlias"] as String
                keyPassword = keystoreProps["keyPassword"] as String
                storeType = keystoreProps["storeType"] as? String ?: "PKCS12"
            }
        }
    }

    buildTypes {
        release {
            signingConfig = if (useReleaseKeystore) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    lint { checkReleaseBuilds = false }

    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.kotlinx.coroutines.android)

    // CameraX for document capture
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)

    // OpenCV for document edge detection
    implementation(libs.org.opencv)

    // ML Kit for OCR
    implementation(libs.mlkit.text.recognition)
    implementation(libs.tess.two)

    // ONNX Runtime: U²-Net-p local (detecta la hoja)
    implementation(libs.onnxruntime.android)

    // iText 5: cifrado del PDF con contraseña (Guardar en almacenamiento)
    implementation(libs.itextpdf)

    // DocumentFile para el selector de carpeta (Guardar en almacenamiento)
    implementation(libs.androidx.documentfile)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
