# ClearScanner

Escáner de documentos para Android, libre de anuncios. Toma fotos o importa imágenes y las guarda como PDF.

## v1.1.0
- Interfaz "Mis documentos" como la app de referencia: lista con miniatura, tamaño, páginas y fecha; vista cuadrícula/lista; búsqueda; ordenar; seleccionar y eliminar múltiples
- Importar PDF (renderiza páginas), importar imágenes, nueva carpeta, insertar página en blanco
- Edición: filtros (Original, Grises, Blanco y negro, Contraste), recorte automático de bordes con OpenCV, OCR con ML Kit (extraer texto y compartir)
- Captura con CameraX, generar PDF A4 y compartir
- Sin anuncios

## Compilar
GitHub Actions compila el APK release. El workflow debe estar en `.github/workflows/build.yml` (subirlo desde la web de GitHub).

## Licencia
GPL-3.0
