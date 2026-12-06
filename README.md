# ClearScanner

![ClearScanner](docs/screenshots/Banner%20ClearScanner.png)

Escáner de documentos para Android, gratis y sin anuncios. Fotografía una hoja, ajústala, aplícale un filtro y guárdala como PDF. Todo en el teléfono, sin cuentas y sin nube.

[![Version](https://img.shields.io/badge/version-2.0.9-00ABA9)](https://github.com/bash-666/ClearScanner/releases)
[![License](https://img.shields.io/badge/license-GPL--3.0-blue)](LICENSE)
[![Android](https://img.shields.io/badge/Android-9.0%2B-green)](https://github.com/bash-666/ClearScanner/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-purple)](https://github.com/bash-666/ClearScanner)

## Capturas

![ClearScanner en uso](docs/screenshots/Tira%20de%20capturas.png)

| Inicio | Filtros | Visor PDF | Almacenamiento |
| --- | --- | --- | --- |
| ![Inicio](docs/screenshots/Inicio.png) | ![Filtros](docs/screenshots/Filtros.png) | ![Visor PDF](docs/screenshots/Visor%20PDF.png) | ![Almacenamiento](docs/screenshots/Almacenamiento.png) |
| Tus documentos, con búsqueda y carpetas. | Original, Foto, Doc, Claro, Color y B/N. | Lee, anota y comparte el PDF. | Desglose de lo que ocupa espacio. |

## Qué hace

- **Escanear:** cámara integrada con auto-captura, enfoque, linterna y nivel. También puedes usar la cámara del sistema o importar fotos y PDF.
- **Detectar la hoja:** recorte automático del borde con IA (U²-Net-p, en el teléfono) y detección clásica como respaldo. Ajuste manual del marco.
- **Filtros:** Original, Foto, Doc, Claro y Color, con blanco y negro independiente. Brillo, contraste y saturación.
- **PDF:** exporta a PDF con tamaño de página, orientación, escala y contraseña opcional (AES-128). Vista previa real del PDF.
- **OCR:** extrae el texto de las páginas en el teléfono (Tesseract, español e inglés). Sin enviar nada a ningún servidor.
- **Etiqueta:** firma escaneada, texto e imágenes como pegatinas, borrador, notas por página y marca de agua (texto o imagen).
- **Organizar:** carpetas, búsqueda, ordenar por fecha o nombre, papelera con restaurar, copia de seguridad y restauración en ZIP.
- **Idioma:** español, English, français y português. Se cambia en Configuración, sin reinstalar.
- **Almacenamiento:** desglose por carpeta (documentos, papelera, modelos IA, datos OCR, caché) y botón para vaciar la caché.

## Privacidad

100% local. Sin cuentas, sin nube, sin anuncios y sin rastreo. Los documentos, los modelos de IA y los datos de OCR viven solo en tu teléfono. El único uso de internet es la primera descarga de los modelos de IA y de OCR.

## Novedades (2.0.9)

- La caché ya no crece sin parar: al abrir la app se borran los archivos temporales de escaneos anteriores.
- Idioma de la app: español, inglés, francés y portugués.
- Pantalla de almacenamiento con desglose por carpeta y botón para vaciar la caché.

## Descargar

Descarga el APK desde [Releases](https://github.com/bash-666/ClearScanner/releases). Elige el APK `arm64-v8a` (la mayoría de los teléfonos actuales) o `armeabi-v7a` si tu teléfono es más antiguo. Requiere Android 9.0 o superior.

## Compilar

GitHub Actions compila el APK release en cada push a `main`. El workflow está en `.github/workflows/build.yml` y el artefacto se llama `clearscanner-release-apk`.

## Licencia

GPL-3.0. Ver [LICENSE](LICENSE).
