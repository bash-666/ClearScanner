# ClearScanner

Escáner de documentos para Android, libre de anuncios.

## v1.8.0
- B/N ya no destruye la imagen: ahora es gris suave (antes era umbral binario)
- Brillo/Contraste/Saturación ya funcionan: setSaturation() borraba el brillo y contraste, ahora se combinan con postConcat
- Doc con color (contraste alto, no gris) según referencia; Foto y Claro según referencia
- Iconos en las pestañas de filtros (Original/Foto/Doc/Claro/Color)
- Marca de agua: vista previa en vivo al cambiar patrón/texto/color, 9 patrones de mosaico, columnas 6 / filas 4 / rotación 45° por defecto
- Etiqueta: slider de opacidad, botón HECHO, Crear firma (lienzo blanco con tamaño de pincel) y pegatina de firma arrastrable con marco verde, tamaño en mm, borrar, girar, redimensionar y cambio de color
- v1.7.0: vista previa del PDF interna con tamaño, marca de agua y ajustes
- v1.6.0: iconos menús, auto-borde con lupa y sin trabas, filtros referencia, B/N reversible
- v1.5.0: cámara sin título, nivel toggle, detalle documento, visor y etiqueta
- v1.4.0: 2 pantallas tras captura fusionadas
- v1.2.0: cámara estilo referencia y menú de documento completo
- v1.1.0: Mis documentos, importar PDF/imágenes, filtros, recorte OpenCV, OCR ML Kit

## Compilar
GitHub Actions compila el APK release. Workflow en `.github/workflows/build.yml`.

## Licencia
GPL-3.0
