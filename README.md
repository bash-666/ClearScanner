# ClearScanner

Escáner de documentos para Android, libre de anuncios.

## v1.6.0
- Iconos en todos los menús de 3 puntos (inicio, documento, visor, detalle)
- Ajuste del borde: auto-detección con 3 umbrales, decode a 900px, lupa circular al arrastrar esquina, botón Auto, sin reinicio de pointerInput (sin trabas)
- Filtros según referencia: Foto (contraste+color), Doc (gris+contraste), Claro (más brillo), Color (saturación)
- B/N reversible: filtros no destructivos con respaldo del original, Color vuelve a funcionar tras B/N
- v1.5.0: cámara sin título, nivel toggle, detalle documento, visor y etiqueta
- v1.4.0: 2 pantallas tras captura fusionadas
- v1.2.0: cámara estilo referencia y menú de documento completo
- v1.1.0: Mis documentos, importar PDF/imágenes, filtros, recorte OpenCV, OCR ML Kit

## Compilar
GitHub Actions compila el APK release. Workflow en `.github/workflows/build.yml`.

## Licencia
GPL-3.0
